package uz.ovozdaftar.app.data.recording

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object RecordingMaintenanceScheduler {
    private const val WORK_NAME = "ovozdaftar_recording_maintenance"

    fun ensureScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<RecordingMaintenanceWorker>(1, TimeUnit.DAYS).build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}
