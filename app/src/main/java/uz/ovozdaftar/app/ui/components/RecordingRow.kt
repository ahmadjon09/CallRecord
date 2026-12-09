package uz.ovozdaftar.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.domain.model.Recording
import uz.ovozdaftar.app.domain.recording.CallDirection

@Composable
fun RecordingRow(
    recording: Recording,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = recording.displayName.ifBlank {
        recording.phoneE164.ifBlank { stringResource(R.string.unknown_caller) }
    }
    val direction = runCatching { CallDirection.valueOf(recording.direction) }.getOrDefault(CallDirection.UNKNOWN)
    val directionLabel = when (direction) {
        CallDirection.INCOMING -> stringResource(R.string.direction_incoming)
        CallDirection.OUTGOING -> stringResource(R.string.direction_outgoing)
        CallDirection.MISSED -> stringResource(R.string.direction_missed)
        CallDirection.UNKNOWN -> stringResource(R.string.direction_unknown)
    }
    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Call, contentDescription = directionLabel, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val number = displayPhone(recording.phoneE164.ifBlank { recording.phoneSearch.substringBefore(' ') })
                if (number.isNotBlank() && number != name) {
                    Text(number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(directionLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.duration_format, recording.durationSeconds / 60, recording.durationSeconds % 60),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(displayDateTime(recording.startedAtEpochMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!recording.isFinalized) {
                    Text(stringResource(R.string.recording_recovery_pending), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                } else if (recording.qualityWarning.isNotBlank()) {
                    val warning = when (recording.qualityWarning) {
                        "legacy_native_unverified" -> R.string.diagnostic_legacy_native_unverified
                        else -> R.string.diagnostic_mic_limit
                    }
                    Text(stringResource(warning), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    imageVector = if (recording.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(if (recording.isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (recording.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
