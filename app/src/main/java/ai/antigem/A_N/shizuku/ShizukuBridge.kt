package ai.antigem.A_N.shizuku

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/**
 * Shizuku-backed ADB shell bridge. The user grants Shizuku access once; after
 * that the agent can run real shell commands (pm, am, settings, input, dumpsys…)
 * without a PC. Every command is executed by Shizuku's shell user.
 */
object ShizukuBridge {

    fun available(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun granted(): Boolean = try {
        available() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(0)
        } catch (_: Throwable) {
        }
    }

    /** Run a shell command and return its combined output. */
    fun run(command: String, timeoutMs: Long = 15_000): String {
        if (!granted()) return "Shizuku permission is not granted. Open the app once and tap Grant."
        return try {
            val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
            val out = process.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val err = process.errorStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            process.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            (out + err).trim().ifEmpty { "Command finished with no output." }
        } catch (e: Throwable) {
            "Command failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    fun status(): String = when {
        !available() -> "Shizuku is not running. Install Shizuku and start it."
        granted() -> "Shizuku shell control is active."
        else -> "Shizuku is available but permission is not granted."
    }
}
