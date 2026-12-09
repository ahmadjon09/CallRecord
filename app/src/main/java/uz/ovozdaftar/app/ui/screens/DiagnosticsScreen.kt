package uz.ovozdaftar.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.data.recording.NativeVoiceCallStrategy
import uz.ovozdaftar.app.data.recording.SpeakerMicStrategy
import uz.ovozdaftar.app.ui.viewmodel.DiagnosticsViewModel
import uz.ovozdaftar.app.ui.viewmodel.TestState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = hiltViewModel(),
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val testState by viewModel.testState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.runMicrophoneTest()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.diagnostics_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null) } },
                actions = { IconButton(onClick = viewModel::refresh) { Icon(Icons.Outlined.Refresh, contentDescription = null) } },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            report?.let { value ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.diagnostic_model, "${value.manufacturer} ${value.model}"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.diagnostic_android, value.androidRelease, value.apiLevel))
                        val candidate = when (value.selectedStrategyId) {
                            NativeVoiceCallStrategy.ID -> stringResource(R.string.strategy_native_candidate)
                            SpeakerMicStrategy.ID -> stringResource(R.string.strategy_mic_fallback)
                            else -> stringResource(R.string.strategy_none)
                        }
                        Text(stringResource(R.string.diagnostic_selected_strategy, candidate))
                        Text(stringResource(R.string.diagnostic_microphone_permission, permissionLabel(value.microphonePermissionGranted)))
                        Text(stringResource(R.string.diagnostic_phone_permission, permissionLabel(value.phoneStatePermissionGranted)))
                        Text(stringResource(R.string.diagnostic_aac, permissionLabel(value.aacEncoderAvailable)))
                        Text(stringResource(R.string.diagnostic_unprocessed, permissionLabel(value.unprocessedInputAdvertised)))
                        Text(stringResource(R.string.diagnostic_input_devices, value.inputDeviceCount))
                    }
                }
                value.strategies.forEach { capability ->
                    val message = when (capability.reasonCode) {
                        "legacy_candidate" -> stringResource(R.string.diagnostic_legacy_native_unverified)
                        "protected_call_audio" -> stringResource(R.string.diagnostic_voice_call_blocked)
                        "microphone_acoustic_only" -> stringResource(R.string.diagnostic_mic_limit)
                        "disabled_by_user" -> stringResource(R.string.diagnostic_shizuku)
                        else -> stringResource(R.string.strategy_none)
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(capability.strategyId, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } ?: Text(stringResource(R.string.diagnostics_loading), style = MaterialTheme.typography.bodyLarge)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.diagnostics_test_notice), style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) viewModel.runMicrophoneTest() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        enabled = testState != TestState.RUNNING,
                    ) { Text(stringResource(R.string.diagnostics_test_button)) }
                    when (testState) {
                        TestState.RUNNING -> Text(stringResource(R.string.diagnostics_test_running))
                        TestState.SAVED -> Text(stringResource(R.string.diagnostics_test_done))
                        TestState.FAILED -> Text(stringResource(R.string.diagnostics_test_failed), color = MaterialTheme.colorScheme.error)
                        TestState.IDLE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun permissionLabel(granted: Boolean): String =
    stringResource(if (granted) R.string.diagnostic_yes else R.string.diagnostic_no)
