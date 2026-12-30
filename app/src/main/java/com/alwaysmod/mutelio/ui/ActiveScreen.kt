package com.alwaysmod.mutelio.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.alwaysmod.mutelio.ui.theme.FixedDigits
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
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
import com.alwaysmod.mutelio.ui.theme.Jost
import com.alwaysmod.mutelio.ui.theme.Muted

private fun countdown(millis: Long): String {
    val total = (millis + 999) / 1000
    val hours = total / 3600
    val rest = "%02d:%02d".format(total % 3600 / 60, total % 60)
    return if (hours > 0) "$hours:$rest" else rest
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
) {
    // One pulse as silence begins.
    val pulse = remember { Animatable(0.92f) }
    LaunchedEffect(Unit) { pulse.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 200f)) }
    val left = (end - now).coerceAtLeast(0)

    Screen {
        Header("Mutelio") { IconButton(onSettings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = Ink) } }
        Text(
            "${if (mode == Mode.SILENT) "Silent" else "Vibrate"} until ${TimeRules.format(end)}",
            Modifier.fillMaxWidth(), color = Ink, fontFamily = Jost, fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth().graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, contentAlignment = Alignment.Center) {
            val minutesLeft = left / TimeRules.MINUTE.toFloat()
            Dial(
                mode,
                startMinute = (now % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(),
                spanMinutes = minutesLeft,
                description = "${TimeRules.duration(left)} left",
            ) {
                // Equal space above and below keeps the countdown in the middle of the ring.
                val side = with(LocalDensity.current) { 50.sp.toDp() }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(side))
                    Text(countdown(left), color = Ink, style = FixedDigits, fontFamily = Jost, fontSize = 53.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.height(side), contentAlignment = Alignment.TopCenter) {
                        Text("left", color = Muted, fontFamily = Jost, fontSize = 16.sp)
                    }
                }
            }
        }
        Text(
            if (mode == Mode.SILENT) "Then back to how it was. Alarms still sound." else "Then back to how it was.",
            Modifier.fillMaxWidth(), color = Muted, fontFamily = Jost, fontSize = 17.sp, textAlign = TextAlign.Center,
        )
        Pill("Add 15 min", Modifier.fillMaxWidth(), height = androidx.compose.ui.unit.Dp(60f), onClick = onExtend)
        Pill("End now", Modifier.fillMaxWidth(), primary = true, height = androidx.compose.ui.unit.Dp(60f), onClick = onEnd)
        Pill("Plan another time", Modifier.fillMaxWidth(), onClick = onPlan)
    }
}
