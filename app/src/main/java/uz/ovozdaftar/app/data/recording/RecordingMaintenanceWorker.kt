package uz.ovozdaftar.app.data.recording

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import uz.ovozdaftar.app.data.local.RecordingDao
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository
import java.util.concurrent.TimeUnit

@HiltWorker
class RecordingMaintenanceWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val dao: RecordingDao,
    private val fileStore: RecordingFileStore,
    private val preferences: UserPreferencesRepository,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val settings = preferences.settings.first()
            val now = System.currentTimeMillis()
            val abandonedCutoff = now - ABANDONED_CAPTURE_AGE_MS
            dao.findUnfinished()
                .filter { it.startedAtEpochMillis < abandonedCutoff }
                .forEach { row ->
                    if (fileStore.delete(row.mediaUri)) dao.deleteById(row.id)
                }

            if (settings.retentionDays > 0) {
                val retentionCutoff = now - TimeUnit.DAYS.toMillis(settings.retentionDays.toLong())
                dao.findExpired(retentionCutoff).forEach { row ->
                    if (row.isFinalized && fileStore.delete(row.mediaUri)) dao.deleteById(row.id)
                }
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val ABANDONED_CAPTURE_AGE_MS = 24L * 60L * 60L * 1_000L
    }
}
