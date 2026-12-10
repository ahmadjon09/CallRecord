package uz.ovozdaftar.app.ui.screens

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository
import uz.ovozdaftar.app.data.recording.CallMonitorService
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.ui.components.displayTotalDuration
import uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel
import uz.ovozdaftar.app.ui.viewmodel.RootViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    rootViewModel: RootViewModel,
    recordingsViewModel: RecordingsViewModel,
    onDiagnostics: () -> Unit,
) {
    val settings by rootViewModel.settings.collectAsStateWithLifecycle()
    val recordings by recordingsViewModel.recordings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val monitorPermissions = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
    val startAutomaticRecording: () -> Unit = {
        rootViewModel.enableAutomaticRecording(settings.speakerMicAllowed) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, CallMonitorService::class.java).setAction(CallMonitorService.ACTION_START),
                )
            }.onFailure {
                rootViewModel.disableAutomaticRecording { }
                Toast.makeText(context, R.string.monitor_start_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val stopAutomaticRecording: () -> Unit = {
        rootViewModel.disableAutomaticRecording {
            runCatching {
                context.startService(
                    Intent(context, CallMonitorService::class.java).setAction(CallMonitorService.ACTION_STOP_MONITORING),
                )
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        val allGranted = results.values.all { it } && monitorPermissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            startAutomaticRecording()
        } else {
            Toast.makeText(context, R.string.monitor_permissions_required, Toast.LENGTH_LONG).show()
        }
    }
    var languageExpanded by rememberSaveable { mutableStateOf(false) }
    var themeExpanded by rememberSaveable { mutableStateOf(false) }
    var retentionExpanded by rememberSaveable { mutableStateOf(false) }

    val languageOptions = listOf(
        LanguageOption(UserPreferencesRepository.AUTO_LANGUAGE, R.string.language_auto),
        LanguageOption("en", R.string.language_english),
        LanguageOption("uz", R.string.language_uzbek_latin),
        LanguageOption("uz-Cyrl", R.string.language_uzbek_cyrillic),
        LanguageOption("ru", R.string.language_russian),
        LanguageOption("tr", R.string.language_turkish),
        LanguageOption("kk", R.string.language_kazakh),
        LanguageOption("tg", R.string.language_tajik),
        LanguageOption("ky", R.string.language_kyrgyz),
        LanguageOption("ar", R.string.language_arabic),
        LanguageOption("zh-CN", R.string.language_chinese),
        LanguageOption("es", R.string.language_spanish),
        LanguageOption("fr", R.string.language_french),
        LanguageOption("de", R.string.language_german),
        LanguageOption("hi", R.string.language_hindi),
        LanguageOption("id", R.string.language_indonesian),
        LanguageOption("pt", R.string.language_portuguese),
    )
    val themeOptions = listOf(
        UserPreferencesRepository.THEME_SYSTEM to R.string.theme_system,
        UserPreferencesRepository.THEME_LIGHT to R.string.theme_light,
        UserPreferencesRepository.THEME_DARK to R.string.theme_dark,
    )
    val retentionOptions = listOf(
        0 to R.string.retention_never,
        30 to R.string.retention_30_days,
        90 to R.string.retention_90_days,
        365 to R.string.retention_365_days,
    )
    val batterySteps = when (Build.MANUFACTURER.lowercase(Locale.ROOT)) {
        "samsung" -> R.string.battery_steps_samsung
        "xiaomi", "redmi", "poco" -> R.string.battery_steps_xiaomi
        "huawei", "honor" -> R.string.battery_steps_huawei
        "oppo", "realme", "oneplus" -> R.string.battery_steps_oppo
        "vivo", "iqoo" -> R.string.battery_steps_vivo
        "google" -> R.string.battery_steps_pixel
        else -> R.string.battery_steps_other
    }
    val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
    } else {
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    }
    val canUseAppLock = remember(context, Build.VERSION.SDK_INT) {
        val biometricAvailable = BiometricManager.from(context).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
        val secureDeviceCredential = context.getSystemService(KeyguardManager::class.java).isDeviceSecure
        biometricAvailable || (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && secureDeviceCredential)
    }
    val powerManager = context.getSystemService(PowerManager::class.java)
    val batteryExempt = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    val storageFreeBytes = remember(context) {
        runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(0L)
    }
    val totalSeconds = recordings.sumOf(Recording::durationSeconds)

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_settings)) }) }) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingSection(title = stringResource(R.string.settings_auto_record_title), icon = Icons.Outlined.Mic) {
                val automaticRecordingActive = settings.autoRecordEnabled && settings.monitoringEnabled
                SettingSwitch(
                    title = stringResource(R.string.settings_auto_record_title),
                    summary = stringResource(R.string.settings_auto_record_summary),
                    checked = automaticRecordingActive,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            stopAutomaticRecording()
                        } else {
                            val allGranted = monitorPermissions.all { permission ->
                                ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            }
                            if (allGranted) startAutomaticRecording()
                            else permissionLauncher.launch(monitorPermissions.toTypedArray())
                        }
                    },
                )
                Text(
                    stringResource(if (automaticRecordingActive) R.string.settings_monitor_active else R.string.settings_monitor_inactive),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingSwitch(
                    title = stringResource(R.string.settings_speaker_mic_title),
                    summary = stringResource(R.string.settings_speaker_mic_summary),
                    checked = settings.speakerMicAllowed,
                    onCheckedChange = rootViewModel::setMicFallback,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !settings.speakerMicAllowed) {
                    Text(stringResource(R.string.settings_no_capture_strategy_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Text(stringResource(R.string.settings_call_audio_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.settings_bitrate_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.settings_bitrate_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = settings.audioBitrate.toFloat(), onValueChange = { rootViewModel.setBitrate(it.toInt()) }, valueRange = 32_000f..128_000f, steps = 5)
                Text("${settings.audioBitrate / 1_000} kbps", style = MaterialTheme.typography.labelMedium)
            }

            SettingSection(title = stringResource(R.string.settings_storage_title), icon = Icons.Outlined.Info) {
                Text(stringResource(R.string.settings_storage_summary), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.storage_recording_count, recordings.size, displayTotalDuration(totalSeconds)), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.storage_free_space, formatBytes(storageFreeBytes)), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.storage_location), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { retentionExpanded = true }.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(stringResource(R.string.retention_title), fontWeight = FontWeight.Medium)
                        Text(stringResource(retentionOptions.firstOrNull { it.first == settings.retentionDays }?.second ?: R.string.retention_never), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("⌄", color = MaterialTheme.colorScheme.primary)
                    DropdownMenu(expanded = retentionExpanded, onDismissRequest = { retentionExpanded = false }) {
                        retentionOptions.forEach { (days, label) ->
                            DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                                retentionExpanded = false
                                rootViewModel.setRetentionDays(days)
                            })
                        }
                    }
                }
                Text(stringResource(R.string.retention_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SettingSection(title = stringResource(R.string.language_title), icon = Icons.Outlined.Language) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { languageExpanded = true }.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(stringResource(R.string.language_title), fontWeight = FontWeight.Medium)
                        Text(stringResource(languageOptions.firstOrNull { it.tag == settings.languageTag }?.label ?: R.string.language_auto), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("⌄", color = MaterialTheme.colorScheme.primary)
                    DropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                        languageOptions.forEach { option ->
                            DropdownMenuItem(text = { Text(stringResource(option.label)) }, onClick = {
                                languageExpanded = false
                                rootViewModel.setLanguage(option.tag)
                                val locales = if (option.tag == UserPreferencesRepository.AUTO_LANGUAGE) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(option.tag)
                                AppCompatDelegate.setApplicationLocales(locales)
                            })
                        }
                    }
                }
            }

            SettingSection(title = stringResource(R.string.theme_title), icon = Icons.Outlined.Info) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { themeExpanded = true }.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.theme_title), fontWeight = FontWeight.Medium)
                    Text(stringResource(themeOptions.firstOrNull { it.first == settings.theme }?.second ?: R.string.theme_system), color = MaterialTheme.colorScheme.primary)
                    DropdownMenu(expanded = themeExpanded, onDismissRequest = { themeExpanded = false }) {
                        themeOptions.forEach { (theme, label) ->
                            DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                                themeExpanded = false
                                rootViewModel.setTheme(theme)
                            })
                        }
                    }
                }
            }

            SettingSection(title = stringResource(R.string.battery_title), icon = Icons.Outlined.BatterySaver) {
                Text(stringResource(R.string.battery_summary), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(batterySteps), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.battery_state, stringResource(if (batteryExempt) R.string.diagnostic_yes else R.string.diagnostic_no)), style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }) {
                    Text(stringResource(R.string.battery_open_settings))
                }
            }

            SettingSection(title = stringResource(R.string.app_lock_title), icon = Icons.Outlined.Lock) {
                SettingSwitch(
                    title = stringResource(R.string.app_lock_title),
                    summary = stringResource(if (canUseAppLock) R.string.app_lock_summary else R.string.app_lock_unavailable),
                    checked = settings.appLockEnabled,
                    enabled = canUseAppLock || settings.appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (!enabled || canUseAppLock) rootViewModel.setAppLockEnabled(enabled)
                    },
                )
                Text(stringResource(R.string.app_lock_not_encryption), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SettingSection(title = stringResource(R.string.diagnostics_title), icon = Icons.Outlined.Info) {
                Text(stringResource(R.string.diagnostic_mic_limit), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onDiagnostics) { Text(stringResource(R.string.diagnostics_title)) }
            }

            SettingSection(title = stringResource(R.string.settings_privacy_title), icon = Icons.Outlined.Security) {
                Text(stringResource(R.string.settings_privacy_summary), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.privacy_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SettingSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    summary: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

private data class LanguageOption(val tag: String, val label: Int)

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    val units = listOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return "%.1f %s".format(java.util.Locale.ROOT, value, units[unit])
}
