package com.zimchat.app

import android.app.Activity
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.Toast
import java.util.Locale

class JarvisActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var face: ImageView
    private lateinit var webView: WebView
    private lateinit var tts: TextToSpeech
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
        // FIX: Allow Mic inside WebView - this was blocking it!
        webView.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { request.grant(request.resources) }
            }
        }
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.addJavascriptInterface(VoiceBridge(), "Android")
        webView.loadUrl("file:///android_asset/Jarvis_voice.html")

        tts = TextToSpeech(this, this)
        face.postDelayed({ speak("Jarvis ready for this phone. Tap the mic button and say wake up") }, 2000)
    }

    inner class VoiceBridge {
        @JavascriptInterface
        fun onHeard(heard: String) {
            runOnUiThread { Toast.makeText(this@JarvisActivity, "Heard: $heard", Toast.LENGTH_LONG).show() }
        }
        @JavascriptInterface
        fun onWake() {
            runOnUiThread {
                isAwake = true
                face.startAnimation(AnimationUtils.loadAnimation(this@JarvisActivity, R.anim.pulse))
                speak("Yes sir, I am awake. How can I help you?")
                Toast.makeText(this@JarvisActivity, "JARVIS AWAKE", Toast.LENGTH_SHORT).show()
            }
        }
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

    override fun onDestroy() {
        super.onDestroy()
        try { tts.shutdown() } catch (e: Exception) {}
    }
}
