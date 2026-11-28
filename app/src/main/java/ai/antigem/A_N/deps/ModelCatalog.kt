package ai.antigem.A_N.deps

/**
 * Every capability A_N needs, and how it is provided.
 *
 * Nothing here is a placeholder: each entry either points at a real model file
 * that can be downloaded, or at a component that ships with Android/the app.
 */
enum class ComponentKind {
    /** A model file that must be downloaded before the feature works. */
    DOWNLOAD,

    /** Bundled in the APK (e.g. ML Kit OCR). Works immediately, offline. */
    BUNDLED,

    /** Provided by Android itself (speech recognition, text to speech). */
    SYSTEM
}

data class AiComponent(
    val id: String,
    val name: String,
    val role: String,
    val description: String,
    val kind: ComponentKind,
    val sizeBytes: Long,
    val fileName: String? = null,
    val url: String? = null,
    val license: String = "",
    val icon: String = "🧠",
    val requiredFor: String = ""
) {
    val sizeLabel: String
        get() = when {
            sizeBytes <= 0L -> "—"
            sizeBytes >= 1_000_000_000L -> "%.1f GB".format(sizeBytes / 1_000_000_000.0)
            else -> "%d MB".format(sizeBytes / 1_000_000L)
        }
}

object ModelCatalog {

    /**
     * Qwen2.5 0.5B Instruct, int8, converted for LiteRT/MediaPipe LLM Inference.
     * Apache-2.0, no login required.
     */
    val CHAT_MODEL = AiComponent(
        id = "qwen2.5-0.5b-instruct-q8",
        name = "Qwen2.5 0.5B Instruct",
        role = "Chat brain",
        description = "Runs entirely on this device. Answers questions, writes text, " +
            "explains screens and helps with everyday tasks. About 520 MB, no account needed.",
        kind = ComponentKind.DOWNLOAD,
        sizeBytes = 546_660_344L,
        fileName = "qwen2.5-0.5b-instruct-q8.task",
        url = "https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct/resolve/main/" +
            "Qwen2.5-0.5B-Instruct_multi-prefill-seq_q8_ekv1280.task",
        license = "Apache-2.0",
        icon = "🧠",
        requiredFor = "Chat, screen explanations, writing"
    )

    val OCR = AiComponent(
        id = "mlkit-ocr",
        name = "Text recognition (OCR)",
        role = "Vision",
        description = "Reads text from images, screenshots and the screen. " +
            "Bundled with the app, works offline, nothing to download.",
        kind = ComponentKind.BUNDLED,
        sizeBytes = 0L,
        icon = "👁️",
        requiredFor = "Vision, reading the screen"
    )

    val SPEECH_INPUT = AiComponent(
        id = "android-stt",
        name = "Speech input",
        role = "Voice in",
        description = "Turns your voice into text using Android's on-device speech " +
            "recogniser. Needs the microphone permission and an offline language pack " +
            "for fully offline use.",
        kind = ComponentKind.SYSTEM,
        sizeBytes = 0L,
        icon = "🎤",
        requiredFor = "Talking to A_N"
    )

    val SPEECH_OUTPUT = AiComponent(
        id = "android-tts",
        name = "Speech output",
        role = "Voice out",
        description = "Reads replies aloud with Android's text-to-speech engine. " +
            "Install a voice in system settings if none is available.",
        kind = ComponentKind.SYSTEM,
        sizeBytes = 0L,
        icon = "🔊",
        requiredFor = "A_N speaking replies"
    )

    /** Cactus Needle 3 — tiny on-device tool-calling / extraction model (2-bit). */
    val NEEDLE3 = AiComponent(
        id = "cactus-needle3",
        name = "Cactus Needle 3",
        role = "Tool-calling worker",
        description = "8-29 MB model specialised for tool calls, structured extraction and embeddings. Runs in the shared Cactus engine.",
        kind = ComponentKind.DOWNLOAD,
        sizeBytes = 35_335_380L,
        fileName = "needle3.cact",
        url = "https://huggingface.co/Cactus-Compute/needle3/resolve/main/needle3.cact",
        license = "Apache-2.0",
        icon = "🪡",
        requiredFor = "Collaboration engine"
    )

    /** Cactus Mirage — 22 MB on-device vision-language model (2-bit). */
    val MIRAGE = AiComponent(
        id = "cactus-mirage",
        name = "Cactus Mirage",
        role = "Vision worker",
        description = "22 MB vision model: scene description, objects, OCR and structured JSON in one pass. Runs in the shared Cactus engine.",
        kind = ComponentKind.DOWNLOAD,
        sizeBytes = 21_611_043L,
        fileName = "mirage.cact",
        url = "https://huggingface.co/Cactus-Compute/mirage/resolve/main/mirage.cact",
        license = "Apache-2.0",
        icon = "👁️",
        requiredFor = "Camera mode / vision"
    )

    val ALL: List<AiComponent> = listOf(CHAT_MODEL, NEEDLE3, MIRAGE, OCR, SPEECH_INPUT, SPEECH_OUTPUT)

    fun byId(id: String): AiComponent? = ALL.firstOrNull { it.id == id }
}
