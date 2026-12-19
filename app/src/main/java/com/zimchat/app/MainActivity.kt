package com.zimchat.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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

    private fun setFace(mood: String) {
        binding.tvFace.text = when (mood) {
            "sleep" -> "😴"
            "happy" -> "😊"
            "thinking" -> "🤔"
            "music" -> "🎵"
            "love" -> "😍"
            else -> "🤖"
        }
    }

    private fun startBubble() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            speak("Please allow display over other apps, then say show bubble again.")
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val s = Intent(this, ZimChatService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(s) else startService(s)
        speak("Bubble is now on your home screen.")
    }

    private fun handleHeard(heard: String) {
        val q = heard.lowercase(Locale.ENGLISH)
        if (!isAwake) {
            if (q.contains("wake up")) {
                isAwake = true; setFace("happy")
                binding.tvStatus.text = "ZimChat is AWAKE\n\nYou: $heard"
                binding.btnTalk.text = "SLEEP"
                speak("Yes, I'm awake. Tell me what to do, no need to touch.")
            } else {
                setFace("sleep")
                binding.tvStatus.text = "Sleeping... Say 'Wake up' to wake me\n\nI heard: $heard"
                if (handsFree) listenAgain()
            }
            return
        }
        if (q.contains("go to sleep")) { isAwake = false; setFace("sleep"); binding.tvStatus.text = "Sleeping... Say 'Wake up' to wake me"; binding.btnTalk.text = "WAKE"; speak("Okay, going to sleep. Say wake up to wake me."); return }
        if (q.contains("show bubble") || q.contains("show face") || q.contains("show on home")) { startBubble(); return }
        if (q.contains("hide bubble") || q.contains("remove bubble") || q.contains("hide face")) { stopService(Intent(this, ZimChatService::class.java)); speak("Bubble hidden."); return }
        if (q.contains("go home")) {
            speak("Going home. Bubble stays on screen. Say wake up to wake me.")
            handler.postDelayed({ val i = Intent(Intent.ACTION_MAIN); i.addCategory(Intent.CATEGORY_HOME); i.flags = Intent.FLAG_ACTIVITY_NEW_TASK; startActivity(i) }, 1500)
            return
        }
        if (q.contains("flashlight") || q.contains("torch")) {
            val on = q.contains("on")
            try {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                cm.setTorchMode(cm.cameraIdList[0], on)
                speak(if (on) "Flashlight on." else "Flashlight off.")
            } catch (e: Exception) { speak("Flashlight not supported on this phone.") }
            return
        }
        if (q.contains("weather")) {
            speak("Checking weather for Bulawayo on Google.")
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=Bulawayo+weather"))) } catch (e: Exception) {}
            handler.postDelayed({ if (handsFree) startListening() }, 3000); return
        }
        if (q.contains("news")) {
            speak("Opening latest news for Zimbabwe.")
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=Zimbabwe+news&tbm=nws"))) } catch (e: Exception) {}
            handler.postDelayed({ if (handsFree) startListening() }, 3000); return
        }
        if (q.contains("send whatsapp") || q.contains("whatsapp") && q.contains("saying")) {
            val msg = if (q.contains("saying")) q.substringAfter("saying").trim() else "Hello from ZimChat"
            speak("Opening WhatsApp to send: $msg")
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=" + Uri.encode(msg)))) } catch (e: Exception) {}
            handler.postDelayed({ if (handsFree) startListening() }, 3000); return
        }
        if (q.contains("search") || q.contains("google ")) {
            var query = q.replace("search for","").replace("search","").replace("on google","").replace("google","").trim()
            if (query.isEmpty()) query = "Zimbabwe"
            setFace("thinking"); speak("Searching Google for $query.")
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)))) } catch (e: Exception) {}
            handler.postDelayed({ if (handsFree) startListening() }, 3000); return
        }
        if (q.contains("mhoro") || q.contains("makadii")) { setFace("love"); speak("Mhoro! Ndiri zvakanaka, iwe wakadii?"); return }
        if (q.contains("sawubona") || q.contains("unjani")) { setFace("love"); speak("Sawubona! Ngikhona, wena unjani?"); return }
        if (q.contains("remind me")) {
            val mins = Regex("(\\d+)").find(q)?.value?.toIntOrNull() ?: 1
            val task = q.substringAfter("to", "something").trim()
            speak("Okay, I will remind you in $mins minutes to $task.")
            handler.postDelayed({ speak("Reminder! Time to $task.") }, (mins * 60 * 1000).toLong()); return
        }
        if (q.contains("call ")) { speak("Opening dialer."); try { startActivity(Intent(Intent.ACTION_DIAL)) } catch (e: Exception) {}; return }
        if (q.contains("open ")) {
            val appName = q.replace("open ", "").trim()
            setFace("thinking")
            if (openAnyApp(appName)) speak("Opening $appName.") else speak("I could not find $appName.")
            return
        }
        if (q.contains("play ")) {
            val song = q.replace("play music","").replace("play song","").replace("play ","").trim()
            setFace("music"); speak("Found $song on YouTube. Tap the first video to play it.")
            openYouTube(if (song.isEmpty()) "Zimbabwe music" else song); return
        }
        if (q.contains("story")) {
            storyCount++
            val story = if (storyCount % 2 == 1) "Once upon a time in a small village in Zimbabwe, there lived a clever boy named Tinashe. He was kind and honest, and he helped everyone. Years later he became a great teacher. Kindness always wins."
            else "Long ago, there was a lion and a mouse in the bush. The lion let the mouse go. Later, hunters trapped the lion, and the little mouse chewed the ropes and freed him. Even small friends can do great things."
            setFace("happy"); speak(story); return
        }
        if (q.contains("what is") && (q.contains("plus") || q.contains("minus") || q.contains("times"))) {
            val nums = Regex("(\\d+)").findAll(q).map { it.value.toInt() }.toList()
            if (nums.size >= 2) { val ans = if (q.contains("plus")) nums[0]+nums[1] else if (q.contains("minus")) nums[0]-nums[1] else nums[0]*nums[1]; speak("The answer is $ans"); return }
        }
        val answer = getAnswer(heard); setFace("happy")
        binding.tvStatus.text = "You: $heard\n\nZimChat: $answer"; speak(answer)
    }

    private fun openAnyApp(name: String): Boolean {
        val pm = packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        for (app in apps) {
            val label = pm.getApplicationLabel(app.activityInfo.applicationInfo).toString().lowercase(Locale.ENGLISH)
            if (label.contains(name) || name.contains(label)) {
                try { startActivity(pm.getLaunchIntentForPackage(app.activityInfo.packageName)); handler.postDelayed({ if (handsFree) startListening() }, 2000); return true } catch (e: Exception) {}
            }
        }
        return false
    }

    private fun openYouTube(query: String) {
        try {
            val intent = Intent(Intent.ACTION_SEARCH).apply { setPackage("com.google.android.youtube"); putExtra("query", query); flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            startActivity(intent)
        } catch (e: Exception) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com/results?search_query=" + Uri.encode(query)))) } catch (e2: Exception) {} }
        handler.postDelayed({ if (handsFree) startListening() }, 3000)
    }

    private fun listenAgain() { handler.postDelayed({ if (handsFree) startListening() }, 800) }

    private fun getAnswer(input: String): String {
        val q = input.lowercase(Locale.ENGLISH)
        return when {
            q.contains("how are you") -> "I'm doing great, thanks for asking. How are you today?"
            q.contains("your name") || q.contains("who are you") -> "My name is ZimChat. I'm your voice assistant from Zimbabwe."
            q.contains("what time") -> "The time is " + SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date())
            q.contains("what is the date") || q.contains("today's date") -> "Today is " + SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
            q.contains("hello") || q.contains("hi") -> "Hello! Nice to hear from you."
            q.contains("thank") -> "You're welcome."
            q.contains("bye") -> "Goodbye! Talk to you soon."
            q.contains("joke") -> "Why did the chicken cross the road? To get to the other side!"
            else -> "I heard you say $input. Tell me more."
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
        if (intent.getBooleanExtra("WAKE", false)) { isAwake = true }
        setFace(if (isAwake) "happy" else "sleep")
        binding.tvStatus.text = if (isAwake) "ZimChat is AWAKE - What do you want?" else "Sleeping... Say 'Wake up' to wake me\n\nEverything by VOICE - no touch needed"
        binding.btnTalk.text = if (isAwake) "SLEEP" else "WAKE"
        binding.btnTalk.setOnClickListener {
            if (!isAwake) { isAwake = true; handsFree = true; binding.btnTalk.text = "SLEEP"; setFace("happy"); speak("Yes, I'm awake.") }
            else { isAwake = false; binding.btnTalk.text = "WAKE"; setFace("sleep"); speak("Okay, going to sleep. Say wake up to wake me.") }
        }
        binding.btnBubble.setOnClickListener { startBubble() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Settings.canDrawOverlays(this)) {
            val s = Intent(this, ZimChatService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(s) else startService(s)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("WAKE", false)) {
            isAwake = true; setFace("happy"); binding.btnTalk.text = "SLEEP"
            binding.tvStatus.text = "ZimChat is AWAKE - What do you want?"
            speak("Yes, I'm awake. What do you want?")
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
            if (isAwake) speakWithId("Yes, I'm awake. What do you want?", "welcome")
            else speakWithId("ZimChat is sleeping. Say wake up to wake me.", "welcome")
        }
    }

    private fun speak(text: String) { speakWithId(text, "answer") }
    private fun speakWithId(text: String, id: String) { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) }

    private fun startListening() {
        if (isListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isAwake) "I'm listening..." else "Say Wake up...")
        }
        try { isListening = true; voiceLauncher.launch(intent) } catch (e: Exception) { isListening = false }
    }
    override fun onDestroy() { handsFree = false; tts?.shutdown(); super.onDestroy() }
}
