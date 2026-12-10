package uz.ovozdaftar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.ovozdaftar.app.data.contacts.ContactsRepository
import uz.ovozdaftar.app.domain.model.ContactSummary
import uz.ovozdaftar.app.domain.model.DeviceContact
import uz.ovozdaftar.app.domain.repository.RecordingRepository

@HiltViewModel
class ContactsViewModel @Inject constructor(
    repository: RecordingRepository,
    private val contactsRepository: ContactsRepository,
) : ViewModel() {
    val contacts: StateFlow<List<ContactSummary>> = repository.observeContactSummaries().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val _deviceContacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val deviceContacts: StateFlow<List<DeviceContact>> = _deviceContacts.asStateFlow()

    private val _isLoadingDeviceContacts = MutableStateFlow(false)
    val isLoadingDeviceContacts: StateFlow<Boolean> = _isLoadingDeviceContacts.asStateFlow()

    private var loadJob: Job? = null

    fun refreshDeviceContacts() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoadingDeviceContacts.value = true
            try {
                _deviceContacts.value = contactsRepository.getDeviceContacts()
            } finally {
                _isLoadingDeviceContacts.value = false
            }
        }
    }

    fun clearDeviceContacts() {
        loadJob?.cancel()
        loadJob = null
        _deviceContacts.value = emptyList()
        _isLoadingDeviceContacts.value = false
    }
}
