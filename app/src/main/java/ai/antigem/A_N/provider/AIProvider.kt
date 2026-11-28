package ai.antigem.A_N.provider

/**
 * Core AI Provider interface.
 * Core functionality must work without paid APIs.
 * Cloud providers are optional.
 * Never hard-code API keys.
 */
interface AIProvider {
    val providerId: String
    val providerName: String
    val isAvailable: Boolean

    fun generateText(prompt: String, options: GenerationOptions): GenerationResult
    fun generateTextStream(prompt: String, options: GenerationOptions, onToken: (String) -> Unit)
    fun callTools(tools: List<ToolCall>, context: String): ToolResult
    fun embed(text: String): EmbeddingResult
    fun shutdown()
}

data class GenerationOptions(
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val stopSequences: List<String> = emptyList(),
    val modelId: String? = null
)

data class GenerationResult(
    val text: String,
    val modelId: String,
    val tokensPerSecond: Double,
    val latencyMs: Long,
    val finishReason: String
)

data class ToolCall(
    val toolName: String,
    val arguments: Map<String, Any>
)

data class ToolResult(
    val success: Boolean,
    val result: Any?,
    val error: String?
)

data class EmbeddingResult(
    val vector: FloatArray,
    val modelId: String
)

/**
 * Local AI Provider - runs models on-device without any cloud API.
 */
interface LocalProvider : AIProvider {
    fun loadModel(modelId: String): Boolean
    fun unloadModel(modelId: String): Boolean
    fun isModelLoaded(modelId: String): Boolean
}

/**
 * Optional Cloud AI Provider - for when users want to use cloud models.
 * API keys must never be hard-coded.
 */
interface CloudProvider : AIProvider {
    fun setApiKey(apiKey: String)
    fun clearApiKey()
    fun isConfigured(): Boolean
}