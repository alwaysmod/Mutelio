package com.alwaysmod.mutelio.data

import android.content.Context
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.Ringer
import com.alwaysmod.mutelio.core.RingerState
import com.alwaysmod.mutelio.core.Session
import org.json.JSONArray
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("mutelio", Context.MODE_PRIVATE)

    var sessions: List<Session>
        get() {
            val array = JSONArray(prefs.getString("sessions", "[]"))
            return List(array.length()) { i ->
                val o = array.getJSONObject(i)
                Session(o.getString("id"), o.getLong("start"), o.getLong("end"), Mode.valueOf(o.getString("mode")), o.getString("label"))
            }
        }
        set(value) {
            val array = JSONArray()
            value.forEach {
                array.put(
                    JSONObject().put("id", it.id).put("start", it.start).put("end", it.end)
                        .put("mode", it.mode.name).put("label", it.label)
                )
            }
            prefs.edit().putString("sessions", array.toString()).apply()
        }

    var ringer: RingerState
        get() = RingerState(
            prefs.getString("previous", null)?.let(Ringer::valueOf),
            prefs.getString("applied", null)?.let(Ringer::valueOf),
            prefs.getStringSet("activeIds", emptySet())!!.toSet(),
        )
        set(value) = prefs.edit()
            .putString("previous", value.previous?.name)
            .putString("applied", value.applied?.name)
            .putStringSet("activeIds", value.activeIds)
            .apply()

    var mode: Mode
        get() = Mode.valueOf(prefs.getString("mode", Mode.SILENT.name)!!)
        set(value) = prefs.edit().putString("mode", value.name).apply()

    var setupDone: Boolean
        get() = prefs.getBoolean("setupDone", false)
        set(value) = prefs.edit().putBoolean("setupDone", value).apply()

    /** When the current quiet stretch began, so the progress bar doesn't jump as timers overlap. */
    var quietSince: Long?
        get() = prefs.getLong("quietSince", 0).takeIf { it > 0 }
        set(value) = prefs.edit().putLong("quietSince", value ?: 0).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong("lastUpdateCheck", 0)
        set(value) = prefs.edit().putLong("lastUpdateCheck", value).apply()
}
