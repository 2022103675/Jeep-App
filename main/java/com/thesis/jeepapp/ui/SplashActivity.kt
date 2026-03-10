package com.thesis.jeepapp.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.thesis.jeepapp.MainActivity
import com.thesis.jeepapp.databinding.ActivitySplashBinding
import kotlin.random.Random

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val handler = Handler(Looper.getMainLooper())
    private var progressStatus = 0
    private var lastQuoteIndex = -1

    private val quotes = arrayOf(
        "Basta Driver, Sweet Lover.",
        "God Knows Who Does Not Pay.",
        "Siyam-siyam ang upuan, pero laging may kasya pa.",
        "Para sa tabi lang, boss!",
        "Pinapainit pa ang makina...",
        "Barya lang po sa umaga.",
        "Upong dyipni lang po, usog-usog din pag may time.",
        "Full tank na ang kalsada, kapit lang!",
        "Huwag kalimutan ang sukli bago bumaba."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply theme before installSplashScreen and super.onCreate
        // Unified to "app_prefs" to match Settings and MainActivity
        val sharedPref = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val isDarkMode = sharedPref.getBoolean("is_dark_mode", true)

        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }

        // Install the SplashScreen API to handle the cold start transition
        installSplashScreen()
        
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initial quote
        updateQuote()

        startLoading()
    }

    private fun updateQuote() {
        var nextIndex: Int
        do {
            nextIndex = Random.nextInt(quotes.size)
        } while (nextIndex == lastQuoteIndex && quotes.size > 1)
        
        lastQuoteIndex = nextIndex
        binding.tvQuote.text = quotes[nextIndex]
    }

    private fun startLoading() {
        // Simulate loading progress
        Thread {
            while (progressStatus < 100) {
                progressStatus += 1
                try {
                    // Adjust sleep time to control loading speed (approx 4 seconds total)
                    Thread.sleep(40)
                } catch (e: InterruptedException) {
                    e.printStackTrace()
                }

                handler.post {
                    binding.progressBar.progress = progressStatus
                    binding.tvPercentage.text = "$progressStatus%"
                    
                    // Change quote every 20% progress
                    if (progressStatus % 20 == 0 && progressStatus < 100) {
                        updateQuote()
                    }
                    
                    if (progressStatus >= 100) {
                        navigateToMain()
                    }
                }
            }
        }.start()
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
        // Standard transition for a seamless feel
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }
}