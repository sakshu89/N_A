package ai.antigem.A_N.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Speech input through Android's own recogniser.
 *
 * This is a real on-device capability: when the language pack is installed it
 * works with no network. The app never records audio itself; the system service
 * does the work and returns text.
 */
class AndroidStt(private val context: Context) {

    private var recognizer: SpeechRecognizer? = null
    private var onPartial: ((String) -> Unit)? = null
    private var onFinal: ((String, String) -> Unit)? = null
    private var onError: ((String) -> Unit)? = null

    fun isAvailable(): Boolean = try {
        SpeechRecognizer.isRecognitionAvailable(context)
    } catch (_: Exception) {
        false
    }

    fun start(
        onPartial: (String) -> Unit,
        onFinal: (String, String) -> Unit,
        onError: (String) -> Unit,
        languageTag: String? = null
    ): Boolean {
        if (!isAvailable()) {
            onError("Speech recognition is not available on this device. Install a voice input service in system settings.")
            return false
        }
        stop()
        this.onPartial = onPartial
        this.onFinal = onFinal
        this.onError = onError

        return try {
            val created = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = created
            created.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {
                    partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.let { onPartial(it) }
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                    val lang = results?.getString(RecognizerIntent.EXTRA_LANGUAGE)
                        ?: Locale.getDefault().toLanguageTag()
                    if (text.isNullOrEmpty()) {
                        onError("I didn't catch that. Try again.")
                    } else {
                        onFinal(text, lang)
                    }
                    cleanup()
                }

                override fun onError(error: Int) {
                    onError(describe(error))
                    cleanup()
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag ?: Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag ?: Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200)
            }
            created.startListening(intent)
            true
        } catch (e: Exception) {
            onError(e.message ?: "Could not start speech recognition")
            cleanup()
            false
        }
    }

    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    fun destroy() {
        stop()
        cleanup()
    }

    private fun cleanup() {
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    private fun describe(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Speech recogniser client error."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
        SpeechRecognizer.ERROR_NETWORK -> "Speech recognition needs a network connection on this device."
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech recognition timed out."
        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Try again."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech recogniser is busy. Try again."
        SpeechRecognizer.ERROR_SERVER -> "The speech service returned an error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "I didn't hear anything."
        else -> "Speech recognition error ($error)."
    }
}

/**
 * Speech output through Android's text-to-speech engine.
 */
class AndroidTts(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var utteranceCount = 0
    var onSpeechStart: (() -> Unit)? = null
    var onSpeechEnd: (() -> Unit)? = null

    fun initialize(onReady: (Boolean) -> Unit = {}) {
        if (tts != null) {
            onReady(ready)
            return
        }
        tts = TextToSpeech(context) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                try {
                    tts?.language = Locale.getDefault()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onSpeechStart?.invoke()
                        }
                        override fun onDone(utteranceId: String?) {
                            onSpeechEnd?.invoke()
                        }
                        override fun onError(utteranceId: String?) {
                            onSpeechEnd?.invoke()
                        }
                    })
                } catch (_: Exception) {
                }
                pending?.let { speak(it) }
                pending = null
            }
            onReady(ready)
        }
    }

    fun isReady(): Boolean = ready

    fun speak(text: String) {
        val engine = tts
        if (engine == null || !ready) {
            pending = text
            initialize()
            return
        }
        try {
            engine.stop()
            val id = "a_n_reply_${utteranceCount++}"
            val params = android.os.Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, id)
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id)
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ready = false
    }
}
