package com.example.telecom

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.MainActivity

/**
 * Dedicated Dialer entry activity handling ACTION_DIAL and tel: VIEW intents
 * required for Android's ROLE_DIALER (Default Phone App) eligibility.
 */
class DialerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val forward = Intent(this, MainActivity::class.java).apply {
            action = intent?.action
            data = intent?.data
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("callix_open_tab", "keypad")
        }
        startActivity(forward)
        finish()
    }
}
