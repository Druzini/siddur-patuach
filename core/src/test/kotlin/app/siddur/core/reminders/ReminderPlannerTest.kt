package app.siddur.core.reminders

import app.siddur.core.place.Place
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.ZmanimCalculator
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReminderPlannerTest {
    private val s = UserSettings()
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant()
    private fun zman(date: LocalDate, z: Zman, st: UserSettings = s) = ZmanimCalculator.day(date, st.place, st.zmanim, st.inIsrael)[z]!!
    private fun local(i: Instant) = i.atZone(zone).toLocalDate()

    private val shma = Reminder("shma", Kind.ZMAN, Zman.SHMA)
    private val sunset = Reminder("sunset", Kind.ZMAN, Zman.SUNSET)
    private val omer = Reminder("omer", Kind.OMER)

    @Test fun nextIsTodayIfStillAhead() {
        val monday = LocalDate.of(2027, 3, 15)
        assertEquals(zman(monday, Zman.SHMA), ReminderPlanner.next(shma, at(2027, 3, 15, 6), s))
    }

    @Test fun nextIsTomorrowIfPassed() {
        assertEquals(zman(LocalDate.of(2027, 3, 16), Zman.SHMA), ReminderPlanner.next(shma, at(2027, 3, 15, 11), s))
    }

    @Test fun minutesBeforeSubtracts() {
        val r = shma.copy(minutesBefore = 15)
        assertEquals(zman(LocalDate.of(2027, 3, 15), Zman.SHMA).minusSeconds(15 * 60), ReminderPlanner.next(r, at(2027, 3, 15, 6), s))
    }

    @Test fun skipsShabbatAndYomTov() {
        // Friday 2027-03-19 at noon: sunset is inside Shabbat (after candle lighting), so the next is Sunday.
        assertEquals(LocalDate.of(2027, 3, 21), local(ReminderPlanner.next(sunset, at(2027, 3, 19, 12), s)!!))
        // Erev Pesach 5787 (Wednesday 2027-04-21) at noon: sunset is inside Yom Tov; the next is Friday 2027-04-23? No: Friday's sunset is
        // after candle lighting for Shabbat Chol HaMoed. So the next is Sunday 2027-04-25.
        assertEquals(LocalDate.of(2027, 4, 25), local(ReminderPlanner.next(sunset, at(2027, 4, 21, 12), s)!!))
        // A morning reminder on Yom Tov (15 Nisan, Thursday) is skipped; Friday 16 Nisan's is kept.
        assertEquals(LocalDate.of(2027, 4, 23), local(ReminderPlanner.next(shma, at(2027, 4, 21, 12), s)!!))
    }

    @Test fun candlesOnlyBeforeShabbatAndYomTov() {
        val candles = Reminder("c", Kind.ZMAN, Zman.CANDLES, minutesBefore = 30)
        val n = ReminderPlanner.next(candles, at(2027, 3, 15, 12), s)!!
        assertEquals(DayOfWeek.FRIDAY, n.atZone(zone).dayOfWeek)
        assertEquals(zman(LocalDate.of(2027, 3, 19), Zman.CANDLES).minusSeconds(30 * 60), n)
    }

    @Test fun omerOnlyDuringOmer() {
        // From 1 Iyar 5787 (Saturday 2027-05-08, after Shabbat ends): that night is the 17th day.
        val night = ReminderPlanner.next(omer, at(2027, 5, 8, 12), s)!!
        assertEquals(LocalDate.of(2027, 5, 8), local(night))
        // From 6 Sivan 5787 (2027-06-11): the next omer is the night of 16 Nisan 5788 (Pesach night 2028-04-11).
        assertEquals(LocalDate.of(2028, 4, 11), local(ReminderPlanner.next(omer, at(2027, 6, 11, 12), s)!!))
    }

    @Test fun omerFridayNightSkippedButSaturdayNightKept() {
        // Friday 2027-05-07 night is Shabbat: skipped. Saturday night fires at the end of Shabbat, not at the earlier tzeit.
        val n = ReminderPlanner.next(omer, at(2027, 5, 7, 12), s)!!
        assertEquals(LocalDate.of(2027, 5, 8), local(n))
        assertEquals(ZmanimCalculator.shabbatEnd(LocalDate.of(2027, 5, 8), s.place, s.zmanim), n)
    }

    @Test fun polarSkipsMissingDay() {
        val north = s.copy(place = Place("טרומסו", 69.6496, 18.956, 10.0, "Europe/Oslo", false), inIsrael = false)
        val n = ReminderPlanner.next(sunset, ZonedDateTime.of(2027, 6, 21, 12, 0, 0, 0, ZoneId.of("Europe/Oslo")).toInstant(), north)!!
        assertTrue(n.atZone(ZoneId.of("Europe/Oslo")).toLocalDate() > LocalDate.of(2027, 7, 15), n.toString())
    }

    @Test fun disabledHasNoNext() {
        assertNull(ReminderPlanner.next(shma.copy(enabled = false), at(2027, 3, 15, 6), s))
    }

    @Test fun texts() {
        val fire = ReminderPlanner.next(shma.copy(minutesBefore = 15), at(2027, 3, 15, 6), s)!!
        val t = ReminderPlanner.text(shma.copy(minutesBefore = 15), fire, s)
        assertTrue(t.startsWith("בעוד 15 דקות: סוף זמן ק״ש ("), t)
        val o = ReminderPlanner.text(omer, ReminderPlanner.next(omer, at(2027, 5, 8, 12), s)!!, s)
        assertTrue(o.contains("י״ז בעומר") || o.contains("יז בעומר"), o)
    }

    @Test fun polarFridayNightIsShabbat() {
        // Tromsø in December has no sunset, so no candle-lighting time: Friday night must still count as Shabbat.
        val oslo = ZoneId.of("Europe/Oslo")
        val north = s.copy(place = Place("טרומסו", 69.6496, 18.956, 10.0, "Europe/Oslo", false), inIsrael = false)
        val midnight = Reminder("night", Kind.ZMAN, Zman.CHATZOT_LAYLA)
        val n = ReminderPlanner.next(midnight, ZonedDateTime.of(2027, 12, 17, 12, 0, 0, 0, oslo).toInstant(), north)
        if (n != null) assertTrue(n.atZone(oslo).dayOfWeek !in setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY) ||
            !ReminderPlanner.isHoly(n, north), n.toString())
        assertTrue(ReminderPlanner.isHoly(ZonedDateTime.of(2027, 12, 17, 23, 40, 0, 0, oslo).toInstant(), north))
    }
}
