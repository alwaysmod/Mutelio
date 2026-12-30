package com.alwaysmod.mutelio.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import com.alwaysmod.mutelio.BuildConfig
import com.alwaysmod.mutelio.ui.theme.Figtree
import com.alwaysmod.mutelio.ui.theme.Muted

data class Setting(val title: String, val detail: String, val action: String, val needed: Boolean, val onClick: () -> Unit)

@Composable
fun SettingsScreen(settings: List<Setting>, updateStatus: String, onBack: () -> Unit) {
    Screen {
        Header("Settings", onBack)
        settings.forEach { EntryRow(it.title, it.detail, it.action, primary = it.needed, onClick = it.onClick) }
        Text("Version ${BuildConfig.VERSION_NAME}. $updateStatus", color = Muted, fontFamily = Figtree, fontSize = 16.sp)
    }
}
