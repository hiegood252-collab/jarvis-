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
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.Toast
import java.util.Locale

class JarvisActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var face: ImageView
    private lateinit var webView: WebView
    private lateinit var tts: TextToSpeech
    private lateinit var recognizer: SpeechRecognizer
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
        webView.addJavascriptInterface(VoiceBridge(), "Android")
        webView.loadUrl("file:///android_asset/Jarvis_voice.html")

        tts = TextToSpeech(this, this)
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { runJS("setStatus('Listening... Speak now')") }
            override fun onResults(r: Bundle?) {
                val heard = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                runJS("setStatus('Heard: $heard')")
                Toast.makeText(this@JarvisActivity, "Heard: $heard", Toast.LENGTH_LONG).show()
                if (heard.lowercase().contains("wake up")) {
                    face.startAnimation(AnimationUtils.loadAnimation(this@JarvisActivity, R.anim.pulse))
                    speak("Yes sir, I am awake. How can I help you?")
                    Toast.makeText(this@JarvisActivity, "JARVIS AWAKE", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onError(e: Int) { runJS("setStatus('Error: $e - Tap again')") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        face.postDelayed({ speak("Jarvis ready for this phone. Tap the mic button and say wake up") }, 2000)
    }

    inner class VoiceBridge {
        @JavascriptInterface
        fun startListening() {
            runOnUiThread {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
                try { recognizer.startListening(intent) } catch(e: Exception) { Toast.makeText(this@JarvisActivity, "Mic error: ${e.message}", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    private fun runJS(js: String) { runOnUiThread { webView.evaluateJavascript("javascript:$js", null) } }
    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) { tts.language = Locale.US; ttsReady = true } }
    private fun speak(text: String) { if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null) }
    override fun onDestroy() { super.onDestroy(); try { recognizer.destroy(); tts.shutdown() } catch(e: Exception) {} }
}
