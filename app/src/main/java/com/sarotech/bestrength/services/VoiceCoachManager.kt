package com.sarotech.bestrength.services

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceCoachManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ready = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("en", "IN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            tts?.setSpeechRate(1.02f)
            ready = true
        }
    }

    fun speak(message: String) {
        if (ready) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "bs_coach_${System.currentTimeMillis()}")
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
