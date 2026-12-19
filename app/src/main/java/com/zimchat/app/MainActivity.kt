package com.zimchat.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.zimchat.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvStatus.text = "ZimChat is ready"
        binding.btnTalk.setOnClickListener {
            binding.tvStatus.text = "Listening... (voice coming next)"
        }
    }
}
