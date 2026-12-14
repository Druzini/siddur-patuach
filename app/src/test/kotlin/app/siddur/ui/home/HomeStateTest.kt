package app.siddur.ui.home

import app.siddur.core.content.CatalogEntry
import app.siddur.core.content.PrayerGroup
import app.siddur.core.content.SiddurContent
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.UserSettings
import java.io.File
import java.time.ZonedDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStateTest {
    private val catalog = SiddurContent.load(File("src/main/assets/siddur_sefard.json").readText()).catalog
    private val customs = CustomsProfile.SEFARD_DEFAULT
    private fun at(day: Int, hour: Int) = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, ZoneId.of("Asia/Jerusalem")).toInstant()
    private fun at(y: Int, mo: Int, day: Int, hour: Int) = ZonedDateTime.of(y, mo, day, hour, 0, 0, 0, ZoneId.of("Asia/Jerusalem")).toInstant()

    @Test
    fun homeFollowsTheClockNotOnlySettings() = runTest {
        val states = homeStates(flowOf(UserSettings()), flowOf(customs), catalog, flowOf(at(9, 8), at(10, 8))).toList()
        assertEquals(2, states.size)
        assertEquals(Service.SHACHARIT, states[1].current)
        assertEquals(states[0].date.jewishDayOfMonth + 1, states[1].date.jewishDayOfMonth)
    }

    // 24 Kislev 5789 is Tuesday 12 December 2028: the first candle is lit at dusk.
    @Test
    fun specialOnChanukahNight() {
        val st = homeState(at(2028, 12, 12, 18), UserSettings(), customs, catalog)
        val first = st.special.first()
        assertEquals("chanukah_lighting", first.first.id)
        assertEquals("נר 1", first.second)
    }

    @Test
    fun noSpecialOnOrdinaryMorning() {
        assertTrue(homeState(at(9, 8), UserSettings(), customs, catalog).special.isEmpty())
    }

    @Test
    fun specialSkippedWhenNotInCatalog() {
        val without = catalog.filter { it.id != "chanukah_lighting" }
        val st = homeState(at(2028, 12, 12, 18), UserSettings(), customs, without)
        assertFalse(st.special.any { it.first.id == "chanukah_lighting" })
    }

    @Test
    fun blessingsListed() {
        val st = homeState(at(9, 8), UserSettings(), customs, catalog)
        assertTrue(st.blessings.any { it.id == "birkat_hamazon" })
        assertTrue(st.blessings.all { it.group == PrayerGroup.BLESSINGS })
    }

    @Test
    fun dailyHasNoServicesButHasTheOthers() {
        val ids = homeState(at(9, 8), UserSettings(), customs, catalog).daily.map(CatalogEntry::id)
        assertEquals(listOf("asher_yatzar", "kriat_shema_al_hamita", "tikkun_chatzot"), ids)
    }
}
