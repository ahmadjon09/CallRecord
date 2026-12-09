package uz.ovozdaftar.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.ui.navigation.AppNavigation
import uz.ovozdaftar.app.ui.viewmodel.RootViewModel

@Composable
fun OvozDaftarRoot(
    rootViewModel: RootViewModel,
    initialShortcut: String?,
    isUnlocked: Boolean,
    requestUnlock: () -> Unit,
) {
    val settings by rootViewModel.settings.collectAsStateWithLifecycle()
    when {
        settings.appLockEnabled && !isUnlocked -> AppLockScreen(onUnlock = requestUnlock)
        !settings.consentAccepted -> ConsentScreen(onAccept = rootViewModel::acceptConsent)
        !settings.onboardingComplete -> PermissionSetupScreen(onComplete = rootViewModel::completeOnboarding)
        else -> AppNavigation(rootViewModel = rootViewModel, initialShortcut = initialShortcut)
    }
}

@Composable
private fun AppLockScreen(onUnlock: () -> Unit) {
    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.app_lock_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.app_lock_summary), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(20.dp))
            Button(onClick = onUnlock) { Text(stringResource(R.string.app_lock_unlock)) }
        }
    }
}

@Composable
private fun ConsentScreen(onAccept: () -> Unit) {
    Scaffold { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.PrivacyTip,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 18.dp),
            )
            Text(stringResource(R.string.consent_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.consent_body), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.legal_warning_title), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.legal_warning_body), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.consent_accept))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PermissionSetupScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    var revision by rememberSaveable { mutableIntStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { revision++ }
    val permissions = remember(Build.VERSION.SDK_INT, revision) { permissionSteps() }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.permission_title)) }) },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onComplete, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.button_later)) }
                Button(onClick = onComplete, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.button_continue)) }
            }
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.permission_subtitle), style = MaterialTheme.typography.bodyLarge)
            permissions.forEach { step ->
                val granted = hasPermission(context, step.permission)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(step.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(step.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(step.description), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        if (!granted) {
                            OutlinedButton(onClick = { permissionLauncher.launch(step.permission) }) {
                                Text(stringResource(R.string.button_continue))
                            }
                        } else {
                            Text(stringResource(R.string.diagnostic_yes), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private data class PermissionStep(
    val permission: String,
    val title: Int,
    val description: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private fun permissionSteps(): List<PermissionStep> = buildList {
    add(PermissionStep(Manifest.permission.RECORD_AUDIO, R.string.permission_audio_title, R.string.permission_audio_body, Icons.Outlined.Mic))
    add(PermissionStep(Manifest.permission.READ_PHONE_STATE, R.string.permission_phone_state_title, R.string.permission_phone_state_body, Icons.Outlined.PhoneInTalk))
    add(PermissionStep(Manifest.permission.READ_CALL_LOG, R.string.permission_call_log_title, R.string.permission_call_log_body, Icons.Outlined.PhoneInTalk))
    add(PermissionStep(Manifest.permission.READ_CONTACTS, R.string.permission_contacts_title, R.string.permission_contacts_body, Icons.Outlined.PhoneInTalk))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(PermissionStep(Manifest.permission.POST_NOTIFICATIONS, R.string.permission_notifications_title, R.string.permission_notifications_body, Icons.Outlined.Notifications))
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
