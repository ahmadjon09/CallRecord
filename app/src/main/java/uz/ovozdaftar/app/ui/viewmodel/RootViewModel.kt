package uz.ovozdaftar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository
import uz.ovozdaftar.app.data.preferences.UserSettings

@HiltViewModel
class RootViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
) : ViewModel() {
    val settings: StateFlow<UserSettings> = preferences.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    fun acceptConsent() = viewModelScope.launch { preferences.acceptConsent() }
    fun completeOnboarding() = viewModelScope.launch { preferences.completeOnboarding() }
    fun setAutoRecord(enabled: Boolean) = viewModelScope.launch { preferences.setAutoRecordEnabled(enabled) }
    fun setMonitoring(enabled: Boolean) = viewModelScope.launch { preferences.setMonitoringEnabled(enabled) }
    fun setMicFallback(enabled: Boolean) = viewModelScope.launch { preferences.setSpeakerMicAllowed(enabled) }
    fun setNoiseReduction(enabled: Boolean) = viewModelScope.launch { preferences.setNoiseReduction(enabled) }
    fun setAutomaticGain(enabled: Boolean) = viewModelScope.launch { preferences.setAutomaticGain(enabled) }
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setAppLockEnabled(enabled) }
    fun setRetentionDays(days: Int) = viewModelScope.launch { preferences.setRetentionDays(days) }
    fun setBitrate(bitsPerSecond: Int) = viewModelScope.launch { preferences.setAudioBitrate(bitsPerSecond) }
    fun setLanguage(tag: String) = viewModelScope.launch { preferences.setLanguageTag(tag) }
    fun setTheme(theme: String) = viewModelScope.launch { preferences.setTheme(theme) }
}
