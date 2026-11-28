package ai.antigem.A_N.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Dedicated hands-free voice engine, separate from normal chat TTS.
 * Speaks replies in the language the user spoke; English/Hinglish use a calm,
 * low, slightly slow "Jarvis-style" synthetic profile. On-device only.
 */
class HandsFreeVoiceEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var counter = 0
    private var pending: Pair<String, String>? = null

    var onStart: (() -> Unit)? = null
    var onEnd: (() -> Unit)? = null

    fun initialize(onReady: (Boolean) -> Unit = {}) {
        if (tts != null) {
            onReady(ready)
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { onStart?.invoke() }
                    override fun onDone(utteranceId: String?) { onEnd?.invoke() }
                    override fun onError(utteranceId: String?) { onEnd?.invoke() }
                })
                pending?.let { speak(it.first, it.second) }
                pending = null
            }
            onReady(ready)
        }
    }

    fun speak(text: String, languageTag: String): Locale {
        val locale = safeLocale(languageTag)
        val engine = tts
        if (engine == null || !ready) {
            pending = text to languageTag
            initialize()
            return locale
        }
        val result = try { engine.setLanguage(locale) } catch (_: Exception) { TextToSpeech.LANG_MISSING_DATA }
        val english = locale.language.equals("en", true)
        engine.setPitch(if (english) 0.85f else 0.96f)
        engine.setSpeechRate(if (english) 0.92f else 0.98f)
        val clean = text.replace(Regex("```[\\s\\S]*?```"), " code block ")
            .replace(Regex("[*_#`>]"), "").trim().take(1200)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            try { engine.setLanguage(Locale.ENGLISH) } catch (_: Exception) {}
        }
        val id = "hf_${counter++}"
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
        }, id)
        return locale
    }

    fun stop() { try { tts?.stop() } catch (_: Exception) {} }
    fun shutdown() { try { tts?.shutdown() } catch (_: Exception) {}; tts = null; ready = false }

    private fun safeLocale(tag: String): Locale {
        val lang = tag.substringBefore('-').lowercase()
        val map = mapOf(
            "hi" to "hi", "ur" to "ur", "pa" to "pa", "gu" to "gu", "bn" to "bn",
            "or" to "or", "as" to "as", "ne" to "ne"
        )
        return try {
            Locale.forLanguageTag(map[lang] ?: tag)
        } catch (_: Exception) {
            Locale.ENGLISH
        }
    }
}
