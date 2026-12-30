package com.alwaysmod.mutelio.quick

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
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.ringer.RingerController
import com.alwaysmod.mutelio.ui.QuickPill
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Jost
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
            mute(minutes)
            return
        }
        setContent {
            MutelioTheme {
                // Tapping outside the sheet closes it.
                Box(Modifier.fillMaxSize().clickable(null, null) { finish() }, contentAlignment = Alignment.BottomCenter) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Sheet, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                            .clickable(null, null) {}
                            .navigationBarsPadding()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Silence for", color = Ink, fontFamily = Jost, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        QuickMute.MINUTES.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                pair.forEach { QuickPill(it, Modifier.weight(1f), height = 64.dp) { mute(it) } }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun mute(minutes: Int) {
        if (RingerController(this).hasAccess()) {
            val session = QuickMute.session(System.currentTimeMillis(), minutes, Mode.SILENT)
            Engine.add(this, session)
            Toast.makeText(this, "Silent until ${TimeRules.format(session.end)}", Toast.LENGTH_SHORT).show()
        } else {
            // The app explains Do Not Disturb access and takes them to it.
            Toast.makeText(this, "Allow Do Not Disturb access first", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        finish()
    }

    companion object {
        const val MINUTES = "minutes"
    }
}
