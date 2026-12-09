package uz.ovozdaftar.app.data.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uz.ovozdaftar.app.domain.recording.CallDirection
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallLogRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun latestSince(startedAtMillis: Long): CallLogEntry? = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            return@withContext null
        }
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                PROJECTION,
                "${CallLog.Calls.DATE} >= ?",
                arrayOf((startedAtMillis - 5_000L).toString()),
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                CallLogEntry(
                    number = cursor.stringOrEmpty(CallLog.Calls.NUMBER),
                    cachedName = cursor.stringOrEmpty(CallLog.Calls.CACHED_NAME),
                    dateMillis = cursor.longOrZero(CallLog.Calls.DATE),
                    durationSeconds = cursor.longOrZero(CallLog.Calls.DURATION),
                    direction = CallDirection.fromCallLogType(cursor.intOrZero(CallLog.Calls.TYPE)),
                )
            }
        }.getOrNull()
    }

    suspend fun recent(limit: Int = 100): List<CallLogEntry> = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) {
            return@withContext emptyList()
        }
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                PROJECTION,
                null,
                null,
                "${CallLog.Calls.DATE} DESC",
            )?.use { cursor ->
                buildList {
                    while (cursor.moveToNext() && size < limit.coerceIn(1, 500)) {
                        add(
                            CallLogEntry(
                                number = cursor.stringOrEmpty(CallLog.Calls.NUMBER),
                                cachedName = cursor.stringOrEmpty(CallLog.Calls.CACHED_NAME),
                                dateMillis = cursor.longOrZero(CallLog.Calls.DATE),
                                durationSeconds = cursor.longOrZero(CallLog.Calls.DURATION),
                                direction = CallDirection.fromCallLogType(cursor.intOrZero(CallLog.Calls.TYPE)),
                            ),
                        )
                    }
                }
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private fun android.database.Cursor.stringOrEmpty(column: String): String {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index).orEmpty() else ""
    }

    private fun android.database.Cursor.longOrZero(column: String): Long {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else 0L
    }

    private fun android.database.Cursor.intOrZero(column: String): Int {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getInt(index) else 0
    }

    private companion object {
        val PROJECTION = arrayOf(
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.TYPE,
        )
    }
}

data class CallLogEntry(
    val number: String,
    val cachedName: String,
    val dateMillis: Long,
    val durationSeconds: Long,
    val direction: CallDirection,
)
