package app.siddur.core.day

import app.siddur.core.place.Place
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.DateChange
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.hebrewcalendar.JewishDate.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SpecialTimesTest {
    private val jerusalem = ZoneId.of("Asia/Jerusalem")
    private val s = UserSettings()
    private val c = CustomsProfile.SEFARD_DEFAULT

    /** The civil day that carries this Hebrew date (from its daytime). */
    private fun civil(y: Int, m: Int, d: Int): LocalDate {
        val j = JewishDate(y, m, d)
        return LocalDate.of(j.gregorianYear, j.gregorianMonth + 1, j.gregorianDayOfMonth)
    }

    private fun at(day: LocalDate, h: Int, min: Int = 0, zone: ZoneId = jerusalem): Instant =
        day.atTime(h, min).atZone(zone).toInstant()

    private fun specials(now: Instant, settings: UserSettings = s, customs: CustomsProfile = c) = SpecialTimes.at(now, settings, customs)
    private fun ids(now: Instant, settings: UserSettings = s, customs: CustomsProfile = c) = specials(now, settings, customs).map { it.id }
    private fun note(now: Instant, id: String, settings: UserSettings = s) = specials(now, settings).firstOrNull { it.id == id }?.note

    @Test
    fun knownCivilDates() {
        assertEquals(LocalDate.of(2026, 12, 4), civil(5787, KISLEV, 24))
        assertEquals(Calendar.FRIDAY, JewishDate(5787, KISLEV, 24).dayOfWeek)
        assertEquals(Calendar.WEDNESDAY, JewishDate(5789, KISLEV, 25).dayOfWeek)
        assertEquals(Calendar.TUESDAY, JewishDate(5789, KISLEV, 24).dayOfWeek)
    }

    // ---- Chanukah ----

    @Test
    fun chanukahFirstNight() {
        // 24 Kislev 5789 is a Tuesday; 18:00 is after sunset, so it is already the Maariv of 25 Kislev (Wednesday)
        val now = at(civil(5789, KISLEV, 24), 18)
        assertEquals("נר 1", note(now, "chanukah_lighting"))
    }

    @Test
    fun chanukahFridayAfternoonShowsTomorrowsCandle() {
        // Friday 24 Kislev 5787 (4 Dec 2026), 16:00 (after plag): lights for the first night before Shabbat
        assertEquals("נר 1", note(at(LocalDate.of(2026, 12, 4), 16), "chanukah_lighting"))
        // Friday 11 Dec 2026 (1 Tevet, day 7) 16:00: the candle of Saturday night is the 8th
        assertEquals("נר 8", note(at(LocalDate.of(2026, 12, 11), 16), "chanukah_lighting"))
    }

    @Test
    fun chanukahFridayNightHidden() {
        assertFalse("chanukah_lighting" in ids(at(LocalDate.of(2026, 12, 4), 19)))
    }

    @Test
    fun chanukahSaturdayNight() {
        assertEquals("נר 2", note(at(LocalDate.of(2026, 12, 5), 19), "chanukah_lighting"))
    }

    @Test
    fun noChanukahOutsideTheHoliday() {
        assertFalse("chanukah_lighting" in ids(at(LocalDate.of(2026, 12, 15), 18)))
    }

    // ---- Omer ----

    @Test
    fun omerOnlyAtNight() {
        // 18 Iyar 5787 (Tuesday) is day 33; its count is said on the evening of 17 Iyar
        val lagBaomer = civil(5787, IYAR, 18)
        assertEquals(Calendar.TUESDAY, JewishDate(5787, IYAR, 18).dayOfWeek)
        assertEquals("היום 33 לעומר", note(at(lagBaomer.minusDays(1), 21), "sefirat_haomer"))
        assertFalse("sefirat_haomer" in ids(at(lagBaomer, 10)))
        assertFalse("sefirat_haomer" in ids(at(lagBaomer, 15)))
    }

    @Test
    fun omerAfterSunsetBeforeTzeitFollowsDateChange() {
        // Jerusalem, 17 Iyar 5787 (Monday): sunset about 19:40, tzeit about 20:00. At 19:50 the date has changed only with SUNSET.
        val now = at(civil(5787, IYAR, 17), 19, 50)
        assertEquals("היום 33 לעומר", note(now, "sefirat_haomer", s.copy(dateChange = DateChange.SUNSET)))
        assertFalse("sefirat_haomer" in ids(now, s.copy(dateChange = DateChange.TZEIT)))
        // and after tzeit both agree
        val later = at(civil(5787, IYAR, 17), 21)
        assertEquals("היום 33 לעומר", note(later, "sefirat_haomer", s.copy(dateChange = DateChange.TZEIT)))
    }

    @Test
    fun noOmerAfterDay49() {
        // the evening of 5 Sivan is the 50th night (Shavuot eve count is 49; 6 Sivan is day 50)
        val day49 = JewishCalendar(5787, SIVAN, 5)
        assertEquals(49, day49.dayOfOmer)
        // the evening of 4 Sivan counts 49 (date 5 Sivan MAARIV)
        assertEquals("היום 49 לעומר", note(at(civil(5787, SIVAN, 4), 21), "sefirat_haomer"))
        assertFalse("sefirat_haomer" in ids(at(civil(5787, SIVAN, 5), 21)))
    }

    @Test
    fun noOmerOnShabbatNight() {
        // the first Friday of the omer count: its night is Shabbat night
        val friday = (1..49).map { civil(5787, IYAR, 1).plusDays(it - 1L) }.first { it.dayOfWeek == java.time.DayOfWeek.FRIDAY }
        assertFalse("sefirat_haomer" in ids(at(friday, 21)))
        assertTrue("sefirat_haomer" in ids(at(friday.plusDays(1), 21)))
    }

    // ---- Havdala ----

    @Test
    fun havdalaSaturdayNight() {
        // Saturday 5 Dec 2026, 19:00 (Jerusalem)
        assertTrue("havdala" in ids(at(LocalDate.of(2026, 12, 5), 19)))
        assertFalse("havdala" in ids(at(LocalDate.of(2026, 12, 5), 11)))
        assertFalse("havdala" in ids(at(LocalDate.of(2026, 12, 6), 19)))
    }

    @Test
    fun havdalaAfterYomKippur() {
        // Yom Kippur 5787 is Monday 10 Tishrei: Maariv of 11 Tishrei
        assertTrue("havdala" in ids(at(civil(5787, TISHREI, 10), 19, 30)))
    }

    @Test
    fun tishaBavSaturdayNightHasFireOnly() {
        // 9 Av 5789 is Shabbat; Saturday night is the start of the postponed fast (10 Av): the flame blessing is still said
        val night = at(civil(5789, AV, 9), 21)
        assertTrue("havdala" in ids(night))
        val (date, service) = EffectiveDate.at(night, s)
        assertEquals(JewishDate(5789, AV, 10), date)
        val facts = DayFactsCalculator(c).facts(date, service, s)
        assertTrue(Fact.HAVDALA_NER in facts)
        assertFalse(Fact.HAVDALA_BESAMIM in facts)
    }

    @Test
    fun havdalaSundayNightAfterTishaBavNidcheh() {
        // the night that ends the fast on Sunday 10 Av 5789 is Maariv of 11 Av: havdala without flame or spices
        val night = at(civil(5789, AV, 10), 21)
        assertTrue("havdala" in ids(night))
        val (date, service) = EffectiveDate.at(night, s)
        assertEquals(JewishDate(5789, AV, 11), date)
        val facts = DayFactsCalculator(c).facts(date, service, s)
        assertFalse(Fact.HAVDALA_NER in facts)
        assertFalse(Fact.HAVDALA_BESAMIM in facts)
    }

    @Test
    fun noHavdalaAfterOrdinaryTishaBav() {
        // 5787: 9 Av is Thursday; nothing special after the fast
        assertEquals(Calendar.THURSDAY, JewishDate(5787, AV, 9).dayOfWeek)
        assertFalse("havdala" in ids(at(civil(5787, AV, 9), 21)))
    }

    @Test
    fun noHavdalaWhenTheNightBeginsYomTov() {
        // Saturday night that starts Yom Tov: kiddush covers it, nothing shown
        val year = (5787..5810).first { JewishDate(it, NISSAN, 15).dayOfWeek == Calendar.SUNDAY }
        assertFalse("havdala" in ids(at(civil(year, NISSAN, 14), 21)))
    }

    // ---- Kiddush Levana ----

    private fun molad(y: Int, m: Int) = JewishCalendar(y, m, 1).moladAsDate.toInstant().atZone(jerusalem).toLocalDate()

    /** The Hebrew day-of-month of the nights (at 21:00) in the civil range that show the special. */
    private fun levanaNights(from: LocalDate, days: Int, customs: CustomsProfile = c, settings: UserSettings = s): List<LocalDate> =
        (0 until days).map { from.plusDays(it.toLong()) }.filter { "kiddush_levana" in ids(at(it, 21), settings, customs) }

    private fun offset(molad: LocalDate, day: LocalDate) = (day.toEpochDay() - molad.toEpochDay()).toInt()

    @Test
    fun kiddushLevanaWindow() {
        // Cheshvan 5787: scan the nights after its molad; Shabbat nights are skipped by design
        val m = molad(5787, CHESHVAN)
        val nights = levanaNights(m.minusDays(3), 25)
        val offsets = nights.map { offset(m, it) }
        assertTrue(offsets.isNotEmpty())
        assertTrue(offsets.min() in 7..9, "first night after $offsets")
        assertTrue(offsets.max() in 14..16, "last night $offsets")
        // daytime of those nights: never
        nights.forEach { assertFalse("kiddush_levana" in ids(at(it, 12))) }
    }

    @Test
    fun kiddushLevanaFromThreeDays() {
        val three = c.copy(kiddushLevanaFromDays = 3)
        val m = molad(5787, CHESHVAN)
        val offsets = levanaNights(m.minusDays(3), 25, three).map { offset(m, it) }
        assertTrue(offsets.min() in 3..5, "first night with 3 days: $offsets")
        // with the default 7 days the same nights are hidden
        assertTrue(levanaNights(m.minusDays(3), 25).map { offset(m, it) }.min() > offsets.min())
    }

    @Test
    fun kiddushLevanaHalfMonthEndsEarlier() {
        val half = c.copy(kiddushLevanaUntil = app.siddur.core.settings.LevanaEnd.HALF_MONTH)
        val m = molad(5787, CHESHVAN)
        val fifteen = levanaNights(m.minusDays(3), 25).map { offset(m, it) }
        val halfN = levanaNights(m.minusDays(3), 25, half).map { offset(m, it) }
        assertTrue(halfN.max() <= fifteen.max())
        assertTrue(halfN.max() in 13..15, "half month ends $halfN")
    }

    @Test
    fun kiddushLevanaScanAcrossMonthBoundariesNeverCrashesAndHasOneWindowPerMonth() {
        // two Hebrew years: every night at 21:00; windows are 5..9 nights long (Shabbat/Yom Tov nights are skipped)
        val start = civil(5787, TISHREI, 11)
        val all = (0 until 700).map { start.plusDays(it.toLong()) }.filter { "kiddush_levana" in ids(at(it, 21)) }
        val runs = all.fold(mutableListOf<MutableList<LocalDate>>()) { acc, d ->
            if (acc.isEmpty() || d.toEpochDay() - acc.last().last().toEpochDay() > 3) acc += mutableListOf(d) else acc.last() += d
            acc
        }
        assertTrue(runs.size in 22..25, "windows: ${runs.size}: ${runs.map { it.size }}")
        runs.forEach { assertTrue(it.size in 4..9, "run $it") }
    }

    @Test
    fun noKiddushLevanaInAvBeforeTishaBav() {
        // the window of Av 5787 falls around 9-17 Av: nights of 1..9 Av are out, 10 Av on in
        val nights = (1..9).map { civil(5787, AV, it).minusDays(1) }
        nights.forEach { assertFalse("kiddush_levana" in ids(at(it, 21)), "night before $it") }
        // from the night after the fast on, the window is open
        val after = (10..15).map { civil(5787, AV, it).minusDays(1) }.filter { "kiddush_levana" in ids(at(it, 21)) }
        assertTrue(after.isNotEmpty(), "Av 10-15 nights with the special")
    }

    @Test
    fun noKiddushLevanaBeforeYomKippur() {
        // Tishrei 5788's window (molad around 1 Tishrei): from 7 days on nights of 8..10 Tishrei are out, 11 Tishrei on in
        for (d in 8..10) {
            assertFalse("kiddush_levana" in ids(at(civil(5788, TISHREI, d).minusDays(1), 21)), "night of $d Tishrei")
        }
        assertTrue((11..16).any { "kiddush_levana" in ids(at(civil(5788, TISHREI, it).minusDays(1), 21)) })
    }

    @Test
    fun kiddushLevanaLeapYear() {
        // 5787 is a leap year: Adar I and Adar II each have a window
        val adarI = (1..30).count { d -> runCatching { civil(5787, ADAR, d) }.isSuccess && "kiddush_levana" in ids(at(civil(5787, ADAR, d), 21)) }
        val adarII = (1..29).count { d -> "kiddush_levana" in ids(at(civil(5787, ADAR_II, d), 21)) }
        assertTrue(adarI >= 4, "Adar I nights: $adarI")
        assertTrue(adarII >= 4, "Adar II nights: $adarII")
    }

    @Test
    fun noKiddushLevanaOnShabbatNightOrBeforeNightfall() {
        val m = molad(5787, CHESHVAN)
        val all = (0 until 20).map { m.plusDays(it.toLong()) }
        // evening before tzeit: never, even inside the window
        val inWindow = all.first { "kiddush_levana" in ids(at(it, 21)) }
        assertFalse("kiddush_levana" in ids(at(inWindow, 16)))
        // Friday evening (Shabbat night) inside the window: hidden
        val friday = all.first { it.dayOfWeek == java.time.DayOfWeek.FRIDAY && offset(m, it) in 8..13 }
        assertFalse("kiddush_levana" in ids(at(friday, 21)))
    }

    // ---- Ilanot, Shir Hashirim, Selichot ----

    private val sydney = Place("Sydney", -33.87, 151.21, 58.0, "Australia/Sydney", false)

    @Test
    fun ilanotInNisanNorthTishreiSouth() {
        // Jerusalem: Monday 12 Nisan 5787 yes; Tuesday 11 Iyar 5787 no
        assertEquals(Calendar.MONDAY, JewishDate(5787, NISSAN, 12).dayOfWeek)
        assertEquals(Calendar.TUESDAY, JewishDate(5787, IYAR, 11).dayOfWeek)
        assertTrue("birkat_hailanot" in ids(at(civil(5787, NISSAN, 12), 12)))
        assertFalse("birkat_hailanot" in ids(at(civil(5787, IYAR, 11), 12)))
        // Sydney: Monday 3 Tishrei 5787 yes (the south has spring in Tishrei); Monday 12 Nisan no
        val south = s.copy(place = sydney, inIsrael = false)
        val sydneyZone = ZoneId.of("Australia/Sydney")
        assertEquals(Calendar.MONDAY, JewishDate(5787, TISHREI, 3).dayOfWeek)
        assertTrue("birkat_hailanot" in ids(at(civil(5787, TISHREI, 3), 12, zone = sydneyZone), south))
        assertFalse("birkat_hailanot" in ids(at(civil(5787, NISSAN, 12), 12, zone = sydneyZone), south))
        // and Jerusalem has none in Tishrei
        assertFalse("birkat_hailanot" in ids(at(civil(5787, TISHREI, 3), 12)))
    }

    @Test
    fun noIlanotOnShabbat() {
        val shabbat = (1..30).map { civil(5787, NISSAN, it) }.first { it.dayOfWeek == java.time.DayOfWeek.SATURDAY }
        assertFalse("birkat_hailanot" in ids(at(shabbat, 12)))
    }

    @Test
    fun shirHashirimFridayAfternoonOnly() {
        // Friday 4 Dec 2026
        assertTrue("shir_hashirim" in ids(at(LocalDate.of(2026, 12, 4), 15)))
        assertFalse("shir_hashirim" in ids(at(LocalDate.of(2026, 12, 4), 9)))
        // after sunset it is already Shabbat night
        assertFalse("shir_hashirim" in ids(at(LocalDate.of(2026, 12, 4), 19)))
        // a weekday afternoon
        assertFalse("shir_hashirim" in ids(at(LocalDate.of(2026, 12, 3), 15)))
    }

    @Test
    fun selichotOnFastDays() {
        // Asara BeTevet 5787
        val fast = civil(5787, TEVES, 10)
        assertTrue("selichot" in ids(at(fast, 9)))
        assertTrue("selichot" in ids(at(fast, 15)))
        assertFalse("selichot" in ids(at(fast, 21)))
        assertFalse("selichot" in ids(at(civil(5787, TEVES, 11), 9)))
    }

    @Test
    fun orderIsFixed() {
        // Friday afternoon in Chanukah (after plag): candle first, then Shir Hashirim
        assertEquals(listOf("chanukah_lighting", "shir_hashirim"), ids(at(LocalDate.of(2026, 12, 4), 16)))
    }

    // ---- fix round 1 ----

    private fun sunset(day: LocalDate) = app.siddur.core.zmanim.ZmanimCalculator
        .sunset(app.siddur.core.zmanim.ZmanimCalculator.calendar(day, s.place), s.zmanim)!!.toInstant()

    @Test
    fun havdalaAfterWeekdayYomTovInIsrael() {
        // 21 Nisan 5787 (7th day of Pesach, Wednesday): the night after it
        assertEquals(Calendar.WEDNESDAY, JewishDate(5787, NISSAN, 21).dayOfWeek)
        assertTrue("havdala" in ids(at(civil(5787, NISSAN, 21), 21)))
    }

    @Test
    fun havdalaAfterSecondDayOfSukkotInDiaspora() {
        val diaspora = s.copy(inIsrael = false)
        val year = (5787..5800).first { JewishDate(it, TISHREI, 17).dayOfWeek in Calendar.MONDAY..Calendar.THURSDAY }
        // night after the 2nd day (16 Tishrei): havdala; the night entering the 2nd day (15 Tishrei) is Yom Tov itself: nothing
        assertTrue("havdala" in ids(at(civil(year, TISHREI, 16), 21), diaspora))
        assertFalse("havdala" in ids(at(civil(year, TISHREI, 15), 21), diaspora))
    }

    @Test
    fun noKiddushLevanaOnPostponedTishaBavNights() {
        // 5789: 9 Av is Shabbat (21 Jul 2029), the fast is Sunday 10 Av (22 Jul)
        val saturday = LocalDate.of(2029, 7, 21)
        assertEquals(civil(5789, AV, 9), saturday)
        assertFalse("kiddush_levana" in ids(at(saturday, 21)))
        assertFalse("kiddush_levana" in ids(at(saturday.plusDays(1), 12)))
        // the night after the fast: allowed when inside the window (7 days after the molad of Av 5789)
        val sundayNight = JewishCalendar(5789, AV, 11)
        val night = at(saturday.plusDays(1), 21)
        assertTrue(sundayNight.tchilasZmanKidushLevana7Days.toInstant().isBefore(night), "window open on 11 Av 5789")
        assertTrue("kiddush_levana" in ids(night))
    }

    @Test
    fun nothingBeforeShabbatEnd() {
        val sat = LocalDate.of(2026, 12, 5)
        val z = s.zmanim
        val end = app.siddur.core.zmanim.ZmanimCalculator.shabbatEnd(sat, s.place, z)!!
        val early = sunset(sat).plusSeconds(20 * 60)
        assertTrue(early.isBefore(end))
        assertEquals(emptyList<String>(), ids(early))
        val late = end.plusSeconds(120)
        assertTrue("chanukah_lighting" in ids(late))
        assertTrue("havdala" in ids(late))
    }

    @Test
    fun nothingAfterCandleLightingOnFriday() {
        val fri = LocalDate.of(2026, 12, 4)
        val after = sunset(fri).minusSeconds(10 * 60)
        val before = sunset(fri).minusSeconds(30 * 60)
        assertEquals(emptyList<String>(), ids(after))
        assertTrue("chanukah_lighting" in ids(before))
        assertTrue("shir_hashirim" in ids(before))
    }

    // ---- final review ----

    private fun plag(day: LocalDate) = app.siddur.core.zmanim.ZmanimCalculator
        .day(day, s.place, s.zmanim, s.inIsrael)[app.siddur.core.zmanim.Zman.PLAG]!!

    @Test
    fun fridayChanukahCandleOnlyFromPlag() {
        // Friday 24 Kislev 5787 (4 Dec 2026): lighting before plag haMincha is not valid
        val fri = LocalDate.of(2026, 12, 4)
        assertFalse("chanukah_lighting" in ids(at(fri, 12, 30)))
        assertFalse("chanukah_lighting" in ids(plag(fri).minusSeconds(60)))
        assertEquals("נר 1", note(plag(fri).plusSeconds(60), "chanukah_lighting"))
        // Shir Hashirim is not tied to plag
        assertTrue("shir_hashirim" in ids(at(fri, 12, 30)))
    }
}
