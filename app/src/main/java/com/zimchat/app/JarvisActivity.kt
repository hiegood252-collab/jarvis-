package com.zimchat.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class JarvisActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var face: ImageView
    private lateinit var micButton: Button
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech
    private var ttsReady = false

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

        micButton.setOnClickListener {
            Toast.makeText(this, "Button tapped - opening Google Voice...", Toast.LENGTH_SHORT).show()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Say WAKE UP")
            try { startActivityForResult(intent, 100) } catch(e: Exception) { Toast.makeText(this, "No Google Voice app: ${e.message}", Toast.LENGTH_LONG).show() }
        }

        face.postDelayed({ speak("Jarvis ready for this phone. Tap the mic button and say wake up") }, 2000)
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        if (code == 100 && result == RESULT_OK && data != null) {
            val heard = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            statusText.text = "Heard: $heard"
            Toast.makeText(this, "Heard: $heard", Toast.LENGTH_LONG).show()
            if (heard.lowercase().contains("wake up")) {
                face.startAnimation(AnimationUtils.loadAnimation(this, R.anim.pulse))
                speak("Yes sir, I am awake. How can I help you?")
                Toast.makeText(this, "JARVIS AWAKE", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code == 123 && results.isNotEmpty() && results[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Mic Allowed - Tap button now!", Toast.LENGTH_LONG).show()
        }
    }

    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) { tts.language = Locale.US; ttsReady = true } }
    private fun speak(text: String) { if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null) }
    override fun onDestroy() { super.onDestroy(); try { tts.shutdown() } catch(e: Exception) {} }
}
