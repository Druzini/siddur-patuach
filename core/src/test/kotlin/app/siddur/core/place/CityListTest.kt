package app.siddur.core.place

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CityListTest {
    private val list = CityList.parse(File("../app/src/main/assets/cities.json").readText())

    @Test
    fun searchFindsHebrewAndEnglish() {
        assertEquals("ירושלים", list.search("ירוש").first().name)
        assertEquals("ירושלים", list.search("jeru").first().name)
        assertTrue(list.search("תל אביב").any { it.name.startsWith("תל אביב") })
    }

    @Test
    fun searchIgnoresNiqqud() {
        assertTrue(list.search("בְּנֵי בְּרַק").any { it.name == "בני ברק" })
    }

    @Test
    fun exactPrefixComesFirst() {
        // "חיפה" must be first, not a place that only contains the word.
        assertEquals("חיפה", list.search("חיפה").first().name)
    }

    @Test
    fun nearestWithin50Km() {
        assertEquals("ירושלים", list.nearest(31.78, 35.22)?.name)
        assertNull(list.nearest(35.0, -40.0)) // middle of the Atlantic
    }

    @Test
    fun citiesCarryIsraelFlagAndZone() {
        val j = list.search("ירושלים").first()
        assertTrue(j.inIsrael); assertEquals("Asia/Jerusalem", j.timeZoneId); assertTrue(j.elevationM > 600)
        val ny = list.search("new york").first()
        assertEquals("America/New_York", ny.timeZoneId)
    }
}
