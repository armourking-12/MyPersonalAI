package com.duddletech.mypersonalai

import android.app.Application
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.*
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.*
import java.util.*

class AiViewModel(application: Application) : AndroidViewModel(application) {

    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    var isMaleVoice by mutableStateOf(true)

    var responseText by mutableStateOf("VISHAL CORE: Human TTS Mode")
    var isListening by mutableStateOf(false)
    var isThinking by mutableStateOf(false)
    var volumeLevel by mutableStateOf(0f)

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val prefs: SharedPreferences = application.getSharedPreferences("vishal_core", Application.MODE_PRIVATE)

    init {
        viewModelScope.launch(Dispatchers.Main) {
            setupTTS(application)
            setupSpeechRecognizer(application)
            autoOpenVoiceDownload()
        }
    }

    // Automatically open voice download on first launch
    private fun autoOpenVoiceDownload() {
        if (prefs.getBoolean("voices_auto_opened", false)) return

        viewModelScope.launch(Dispatchers.Main) {
            delay(800)
            downloadHighQualityVoices()
            prefs.edit().putBoolean("voices_auto_opened", true).apply()
        }
    }

    // Public so MainActivity can call it
    fun downloadHighQualityVoices() {
        try {
            val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
            Log.d("VISHAL_CORE", "Voice download screen opened automatically")
        } catch (e: Exception) {
            Log.e("VISHAL_CORE", "Voice download failed: ${e.message}")
            Toast.makeText(getApplication(), "Opening voice download screen...", Toast.LENGTH_LONG).show()
        }
    }

    // =====================================================
    // GEMINI → HUMAN TTS
    // =====================================================

    fun askAi(userPrompt: String) {
        viewModelScope.launch(Dispatchers.IO) {
            isThinking = true

            try {
                withContext(Dispatchers.Main) { responseText = "Thinking..." }

                val fullPrompt = """
                    Respond to the following user message in the same language as the message.
                    User: $userPrompt
                    
                    After your response, add exactly one line in this format: LANGUAGE: <ISO code>
                    where <ISO code> is the 2-letter language code (e.g., en, hi, es, fr).
                    Do not add any other text after the LANGUAGE line.
                """.trimIndent()

                val result = generativeModel.generateContent(fullPrompt)
                val fullText = result.text ?: "Core active. LANGUAGE: en"

                val lines = fullText.split("\n")
                val aiResponseBuilder = StringBuilder()
                var detectedLanguage = "en"

                for (line in lines) {
                    if (line.startsWith("LANGUAGE: ")) {
                        val langCode = line.removePrefix("LANGUAGE: ").trim().lowercase()
                        if (langCode.length == 2) detectedLanguage = langCode
                        break
                    } else {
                        if (aiResponseBuilder.isNotEmpty()) aiResponseBuilder.append("\n")
                        aiResponseBuilder.append(line)
                    }
                }

                val aiResponse = aiResponseBuilder.toString().trim()

                withContext(Dispatchers.Main) {
                    responseText = aiResponse
                }

                speakWithHumanTTS(aiResponse, detectedLanguage)

            } catch (e: Exception) {
                Log.e("VISHAL_CORE", "AI Error: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    responseText = "System busy: ${e.message}"
                    isThinking = false
                }
            }
        }
    }

    private fun setupTTS(app: Application) {
        tts = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }

    private fun speakWithHumanTTS(text: String, language: String) {
        if (text.isBlank() || tts == null) {
            isThinking = false
            return
        }

        val locale = when (language) {
            "hi" -> Locale("hi", "IN")
            "ta" -> Locale("ta", "IN")
            "te" -> Locale("te", "IN")
            "bn" -> Locale("bn", "IN")
            else -> Locale.US
        }

        tts?.language = locale

        val bestVoice = findBestVoiceForGender(locale)
        if (bestVoice != null) tts?.voice = bestVoice

        tts?.setSpeechRate(1.05f)
        tts?.setPitch(if (isMaleVoice) 0.92f else 1.08f)

        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vishal_core")
        isThinking = false
    }

    private fun findBestVoiceForGender(locale: Locale): Voice? {
        val voices = tts?.voices ?: return null
        val isMale = isMaleVoice

        val maleKeywords = listOf("male", "arjun", "madhur", "ravi", "david", "raj")
        val femaleKeywords = listOf("female", "swara", "neerja", "priya", "samantha", "karen", "aishwarya")

        val keywords = if (isMale) maleKeywords else femaleKeywords

        voices.firstOrNull { v ->
            v.locale.language == locale.language && keywords.any { v.name.lowercase().contains(it) }
        }?.let { return it }

        voices.firstOrNull { v -> v.locale.language == locale.language }?.let { return it }

        return null
    }

    private fun setupSpeechRecognizer(app: Application) {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(app)

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { responseText = "Listening..." }
            override fun onRmsChanged(rmsdB: Float) { volumeLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onEndOfSpeech() { isListening = false; volumeLevel = 0f }
            override fun onError(error: Int) {
                Log.e("VISHAL_CORE", "STT Error: $error")
                isListening = false
                responseText = "Voice Error: $error"
            }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.get(0) ?: ""
                if (text.isNotEmpty()) askAi(text)
            }

            override fun onBeginningOfSpeech() {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    fun startListening() {
        stopAi()
        isListening = true

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e("VISHAL_CORE", "Start listening failed: ${e.message}", e)
            isListening = false
        }
    }

    fun stopAi() {
        tts?.stop()
        speechRecognizer?.stopListening()
        isListening = false
        isThinking = false
        volumeLevel = 0f
    }

    override fun onCleared() {
        super.onCleared()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}