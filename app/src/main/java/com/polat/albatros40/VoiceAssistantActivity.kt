package com.polat.albatros40

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.widget.Toast
import java.util.Locale

/**
 * Voice UI is hosted independently from MainActivity. The home activity remains visible
 * behind this translucent activity; no legacy TV/radio layout is inflated.
 */
class VoiceAssistantActivity : Activity() {
    private var recognizer: SpeechRecognizer? = null
    private var dialog: AlertDialog? = null
    private var message: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.decorView.setBackgroundColor(Color.TRANSPARENT)
        showListening("DİNLİYORUM…")
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showListening("Bu cihazda ses tanıma kullanılamıyor.")
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 4107)
        } else startListening()
    }

    private fun showListening(text: String) {
        if (dialog == null) {
            val panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(34, 28, 34, 28)
                setBackgroundColor(Color.rgb(8, 29, 52))
            }
            panel.addView(TextView(this).apply {
                this.text = "🎙"
                textSize = 54f
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(0, 205, 255))
            })
            message = TextView(this).apply {
                textSize = 19f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 12, 0, 0)
            }
            panel.addView(message)
            dialog = AlertDialog.Builder(this).setView(panel).setCancelable(true)
                .setNegativeButton("İPTAL") { _, _ -> finish() }.create()
            dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
            dialog?.setOnCancelListener { finish() }
            dialog?.show()
            dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        message?.text = text
    }

    private fun startListening() {
        runCatching {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
                sr.setRecognitionListener(object : android.speech.RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { showListening("DİNLİYORUM…") }
                    override fun onBeginningOfSpeech() { showListening("SENİ DİNLİYORUM…") }
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { showListening("KOMUTUN İŞLENİYOR…") }
                    override fun onError(error: Int) {
                        showListening("Ses algılanamadı. Tekrar dene.")
                        finish()
                    }
                    override fun onResults(results: Bundle?) {
                        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (phrase.isNullOrBlank()) {
                            showListening("Komut anlaşılmadı.")
                            finish()
                        } else dispatch(phrase)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                }
                sr.startListening(request)
            }
        }.onFailure {
            Toast.makeText(this, "Sesli asistan başlatılamadı: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun dispatch(phrase: String) {
        val command = VoiceCommandPolicy.parse(phrase)
        if (command == null) {
            showListening("Komut anlaşılmadı: $phrase")
            finish()
            return
        }
        val target = when (command.action) {
            VoiceCommandPolicy.Action.HOME -> null
            VoiceCommandPolicy.Action.OPEN_FIRST_TV,
            VoiceCommandPolicy.Action.OPEN_TV_NAMED -> Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_MEDIA_SCREEN, true)
                .putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, false)
            VoiceCommandPolicy.Action.OPEN_FIRST_RADIO,
            VoiceCommandPolicy.Action.OPEN_RADIO_NAMED -> Intent(this, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_MEDIA_SCREEN, true)
                .putExtra(MainActivity.EXTRA_OPEN_RADIO_MODE, true)
            VoiceCommandPolicy.Action.OPEN_YOUTUBE_FILM -> Intent(this, YoutubePlayerActivity::class.java)
                .putExtra(YoutubePlayerActivity.EXTRA_MUSIC_MODE, false)
            VoiceCommandPolicy.Action.OPEN_YOUTUBE_MUSIC -> Intent(this, YoutubePlayerActivity::class.java)
                .putExtra(YoutubePlayerActivity.EXTRA_MUSIC_MODE, true)
            VoiceCommandPolicy.Action.OPEN_NAVIGATION -> Intent(this, MapActivity::class.java)
            VoiceCommandPolicy.Action.OPEN_WEB -> Intent(this, WebBrowserActivity::class.java)
            else -> null
        }
        finish()
        if (target != null) startActivity(target)
        else if (command.action != VoiceCommandPolicy.Action.HOME) {
            Toast.makeText(this, "Bu komut için ilgili ekranı aç.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 4107 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startListening()
        else finish()
    }

    override fun onDestroy() {
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        dialog?.dismiss()
        dialog = null
        super.onDestroy()
    }
}
