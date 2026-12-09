package uz.ovozdaftar.app.domain.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {
    private val normalizer = PhoneNumberNormalizer()

    @Test
    fun normalizesUzbekMobileNumberAndKeepsSearchSubstrings() {
        val result = normalizer.normalize("+998 90 123 45 67", "UZ")

        assertEquals("+998901234567", result.e164)
        assertTrue(result.searchDigits.split(' ').contains("998901234567"))
        assertTrue(result.searchDigits.split(' ').contains("901234567"))
        assertTrue(result.searchDigits.split(' ').contains("12345"))
    }

    @Test
    fun normalizesUnicodeDigitsToAsciiForSearch() {
        assertEquals("998901234567", normalizer.digitsOnly("+٩٩٨ ٩٠١٢٣٤٥٦٧"))
    }

    @Test
    fun emptyInputProducesEmptyNormalization() {
        val result = normalizer.normalize("  ")
        assertEquals("", result.e164)
        assertEquals("", result.searchDigits)
    }
}
