package com.example.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class TextToSpeechHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingText: String? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e("TTSHelper", "Failed to initialize TextToSpeech", e)
            tts = null
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts?.language = Locale.US
            pendingText?.let {
                speak(it)
                pendingText = null
            }
        } else {
            Log.e("TTSHelper", "Initialization failed")
        }
    }

    fun speak(text: String, langCode: String = "en", speed: Float = 1.0f) {
        if (!isInitialized) {
            pendingText = text
            return
        }

        val locale = when (langCode.lowercase()) {
            "hi" -> Locale("hi", "IN")
            "te" -> Locale("te", "IN")
            else -> Locale.US
        }

        tts?.let {
            it.language = locale
            it.setSpeechRate(speed)
            it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "MediMindTTS")
        }
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.shutdown()
    }
}
