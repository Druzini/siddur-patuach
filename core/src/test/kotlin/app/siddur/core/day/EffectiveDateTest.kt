package app.siddur.core.day

import app.siddur.core.settings.DateChange
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.util.GeoLocation
import java.util.Calendar
import java.util.TimeZone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EffectiveDateTest {
    private val s = UserSettings()

    /** Sunset in Jerusalem on the civil day that is 29 Kislev 5787 (2026-12-09). */
    private fun sunsetOfCivilDay(): java.util.Date {
        val tz = TimeZone.getTimeZone(s.place.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 9, 12, 0) }
        val z = ComplexZmanimCalendar(GeoLocation("j", s.place.latitude, s.place.longitude, s.place.elevationM, tz)).apply { calendar = cal }
        return z.sunset
    }

    @Test
    fun maarivUsesNextHebrewDate() {
        val at = sunsetOfCivilDay().toInstant().plusSeconds(20 * 60)
        val (date, service) = EffectiveDate.at(at, s)
        assertEquals(Service.MAARIV, service)
        assertEquals(JewishDate(5787, JewishDate.KISLEV, 30), date)
    }

    @Test
    fun tzeitSettingKeepsMinchaJustAfterSunset() {
        val at = sunsetOfCivilDay().toInstant().plusSeconds(5 * 60)
        val (date, service) = EffectiveDate.at(at, s.copy(dateChange = DateChange.TZEIT))
        assertEquals(Service.MINCHA, service)
        assertEquals(JewishDate(5787, JewishDate.KISLEV, 29), date)
    }

    @Test
    fun morningIsShacharit() {
        val noonish = sunsetOfCivilDay().toInstant().minusSeconds(8 * 3600)
        val (date, service) = EffectiveDate.at(noonish, s)
        assertEquals(Service.SHACHARIT, service)
        assertEquals(JewishDate(5787, JewishDate.KISLEV, 29), date)
    }

    @Test
    fun afterMidnightBeforeDawnIsStillLastNightsMaariv() {
        val tz = TimeZone.getTimeZone(s.place.timeZoneId)
        val halfPastMidnight = Calendar.getInstance(tz).apply { clear(); set(2026, Calendar.DECEMBER, 10, 0, 30) }.toInstant()
        val (date, service) = EffectiveDate.at(halfPastMidnight, s)
        assertEquals(Service.MAARIV, service)
        assertEquals(JewishDate(5787, JewishDate.KISLEV, 30), date)
    }

    @Test
    fun tzeitDateChangeFollowsChosenTzeit() {
        // 30 minutes after sunset: still Mincha with tzeit at 40 minutes, already Maariv with tzeit at 18.
        val at = sunsetOfCivilDay().toInstant().plusSeconds(30 * 60)
        val late = s.copy(dateChange = DateChange.TZEIT, zmanim = app.siddur.core.zmanim.ZmanimSettings(tzeit = app.siddur.core.zmanim.Tzeit.MIN_40))
        assertEquals(Service.MINCHA, EffectiveDate.at(at, late).second)
        val early = s.copy(dateChange = DateChange.TZEIT, zmanim = app.siddur.core.zmanim.ZmanimSettings(tzeit = app.siddur.core.zmanim.Tzeit.MIN_18))
        assertEquals(Service.MAARIV, EffectiveDate.at(at, early).second)
    }
}
