package com.alwaysmod.mutelio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.alwaysmod.mutelio.alarm.Engine
import com.alwaysmod.mutelio.quick.QuickShortcuts
import com.alwaysmod.mutelio.ui.App
import com.alwaysmod.mutelio.ui.theme.MutelioTheme
import com.alwaysmod.mutelio.update.UpdateWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        super.onCreate(savedInstanceState)
        UpdateWorker.schedule(this)
        QuickShortcuts.publish(this)
        setContent { MutelioTheme { App() } }
    }

    override fun onResume() {
        super.onResume()
        // Catches up if the phone held back an alarm.
        Engine.sync(this)
    }
}
