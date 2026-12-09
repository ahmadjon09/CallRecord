package uz.ovozdaftar.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userSettingsStore by preferencesDataStore(name = "user_settings")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val consentAccepted = booleanPreferencesKey("consent_accepted")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
        val monitoringEnabled = booleanPreferencesKey("monitoring_enabled")
        val autoRecordEnabled = booleanPreferencesKey("auto_record_enabled")
        val speakerMicAllowed = booleanPreferencesKey("speaker_mic_allowed")
        val noiseReduction = booleanPreferencesKey("noise_reduction")
        val automaticGain = booleanPreferencesKey("automatic_gain")
        val appLockEnabled = booleanPreferencesKey("app_lock_enabled")
        val retentionDays = intPreferencesKey("retention_days")
        val audioBitrate = intPreferencesKey("audio_bitrate")
        val languageTag = stringPreferencesKey("language_tag")
        val theme = stringPreferencesKey("theme")
    }

    val settings: Flow<UserSettings> = context.userSettingsStore.data
        .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
        .map { preferences ->
            UserSettings(
                consentAccepted = preferences[Keys.consentAccepted] ?: false,
                onboardingComplete = preferences[Keys.onboardingComplete] ?: false,
                monitoringEnabled = preferences[Keys.monitoringEnabled] ?: false,
                autoRecordEnabled = preferences[Keys.autoRecordEnabled] ?: false,
                speakerMicAllowed = preferences[Keys.speakerMicAllowed] ?: false,
                noiseReduction = preferences[Keys.noiseReduction] ?: true,
                automaticGain = preferences[Keys.automaticGain] ?: true,
                appLockEnabled = preferences[Keys.appLockEnabled] ?: false,
                retentionDays = preferences[Keys.retentionDays] ?: 0,
                audioBitrate = preferences[Keys.audioBitrate] ?: 64_000,
                languageTag = preferences[Keys.languageTag] ?: AUTO_LANGUAGE,
                theme = preferences[Keys.theme] ?: THEME_SYSTEM,
            )
        }

    suspend fun acceptConsent() = context.userSettingsStore.edit { it[Keys.consentAccepted] = true }
    suspend fun completeOnboarding() = context.userSettingsStore.edit { it[Keys.onboardingComplete] = true }
    suspend fun setMonitoringEnabled(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.monitoringEnabled] = enabled }
    suspend fun setAutoRecordEnabled(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.autoRecordEnabled] = enabled }
    suspend fun setSpeakerMicAllowed(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.speakerMicAllowed] = enabled }
    suspend fun setNoiseReduction(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.noiseReduction] = enabled }
    suspend fun setAutomaticGain(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.automaticGain] = enabled }
    suspend fun setAppLockEnabled(enabled: Boolean) = context.userSettingsStore.edit { it[Keys.appLockEnabled] = enabled }
    suspend fun setRetentionDays(days: Int) = context.userSettingsStore.edit { it[Keys.retentionDays] = days.coerceAtLeast(0) }
    suspend fun setAudioBitrate(bitsPerSecond: Int) = context.userSettingsStore.edit { it[Keys.audioBitrate] = bitsPerSecond.coerceIn(32_000, 128_000) }
    suspend fun setLanguageTag(tag: String) = context.userSettingsStore.edit { it[Keys.languageTag] = tag }
    suspend fun setTheme(theme: String) = context.userSettingsStore.edit { it[Keys.theme] = theme }

    companion object {
        const val AUTO_LANGUAGE = "auto"
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}

data class UserSettings(
    val consentAccepted: Boolean = false,
    val onboardingComplete: Boolean = false,
    val monitoringEnabled: Boolean = false,
    val autoRecordEnabled: Boolean = false,
    val speakerMicAllowed: Boolean = false,
    val noiseReduction: Boolean = true,
    val automaticGain: Boolean = true,
    val appLockEnabled: Boolean = false,
    /** 0 disables automatic cleanup. */
    val retentionDays: Int = 0,
    val audioBitrate: Int = 64_000,
    /** "auto" follows Android's per-app/system locale. */
    val languageTag: String = UserPreferencesRepository.AUTO_LANGUAGE,
    val theme: String = UserPreferencesRepository.THEME_SYSTEM,
)
