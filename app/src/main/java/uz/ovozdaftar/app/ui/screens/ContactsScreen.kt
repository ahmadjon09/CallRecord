package uz.ovozdaftar.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.domain.model.ContactSummary
import uz.ovozdaftar.app.domain.model.DeviceContact
import uz.ovozdaftar.app.ui.components.displayDateTime
import uz.ovozdaftar.app.ui.components.displayPhone
import uz.ovozdaftar.app.ui.components.displayTotalDuration
import uz.ovozdaftar.app.ui.viewmodel.ContactsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(viewModel: ContactsViewModel) {
    val archiveContacts by viewModel.contacts.collectAsStateWithLifecycle()
    val deviceContacts by viewModel.deviceContacts.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingDeviceContacts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasContactsPermission by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPermission = granted
    }

    LaunchedEffect(hasContactsPermission) {
        if (hasContactsPermission) viewModel.refreshDeviceContacts() else viewModel.clearDeviceContacts()
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_CONTACTS,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted != hasContactsPermission) {
                    hasContactsPermission = granted
                } else if (granted) {
                    viewModel.refreshDeviceContacts()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val normalizedQuery = searchQuery.trim()
    val filteredDeviceContacts = remember(deviceContacts, normalizedQuery) {
        if (normalizedQuery.isBlank()) deviceContacts
        else deviceContacts.filter {
            it.displayName.contains(normalizedQuery, ignoreCase = true) ||
                it.phoneNumber.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val filteredArchiveContacts = remember(archiveContacts, normalizedQuery) {
        if (normalizedQuery.isBlank()) archiveContacts
        else archiveContacts.filter {
            it.displayName.contains(normalizedQuery, ignoreCase = true) ||
                it.phoneE164.contains(normalizedQuery, ignoreCase = true)
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_contacts)) }) }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            if ((hasContactsPermission && deviceContacts.isNotEmpty()) || archiveContacts.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.contacts_search_hint)) },
                    leadingIcon = { androidx.compose.material3.Icon(Icons.Outlined.Person, contentDescription = null) },
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!hasContactsPermission) {
                    item(key = "contacts_permission") {
                        ContactsPermissionCard(onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        })
                    }
                } else if (isLoading && deviceContacts.isEmpty()) {
                    item(key = "contacts_loading") {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                } else if (deviceContacts.isEmpty() && normalizedQuery.isBlank()) {
                    item(key = "contacts_empty_device") {
                        ContactsEmptyCard(
                            title = stringResource(R.string.contacts_device_empty_title),
                            body = stringResource(R.string.contacts_device_empty_body),
                        )
                    }
                }

                if (filteredDeviceContacts.isNotEmpty()) {
                    item(key = "phonebook_header") {
                        ContactSectionHeader(stringResource(R.string.contacts_phonebook_section))
                    }
                    items(
                        items = filteredDeviceContacts,
                        key = { "device_${it.contactId}_${it.phoneNumber}" },
                    ) { contact ->
                        DeviceContactCard(contact)
                    }
                }

                if (filteredArchiveContacts.isNotEmpty()) {
                    item(key = "archive_header") {
                        ContactSectionHeader(stringResource(R.string.contacts_archive_section))
                    }
                    items(
                        items = filteredArchiveContacts,
                        key = { "archive_${it.phoneE164.ifBlank { it.displayName }}" },
                    ) { contact ->
                        ArchiveContactCard(contact)
                    }
                }

                if (normalizedQuery.isNotBlank() && filteredDeviceContacts.isEmpty() && filteredArchiveContacts.isEmpty()) {
                    item(key = "contacts_no_results") {
                        ContactsEmptyCard(
                            title = stringResource(R.string.contacts_no_results_title),
                            body = stringResource(R.string.contacts_no_results_body),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactsPermissionCard(onRequestPermission: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.contacts_permission_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.contacts_permission_body), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onRequestPermission) { Text(stringResource(R.string.contacts_allow_access)) }
        }
    }
}

@Composable
private fun ContactsEmptyCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ContactSectionHeader(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun DeviceContactCard(contact: DeviceContact) {
    val name = contact.displayName.ifBlank { displayPhone(contact.phoneNumber) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name.firstOrNull()?.uppercase() ?: "?",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(displayPhone(contact.phoneNumber), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ArchiveContactCard(contact: ContactSummary) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(contact.displayName.ifBlank { displayPhone(contact.phoneE164) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (contact.phoneE164.isNotBlank() && contact.displayName.isNotBlank()) {
                    Text(displayPhone(contact.phoneE164), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    stringResource(R.string.contact_summary, contact.callCount, displayTotalDuration(contact.totalDurationSeconds)),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.last_call, displayDateTime(contact.lastCallEpochMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
