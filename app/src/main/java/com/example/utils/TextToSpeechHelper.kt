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
        } catch (e: Throwable) {
            Log.e("TTSHelper", "Failed to initialize TextToSpeech", e)
            tts = null
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            try {
                tts?.language = Locale.US
            } catch (e: Throwable) {
                Log.e("TTSHelper", "Failed to set default language on initialization", e)
            }
            pendingText?.let {
                speak(it)
                pendingText = null
            }
        } else {
            Log.e("TTSHelper", "Initialization failed with status $status")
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

        try {
            tts?.let {
                it.language = locale
                it.setSpeechRate(speed)
                it.speak(text, TextToSpeech.QUEUE_FLUSH, null, "MediMindTTS")
            }
        } catch (e: Throwable) {
            Log.e("TTSHelper", "Failed to speak text: $text", e)
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Throwable) {
            Log.e("TTSHelper", "Failed to stop TTS", e)
        }
    }

    fun shutdown() {
        try {
            tts?.shutdown()
        } catch (e: Throwable) {
            Log.e("TTSHelper", "Failed to shutdown TTS", e)
        }
    }
}
