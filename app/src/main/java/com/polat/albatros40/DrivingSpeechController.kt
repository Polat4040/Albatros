package com.polat.albatros40

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Small Turkish TTS adapter owned by the foreground driving-monitor service. */
internal class DrivingSpeechController(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change != AudioManager.AUDIOFOCUS_GAIN) {
            activeUtteranceId = null
            engine?.stop()
            abandonFocus()
        }
    }
    private var engine: TextToSpeech? = TextToSpeech(appContext, this)
    private var ready = false
    private var destroyed = false
    private var pendingText: String? = null
    private var focusRequest: AudioFocusRequest? = null
    private var activeUtteranceId: String? = null
    private var utteranceSequence = 0L

    override fun onInit(status: Int) {
        if (destroyed || status != TextToSpeech.SUCCESS) return
        val tts = engine ?: return
        val locale = Locale("tr", "TR")
        val availability = tts.isLanguageAvailable(locale)
        if (availability < TextToSpeech.LANG_AVAILABLE) return
        if (tts.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) return
        tts.setAudioAttributes(attributes)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = finishUtterance(utteranceId)
            override fun onError(utteranceId: String?) = finishUtterance(utteranceId)
            override fun onStop(utteranceId: String?, interrupted: Boolean) =
                finishUtterance(utteranceId)
        })
        ready = true
        pendingText?.also {
            pendingText = null
            speakNow(it)
        }
    }

    fun speak(text: String) {
        if (destroyed || text.isBlank()) return
        if (!ready) {
            pendingText = text
            return
        }
        speakNow(text)
    }

    private fun speakNow(text: String) {
        if (!requestFocus()) return
        utteranceSequence += 1L
        val utteranceId = "albatros-${SystemClock.elapsedRealtime()}-$utteranceSequence"
        activeUtteranceId = utteranceId
        val result = engine?.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            utteranceId
        ) ?: TextToSpeech.ERROR
        if (result == TextToSpeech.ERROR) finishUtterance(utteranceId)
    }

    /**
     * QUEUE_FLUSH can complete an older utterance after a newer one has started.
     * Only the currently active utterance may release the shared audio focus.
     */
    private fun finishUtterance(utteranceId: String?) {
        if (utteranceId == null || utteranceId != activeUtteranceId) return
        activeUtteranceId = null
        abandonFocus()
    }

    private fun requestFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener)
                .setWillPauseWhenDucked(false)
                .build()
            focusRequest = request
            audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.also(audioManager::abandonAudioFocusRequest)
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusListener)
        }
    }

    fun shutdown() {
        if (destroyed) return
        destroyed = true
        pendingText = null
        activeUtteranceId = null
        abandonFocus()
        engine?.stop()
        engine?.shutdown()
        engine = null
    }
}
