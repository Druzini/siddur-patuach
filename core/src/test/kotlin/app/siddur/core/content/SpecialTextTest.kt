package app.siddur.core.content

import app.siddur.core.day.DayFactsCalculator
import app.siddur.core.day.Fact
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.hebrewcalendar.JewishDate.*
import java.io.File
import java.util.Calendar
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/**
 * The special prayers (Chanukah lighting, Havdalah, Kiddush Levanah, Ilanot, Bedtime Shema, Asher Yatzar, Selichot) and
 * Friday Mincha. A prayer is assembled with the facts of the service it is said at (a night prayer: Maariv of the
 * effective date, which at night is already the coming day).
 *
 * Dates (weekdays checked with KosherJava in [datesAreTheWeekdaysNamed]):
 * - 25 Kislev 5789, Wednesday: the first Chanukah night (Maariv); 26 Kislev 5789: the second.
 * - 24 Kislev 5787, Friday 4 Dec 2026: Mincha, the first night's candles lit before Shabbat.
 * - 14 Cheshvan 5787, Sunday: Maariv = Saturday night.
 * - 11 Tishrei 5787, Tuesday: Maariv = the night after Yom Kippur (Monday).
 * - 22 Nisan 5787, Thursday, in Israel: Maariv = the night after the last day of Pesach (Wednesday).
 * - 10 Av 5789, Sunday: 9 Av is Shabbat, the fast is postponed; Maariv = the Saturday night that begins it.
 * - 11 Av 5789, Monday: Maariv = the night after the postponed fast.
 * - 10 Kislev 5787, Friday 20 Nov 2026: Friday Mincha (13 Kislev 5787 is a Monday).
 * - 10 Tevet 5787 Sunday, 13 Adar II 5787 Monday, 17 Tammuz 5787 Thursday: the three fasts, none postponed.
 */
class SpecialTextTest {
    private val root = File(System.getProperty("repoRoot"))
    private val content = SiddurContent.load(File(root, "app/src/main/assets/siddur_sefard.json").readText())
    private val assembler = PrayerAssembler(content)
    private val calc = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT)
    private val dir = File(root, "core/src/test/resources/snapshots/special")

    private val notes = UserSettings(showNotes = true)
    private val yachid = UserSettings(mode = PrayerMode.YACHID)

    private fun facts(date: JewishDate, service: Service, s: UserSettings = UserSettings()) = calc.facts(date, service, s)

    private fun shown(id: String, date: JewishDate, service: Service, s: UserSettings = UserSettings()): List<Shown> {
        val omerDay = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).dayOfOmer
        return assembler.assemble(id, facts(date, service, s), s, omerDay)
    }

    private fun text(id: String, date: JewishDate, service: Service, s: UserSettings = UserSettings()) =
        shown(id, date, service, s).plainText()

    /** The paragraph numbers shown (all from one section unless [section] narrows them). */
    private fun nums(id: String, date: JewishDate, service: Service, s: UserSettings = UserSettings(), section: String? = null) =
        shown(id, date, service, s).filterIsInstance<Shown.Text>()
            .filter { section == null || it.id.startsWith("$section:") }
            .map { it.id.substringAfterLast(':') }

    private fun assertIn(needle: String, hay: String) = assertTrue(needle in hay, "expected \"$needle\"")
    private fun assertNotIn(needle: String, hay: String) = assertFalse(needle in hay, "did not expect \"$needle\"")

    private val chanukah1 = JewishDate(5789, KISLEV, 25)
    private val chanukah2 = JewishDate(5789, KISLEV, 26)
    private val fridayChanukah1 = JewishDate(5787, KISLEV, 24)
    private val saturdayNight = JewishDate(5787, CHESHVAN, 14)
    private val afterYomKippur = JewishDate(5787, TISHREI, 11)
    private val afterPesach = JewishDate(5787, NISSAN, 22)
    private val tishaBavSaturdayNight = JewishDate(5789, AV, 10)
    private val afterPostponedFast = JewishDate(5789, AV, 11)
    private val friday = JewishDate(5787, KISLEV, 10)
    private val weekday = JewishDate(5787, CHESHVAN, 10)
    private val asaraBetevet = JewishDate(5787, TEVES, 10)
    private val taanitEsther = JewishDate(5787, ADAR_II, 13)
    private val shivaAsarBetammuz = JewishDate(5787, TAMMUZ, 17)

    private fun dayOfWeek(d: JewishDate) = JewishCalendar(d.jewishYear, d.jewishMonth, d.jewishDayOfMonth).dayOfWeek

    @Test
    fun datesAreTheWeekdaysNamed() {
        assertEquals(Calendar.WEDNESDAY, dayOfWeek(chanukah1))
        assertEquals(Calendar.FRIDAY, dayOfWeek(fridayChanukah1))
        assertEquals(Calendar.SUNDAY, dayOfWeek(saturdayNight))
        assertEquals(Calendar.TUESDAY, dayOfWeek(afterYomKippur))
        assertEquals(Calendar.THURSDAY, dayOfWeek(afterPesach))
        assertEquals(Calendar.SATURDAY, dayOfWeek(JewishDate(5789, AV, 9)))
        assertEquals(Calendar.SUNDAY, dayOfWeek(tishaBavSaturdayNight))
        assertEquals(Calendar.FRIDAY, dayOfWeek(friday))
        assertEquals(Calendar.MONDAY, dayOfWeek(JewishDate(5787, KISLEV, 13)))
        assertEquals(Calendar.SUNDAY, dayOfWeek(asaraBetevet))
        assertEquals(Calendar.MONDAY, dayOfWeek(taanitEsther))
        assertEquals(Calendar.THURSDAY, dayOfWeek(shivaAsarBetammuz))
    }

    // ---- Chanukah ------------------------------------------------------------------------------------------------

    @Test
    fun chanukahShehecheyanuFirstNightOnly() {
        val first = text("chanukah_lighting", chanukah1, Service.MAARIV)
        assertIn("להדליק נר חנכה", first)
        assertIn("שעשה נסים לאבותינו", first)
        assertIn("שהחינו וקימנו", first)
        assertIn("הנרות הללו", first)
        assertIn("מעוז צור ישועתי", first)
        val second = text("chanukah_lighting", chanukah2, Service.MAARIV)
        assertIn("להדליק נר חנכה", second)
        assertIn("שעשה נסים לאבותינו", second)
        assertNotIn("שהחינו", second)
        assertIn("הנרות הללו", second)
        assertIn("מעוז צור ישועתי", second)
        // Friday afternoon of 24 Kislev: the first night's candles, lit before Shabbat.
        assertIn("שהחינו וקימנו", text("chanukah_lighting", fridayChanukah1, Service.MINCHA))
        // "רק בלילה הראשון:" goes with its blessing, and only with notes.
        assertTrue("9" !in nums("chanukah_lighting", chanukah1, Service.MAARIV))
        assertTrue("9" in nums("chanukah_lighting", chanukah1, Service.MAARIV, notes))
        assertTrue("9" !in nums("chanukah_lighting", chanukah2, Service.MAARIV, notes))
    }

    // ---- Havdalah ------------------------------------------------------------------------------------------------

    @Test
    fun havdalaSaturdayNightHasSpicesAndFire() {
        val t = text("havdala", saturdayNight, Service.MAARIV)
        assertIn("הנה אל ישועתי", t)
        assertIn("בורא פרי הגפן", t)
        assertIn("בורא מיני בשמים", t)
        assertIn("בורא מאורי האש", t)
        assertIn("המבדיל בין קדש לחול", t)
    }

    @Test
    fun havdalaAfterYomKippurFireOnly() {
        val t = text("havdala", afterYomKippur, Service.MAARIV)
        assertNotIn("הנה אל ישועתי", t)
        assertIn("בורא פרי הגפן", t)
        assertNotIn("בורא מיני בשמים", t)
        assertIn("בורא מאורי האש", t)
        assertIn("המבדיל בין קדש לחול", t)
    }

    @Test
    fun havdalaAfterYomTovNeither() {
        val t = text("havdala", afterPesach, Service.MAARIV, UserSettings(inIsrael = true))
        assertNotIn("הנה אל ישועתי", t)
        assertIn("בורא פרי הגפן", t)
        assertNotIn("בורא מיני בשמים", t)
        assertNotIn("בורא מאורי האש", t)
        assertIn("המבדיל בין קדש לחול", t)
    }

    /** Shulchan Aruch 556:1: on the Saturday night that begins Tisha B'Av only the blessing on the fire is said. */
    @Test
    fun havdalaTishaBavSaturdayNightFireOnly() {
        for (s in listOf(UserSettings(), notes)) {
            assertEquals(listOf("7"), nums("havdala", tishaBavSaturdayNight, Service.MAARIV, s), "notes=${s.showNotes}")
            val t = text("havdala", tishaBavSaturdayNight, Service.MAARIV, s)
            assertIn("בורא מאורי האש", t)
            assertNotIn("הנה אל ישועתי", t)
            assertNotIn("סברי", t)
            assertNotIn("בורא פרי הגפן", t)
            assertNotIn("בורא מיני בשמים", t)
            assertNotIn("המבדיל", t)
            assertNotIn("נוטל הכוס", t)
        }
    }

    /** The night after the postponed fast: Havdalah on the cup, without candle and spices. */
    @Test
    fun havdalaAfterTishaBavNidchehCupOnly() {
        val t = text("havdala", afterPostponedFast, Service.MAARIV)
        assertNotIn("הנה אל ישועתי", t)
        assertIn("בורא פרי הגפן", t)
        assertNotIn("בורא מיני בשמים", t)
        assertNotIn("בורא מאורי האש", t)
        assertIn("המבדיל בין קדש לחול", t)
    }

    // ---- Kiddush Levanah, Ilanot, Bedtime Shema, Asher Yatzar ------------------------------------------------------

    @Test
    fun kiddushLevanaKaddishOnlyWithAMinyanAndInstructionsOnlyWithNotes() {
        val minyan = text("kiddush_levana", weekday, Service.MAARIV)
        assertIn("אשר במאמרו ברא שחקים", minyan)
        assertIn("יתגדל ויתקדש", minyan)
        val alone = text("kiddush_levana", weekday, Service.MAARIV, yachid)
        assertIn("אשר במאמרו ברא שחקים", alone)
        assertNotIn("יתגדל ויתקדש", alone)
        assertNotIn("ישים פניו למזרח", minyan)
        assertIn("ישים פניו למזרח", text("kiddush_levana", weekday, Service.MAARIV, notes))
    }

    @Test
    fun ilanotInstructionOnlyWithNotes() {
        val nisan = JewishDate(5787, NISSAN, 2)
        assertIn("שלא חסר בעולמו כלום", text("birkat_hailanot", nisan, Service.SHACHARIT))
        assertNotIn("הרואה אילני מאכל", text("birkat_hailanot", nisan, Service.SHACHARIT))
        assertIn("הרואה אילני מאכל", text("birkat_hailanot", nisan, Service.SHACHARIT, notes))
    }

    /** Metsudah's (and Torat Emet's) Bedtime Shema gives no part that depends on the day: only its instructions vary. */
    @Test
    fun bedtimeShemaInstructionsOnlyWithNotes() {
        val plain = nums("kriat_shema_al_hamita", weekday, Service.MAARIV)
        for (n in listOf("3", "6", "19", "25")) assertTrue(n !in plain, "instruction $n without notes")
        val withNotes = nums("kriat_shema_al_hamita", weekday, Service.MAARIV, notes)
        for (n in listOf("3", "6", "19", "25")) assertTrue(n in withNotes, "instruction $n with notes")
        assertIn("המפיל חבלי שנה", text("kriat_shema_al_hamita", weekday, Service.MAARIV))
        // The same text on a night before a day without Tachanun (Maariv of Rosh Chodesh Tevet 5787).
        assertEquals(plain, nums("kriat_shema_al_hamita", JewishDate(5787, KISLEV, 30), Service.MAARIV))
    }

    @Test
    fun asherYatzarIsTheOneBlessing() {
        assertEquals(listOf("2"), nums("asher_yatzar", weekday, Service.SHACHARIT))
        assertIn("אשר יצר את האדם בחכמה", text("asher_yatzar", weekday, Service.SHACHARIT))
    }

    // ---- Friday Mincha -------------------------------------------------------------------------------------------

    @Test
    fun fridayMinchaHasPatachEliyahuNoTachanun() {
        assertFalse(Fact.TACHANUN in facts(friday, Service.MINCHA), "Tachanun fact on Friday Mincha")
        val list = shown("mincha", friday, Service.MINCHA)
        assertIn("פתח אליהו", list.plainText())
        val ids = list.filterIsInstance<Shown.Text>().map { it.id }
        assertTrue(ids.none { it.startsWith("Weekday Mincha, Korbanot:") }, "weekday Korbanot on Friday")
        val tachanun = (1..17).map { "Weekday Mincha, Tachanun:$it" }
        assertTrue(ids.none { it in tachanun }, "Tachanun on Friday Mincha")
        assertTrue("Weekday Mincha, Amidah:1" in ids)
        // Half Kaddish only with a minyan.
        assertIn("יתגדל", list.filterIsInstance<Shown.Text>().filter { it.id.startsWith("Shabbat Eve Mincha, Mincha:") }.plainText())
        val alone = shown("mincha", friday, Service.MINCHA, yachid).filterIsInstance<Shown.Text>()
            .filter { it.id.startsWith("Shabbat Eve Mincha, Mincha:") }
        assertNotIn("יתגדל", alone.plainText())
        // A weekday still has Tachanun at Mincha.
        assertTrue(shown("mincha", weekday, Service.MINCHA).filterIsInstance<Shown.Text>().any { it.id == "Weekday Mincha, Tachanun:5" })
    }

    // ---- Selichot ------------------------------------------------------------------------------------------------

    private fun selichotSections(date: JewishDate, s: UserSettings = UserSettings()) =
        shown("selichot", date, Service.SHACHARIT, s).filterIsInstance<Shown.Section>().map { it.title }

    @Test
    fun selichotOnlyOnItsFast() {
        assertEquals(listOf("סליחות לעשרה בטבת"), selichotSections(asaraBetevet))
        assertEquals(listOf("סליחות לתענית אסתר"), selichotSections(taanitEsther))
        assertEquals(listOf("סליחות לשבעה עשר בתמוז"), selichotSections(shivaAsarBetammuz))
        assertEquals(emptyList<String>(), selichotSections(weekday))
        assertEquals(emptyList<String>(), selichotSections(JewishDate(5787, TISHREI, 3)), "Tzom Gedalia has none in the source")
        assertTrue(shown("selichot", weekday, Service.SHACHARIT).isEmpty())
        // Each fast's own piyutim.
        assertIn("אזכרה מצוק", text("selichot", asaraBetevet, Service.SHACHARIT))
        assertNotIn("אזכרה מצוק", text("selichot", shivaAsarBetammuz, Service.SHACHARIT))
    }

    /**
     * Said only with a minyan: the Thirteen Attributes as a prayer ("ויעבור … ונקה"). The rest of the paragraph
     * ("וסלחת לעוננו …") is said alone too. The source has no Kaddish in these sections.
     */
    @Test
    fun selichotYachidHasNoKaddish() {
        for (date in listOf(asaraBetevet, taanitEsther, shivaAsarBetammuz)) {
            val minyan = text("selichot", date, Service.SHACHARIT)
            assertIn("ויעבור יהוה על פניו ויקרא", minyan)
            assertEquals(4, Regex("ונקה:").findAll(minyan).count(), "four times the Thirteen Attributes with a minyan")
            val alone = text("selichot", date, Service.SHACHARIT, yachid)
            assertNotIn("יתגדל", alone)
            assertNotIn("ויעבור יהוה על פניו", alone)
            assertNotIn("נצר חסד לאלפים", alone)
            assertNotIn("ונקה", alone)
            assertEquals(4, Regex("וסלחת לעוננו ולחטאתנו ונחלתנו").findAll(alone).count(), "the request after the Attributes stays")
            assertIn("סלח לנו אבינו כי חטאנו", alone)
            assertIn("אל מלך יושב על כסא רחמים", alone)
        }
    }

    /** The user's ruling: the Aramaic "רחמנא דעני" is said only with a congregation. */
    @Test
    fun selichotAramaicOnlyWithMinyan() {
        for (date in listOf(asaraBetevet, taanitEsther, shivaAsarBetammuz)) {
            assertIn("רחמנא דעני לעניי ענינא", text("selichot", date, Service.SHACHARIT))
            assertNotIn("רחמנא", text("selichot", date, Service.SHACHARIT, yachid))
        }
    }

    // ---- Tikkun Chatzot ------------------------------------------------------------------------------------------

    private val rachel = "The Midnight Rite, Tikkun Rachel"
    private val leah = "The Midnight Rite, Tikkun Leah"
    private val leshem = "The Midnight Rite, LeShem Yichud"

    /**
     * LeShem Yichud 2: no Tikkun Rachel (Tikkun Leah only) on days without Tachanun. Tikkun Leah 4 and 10: the psalm
     * after each (5, and 11 "עד אנה בכיה") is not said on those days. 12 "תקום תרחם ציון" is printed as text, not
     * inside the small type of 11, so it stays.
     */
    @Test
    fun tikkunChatzotRachelOnlyOnTachanunDays() {
        // The night that begins Rosh Chodesh Cheshvan (30 Tishrei 5787), a Chanukah night (26 Kislev 5787), a Nisan night (2 Nisan 5787).
        for (night in listOf(JewishDate(5787, TISHREI, 30), JewishDate(5787, KISLEV, 26), JewishDate(5787, NISSAN, 2))) {
            assertFalse(Fact.TACHANUN_DAY in facts(night, Service.MAARIV), "tachanun day $night")
            val list = shown("tikkun_chatzot", night, Service.MAARIV)
            assertTrue(list.filterIsInstance<Shown.Section>().none { it.title == "תיקון רחל" }, "Rachel title on $night")
            assertEquals(emptyList<String>(), nums("tikkun_chatzot", night, Service.MAARIV, section = rachel), "Rachel on $night")
            val l = nums("tikkun_chatzot", night, Service.MAARIV, section = leah)
            for (n in listOf("4", "5", "10", "11", "13")) assertTrue(n !in l, "Leah $n on $night")
            for (n in listOf("2", "3", "6", "7", "8", "9", "12", "14", "15")) assertTrue(n in l, "Leah $n on $night")
        }
        // An ordinary weekday night (10 Cheshvan 5787): Rachel, and Leah with both psalms.
        assertTrue(Fact.TACHANUN_DAY in facts(weekday, Service.MAARIV))
        // 7b: paragraph 7 from "אוי לי", without its instruction.
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7b", "8", "9"), nums("tikkun_chatzot", weekday, Service.MAARIV, section = rachel))
        assertIn("על נהרות", text("tikkun_chatzot", weekday, Service.MAARIV))
        val l = nums("tikkun_chatzot", weekday, Service.MAARIV, section = leah)
        for (n in listOf("5", "11", "12")) assertTrue(n in l, "Leah $n on a weekday")
        for (n in listOf("4", "10", "13")) assertTrue(n !in l, "Leah instruction $n without notes")
        assertTrue("4" in nums("tikkun_chatzot", weekday, Service.MAARIV, notes, section = leah))
    }

    /** The instructions inside LeShem Yichud 2 and Tikkun Rachel 7 only with notes; the prayer words always. */
    @Test
    fun tikkunChatzotInstructionsOnlyWithNotes() {
        val plain = text("tikkun_chatzot", weekday, Service.MAARIV)
        assertNotIn("אין אומרים תיקון חצות בליל שבת", plain)
        assertNotIn("בסוף פסוקי הקינות יאמר", plain)
        assertNotIn("מנהג לומר אחר סיום תיקון לאה", plain)
        assertIn("לשם יחוד קדשא בריך הוא", plain)
        assertIn("אוי לי על גלות השכינה", plain)
        val withNotes = text("tikkun_chatzot", weekday, Service.MAARIV, notes)
        assertIn("אין אומרים תיקון חצות בליל שבת", withNotes)
        assertIn("בסוף פסוקי הקינות יאמר", withNotes)
        assertIn("מנהג לומר אחר סיום תיקון לאה", withNotes)
        assertEquals(1, Regex("לשם יחוד קדשא בריך הוא").findAll(withNotes).count())
        assertEquals(1, Regex("אוי לי על גלות השכינה").findAll(withNotes).count())
        // On a night without Tachanun LeShem Yichud is still said.
        assertIn("לשם יחוד קדשא בריך הוא", text("tikkun_chatzot", JewishDate(5787, KISLEV, 26), Service.MAARIV))
    }

    // ---- snapshots and review ------------------------------------------------------------------------------------

    private data class Case(val name: String, val id: String, val date: JewishDate, val service: Service, val s: UserSettings = UserSettings())

    private val cases = listOf(
        Case("chanukah-lighting-25-kislev-5789", "chanukah_lighting", chanukah1, Service.MAARIV),
        Case("chanukah-lighting-26-kislev-5789", "chanukah_lighting", chanukah2, Service.MAARIV),
        Case("havdala-14-cheshvan-5787-saturday-night", "havdala", saturdayNight, Service.MAARIV),
        Case("havdala-11-tishrei-5787-after-yom-kippur", "havdala", afterYomKippur, Service.MAARIV),
        Case("havdala-22-nisan-5787-after-yom-tov", "havdala", afterPesach, Service.MAARIV),
        Case("havdala-10-av-5789-tisha-bav-saturday-night", "havdala", tishaBavSaturdayNight, Service.MAARIV),
        Case("havdala-11-av-5789-after-postponed-fast", "havdala", afterPostponedFast, Service.MAARIV),
        Case("kiddush-levana-10-cheshvan-5787", "kiddush_levana", weekday, Service.MAARIV),
        Case("birkat-hailanot-2-nisan-5787", "birkat_hailanot", JewishDate(5787, NISSAN, 2), Service.SHACHARIT),
        Case("kriat-shema-al-hamita-10-cheshvan-5787", "kriat_shema_al_hamita", weekday, Service.MAARIV),
        Case("asher-yatzar-10-cheshvan-5787", "asher_yatzar", weekday, Service.SHACHARIT),
        Case("shir-hashirim-10-kislev-5787-friday", "shir_hashirim", friday, Service.MINCHA),
        Case("sefirat-haomer-18-nisan-5787", "sefirat_haomer", JewishDate(5787, NISSAN, 18), Service.MAARIV),
        Case("selichot-10-tevet-5787", "selichot", asaraBetevet, Service.SHACHARIT),
        Case("selichot-10-tevet-5787-yachid", "selichot", asaraBetevet, Service.SHACHARIT, yachid),
        Case("selichot-13-adar2-5787", "selichot", taanitEsther, Service.SHACHARIT),
        Case("selichot-17-tammuz-5787", "selichot", shivaAsarBetammuz, Service.SHACHARIT),
        Case("tikkun-chatzot-10-cheshvan-5787", "tikkun_chatzot", weekday, Service.MAARIV),
        Case("tikkun-chatzot-26-kislev-5787-chanukah", "tikkun_chatzot", JewishDate(5787, KISLEV, 26), Service.MAARIV),
    )

    @TestFactory
    fun snapshots(): List<DynamicTest> = cases.map { c ->
        DynamicTest.dynamicTest(c.name) {
            assertSnapshot(dir, c.name, shown(c.id, c.date, c.service, c.s).idLines().joinToString("\n") + "\n")
        }
    }

    /** Appends (replaces) the special prayers' part of docs/review/stage4-blessings.md when run with -Preview=special. */
    @Test
    fun writeReviewDoc() {
        assumeTrue(System.getProperty("review") == "special", "writes the review doc only with -Preview=special")
        val fmt = HebrewDateFormatter().apply { isHebrewFormat = true }
        val service = mapOf(Service.SHACHARIT to "שחרית", Service.MINCHA to "מנחה", Service.MAARIV to "ערבית")
        val sb = StringBuilder(SPECIAL_MARKER)
        sb.append("\n# בדיקת שלב 4 – תפילות מיוחדות, קריאת שמע שעל המיטה, מנחה לערב שבת וסליחות\n\n")
        sb.append("לכל מקרה: הפסקאות שמופיעות (מספר הפסקה במקור ותחילת הנוסח), בלי הערות, בארץ ישראל. ")
        sb.append("תפילת לילה מחושבת עם העובדות של ערבית של התאריך (בלילה התאריך כבר של היום הבא).\n\n")
        sb.append(TO_CHECK)
        for (c in cases) {
            val jc = JewishCalendar(c.date.jewishYear, c.date.jewishMonth, c.date.jewishDayOfMonth)
            val title = content.catalog.first { it.id == c.id }.title
            val mode = if (c.s.mode == PrayerMode.YACHID) " – יחיד" else ""
            sb.append("## $title – ${fmt.format(jc)} (${fmt.formatDayOfWeek(jc)}), ${service[c.service]}$mode\n\n")
            for (item in shown(c.id, c.date, c.service, c.s)) when (item) {
                is Shown.Section -> sb.append("- **${item.title}**\n")
                is Shown.Text -> sb.append("  - ${item.id.substringAfterLast(':')}: ${stripMarks(item.text).split(Regex("\\s+")).take(6).joinToString(" ")}…\n")
            }
            sb.append("\n")
        }
        val doc = File(root, "docs/review/stage4-blessings.md")
        val before = doc.takeIf { it.exists() }?.readText()?.substringBefore(SPECIAL_MARKER) ?: ""
        doc.writeText(before.trimEnd() + "\n\n" + sb.toString())
    }

    private companion object {
        val TO_CHECK = """
            ## לבדוק במיוחד

            - הדלקת נרות חנוכה: "שהחיינו" רק בלילה הראשון (כולל ערב שבת שהוא הלילה הראשון); "הנרות הללו" ו"מעוז צור" תמיד.
            - הבדלה במוצאי שבת: "הנה אל ישועתי", כוס, בשמים ונר. במוצאי יום הכיפורים: כוס ונר, בלי בשמים ובלי "הנה אל". במוצאי יום טוב: כוס והמבדיל בלבד.
            - מוצאי שבת שהוא ליל תשעה באב (נדחה): רק "בורא מאורי האש" (שו"ע תקנו, א) – בלי כוס, בלי בשמים, בלי "הנה אל" ובלי המבדיל. במוצאי התענית (י"א באב): כוס והמבדיל, בלי נר ובשמים.
            - קידוש לבנה: הקדיש רק במניין.
            - סליחות: כל תענית – הסליחות שלה בלבד. ביחיד: "ויעבור" ושלוש עשרה המידות ("ה' ה' … ונקה") לא מופיעים; ההמשך ("וסלחת לעוננו … סלח לנו אבינו") מופיע. אין קדיש בקטעים האלה במקור.
            - קריאת שמע שעל המיטה (מצודה): אין בנוסח הוראה לדלג על חלק בלילות שלפני יום בלי תחנון, ולכן אין תנאי כזה.
            - מנחה לערב שבת: "פתח אליהו" וקרבנות של ערב שבת, אחר כך העמידה של חול; אין תחנון. חצי קדיש רק במניין.
            - תיקון חצות (סידור עדות המזרח, CC0): תיקון רחל רק ביום שאומרים בו תחנון. בתיקון לאה – "למנצח… יענך" (5) ו"עד אנה בכיה בציון" (11) רק ביום שאומרים בו תחנון; "תקום תרחם ציון" (12) תמיד, כי במקור אינו באותיות הקטנות. ההוראות (בתחילת "לשם יחוד", "בסוף פסוקי הקינות", "מנהג לומר אחר סיום") רק עם הערות.
            - תיקון חצות – לא ממומש, נשאר למשתמש: שאר הימים שבהם המקור אומר תיקון לאה בלבד (ימי העומר, עשרת ימי תשובה, אחר המולד קודם ראש חודש, בית האבל, בית החתן, אבי הבן, שנת השמיטה), תיקון רחל בחצות היום בבין המצרים, והסוגריים "(בימים מיוחדים אומרים רק: תיקון לאה…)" בתוך "לשם יחוד" נשארים כפי שנדפסו.

        """.trimIndent() + "\n\n"
    }
}
