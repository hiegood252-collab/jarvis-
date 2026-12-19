package com.zimchat.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
    private var isAwake = false
    private var storyCount = 0
    private val handler = Handler(Looper.getMainLooper())

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (heard.isNotEmpty()) handleHeard(heard) else if (handsFree) listenAgain()
        } else if (handsFree) listenAgain()
    }

    private fun handleHeard(heard: String) {
        val q = heard.lowercase(Locale.ENGLISH)
        if (!isAwake) {
            if (q.contains("hey zimchat") || q.contains("hey zim chat") || q.contains("zimchat") || q.contains("wake up")) {
                isAwake = true
                binding.tvStatus.text = "ZimChat is AWAKE\n\nYou: $heard"
                binding.btnTalk.text = "SLEEP"
                speak("Yes, I'm here. What do you want?")
            } else {
                binding.tvStatus.text = "Sleeping... Say 'Hey ZimChat' to wake me\n\nI heard: $heard"
                if (handsFree) listenAgain()
            }
            return
        }
        if (q.contains("go to sleep") || q.contains("sleep")) {
            isAwake = false
            binding.tvStatus.text = "Sleeping... Say 'Hey ZimChat' to wake me"
            binding.btnTalk.text = "WAKE"
            speak("Okay, going to sleep. Say Hey ZimChat to wake me.")
            return
        }
        if (q.contains("play music") || q.contains("play song") || q.contains("play ")) {
            val song = q.replace("play music","").replace("play song","").replace("play ","").trim()
            binding.tvStatus.text = "You: $heard\n\nPlaying: $song"
            if (song.isEmpty()) {
                speak("Opening music for you. Tap the first video to play it.")
                openYouTube("Zimbabwe music")
            } else {
                speak("Found $song on YouTube. Tap the first video to play it.")
                openYouTube(song)
            }
            return
        }
        if (q.contains("story") || q.contains("tell me")) {
            storyCount++
            val story = if (storyCount % 2 == 1) {
                "Once upon a time in a small village in Zimbabwe, there lived a clever boy named Tinashe. One day, he found a talking bird in the forest. The bird said, if you are kind and honest, good things will follow you. Tinashe helped his mother, shared his food with others, and worked hard at school. Years later, he became a great teacher, and everyone in the village loved him. The moral is, kindness always wins."
            } else {
                "Long ago, there was a lion and a mouse in the bush. The lion caught the mouse, but the mouse begged, please let me go, one day I will help you. The lion laughed and let him go. Later, hunters trapped the lion in a net. The little mouse came and chewed the ropes and freed the lion. The lion learned that even small friends can do great things."
            }
            binding.tvStatus.text = "You: $heard\n\nZimChat: Telling a story..."
            speak(story)
            return
        }
        val answer = getAnswer(heard)
        binding.tvStatus.text = "You: $heard\n\nZimChat: $answer"
        speak(answer)
    }

    private fun openYouTube(query: String) {
        try {
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com/results?search_query=" + Uri.encode(query)))
                startActivity(web)
            } catch (e2: Exception) { speak("I could not open YouTube.") }
        }
        handler.postDelayed({ if (handsFree) startListening() }, 3000)
    }

    private fun listenAgain() { handler.postDelayed({ if (handsFree) startListening() }, 800) }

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
        binding.tvStatus.text = "Sleeping... Say 'Hey ZimChat' to wake me"
        binding.btnTalk.text = "WAKE"
        binding.btnTalk.setOnClickListener {
            if (!isAwake) {
                isAwake = true
                handsFree = true
                binding.btnTalk.text = "SLEEP"
                speak("Yes, I'm here. What do you want?")
            } else {
                isAwake = false
                binding.btnTalk.text = "WAKE"
                binding.tvStatus.text = "Sleeping... Say 'Hey ZimChat' to wake me"
                speak("Okay, going to sleep.")
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.ENGLISH
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { runOnUiThread { if (handsFree) listenAgain() } }
                override fun onError(id: String?) { runOnUiThread { if (handsFree) listenAgain() } }
            })
            speakWithId("ZimChat is sleeping. Say Hey ZimChat to wake me.", "welcome")
        }
    }

    private fun speak(text: String) { speakWithId(text, "answer") }
    private fun speakWithId(text: String, id: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) }

    private fun startListening() {
        if (isListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isAwake) "I'm listening..." else "Say Hey ZimChat...")
        }
        try { isListening = true; voiceLauncher.launch(intent) }
        catch (e: Exception) { isListening = false; binding.tvStatus.text = "No voice app found. Install Google app." }
    }

    override fun onDestroy() { handsFree = false; tts?.shutdown(); super.onDestroy() }
}
