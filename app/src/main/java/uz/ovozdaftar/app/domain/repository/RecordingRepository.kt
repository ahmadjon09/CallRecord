package uz.ovozdaftar.app.domain.repository

import kotlinx.coroutines.flow.Flow
import uz.ovozdaftar.app.domain.model.ContactSummary
import uz.ovozdaftar.app.domain.model.Recording

/** Domain boundary for local recording metadata and user-controlled file actions. */
interface RecordingRepository {
    fun observeAll(): Flow<List<Recording>>
    fun search(matchExpression: String): Flow<List<Recording>>
    fun observeContactSummaries(): Flow<List<ContactSummary>>
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun updateNotesAndTags(id: Long, notes: String, tags: String)
    suspend fun delete(id: Long)
}
