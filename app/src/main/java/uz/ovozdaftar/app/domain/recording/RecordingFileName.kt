package uz.ovozdaftar.app.domain.recording

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object RecordingFileName {
    fun create(
        contactName: String?,
        phone: String?,
        direction: CallDirection,
        date: Date,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val safeName = sanitize(contactName?.takeIf(String::isNotBlank) ?: "Unknown")
        val safePhone = sanitize(phone?.takeIf(String::isNotBlank) ?: "unknown")
        val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS", Locale.ROOT).apply { this.timeZone = timeZone }.format(date)
        val directionCode = when (direction) {
            CallDirection.INCOMING -> "IN"
            CallDirection.OUTGOING -> "OUT"
            CallDirection.MISSED -> "MISSED"
            CallDirection.UNKNOWN -> "UNKNOWN"
        }
        return "${safeName}_${safePhone}_${timestamp}_$directionCode.m4a"
    }

    fun sanitize(value: String): String {
        val ascii = Normalizer.normalize(value, Normalizer.Form.NFKD)
            .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
        val cleaned = ascii.map { char ->
            when {
                char.isLetterOrDigit() -> char
                char == '+' -> char
                else -> '_'
            }
        }.joinToString("").replace(Regex("_+"), "_").trim('_')
        return cleaned.take(48).ifBlank { "Unknown" }
    }
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    UNKNOWN;

    companion object {
        fun fromCallLogType(type: Int): CallDirection = when (type) {
            android.provider.CallLog.Calls.INCOMING_TYPE -> INCOMING
            android.provider.CallLog.Calls.OUTGOING_TYPE -> OUTGOING
            android.provider.CallLog.Calls.MISSED_TYPE -> MISSED
            else -> UNKNOWN
        }
    }
}
