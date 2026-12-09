package uz.ovozdaftar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.ui.components.RecordingRow
import uz.ovozdaftar.app.ui.screens.RecordingPlayerDialog
import uz.ovozdaftar.app.ui.screens.shareRecording
import uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel
import uz.ovozdaftar.app.ui.viewmodel.SearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: SearchViewModel, recordingsViewModel: RecordingsViewModel) {
    val query by viewModel.queryText.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selected by remember { mutableStateOf<Recording?>(null) }
    var pendingDelete by remember { mutableStateOf<Recording?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_search)) }) }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
            )
            if (query.isNotBlank() && results.isEmpty()) {
                Text(stringResource(R.string.search_no_results), modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                ) {
                    items(results, key = { it.id }) { item ->
                        RecordingRow(
                            recording = item,
                            onOpen = { selected = item },
                            onFavorite = { recordingsViewModel.toggleFavorite(item) },
                        )
                    }
                }
            }
        }
    }

    selected?.let { item ->
        RecordingPlayerDialog(
            recording = item,
            onDismiss = { selected = null },
            onSave = { notes, tags -> recordingsViewModel.saveNotes(item.id, notes, tags) },
            onShare = { shareRecording(context, item) },
            onDelete = { pendingDelete = item; selected = null },
        )
    }
    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.player_delete)) },
            text = { Text(stringResource(R.string.player_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    recordingsViewModel.delete(item)
                    pendingDelete = null
                }) { Text(stringResource(R.string.player_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.player_cancel)) } },
        )
    }
}
