package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

class SpeechManager(
    private val context: Context,
    private val onTtsInitComplete: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsReady = false

    // State callbacks
    var onSpeechPartialResult: ((String) -> Unit)? = null
    var onSpeechVolumeChanged: ((Float) -> Unit)? = null
    var onSpeakingStarted: (() -> Unit)? = null
    var onSpeakingFinished: (() -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
            initSpeechRecognizer()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error initializing Speeches", e)
        }
    }

    private fun initSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        } else {
            Log.w("SpeechManager", "Speech recognition is not available on this device")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.getDefault())
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("SpeechManager", "Language not supported or missing data")
                isTtsReady = false
                onTtsInitComplete(false)
            } else {
                isTtsReady = true
                Log.d("SpeechManager", "TTS is successfully initialized")
                setupTtsProgressListener()
                onTtsInitComplete(true)
            }
        } else {
            Log.e("SpeechManager", "TTS initialization failed")
            isTtsReady = false
            onTtsInitComplete(false)
        }
    }

    private fun setupTtsProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onSpeakingStarted?.invoke()
            }

            override fun onDone(utteranceId: String?) {
                onSpeakingFinished?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onSpeakingFinished?.invoke()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                onSpeakingFinished?.invoke()
            }
        })
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (speechRecognizer == null) {
            // Re-attempt initialisation if it was null
            initSpeechRecognizer()
        }

        if (speechRecognizer == null) {
            onError("Speech recognition service is unavailable on this system module.")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onSpeechPartialResult?.invoke("Listening...")
            }

            override fun onBeginningOfSpeech() {
                onSpeechPartialResult?.invoke("Hearing...")
            }

            override fun onRmsChanged(rmsdB: Float) {
                // Normalize rmsdB (typically returns -2 to 10 or more) to a 0.0 to 1.0 range
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                onSpeechVolumeChanged?.invoke(normalized)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                onSpeechVolumeChanged?.invoke(0f)
            }

            override fun onError(error: Int) {
                onSpeechVolumeChanged?.invoke(0f)
                val message = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client-side error"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                    SpeechRecognizer.ERROR_NETWORK -> "Network error"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech matching detected"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech server is busy"
                    SpeechRecognizer.ERROR_SERVER -> "AI response processing error"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech input timeout"
                    else -> "Voice sensor offline"
                }
                onError(message)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onResult(matches[0])
                } else {
                    onError("No speech matching captured")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    onSpeechPartialResult?.invoke(matches[0])
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            onError("Voice capture failed: ${e.localizedMessage}")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            onSpeechVolumeChanged?.invoke(0f)
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error stopping listening", e)
        }
    }

    fun speak(
        text: String,
        emotion: String,
        customPitch: Float? = null,
        customSpeed: Float? = null
    ) {
        if (!isTtsReady || tts == null) {
            Log.w("SpeechManager", "TTS not initialized, skipping speech")
            onSpeakingFinished?.invoke()
            return
        }

        // Adjust voice tone characteristics based on Vieron's emotion config
        val pitch = customPitch ?: when (emotion.uppercase()) {
            "HAPPY" -> 1.15f
            "SAD" -> 0.85f
            "SURPRISED" -> 1.25f
            "THINKING" -> 0.95f
            "EXCITED" -> 1.35f
            "SLEEP" -> 0.70f
            else -> 1.0f
        }

        val speechRate = customSpeed ?: when (emotion.uppercase()) {
            "HAPPY" -> 1.05f
            "SAD" -> 0.75f
            "SURPRISED" -> 1.20f
            "THINKING" -> 0.85f
            "EXCITED" -> 1.30f
            "SLEEP" -> 0.60f
            else -> 1.0f
        }

        try {
            tts?.setPitch(pitch)
            tts?.setSpeechRate(speechRate)

            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "vieron_speech_" + System.currentTimeMillis())
            }

            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, "vieron_speech")
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error during TTS playback", e)
            onSpeakingFinished?.invoke()
        }
    }

    fun stopSpeaking() {
        try {
            if (isTtsReady) {
                tts?.stop()
                onSpeakingFinished?.invoke()
            }
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error stopping TTS playback", e)
        }
    }

    fun destroy() {
        try {
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("SpeechManager", "Error shutting down speech engines", e)
        }
    }
}
