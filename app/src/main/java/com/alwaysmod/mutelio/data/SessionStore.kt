package com.alwaysmod.mutelio.data

import android.content.Context
import android.content.SharedPreferences
import com.alwaysmod.mutelio.core.Mode
import com.alwaysmod.mutelio.core.Ringer
import com.alwaysmod.mutelio.core.RingerState
import com.alwaysmod.mutelio.core.Session
import com.alwaysmod.mutelio.update.Release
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
            prefs.getString("applied", null)?.let(Ringer::valueOf),
            prefs.getStringSet("activeIds", emptySet())!!.toSet(),
            prefs.getBoolean("ranOut", false),
        )
        set(value) = prefs.edit()
            .putString("applied", value.applied?.name)
            .putStringSet("activeIds", value.activeIds)
            .putBoolean("ranOut", value.ranOut)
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

    /** The newer version last found, so opening the app need not ask again. */
    var update: Release?
        get() {
            val version = prefs.getString("updateVersion", null) ?: return null
            return Release(version, prefs.getString("updateUrl", null) ?: return null, prefs.getString("updateSha256", null))
        }
        set(value) = prefs.edit()
            .putString("updateVersion", value?.version)
            .putString("updateUrl", value?.url)
            .putString("updateSha256", value?.sha256)
            .apply()

    /** The version last announced in a notification. */
    var notifiedVersion: String?
        get() = prefs.getString("notifiedVersion", null)
        set(value) = prefs.edit().putString("notifiedVersion", value).apply()

    /** Calls [onChange] when timers are changed from anywhere in the app, until the result is run. */
    fun watchSessions(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == "sessions") onChange() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var lastUpdateCheck: Long
        get() = prefs.getLong("lastUpdateCheck", 0)
        set(value) = prefs.edit().putLong("lastUpdateCheck", value).apply()
}
