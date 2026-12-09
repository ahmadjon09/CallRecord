package uz.ovozdaftar.app.domain.recording

import android.provider.CallLog
import org.junit.Assert.assertEquals
import org.junit.Test

class CallDirectionTest {
    @Test
    fun mapsKnownCallLogTypes() {
        assertEquals(CallDirection.INCOMING, CallDirection.fromCallLogType(CallLog.Calls.INCOMING_TYPE))
        assertEquals(CallDirection.OUTGOING, CallDirection.fromCallLogType(CallLog.Calls.OUTGOING_TYPE))
        assertEquals(CallDirection.MISSED, CallDirection.fromCallLogType(CallLog.Calls.MISSED_TYPE))
    }

    @Test
    fun mapsUnknownCallLogTypeSafely() {
        assertEquals(CallDirection.UNKNOWN, CallDirection.fromCallLogType(Int.MIN_VALUE))
    }
}
