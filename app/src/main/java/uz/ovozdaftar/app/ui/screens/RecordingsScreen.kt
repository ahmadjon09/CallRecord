package uz.ovozdaftar.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.ui.components.RecordingRow
import uz.ovozdaftar.app.ui.components.dayGroupKey
import uz.ovozdaftar.app.ui.components.displayDay
import uz.ovozdaftar.app.ui.components.displayTotalDuration
import uz.ovozdaftar.app.ui.viewmodel.RecordingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingsScreen(viewModel: RecordingsViewModel) {
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var selectedRecording by remember { mutableStateOf<Recording?>(null) }
    var pendingDelete by remember { mutableStateOf<Recording?>(null) }

    val filtered = recordings.filter { recording ->
        when (selectedFilter) {
            FILTER_INCOMING -> recording.direction == "INCOMING"
            FILTER_OUTGOING -> recording.direction == "OUTGOING"
            FILTER_FAVORITES -> recording.isFavorite
            else -> true
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_recordings)) }) }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(stringResource(R.string.hero_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.hero_subtitle), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = selectedFilter == FILTER_ALL, onClick = { selectedFilter = FILTER_ALL }, label = { Text(stringResource(R.string.filter_all)) })
                FilterChip(selected = selectedFilter == FILTER_INCOMING, onClick = { selectedFilter = FILTER_INCOMING }, label = { Text(stringResource(R.string.filter_incoming)) })
                FilterChip(selected = selectedFilter == FILTER_OUTGOING, onClick = { selectedFilter = FILTER_OUTGOING }, label = { Text(stringResource(R.string.filter_outgoing)) })
                FilterChip(selected = selectedFilter == FILTER_FAVORITES, onClick = { selectedFilter = FILTER_FAVORITES }, label = { Text(stringResource(R.string.filter_favorites)) })
            }
            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.empty_recordings_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.empty_recordings_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val groups = filtered.groupBy { dayGroupKey(it.startedAtEpochMillis) }
                    groups.forEach { (_, dayItems) ->
                        item(key = "day_${dayItems.first().id}") {
                            Text(
                                displayDay(dayItems.first().startedAtEpochMillis),
                                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        items(dayItems, key = { it.id }) { recording ->
                            RecordingRow(
                                recording = recording,
                                onOpen = { selectedRecording = recording },
                                onFavorite = { viewModel.toggleFavorite(recording) },
                            )
                        }
                    }
                }
            }
        }
    }

    selectedRecording?.let { recording ->
        RecordingPlayerDialog(
            recording = recording,
            onDismiss = { selectedRecording = null },
            onSave = { notes, tags -> viewModel.saveNotes(recording.id, notes, tags) },
            onShare = { shareRecording(context, recording) },
            onDelete = { pendingDelete = recording; selectedRecording = null },
        )
    }
    pendingDelete?.let { recording ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.player_delete)) },
            text = { Text(stringResource(R.string.player_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(recording)
                    pendingDelete = null
                }) { Text(stringResource(R.string.player_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.player_cancel)) } },
        )
    }
}

@Composable
fun RecordingPlayerDialog(
    recording: Recording,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val player = remember(recording.mediaUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(recording.mediaUri)))
            prepare()
        }
    }
    var playing by remember { mutableStateOf(false) }
    var notes by rememberSaveable(recording.id) { mutableStateOf(recording.notes) }
    var tags by rememberSaveable(recording.id) { mutableStateOf(recording.tags) }
    var speedIndex by rememberSaveable(recording.id) { mutableIntStateOf(2) }
    var position by remember(recording.id) { mutableFloatStateOf(0f) }
    var duration by remember(recording.id) { mutableFloatStateOf(1f) }
    val speeds = listOf(0.5f, 0.75f, 1f, 1.5f, 2f)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (player.duration > 0L) duration = player.duration.toFloat()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(player) {
        while (isActive) {
            if (player.duration > 0L) duration = player.duration.toFloat()
            position = player.currentPosition.coerceAtLeast(0L).toFloat()
            delay(400)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.player_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(recording.displayName.ifBlank { recording.phoneE164.ifBlank { stringResource(R.string.unknown_caller) } }, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.duration_format, recording.durationSeconds / 60, recording.durationSeconds % 60),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { player.seekTo((player.currentPosition - 10_000L).coerceAtLeast(0L)) }) { Text(stringResource(R.string.player_back_10)) }
                    Button(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                        Text(stringResource(if (playing) R.string.player_pause else R.string.player_play))
                    }
                    TextButton(onClick = { player.seekTo((player.currentPosition + 10_000L).coerceAtMost(player.duration.coerceAtLeast(0L))) }) {
                        Text(stringResource(R.string.player_forward_10))
                    }
                }
                Slider(
                    value = position.coerceIn(0f, duration.coerceAtLeast(1f)),
                    onValueChange = { position = it },
                    onValueChangeFinished = { player.seekTo(position.toLong()) },
                    valueRange = 0f..duration.coerceAtLeast(1f),
                )
                Text(stringResource(R.string.player_position, displayTotalDuration(position.toLong() / 1_000), displayTotalDuration(duration.toLong() / 1_000)), style = MaterialTheme.typography.labelSmall)
                OutlinedButton(onClick = {
                    speedIndex = (speedIndex + 1) % speeds.size
                    player.setPlaybackSpeed(speeds[speedIndex])
                }) { Text(stringResource(R.string.player_speed, speeds[speedIndex].toString())) }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(stringResource(R.string.player_notes)) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text(stringResource(R.string.player_tags)) }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onShare, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.player_share)) }
                    TextButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.player_delete)) }
                    TextButton(onClick = { onSave(notes, tags) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.player_save)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.player_cancel)) } },
    )
}

internal fun shareRecording(context: Context, recording: Recording) {
    val parsed = Uri.parse(recording.mediaUri)
    val shareUri = if (parsed.scheme == "file") {
        val path = parsed.path ?: return
        runCatching { FileProvider.getUriForFile(context, "${context.packageName}.files", File(path)) }.getOrNull() ?: return
    } else parsed
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "audio/mp4"
        putExtra(Intent.EXTRA_STREAM, shareUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, context.getString(R.string.player_share))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(chooser) }
}

private const val FILTER_ALL = "all"
private const val FILTER_INCOMING = "incoming"
private const val FILTER_OUTGOING = "outgoing"
private const val FILTER_FAVORITES = "favorites"
