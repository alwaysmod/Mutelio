package com.alwaysmod.mutelio.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import com.alwaysmod.mutelio.BuildConfig
import com.alwaysmod.mutelio.core.Download
import com.alwaysmod.mutelio.core.Versions
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import org.json.JSONObject

data class Release(val version: String, val url: String, val sha256: String?)

object Updater {
    /** The newest GitHub release if it is newer than this build, else null. Call off the main thread. */
    fun check(): Release? {
        val connection = open(BuildConfig.UPDATE_URL)
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            if (connection.responseCode == 404) return null // no release published yet
            if (connection.responseCode != 200) throw IOException("GitHub answered ${connection.responseCode}")
            val json = JSONObject(connection.inputStream.bufferedReader().readText())
            val version = json.getString("tag_name").removePrefix("v")
            if (!Versions.isNewer(version, BuildConfig.VERSION_NAME)) return null
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map(assets::getJSONObject)
                .firstOrNull { it.getString("name").endsWith(".apk") } ?: return null
            val digest = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")
            return Release(version, apk.getString("browser_download_url"), digest)
        } finally {
            connection.disconnect()
        }
    }

    /** Downloads and hands the APK to Android, which checks its signature and asks the user. */
    fun install(context: Context, release: Release, onProgress: (Download) -> Unit = {}) {
        val file = File(context.cacheDir, "update.apk")
        try {
            download(release, file, onProgress)
            handOver(context, file)
        } finally {
            file.delete()
        }
    }

    private fun download(release: Release, file: File, onProgress: (Download) -> Unit) {
        val connection = open(release.url)
        try {
            if (connection.responseCode != 200) throw IOException("Download failed (${connection.responseCode})")
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                file.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        done += read
                        onProgress(Download.of(done, total))
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        release.sha256?.let { expected ->
            if (!sha256(file).equals(expected, ignoreCase = true)) throw IOException("Download was damaged")
        }
    }

    private fun handOver(context: Context, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("mutelio.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val result = PendingIntent.getBroadcast(
                    context, id,
                    Intent(context, InstallReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(result.intentSender)
            }
        } catch (e: Exception) {
            // An unfinished session would keep its copy of the APK.
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "Mutelio")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
