package ai.antigem.A_N.voice

import android.content.Context
import android.media.AudioRecord
import android.media.AudioTrack

/**
 * Voice Engine - handles STT (Speech-to-Text) and TTS (Text-to-Speech).
 * Supports streaming audio, voice activity detection, and synthesis.
 */
data class VoiceResult(
    val text: String,
    val confidence: Float,
    val isFinal: Boolean,
    val timestamp: Long
)

data class TTSResult(
    val success: Boolean,
    val audioData: ByteArray?,
    val error: String?,
    val durationMs: Long
)

/**
 * Speech-to-Text provider.
 * Candidates: Whisper Tiny, Parakeet, other edge models.
 */
interface STTProvider {
    fun startListening(onResult: (VoiceResult) -> Unit): Boolean
    fun stopListening(): Boolean
    fun transcribe(audioData: ByteArray): VoiceResult
    fun shutdown()
}

/**
 * Text-to-Speech provider.
 * Candidates: Kokoro, Piper, other edge models.
 */
interface TTSProvider {
    fun speak(text: String, onComplete: () -> Unit): Boolean
    fun synthesize(text: String): TTSResult
    fun stop(): Boolean
    fun shutdown()
}

/**
 * Voice Manager - coordinates STT and TTS.
 */
class VoiceManager(private val context: Context) {

    private var sttProvider: STTProvider? = null
    private var ttsProvider: TTSProvider? = null
    private var isListening = false

    fun setSTTProvider(provider: STTProvider) {
        sttProvider = provider
    }

    fun setTTSProvider(provider: TTSProvider) {
        ttsProvider = provider
    }

    fun startListening(onResult: (VoiceResult) -> Unit): Boolean {
        isListening = true
        return sttProvider?.startListening(onResult) ?: false
    }

    fun stopListening(): Boolean {
        isListening = false
        return sttProvider?.stopListening() ?: false
    }

    fun speak(text: String, onComplete: () -> Unit): Boolean {
        return ttsProvider?.speak(text, onComplete) ?: false
    }

    fun stopSpeech(): Boolean {
        return ttsProvider?.stop() ?: false
    }

    fun isListening(): Boolean {
        return isListening
    }

    companion object {
        @Volatile private var instance: VoiceManager? = null
        fun getInstance(context: Context): VoiceManager {
            return instance ?: synchronized(this) {
                instance ?: VoiceManager(context.applicationContext).also { instance = it }
            }
        }
    }
}