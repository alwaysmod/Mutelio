package com.alwaysmod.mutelio.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import com.alwaysmod.mutelio.core.Ringer
import com.alwaysmod.mutelio.core.RingerPlan
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.core.Sessions
import com.alwaysmod.mutelio.core.TimeRules
import com.alwaysmod.mutelio.data.SessionStore
import com.alwaysmod.mutelio.live.LiveCountdown
import com.alwaysmod.mutelio.ringer.Buzzer
import com.alwaysmod.mutelio.ringer.RingerController

/**
 * The one place that turns stored timers into phone state. Every change, alarm and reboot ends in
 * [sync], which sets the ringer, updates the countdown and arms a single alarm for the next
 * start or end. Nothing keeps running in between.
 */
object Engine {
    /** [attempt] counts the retries made since the ringer last ignored a change. */
    fun sync(context: Context, now: Long = System.currentTimeMillis(), attempt: Int = 0) {
        val store = SessionStore(context)
        // Timers ended or removed by hand are already gone from the store, so these ran out.
        val (all, expired) = store.sessions.partition { it.end > now }
        store.sessions = all

        val controller = RingerController(context)
        val before = store.ringer
        val change = RingerPlan.reconcile(
            Sessions.desiredMode(all, now),
            Sessions.active(all, now).map { it.id }.toSet(),
            controller.current(),
            before,
            expired.isNotEmpty(),
        )
        try {
            change.set?.let(controller::set)
            val actual = controller.current()
            store.ringer = RingerPlan.settle(before, change, actual)
            // After the switch, and only once it has taken: a silent phone would swallow the buzz.
            if (change.buzz && actual == Ringer.NORMAL) Buzzer(context).once()
        } catch (e: SecurityException) {
            // Do Not Disturb access was withdrawn; keep the old state so it is retried.
            Log.w("Mutelio", "Cannot change the ringer", e)
            store.ringer = RingerPlan.settle(before, change, controller.current())
        }

        LiveCountdown.update(context, all, now)
        arm(context, Sessions.nextBoundary(all, now), boundary(context))
        // Without this a phone that ignored the switch back to sound would stay silent.
        val retry = RingerPlan.nextAttempt(change, controller.current(), attempt)
        arm(context, retry?.let { now + TimeRules.MINUTE }, retry(context, retry ?: 0))
    }

    fun add(context: Context, session: Session) {
        val store = SessionStore(context)
        store.sessions = store.sessions.filterNot { it.id == session.id } + Sessions.capped(session)
        sync(context)
    }

    fun remove(context: Context, id: String) {
        val store = SessionStore(context)
        store.sessions = store.sessions.filterNot { it.id == id }
        sync(context)
    }

    fun extend(context: Context, minutes: Int) {
        val store = SessionStore(context)
        val now = System.currentTimeMillis()
        val before = store.sessions
        store.sessions = Sessions.extend(before, now, minutes)
        val end = Sessions.blockEnd(before, now)
        if (end != null && end != TimeRules.FOREVER && Sessions.blockEnd(store.sessions, now) != end + minutes * TimeRules.MINUTE) {
            Toast.makeText(context.applicationContext, "A timer can last 8 hours at most", Toast.LENGTH_SHORT).show()
        }
        sync(context)
    }

    /** Applies the [steps] of one turn of the dial together. */
    fun moveEnd(context: Context, steps: List<Int>) {
        val store = SessionStore(context)
        store.sessions = Sessions.moveEnd(store.sessions, System.currentTimeMillis(), steps)
        sync(context)
    }

    fun makeEndless(context: Context) {
        val store = SessionStore(context)
        store.sessions = Sessions.makeEndless(store.sessions, System.currentTimeMillis())
        sync(context)
    }

    fun endNow(context: Context) {
        val store = SessionStore(context)
        store.sessions = Sessions.endNow(store.sessions, System.currentTimeMillis())
        sync(context)
    }

    private fun boundary(context: Context) = alarm(context, 0, Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.BOUNDARY))

    private fun retry(context: Context, attempt: Int) = alarm(
        context, 6,
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.RETRY).putExtra(AlarmReceiver.ATTEMPT, attempt),
    )

    private fun alarm(context: Context, code: Int, intent: Intent) =
        PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun arm(context: Context, at: Long?, intent: PendingIntent) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        when {
            at == null -> alarms.cancel(intent)
            alarms.canScheduleExactAlarms() -> alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}
