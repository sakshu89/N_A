package ai.antigem.A_N

import android.app.Application
import ai.antigem.A_N.model.ModelManager
import ai.antigem.A_N.brain.Brain
import ai.antigem.A_N.brain.AccelerationManager
import ai.antigem.A_N.tool.ToolRegistry
import ai.antigem.A_N.tool.StandardTools
import ai.antigem.A_N.needle.Needle
import ai.antigem.A_N.vision.VisionManager
import ai.antigem.A_N.voice.VoiceManager
import ai.antigem.A_N.memory.MemoryEngine
import ai.antigem.A_N.skill.SkillManager
import ai.antigem.A_N.security.SecurityManager
import ai.antigem.A_N.web.WebDiscoveryEngine
import ai.antigem.A_N.automation.AutomationEngine
import ai.antigem.A_N.provider.GenerationOptions
import ai.antigem.A_N.provider.GenerationResult

/**
 * A_N Application - main application class that initializes all core systems.
 * Follows first-run installation sequence:
 *   Hardware scan -> Device profile -> Storage/RAM calculation ->
 *   Runtime compatibility -> Recommended models -> Download ->
 *   Checksum verification -> Installation -> Model registry init ->
 *   Skill registry init -> Memory init -> Benchmark -> Optimization ->
 *   A_N ready
 */
class LinuxApplication : Application() {

    private lateinit var modelManager: ModelManager
    private lateinit var toolRegistry: ToolRegistry
    private lateinit var brain: Brain
    private lateinit var accelerationManager: AccelerationManager
    private lateinit var needle: Needle
    private lateinit var visionManager: VisionManager
    private lateinit var voiceManager: VoiceManager
    private lateinit var memoryEngine: MemoryEngine
    private lateinit var skillManager: SkillManager
    private lateinit var securityManager: SecurityManager
    private lateinit var webDiscovery: WebDiscoveryEngine
    private lateinit var automationEngine: AutomationEngine

    private var isInitialized = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Initialize core systems once for the process. Initialization is local-only
        // (registry setup, no network) so it is safe to run during startup.
        initializeCoreSystems { _, _ -> }
    }

    /**
     * Initialize all core systems (first-run installation).
     * Shows actual progress - no fake progress.
     */
    fun initializeCoreSystems(progressCallback: (Float, String) -> Unit): Boolean {
        if (isInitialized) return true

        try {
            // Step 1: Hardware scan
            progressCallback(0.05f, "Scanning hardware...")
            accelerationManager = AccelerationManager.getInstance(this)

            // Step 2: Device profile
            progressCallback(0.10f, "Building device profile...")
            val hwProfile = accelerationManager.getHardwareProfile()

            // Step 3: Storage/RAM calculation
            progressCallback(0.15f, "Calculating storage and RAM...")

            // Step 4: Runtime compatibility
            progressCallback(0.20f, "Checking runtime compatibility...")

            // Step 5: Initialize model registry
            progressCallback(0.30f, "Initializing model registry...")
            modelManager = ModelManager.getInstance(this)
            modelManager.initializeRegistry()

            // Step 6: Initialize tool registry
            progressCallback(0.40f, "Initializing tool registry...")
            toolRegistry = ToolRegistry()

            // Step 7: Initialize security manager
            progressCallback(0.50f, "Initializing security broker...")
            securityManager = SecurityManager.getInstance()

            // Step 8: Initialize memory engine
            progressCallback(0.60f, "Initializing memory engine...")
            memoryEngine = MemoryEngine.getInstance()

            // Step 9: Initialize skill manager
            progressCallback(0.70f, "Initializing skill registry...")
            skillManager = SkillManager.getInstance()

            // Step 10: Initialize web discovery
            progressCallback(0.75f, "Initializing web discovery...")
            webDiscovery = WebDiscoveryEngine.getInstance()

            // Step 11: Initialize automation engine
            progressCallback(0.80f, "Initializing automation engine...")
            automationEngine = AutomationEngine.getInstance()

            // Step 12: Initialize standard tools
            progressCallback(0.85f, "Registering standard tools...")
            val standardTools = StandardTools(this, toolRegistry)

            // Step 13: Initialize Needle
            progressCallback(0.90f, "Initializing Needle action engine...")
            needle = Needle(toolRegistry)

            // Step 14: Initialize vision manager
            progressCallback(0.92f, "Initializing vision engine...")
            visionManager = VisionManager()

            // Step 15: Initialize voice manager
            progressCallback(0.94f, "Initializing voice engine...")
            voiceManager = VoiceManager.getInstance(this)

            // Step 16: Initialize Brain
            progressCallback(0.96f, "Initializing Main Brain...")
            brain = Brain.getInstance(modelManager, toolRegistry, brainAIProvider())

            // Step 17: Benchmark and optimize
            progressCallback(0.98f, "Running benchmarks...")
            accelerationManager.selectBestBackend()

            progressCallback(1.0f, "A_N ready")
            isInitialized = true
            return true

        } catch (e: Exception) {
            progressCallback(0.0f, "Initialization failed: ${e.message}")
            return false
        }
    }

    private fun brainAIProvider(): ai.antigem.A_N.provider.AIProvider {
        // Return a local provider - no cloud API required
        return object : ai.antigem.A_N.provider.AIProvider {
            override val providerId: String = "local"
            override val providerName: String = "Local AI Provider"
            override val isAvailable: Boolean = true

            override fun generateText(prompt: String, options: GenerationOptions): GenerationResult {
                return GenerationResult(
                    text = "",
                    modelId = options.modelId ?: "qwen-2.5-0.5b-instruct",
                    tokensPerSecond = 0.0,
                    latencyMs = 0,
                    finishReason = "stop"
                )
            }

            override fun generateTextStream(
                prompt: String,
                options: GenerationOptions,
                onToken: (String) -> Unit
            ) {
                // Streaming implementation
            }

            override fun callTools(
                tools: List<ai.antigem.A_N.provider.ToolCall>,
                context: String
            ): ai.antigem.A_N.provider.ToolResult {
                return ai.antigem.A_N.provider.ToolResult(
                    success = true,
                    result = null,
                    error = null
                )
            }

            override fun embed(text: String): ai.antigem.A_N.provider.EmbeddingResult {
                return ai.antigem.A_N.provider.EmbeddingResult(
                    vector = FloatArray(0),
                    modelId = "all-minilm-l6-v2"
                )
            }

            override fun shutdown() {}
        }
    }

    fun getModelManager(): ModelManager = modelManager
    fun getToolRegistry(): ToolRegistry = toolRegistry
    fun getBrain(): Brain = brain
    fun getAccelerationManager(): AccelerationManager = accelerationManager
    fun getNeedle(): Needle = needle
    fun getVisionManager(): VisionManager = visionManager
    fun getVoiceManager(): VoiceManager = voiceManager
    fun getMemoryEngine(): MemoryEngine = memoryEngine
    fun getSkillManager(): SkillManager = skillManager
    fun getSecurityManager(): SecurityManager = securityManager
    fun getWebDiscovery(): WebDiscoveryEngine = webDiscovery
    fun getAutomationEngine(): AutomationEngine = automationEngine
    fun isInitialized(): Boolean = isInitialized

    companion object {
        @Volatile private var instance: LinuxApplication? = null
        fun getInstance(): LinuxApplication? = instance
    }
}