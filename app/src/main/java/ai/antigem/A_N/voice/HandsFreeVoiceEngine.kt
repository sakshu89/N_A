package ai.antigem.A_N.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Dedicated voice engine for hands-free mode — separate from normal chat TTS.
 *
 * It mirrors the language the user spoke, and applies a calm, low-pitched,
 * slightly slower profile (Jarvis-style) for English/Hinglish replies.
 */
class HandsFreeVoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var counter = 0

    var onSpeechStart: (() -> Unit)? = null
    var onSpeechEnd: (() -> Unit)? = null

    private var pending: Pair<String, String>? = null

    fun initialize() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { onSpeechStart?.invoke() }
                    override fun onDone(utteranceId: String?) { onSpeechEnd?.invoke() }
                    override fun onError(utteranceId: String?) { onSpeechEnd?.invoke() }
                })
                pending?.let { speak(it.first, it.second) }
                pending = null
            }
        }
    }

    /** Speak [text] in the language the user used. */
    fun speak(text: String, languageTag: String) {
        if (!ready) {
            pending = text to languageTag
            initialize()
            return
        }
        val engine = tts ?: return
        val locale = safeLocale(languageTag)
        val result = try { engine.setLanguage(locale) } catch (_: Exception) { TextToSpeech.LANG_MISSING_DATA }

        // Jarvis-style profile: calm, low, slightly slow. Only for English/Hinglish;
        // other languages keep their natural voice but still a touch slower.
        val english = locale.language.equals("en", ignoreCase = true)
        val pitch = if (english) 0.82f else 0.94f
        val rate = if (english) 0.92f else 0.97f
        try {
            engine.setPitch(pitch)
            engine.setSpeechRate(rate)
        } catch (_: Exception) {
        }

        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Fall back to system default, never silently speak the wrong language.
            try { engine.setLanguage(Locale.getDefault()) } catch (_: Exception) {}
        }

        engine.stop()
        val id = "ultron_${counter++}"
        val params = Bundle().apply { putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id) }
        try { engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) } catch (_: Exception) {}
    }

    fun stop() {
        try { tts?.stop() } catch (_: Exception) {}
    }

    fun shutdown() {
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
        ready = false
    }

    /** List installed voices for a locale, if the engine exposes them. */
    fun availableVoices(locale: Locale): List<String> = try {
        tts?.voices?.filter { it.locale.language == locale.language }?.map { it.name }.orEmpty()
    } catch (_: Exception) {
        emptyList()
    }

    private fun safeLocale(tag: String): Locale = try {
        if (tag.contains("_")) {
            val parts = tag.split("_")
            Locale(parts[0], parts.getOrNull(1) ?: "")
        } else {
            Locale.forLanguageTag(tag)
        }
    } catch (_: Exception) {
        Locale.getDefault()
    }
}
