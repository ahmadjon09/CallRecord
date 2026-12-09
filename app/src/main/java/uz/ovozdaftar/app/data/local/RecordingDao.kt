package uz.ovozdaftar.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY startedAtEpochMillis DESC")
    fun observeAll(): Flow<List<RecordingEntity>>

    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<RecordingEntity?>

    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RecordingEntity?

    @Query("""
        SELECT recordings.*
        FROM recordings
        INNER JOIN recordings_fts ON recordings_fts.rowid = recordings.id
        WHERE recordings_fts MATCH :matchExpression
        ORDER BY recordings.startedAtEpochMillis DESC
    """)
    fun search(matchExpression: String): Flow<List<RecordingEntity>>

    @Query("""
        SELECT phoneE164 AS phoneE164,
               MAX(displayName) AS displayName,
               COUNT(*) AS callCount,
               SUM(durationSeconds) AS totalDurationSeconds,
               MAX(startedAtEpochMillis) AS lastCallEpochMillis
        FROM recordings
        WHERE phoneE164 != ''
        GROUP BY phoneE164
        ORDER BY lastCallEpochMillis DESC
    """)
    fun observeContactSummaries(): Flow<List<ContactAggregate>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(recording: RecordingEntity): Long

    @Query("UPDATE recordings SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE recordings SET notes = :notes, tags = :tags WHERE id = :id")
    suspend fun updateNotesAndTags(id: Long, notes: String, tags: String)

    @Query("""
        UPDATE recordings
        SET displayName = :displayName,
            phoneE164 = :phoneE164,
            phoneSearch = :phoneSearch,
            direction = :direction,
            mediaUri = :mediaUri,
            qualityWarning = :qualityWarning
        WHERE id = :id
    """)
    suspend fun updateCallMetadata(
        id: Long,
        displayName: String,
        phoneE164: String,
        phoneSearch: String,
        direction: String,
        mediaUri: String,
        qualityWarning: String,
    )

    @Query("UPDATE recordings SET durationSeconds = :durationSeconds, isFinalized = :finalized WHERE id = :id")
    suspend fun finalizeRecording(id: Long, durationSeconds: Long, finalized: Boolean)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM recordings WHERE startedAtEpochMillis < :cutoffMillis AND isFavorite = 0 ORDER BY startedAtEpochMillis ASC")
    suspend fun findExpired(cutoffMillis: Long): List<RecordingEntity>

    @Query("SELECT * FROM recordings WHERE isFinalized = 0 ORDER BY startedAtEpochMillis DESC")
    suspend fun findUnfinished(): List<RecordingEntity>

    @Transaction
    suspend fun insertAndReturn(recording: RecordingEntity): RecordingEntity {
        val id = insert(recording)
        return recording.copy(id = id)
    }
}

data class ContactAggregate(
    val phoneE164: String,
    val displayName: String,
    val callCount: Int,
    val totalDurationSeconds: Long,
    val lastCallEpochMillis: Long,
)
