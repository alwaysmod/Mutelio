package com.alwaysmod.mutelio.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.alwaysmod.mutelio.R

val Ink = Color(0xFFF4F7FB)
val Muted = Color(0xFFABB5C5)
val Cyan = Color(0xFF3CCBF4)
val OnCyan = Color(0xFF061A26)
val Well = Color(0xFF181C24)
val Sheet = Color(0xFF232833)
val Page = Brush.verticalGradient(0f to Color(0xFF2C323E), 0.55f to Color(0xFF1C2029), 1f to Color(0xFF181B23))
val Panel = Brush.linearGradient(listOf(Color(0xFF384050), Color(0xFF262C37)))
val Action = Brush.horizontalGradient(listOf(Color(0xFF55D6F7), Color(0xFF2FA6EE)))

@OptIn(ExperimentalTextApi::class)
private fun figtree(weight: Int) =
    Font(R.font.figtree, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** The text face. */
val Figtree = FontFamily(figtree(400), figtree(500), figtree(600))

/** The big times: the time on the dial and the countdown. */
val Barlow = FontFamily(Font(R.font.barlow_semibold, FontWeight.SemiBold))

/** Every digit the same width, so a running time does not shift sideways. */
val FixedDigits = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun MutelioTheme(content: @Composable () -> Unit) {
    val base = Typography()
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cyan, onPrimary = OnCyan, surface = Sheet, onSurface = Ink, onSurfaceVariant = Muted,
            background = Color(0xFF21262F), onBackground = Ink, surfaceContainerHigh = Sheet, surfaceContainerLow = Sheet,
            surfaceContainerHighest = Well, primaryContainer = Color(0xFF17475A), onPrimaryContainer = Ink,
        ),
        typography = Typography(
            headlineSmall = base.headlineSmall.copy(fontFamily = Figtree, fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontFamily = Figtree, fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontFamily = Figtree),
            bodyLarge = base.bodyLarge.copy(fontFamily = Figtree),
            bodyMedium = base.bodyMedium.copy(fontFamily = Figtree),
            labelLarge = base.labelLarge.copy(fontFamily = Figtree),
        ),
        content = content,
    )
}
