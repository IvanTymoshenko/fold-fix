package app.foldfix

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Background update check every 12h, so the update notification comes without opening the app. */
class UpdateJob : JobService() {
    companion object {
        private const val JOB_ID = 7001

        /**
         * Ask the system for the periodic update check (builds with the self-updater). Debug builds
         * run it too, for testing; [Updater] never offers them an update.
         */
        fun schedule(ctx: Context) {
            if (!BuildConfig.SELF_UPDATE) return
            runCatching {
                val js = ctx.getSystemService(JobScheduler::class.java)
                if (js.getPendingJob(JOB_ID) != null) return
                val info = JobInfo.Builder(JOB_ID, ComponentName(ctx, UpdateJob::class.java))
                    .setPeriodic(TimeUnit.HOURS.toMillis(12), TimeUnit.HOURS.toMillis(2))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .build()
                js.schedule(info)
            }.onFailure { Log.w(TAG, "can't schedule update job", it) }
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        if (!BuildConfig.SELF_UPDATE) return false
        Log.i(TAG, "update job running")
        thread(name = "update-job", isDaemon = true) {
            try {
                val app = applicationContext
                if (Updater.checkNow(app) != null) Updater.notifyIfPending(app)
            } catch (e: Exception) {
                Log.w(TAG, "update job failed", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}
