package com.alwaysmod.mutelio.ui

import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.alwaysmod.mutelio.ui.theme.FixedDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.R
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Barlow
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted

private fun countdown(millis: Long): String {
    val total = (millis + 999) / 1000
    val hours = total / 3600
    val rest = "%02d:%02d".format(total % 3600 / 60, total % 60)
    return if (hours > 0) "$hours:$rest" else rest
}

/** The time left, in the middle of the dial. */
@Composable
fun CountdownCentre(left: Long, modifier: Modifier = Modifier) {
    // Equal space above and below keeps the countdown in the middle of the ring.
    val side = with(LocalDensity.current) { 58.sp.toDp() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(side))
        Text(countdown(left), color = Ink, style = FixedDigits, fontFamily = Barlow, fontSize = 65.sp, fontWeight = FontWeight.SemiBold)
        Box(Modifier.height(side), contentAlignment = Alignment.TopCenter) {
            Text("left", color = Muted, fontFamily = Figtree, fontSize = 16.sp)
        }
    }
}

@Composable
fun ActiveScreen(
    mode: Mode,
    now: Long,
    end: Long,
    onExtend: () -> Unit,
    onEnd: () -> Unit,
    onPlan: () -> Unit,
    onSettings: () -> Unit,
    updateVersion: String? = null,
    onInstallUpdate: () -> Unit = {},
    dialModifier: Modifier = Modifier,
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(700, easing = EaseOutBack)) }
    val left = (end - now).coerceAtLeast(0)

    Screen {
        Header("Mutelio") { IconButton(onSettings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = Ink) } }
        updateVersion?.let { Pill("Install Mutelio $it", Modifier.fillMaxWidth(), primary = true, onClick = onInstallUpdate) }
        // As tall as the set-timer screen's Silent / Vibrate tabs, so the two dials sit in the same place.
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Text(
                "${if (mode == Mode.SILENT) "Silent" else "Vibrate"} until ${TimeRules.format(end)}",
                color = Ink, fontFamily = Figtree, fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val minutesLeft = left / TimeRules.MINUTE.toFloat()
            Dial(
                mode,
                startMinute = (now % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(),
                spanMinutes = minutesLeft,
                description = "${TimeRules.duration(left)} left",
                modifier = dialModifier,
                reveal = { reveal.value },
                breathing = true,
            ) {
                CountdownCentre(left, Modifier.graphicsLayer { alpha = reveal.value.coerceIn(0f, 1f) })
            }
        }
        Text(
            if (mode == Mode.SILENT) "Then back to how it was. Alarms still sound." else "Then back to how it was.",
            Modifier.fillMaxWidth(), color = Muted, fontFamily = Figtree, fontSize = 17.sp, textAlign = TextAlign.Center,
        )
        Pill("Add 15 min", Modifier.fillMaxWidth(), height = androidx.compose.ui.unit.Dp(60f), onClick = onExtend)
        Pill("End now", Modifier.fillMaxWidth(), primary = true, height = androidx.compose.ui.unit.Dp(60f), onClick = onEnd)
        Pill("Plan another time", Modifier.fillMaxWidth(), onClick = onPlan)
    }
}
