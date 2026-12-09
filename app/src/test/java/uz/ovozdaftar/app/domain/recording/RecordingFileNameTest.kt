package uz.ovozdaftar.app.domain.recording

import java.util.Date
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingFileNameTest {
    @Test
    fun sanitizesSeparatorsAndLimitsContactNameLength() {
        val name = RecordingFileName.sanitize("../A name/with:unsafe\\parts")
        assertFalse(name.contains('/'))
        assertFalse(name.contains('\\'))
        assertTrue(name.length <= 48)
    }

    @Test
    fun createsDeterministicUtcFilenameWithDirection() {
        val filename = RecordingFileName.create(
            contactName = "Ali Valiyev",
            phone = "+998 90 123 45 67",
            direction = CallDirection.INCOMING,
            date = Date(1_738_569_900_000L),
            timeZone = TimeZone.getTimeZone("UTC"),
        )

        assertEquals("Ali_Valiyev_+998_90_123_45_67_2025-02-03_08-05-00-000_IN.m4a", filename)
        assertTrue(filename.endsWith("_IN.m4a"))
        assertEquals(0, filename.count { it == '/' })
    }

    @Test
    fun includesMillisecondPrecisionToAvoidSameMinuteNameCollisions() {
        val first = RecordingFileName.create("Ali", "90", CallDirection.INCOMING, Date(1_738_569_900_000L), TimeZone.getTimeZone("UTC"))
        val second = RecordingFileName.create("Ali", "90", CallDirection.INCOMING, Date(1_738_569_900_001L), TimeZone.getTimeZone("UTC"))
        assertNotEquals(first, second)
    }
}
