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
import com.alwaysmod.mutelio.core.Download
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

/** The time left, in the middle of the dial; a timer with no end shows when it began instead. */
@Composable
fun CountdownCentre(left: Long, modifier: Modifier = Modifier, since: Long? = null) {
    // Equal space above and below keeps the countdown in the middle of the ring.
    val side = with(LocalDensity.current) { 58.sp.toDp() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val endless = left == TimeRules.FOREVER
        Spacer(Modifier.height(side + 6.dp))
        Text(
            if (endless) "\u221e" else countdown(left),
            color = Ink, style = FixedDigits, fontFamily = Barlow,
            // Over an hour there are two more characters, which must clear the hour segments.
            fontSize = if (endless) 112.sp else if (left >= 60 * TimeRules.MINUTE) 54.sp else 65.sp, fontWeight = FontWeight.SemiBold,
        )
        Box(Modifier.height(side), contentAlignment = Alignment.TopCenter) {
            val under = if (!endless) "left" else since?.let { "since ${TimeRules.format(it)}" }.orEmpty()
            Text(under, color = Muted, fontFamily = Figtree, fontSize = 16.sp)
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
    download: Download? = null,
    onInstallUpdate: () -> Unit = {},
    dialModifier: Modifier = Modifier,
    /** When a timer with no end began. */
    since: Long? = null,
    onSetEnd: () -> Unit = {},
    /** The dial was turned; a timer with no end cannot be turned. */
    onTurn: (minutes: Int) -> Unit = {},
    onTurned: () -> Unit = {},
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(700, easing = EaseOutBack)) }
    val endless = end == TimeRules.FOREVER
    val left = if (endless) TimeRules.FOREVER else (end - now).coerceAtLeast(0)
    val verb = if (mode == Mode.SILENT) "Silent" else "Vibrate"

    Screen {
        Header("Mutelio") { IconButton(onSettings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = Ink) } }
        updateVersion?.let { UpdatePill(it, download, onInstallUpdate) }
        // As tall as the set-timer screen's Silent / Vibrate tabs, so the two dials sit in the same place.
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Text(
                "$verb until ${if (endless) "you end it" else TimeRules.format(end)}",
                color = Ink, fontFamily = Figtree, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
            )
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val minutesLeft = left / TimeRules.MINUTE.toFloat()
            Dial(
                mode,
                startMinute = (now % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(),
                spanMinutes = minutesLeft,
                description = if (endless) "No end time" else "${TimeRules.duration(left)} left",
                modifier = dialModifier,
                reveal = { reveal.value },
                laps = !endless,
                breathing = true,
                onTurn = onTurn.takeUnless { endless },
                onTurned = onTurned,
            ) {
                CountdownCentre(left, Modifier.graphicsLayer { alpha = reveal.value.coerceIn(0f, 1f) }, since)
            }
        }
        Text(
            if (mode == Mode.SILENT) "Then sound on. Alarms still sound." else "Then sound on.",
            Modifier.fillMaxWidth(), color = Muted, fontFamily = Figtree, fontSize = 17.sp, textAlign = TextAlign.Center,
        )
        Pill(
            if (endless) "Set an end time" else "Add 15 min",
            Modifier.fillMaxWidth(), height = 60.dp, onClick = if (endless) onSetEnd else onExtend,
        )
        Pill("End now", Modifier.fillMaxWidth(), primary = true, height = androidx.compose.ui.unit.Dp(60f), onClick = onEnd)
        Pill("Plan another time", Modifier.fillMaxWidth(), onClick = onPlan)
    }
}
