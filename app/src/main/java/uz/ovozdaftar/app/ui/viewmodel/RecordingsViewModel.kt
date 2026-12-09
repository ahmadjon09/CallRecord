package uz.ovozdaftar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.domain.repository.RecordingRepository

@HiltViewModel
class RecordingsViewModel @Inject constructor(
    private val repository: RecordingRepository,
) : ViewModel() {
    val recordings: StateFlow<List<Recording>> = repository.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun toggleFavorite(recording: Recording) = viewModelScope.launch {
        repository.setFavorite(recording.id, !recording.isFavorite)
    }

    fun saveNotes(id: Long, notes: String, tags: String) = viewModelScope.launch {
        repository.updateNotesAndTags(id, notes, tags)
    }

    fun delete(recording: Recording) = viewModelScope.launch {
        repository.delete(recording.id)
    }
}
