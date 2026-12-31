package com.alwaysmod.mutelio.update

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.alwaysmod.mutelio.data.SessionStore
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** One short check a day, batched by Android with other apps' work. */
class UpdateJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            try {
                val store = SessionStore(applicationContext)
                // Once for each version: one that was dismissed stays dismissed.
                Updates.fetch(applicationContext)?.takeIf { it.version != store.notifiedVersion }?.let {
                    if (UpdateNotices.available(applicationContext, it.version)) store.notifiedVersion = it.version
                }
            } catch (_: Exception) {
                // offline or rate limited: tomorrow's run will do
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = false

    companion object {
        private const val ID = 1001

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            // Scheduling again would restart the day. The class is compared because
            // a job left by an earlier version could hold the same ID.
            if (scheduler.getPendingJob(ID)?.service?.className == UpdateJob::class.java.name) return
            scheduler.schedule(
                JobInfo.Builder(ID, ComponentName(context, UpdateJob::class.java))
                    .setPeriodic(TimeUnit.DAYS.toMillis(1))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
