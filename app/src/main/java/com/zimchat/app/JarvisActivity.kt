package com.zimchat.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

class JarvisActivity : AppCompatActivity() {

    private lateinit var face: ImageView
    private lateinit var webView: WebView
    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isAwake = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        setContentView(R.layout.activity_jarvis)

        face = findViewById(R.id.jarvisFace)
        webView = findViewById(R.id.jarvisWeb)

        webView.webViewClient = WebViewClient()
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        val pulse = AnimationUtils.loadAnimation(this, R.anim.pulse)
        face.startAnimation(pulse)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
                tts.setSpeechRate(0.95f)
                tts.setPitch(0.85f)
                speak("Hello sir. I am ZimChat. Say hey ZimChat when you need me.")
            }
        }

        face.setOnClickListener {
            if (!isAwake) {
                wakeUp()
            } else {
                listenOnce()
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }

        try {
            val s = Intent(this, JarvisService::class.java)
            ContextCompat.startForegroundService(this, s)
        } catch (e: Exception) { }
    }

    fun speak(text: String) {
        if (::tts.isInitialized) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
        }
    }

    fun wakeUp() {
        isAwake = true
        val glow = AnimationUtils.loadAnimation(this, R.anim.pulse_fast)
        face.startAnimation(glow)
        speak("Yes sir. What do you want to do?")
        listenOnce()
    }

    fun goToSleep() {
        isAwake = false
        val pulse = AnimationUtils.loadAnimation(this, R.anim.pulse)
        face.startAnimation(pulse)
        backToFace()
    }

    fun listenOnce() {
        if (isListening) return
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            recognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() { isListening = true }
                override fun onRmsChanged(v: Float) {}
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() { isListening = false }
                override fun onError(e: Int) { isListening = false }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val heard = list?.firstOrNull() ?: return
                    handleCommand(heard)
                }
                override fun onPartialResults(p: Bundle?) {}
                override fun onEvent(a: Int, b: Bundle?) {}
            })
            recognizer?.startListening(intent)
        }
    }

    fun handleCommand(raw: String) {
        val cmd = raw.lowercase(Locale.ROOT)
        when {
            cmd.contains("hey zimchat") || cmd.contains("wake up") -> {
                wakeUp()
                return
            }
            cmd.contains("open google") -> {
                val query = cmd.replace("open google", "").replace("search for", "").replace("search", "").trim()
                if (query.isEmpty()) {
                    speak("What do you want to search for, sir?")
                    listenOnce()
                } else {
                    openGoogleInside(query)
                }
                return
            }
            cmd.contains("search") -> {
                val query = cmd.replace("search for", "").replace("search", "").trim()
                if (query.isNotEmpty()) openGoogleInside(query)
                return
            }
            cmd.contains("go home") || cmd.contains("close google") || cmd.contains("back") -> {
                backToFace()
                speak("Back home, sir.")
                return
            }
            cmd.contains("sleep") || cmd.contains("goodbye") -> {
                speak("Going to sleep, sir. Say hey ZimChat to wake me.")
                goToSleep()
                return
            }
            cmd.contains("time") -> {
                val time = java.text.SimpleDateFormat("h:mm a", Locale.US).format(Date())
                speak("It is $time, sir.")
                return
            }
            else -> {
                if (isAwake) openGoogleInside(cmd)
            }
        }
    }

    fun openGoogleInside(query: String) {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        webView.visibility = View.VISIBLE
        face.visibility = View.GONE
        webView.loadUrl("https://www.google.com/search?q=$encoded")
        speak("Searching for $query, sir.")
    }

    fun backToFace() {
        webView.visibility = View.GONE
        face.visibility = View.VISIBLE
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
    }

    override fun onBackPressed() {
        if (webView.visibility == View.VISIBLE) {
            backToFace()
        }
    }

    override fun onDestroy() {
        try { tts.stop(); tts.shutdown() } catch (e: Exception) {}
        try { recognizer?.destroy() } catch (e: Exception) {}
        super.onDestroy()
    }
}
