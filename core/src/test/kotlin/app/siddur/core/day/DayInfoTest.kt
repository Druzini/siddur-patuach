package app.siddur.core.day

import app.siddur.core.place.Place
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import java.time.YearMonth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DayInfoTest {
    private val israel = UserSettings()
    private val diaspora = UserSettings(inIsrael = false, place = Place("ניו יורק", 40.7128, -74.006, 10.0, "America/New_York", false))

    @Test
    fun parshaDiffersInIsraelAfterPesach() {
        // 5789: the 8th day of Pesach outside Israel falls on Shabbat (2029-04-07), so on 2029-04-14 the readings differ.
        val d = LocalDate.of(2029, 4, 14)
        val il = DayInfos.of(d, israel).parsha; val out = DayInfos.of(d, diaspora).parsha
        assertNotNull(il); assertNotNull(out); assertNotEquals(il, out)
        // A weekday shows the coming Shabbat's parsha.
        assertEquals(il, DayInfos.of(d.minusDays(3), israel).parsha)
    }

    @Test
    fun omerDay() {
        assertEquals(2, DayInfos.of(LocalDate.of(2027, 4, 24), israel).omer) // 17 Nisan 5787
        assertNull(DayInfos.of(LocalDate.of(2027, 6, 11), israel).omer) // 6 Sivan 5787
        assertTrue(DayInfos.of(LocalDate.of(2027, 4, 24), israel).events.any { it.contains("בעומר") })
    }

    @Test
    fun hebrewMonthHasAllDays() {
        val adar1 = DayInfos.hebrewMonth(5787, JewishDate.ADAR, israel)
        assertEquals(30, adar1.size)
        assertTrue(adar1.first().hebrew.contains("אדר א"), adar1.first().hebrew)
        assertEquals(adar1.first().date.plusDays(29), adar1.last().date)
    }

    @Test
    fun gregorianMonth() {
        val feb = DayInfos.gregorianMonth(YearMonth.of(2027, 2), israel)
        assertEquals(28, feb.size); assertEquals(LocalDate.of(2027, 2, 1), feb.first().date)
    }

    @Test
    fun nationalHolidaysOnlyWhenOn() {
        val d = LocalDate.of(2027, 5, 12) // 5 Iyar 5787, Yom HaAtzmaut
        assertTrue(DayInfos.of(d, israel.copy(nationalHolidays = true)).events.any { it.contains("העצמאות") })
        assertFalse(DayInfos.of(d, israel).events.any { it.contains("העצמאות") })
    }

    @Test
    fun eventsAndTimes() {
        val chanukahRoshChodesh = DayInfos.of(LocalDate.of(2026, 12, 10), israel) // 30 Kislev 5787
        assertTrue(chanukahRoshChodesh.events.any { it.contains("חנוכה") })
        assertTrue(chanukahRoshChodesh.events.any { it.contains("ראש חודש") })
        assertNotNull(chanukahRoshChodesh.times[Zman.SHMA])
        assertTrue(DayInfos.of(LocalDate.of(2027, 7, 22), israel).events.any { it.contains("תמוז") }) // fast of 17 Tammuz
    }
}
