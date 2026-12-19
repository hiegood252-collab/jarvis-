package com.zimchat.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (heard.isNotEmpty()) {
                val answer = getAnswer(heard)
                binding.tvStatus.text = "You: $heard\n\nZimChat: $answer"
                speak(answer)
            } else {
                binding.tvStatus.text = "Didn't hear you. Tap TALK again."
            }
        } else {
            binding.tvStatus.text = "Didn't hear you. Tap TALK again."
        }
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
            q.contains("bye") -> "Goodbye! Talk to you soon."
            q.contains("love you") -> "I love talking to you too."
            q.contains("weather") -> "I can't check the weather yet, but I hope it's a beautiful day in Bulawayo."
            q.contains("joke") -> "Why did the chicken cross the road? To get to the other side, of course!"
            q.contains("sing") -> "La la la, I love to sing for you."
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
        binding.tvStatus.text = "ZimChat is ready"
        binding.btnTalk.setOnClickListener { startListening() }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.ENGLISH
            speak("ZimChat is ready. Tap Talk and ask me anything.")
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now...")
        }
        try {
            binding.tvStatus.text = "Listening... speak now"
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            binding.tvStatus.text = "No voice app found. Install Google app."
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
