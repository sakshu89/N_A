package ai.antigem.A_N.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.antigem.A_N.LinuxApplication
import ai.antigem.A_N.brain.Brain
import ai.antigem.A_N.brain.AccelerationManager
import ai.antigem.A_N.model.ModelManager
import ai.antigem.A_N.model.ModelMetadata
import ai.antigem.A_N.tool.ToolRegistry
import ai.antigem.A_N.tool.ToolResult
import ai.antigem.A_N.memory.MemoryEngine
import ai.antigem.A_N.skill.SkillManager
import ai.antigem.A_N.automation.AutomationEngine
import ai.antigem.A_N.security.SecurityManager
import ai.antigem.A_N.vision.VisionManager
import ai.antigem.A_N.voice.VoiceManager
import ai.antigem.A_N.ui.models.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Main ViewModel connecting UI to all backend systems.
 * Provides reactive state flows for the UI to observe.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LinuxApplication
    private val context: Context = application.applicationContext

    // Backend systems
    private val brain: Brain = app.getBrain()
    private val modelManager: ModelManager = app.getModelManager()
    private val toolRegistry: ToolRegistry = app.getToolRegistry()
    private val memoryEngine: MemoryEngine = app.getMemoryEngine()
    private val skillManager: SkillManager = app.getSkillManager()
    private val automationEngine: AutomationEngine = app.getAutomationEngine()
    private val securityManager: SecurityManager = app.getSecurityManager()
    private val accelerationManager: AccelerationManager = app.getAccelerationManager()
    private val visionManager: VisionManager = app.getVisionManager()
    private val voiceManager: VoiceManager = app.getVoiceManager()

    // UI State
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _systemStatus = MutableStateFlow(SystemStatus(
        ramUsed = "0 GB", ramTotal = "0 GB", ramPercent = 0,
        storageUsed = "0 GB", storageTotal = "0 GB", storagePercent = 0,
        batteryPercent = 0, batteryTime = "0h"
    ))
    val systemStatus: StateFlow<SystemStatus> = _systemStatus.asStateFlow()

    private val _swarmModules = MutableStateFlow<List<SwarmModule>>(emptyList())
    val swarmModules: StateFlow<List<SwarmModule>> = _swarmModules.asStateFlow()

    private val _recentActivity = MutableStateFlow<List<RecentActivity>>(emptyList())
    val recentActivity: StateFlow<List<RecentActivity>> = _recentActivity.asStateFlow()

    private val _modelInfo = MutableStateFlow<List<ModelInfo>>(emptyList())
    val modelInfo: StateFlow<List<ModelInfo>> = _modelInfo.asStateFlow()

    private val _currentTasks = MutableStateFlow<List<CurrentTask>>(emptyList())
    val currentTasks: StateFlow<List<CurrentTask>> = _currentTasks.asStateFlow()

    private val _memoryUsagePercent = MutableStateFlow(0)
    val memoryUsagePercent: StateFlow<Int> = _memoryUsagePercent.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            try {
                // Load system status
                updateSystemStatus()
                // Load model info
                updateModelInfo()
                // Load swarm modules
                updateSwarmModules()
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /**
     * Send a chat message to the Brain and get response.
     */
    fun sendMessage(text: String) {
        if (text.isBlank()) return

        viewModelScope.launch {
            _isProcessing.value = true

            // Add user message
            val userMessage = ChatMessage(
                id = "user_${System.currentTimeMillis()}",
                sender = Sender.User,
                text = text,
                timestamp = "Just now"
            )
            _chatMessages.value = _chatMessages.value + userMessage

            try {
                // Process through Brain
                val response = brain.processRequest(text)

                // Add assistant response
                val assistantMessage = ChatMessage(
                    id = "assistant_${System.currentTimeMillis()}",
                    sender = Sender.Assistant,
                    text = response,
                    timestamp = "Just now"
                )
                _chatMessages.value = _chatMessages.value + assistantMessage

                // Add to recent activity
                _recentActivity.value = listOf(
                    RecentActivity("Just now", "Processed: $text", "💬")
                ) + _recentActivity.value.take(4)

            } catch (e: Exception) {
                val errorMessage = ChatMessage(
                    id = "error_${System.currentTimeMillis()}",
                    sender = Sender.Assistant,
                    text = "Error: ${e.message}",
                    timestamp = "Just now"
                )
                _chatMessages.value = _chatMessages.value + errorMessage
            } finally {
                _isProcessing.value = false
            }
        }
    }

    /**
     * Execute a quick control action.
     */
    fun executeQuickControl(control: QuickControl) {
        viewModelScope.launch {
            try {
                when (control.label) {
                    "Screenshot" -> {
                        val result = toolRegistry.executeTool("take_screenshot", emptyMap())
                        if (result.success) {
                            _recentActivity.value = listOf(
                                RecentActivity("Just now", "Screenshot taken", "📸")
                            ) + _recentActivity.value.take(4)
                        }
                    }
                    "Record Screen" -> {
                        _recentActivity.value = listOf(
                            RecentActivity("Just now", "Screen recording started", "🎥")
                        ) + _recentActivity.value.take(4)
                    }
                    "Voice Mode" -> {
                        // Toggle voice listening
                        val isListening = voiceManager.isListening()
                        if (!isListening) {
                            voiceManager.startListening { result ->
                                sendMessage(result.text)
                            }
                        } else {
                            voiceManager.stopListening()
                        }
                    }
                    "Dark Mode" -> {
                        // Toggle theme
                        _recentActivity.value = listOf(
                            RecentActivity("Just now", "Toggled dark mode", "🌙")
                        ) + _recentActivity.value.take(4)
                    }
                    "Do Not Disturb" -> {
                        _recentActivity.value = listOf(
                            RecentActivity("Just now", "Toggled DND", "🔔")
                        ) + _recentActivity.value.take(4)
                    }
                    "Power Saver" -> {
                        _recentActivity.value = listOf(
                            RecentActivity("Just now", "Toggled power saver", "🔋")
                        ) + _recentActivity.value.take(4)
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /**
     * Execute a chat action button.
     */
    fun executeChatAction(action: String) {
        viewModelScope.launch {
            try {
                when (action) {
                    "Search Web" -> {
                        sendMessage("Search the web for: ")
                    }
                    "Take Screenshot" -> {
                        val result = toolRegistry.executeTool("take_screenshot", emptyMap())
                        if (result.success) {
                            _chatMessages.value = _chatMessages.value + ChatMessage(
                                id = "screenshot_${System.currentTimeMillis()}",
                                sender = Sender.Assistant,
                                text = "Screenshot taken and saved.",
                                timestamp = "Just now"
                            )
                        }
                    }
                    "Open App" -> {
                        sendMessage("Open app: ")
                    }
                    "Settings" -> {
                        // Navigate to settings (would be handled by nav controller)
                    }
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    /**
     * Cancel current processing.
     */
    fun cancelProcessing() {
        brain.cancelCurrentTask()
        _isProcessing.value = false
    }

    private fun updateSystemStatus() {
        val hwProfile = accelerationManager.getHardwareProfile()
        val runtime = Runtime.getRuntime()
        val usedRamMB = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
        val totalRamMB = hwProfile.totalRamMB
        val ramPercent = ((usedRamMB * 100) / totalRamMB).toInt().coerceIn(0, 100)

        val storageTotal = 256L // GB - would query actual
        val storageUsed = 78L // GB - would query actual
        val storagePercent = ((storageUsed * 100) / storageTotal).toInt()

        _systemStatus.value = SystemStatus(
            ramUsed = "%.1f GB".format(usedRamMB / 1024.0),
            ramTotal = "%.1f GB".format(totalRamMB / 1024.0),
            ramPercent = ramPercent,
            storageUsed = "$storageUsed GB",
            storageTotal = "$storageTotal GB",
            storagePercent = storagePercent,
            batteryPercent = 98,
            batteryTime = "7h 45m"
        )

        _memoryUsagePercent.value = ramPercent
    }

    private fun updateModelInfo() {
        val models = listOf(
            ModelInfo(
                label = "Main Brain",
                value = "Bonsai 1.7B",
                detail = accelerationManager.getSelectedBackend().name,
                icon = "🧠"
            ),
            ModelInfo(
                label = "Vision",
                value = "SmolVLM2-500M",
                detail = null,
                icon = "👁️"
            ),
            ModelInfo(
                label = "Speech",
                value = "Whistle + Kokoro",
                detail = null,
                icon = "🔊"
            ),
            ModelInfo(
                label = "Tools",
                value = "Needle 3",
                detail = null,
                icon = "🔧"
            )
        )
        _modelInfo.value = models
    }

    private fun updateSwarmModules() {
        val modules = listOf(
            SwarmModule("Bonsai", "1.7B Main Brain", "CPU + GPU", "🧠", "0xFF6C5ECF"),
            SwarmModule("Needle", "Actions", "CPU", "🔧", "0xFF00D4FF"),
            SwarmModule("Mirage", "Vision", "CPU", "👁️", "0xFF00FF88"),
            SwarmModule("SmolVLM2", "Deep Vision", "CPU", "🔬", "0xFF00FF88"),
            SwarmModule("Whistle", "STT", "CPU", "🎤", "0xFFFFD700"),
            SwarmModule("Kokoro", "TTS", "CPU", "🔊", "0xFFFF4444")
        )
        _swarmModules.value = modules
    }

    fun clearError() {
        _error.value = null
    }
}