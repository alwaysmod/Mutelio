package com.alwaysmod.mutelio.ui

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.Animatable
import androidx.compose.material3.TextButton
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import com.alwaysmod.mutelio.ui.theme.FixedDigits
import androidx.compose.ui.platform.LocalDensity
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.R
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.QuickMute
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.ui.theme.Barlow
import com.alwaysmod.mutelio.ui.theme.Cyan
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted

data class HomeState(
    val mode: Mode,
    val now: Long,
    /** Null means "start now". */
    val laterStart: Long?,
    val end: Long,
    val eventTitle: String,
    /** "ends", "starts" or empty. */
    val eventWhen: String,
    val eventDetail: String,
    val upcomingDetail: String,
    val updateVersion: String?,
    val canReset: Boolean = false,
)

class HomeActions(
    val mode: (Mode) -> Unit,
    val step: (minutes: Int) -> Unit,
    val quick: (minutes: Int) -> Unit,
    val pickStart: () -> Unit,
    val event: () -> Unit,
    val upcoming: () -> Unit,
    val calendar: () -> Unit,
    val settings: () -> Unit,
    val installUpdate: () -> Unit,
    val start: () -> Unit,
    val reset: () -> Unit,
)

@Composable
fun Header(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "Back", tint = Ink) }
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = Figtree, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        actions()
    }
}

@Composable
private fun ModeTabs(mode: Mode, onMode: (Mode) -> Unit) {
    val bar by animateDpAsState(if (mode == Mode.SILENT) 34.dp else 154.dp, label = "bar")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(240.dp)) {
            Row {
                Mode.entries.forEach { item ->
                    Box(
                        Modifier.width(120.dp).height(48.dp).selectable(item == mode, role = Role.Tab) { onMode(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (item == Mode.SILENT) "Silent" else "Vibrate",
                            color = if (item == mode) Ink else Muted,
                            fontFamily = Figtree, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomStart).offset(x = bar + 8.dp).size(36.dp, 3.dp).background(Cyan, RoundedCornerShape(2.dp)))
        }
    }
}

/** The big time; only the digits that change roll up or down. */
@Composable
private fun RollingTime(time: Long) {
    // Which way to roll: kept outside the digits, as an unchanged digit remembers an older time.
    val last = remember { longArrayOf(time, 1) }
    if (time != last[0]) {
        last[1] = if (time > last[0]) 1 else -1
        last[0] = time
    }
    val up = last[1].toInt()
    val text = TimeRules.clock(time)
    Row {
        text.forEachIndexed { index, digit ->
            // Counted from the right, so minutes stay put when the hour gains a digit.
            key(text.length - index) {
                AnimatedContent(
                    targetState = digit,
                    transitionSpec = { slideInVertically { it * up / 2 } + fadeIn() togetherWith slideOutVertically { -it * up / 2 } + fadeOut() },
                    label = "digit",
                ) { Text(it.toString(), color = Ink, style = FixedDigits, fontFamily = Barlow, fontSize = 63.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun HomeScreen(state: HomeState, actions: HomeActions, sweepIn: Boolean = false, onSwept: () -> Unit = {}, onDialPlaced: (Rect) -> Unit = {}) {
    val reveal = remember { Animatable(if (sweepIn) 0f else 1f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(600, easing = EaseOutBack))
        onSwept()
    }
    val view = LocalView.current
    val start = state.laterStart ?: state.now
    // The track and the length shown count from the last five-minute mark.
    val from = TimeRules.floor(start)
    val span by animateFloatAsState(
        (state.end - from) / TimeRules.MINUTE.toFloat(),
        spring(stiffness = Spring.StiffnessMediumLow), label = "span",
    )
    val verb = if (state.mode == Mode.SILENT) "Silence" else "Vibrate"
    val range = if (state.laterStart == null) {
        " until ${TimeRules.format(state.end)}"
    } else {
        val from = if (TimeRules.amPm(start) == TimeRules.amPm(state.end)) TimeRules.clock(start) else TimeRules.format(start)
        " $from to ${TimeRules.format(state.end)}"
    }

    Screen {
        Header("Mutelio") {
            IconButton(actions.calendar) { Icon(painterResource(R.drawable.ic_calendar), "Calendar events", tint = Ink) }
            IconButton(actions.settings) { Icon(painterResource(R.drawable.ic_settings), "Settings", tint = Ink) }
        }
        state.updateVersion?.let { Pill("Install Mutelio $it", Modifier.fillMaxWidth(), primary = true, onClick = actions.installUpdate) }
        ModeTabs(state.mode, actions.mode)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Dial(
                state.mode,
                startMinute = (from % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(),
                spanMinutes = span,
                description = "Ends at ${TimeRules.format(state.end)}",
                modifier = Modifier.onGloballyPositioned { onDialPlaced(it.boundsInRoot()) },
                onTurn = actions.step,
                reveal = { reveal.value },
            ) {
                // Equal space above and below keeps the time itself in the middle of the ring.
                val side = with(LocalDensity.current) { 58.sp.toDp() }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(side), contentAlignment = Alignment.BottomCenter) {
                        Text("Until", color = Muted, fontFamily = Figtree, fontSize = 15.sp)
                    }
                    RollingTime(state.end)
                    // The duration runs past this height, which keeps the time where it is.
                    Column(
                        Modifier.height(side).wrapContentHeight(Alignment.Top, unbounded = true).offset(y = (-10).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(TimeRules.amPm(state.end), color = Ink, fontFamily = Figtree, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            TimeRules.left(state.end - from), Modifier.padding(top = 3.dp),
                            color = Muted, fontFamily = Figtree, fontSize = 19.sp, maxLines = 1,
                        )
                    }
                }
            }
            if (state.canReset) {
                TextButton(actions.reset, Modifier.align(Alignment.BottomEnd)) {
                    Text("Reset", color = Cyan, fontFamily = Figtree, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickMute.MINUTES.forEach { minutes ->
                QuickPill(minutes, Modifier.weight(1f)) { actions.quick(minutes) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InfoCard("Start", state.laterStart?.let { TimeRules.format(it) } ?: "Now", Modifier.weight(1f), actions.pickStart)
            InfoCard(state.eventTitle, state.eventDetail, Modifier.weight(1f), actions.event, prefix = state.eventWhen)
        }
        Card(Modifier.fillMaxWidth().height(64.dp), onClick = actions.upcoming) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Upcoming", Modifier.weight(1f), color = Ink, fontFamily = Figtree, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text(state.upcomingDetail, color = Muted, fontFamily = Figtree, fontSize = 16.sp)
            }
        }
        Pill(verb + range, Modifier.fillMaxWidth(), primary = true, height = 60.dp, onClick = actions.start)
    }
}

@Composable
private fun InfoCard(label: String, value: String, modifier: Modifier, onClick: () -> Unit, prefix: String = "") {
    Card(modifier.height(86.dp), onClick = onClick) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(label, color = Ink, fontFamily = Figtree, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row {
                if (prefix.isNotEmpty()) {
                    Text("$prefix ", Modifier.alignByBaseline(), color = Muted, fontFamily = Figtree, fontSize = 14.sp)
                }
                Text(value, Modifier.alignByBaseline(), color = Ink, fontFamily = Figtree, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
