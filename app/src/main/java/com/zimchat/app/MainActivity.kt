package com.zimchat.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.zimchat.app.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private lateinit var binding: ActivityMainBinding
    private var tts: TextToSpeech? = null
    private var handsFree = true
    private var isListening = false
    private val handler = Handler(Looper.getMainLooper())

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (heard.isNotEmpty()) {
                val answer = getAnswer(heard)
                binding.tvStatus.text = "You: $heard\n\nZimChat: $answer"
                speak(answer)
            } else {
                if (handsFree) listenAgain()
            }
        } else {
            if (handsFree) listenAgain()
        }
    }

    private fun listenAgain() {
        handler.postDelayed({ if (handsFree) startListening() }, 800)
    }

    private fun getAnswer(input: String): String {
        val q = input.lowercase(Locale.ENGLISH)
        return when {
            q.contains("how are you") -> "I'm doing great, thanks for asking. How are you today?"
            q.contains("your name") || q.contains("who are you") -> "My name is ZimChat. I'm your voice assistant from Zimbabwe."
            q.contains("what time") -> "The time is " + SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date())
            q.contains("what is the date") || q.contains("today's date") || q.contains("what day") -> "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
            q.contains("hello") || q.contains("hi") -> "Hello! Nice to hear from you. What can I do for you?"
            q.contains("thank") -> "You're welcome. Happy to help."
            q.contains("stop") || q.contains("bye") -> "Okay, I'll stop listening. Tap start when you're ready."
            q.contains("weather") -> "I can't check the weather yet, but I hope it's a beautiful day in Bulawayo."
            q.contains("joke") -> "Why did the chicken cross the road? To get to the other side, of course!"
            else -> "I heard you say $input. That's interesting, tell me more."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        tts = TextToSpeech(this, this)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1)
        }
        binding.tvStatus.text = "ZimChat is ready - hands-free"
        binding.btnTalk.text = "STOP"
        binding.btnTalk.setOnClickListener {
            handsFree = !handsFree
            if (handsFree) {
                binding.btnTalk.text = "STOP"
                startListening()
            } else {
                binding.btnTalk.text = "START"
                binding.tvStatus.text = "Paused. Tap START to listen again."
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.ENGLISH
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    runOnUiThread {
                        if (handsFree) listenAgain()
                    }
                }
                override fun onError(id: String?) {
                    runOnUiThread { if (handsFree) listenAgain() }
                }
            })
            speakWithId("ZimChat is ready. I'm listening, hands-free. Just speak.", "welcome")
        }
    }

    private fun speak(text: String) {
        speakWithId(text, "answer")
    }

    private fun speakWithId(text: String, id: String) {
        if (text.contains("I'll stop listening")) handsFree = false
        if (text.contains("I'll stop listening")) binding.btnTalk.text = "START"
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    private fun startListening() {
        if (isListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "I'm listening...")
        }
        try {
            isListening = true
            binding.tvStatus.text = "Listening... just speak"
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            isListening = false
            binding.tvStatus.text = "No voice app found. Install Google app."
        }
    }

    override fun onDestroy() {
        handsFree = false
        tts?.shutdown()
        super.onDestroy()
    }
}
