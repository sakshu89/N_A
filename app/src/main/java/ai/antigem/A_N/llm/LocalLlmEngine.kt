package ai.antigem.A_N.llm

import android.app.ActivityManager
import android.content.Context
import ai.antigem.A_N.deps.DependencyManager
import ai.antigem.A_N.deps.InstallState
import ai.antigem.A_N.deps.ModelCatalog
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession
import com.google.mediapipe.tasks.genai.llminference.ProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * On-device language model, running through MediaPipe LLM Inference.
 *
 * The model is loaded lazily the first time it is needed, kept in memory while
 * the app is in use, and released on demand or when Android reports memory
 * pressure. Only one conversation session is alive at a time.
 */
class LocalLlmEngine(
    private val context: Context,
    private val dependencies: DependencyManager
) {

    private val loadMutex = Mutex()
    private var engine: LlmInference? = null
    private var session: LlmInferenceSession? = null
    private var loadedPath: String? = null
    private var conversationChars = 0

    @Volatile
    private var loaded = false

    val isModelInstalled: Boolean
        get() = dependencies.isInstalled(ModelCatalog.CHAT_MODEL)

    val isLoaded: Boolean
        get() = loaded

    /** Load the model if it is not loaded yet. Blocking; call from IO. */
    suspend fun prepare(): Result<Unit> = withContext(Dispatchers.IO) {
        loadMutex.withLock {
            val file = dependencies.fileFor(ModelCatalog.CHAT_MODEL)
            if (dependencies.stateOf(ModelCatalog.CHAT_MODEL) != InstallState.Installed || !file.exists()) {
                return@withLock Result.failure(
                    IllegalStateException("The chat model is not installed yet.")
                )
            }
            if (engine != null && loadedPath == file.absolutePath) {
                return@withLock Result.success(Unit)
            }

            val availableMb = availableRamMb()
            if (availableMb in 1 until 900) {
                return@withLock Result.failure(
                    IllegalStateException(
                        "Not enough free memory to load the model " +
                            "(${availableMb} MB available, about 900 MB needed). " +
                            "Close some apps and try again."
                    )
                )
            }

            try {
                unloadInternal()
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(file.absolutePath)
                    .setMaxTokens(1024)
                    .setMaxTopK(40)
                    .setPreferredBackend(LlmInference.Backend.CPU)
                    .build()
                engine = LlmInference.createFromOptions(context, options)
                session = createSession(engine!!)
                loadedPath = file.absolutePath
                loaded = true
                conversationChars = 0
                Result.success(Unit)
            } catch (e: Throwable) {
                unloadInternal()
                Result.failure(
                    IllegalStateException(
                        "The model could not be loaded: ${e.message ?: e.javaClass.simpleName}. " +
                            "If the download was interrupted, delete the model and install it again.",
                        e
                    )
                )
            }
        }
    }

    /**
     * Send a message and stream the answer back through [onDelta].
     * Returns the full answer. Throws on failure.
     */
    suspend fun reply(userText: String, onDelta: (String) -> Unit): String = withContext(Dispatchers.IO) {
        val ready = prepare()
        ready.getOrThrow()

        // Start a fresh session when the conversation grows past what the
        // 1280-token context can hold. The visible chat is untouched.
        if (conversationChars > 2200) {
            resetSessionLocked()
        }

        val current = session ?: throw IllegalStateException("The model is not loaded.")
        val prompt = if (conversationChars == 0) {
            "$SYSTEM_PROMPT\n\n$userText"
        } else {
            userText
        }
        conversationChars += prompt.length

        // MediaPipe returns Qwen2.5's raw byte-level tokens. Repair them and
        // stream a stable prefix (hold back a few chars so a multi-byte
        // character split across tokens is never shown half-finished).
        var emitted = ""
        val lock = Any()
        val listener = ProgressListener<String> { partial, _ ->
            synchronized(lock) {
                val repaired = QwenText.repair(partial ?: "")
                if (repaired.length > emitted.length && repaired.startsWith(emitted)) {
                    val safeEnd = maxOf(emitted.length, repaired.length - 4)
                    if (safeEnd > emitted.length) {
                        onDelta(repaired.substring(emitted.length, safeEnd))
                        emitted = repaired.substring(0, safeEnd)
                    }
                }
            }
        }

        current.addQueryChunk(prompt)
        val future = current.generateResponseAsync(listener)
        try {
            val answer = QwenText.repair(future.get(180, TimeUnit.SECONDS))
            conversationChars += answer.length
            if (answer.isBlank()) "…" else answer
        } catch (e: java.util.concurrent.TimeoutException) {
            current.cancelGenerateResponseAsync()
            throw IllegalStateException("The model took too long to answer. Try a shorter question.")
        } catch (e: java.util.concurrent.CancellationException) {
            "Stopped."
        } catch (e: java.util.concurrent.ExecutionException) {
            val cause = e.cause ?: e
            throw IllegalStateException(cause.message ?: "Generation failed", cause)
        } finally {
            // Nothing to release here; the session stays alive for the next turn.
        }
    }

    /** Ask for the current generation to stop. */
    fun stop() {
        try {
            session?.cancelGenerateResponseAsync()
        } catch (_: Exception) {
        }
    }

    /** Forget the conversation (new chat). */
    fun newConversation() {
        stop()
        synchronized(this) {
            try {
                session?.close()
            } catch (_: Exception) {
            }
            session = engine?.let { createSession(it) }
            conversationChars = 0
        }
    }

    /** Free the model's RAM. */
    fun unload() {
        synchronized(this) { unloadInternal() }
    }

    private fun resetSessionLocked() {
        try {
            session?.close()
        } catch (_: Exception) {
        }
        session = engine?.let { createSession(it) }
        conversationChars = 0
    }

    private fun createSession(engine: LlmInference): LlmInferenceSession {
        val options = LlmInferenceSession.LlmInferenceSessionOptions.builder()
            .setTopK(40)
            .setTopP(0.9f)
            .setTemperature(0.7f)
            .build()
        return LlmInferenceSession.createFromOptions(engine, options)
    }

    private fun unloadInternal() {
        try {
            session?.close()
        } catch (_: Exception) {
        }
        try {
            engine?.close()
        } catch (_: Exception) {
        }
        session = null
        engine = null
        loadedPath = null
        loaded = false
        conversationChars = 0
    }

    private fun availableRamMb(): Int {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            (info.availMem / (1024L * 1024L)).toInt()
        } catch (_: Exception) {
            0
        }
    }

    companion object {
        private const val SYSTEM_PROMPT =
            "You are A_N, a private assistant running entirely on the user's Android phone. " +
                "Be concise, direct and helpful. Use plain text, short paragraphs and simple lists. " +
                "Never claim to have done something you cannot do on this device. " +
                "If you do not know something, say so."
    }
}
