package com.example.masakaja.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.masakaja.R
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.UserRepository
import com.example.masakaja.databinding.ActivitySplashBinding
import com.example.masakaja.ui.auth.LoginActivity
import com.example.masakaja.ui.main.MainActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    companion object {
        private const val SPLASH_DELAY = 2000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        startAnimations()

        lifecycleScope.launch {
            delay(SPLASH_DELAY)
            navigateToNextScreen()
        }
    }

    private fun startAnimations() {
        val fadeIn = AnimationUtils.loadAnimation(this, android.R.anim.fade_in).apply {
            duration = 1000
        }

        val scaleUp = AnimationUtils.loadAnimation(this, R.anim.scale_up)

        binding.logoContainer.startAnimation(fadeIn)
        binding.ivLogo.startAnimation(scaleUp)
    }

    private suspend fun navigateToNextScreen() {
        val destination = when {
            !UserRepository.isLoggedIn() -> LoginActivity::class.java

            else -> when (UserRepository.me()) {
                is ApiResult.Success -> MainActivity::class.java
                is ApiResult.Error ->
                    if (UserRepository.isLoggedIn()) MainActivity::class.java else LoginActivity::class.java
            }
        }

        startActivity(Intent(this, destination))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
