package com.zimchat.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.Toast
import java.util.Locale

class JarvisActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var face: ImageView
    private lateinit var webView: WebView
    private lateinit var tts: TextToSpeech
    private lateinit var speech: SpeechRecognizer
    private var isAwake = false
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        setContentView(R.layout.activity_jarvis)

        face = findViewById(R.id.jarvis_face)
        webView = findViewById(R.id.jarvis_webview)
        face.setImageResource(R.drawable.jarvis_face)

        webView.webViewClient = WebViewClient()
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.loadUrl("https://chat.openai.com")

        tts = TextToSpeech(this, this)
        startListening()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            ttsReady = true
        }
    }

    private fun speak(text: String) {
        if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun startListening() {
        speech = SpeechRecognizer.createSpeechRecognizer(this)
        speech.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.get(0) ?: ""
                val lower = heard.lowercase()
                if (!isAwake) {
                    if (lower.contains("wake up")) {
                        isAwake = true
                        face.startAnimation(AnimationUtils.loadAnimation(this@JarvisActivity, R.anim.pulse))
                        speak("Yes sir, I am awake. How can I help you?")
                        Toast.makeText(this@JarvisActivity, "JARVIS AWAKE", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    if (lower.contains("sleep") || lower.contains("go to sleep")) {
                        isAwake = false
                        face.clearAnimation()
                        speak("Going to sleep sir.")
                    } else if (lower.isNotEmpty()) {
                        speak("You said $heard")
                    }
                }
                startListeningAgain()
            }
            override fun onError(error: Int) { startListeningAgain() }
            override fun onReadyForSpeech(p: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(e: Int, p: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
        speech.startListening(intent)
    }

    private fun startListeningAgain() {
        try { speech.destroy() } catch (e: Exception) {}
        face.postDelayed({ startListening() }, 500)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { speech.destroy() } catch (e: Exception) {}
        try { tts.shutdown() } catch (e: Exception) {}
    }
}
