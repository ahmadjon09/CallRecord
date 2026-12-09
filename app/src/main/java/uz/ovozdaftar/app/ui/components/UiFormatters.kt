package uz.ovozdaftar.app.ui.components

import com.google.i18n.phonenumbers.PhoneNumberUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun displayPhone(value: String, region: String = "UZ"): String {
    if (value.isBlank()) return ""
    val util = PhoneNumberUtil.getInstance()
    val parsed = runCatching { util.parse(value, region) }.getOrNull() ?: return value
    return if (util.isValidNumber(parsed)) util.format(parsed, PhoneNumberUtil.PhoneNumberFormat.INTERNATIONAL) else value
}

fun dayGroupKey(timestamp: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(timestamp))

fun displayDay(timestamp: Long, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("EEEE, d MMMM", locale).format(Date(timestamp))

fun displayDateTime(timestamp: Long, locale: Locale = Locale.getDefault()): String {
    val date = SimpleDateFormat.getDateInstance(SimpleDateFormat.MEDIUM, locale).format(Date(timestamp))
    val time = SimpleDateFormat.getTimeInstance(SimpleDateFormat.SHORT, locale).format(Date(timestamp))
    return "$date · $time"
}

fun displayTotalDuration(seconds: Long, locale: Locale = Locale.getDefault()): String {
    val hours = seconds.coerceAtLeast(0L) / 3_600L
    val minutes = (seconds.coerceAtLeast(0L) % 3_600L) / 60L
    val remainder = seconds.coerceAtLeast(0L) % 60L
    return if (hours > 0) {
        String.format(locale, "%d:%02d:%02d", hours, minutes, remainder)
    } else {
        String.format(locale, "%d:%02d", minutes, remainder)
    }
}
