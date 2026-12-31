package com.alwaysmod.mutelio.ui

import androidx.compose.ui.util.lerp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.delay
import androidx.compose.animation.core.FastOutSlowInEasing
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.TimeRules
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Where a ring starts (minute hand position) and how many minutes it covers. */
class Arc(val startMinute: Float, val spanMinutes: Float, val left: Long)

/** How long the ring takes to refill when the countdown gives way to the set-timer dial. */
const val MORPH_MILLIS = 900

/** The glow's strength, 0.25 to 1 and back. Redrawn some 30 times a second, not at the screen's full rate. */
@Composable
private fun rememberBreath(): FloatState {
    val glow = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        // Animations are turned off on this phone.
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        val began = withFrameMillis { it }
        while (true) {
            // Waiting for a frame also stops this while the app is off screen.
            withFrameMillis {
                val part = (it - began) % (2 * BREATH_MILLIS) / BREATH_MILLIS.toFloat()
                glow.floatValue = lerp(1f, 0.25f, FastOutSlowInEasing.transform(if (part <= 1f) part else 2f - part))
            }
            delay(26)
        }
    }
    return glow
}

private const val BREATH_MILLIS = 1800

/**
 * A clock-face dial: the ring runs from [startMinute] (minute hand position) for [spanMinutes],
 * going round again for each further hour, with the whole hours counted in segments inside it.
 * Without [laps] it just stays full, for a timer with no end. Dragging reports whole 5-minute steps through [onTurn].
 */
@Composable
fun Dial(
    mode: Mode,
    startMinute: Float,
    spanMinutes: Float,
    description: String,
    modifier: Modifier = Modifier,
    onTurn: ((minutes: Int) -> Unit)? = null,
    /** The finger lifted, or the turn was cut short. */
    onTurned: () -> Unit = {},
    /** How much of the ring is drawn, for the sweep in and out. Read while drawing only. */
    reveal: () -> Float = { 1f },
    breathing: Boolean = false,
    laps: Boolean = true,
    /** The ring of the dial this one replaces: it refills from that while the rest fades in. */
    morphFrom: Arc? = null,
    /** What the replaced dial had in its middle, to fade out before [center] fades in. */
    leaving: @Composable () -> Unit = {},
    center: @Composable BoxScope.() -> Unit,
) {
    val silent = mode == Mode.SILENT
    val from by animateColorAsState(if (silent) Color(0xFF5CF7A0) else Color(0xFF3CCBF4), tween(300), label = "from")
    val to by animateColorAsState(if (silent) Color(0xFF1FD3C0) else Color(0xFF8A6BFF), tween(300), label = "to")
    val view = LocalView.current
    val turn by rememberUpdatedState(onTurn)
    val turned by rememberUpdatedState(onTurned)
    val endMinute by rememberUpdatedState(((startMinute + spanMinutes) % 60f))
    val breath = if (breathing) {
        rememberBreath()
    } else {
        null
    }
    val glow = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND } }
    val old = remember { morphFrom }
    val morph = remember { Animatable(if (old == null) 1f else 0f) }
    LaunchedEffect(Unit) { morph.animateTo(1f, tween(MORPH_MILLIS, easing = FastOutSlowInEasing)) }
    // Read while drawing. The start turns the short way round the clock.
    fun startNow() = if (old == null) startMinute else {
        old.startMinute + TimeRules.shortTurn(old.startMinute, startMinute) * morph.value
    }
    fun spanNow() = if (old == null) spanMinutes else {
        lerp(old.spanMinutes.coerceIn(0f, if (old.left == TimeRules.FOREVER) 60f else Float.MAX_VALUE), if (laps) spanMinutes else spanMinutes.coerceIn(0f, 60f), morph.value)
    }
    fun shownSpan() = spanNow() * reveal()
    fun turnsUnder() = if (laps) TimeRules.turnsUnder(shownSpan()) else 0
    fun degrees() = ((shownSpan() - turnsUnder() * 60).coerceIn(0f, 60f) * 6f).coerceIn(0f, 360f)

    Box(
        modifier.widthIn(max = 296.dp).fillMaxWidth().aspectRatio(1f).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier.fillMaxSize().then(
                if (onTurn == null) Modifier else Modifier.pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        // Only the ring is draggable, so the page can still scroll from the middle.
                        val fromCentre = (down.position - Offset(size.width / 2f, size.height / 2f)).getDistance()
                        if (fromCentre < size.width * 0.3f) return@awaitEachGesture
                        down.consume()
                        var mark = (endMinute / 5f).roundToInt() * 5
                        fun follow(p: Offset) {
                            val angle = atan2(p.x - size.width / 2f, size.height / 2f - p.y)
                            val target = (angle * 30f / PI.toFloat() / 5f).roundToInt() * 5
                            var delta = Math.floorMod(target - mark, 60)
                            if (delta >= 30) delta -= 60
                            if (delta != 0) {
                                mark += delta
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                turn?.invoke(delta)
                            }
                        }
                        try {
                            follow(down.position)
                            drag(down.id) { change ->
                                change.consume()
                                follow(change.position)
                            }
                        } finally {
                            turned()
                        }
                    }
                }
            )
        ) {
            // Drawn on a 300 x 300 grid, the same numbers as the mockup.
            val u = size.width / 300f
            val c = Offset(size.width / 2f, size.height / 2f)
            fun at(minute: Float, radius: Float): Offset {
                val a = minute * PI.toFloat() / 30f
                return c + Offset(sin(a), -cos(a)) * (radius * u)
            }
            for (i in 0 until 12) {
                val main = i % 3 == 0
                drawLine(
                    if (main) Color.White else Color(0xFF8894A8),
                    at(i * 5f, 147f), at(i * 5f, if (main) 138f else 141f),
                    strokeWidth = 2 * u, cap = StrokeCap.Round,
                )
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFF14171E), Color(0xFF1E232C)), c, 124 * u), 124 * u, c)
            drawCircle(Color(0xFF333B49), 124 * u, c, style = Stroke(14 * u))
            if (laps) {
                // One segment for each hour the phone can stay quiet, lit as the turns fill up.
                val hours = (TimeRules.MAX_LENGTH / (60 * TimeRules.MINUTE)).toInt()
                val full = (shownSpan() / 60f).toInt()
                val fill = Brush.linearGradient(listOf(from, to), Offset(40 * u, 30 * u), Offset(260 * u, 270 * u))
                val each = 360f / hours
                for (i in 0 until hours) {
                    drawArc(
                        if (i < full) fill else SolidColor(Color(0xFF2C3341)),
                        i * each - 90f + 6f, each - 12f, useCenter = false,
                        topLeft = c - Offset(112 * u, 112 * u), size = Size(224 * u, 224 * u),
                        style = Stroke(4 * u, cap = StrokeCap.Round),
                    )
                }
            } else {
                drawCircle(
                    Color(0xFF7E8BA0), 110 * u, c,
                    style = Stroke(1.5f * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(u, 6 * u))),
                )
            }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = breath?.floatValue ?: 1f }) {
            val u = size.width / 300f
            val c = Offset(size.width / 2f, size.height / 2f)
            val sweep = degrees()
            if (sweep > 0f) {
                if (glow.strokeWidth != 14 * u) {
                    glow.strokeWidth = 14 * u
                    glow.maskFilter = BlurMaskFilter(12 * u, BlurMaskFilter.Blur.NORMAL)
                }
                glow.color = to.copy(alpha = 0.7f).toArgb()
                drawIntoCanvas {
                    it.nativeCanvas.drawArc(
                        c.x - 124 * u, c.y - 124 * u, c.x + 124 * u, c.y + 124 * u, startNow() * 6f - 90f, sweep, false, glow,
                    )
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val u = size.width / 300f
            val c = Offset(size.width / 2f, size.height / 2f)
            val sweep = degrees()
            // The turns already filled stay underneath, dimmed.
            if (turnsUnder() > 0) {
                drawCircle(
                    Brush.linearGradient(listOf(from, to), Offset(40 * u, 30 * u), Offset(260 * u, 270 * u)),
                    124 * u, c, alpha = 0.28f, style = Stroke(14 * u),
                )
            }
            if (sweep > 0f) {
                val start = startNow() * 6f - 90f
                drawArc(
                    Brush.linearGradient(listOf(from, to), Offset(40 * u, 30 * u), Offset(260 * u, 270 * u)),
                    start, sweep, useCenter = false,
                    topLeft = c - Offset(124 * u, 124 * u), size = Size(248 * u, 248 * u),
                    style = Stroke(14 * u, cap = StrokeCap.Round),
                )
            }
            if (onTurn != null) {
                val a = (startNow() + shownSpan()) * PI.toFloat() / 30f
                val knob = c + Offset(sin(a), -cos(a)) * (124 * u)
                drawCircle(to, 14.5f * u * morph.value, knob)
                drawCircle(Color.White, 9.5f * u * morph.value, knob)
            }
        }
        // The old middle goes first, so the two sets of numbers are never readable on top of each other.
        if (old != null) Box(Modifier.graphicsLayer { alpha = (1 - morph.value * 2.2f).coerceIn(0f, 1f) }) { leaving() }
        Box(
            Modifier.graphicsLayer { alpha = ((morph.value - 0.4f) / 0.6f).coerceIn(0f, 1f) },
            contentAlignment = Alignment.Center, content = center,
        )
    }
}
