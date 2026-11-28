package ai.antigem.A_N.model

/**
 * Model metadata for the Model Registry.
 * Supports replacing models without rewriting the application.
 */
data class ModelMetadata(
    val id: String,
    val name: String,
    val version: String,
    val task: ModelTask,
    val parameterCount: String,
    val quantization: String,
    val fileSizeBytes: Long,
    val ramRequirementMB: Int,
    val contextLength: Int,
    val cpuSupport: Boolean,
    val gpuSupport: Boolean,
    val npuSupport: Boolean,
    val androidSupport: Boolean,
    val license: String,
    val downloadUrl: String,
    val sha256: String,
    val capabilities: List<String>,
    val priority: Int,
    val fallbackModelId: String?
)

enum class ModelTask {
    BRAIN,
    VISION,
    OCR,
    STT,
    TTS,
    EMBEDDINGS,
    RERANKING,
    TOOL_CALLING,
    INTENT_CLASSIFICATION,
    DOCUMENT_UNDERSTANDING,
    IMAGE_UNDERSTANDING,
    WEB_EXTRACTION,
    CODE_ASSISTANCE
}

enum class ModelTier {
    REQUIRED,    // Core models necessary for A_N to function
    RECOMMENDED, // Selected according to device capabilities
    OPTIONAL     // Additional specialists downloaded on demand
}

enum class ModelStatus {
    NOT_INSTALLED,
    DOWNLOADING,
    VERIFYING,
    INSTALLED,
    LOADED,
    UNLOADING,
    ERROR,
    OUTDATED
}

/**
 * Runtime state of a model on the device.
 */
data class ModelInstance(
    val metadata: ModelMetadata,
    val status: ModelStatus,
    val installPath: String? = null,
    val loadTimeMs: Long? = null,
    val tokensPerSecond: Double? = null,
    val currentRamMB: Int? = null,
    val lastUsedAt: Long? = null,
    val errorMessage: String? = null
)