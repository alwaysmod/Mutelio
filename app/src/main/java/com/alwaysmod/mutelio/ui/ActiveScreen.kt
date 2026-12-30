package com.alwaysmod.mutelio.ui

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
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
    val reveal = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var ending by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(700, easing = EaseOutBack)) }
    // The ring unwinds first, then the timer ends.
    fun end() {
        if (ending) return
        ending = true
        scope.launch {
            reveal.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
            onEnd()
        }
    }
    val left = (end - now).coerceAtLeast(0)

    Screen {
        Header("Mutelio") { IconButton(onSettings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = Ink) } }
        Text(
            "${if (mode == Mode.SILENT) "Silent" else "Vibrate"} until ${TimeRules.format(end)}",
            Modifier.fillMaxWidth(), color = Ink, fontFamily = Figtree, fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val minutesLeft = left / TimeRules.MINUTE.toFloat()
            Dial(
                mode,
                startMinute = (now % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(),
                spanMinutes = minutesLeft,
                description = "${TimeRules.duration(left)} left",
                reveal = { reveal.value },
                breathing = true,
            ) {
                // Equal space above and below keeps the countdown in the middle of the ring.
                val side = with(LocalDensity.current) { 58.sp.toDp() }
                Column(
                    Modifier.graphicsLayer { alpha = reveal.value.coerceIn(0f, 1f) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(side))
                    Text(countdown(left), color = Ink, style = FixedDigits, fontFamily = Barlow, fontSize = 65.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.height(side), contentAlignment = Alignment.TopCenter) {
                        Text("left", color = Muted, fontFamily = Figtree, fontSize = 16.sp)
                    }
                }
            }
        }
        Text(
            if (mode == Mode.SILENT) "Then back to how it was. Alarms still sound." else "Then back to how it was.",
            Modifier.fillMaxWidth(), color = Muted, fontFamily = Figtree, fontSize = 17.sp, textAlign = TextAlign.Center,
        )
        Pill("Add 15 min", Modifier.fillMaxWidth(), height = androidx.compose.ui.unit.Dp(60f), onClick = onExtend)
        Pill("End now", Modifier.fillMaxWidth(), primary = true, height = androidx.compose.ui.unit.Dp(60f), onClick = ::end)
        Pill("Plan another time", Modifier.fillMaxWidth(), onClick = onPlan)
    }
}
