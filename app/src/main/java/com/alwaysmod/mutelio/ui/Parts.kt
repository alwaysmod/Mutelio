package com.alwaysmod.mutelio.ui

import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import android.view.HapticFeedbackConstants
import com.alwaysmod.mutelio.ui.theme.Cyan
import com.alwaysmod.mutelio.core.QuickMute
import com.alwaysmod.mutelio.core.Download
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import com.alwaysmod.mutelio.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.ui.theme.Action
import com.alwaysmod.mutelio.ui.theme.Ink
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted
import com.alwaysmod.mutelio.ui.theme.OnCyan
import com.alwaysmod.mutelio.ui.theme.Page
import com.alwaysmod.mutelio.ui.theme.Panel
import com.alwaysmod.mutelio.ui.theme.Well

/** Full-screen background with the faint circles, content in one phone-width column. */
@Composable
fun Screen(gap: Dp = 12.dp, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Page), contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val line = Color.White.copy(alpha = 0.05f)
            drawCircle(line, 190.dp.toPx(), Offset(size.width - 22.dp.toPx(), 60.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawCircle(line, 260.dp.toPx(), Offset(20.dp.toPx(), 560.dp.toPx()), style = Stroke(1.dp.toPx()))
        }
        Column(Modifier.safeDrawingPadding().widthIn(max = 460.dp).fillMaxWidth()) {
            // With a footer, the content takes the remaining height, which keeps the footer at the bottom.
            Column(
                (if (footer == null) Modifier else Modifier.weight(1f)).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
                content = content,
            )
            footer?.invoke()
        }
    }
}

/** A raised charcoal card. */
private const val PRESSED = 0.93f

@Composable
fun Card(
    modifier: Modifier = Modifier,
    corner: Dp = 18.dp,
    brush: Brush = Panel,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val touches = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    val view = LocalView.current
    LaunchedEffect(touches) {
        touches.interactions.collectLatest {
            when (it) {
                is PressInteraction.Press -> scale.animateTo(PRESSED, tween(90))
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    // A quick tap releases before the squeeze has shown.
                    if (scale.value > 0.96f) scale.animateTo(PRESSED, tween(60))
                    scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                }
            }
        }
    }
    Column(
        modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .shadow(10.dp, shape).clip(shape).background(brush)
            .then(
                if (onClick == null) Modifier else Modifier.clickable(touches, LocalIndication.current, role = Role.Button) {
                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    onClick()
                }
            ),
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    height: Dp = 48.dp,
    brush: Brush? = null,
    fill: Boolean = true,
    icon: Int? = null,
    onClick: () -> Unit,
) {
    Card(
        modifier.heightIn(min = height),
        corner = height / 2,
        brush = brush ?: if (primary) Action else Panel,
        onClick = onClick,
    ) {
        // Drawn, because a symbol typed as text sits wherever its font puts it.
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.align(Alignment.CenterHorizontally), if (primary) OnCyan else Ink)
            return@Card
        }
        Text(
            text,
            (if (fill) Modifier.fillMaxWidth() else Modifier).padding(horizontal = if (fill) 4.dp else 18.dp, vertical = 8.dp),
            color = if (primary) OnCyan else Ink,
            fontFamily = Figtree,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = if (height >= 60.dp) 20.sp else 17.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** A one-tap length, or no end at all. */
@Composable
fun QuickPill(minutes: Int, modifier: Modifier = Modifier, height: Dp = 48.dp, onClick: () -> Unit) {
    val endless = minutes == QuickMute.ENDLESS
    Pill(
        QuickMute.short(minutes),
        if (endless) modifier.semantics { contentDescription = "Until turned off" } else modifier,
        primary = true,
        height = height,
        icon = if (endless) R.drawable.ic_forever else null,
        onClick = onClick,
    )
}

/** Offers a new version, and shows how far its download has got. */
@Composable
fun UpdatePill(version: String, download: Download?, onInstall: () -> Unit) {
    if (download == null) {
        Pill("New Update! Install $version", Modifier.fillMaxWidth(), primary = true, onClick = onInstall)
        return
    }
    Card(Modifier.fillMaxWidth().heightIn(min = 48.dp), corner = 24.dp) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
            Text(
                "Downloading $version\u2026" + download.percent?.let { " $it%" }.orEmpty(),
                Modifier.fillMaxWidth(), color = Ink, fontFamily = Figtree, fontSize = 16.sp, textAlign = TextAlign.Center,
            )
            DownloadBar(download, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun DownloadBar(download: Download, modifier: Modifier = Modifier) {
    val bar = modifier.fillMaxWidth()
    val percent = download.percent
    if (percent == null) {
        LinearProgressIndicator(bar, color = Cyan, trackColor = Well)
    } else {
        LinearProgressIndicator({ percent / 100f }, bar, color = Cyan, trackColor = Well, drawStopIndicator = {})
    }
}

/** A list row with a title, a line of detail and one button. */
@Composable
fun EntryRow(
    title: String,
    detail: String,
    action: String,
    primary: Boolean = false,
    padding: Dp = 16.dp,
    download: Download? = null,
    onClick: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = padding), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = Ink, fontFamily = Figtree, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(detail, color = Muted, fontFamily = Figtree, fontSize = 16.sp)
                download?.let { DownloadBar(it, Modifier.padding(top = 6.dp)) }
            }
            Pill(action, primary = primary, brush = if (primary) null else SolidColor(Well), fill = false, onClick = onClick)
        }
    }
}
