package app.siddur.core.settings

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CustomsProfileTest {
    @Test
    fun defaultJsonMatchesBuiltInDefault() {
        val text = File(System.getProperty("repoRoot"), "content/customs/sefard_default.json").readText()
        assertEquals(CustomsProfile.SEFARD_DEFAULT, CustomsProfile.load(text))
    }

    @Test
    fun oldJsonGetsLevanaDefaults() {
        val old = File(System.getProperty("repoRoot"), "content/customs/sefard_default.json").readText()
            .lines().filterNot { "kiddushLevana" in it }.joinToString("\n").replace(",\n}", "\n}")
        val c = CustomsProfile.load(old)
        assertEquals(7, c.kiddushLevanaFromDays)
        assertEquals(LevanaEnd.FIFTEEN_DAYS, c.kiddushLevanaUntil)
    }

    @Test
    fun levanaCustomsAreRead() {
        val c = CustomsProfile.load(
            File(System.getProperty("repoRoot"), "content/customs/sefard_default.json").readText()
                .replace("\"kiddushLevanaFromDays\": 7", "\"kiddushLevanaFromDays\": 3")
                .replace("FIFTEEN_DAYS", "HALF_MONTH"))
        assertEquals(3, c.kiddushLevanaFromDays)
        assertEquals(LevanaEnd.HALF_MONTH, c.kiddushLevanaUntil)
    }

    @Test
    fun levanaFromDaysIsThreeOrSeven() {
        assertEquals(listOf(3, 7), CustomsProfile.LEVANA_FROM_DAYS)
        val json = File(System.getProperty("repoRoot"), "content/customs/sefard_default.json").readText()
        // a stored value that is not offered falls back to the default (7)
        assertEquals(7, CustomsProfile.load(json.replace("\"kiddushLevanaFromDays\": 7", "\"kiddushLevanaFromDays\": 5")).kiddushLevanaFromDays)
        assertEquals(7, CustomsProfile.SEFARD_DEFAULT.copy(kiddushLevanaFromDays = 0).validated().kiddushLevanaFromDays)
        assertEquals(3, CustomsProfile.SEFARD_DEFAULT.copy(kiddushLevanaFromDays = 3).validated().kiddushLevanaFromDays)
    }
}
