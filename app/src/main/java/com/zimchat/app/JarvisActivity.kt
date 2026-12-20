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
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JarvisActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var face: ImageView
    private lateinit var micButton: Button
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech
    private lateinit var recognizer: SpeechRecognizer
    private var ttsReady = false
    private var isAwake = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        setContentView(R.layout.activity_jarvis)

        face = findViewById(R.id.jarvis_face)
        micButton = findViewById(R.id.mic_button)
        statusText = findViewById(R.id.status_text)
        face.setImageResource(R.drawable.jarvis_face)

        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 123)
        }

        tts = TextToSpeech(this, this)
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { statusText.text = "Listening... Speak now" }
            override fun onResults(r: Bundle?) {
                val heard = r?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: ""
                statusText.text = "Heard: $heard"
                handleCommand(heard.lowercase())
            }
            override fun onError(e: Int) { statusText.text = "Didn't catch that - Tap again" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(p: Bundle?) {}
            override fun onEvent(t: Int, p: Bundle?) {}
        })

        micButton.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US)
            try { recognizer.startListening(intent) } catch(e: Exception) { Toast.makeText(this, "Mic error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }

        face.postDelayed({ speak("Jarvis ready. Tap and say wake up") }, 2000)
    }

    private fun handleCommand(heard: String) {
        when {
            heard.contains("wake up") -> {
                isAwake = true
                face.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulse))
                speak("Yes sir, I am awake. What can I do for you? Tap again and tell me.")
            }
            !isAwake -> speak("Say wake up first, sir.")
            heard.contains("time") -> {
                val time = SimpleDateFormat("h:mm a", Locale.US).format(Date())
                speak("It is $time, sir.")
            }
            heard.contains("how are you") -> speak("I am running perfectly on this phone, sir. All systems normal.")
            heard.contains("who are you") -> speak("I am Jarvis, your personal assistant, built for this phone.")
            heard.contains("thank") -> speak("Always a pleasure, sir.")
            heard.contains("sleep") || heard.contains("goodbye") -> {
                isAwake = false
                speak("Going to sleep, sir. Say wake up when you need me.")
            }
            heard.contains("open") && heard.contains("whatsapp") -> {
                speak("Opening WhatsApp")
                try { startActivity(packageManager.getLaunchIntentForPackage("com.whatsapp")) } catch(e: Exception) {}
            }
            else -> speak("You said $heard. Tap again and try saying what time is it, or how are you.")
        }
    }

    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) { tts.language = Locale.US; ttsReady = true } }
    private fun speak(text: String) { if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null) }
    override fun onDestroy() { super.onDestroy(); try { recognizer.destroy(); tts.shutdown() } catch(e: Exception) {} }
}
