package com.dhruv.volumetweak

import android.content.Context
import android.os.BatteryManager
import android.speech.tts.TextToSpeech
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AudioPromptHelper(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var isInitializing = false
    private var pendingSpeech: String? = null

    override fun onInit(status: Int) {
        isInitializing = false
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            isTtsReady = true
            LogBuffer.log("[TTS] Audio prompts engine ready")
            pendingSpeech?.let { text ->
                pendingSpeech = null
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "VolumeTweakAudioPrompt")
                LogBuffer.log("[TTS] Spoke: \"$text\"")
            }
        } else {
            pendingSpeech = null
            LogBuffer.log("[TTS] Init failed with code $status")
        }
    }

    fun speakTime() {
        try {
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val timeStr = timeFormat.format(Date())
            speak("It's $timeStr")
        } catch (e: Exception) {
            LogBuffer.log("[TTS] Time speak error: ${e.message}")
        }
    }

    fun speakBattery() {
        try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (level >= 0) {
                speak("Battery is at $level percent")
            } else {
                speak("Battery level unavailable")
            }
        } catch (e: Exception) {
            LogBuffer.log("[TTS] Battery speak error: ${e.message}")
        }
    }

    fun speakTrackInfo(title: String?, artist: String?) {
        if (!title.isNullOrBlank()) {
            val text = if (!artist.isNullOrBlank()) {
                "Now playing $title by $artist"
            } else {
                "Now playing $title"
            }
            speak(text)
        } else {
            speak("No track currently playing")
        }
    }

    fun speakNotification(text: String?) {
        if (!text.isNullOrBlank()) {
            speak(text)
        } else {
            speak("No recent notifications")
        }
    }

    fun speak(text: String) {
        if (isTtsReady && tts != null) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "VolumeTweakAudioPrompt")
            LogBuffer.log("[TTS] Spoke: \"$text\"")
        } else {
            pendingSpeech = text
            if (!isInitializing) {
                isInitializing = true
                LogBuffer.log("[TTS] Lazy-initializing engine...")
                try {
                    tts = TextToSpeech(context.applicationContext, this)
                } catch (e: Exception) {
                    isInitializing = false
                    pendingSpeech = null
                    LogBuffer.log("[TTS] Init error: ${e.message}")
                }
            }
        }
    }

    fun shutdown() {
        try {
            pendingSpeech = null
            isInitializing = false
            tts?.stop()
            tts?.shutdown()
            tts = null
            isTtsReady = false
        } catch (e: Exception) {
            // Ignore
        }
    }
}
