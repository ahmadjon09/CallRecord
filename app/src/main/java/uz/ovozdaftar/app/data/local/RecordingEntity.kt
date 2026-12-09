package uz.ovozdaftar.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recordings",
    indices = [Index(value = ["startedAtEpochMillis"]), Index(value = ["phoneE164"])],
)
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val callKey: String,
    val displayName: String,
    val phoneE164: String,
    val phoneSearch: String,
    val startedAtEpochMillis: Long,
    val durationSeconds: Long,
    val direction: String,
    val mediaUri: String,
    val notes: String = "",
    val tags: String = "",
    val isFavorite: Boolean = false,
    val isEncrypted: Boolean = false,
    val isFinalized: Boolean = false,
    val captureStrategy: String = "",
    val qualityWarning: String = "",
)

@Fts4(contentEntity = RecordingEntity::class)
@Entity(tableName = "recordings_fts")
data class RecordingFtsEntity(
    @ColumnInfo(name = "displayName") val displayName: String,
    @ColumnInfo(name = "phoneSearch") val phoneSearch: String,
    @ColumnInfo(name = "notes") val notes: String,
    @ColumnInfo(name = "tags") val tags: String,
)
