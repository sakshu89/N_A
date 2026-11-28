package ai.antigem.A_N.deps

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL

/**
 * Install state for one component.
 */
sealed class InstallState {
    object NotInstalled : InstallState()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long
    ) : InstallState() {
        val percent: Int
            get() = if (totalBytes <= 0L) 0 else ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100)
    }

    object Verifying : InstallState()
    object Installed : InstallState()
    data class Failed(val reason: String) : InstallState()
}

/**
 * Owns the model files on disk: download (resumable), verify, delete, and the
 * live state the UI renders.
 *
 * Downloads run in an application-scoped coroutine so they survive screen
 * rotation. They resume from the partial file on the next attempt, so a dropped
 * connection never throws away progress.
 */
class DependencyManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()

    private val _states = MutableStateFlow<Map<String, InstallState>>(emptyMap())
    val states: StateFlow<Map<String, InstallState>> = _states.asStateFlow()

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    init {
        refresh()
    }

    fun fileFor(component: AiComponent): File {
        val name = component.fileName ?: "${component.id}.bin"
        return File(modelsDir, name)
    }

    fun isInstalled(component: AiComponent): Boolean {
        if (component.kind != ComponentKind.DOWNLOAD) return true
        val file = fileFor(component)
        return file.exists() && file.length() == component.sizeBytes
    }

    fun stateOf(component: AiComponent): InstallState =
        _states.value[component.id] ?: if (isInstalled(component)) InstallState.Installed else InstallState.NotInstalled

    /** Re-check what is on disk. Safe to call at any time. */
    fun refresh() {
        val map = mutableMapOf<String, InstallState>()
        ModelCatalog.ALL.forEach { component ->
            map[component.id] = when {
                component.kind != ComponentKind.DOWNLOAD -> InstallState.Installed
                isInstalled(component) -> InstallState.Installed
                else -> InstallState.NotInstalled
            }
        }
        _states.value = map
    }

    /** Bytes used by downloaded models. */
    fun installedBytes(): Long = ModelCatalog.ALL
        .filter { it.kind == ComponentKind.DOWNLOAD }
        .sumOf { fileFor(it).let { f -> if (f.exists()) f.length() else 0L } }

    fun freeBytes(): Long = try {
        StatFs(modelsDir.absolutePath).availableBytes
    } catch (_: Exception) {
        -1L
    }

    fun install(component: AiComponent) {
        if (component.kind != ComponentKind.DOWNLOAD) return
        if (jobs[component.id]?.isActive == true) return
        if (isInstalled(component)) {
            setState(component.id, InstallState.Installed)
            return
        }
        jobs[component.id] = scope.launch { download(component) }
    }

    fun cancel(component: AiComponent) {
        jobs[component.id]?.cancel()
        jobs.remove(component.id)
    }

    fun delete(component: AiComponent) {
        if (component.kind != ComponentKind.DOWNLOAD) return
        cancel(component)
        fileFor(component).delete()
        File(fileFor(component).path + ".part").delete()
        setState(component.id, InstallState.NotInstalled)
    }

    private fun setState(id: String, state: InstallState) {
        _states.value = _states.value + (id to state)
    }

    private suspend fun download(component: AiComponent) = withContext(Dispatchers.IO) {
        val url = component.url ?: return@withContext
        val target = fileFor(component)
        val part = File(target.path + ".part")

        val already = if (part.exists()) part.length() else 0L
        val needed = component.sizeBytes - already
        val free = freeBytes()
        if (free in 0 until needed + 64L * 1024 * 1024) {
            setState(
                component.id,
                InstallState.Failed(
                    "Not enough free storage. Need ${component.sizeLabel}, " +
                        "only ${"%d MB".format(free / 1_000_000L)} free."
                )
            )
            return@withContext
        }

        setState(component.id, InstallState.Downloading(already, component.sizeBytes, 0L))

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "A_N-Android/1.0")
                setRequestProperty("Accept-Encoding", "identity")
                if (already > 0L) setRequestProperty("Range", "bytes=$already-")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                setState(component.id, InstallState.Failed("Server returned HTTP $code"))
                return@withContext
            }

            val resuming = code == 206 && already > 0L
            val startOffset = if (resuming) already else 0L
            if (!resuming && part.exists()) part.delete()

            val total = if (connection.contentLengthLong > 0L) {
                startOffset + connection.contentLengthLong
            } else {
                component.sizeBytes
            }

            connection.inputStream.use { input ->
                RandomAccessFile(part, "rw").use { out ->
                    out.seek(startOffset)
                    val buffer = ByteArray(256 * 1024)
                    var downloaded = startOffset
                    var lastEmit = 0L
                    var lastSampleBytes = startOffset
                    var lastSampleTime = System.currentTimeMillis()

                    while (true) {
                        if (!isActive) throw CancellationException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 250L) {
                            val elapsed = (now - lastSampleTime).coerceAtLeast(1L)
                            val speed = ((downloaded - lastSampleBytes) * 1000L) / elapsed
                            lastSampleBytes = downloaded
                            lastSampleTime = now
                            lastEmit = now
                            setState(
                                component.id,
                                InstallState.Downloading(downloaded, total.coerceAtLeast(component.sizeBytes), speed)
                            )
                        }
                    }
                }
            }

            setState(component.id, InstallState.Verifying)
            val size = part.length()
            if (size != component.sizeBytes) {
                // Keep the partial file so the next attempt can resume.
                setState(
                    component.id,
                    InstallState.Failed(
                        "Download incomplete ($size of ${component.sizeBytes} bytes). Tap install to resume."
                    )
                )
                return@withContext
            }

            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                setState(component.id, InstallState.Failed("Could not move the model into place."))
                return@withContext
            }
            setState(component.id, InstallState.Installed)
        } catch (e: CancellationException) {
            setState(component.id, InstallState.NotInstalled)
            throw e
        } catch (e: Exception) {
            setState(component.id, InstallState.Failed(e.message ?: "Download failed"))
        } finally {
            connection?.disconnect()
            jobs.remove(component.id)
        }
    }
}
