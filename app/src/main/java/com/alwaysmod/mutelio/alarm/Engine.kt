package com.alwaysmod.mutelio.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.alwaysmod.mutelio.core.Ringer
import com.alwaysmod.mutelio.core.RingerPlan
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.core.Sessions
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
    fun sync(context: Context, now: Long = System.currentTimeMillis()) {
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
            if (change.buzz && actual == Ringer.NORMAL) Buzzer(context).twice()
        } catch (e: SecurityException) {
            // Do Not Disturb access was withdrawn; keep the old state so it is retried next time.
            Log.w("Mutelio", "Cannot change the ringer", e)
        }

        LiveCountdown.update(context, all, now)
        arm(context, Sessions.nextBoundary(all, now))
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
        store.sessions = Sessions.extend(store.sessions, System.currentTimeMillis(), minutes)
        sync(context)
    }

    fun moveEnd(context: Context, minutes: Int) {
        val store = SessionStore(context)
        store.sessions = Sessions.moveEnd(store.sessions, System.currentTimeMillis(), minutes)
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

    private fun arm(context: Context, at: Long?) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.BOUNDARY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        when {
            at == null -> alarms.cancel(intent)
            alarms.canScheduleExactAlarms() -> alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
            else -> alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent)
        }
    }
}
