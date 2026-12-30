package com.alwaysmod.mutelio

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alwaysmod.mutelio.alarm.Engine
import com.alwaysmod.mutelio.quick.QuickShortcuts
import com.alwaysmod.mutelio.ui.App
import com.alwaysmod.mutelio.ui.theme.MutelioTheme
import com.alwaysmod.mutelio.update.UpdateJob
import com.alwaysmod.mutelio.update.UpdateNotices

class MainActivity : ComponentActivity() {
    /** The update notification's button was tapped and the app has not acted on it yet. */
    private var installAsked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        UpdateJob.schedule(this)
        QuickShortcuts.publish(this)
        // Not when the screen is being rebuilt, which would hand over the same tap again.
        if (savedInstanceState == null) take(intent)
        setContent { MutelioTheme { App(installAsked) { installAsked = false } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    private fun take(intent: Intent) {
        if (intent.action == UpdateNotices.ACTION_INSTALL) installAsked = true
    }

    override fun onResume() {
        super.onResume()
        // Catches up if the phone held back an alarm.
        Engine.sync(this)
    }
}
