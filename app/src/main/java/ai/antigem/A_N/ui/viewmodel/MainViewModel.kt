package ai.antigem.A_N.ui.viewmodel

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ai.antigem.A_N.LinuxApplication
import ai.antigem.A_N.avatar.AvatarSettings
import ai.antigem.A_N.cactus.CactusEngine
import ai.antigem.A_N.deps.AiComponent
import ai.antigem.A_N.memory.LongTermMemory
import ai.antigem.A_N.service.ANNotificationListener
import ai.antigem.A_N.service.ANTileService
import ai.antigem.A_N.shizuku.ShizukuBridge
import ai.antigem.A_N.updates.UpdateManager
import ai.antigem.A_N.updates.ReleaseInfo
import androidx.core.content.FileProvider
import android.os.PowerManager
import ai.antigem.A_N.language.IndianLanguages
import ai.antigem.A_N.deps.DependencyManager
import ai.antigem.A_N.deps.InstallState
import ai.antigem.A_N.deps.ModelCatalog
import ai.antigem.A_N.llm.LocalLlmEngine
import ai.antigem.A_N.service.ANAccessibilityService
import ai.antigem.A_N.slots.SlotRepository
import ai.antigem.A_N.slots.ToolSlot
import ai.antigem.A_N.slots.SkillSlot
import ai.antigem.A_N.slots.SlotPack
import ai.antigem.A_N.tool.RiskLevel
import ai.antigem.A_N.ui.models.AvatarState
import ai.antigem.A_N.ui.models.ChatMessage
import ai.antigem.A_N.ui.models.ComponentUi
import ai.antigem.A_N.ui.models.DeviceStats
import ai.antigem.A_N.ui.models.MessageStatus
import ai.antigem.A_N.ui.models.RecentActivity
import ai.antigem.A_N.ui.models.Sender
import ai.antigem.A_N.voice.AndroidStt
import ai.antigem.A_N.voice.AndroidTts
import ai.antigem.A_N.voice.HandsFreeVoiceEngine
import ai.antigem.A_N.vision.OcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single source of truth for the UI. Every value here comes from a real system
 * (the model installer, the on-device engine, Android APIs), never from a
 * hard-coded demo.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LinuxApplication
    private val context: Context = application.applicationContext

    private val dependencies: DependencyManager = app.getDependencyManager()
    private val llm: LocalLlmEngine = app.getLlmEngine()
    private val ocr: OcrEngine = app.getOcrEngine()
    private val updater = UpdateManager(context)
    private val stt = AndroidStt(context)
    private val tts = AndroidTts(context)
    private val handsFreeVoice = HandsFreeVoiceEngine(context)
    private val slots = SlotRepository(context)

    data class PendingAction(val id: String, val title: String, val detail: String, val slot: ToolSlot)

    private val _pendingAction = MutableStateFlow<PendingAction?>(null)
    val pendingAction: StateFlow<PendingAction?> = _pendingAction.asStateFlow()
    private val _slotPack = MutableStateFlow(slots.pack)
    val slotPack: StateFlow<SlotPack> = _slotPack.asStateFlow()

    private var generationJob: Job? = null

    // ---- Chat ----
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    // ---- Avatar (driven only by N_A's existing assistant state) ----
    private val _avatarState = MutableStateFlow(AvatarState.IDLE)
    val avatarState: StateFlow<AvatarState> = _avatarState.asStateFlow()
    private val _avatarVoiceLevel = MutableStateFlow(0f)
    val avatarVoiceLevel: StateFlow<Float> = _avatarVoiceLevel.asStateFlow()
    private val _extremeMode = MutableStateFlow(false)
    val extremeMode: StateFlow<Boolean> = _extremeMode.asStateFlow()
    private val _handsFree = MutableStateFlow(false)
    val handsFree: StateFlow<Boolean> = _handsFree.asStateFlow()
    private val _replyLocale = MutableStateFlow("en-IN")
    val replyLocale: StateFlow<String> = _replyLocale.asStateFlow()
    private val _collaboration = MutableStateFlow(false)
    val collaboration: StateFlow<Boolean> = _collaboration.asStateFlow()
    private val _wakeWord = MutableStateFlow(false)
    val wakeWord: StateFlow<Boolean> = _wakeWord.asStateFlow()
    private var listeningForWake = false
    private var sttErrors = 0
    private val _cameraMode = MutableStateFlow(false)
    val cameraMode: StateFlow<Boolean> = _cameraMode.asStateFlow()
    private val _gesture = MutableStateFlow("NONE")
    val gesture: StateFlow<String> = _gesture.asStateFlow()
    private var firstTokenSeen = false
    private var speakingNow = false

    // ---- Dependencies ----
    val components: StateFlow<List<ComponentUi>> = dependencies.states
        .map { states ->
            ModelCatalog.ALL.map { component ->
                ComponentUi(
                    component = component,
                    state = states[component.id]
                        ?: if (component.kind == ai.antigem.A_N.deps.ComponentKind.DOWNLOAD) {
                            InstallState.NotInstalled
                        } else {
                            InstallState.Installed
                        }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _deviceStats = MutableStateFlow(DeviceStats())
    val deviceStats: StateFlow<DeviceStats> = _deviceStats.asStateFlow()

    private val _activity = MutableStateFlow<List<RecentActivity>>(emptyList())
    val activity: StateFlow<List<RecentActivity>> = _activity.asStateFlow()

    // ---- Voice ----
    private val _voiceListening = MutableStateFlow(false)
    val voiceListening: StateFlow<Boolean> = _voiceListening.asStateFlow()

    private val _voicePartial = MutableStateFlow("")
    val voicePartial: StateFlow<String> = _voicePartial.asStateFlow()

    private val _ttsEnabled = MutableStateFlow(false)
    val ttsEnabled: StateFlow<Boolean> = _ttsEnabled.asStateFlow()

    // ---- Vision / tools ----
    private val _screenText = MutableStateFlow<String?>(null)
    val screenText: StateFlow<String?> = _screenText.asStateFlow()

    private val _visionText = MutableStateFlow<String?>(null)
    val visionText: StateFlow<String?> = _visionText.asStateFlow()

    private val _toolOutput = MutableStateFlow<String?>(null)
    val toolOutput: StateFlow<String?> = _toolOutput.asStateFlow()

    private val _deviceControlEnabled = MutableStateFlow(false)
    val deviceControlEnabled: StateFlow<Boolean> = _deviceControlEnabled.asStateFlow()

    /** Registered tools, shown in the Tools tab. */
    val tools: List<ai.antigem.A_N.tool.ToolDefinition> = try {
        app.getToolRegistry().getAllTools()
    } catch (_: Exception) {
        emptyList()
    }

    data class UpdateUi(
        val checking: Boolean = false,
        val progress: Int = 0,
        val message: String = "",
        val release: ReleaseInfo? = null,
        val needsRepair: Boolean = false
    )
    private val _updateUi = MutableStateFlow(UpdateUi())
    val updateUi: StateFlow<UpdateUi> = _updateUi.asStateFlow()
    private val _autoUpdate = MutableStateFlow(false)
    val autoUpdate: StateFlow<Boolean> = _autoUpdate.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _info = MutableStateFlow<String?>(null)
    val info: StateFlow<String?> = _info.asStateFlow()

    private val onSpeechEnded: () -> Unit = {
        speakingNow = false
        _avatarVoiceLevel.value = 0f
        applyAvatarState()
        if (_handsFree.value || _wakeWord.value) {
            viewModelScope.launch {
                delay(350)
                if (_handsFree.value || _wakeWord.value) {
                    listeningForWake = _wakeWord.value
                    startVoice()
                }
            }
        }
    }

    init {
        AvatarSettings.init(context)
        CactusEngine.DependencyManagerHolder.instance = dependencies
        val prefs = context.getSharedPreferences("a_n_settings", Context.MODE_PRIVATE)
        _ttsEnabled.value = prefs.getBoolean("tts_enabled", false)
        _autoUpdate.value = prefs.getBoolean("auto_update", false)
        if (_autoUpdate.value) checkForUpdate()
        tts.onSpeechStart = {
            speakingNow = true
            _avatarVoiceLevel.value = 0.42f
            applyAvatarState()
        }
        tts.onSpeechEnd = onSpeechEnded
        handsFreeVoice.onSpeechStart = {
            speakingNow = true
            _avatarVoiceLevel.value = 0.42f
            applyAvatarState()
        }
        handsFreeVoice.onSpeechEnd = onSpeechEnded
        if (_ttsEnabled.value) tts.initialize()

        dependencies.refresh()
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome",
                sender = Sender.Assistant,
                text = "Hi, I'm A_N.\n\n" +
                    if (dependencies.isInstalled(ModelCatalog.CHAT_MODEL)) {
                        "The local model is installed. Ask me anything — everything stays on this phone."
                    } else {
                        "Before I can think, I need a language model on this phone. " +
                            "It is a one-time 520 MB download and then I work offline. " +
                            "Open the AI tab to install it."
                    },
                timestamp = now()
            )
        )
        startStatsLoop()
    }

    // ------------------------------------------------------------------
    // Chat
    // ------------------------------------------------------------------

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _isProcessing.value) return

        addMessage(
            ChatMessage(
                id = "u_${System.currentTimeMillis()}",
                sender = Sender.User,
                text = text,
                timestamp = now()
            )
        )
        // Long-term local memory — never leaves the device.
        try {
            app.getMemoryEngine().storeLongTerm(
                LongTermMemory(
                    id = "mem_${System.currentTimeMillis()}",
                    content = text,
                    embedding = null,
                    tags = listOf(replyLanguageFor(text)),
                    importance = 0.5f,
                    createdAt = System.currentTimeMillis(),
                    lastAccessed = System.currentTimeMillis()
                )
            )
        } catch (_: Exception) {
        }

        if (!dependencies.isInstalled(ModelCatalog.CHAT_MODEL)) {
            addMessage(
                ChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    sender = Sender.Assistant,
                    text = "I can't answer yet because the chat model isn't installed.\n\n" +
                        "It's a single 520 MB file that runs entirely on this phone. " +
                        "Tap “Install AI model” below, or open the AI tab.",
                    timestamp = now()
                )
            )
            return
        }

        val assistantId = "a_${System.currentTimeMillis()}"
        addMessage(
            ChatMessage(
                id = assistantId,
                sender = Sender.Assistant,
                text = "",
                timestamp = now(),
                status = MessageStatus.Typing
            )
        )
        _isProcessing.value = true
        firstTokenSeen = false
        applyAvatarState()

        val replyLang = IndianLanguages.replyLanguage(text, _replyLocale.value)
        val instruction = IndianLanguages.replyInstruction(replyLang)
        generationJob = viewModelScope.launch {
            try {
                val bossResult = bossAnswer(text, instruction)
                if (bossResult != null) {
                    finishMessage(assistantId, bossResult, MessageStatus.Done)
                    log("Boss dispatched to Cactus workers", "🪡")
                    if (_handsFree.value) handsFreeVoice.speak(bossResult, _replyLocale.value)
                    return@launch
                }
                val answer = llm.reply("$instruction\n\n$text") { delta ->
                    appendToMessage(assistantId, delta)
                    if (!firstTokenSeen) {
                        firstTokenSeen = true
                        applyAvatarState()
                    }
                }
                finishMessage(assistantId, answer.ifBlank { "…" }, MessageStatus.Done)
                log("Answered a question", "💬")
                if (_handsFree.value) {
                    handsFreeVoice.speak(answer, _replyLocale.value)
                } else if (_ttsEnabled.value) {
                    speak(answer)
                }
            } catch (e: Exception) {
                finishMessage(
                    assistantId,
                    e.message ?: "The model stopped unexpectedly.",
                    MessageStatus.Error
                )
            } finally {
                _isProcessing.value = false
                applyAvatarState()
            }
        }
    }

    fun stopGeneration() {
        llm.stop()
        _isProcessing.value = false
        applyAvatarState()
    }

    fun newChat() {
        llm.newConversation()
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome_${System.currentTimeMillis()}",
                sender = Sender.Assistant,
                text = "New conversation. What should we work on?",
                timestamp = now()
            )
        )
    }

    fun clearChat() = newChat()

    private fun addMessage(message: ChatMessage) {
        _chatMessages.update { it + message }
    }

    private fun appendToMessage(id: String, delta: String) {
        _chatMessages.update { messages ->
            messages.map { message ->
                if (message.id == id) message.copy(text = message.text + delta) else message
            }
        }
    }

    private fun finishMessage(id: String, text: String, status: MessageStatus) {
        _chatMessages.update { messages ->
            messages.map { message ->
                if (message.id == id) message.copy(text = text, status = status) else message
            }
        }
    }

    // ------------------------------------------------------------------
    // Model installation
    // ------------------------------------------------------------------

    fun install(component: AiComponent) {
        if (component.kind != ai.antigem.A_N.deps.ComponentKind.DOWNLOAD) {
            _info.value = "${component.name} is already available on this device."
            return
        }
        dependencies.install(component)
        log("Started downloading ${component.name}", "⬇️")
    }

    fun installAll() {
        ModelCatalog.ALL
            .filter { it.kind == ai.antigem.A_N.deps.ComponentKind.DOWNLOAD }
            .filterNot { dependencies.isInstalled(it) }
            .forEach { dependencies.install(it) }
    }

    fun cancelInstall(component: AiComponent) = dependencies.cancel(component)

    fun deleteModel(component: AiComponent) {
        if (component.id == ModelCatalog.CHAT_MODEL.id) llm.unload()
        dependencies.delete(component)
        log("Deleted ${component.name}", "🗑️")
    }

    fun unloadModel() {
        llm.unload()
        _info.value = "The model was released from memory. It will load again on the next question."
    }

    // ------------------------------------------------------------------
    // Voice
    // ------------------------------------------------------------------

    fun startVoice() {
        if (_voiceListening.value) {
            stopVoice()
            return
        }
        _voicePartial.value = ""
        val started = stt.start(
            onPartial = { _voicePartial.value = it },
            onFinal = { text, lang ->
                _voicePartial.value = ""
                _voiceListening.value = false
                _replyLocale.value = lang
                applyAvatarState()
                if (_wakeWord.value && listeningForWake) {
                    val lower = text.lowercase()
                    if (lower.contains("hey ultron") || lower.contains("ultron")) {
                        listeningForWake = false
                        val command = lower.substringAfter("ultron", "").trim()
                        if (command.contains("camera")) {
                            startCameraMode()
                        } else if (command.isNotEmpty()) {
                            sendMessage(command)
                        } else {
                            viewModelScope.launch { delay(200); startVoice() }
                        }
                    } else {
                        viewModelScope.launch { delay(200); if (_wakeWord.value) startVoice() }
                    }
                } else {
                    sendMessage(text)
                }
            },
            onError = { message ->
                _voicePartial.value = ""
                _voiceListening.value = false
                applyAvatarState()
                if (_handsFree.value || _wakeWord.value) {
                    sttErrors++
                    if (sttErrors <= 3) {
                        viewModelScope.launch {
                            delay(400)
                            if (_handsFree.value || _wakeWord.value) startVoice()
                        }
                    } else {
                        _error.value = "Voice input keeps failing: $message"
                        _handsFree.value = false
                        ANTileService.enabled = false
                        applyAvatarState()
                    }
                } else {
                    _error.value = message
                }
            },
            languageTag = _replyLocale.value
        )
        _voiceListening.value = started
        applyAvatarState()
    }

    fun stopVoice() {
        stt.stop()
        _voiceListening.value = false
        applyAvatarState()
    }

    fun setTtsEnabled(enabled: Boolean) {
        _ttsEnabled.value = enabled
        context.getSharedPreferences("a_n_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("tts_enabled", enabled).apply()
        if (enabled) {
            tts.initialize { ready ->
                if (!ready) _error.value = "Text to speech is not available. Install a voice in Android settings."
            }
        } else {
            tts.stop()
        }
    }

    /**
     * Hands-free mode: avatar is visible, listening restarts automatically,
     * and every answer is spoken aloud. One activation, no repeated taps.
     */
    fun startHandsFree() {
        if (_handsFree.value) return
        sttErrors = 0
        setHandsFree(true)
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }
        handsFreeVoice.speak("Sir, I am Ultron. $greeting. How can I help you?", _replyLocale.value)
        log("Ultron greeted you", "🫡")
    }

    fun setHandsFree(enabled: Boolean) {
        _handsFree.value = enabled
        ANTileService.enabled = enabled
        if (enabled) sttErrors = 0
        if (!enabled) {
            stopVoice()
            tts.stop()
            speakingNow = false
            _avatarVoiceLevel.value = 0f
        } else {
            handsFreeVoice.initialize()
            startVoice()
        }
        applyAvatarState()
        log(if (enabled) "Hands-free mode on" else "Hands-free mode off", "🎙️")
    }

    /** User-controlled autonomous/extreme mode for the avatar. */
    fun setExtremeMode(enabled: Boolean) {
        _extremeMode.value = enabled
        applyAvatarState()
        log(if (enabled) "Extreme mode activated" else "Extreme mode off", "⚡")
    }

    /**
     * Map N_A's existing events to avatar states. No separate chatbot, no new
     * AI path — this only observes state already owned by the app.
     */
    private fun applyAvatarState() {
        val next = when {
            _extremeMode.value -> AvatarState.EXTREME
            speakingNow -> AvatarState.SPEAKING
            _voiceListening.value -> AvatarState.LISTENING
            _isProcessing.value -> if (firstTokenSeen) AvatarState.PROCESSING else AvatarState.THINKING
            else -> AvatarState.IDLE
        }
        if (next != _avatarState.value) _avatarState.value = next
    }

    private fun speak(text: String) {
        val clean = text
            .replace(Regex("```[\\s\\S]*?```"), " code block ")
            .replace(Regex("[*_#`>]"), "")
            .trim()
        if (clean.isNotEmpty()) tts.speak(clean.take(1200))
    }

    // ------------------------------------------------------------------
    // Vision & device tools
    // ------------------------------------------------------------------

    fun refreshDeviceControl() {
        _deviceControlEnabled.value = ANAccessibilityService.isEnabled(context)
    }

    fun readScreen() {
        val service = ANAccessibilityService.instance
        if (service == null) {
            _error.value = "Device control is off. Enable A_N in Settings → Accessibility, " +
                "then come back. This is what lets me read the screen and tap for you."
            _deviceControlEnabled.value = false
            return
        }
        val text = service.readScreenText()
        _screenText.value = if (text.isBlank()) {
            "The current screen has no readable text."
        } else {
            text
        }
        log("Read the screen", "👁️")
    }

    fun takeScreenshot() {
        viewModelScope.launch {
            val service = ANAccessibilityService.instance
            if (service == null) {
                _error.value = "Device control is off. Enable A_N in Settings → Accessibility first."
                return@launch
            }
            val bitmap = withContext(Dispatchers.IO) { service.captureScreenshot() }
            if (bitmap == null) {
                _error.value = "The screenshot could not be captured. Make sure device control is enabled and try again."
                return@launch
            }
            val path = withContext(Dispatchers.IO) { saveBitmap(bitmap) }
            _toolOutput.value = "Screenshot saved to:\n$path"
            log("Took a screenshot", "📸")
        }
    }

    fun recognizeImage(uri: Uri) {
        viewModelScope.launch {
            try {
                _visionText.value = "Reading the image…"
                val bitmap = withContext(Dispatchers.IO) { loadBitmap(uri) }
                if (bitmap == null) {
                    _visionText.value = "That image could not be opened."
                    return@launch
                }
                val text = ocr.recognize(bitmap)
                _visionText.value = text
                log("Read text from an image", "👁️")
            } catch (e: Exception) {
                _visionText.value = null
                _error.value = e.message ?: "Text recognition failed."
            }
        }
    }

    fun explainScreenText() {
        val text = _screenText.value ?: _visionText.value
        if (text.isNullOrBlank()) {
            _error.value = "Read the screen or pick an image first."
            return
        }
        sendMessage("Here is text from my screen. Explain it briefly and tell me what matters:\n\n$text")
    }

    fun runTool(name: String) {
        when (name) {
            "read_screen" -> readScreen()
            "take_screenshot" -> takeScreenshot()
            else -> {
                val result = app.getToolRegistry().executeTool(name, emptyMap())
                _toolOutput.value = if (result.success) {
                    result.data?.toString() ?: "Done."
                } else {
                    "This tool needs more input or a permission: ${result.error}"
                }
            }
        }
    }

    fun clearToolOutput() {
        _toolOutput.value = null
        _screenText.value = null
        _visionText.value = null
    }

    // ------------------------------------------------------------------
    // System status
    // ------------------------------------------------------------------

    private fun startStatsLoop() {
        viewModelScope.launch {
            while (isActive) {
                refreshDeviceControl()
                updateStats()
                delay(3000)
            }
        }
    }

    private fun updateStats() {
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memory = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memory)
            val totalMb = memory.totalMem / (1024 * 1024)
            val usedMb = (memory.totalMem - memory.availMem) / (1024 * 1024)

            val stat = StatFs(context.filesDir.absolutePath)
            val totalGb = stat.totalBytes / 1_000_000_000.0
            val freeGb = stat.availableBytes / 1_000_000_000.0

            var battery = -1
            var charging = false
            try {
                val intent: Intent? = context.registerReceiver(
                    null,
                    IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                )
                if (intent != null) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) battery = (level * 100) / scale
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                }
            } catch (_: Exception) {
            }

            val next = DeviceStats(
                ramUsedMb = usedMb,
                ramTotalMb = totalMb,
                storageUsedGb = totalGb - freeGb,
                storageTotalGb = totalGb,
                batteryPercent = battery,
                charging = charging,
                modelStorageMb = dependencies.installedBytes() / (1024 * 1024)
            )
            // Battery / thermal aware scaling: keep the companion smooth by
            // dropping the avatar renderer before the phone throttles.
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                val thermal = if (android.os.Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else 0
                if (next.batteryPercent in 0..15 && !next.charging || thermal >= PowerManager.THERMAL_STATUS_MODERATE) {
                    if (AvatarSettings.quality.value.scale > 0.5f) AvatarSettings.applyProfile("low")
                }
            } catch (_: Exception) {
            }
            // Only recompose when something actually changed -> smoother UI.
            if (next != _deviceStats.value) _deviceStats.value = next
        } catch (_: Exception) {
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private fun log(action: String, icon: String) {
        _activity.value = (listOf(RecentActivity(now(), action, icon)) + _activity.value).take(8)
    }

    private fun now(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    private fun loadBitmap(uri: Uri): Bitmap? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        return input.use { BitmapFactory.decodeStream(it) }
    }

    private fun saveBitmap(bitmap: Bitmap): String {
        val dir = File(context.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val file = File(dir, "screen_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }

    fun setCollaboration(enabled: Boolean) {
        _collaboration.value = enabled
        if (enabled) {
            CactusEngine.DependencyManagerHolder.instance = dependencies
            CactusEngine.load(dependencies, CactusEngine.toolsJson(app.getToolRegistry().getAllTools()))
            if (!CactusEngine.isReady()) {
                _error.value = "Cactus workers could not start: ${CactusEngine.lastError()}"
            }
        }
        log(if (enabled) "Needle 3 + Mirage collaboration on" else "Collaboration off", "🪡")
    }

    /**
     * Needle 3 is a tool dispatcher, not a chat model. It answers with
     * {"type":"call","function_calls":[{"name":...,"arguments":{...}}],...}
     * or an empty call when nothing needs doing. Only a real, safe tool call is
     * handled here; everything else falls through to Qwen so the user gets a
     * natural-language answer instead of raw JSON on screen.
     */
    private suspend fun bossAnswer(text: String, instruction: String): String? {
        if (!_collaboration.value || !CactusEngine.isReady()) return null
        val raw = CactusEngine.toolCall(text)
        val obj = try {
            org.json.JSONObject(raw)
        } catch (_: Exception) {
            return null
        }
        if (obj.optString("type", "call") != "call") return null
        val calls = obj.optJSONArray("function_calls") ?: return null
        if (calls.length() == 0) return null
        val call = calls.getJSONObject(0)
        val name = call.optString("name", "")
        val tool = app.getToolRegistry().getTool(name) ?: return null
        // The boss acts on its own, so never auto-run a tool that needs approval.
        if (tool.riskLevel != RiskLevel.SAFE) return null
        val argObj = call.optJSONObject("arguments") ?: org.json.JSONObject()
        val args = HashMap<String, Any>()
        argObj.keys().forEach { key -> args[key] = argObj.get(key) }
        val result = app.getToolRegistry().executeTool(name, args)
        val outcome = if (result.success) {
            "Ran $name: ${result.data}"
        } else {
            "$name failed: ${result.error}"
        }
        return try {
            llm.reply("$instruction\n\nTurn this result into a short, natural reply: $outcome", {})
        } catch (_: Exception) {
            null
        }
    }

    private fun replyLanguageFor(text: String): String =
        IndianLanguages.replyLanguage(text, _replyLocale.value).tag

    /** Recall things the user told N_A earlier. */
    fun recallMemory(query: String): String = try {
        val hits = app.getMemoryEngine().searchLongTerm(query, 5)
        if (hits.isEmpty()) "I don't remember anything about that yet."
        else hits.joinToString("\n") { "• " + it.content }
    } catch (_: Exception) {
        "My memory isn't available right now."
    }

    fun readNotifications(): String = ANNotificationListener.recent()

    fun setAutoUpdate(enabled: Boolean) {
        _autoUpdate.value = enabled
        context.getSharedPreferences("a_n_settings", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_update", enabled).apply()
        if (enabled) checkForUpdate()
    }

    fun checkForUpdate() {
        if (_updateUi.value.checking) return
        _updateUi.value = UpdateUi(checking = true, message = "Checking for updates…")
        viewModelScope.launch {
            val release = updater.check()
            if (release == null) {
                _updateUi.value = UpdateUi(message = "Could not reach the update server.")
            } else if (!updater.isNewer(release)) {
                _updateUi.value = UpdateUi(message = "You are up to date (${updater.currentVersion()}).")
            } else {
                _updateUi.value = UpdateUi(
                    message = "Update ${release.tag} available · ${release.size / 1_000_000} MB",
                    release = release
                )
                log("Update ${release.tag} available", "⬆️")
            }
        }
    }

    fun downloadAndInstall() {
        val release = _updateUi.value.release ?: run {
            checkForUpdate()
            return
        }
        if (_updateUi.value.checking) return
        _updateUi.value = _updateUi.value.copy(checking = true, progress = 0, message = "Downloading ${release.tag}…")
        viewModelScope.launch {
            try {
                val file = updater.download(release) { p ->
                    _updateUi.value = _updateUi.value.copy(progress = p)
                }
                _updateUi.value = _updateUi.value.copy(
                    checking = false, progress = 100, message = "Installing ${release.tag}…"
                )
                installApk(file)
            } catch (e: Exception) {
                _updateUi.value = UpdateUi(message = "Update failed: ${e.message ?: "download error"}")
            }
        }
    }

    private fun installApk(file: java.io.File) {
        try {
            if (ShizukuBridge.granted()) {
                val result = ShizukuBridge.run(
                    "cp '${file.absolutePath}' /data/local/tmp/a_n_update.apk && " +
                        "pm install -r -d /data/local/tmp/a_n_update.apk"
                )
                val mismatch = result.contains("INSTALL_FAILED_UPDATE_INCOMPATIBLE") ||
                    result.contains("signatures do not match")
                _updateUi.value = UpdateUi(
                    message = if (mismatch) {
                        "This build is signed with a different key. Tap \"Repair install\" once — your data is backed up and restored."
                    } else {
                        result.take(300)
                    },
                    needsRepair = mismatch
                )
                return
            }
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            _updateUi.value = UpdateUi(message = "Confirm the installation on the next screen.")
        } catch (e: Exception) {
            _updateUi.value = UpdateUi(message = "Could not start install: ${e.message}")
        }
    }

    /**
     * One-time repair when the installed app was signed with a different key:
     * back up app data, uninstall, install the downloaded build and restore.
     * Runs entirely through Shizuku so it survives the app being uninstalled.
     */
    fun repairInstall() {
        val file = updater.apkPath()
        if (!file.exists()) {
            _updateUi.value = UpdateUi(message = "Download the update first, then repair.")
            return
        }
        if (!ShizukuBridge.granted()) {
            _updateUi.value = UpdateUi(message = "Shizuku permission is needed for repair install.")
            return
        }
        _updateUi.value = UpdateUi(checking = true, message = "Repair install: backing up data, reinstalling, restoring…")
        val pkg = context.packageName
        viewModelScope.launch(Dispatchers.IO) {
            val apk = "/data/local/tmp/a_n_repair.apk"
            val backup = "/data/local/tmp/a_n_data_backup.tar"
            val cmd = """
                set -e
                cp '${file.absolutePath}' $apk
                run-as $pkg tar -cf - --exclude=cache . > $backup
                pm uninstall $pkg
                pm install $apk
                cat $backup | run-as $pkg tar -xf -
                pm grant $pkg android.permission.RECORD_AUDIO || true
                pm grant $pkg android.permission.CAMERA || true
                pm grant $pkg android.permission.READ_EXTERNAL_STORAGE || true
                pm grant $pkg android.permission.WRITE_EXTERNAL_STORAGE || true
                appops set $pkg RECORD_AUDIO allow || true
                appops set $pkg CAMERA allow || true
                echo REPAIR_OK
            """.trimIndent()
            val result = ShizukuBridge.run(cmd, 600_000)
            _updateUi.value = UpdateUi(
                message = if (result.contains("REPAIR_OK")) {
                    "Repaired. Reopen the app — your data is restored."
                } else {
                    "Repair failed: ${result.takeLast(300)}"
                }
            )
        }
    }

    fun shizukuStatus(): String = ShizukuBridge.status()

    fun requestShizuku() = ShizukuBridge.requestPermission()

    fun runShell(command: String): String {
        val out = ShizukuBridge.run(command)
        log("Shell: $command", "🐚")
        return out
    }

    fun setWakeWord(enabled: Boolean) {
        _wakeWord.value = enabled
        listeningForWake = enabled
        if (enabled) { handsFreeVoice.initialize(); startVoice() } else stopVoice()
        log(if (enabled) "Wake word 'Hey Ultron' on" else "Wake word off", "🎙️")
    }

    fun startCameraMode() {
        _cameraMode.value = true
        _info.value = "Camera mode on. I can see your hand; use gestures to command me."
        log("Camera mode on", "📷")
    }

    fun stopCameraMode() {
        _cameraMode.value = false
        _gesture.value = "NONE"
    }

    fun onGesture(name: String) {
        _gesture.value = name
        when (name) {
            "OPEN_PALM" -> { stopGeneration(); stopVoice(); _toolOutput.value = "Open palm: paused." }
            "PINCH" -> {
                val service = ANAccessibilityService.instance
                if (service != null) {
                    val m = context.resources.displayMetrics
                    service.click(m.widthPixels / 2f, m.heightPixels / 2f)
                    _toolOutput.value = "Pinch: selected."
                } else _error.value = "Enable device control to use pinch-to-select."
            }
            "THUMBS_UP" -> {
                if (_pendingAction.value != null) confirmPendingAction()
                else _toolOutput.value = "Thumbs up: acknowledged."
            }
            "FIST" -> stopCameraMode()
        }
        log("Gesture: $name", "✋")
    }

    fun addSlot(slot: ToolSlot) { slots.addSlot(slot); _slotPack.value = slots.pack }
    fun removeSlot(id: String) { slots.removeSlot(id); _slotPack.value = slots.pack }
    fun addSkill(skill: SkillSlot) { slots.addSkill(skill); _slotPack.value = slots.pack }
    fun removeSkill(id: String) { slots.removeSkill(id); _slotPack.value = slots.pack }
    fun exportSlots(): String = slots.exportJson()
    fun importSlots(json: String): Boolean {
        val ok = slots.importJson(json)
        if (ok) _slotPack.value = slots.pack
        return ok
    }

    fun runSlot(slot: ToolSlot) {
        if (slot.action == "send_message") {
            _pendingAction.value = PendingAction(slot.id, "Send message with ${slot.app}", slot.params, slot)
        } else executeSlot(slot)
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        executeSlot(action.slot)
    }

    fun cancelPendingAction() { _pendingAction.value = null }

    fun runSkill(skill: SkillSlot) {
        skill.steps.mapNotNull { slots.pack.slots.firstOrNull { s -> s.id == it && s.enabled } }
            .forEach { runSlot(it) }
    }

    private fun executeSlot(slot: ToolSlot) {
        val service = ANAccessibilityService.instance
        when (slot.action) {
            "open_app", "play_song" -> {
                try {
                    val intent = context.packageManager.getLaunchIntentForPackage(slot.app)
                    if (intent != null) {
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        if (slot.action == "play_song" && slot.params.isNotBlank() && service != null) {
                            viewModelScope.launch {
                                delay(900)
                                service.setText(slot.params)
                                delay(350)
                                val played = service.tapText("Play") || service.tapText("Search")
                                _toolOutput.value = if (played) {
                                    "Playing ${slot.params} on ${slot.app}."
                                } else "Opened ${slot.app}; tap the song to play."
                            }
                        } else {
                            _toolOutput.value = "Opened ${slot.app}"
                        }
                    } else _error.value = "${slot.app} is not installed on this phone."
                } catch (e: Exception) { _error.value = e.message ?: "Could not open ${slot.app}" }
            }
            "type_text" -> {
                if (service == null) _error.value = "Enable device control first."
                else _toolOutput.value = if (service.setText(slot.params)) "Typed text" else "No focused text field."
            }
            "click" -> {
                val xy = slot.params.split(",").mapNotNull { it.trim().toFloatOrNull() }
                if (service == null || xy.size < 2) _error.value = "Need x,y coordinates."
                else _toolOutput.value = if (service.click(xy[0], xy[1])) "Tapped" else "Tap failed."
            }
            "swipe" -> {
                val xy = slot.params.split(",").mapNotNull { it.trim().toFloatOrNull() }
                if (service == null || xy.size < 4) _error.value = "Need x1,y1,x2,y2."
                else _toolOutput.value = if (service.swipe(xy[0], xy[1], xy[2], xy[3])) "Swiped" else "Swipe failed."
            }
            "web_answer" -> {
                try {
                    val uri = android.net.Uri.parse("https://www.google.com/search?q=" + android.net.Uri.encode(slot.params))
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    _toolOutput.value = "Searching Google…"
                    viewModelScope.launch {
                        delay(2600)
                        val searchText = service?.readScreenText().orEmpty()
                        if (searchText.isBlank()) {
                            _toolOutput.value = "I opened Google but couldn't read the results. Enable device control and try again."
                        } else {
                            val lang = IndianLanguages.replyLanguage(slot.params, _replyLocale.value)
                            val summary = llm.reply(
                                "These are Google search results:\n$searchText\n\n" +
                                    IndianLanguages.replyInstruction(lang) + " Give only the direct answer, no page dump.",
                                {}
                            )
                            _toolOutput.value = summary.ifBlank { "I couldn't find a clear answer." }
                            if (_handsFree.value) handsFreeVoice.speak(summary, _replyLocale.value)
                        }
                    }
                } catch (e: Exception) { _error.value = e.message ?: "Could not open search." }
            }
            "send_message" -> {
                if (service == null) { _error.value = "Enable device control first."; return }
                try {
                    val intent = context.packageManager.getLaunchIntentForPackage(slot.app)
                    if (intent != null) context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    viewModelScope.launch {
                        delay(700)
                        val typed = service.setText(slot.params)
                        if (!typed) {
                            _toolOutput.value = "No focused text field. Tap the message box first."
                            return@launch
                        }
                        delay(200)
                        // Prefer a dedicated Send button; otherwise tap the keyboard's
                        // Enter/Send key found in the accessibility tree.
                        val sent = service.tapText("Send") ||
                            service.tapText("send") ||
                            service.tapText("Enter") ||
                            service.tapText("Return")
                        _toolOutput.value = if (sent) {
                            "Message sent in ${slot.app}."
                        } else {
                            "Message typed, but I couldn't find a Send or Enter key on the keyboard."
                        }
                    }
                } catch (e: Exception) { _error.value = e.message ?: "Could not send message." }
            }
            "recall_memory" -> {
                _toolOutput.value = recallMemory(slot.params)
            }
            "read_notifications" -> {
                _toolOutput.value = readNotifications()
            }
            "shell" -> {
                _toolOutput.value = runShell(slot.params)
            }
            else -> _error.value = "Unknown slot action: ${slot.action}"
        }
        log("Ran slot ${slot.name}", "🧩")
    }

    fun clearActivity() { _activity.value = emptyList() }

    fun clearError() {
        _error.value = null
    }

    fun clearInfo() {
        _info.value = null
    }

    fun showError(message: String) {
        _error.value = message
    }

    fun dismissToolOutput() {
        _toolOutput.value = null
    }

    override fun onCleared() {
        super.onCleared()
        stt.destroy()
        tts.stop()
        handsFreeVoice.shutdown()
    }
}
