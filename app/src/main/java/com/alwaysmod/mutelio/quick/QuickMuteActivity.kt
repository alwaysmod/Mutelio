package com.alwaysmod.mutelio.quick

import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.MainActivity
import com.alwaysmod.mutelio.alarm.Engine
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.QuickMute
import com.alwaysmod.mutelio.core.Sessions
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.ringer.RingerController
import com.alwaysmod.mutelio.ui.QuickPill
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.MutelioTheme
import com.alwaysmod.mutelio.ui.theme.Sheet

/**
 * Silences without opening the app. From an app-icon shortcut it has a length and finishes at once;
 * from the Quick Settings tile it shows a sheet to pick one. Always Silent.
 */
class QuickMuteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val minutes = intent.getIntExtra(MINUTES, 0)
        if (minutes in QuickMute.MINUTES) {
            silence(minutes)
            finish()
            return
        }
        setContent {
            MutelioTheme {
                // Milliseconds into the entrance; running it backwards is the exit.
                val time = remember { Animatable(0f) }
                val scope = rememberCoroutineScope()
                var closing by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { time.animateTo(ENTER, tween(ENTER.toInt(), easing = LinearEasing)) }
                fun close() {
                    if (closing) return
                    closing = true
                    scope.launch {
                        time.animateTo(0f, tween(220, easing = LinearEasing))
                        finish()
                    }
                }
                fun eased(from: Float, length: Float) =
                    LinearOutSlowInEasing.transform(((time.value - from) / length).coerceIn(0f, 1f))
                // Tapping outside the sheet closes it.
                Box(Modifier.fillMaxSize()
                        .drawBehind { drawRect(Color.Black.copy(alpha = 0.55f * eased(0f, 250f))) }
                        .clickable(null, null) { close() }, contentAlignment = Alignment.BottomCenter) {
                    Column(
                        Modifier.fillMaxWidth()
                            .graphicsLayer { translationY = (1 - eased(0f, 320f)) * size.height }
                            .background(Sheet, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .clickable(null, null) {}
                            .navigationBarsPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Silence for", color = Ink, fontFamily = Figtree, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        QuickMute.MINUTES.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { minutes ->
                                    val at = 120f + 70f * QuickMute.MINUTES.indexOf(minutes)
                                    val rise = Modifier.weight(1f).graphicsLayer {
                                        alpha = eased(at, 200f)
                                        translationY = (1 - eased(at, 200f)) * 24.dp.toPx()
                                    }
                                    QuickPill(minutes, rise, height = 64.dp) {
                                        if (!closing && silence(minutes)) close()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** True once silenced; false after sending the user to allow access. */
    private fun silence(minutes: Int): Boolean {
        if (RingerController(this).hasAccess()) {
            val now = System.currentTimeMillis()
            Engine.add(this, QuickMute.session(now, minutes, Mode.SILENT))
            // A timer already running may keep the phone silent for longer.
            val end = Sessions.blockEnd(SessionStore(this).sessions.filter { it.mode == Mode.SILENT }, now)
            val until = if (end == null || end == TimeRules.FOREVER) "you turn it off" else TimeRules.format(end)
            Toast.makeText(this, "Silent until $until", Toast.LENGTH_SHORT).show()
            return true
        } else {
            // The app explains Do Not Disturb access and takes them to it.
            Toast.makeText(this, "Allow Do Not Disturb access first", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
            return false
        }
    }

    companion object {
        const val MINUTES = "minutes"
        private const val ENTER = 600f
    }
}
