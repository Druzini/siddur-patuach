package app.siddur.core.day

import app.siddur.core.day.Fact.*
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.DayOverrides
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.PurimDay
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.hebrewcalendar.JewishDate.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DayFactsCalculatorTest {
    private val calc = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT)
    private val israel = UserSettings()
    private val diaspora = UserSettings(inIsrael = false)

    private fun facts(month: Int, day: Int, service: Service = Service.SHACHARIT, s: UserSettings = israel,
                      o: DayOverrides = DayOverrides(), c: DayFactsCalculator = calc) =
        c.facts(JewishDate(5787, month, day), service, s, o)

    private fun Set<Fact>.has(vararg f: Fact) = f.forEach { assertTrue(it in this, "expected $it in $this") }
    private fun Set<Fact>.lacks(vararg f: Fact) = f.forEach { assertFalse(it in this, "unexpected $it in $this") }

    @Test
    fun ordinaryWeekday() {
        val f = facts(CHESHVAN, 10)
        f.has(SHACHARIT, WEDNESDAY, TACHANUN, VTEN_TAL_UMATAR, MASHIV_HARUACH, MIZMOR_LETODA, IN_ISRAEL)
        f.lacks(ROSH_CHODESH, HALLEL, YAALEH_VEYAVO, MONDAY_THURSDAY, AVINU_MALKEINU)
    }

    @Test
    fun bothDaysOfTwoDayRoshChodesh() {
        for (d in listOf(facts(KISLEV, 30), facts(TEVES, 1))) {
            d.has(ROSH_CHODESH, YAALEH_VEYAVO, HALLEL, CHANUKAH, AL_HANISSIM)
            d.lacks(TACHANUN)
        }
        // Rosh Chodesh Tevet is during Chanukah: full Hallel; an ordinary Rosh Chodesh: half Hallel
        facts(KISLEV, 30).has(HALLEL_SHALEM)
        facts(CHESHVAN, 1).has(ROSH_CHODESH, HALLEL)
        facts(CHESHVAN, 1).lacks(HALLEL_SHALEM)
    }

    @Test
    fun fastDay() {
        facts(TISHREI, 3).has(TAANIT_TZIBUR, ASERET_YEMEI_TESHUVA, AVINU_MALKEINU, MONDAY_THURSDAY, TACHANUN)
        facts(TEVES, 10, Service.MINCHA).has(TAANIT_TZIBUR, AVINU_MALKEINU)
    }

    @Test
    fun tishaBav() {
        facts(AV, 9, Service.MINCHA).has(TISHA_BAV, TAANIT_TZIBUR)
        facts(AV, 9).lacks(TACHANUN, AVINU_MALKEINU)
    }

    @Test
    fun cholHamoed() {
        val f = facts(NISSAN, 18)
        f.has(CHOL_HAMOED, PESACH, YAALEH_VEYAVO, OMER, MORID_HATAL, HALLEL)
        f.lacks(HALLEL_SHALEM, MIZMOR_LETODA, TACHANUN, MASHIV_HARUACH, SUKKOT)
        facts(NISSAN, 18, s = israel.copy(showMoridHatal = false)).lacks(MORID_HATAL)
    }

    @Test
    fun vtenTalUmatarIsraelVsDiaspora() {
        facts(CHESHVAN, 10).has(VTEN_TAL_UMATAR)
        facts(CHESHVAN, 10, s = diaspora).has(VTEN_BERACHA)
        facts(CHESHVAN, 10, s = diaspora).lacks(VTEN_TAL_UMATAR, IN_ISRAEL)
    }

    @Test
    fun purimInLeapYearAndShushanSetting() {
        facts(ADAR_II, 14).has(PURIM, AL_HANISSIM)
        facts(ADAR, 14).has(PURIM_KATAN)
        facts(ADAR, 14).lacks(TACHANUN, AL_HANISSIM, PURIM)
        val fifteen = israel.copy(purimDay = PurimDay.FIFTEEN)
        facts(ADAR_II, 15, s = fifteen).has(PURIM, AL_HANISSIM)
        facts(ADAR_II, 14, s = fifteen).lacks(PURIM, AL_HANISSIM)
    }

    @Test
    fun pesachSheniCustom() {
        facts(IYAR, 14).lacks(TACHANUN)
        val recites = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT.copy(tachanunPesachSheni = true))
        facts(IYAR, 14, c = recites).has(TACHANUN)
    }

    @Test
    fun beitAvelRemovesTachanun() {
        val f = facts(CHESHVAN, 10, o = DayOverrides(beitAvel = true))
        f.has(BEIT_AVEL)
        f.lacks(TACHANUN)
        facts(CHESHVAN, 10, o = DayOverrides(noTachanun = true)).lacks(TACHANUN)
    }

    @Test
    fun modeFacts() {
        facts(CHESHVAN, 10, s = israel.copy(mode = PrayerMode.YACHID)).has(YACHID_MODE)
        facts(CHESHVAN, 10, s = israel.copy(mode = PrayerMode.CHAZAN)).has(CHAZAN_MODE)
        facts(CHESHVAN, 10).lacks(YACHID_MODE, CHAZAN_MODE)
        facts(CHESHVAN, 10, s = israel.copy(woman = true)).has(WOMAN)
    }

    @Test
    fun ledavidSeason() {
        facts(ELUL, 1).has(LEDAVID)
        facts(TISHREI, 21).has(LEDAVID)
        facts(TISHREI, 22).lacks(LEDAVID)
        facts(CHESHVAN, 10).lacks(LEDAVID)
    }

    @Test
    fun maarivHasNoTachanun() {
        facts(CHESHVAN, 10, Service.MAARIV).lacks(TACHANUN)
        facts(CHESHVAN, 10, Service.MAARIV).has(MAARIV)
    }

    @Test
    fun settingsFacts() {
        val s = israel.copy(nationalHolidays = true, nachemAlways = true, showNotes = true)
        facts(CHESHVAN, 10, s = s).has(NATIONAL_HOLIDAYS, NACHEM, SHOW_NOTES)
    }

    @Test
    fun personalTextFacts() {
        facts(CHESHVAN, 10).lacks(HAS_PERSONAL_VERSE, HAS_SICK_NAME)
        facts(CHESHVAN, 10, s = israel.copy(personalVerse = "א", sickName = "ב")).has(HAS_PERSONAL_VERSE, HAS_SICK_NAME)
        facts(CHESHVAN, 10, s = israel.copy(personalVerse = "  ")).lacks(HAS_PERSONAL_VERSE)
    }

    private fun dayWithIndex(index: Int): Int = (1..29).first {
        com.kosherjava.zmanim.hebrewcalendar.JewishCalendar(5787, IYAR, it).apply { inIsrael = true; isUseModernHolidays = true }.yomTovIndex == index
    }

    @Test
    fun nationalDaysKeepTachanunUnlessChosen() {
        val zikaron = dayWithIndex(com.kosherjava.zmanim.hebrewcalendar.JewishCalendar.YOM_HAZIKARON)
        val haatzmaut = dayWithIndex(com.kosherjava.zmanim.hebrewcalendar.JewishCalendar.YOM_HAATZMAUT)
        val yerushalayim = dayWithIndex(com.kosherjava.zmanim.hebrewcalendar.JewishCalendar.YOM_YERUSHALAYIM)
        for (d in listOf(zikaron, haatzmaut, yerushalayim)) {
            facts(IYAR, d).has(TACHANUN)
            val mincha = facts(IYAR, d, Service.MINCHA)
            if (FRIDAY !in mincha) mincha.has(TACHANUN)
        }
        facts(IYAR, haatzmaut - 1, Service.MINCHA).has(TACHANUN)
        val national = israel.copy(nationalHolidays = true)
        facts(IYAR, haatzmaut, s = national).lacks(TACHANUN)
        facts(IYAR, yerushalayim, s = national).lacks(TACHANUN)
        facts(IYAR, zikaron, s = national).has(TACHANUN)
    }

    @Test
    fun motzaeiYomTov() {
        facts(TISHREI, 23, Service.MAARIV).has(MOTZAEI_YOM_TOV)
        facts(TISHREI, 11, Service.MAARIV).has(MOTZAEI_YOM_TOV)
        facts(CHESHVAN, 10, Service.MAARIV).lacks(MOTZAEI_YOM_TOV)
        facts(TISHREI, 23, Service.SHACHARIT).lacks(MOTZAEI_YOM_TOV)
    }

    // 5787: Pesach starts Thursday (17 Nisan is Shabbat); Sukkot starts Shabbat (17 Tishrei is Monday).
    @Test
    fun pesachReadingsShiftAroundShabbat() {
        facts(NISSAN, 16).has(PESACH_READING_1)
        facts(NISSAN, 17).lacks(PESACH_READING_1, PESACH_READING_2, PESACH_READING_3, PESACH_READING_4, PESACH_READING_5)
        facts(NISSAN, 18).has(PESACH_READING_2)
        facts(NISSAN, 19).has(PESACH_READING_3)
        facts(NISSAN, 20).has(PESACH_READING_5)
        facts(NISSAN, 20).lacks(PESACH_READING_4)
        facts(NISSAN, 18, Service.MINCHA).lacks(PESACH_READING_2)
        facts(CHESHVAN, 10).lacks(PESACH_READING_1)
    }

    @Test
    fun sukkotReadingAndMusafByLocation() {
        facts(TISHREI, 17).has(READING_KORBAN_3, MUSAF_KORBAN_3, MUSAF_LAST_3)
        facts(TISHREI, 17).lacks(READING_KORBAN_2, READING_KORBAN_4, MUSAF_KORBAN_2)
        facts(TISHREI, 17, s = diaspora).has(READING_KORBAN_2, READING_KORBAN_3, READING_KORBAN_4, MUSAF_KORBAN_2, MUSAF_KORBAN_3, MUSAF_LAST_3)
        facts(TISHREI, 17, s = diaspora).lacks(MUSAF_LAST_2)
    }

    @Test
    fun hoshanaRabba() {
        val f = facts(TISHREI, 21)
        f.has(CHOL_HAMOED, HOSHANA_RABBA, READING_KORBAN_7, MUSAF_KORBAN_7, MUSAF_LAST_7)
        f.lacks(READING_KORBAN_5, READING_KORBAN_6, MUSAF_KORBAN_6, HOSHANA_LEMAAN, HOSHANA_EVEN, HOSHANA_EEROKH, HOSHANA_EL, HOSHANA_ADON, HOSHANA_OM)
        facts(TISHREI, 21, s = diaspora).has(READING_KORBAN_5, READING_KORBAN_6, READING_KORBAN_7, MUSAF_KORBAN_6, MUSAF_KORBAN_7, MUSAF_LAST_7)
    }

    @Test
    fun hoshanotFollowTheWeekdaySukkotStarts() {
        facts(TISHREI, 17).has(HOSHANA_EEROKH)       // starts Shabbat: day 3
        facts(TISHREI, 20).has(HOSHANA_ADON)         // day 6
        val y5786 = { d: Int -> calc.facts(JewishDate(5786, TISHREI, d), Service.SHACHARIT, israel) } // starts Tuesday
        y5786(17).has(HOSHANA_EEROKH); y5786(18).has(HOSHANA_EL); y5786(20).has(HOSHANA_ADON)
        y5786(19).lacks(HOSHANA_LEMAAN, HOSHANA_EVEN, HOSHANA_EEROKH, HOSHANA_EL, HOSHANA_ADON, HOSHANA_OM) // Shabbat
        facts(NISSAN, 18).lacks(HOSHANA_LEMAAN, HOSHANA_EVEN, HOSHANA_EEROKH, HOSHANA_EL, HOSHANA_ADON, HOSHANA_OM)
        facts(TISHREI, 17, Service.MINCHA).lacks(HOSHANA_EEROKH)
    }

    @Test
    fun shabbatFact() {
        facts(NISSAN, 17).has(SHABBAT)
        facts(NISSAN, 18).lacks(SHABBAT)
    }

    private fun at(year: Int, month: Int, day: Int, service: Service, s: UserSettings = israel) =
        calc.facts(JewishDate(year, month, day), service, s)

    @Test
    fun havdalaFacts() {
        // 13 Cheshvan 5787 is Shabbat: Maariv of Sunday 14 Cheshvan is Motzaei Shabbat
        at(5787, CHESHVAN, 14, Service.MAARIV).has(HAVDALA_NER, HAVDALA_BESAMIM)
        at(5787, CHESHVAN, 15, Service.MAARIV).lacks(HAVDALA_NER, HAVDALA_BESAMIM)
        at(5787, CHESHVAN, 14, Service.SHACHARIT).lacks(HAVDALA_NER, HAVDALA_BESAMIM)
        // Yom Kippur 5787 is Monday 10 Tishrei: a candle, no spices
        at(5787, TISHREI, 11, Service.MAARIV).has(HAVDALA_NER)
        at(5787, TISHREI, 11, Service.MAARIV).lacks(HAVDALA_BESAMIM)
        // first day of Pesach 5787 (Thursday 15 Nisan), in Israel: neither
        at(5787, NISSAN, 16, Service.MAARIV).lacks(HAVDALA_NER, HAVDALA_BESAMIM)
        // 5789 is the first year from 5787 in which 9 Av falls on Shabbat (KosherJava): the fast moves to Sunday 10 Av
        val shabbat = JewishDate(5789, AV, 9)
        assertTrue(shabbat.dayOfWeek == java.util.Calendar.SATURDAY)
        // Saturday night that begins the postponed fast: the blessing on the flame is still said (Shulchan Aruch 556:1), no spices
        at(5789, AV, 10, Service.MAARIV).has(HAVDALA_NER)
        at(5789, AV, 10, Service.MAARIV).lacks(HAVDALA_BESAMIM)
        at(5789, AV, 11, Service.MAARIV).lacks(HAVDALA_NER, HAVDALA_BESAMIM)
    }

    @Test
    fun noSpicesWhenTheNightBeginsYomTov() {
        // Yom Tov starting on Saturday night (yaknehaz): the flame yes, spices no
        val year = (5787..5810).first { y ->
            JewishDate(y, NISSAN, 15).dayOfWeek == java.util.Calendar.SUNDAY
        }
        at(year, NISSAN, 15, Service.MAARIV).has(HAVDALA_NER)
        at(year, NISSAN, 15, Service.MAARIV).lacks(HAVDALA_BESAMIM)
    }

    @Test
    fun noEarlierYearHasShabbatTishaBav() {
        for (y in 5787..5788) assertFalse(JewishDate(y, AV, 9).dayOfWeek == java.util.Calendar.SATURDAY, "$y")
    }

    @Test
    fun chanukahFirstNight() {
        // 25 Kislev 5789 is a Wednesday (5787's is Shabbat, so its Maariv is Friday night: no lighting then)
        at(5789, KISLEV, 25, Service.MAARIV).has(CHANUKAH_FIRST_NIGHT)
        at(5789, KISLEV, 26, Service.MAARIV).lacks(CHANUKAH_FIRST_NIGHT)
        at(5789, KISLEV, 25, Service.SHACHARIT).lacks(CHANUKAH_FIRST_NIGHT)
        at(5789, KISLEV, 24, Service.MAARIV).lacks(CHANUKAH_FIRST_NIGHT)
        // 24 Kislev 5787 is a Friday: Mincha lights for the first night before Shabbat
        at(5787, KISLEV, 24, Service.MINCHA).has(CHANUKAH_FIRST_NIGHT)
        at(5787, KISLEV, 25, Service.MAARIV).lacks(CHANUKAH_FIRST_NIGHT)
    }

    @Test
    fun chanukahNightCandles() {
        assertEquals(1, ChanukahNight.candle(JewishDate(5789, KISLEV, 25), Service.MAARIV))
        assertEquals(2, ChanukahNight.candle(JewishDate(5789, KISLEV, 26), Service.MAARIV))
        assertNull(ChanukahNight.candle(JewishDate(5789, KISLEV, 24), Service.MAARIV))
        assertNull(ChanukahNight.candle(JewishDate(5789, KISLEV, 25), Service.SHACHARIT))
        assertNull(ChanukahNight.candle(JewishDate(5789, KISLEV, 25), Service.MINCHA), "Wednesday Mincha")
        // 24 Kislev 5787 is Friday: Mincha lights day 1 (tomorrow); 25 Kislev 5787 is Shabbat: Maariv (Friday night) none
        assertEquals(1, ChanukahNight.candle(JewishDate(5787, KISLEV, 24), Service.MINCHA))
        assertNull(ChanukahNight.candle(JewishDate(5787, KISLEV, 25), Service.MAARIV))
        // Shabbat Chanukah's own Mincha is not a lighting
        assertNull(ChanukahNight.candle(JewishDate(5787, KISLEV, 25), Service.MINCHA))
        // 5787: 1 Tevet is Friday (Maariv = Thursday night, day 7); 2 Tevet is Shabbat (no lighting at its Maariv)
        assertEquals(7, ChanukahNight.candle(JewishDate(5787, TEVES, 1), Service.MAARIV))
        assertNull(ChanukahNight.candle(JewishDate(5787, TEVES, 2), Service.MAARIV))
    }

    @Test
    fun fastNames() {
        at(5787, TEVES, 10, Service.SHACHARIT).has(ASARA_BETEVET)
        at(5787, TAMMUZ, 17, Service.SHACHARIT).has(SHIVA_ASAR_BETAMMUZ)
        at(5787, TAMMUZ, 17, Service.SHACHARIT).lacks(ASARA_BETEVET, TAANIT_ESTHER)
        at(5787, TEVES, 11, Service.SHACHARIT).lacks(ASARA_BETEVET)
        at(5787, ADAR_II, 13, Service.SHACHARIT).has(TAANIT_ESTHER)
        // 5788: 13 Adar is Shabbat, so the fast moves back to Thursday 11 Adar
        at(5788, ADAR, 11, Service.SHACHARIT).has(TAANIT_ESTHER)
        at(5788, ADAR, 13, Service.SHACHARIT).lacks(TAANIT_ESTHER)
    }

    @Test
    fun tachanunDayIsAboutTheDayNotTheService() {
        for (service in Service.entries) at(5787, CHESHVAN, 10, service).has(TACHANUN_DAY)
        for (service in Service.entries) at(5787, KISLEV, 30, service).lacks(TACHANUN_DAY)
        // Shacharit of Rosh Chodesh Tevet has no Tachanun, the day does not either; Maariv carries the day's answer too
        at(5787, TEVES, 1, Service.MAARIV).lacks(TACHANUN_DAY)
    }
}
