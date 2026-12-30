package com.alwaysmod.mutelio.ui

import com.alwaysmod.mutelio.ui.theme.Page as PageBrush
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.ui.geometry.Rect
import android.content.ContextWrapper
import android.app.Activity
import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.alwaysmod.mutelio.alarm.Engine
import com.alwaysmod.mutelio.calendar.CalendarEvent
import com.alwaysmod.mutelio.calendar.CalendarRepo
import com.alwaysmod.mutelio.core.Download
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.QuickMute
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.core.Sessions
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.ringer.RingerController
import com.alwaysmod.mutelio.update.Release
import com.alwaysmod.mutelio.update.UpdateNotices
import com.alwaysmod.mutelio.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Page { Main, Settings }
private enum class Panel { None, Events, Upcoming }
private data class Shown(val page: Page, val end: Long?, val mode: Mode)

private class Leaving(val close: Boolean, val intoChip: Boolean)

private tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()

@Composable
fun App(installAsked: Boolean = false, onInstallTaken: () -> Unit = {}) {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    val ringer = remember { RingerController(context) }
    val scope = rememberCoroutineScope()

    // Ticks once a second, only while the app is on screen.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var revision by remember { mutableIntStateOf(0) }
    // When the set-timer screen last came up: its track starts here and does not follow the clock.
    var opened by remember { mutableLongStateOf(now) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            opened = System.currentTimeMillis()
            while (true) {
                now = System.currentTimeMillis()
                delay(1000 - now % 1000)
            }
        }
    }

    val sessions = remember(now, revision) { store.sessions.filter { it.end > now } }
    var mode by remember { mutableStateOf(store.mode) }
    var laterStart by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickedEnd by rememberSaveable { mutableStateOf<Long?>(null) }
    var label by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableStateOf(Page.Main) }
    var planning by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf(Panel.None) }
    var askAccess by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<Release?>(null) }
    var updateStatus by remember { mutableStateOf("") }
    var download by remember { mutableStateOf<Download?>(null) }
    /** A timer just set: the face plays over the dial, then maybe the app gets out of the way. */
    var shushing by remember { mutableStateOf<Leaving?>(null) }
    var dial by remember { mutableStateOf(Rect.Zero) }
    // The countdown's ring at the moment End now was tapped, for the set-timer dial to refill from.
    var endedFrom by remember { mutableStateOf<Arc?>(null) }
    LaunchedEffect(endedFrom) {
        if (endedFrom != null) {
            delay(MORPH_MILLIS + 200L)
            endedFrom = null
        }
    }

    laterStart?.let { if (it <= now) laterStart = null }
    val start = laterStart ?: now
    val from = TimeRules.floor(laterStart ?: opened)
    val end = TimeRules.shownEnd(pickedEnd, from, start)

    val minute = now / TimeRules.MINUTE
    val events = remember(minute, revision) { CalendarRepo.upcoming(context, now) }

    fun checkForUpdate(announce: Boolean) {
        scope.launch {
            if (announce) updateStatus = "Checking\u2026"
            val result = withContext(Dispatchers.IO) { runCatching { Updater.check() } }
            result.onSuccess {
                release = it
                store.lastUpdateCheck = System.currentTimeMillis()
                updateStatus = if (it == null) "You have the latest version." else "Version ${it.version} is ready."
                if (it == null) UpdateNotices.clear(context)
            }.onFailure { updateStatus = if (announce) "Could not reach GitHub." else "" }
        }
    }
    LaunchedEffect(Unit) { checkForUpdate(false) }

    fun install(found: Release) {
        if (download != null) return
        if (!context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(context, "Allow Mutelio to install updates, then tap Install again", Toast.LENGTH_LONG).show()
            context.open(context.appSettings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
            return
        }
        download = Download(null)
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { Updater.install(context.applicationContext, found) { download = it } } }
                .also { download = null }
                .onFailure { Toast.makeText(context, "Update failed: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }

    LaunchedEffect(installAsked) {
        if (!installAsked) return@LaunchedEffect
        onInstallTaken()
        UpdateNotices.clear(context)
        // On its own scope: taking the request above ends this effect.
        scope.launch {
            val result = release?.let { Result.success(it) } ?: withContext(Dispatchers.IO) { runCatching { Updater.check() } }
            val found = result.getOrNull()
            if (found != null) {
                release = found
                install(found)
            } else {
                val why = if (result.isFailure) "Could not reach GitHub." else "You have the latest version."
                Toast.makeText(context, why, Toast.LENGTH_LONG).show()
            }
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(RequestPermission()) { Engine.sync(context); revision++ }
    val calendarPermission = rememberLauncherForActivityResult(RequestPermission()) { granted ->
        revision++
        if (granted) panel = Panel.Events
    }
    fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun add(session: Session): Boolean {
        if (!ringer.hasAccess()) {
            askAccess = true
            return false
        }
        askNotifications()
        Engine.add(context, session)
        now = System.currentTimeMillis()
        revision++
        return true
    }

    fun reset() {
        laterStart = null
        pickedEnd = null
        label = ""
        opened = System.currentTimeMillis()
    }

    // Gets out of the way only when nothing is waiting on an answer; the chip needs notifications.
    fun shush(startsNow: Boolean) {
        val leave = NotificationManagerCompat.from(context).areNotificationsEnabled()
        shushing = Leaving(leave, intoChip = leave && startsNow)
    }

    fun start() {
        val at = System.currentTimeMillis()
        val from = laterStart ?: at
        if (add(Session("timer:$at", from, end, mode, label))) {
            shush(startsNow = from <= at)
            if (laterStart != null) {
                Toast.makeText(context, "Set for ${TimeRules.format(from)} to ${TimeRules.format(end)}", Toast.LENGTH_SHORT).show()
            }
            planning = false
            reset()
        }
    }

    fun quick(minutes: Int) {
        val session = QuickMute.session(System.currentTimeMillis(), minutes, mode)
        if (add(session)) {
            shush(startsNow = true)
            planning = false
            reset()
        }
    }

    fun toggle(event: CalendarEvent) {
        if (sessions.any { it.id == event.id }) {
            Engine.remove(context, event.id)
            revision++
        } else {
            add(Session(event.id, maxOf(event.begin, System.currentTimeMillis()), event.end, mode, event.title))
        }
    }

    fun openCalendar() {
        if (CalendarRepo.hasPermission(context)) panel = Panel.Events else calendarPermission.launch(Manifest.permission.READ_CALENDAR)
    }

    fun pickStart() {
        val dialog = TimePickerDialog(context, { _, hour, minuteOfHour ->
            val at = TimeRules.laterStart(hour, minuteOfHour, System.currentTimeMillis())
            if (at == null) {
                Toast.makeText(context, "Choose a time within the next 12 hours", Toast.LENGTH_LONG).show()
            } else {
                laterStart = at
                pickedEnd = null
            }
        }, java.time.LocalTime.now().hour, java.time.LocalTime.now().minute, false)
        dialog.setButton(TimePickerDialog.BUTTON_NEUTRAL, "Now") { _, _ -> laterStart = null; pickedEnd = null }
        dialog.show()
    }

    fun pickEnd() {
        val suggested = java.time.LocalTime.now().plusMinutes(30)
        TimePickerDialog(context, { _, hour, minuteOfHour ->
            val from = System.currentTimeMillis()
            val at = TimeRules.laterStart(hour, minuteOfHour, from)
            if (at == null || at - from > TimeRules.MAX_LENGTH) {
                Toast.makeText(context, "Choose a time within the next 8 hours", Toast.LENGTH_LONG).show()
            } else {
                store.sessions = Sessions.endAt(store.sessions, from, at)
                Engine.sync(context)
                now = System.currentTimeMillis()
                revision++
            }
        }, suggested.hour, suggested.minute, false).show()
    }

    val activeEnd = Sessions.blockEnd(sessions, now)
    val upcoming = Sessions.upcoming(sessions, now)
    val event = events.firstOrNull()

    BackHandler(page == Page.Settings) { page = Page.Main }
    BackHandler(page == Page.Main && planning && activeEnd != null) { planning = false }

    // The set-timer screen comes back when a timer ends, or to plan another one.
    LaunchedEffect(activeEnd == null, planning) { opened = System.currentTimeMillis() }

    // The home screen stays up while the face plays over its dial.
    val showActive = activeEnd != null && !planning && shushing == null
    // The dial is shared by both screens: it stays put while everything around it cross-fades.
    // The page colour sits behind both screens, so nothing flashes while one fades out and the next in.
    // Each screen keeps the values it was showing, so the one fading out does not redraw as the next one.
    val shown = Shown(page, activeEnd.takeIf { showActive }, Sessions.desiredMode(sessions, now) ?: mode)
    SharedTransitionLayout(Modifier.background(PageBrush)) {
        AnimatedContent(
            targetState = shown,
            contentKey = { it.page to (it.end != null) },
            transitionSpec = {
                // Ending a timer is slower: the countdown screen fades out, then the set-timer screen fades in.
                if (endedFrom != null && initialState.end != null && targetState.end == null) {
                    fadeIn(tween(600, delayMillis = 350)) togetherWith fadeOut(tween(400))
                } else {
                    fadeIn(tween(300)) togetherWith fadeOut(tween(200))
                }
            },
            label = "screen",
        ) { (shownPage, shownEnd, shownMode) ->
            val sharedDial = Modifier.sharedElement(rememberSharedContentState("dial"), this@AnimatedContent)
            when {
                shownPage == Page.Settings -> {
                    val promoted = NotificationManagerCompat.from(context).canPostPromotedNotifications()
                    val access = ringer.hasAccess()
                    val notify = NotificationManagerCompat.from(context).areNotificationsEnabled()
                    val calendar = CalendarRepo.hasPermission(context)
                    val installs = context.packageManager.canRequestPackageInstalls()
                    val notificationSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    SettingsScreen(
                        buildList {
                            add(Setting("Do Not Disturb access", if (access) "Allowed" else "Needed to silence your phone", if (access) "Change" else "Allow", !access) {
                                context.openDndAccess()
                            })
                            add(Setting("Notifications", if (notify) "Allowed" else "Needed for the countdown", if (notify) "Change" else "Allow", !notify) {
                                context.open(notificationSettings)
                            })
                            add(Setting("Calendar", if (calendar) "Allowed" else "Needed to pick events", if (calendar) "Change" else "Allow", !calendar) {
                                context.open(context.appSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS))
                            })
                            if (Build.VERSION.SDK_INT >= 36) {
                                add(Setting("Live countdown", if (promoted) "Allowed by Android" else "Turn on Live Updates", "Open", !promoted) {
                                    context.open(
                                        Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS").putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                                        notificationSettings,
                                    )
                                })
                                add(Setting("Not in the Now Bar?", "Turn on Live notifications for all apps", "Open", false) {
                                    context.open(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                })
                            }
                            add(Setting("App updates", if (installs) "Can install" else "Allow installing updates", if (installs) "Change" else "Allow", !installs) {
                                context.open(context.appSettings(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
                            })
                            val found = release
                            val detail = download?.let { d -> "Downloading" + d.percent?.let { " $it%" }.orEmpty() }
                                ?: found?.let { "${it.version} is ready" } ?: "Checked daily"
                            add(Setting("Check for updates", detail, if (found != null) "Install" else "Check", found != null, download) {
                                if (found != null) install(found) else checkForUpdate(true)
                            })
                        },
                        updateStatus,
                    ) { page = Page.Main }
                }
                shownEnd != null -> ActiveScreen(
                    shownMode, now, shownEnd,
                    onExtend = { Engine.extend(context, 15); revision++ },
                    onEnd = {
                        val left = if (shownEnd == TimeRules.FOREVER) TimeRules.FOREVER else shownEnd - now
                        endedFrom = Arc((now % (60 * TimeRules.MINUTE)) / TimeRules.MINUTE.toFloat(), left / TimeRules.MINUTE.toFloat(), left)
                        Engine.endNow(context)
                        revision++
                    },
                    onPlan = { planning = true },
                    onSettings = { page = Page.Settings },
                    updateVersion = release?.version,
                    download = download,
                    onInstallUpdate = { release?.let(::install) },
                    dialModifier = sharedDial,
                    since = Sessions.active(sessions, now).filter { it.end == TimeRules.FOREVER }.minOfOrNull { it.start },
                    onSetEnd = ::pickEnd,
                    onTurn = { Engine.moveEnd(context, it); revision++ },
                )
                else -> HomeScreen(
                    HomeState(
                        mode, now, from, laterStart, end,
                        eventTitle = event?.title ?: "Calendar",
                        eventWhen = when {
                            event == null -> ""
                            event.begin <= now -> "ends"
                            else -> "starts"
                        },
                        eventDetail = when {
                            !CalendarRepo.hasPermission(context) -> "Connect"
                            event == null -> "No events"
                            event.begin <= now -> TimeRules.format(event.end)
                            else -> TimeRules.format(event.begin)
                        },
                        upcomingDetail = upcoming.firstOrNull()?.let { "${upcoming.size} set, next ${TimeRules.format(it.start)}" } ?: "Nothing planned",
                        updateVersion = release?.version,
                        download = download,
                        canReset = pickedEnd != null || laterStart != null,
                    ),
                    HomeActions(
                        mode = { mode = it; store.mode = it },
                        step = { minutes ->
                            // Read pickedEnd here: a fast drag sends several steps before the screen redraws.
                            val begins = laterStart ?: now
                            val track = TimeRules.floor(laterStart ?: opened)
                            val current = TimeRules.shownEnd(pickedEnd, track, begins)
                            pickedEnd = TimeRules.step(current, minutes, begins).coerceAtMost(TimeRules.latestEnd(track))
                            label = ""
                        },
                        quick = ::quick,
                        pickStart = ::pickStart,
                        event = {
                            if (event == null) {
                                openCalendar()
                            } else {
                                // One tap fills the dial from the event; the button below confirms.
                                laterStart = event.begin.takeIf { it > System.currentTimeMillis() }
                                pickedEnd = event.end
                                label = event.title
                            }
                        },
                        upcoming = { panel = Panel.Upcoming },
                        calendar = ::openCalendar,
                        settings = { page = Page.Settings },
                        installUpdate = { release?.let(::install) },
                        start = ::start,
                        reset = ::reset,
                    ),
                    onDialPlaced = { dial = it },
                    dialModifier = sharedDial,
                    morphFrom = endedFrom,
                )
            }
        }
    }

    when (panel) {
        Panel.Events -> EventsSheet(events, now, mode, sessions.map { it.id }.toSet(), ::toggle) { panel = Panel.None }
        Panel.Upcoming -> UpcomingSheet(upcoming, { Engine.remove(context, it.id); revision++ }) { panel = Panel.None }
        Panel.None -> Unit
    }

    shushing?.let {
        Shush(dial, it.intoChip) {
            shushing = null
            // The timer runs on alarms, so nothing needs the app to stay open.
            if (it.close) context.activity()?.moveTaskToBack(true)
        }
    }

    FirstRunSetup()

    if (askAccess) {
        AlertDialog(
            onDismissRequest = { askAccess = false },
            title = { Text("Allow Do Not Disturb access") },
            text = { Text("Android needs this before Mutelio can silence your phone and switch it back. Turn it on for Mutelio, then come back.") },
            confirmButton = {
                TextButton({ askAccess = false; context.openDndAccess() }) { Text("Open settings") }
            },
            dismissButton = { TextButton({ askAccess = false }) { Text("Not now") } },
        )
    }
}
