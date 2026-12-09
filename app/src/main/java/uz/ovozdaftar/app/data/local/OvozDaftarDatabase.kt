package uz.ovozdaftar.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RecordingEntity::class, RecordingFtsEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class OvozDaftarDatabase : RoomDatabase() {
    abstract fun recordings(): RecordingDao
}
