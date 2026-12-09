package uz.ovozdaftar.app.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.ovozdaftar.app.data.recording.RecordingFileStore
import uz.ovozdaftar.app.domain.model.ContactSummary
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.domain.repository.RecordingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomRecordingRepository @Inject constructor(
    private val dao: RecordingDao,
    private val fileStore: RecordingFileStore,
) : RecordingRepository {
    override fun observeAll(): Flow<List<Recording>> = dao.observeAll().map { rows -> rows.map(RecordingEntity::toDomain) }

    override fun search(matchExpression: String): Flow<List<Recording>> =
        dao.search(matchExpression).map { rows -> rows.map(RecordingEntity::toDomain) }

    override fun observeContactSummaries(): Flow<List<ContactSummary>> =
        dao.observeContactSummaries().map { rows ->
            rows.map { row ->
                ContactSummary(
                    phoneE164 = row.phoneE164,
                    displayName = row.displayName,
                    callCount = row.callCount,
                    totalDurationSeconds = row.totalDurationSeconds,
                    lastCallEpochMillis = row.lastCallEpochMillis,
                )
            }
        }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    override suspend fun updateNotesAndTags(id: Long, notes: String, tags: String) =
        dao.updateNotesAndTags(id, notes.trim(), tags.trim())

    override suspend fun delete(id: Long) {
        val row = dao.getById(id) ?: return
        if (fileStore.delete(row.mediaUri)) dao.deleteById(id)
    }
}

private fun RecordingEntity.toDomain() = Recording(
    id = id,
    callKey = callKey,
    displayName = displayName,
    phoneE164 = phoneE164,
    phoneSearch = phoneSearch,
    startedAtEpochMillis = startedAtEpochMillis,
    durationSeconds = durationSeconds,
    direction = direction,
    mediaUri = mediaUri,
    notes = notes,
    tags = tags,
    isFavorite = isFavorite,
    isEncrypted = isEncrypted,
    isFinalized = isFinalized,
    captureStrategy = captureStrategy,
    qualityWarning = qualityWarning,
)
