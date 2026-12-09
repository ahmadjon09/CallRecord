package uz.ovozdaftar.app.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.ovozdaftar.app.data.local.OvozDaftarDatabase
import uz.ovozdaftar.app.data.local.RecordingDao
import uz.ovozdaftar.app.data.local.RoomRecordingRepository
import uz.ovozdaftar.app.data.recording.RecordingFileStore
import uz.ovozdaftar.app.domain.repository.RecordingRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OvozDaftarDatabase =
        Room.databaseBuilder(context, OvozDaftarDatabase::class.java, "ovozdaftar.db").build()

    @Provides
    fun provideRecordingDao(database: OvozDaftarDatabase): RecordingDao = database.recordings()

    @Provides
    @Singleton
    fun provideRecordingFileStore(@ApplicationContext context: Context): RecordingFileStore = RecordingFileStore(context)

    @Provides
    @Singleton
    fun provideRecordingRepository(
        dao: RecordingDao,
        fileStore: RecordingFileStore,
    ): RecordingRepository = RoomRecordingRepository(dao, fileStore)
}
