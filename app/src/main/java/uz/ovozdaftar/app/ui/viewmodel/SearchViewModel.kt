package uz.ovozdaftar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.domain.repository.RecordingRepository
import uz.ovozdaftar.app.domain.search.SearchIndexQueryBuilder

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: RecordingRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")
    val queryText: StateFlow<String> = query

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<Recording>> = query
        .flatMapLatest { input ->
            val match = SearchIndexQueryBuilder.build(input)
            if (input.isBlank() || match == null) flowOf(emptyList()) else repository.search(match)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateQuery(value: String) {
        query.value = value
    }
}
