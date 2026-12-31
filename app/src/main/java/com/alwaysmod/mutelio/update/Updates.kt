package com.alwaysmod.mutelio.update

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alwaysmod.mutelio.BuildConfig
import com.alwaysmod.mutelio.core.Download
import com.alwaysmod.mutelio.core.Versions
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.ui.appSettings
import com.alwaysmod.mutelio.ui.open
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The update the screens offer. Kept outside them, so turning the phone does not lose a download. */
object Updates {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var release by mutableStateOf<Release?>(null)
        private set
    var download by mutableStateOf<Download?>(null)
        private set
    var status by mutableStateOf("")
        private set

    /** Asks GitHub and remembers the answer. Call off the main thread. */
    fun fetch(context: Context): Release? {
        val found = Updater.check()
        val store = SessionStore(context)
        store.update = found
        store.lastUpdateCheck = System.currentTimeMillis()
        release = found
        return found
    }

    /** The app came up: offers what is already known, and asks again only if that is old. */
    fun open(context: Context) {
        val store = SessionStore(context)
        release = store.update?.takeIf { Versions.isNewer(it.version, BuildConfig.VERSION_NAME) }
        if (Versions.checkDue(store.lastUpdateCheck, System.currentTimeMillis())) check(context, announce = false)
    }

    fun check(context: Context, announce: Boolean) {
        val app = context.applicationContext
        scope.launch {
            if (announce) status = "Checking\u2026"
            withContext(Dispatchers.IO) { runCatching { fetch(app) } }.onSuccess {
                status = if (it == null) "You have the latest version." else "Version ${it.version} is ready."
                if (it == null) UpdateNotices.clear(app)
            }.onFailure { status = if (announce) "Could not reach GitHub." else "" }
        }
    }

    /** For the notification's button, which may come before this run has looked for a version. */
    fun installLatest(context: Context) {
        val app = context.applicationContext
        scope.launch {
            val result = release?.let { Result.success(it) } ?: withContext(Dispatchers.IO) { runCatching { fetch(app) } }
            val found = result.getOrNull()
            if (found != null) {
                install(app, found)
            } else {
                val why = if (result.isFailure) "Could not reach GitHub." else "You have the latest version."
                Toast.makeText(app, why, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Main thread only, which is what keeps two downloads from starting at once. */
    fun install(context: Context, found: Release) {
        if (download != null) return
        val app = context.applicationContext
        if (!app.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(app, "Allow Mutelio to install updates, then tap Install again", Toast.LENGTH_LONG).show()
            app.open(app.appSettings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        download = Download(null)
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { Updater.install(app, found) { download = it } } }
                .also { download = null }
                .onFailure { Toast.makeText(app, "Update failed: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
}
