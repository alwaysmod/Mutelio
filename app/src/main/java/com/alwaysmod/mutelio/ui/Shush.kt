package com.alwaysmod.mutelio.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.pow

/** When the face has finished drawing and starts to leave. */
private const val DRAWN = 480
private const val FADE_MILLIS = 620
private const val FLY_MILLIS = 920

/** How far [t] is through the stretch starting at [from] and lasting [length], 0 to 1. */
private fun part(t: Float, from: Float, length: Float) = ((t - from) / length).coerceIn(0f, 1f)

/** Ease out with a small overshoot. */
private fun back(p: Float) = 1 + 2.9f * (p - 1).pow(3) + 1.9f * (p - 1).pow(2)

/**
 * The logo appears over [dial] (its bounds in the window): round eyes squash into pause bars and the
 * cross draws itself. With [intoChip] it then shrinks into the spot where the status bar countdown
 * appears, standing in for a system animation that apps aren't given; otherwise it fades out.
 */
@Composable
fun Shush(dial: Rect, intoChip: Boolean, onDone: () -> Unit) {
    val length = if (intoChip) FLY_MILLIS else FADE_MILLIS
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(length.toFloat(), tween(length, easing = LinearEasing))
        onDone()
    }
    val density = LocalDensity.current
    // One UI puts the chip just right of the clock, its icon about 60dp in.
    val chip = with(density) { Offset(60.dp.toPx(), WindowInsets.statusBars.getTop(this) / 2f) }
    val chipSize = with(density) { 18.dp.toPx() }
    val ink = Color(0xFF1F232D)
    // Swallows taps, so a second one can't set another timer while this plays.
    val block = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown().consume()
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
    Canvas(Modifier.fillMaxSize().then(block)) {
        val t = time.value
        val fly = if (intoChip) FastOutSlowInEasing.transform(part(t, DRAWN.toFloat(), (FLY_MILLIS - DRAWN).toFloat())) else 0f
        val shown = minOf(
            part(t, 0f, 90f),
            if (intoChip) 1 - part(t, FLY_MILLIS - 90f, 90f) else 1 - part(t, DRAWN.toFloat(), (FADE_MILLIS - DRAWN).toFloat()),
        )
        // As wide as the dial's ring: radius 131 on the dial's 300 x 300 grid.
        val full = dial.minDimension * 262f / 300f * (0.8f + 0.2f * back(part(t, 0f, 160f)))
        val u = lerp(full, chipSize, fly) / 280f
        val at = lerp(dial.center, chip, fly)
        withTransform({
            translate(at.x - 140 * u, at.y - 140 * u)
            scale(u, u, Offset.Zero)
        }) {
            drawCircle(
                Brush.linearGradient(listOf(Color(0xFF3CCBF4), Color(0xFF8A6BFF)), Offset.Zero, Offset(280f, 280f)),
                140f, Offset(140f, 140f), alpha = shown,
            )
            val squash = back(part(t, 110f, 140f))
            val width = 40f - 14f * squash
            val height = 40f + 24f * squash
            for (x in listOf(95f, 185f)) {
                drawRoundRect(ink, Offset(x - width / 2, 106f - height / 2), Size(width, height), CornerRadius(width / 2), alpha = shown)
            }
            fun stroke(from: Offset, to: Offset, p: Float) {
                if (p > 0f) drawLine(ink, from, from + (to - from) * p, 22f, StrokeCap.Round, alpha = shown)
            }
            stroke(Offset(97f, 169f), Offset(183f, 219f), part(t, 200f, 110f))
            stroke(Offset(183f, 169f), Offset(97f, 219f), part(t, 270f, 110f))
        }
    }
}
