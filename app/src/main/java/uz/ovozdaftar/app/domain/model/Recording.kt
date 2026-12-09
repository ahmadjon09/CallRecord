package uz.ovozdaftar.app.domain.model

/** UI-independent view of a locally indexed audio recording. */
data class Recording(
    val id: Long,
    val callKey: String,
    val displayName: String,
    val phoneE164: String,
    val phoneSearch: String,
    val startedAtEpochMillis: Long,
    val durationSeconds: Long,
    val direction: String,
    val mediaUri: String,
    val notes: String,
    val tags: String,
    val isFavorite: Boolean,
    val isEncrypted: Boolean,
    val isFinalized: Boolean,
    val captureStrategy: String,
    val qualityWarning: String,
)

data class ContactSummary(
    val phoneE164: String,
    val displayName: String,
    val callCount: Int,
    val totalDurationSeconds: Long,
    val lastCallEpochMillis: Long,
)
