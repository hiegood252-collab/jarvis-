package com.zimchat.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
    private var speech: SpeechRecognizer? = null
    private var isAwake = false
    private var ttsReady = false
    private var isListening = false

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

        // TAP FACE = TALK - ALWAYS WORKS
        face.setOnClickListener {
            speak("I am listening sir, say wake up")
            Toast.makeText(this, "TAP - NOW SAY WAKE UP", Toast.LENGTH_SHORT).show()
            startListening()
        }

        tts = TextToSpeech(this, this)

        // Ask for Mic
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 101)
        } else {
            // Test voice after 2 sec
            face.postDelayed({ speak("Jarvis ready. Tap my face and say wake up") }, 2000)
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
        else Toast.makeText(this, "TTS NOT READY: $text", Toast.LENGTH_SHORT).show()
    }

    private fun startListening() {
        if (isListening) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "NO GOOGLE SPEECH ON THIS PHONE - Install Google App", Toast.LENGTH_LONG).show()
            speak("Google speech not found on this phone")
            return
        }
        isListening = true
        speech = SpeechRecognizer.createSpeechRecognizer(this)
        speech?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                isListening = false
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.get(0) ?: ""
                Toast.makeText(this@JarvisActivity, "Heard: $heard", Toast.LENGTH_LONG).show()
                handleCommand(heard.lowercase())
            }
            override fun onError(error: Int) {
                isListening = false
                Toast.makeText(this@JarvisActivity, "Mic Error: $error - Tap face again", Toast.LENGTH_SHORT).show()
            }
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
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say WAKE UP")
        try {
            speech?.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            Toast.makeText(this, "Start failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleCommand(lower: String) {
        if (!isAwake) {
            if (lower.contains("wake up")) {
                isAwake = true
                face.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulse))
                speak("Yes sir, I am awake. How can I help you?")
                Toast.makeText(this, "JARVIS AWAKE", Toast.LENGTH_SHORT).show()
                // Listen again for next command
                face.postDelayed({ startListening() }, 2000)
            } else {
                speak("Say wake up to wake me")
                Toast.makeText(this, "Say WAKE UP only", Toast.LENGTH_SHORT).show()
            }
        } else {
            when {
                lower.contains("sleep") -> {
                    isAwake = false
                    face.clearAnimation()
                    speak("Going to sleep sir. Tap my face to wake me.")
                }
                lower.contains("youtube") -> {
                    speak("Opening YouTube")
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://youtube.com")))
                    face.postDelayed({ startListening() }, 2000)
                }
                lower.contains("whatsapp") -> {
                    speak("Opening WhatsApp")
                    try { startActivity(packageManager.getLaunchIntentForPackage("com.whatsapp")) } catch (e: Exception) { speak("WhatsApp not found") }
                    face.postDelayed({ startListening() }, 2000)
                }
                lower.contains("time") -> {
                    val time = java.text.SimpleDateFormat("h:mm a", Locale.US).format(java.util.Date())
                    speak("It is $time sir")
                    face.postDelayed({ startListening() }, 2000)
                }
                else -> {
                    speak("You said $lower")
                    face.postDelayed({ startListening() }, 2000)
                }
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            face.postDelayed({ speak("Jarvis ready. Tap my face and say wake up") }, 1000)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try { speech?.destroy() } catch (e: Exception) {}
        try { tts.shutdown() } catch (e: Exception) {}
    }
}
