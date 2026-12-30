package com.alwaysmod.mutelio.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.BuildConfig
import com.alwaysmod.mutelio.core.Download
import com.alwaysmod.mutelio.ui.theme.Cyan
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted

data class Setting(val title: String, val detail: String, val action: String, val needed: Boolean, val download: Download? = null, val onClick: () -> Unit)

@Composable
fun SettingsScreen(settings: List<Setting>, updateStatus: String, onBack: () -> Unit) {
    val uris = LocalUriHandler.current
    // Tighter than other screens so that all of it shows without scrolling.
    Screen(gap = 8.dp, footer = {
        Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Version ${BuildConfig.VERSION_NAME}. $updateStatus", color = Muted, fontFamily = Figtree, fontSize = 16.sp, textAlign = TextAlign.Center)
            Text(
                "https://github.com/alwaysmod/Mutelio",
                // runCatching: a phone with no browser would otherwise crash here.
                Modifier.clickable(role = Role.Button) { runCatching { uris.openUri("https://github.com/alwaysmod/Mutelio") } }.padding(vertical = 8.dp),
                color = Cyan, fontFamily = Figtree, fontSize = 16.sp, textDecoration = TextDecoration.Underline,
            )
        }
    }) {
        Header("Settings", onBack)
        settings.forEach { EntryRow(it.title, it.detail, it.action, primary = it.needed, padding = 10.dp, download = it.download, onClick = it.onClick) }
    }
}
