package uz.ovozdaftar.app.domain.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIndexQueryBuilderTest {
    @Test
    fun createsLiteralPrefixMatchesForWordsAndEscapesFtsOperators() {
        val query = SearchIndexQueryBuilder.build("Alice OR Bob")
        assertNotNull(query)
        assertTrue(query!!.contains("\"alice\"*"))
        assertTrue(query.contains("\"or\"*"))
        assertFalse(query.contains("Alice OR Bob"))
        assertFalse(query.contains("phoneSearch:"))
    }

    @Test
    fun combinesFormattedPhoneDigitsIntoOneIndexedPrefix() {
        val query = SearchIndexQueryBuilder.build("+998 (90) 123-45-67")
        assertNotNull(query)
        assertTrue(query!!.contains("phoneSearch:\"998901234567\"*"))
        assertFalse(query.contains("\"90\"*"))
        assertFalse(query.contains("\"123\"*"))
    }

    @Test
    fun buildsUzbekLatinAndCyrillicSearchVariants() {
        val latin = SearchIndexQueryBuilder.build("Oʻzbekiston")
        val cyrillic = SearchIndexQueryBuilder.build("Ўзбекистон")
        val cyrillicWithBrevityMarks = SearchIndexQueryBuilder.build("Йўл")
        assertNotNull(latin)
        assertNotNull(cyrillic)
        assertNotNull(cyrillicWithBrevityMarks)
        assertTrue(latin!!.contains("\"ўзбекистон\"*"))
        assertTrue(cyrillic!!.contains("\"ozbekiston\"*"))
        assertTrue(cyrillicWithBrevityMarks!!.contains("\"yol\"*"))
    }

    @Test
    fun ignoresQueriesWithoutLettersOrEnoughPhoneDigits() {
        assertNull(SearchIndexQueryBuilder.build("!? #"))
        assertNull(SearchIndexQueryBuilder.build("12"))
    }
}
