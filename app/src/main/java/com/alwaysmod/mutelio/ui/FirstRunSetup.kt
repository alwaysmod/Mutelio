package com.alwaysmod.mutelio.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.alwaysmod.mutelio.alarm.Engine
import com.alwaysmod.mutelio.calendar.CalendarRepo
import com.alwaysmod.mutelio.core.Setup
import com.alwaysmod.mutelio.core.SetupStep
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.ringer.RingerController

private fun Context.granted(step: SetupStep): Boolean = when (step) {
    SetupStep.DoNotDisturb -> RingerController(this).hasAccess()
    // Before Android 13 notifications are on unless the user turned them off.
    SetupStep.Notifications -> Build.VERSION.SDK_INT < 33 || NotificationManagerCompat.from(this).areNotificationsEnabled()
    SetupStep.Calendar -> CalendarRepo.hasPermission(this)
    SetupStep.Updates -> packageManager.canRequestPackageInstalls()
    SetupStep.LiveUpdates -> Build.VERSION.SDK_INT < 36 || NotificationManagerCompat.from(this).canPostPromotedNotifications()
}

/** On first launch, asks for each thing Mutelio still needs, one at a time. */
@Composable
fun FirstRunSetup() {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    var step by rememberSaveable {
        mutableStateOf(if (store.setupDone) null else Setup.next(null, context::granted))
    }
    // Set while the user is away in Settings, so coming back moves on.
    var away by rememberSaveable { mutableStateOf(false) }

    fun advance() {
        away = false
        step = step?.let { Setup.next(it, context::granted) }
    }
    LaunchedEffect(step) { if (step == null) store.setupDone = true }
    LifecycleResumeEffect(Unit) {
        if (away) {
            Engine.sync(context)
            advance()
        }
        onPauseOrDispose {}
    }

    // Notifications and calendar have Android's own prompt, so ask straight away.
    val permission = rememberLauncherForActivityResult(RequestPermission()) {
        Engine.sync(context)
        advance()
    }
    LaunchedEffect(step) {
        when (step) {
            SetupStep.Notifications -> if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            SetupStep.Calendar -> permission.launch(Manifest.permission.READ_CALENDAR)
            else -> Unit
        }
    }

    // The rest are switches in Settings, so say why before going there.
    val (title, text, openSettings) = when (step) {
        SetupStep.DoNotDisturb -> Triple(
            "Allow Do Not Disturb access",
            "Mutelio needs this to silence your phone and switch it back. Turn it on for Mutelio, then come back.",
        ) { context.openDndAccess() }
        SetupStep.Updates -> Triple(
            "Allow app updates",
            "Lets Mutelio install its own new versions. Turn it on for Mutelio, then come back.",
        ) { context.open(context.appSettings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)) }
        SetupStep.LiveUpdates -> Triple(
            "Turn on the live countdown",
            "Shows the time left in your status bar. Turn on Live Updates for Mutelio, then come back.",
        ) {
            context.open(
                Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS")
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
        else -> return
    }
    if (!away) {
        AlertDialog(
            onDismissRequest = ::advance,
            title = { Text(title) },
            text = { Text(text) },
            confirmButton = { TextButton({ away = true; openSettings() }) { Text("Open settings") } },
            dismissButton = { TextButton(::advance) { Text("Not now") } },
        )
    }
}
