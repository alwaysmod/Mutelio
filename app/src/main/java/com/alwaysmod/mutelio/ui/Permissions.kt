package com.alwaysmod.mutelio.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

/** Opens the first of [intents] that this phone can show. */
internal fun Context.open(vararg intents: Intent) {
    for (intent in intents) {
        if (runCatching { startActivity(intent) }.isSuccess) return
    }
    Toast.makeText(this, "Open your phone's Settings to change this", Toast.LENGTH_LONG).show()
}

internal fun Context.appSettings(action: String) = Intent(action, Uri.fromParts("package", packageName, null))

/**
 * Goes to Mutelio's own Do Not Disturb switch. Phones without that page get the list of apps,
 * asked to scroll to Mutelio and highlight it (Settings ignores the extras if it can't).
 */
internal fun Context.openDndAccess() {
    val key = ":settings:fragment_args_key"
    open(
        appSettings("android.settings.NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS"),
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .putExtra(key, packageName)
            .putExtra(":settings:show_fragment_args", Bundle().apply { putString(key, packageName) }),
    )
}
