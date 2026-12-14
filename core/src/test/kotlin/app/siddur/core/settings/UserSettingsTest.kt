package app.siddur.core.settings

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UserSettingsTest {
    @Test
    fun oldSavedSettingsKeepValuesAndGetReadingDefaults() {
        val old = """{"woman":true,"sickName":"משה בן שרה","inIsrael":false}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString(UserSettings.serializer(), old)
        assertTrue(s.woman); assertEquals("משה בן שרה", s.sickName); assertFalse(s.inIsrael)
        assertEquals(ReadingSettings(), s.reading)
    }

    @Test
    fun oldSavedLocationLoadsAsJerusalem() {
        val old = """{"woman":true,"latitude":40.7,"longitude":-74.0,"elevationM":10.0,"timeZoneId":"America/New_York"}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString(UserSettings.serializer(), old)
        assertTrue(s.woman)
        assertEquals(app.siddur.core.place.Place.JERUSALEM, s.place)
        assertTrue(s.reminders.isEmpty())
    }

    @Test
    fun clampsScaleAndSpeed() {
        assertEquals(0.7f, clampScale(0.1f)); assertEquals(2.5f, clampScale(9f)); assertEquals(1.3f, clampScale(1.3f))
        assertEquals(1, clampSpeed(0)); assertEquals(10, clampSpeed(42))
    }
}
