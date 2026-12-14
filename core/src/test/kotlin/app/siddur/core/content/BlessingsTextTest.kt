package app.siddur.core.content

import app.siddur.core.day.DayFactsCalculator
import app.siddur.core.day.Fact
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.PurimDay
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.hebrewcalendar.JewishDate.*
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory

/** Birkat HaMazon and Me'ein Shalosh: the day's additions and the user's choices. A meal is assembled with daytime (Shacharit) facts. */
class BlessingsTextTest {
    private val root = File(System.getProperty("repoRoot"))
    private val content = SiddurContent.load(File(root, "app/src/main/assets/siddur_sefard.json").readText())
    private val assembler = PrayerAssembler(content)
    private val calc = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT)
    private val dir = File(root, "core/src/test/resources/snapshots/blessings")

    private fun shown(id: String, date: JewishDate, choices: Set<Fact> = emptySet(), s: UserSettings = UserSettings()): List<Shown> =
        assembler.assemble(id, calc.facts(date, Service.SHACHARIT, s) + choices, s)

    private fun strip(t: String) = stripMarks(t)

    /** The shown text, joined, without HTML and niqqud (a maqaf joins words: "את־" becomes "את"). */
    private fun text(id: String, date: JewishDate, choices: Set<Fact> = emptySet(), s: UserSettings = UserSettings()): String =
        shown(id, date, choices, s).plainText()

    private fun ids(id: String, date: JewishDate, choices: Set<Fact> = emptySet(), s: UserSettings = UserSettings()) =
        shown(id, date, choices, s).filterIsInstance<Shown.Text>().map { it.id }

    private val weekday = JewishDate(5787, CHESHVAN, 10)
    private val roshChodeshChanukah = JewishDate(5787, KISLEV, 30)
    private val cholHamoedSukkot = JewishDate(5787, TISHREI, 17)
    private val cholHamoedPesach = JewishDate(5787, NISSAN, 18)
    private val shushanPurim = JewishDate(5787, ADAR_II, 15)

    private fun assertIn(needle: String, hay: String) = assertTrue(needle in hay, "expected \"$needle\"")
    private fun assertNotIn(needle: String, hay: String) = assertFalse(needle in hay, "did not expect \"$needle\"")

    @Test
    fun weekdayHasNeitherAddition() {
        val t = text("birkat_hamazon", weekday)
        assertNotIn("יעלה ויבא", t)
        assertNotIn("ועל הנסים", t)
        assertNotIn("רצה והחליצנו", t)
        assertNotIn("ראש החדש הזה", t)
        assertNotIn("ינחילנו יום שכלו", t)
        assertIn("ועל הכל יהוה אלהינו אנחנו מודים לך", t) // the end of the second blessing is always said
        assertIn("ובנה ירושלים עיר הקדש", t)
    }

    @Test
    fun roshChodeshChanukah() {
        val t = text("birkat_hamazon", roshChodeshChanukah)
        assertIn("יעלה ויבא", t)
        assertIn("ראש החדש הזה", t)
        assertIn("זכרנו יהוה אלהינו בו לטובה", t)
        assertIn("ועל הנסים", t)
        assertIn("בימי מתתיהו", t)
        assertNotIn("בימי מרדכי", t)
        assertIn("יחדש עלינו את החדש הזה", t)
        assertNotIn("חג המצות", t)
        assertNotIn("חג הסכות", t)
        assertNotIn("שמיני עצרת", t)
        assertNotIn("הזכרון הזה", t)
    }

    @Test
    fun purimFifteenForWalledCities() {
        val walled = text("birkat_hamazon", shushanPurim, s = UserSettings(purimDay = PurimDay.FIFTEEN))
        assertIn("ועל הנסים", walled)
        assertIn("בימי מרדכי", walled)
        assertNotIn("בימי מתתיהו", walled)
        val open = text("birkat_hamazon", shushanPurim, s = UserSettings(purimDay = PurimDay.FOURTEEN))
        assertNotIn("בימי מרדכי", open)
        assertNotIn("ועל הנסים", open)
        assertIn("בימי מרדכי", text("birkat_hamazon", JewishDate(5787, ADAR_II, 14)))
    }

    @Test
    fun cholHamoedSukkot() {
        val t = text("birkat_hamazon", cholHamoedSukkot)
        assertIn("יעלה ויבא", t)
        assertIn("חג הסכות הזה", t)
        assertIn("יום שכלו טוב", t)
        assertIn("סכת דוד", t)
        assertNotIn("חג המצות", t)
        assertNotIn("ראש החדש הזה", t)
        assertNotIn("שמיני עצרת", t)
    }

    @Test
    fun cholHamoedPesach() {
        val t = text("birkat_hamazon", cholHamoedPesach)
        assertIn("חג המצות הזה", t)
        assertIn("יום שכלו טוב", t)
        assertNotIn("חג הסכות", t)
        assertNotIn("סכת דוד", t)
    }

    @Test
    fun zimunOnlyWhenChosen() {
        assertNotIn("רבותי נברך", text("birkat_hamazon", weekday))
        val t = text("birkat_hamazon", weekday, setOf(Fact.ZIMUN))
        assertIn("רבותי נברך", t)
        assertIn("ורבותי נברך שאכלנו משלו", t)
        assertIn("ברוך הוא וברוך שמו", t)
        assertNotIn("אלהינו שאכלנו", t)
        assertNotIn("בעשרה", t)
        assertNotIn("שהשמחה במעונו", t)
    }

    @Test
    fun zimunAsaraAddsElokeinu() {
        assertNotIn("רבותי נברך", text("birkat_hamazon", weekday, setOf(Fact.ZIMUN_ASARA)))
        val t = text("birkat_hamazon", weekday, setOf(Fact.ZIMUN, Fact.ZIMUN_ASARA))
        assertIn("ורבותי נברך אלהינו שאכלנו משלו", t)
        assertIn("ברוך אלהינו שאכלנו משלו ובטובו חיינו", t)
        assertNotIn("בעשרה", t)
    }

    @Test
    fun shabbatChoiceAddsRetzeh() {
        assertNotIn("רצה והחליצנו", text("birkat_hamazon", weekday))
        val t = text("birkat_hamazon", weekday, setOf(Fact.SHABBAT))
        assertIn("רצה והחליצנו", t)
        assertIn("ינחילנו יום שכלו שבת", t)
        val rc = text("birkat_hamazon", roshChodeshChanukah, setOf(Fact.SHABBAT))
        assertTrue(rc.indexOf("רצה והחליצנו") in 0 until rc.indexOf("יעלה ויבא"), "Retzeh before Yaaleh VeYavo")
    }

    @Test
    fun shevaBrachotZimun() {
        assertNotIn("שהשמחה במעונו", text("birkat_hamazon", weekday, setOf(Fact.ZIMUN)))
        val t = text("birkat_hamazon", weekday, setOf(Fact.ZIMUN, Fact.SHEVA_BRACHOT))
        assertIn("דוי הסר", t)
        assertIn("שהשמחה במעונו", t)
        // one zimun only: the Sheva Brachot form replaces the ordinary one
        assertEquals(1, Regex("ברשות מרנן").findAll(t).count())
        assertEquals(1, Regex("רבותי נברך:").findAll(t).count())
    }

    @Test
    fun britMilahHarachaman() {
        val brit = "Birchat HaMazon, Brit Milah:"
        assertTrue(ids("birkat_hamazon", weekday).none { it.startsWith(brit) })
        val list = ids("birkat_hamazon", weekday, setOf(Fact.BRIT_MILAH))
        assertTrue(list.any { it.startsWith(brit) })
        val t = text("birkat_hamazon", weekday, setOf(Fact.BRIT_MILAH))
        assertIn("יברך אבי הילד ואמו", t)
        assertEquals(1, Regex("יזכנו לימות המשיח").findAll(t).count(), "the closing Harachaman once")
        // The Brit Milah section prints עשה שלום again after יראו (¶17); the same siddur's ordinary ending has it once.
        assertEquals(1, Regex("עשה שלום במרומיו").findAll(t).count(), "עשה שלום once, as in the ordinary ending")
        assertEquals(1, Regex("עשה שלום במרומיו").findAll(text("birkat_hamazon", weekday)).count())
        val rc = text("birkat_hamazon", roshChodeshChanukah, setOf(Fact.BRIT_MILAH))
        assertEquals(1, Regex("יחדש עלינו את החדש הזה").findAll(rc).count())
        assertNotIn("יחדש עלינו את השנה הזאת", rc)
    }

    @Test
    fun hostsBlessingByGender() {
        val man = text("birkat_hamazon", weekday)
        assertIn("ואתאשתי ואתזרעי", man)
        assertNotIn("בעלי", man)
        val woman = text("birkat_hamazon", weekday, s = UserSettings(woman = true))
        assertIn("ואתבעלי ואתזרעי", woman)
        assertNotIn("אשתי", woman)
    }

    @Test
    fun psalmBeforeBirkatHamazon() {
        val t = text("birkat_hamazon", weekday)
        assertIn("נהרות בבל", t)
        assertNotIn("שיר המעלות בשוב", t)
        val noTachanun = text("birkat_hamazon", roshChodeshChanukah)
        assertIn("שיר המעלות בשוב", noTachanun)
        assertNotIn("נהרות בבל", noTachanun)
        assertIn("שיר המעלות בשוב", text("birkat_hamazon", weekday, setOf(Fact.SHABBAT)))
    }

    /** The choice "שכחתי רצה / יעלה ויבא" (R17): the forgot-blessings are not hidden behind the notes setting. */
    private val forgot = setOf(Fact.FORGOT_INSERTION)

    @Test
    fun forgotBlessingsOnlyWithTheChoice() {
        assertNotIn("אשר נתן ראשי חדשים", text("birkat_hamazon", roshChodeshChanukah))
        val rc = shown("birkat_hamazon", roshChodeshChanukah, forgot)
        val rcText = text("birkat_hamazon", roshChodeshChanukah, forgot)
        assertIn("אשר נתן ראשי חדשים", rcText)
        assertNotIn("אשר נתן שבתות", rcText)
        assertTrue(rc.any { it is Shown.Section && it.title == "למי ששכח רצה או יעלה ויבא – לפני ברכת הטוב והמטיב" })
        val shabbat = text("birkat_hamazon", weekday, setOf(Fact.SHABBAT) + forgot)
        assertIn("אשר נתן שבתות למנוחה", shabbat)
        assertNotIn("אשר נתן ראשי חדשים", shabbat)
        // Yom Tov forms (65-68) are never shown (§6.5)
        for (d in listOf(cholHamoedSukkot, cholHamoedPesach, roshChodeshChanukah)) {
            val t = text("birkat_hamazon", d, setOf(Fact.SHABBAT) + forgot)
            assertNotIn("ימים טובים", t)
            assertNotIn("יום הזכרון", t)
            // Shabbat with Rosh Chodesh or Chol HaMoed needs a combined form: no single blessing is shown
            assertNotIn("אשר נתן שבתות למנוחה לעמו ישראל באהבה לאות ולברית: ", t)
            assertNotIn("אשר נתן ראשי חדשים", t)
        }
        // a weekday has nothing to forget: no heading either
        assertTrue(shown("birkat_hamazon", weekday, forgot).none { it is Shown.Section && it.title.startsWith("למי ששכח") })
    }

    private fun hasForgotHeading(list: List<Shown>) = list.any { it is Shown.Section && it.title.startsWith("למי ששכח") }

    @Test
    fun forgotOnShabbatRoshChodeshIsOneCombinedBlessingNotTwo() {
        val list = shown("birkat_hamazon", roshChodeshChanukah, setOf(Fact.SHABBAT) + forgot)
        val t = text("birkat_hamazon", roshChodeshChanukah, setOf(Fact.SHABBAT) + forgot)
        assertEquals(1, list.count { it is Shown.Section && it.title.startsWith("למי ששכח") }, "one heading")
        val ids = list.filterIsInstance<Shown.Text>().map { it.id }
        assertTrue("Birchat HaMazon, Birchat HaMazon:63" !in ids && "Birchat HaMazon, Birchat HaMazon:64" !in ids)
        assertTrue("Birchat HaMazon, Birchat HaMazon (Torat Emet):81" in ids)
        assertEquals(1, Regex("אשר נתן שבתות למנוחה לעמו ישראל באהבה לאות ולברית וראשי חדשים לזכרון").findAll(t).count())
        assertIn("מקדש השבת וישראל וראשי חדשים", t)
        assertNotIn("אשר נתן ראשי חדשים", t)
        assertNotIn("הנוסח המשולב אינו במקור", t)
        // not on Shabbat alone, Rosh Chodesh alone, or without the choice
        assertNotIn("וראשי חדשים לזכרון", text("birkat_hamazon", weekday, setOf(Fact.SHABBAT) + forgot))
        assertNotIn("וראשי חדשים לזכרון", text("birkat_hamazon", roshChodeshChanukah, forgot))
        assertNotIn("וראשי חדשים לזכרון", text("birkat_hamazon", roshChodeshChanukah, setOf(Fact.SHABBAT)))
    }

    @Test
    fun forgotOnCholHamoedPointsToAPrintedSiddur() {
        val note = "לחול המועד – הנוסח אינו במקור; יש לברך מסידור מודפס"
        for (choices in listOf(emptySet<Fact>(), setOf(Fact.SHABBAT))) {
            for (d in listOf(cholHamoedSukkot, cholHamoedPesach)) {
                assertTrue(hasForgotHeading(shown("birkat_hamazon", d, choices + forgot)))
                val t = text("birkat_hamazon", d, choices + forgot)
                assertIn(note, t)
                assertNotIn("אשר נתן שבתות", t)
            }
        }
        assertNotIn(note, text("birkat_hamazon", cholHamoedSukkot))
        assertNotIn(note, text("birkat_hamazon", roshChodeshChanukah, forgot))
    }

    @Test
    fun forgotSectionShowsWithNotesOffAndTheChoiceOn() {
        val off = UserSettings(showNotes = false)
        assertTrue(hasForgotHeading(shown("birkat_hamazon", roshChodeshChanukah, forgot, off)))
        assertIn("אשר נתן ראשי חדשים", text("birkat_hamazon", roshChodeshChanukah, forgot, off))
        assertIn("אשר נתן שבתות למנוחה", text("birkat_hamazon", weekday, setOf(Fact.SHABBAT) + forgot, off))
        // notes alone do not show it any more
        val notes = UserSettings(showNotes = true)
        assertFalse(hasForgotHeading(shown("birkat_hamazon", roshChodeshChanukah, s = notes)))
        assertNotIn("וראשי חדשים לזכרון", text("birkat_hamazon", roshChodeshChanukah, setOf(Fact.SHABBAT), notes))
    }

    @Test
    fun forgotChoiceIsInTheCatalog() {
        val bh = content.catalog.first { it.id == "birkat_hamazon" }
        assertTrue(bh.choices.any { it.fact == Fact.FORGOT_INSERTION && it.label == "שכחתי רצה / יעלה ויבא" })
    }

    // ---- F4: seudah shlishit that runs into a Motzaei Shabbat that is Rosh Chodesh (Mishna Berura 188) --------------

    /** A meal benched at night, with the Maariv facts of the date (the night already belongs to it). */
    private fun nightText(date: JewishDate, choices: Set<Fact>, s: UserSettings = UserSettings()) =
        assembler.assemble("birkat_hamazon", calc.facts(date, Service.MAARIV, s) + choices, s).plainText()

    private fun dow(d: JewishDate) = JewishCalendar(d.jewishYear, d.jewishMonth, d.jewishDayOfMonth).dayOfWeek

    @Test
    fun motzaeiShabbatRoshChodeshWithTheShabbatChoiceIsRetzehOnly() {
        // 30 Tishrei 5787 (Sunday 11 Oct 2026) is the first day of Rosh Chodesh Cheshvan; Shabbat 29 Tishrei was not.
        val sunday = JewishDate(5787, TISHREI, 30)
        assertEquals(java.util.Calendar.SUNDAY, dow(sunday))
        assertTrue(Fact.ROSH_CHODESH in calc.facts(sunday, Service.MAARIV, UserSettings()))
        val t = nightText(sunday, setOf(Fact.SHABBAT))
        assertIn("רצה והחליצנו", t)
        assertNotIn("יעלה ויבא", t)
        assertNotIn("ראש החדש הזה", t)
        assertNotIn("יחדש עלינו את החדש הזה", t)
        // the forgot-blessing follows: Shabbat's alone
        val forgot = nightText(sunday, setOf(Fact.SHABBAT, Fact.FORGOT_INSERTION))
        assertIn("אשר נתן שבתות למנוחה", forgot)
        assertNotIn("וראשי חדשים לזכרון", forgot)
        assertNotIn("אשר נתן ראשי חדשים", forgot)
        // without the choice, a meal of that night is a Rosh Chodesh meal
        val rc = nightText(sunday, emptySet())
        assertIn("יעלה ויבא", rc)
        assertIn("ראש החדש הזה", rc)
        assertIn("יחדש עלינו את החדש הזה", rc)
        assertNotIn("רצה והחליצנו", rc)
    }

    @Test
    fun shabbatRoshChodeshByDayHasBoth() {
        // 30 Sivan 5788 is Shabbat and the first day of Rosh Chodesh Tammuz.
        val shabbatRc = JewishDate(5788, SIVAN, 30)
        assertEquals(java.util.Calendar.SATURDAY, dow(shabbatRc))
        val t = text("birkat_hamazon", shabbatRc)
        assertIn("רצה והחליצנו", t)
        assertIn("יעלה ויבא", t)
        assertIn("ראש החדש הזה", t)
        assertIn("יחדש עלינו את החדש הזה", t)
    }

    @Test
    fun motzaeiShabbatOnTheSecondDayOfRoshChodeshKeepsBoth() {
        // 1 Tammuz 5788 (Sunday 25 Jun 2028): the meal began on Shabbat that was itself Rosh Chodesh (30 Sivan), so both
        // applied when it began; Yaaleh VeYavo is not dropped.
        val sunday = JewishDate(5788, TAMMUZ, 1)
        assertEquals(java.util.Calendar.SUNDAY, dow(sunday))
        val t = nightText(sunday, setOf(Fact.SHABBAT))
        assertIn("רצה והחליצנו", t)
        assertIn("יעלה ויבא", t)
        assertIn("ראש החדש הזה", t)
    }

    @Test
    fun meeinShaloshNeverTwoClosings() {
        val foods = listOf(Fact.FOOD_MEZONOT, Fact.FOOD_WINE, Fact.FOOD_FRUIT)
        for (mask in 1 until 8) {
            val chosen = foods.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet()
            for (extra in listOf(emptySet(), setOf(Fact.FRUIT_OF_ISRAEL))) {
                val t = text("meein_shalosh", weekday, chosen + extra)
                assertTrue(Regex("ברוך אתה יהוה על הארץ").findAll(t).count() <= 1, "$chosen$extra: two closings\n$t")
            }
        }
    }

    @Test
    fun meeinShaloshFruitWithAnotherFoodPointsToAPrintedSiddur() {
        val note = "ברכה משולבת עם פירות – הנוסח אינו במקור; יש לברך מסידור מודפס"
        for (other in listOf(setOf(Fact.FOOD_MEZONOT), setOf(Fact.FOOD_WINE), setOf(Fact.FOOD_MEZONOT, Fact.FOOD_WINE))) {
            val t = text("meein_shalosh", weekday, other + Fact.FOOD_FRUIT)
            assertIn(note, t)
            assertNotIn("על העץ ועל פרי העץ", t)
            assertNotIn("ועל הפרות", t)
        }
        assertIn("על הארץ ועל המחיה ועל הכלכלה ועל פרי הגפן", text("meein_shalosh", weekday, setOf(Fact.FOOD_MEZONOT, Fact.FOOD_WINE, Fact.FOOD_FRUIT)))
        assertIn("על הארץ ועל פרי הגפן", text("meein_shalosh", weekday, setOf(Fact.FOOD_WINE, Fact.FOOD_FRUIT)))
        assertNotIn(note, text("meein_shalosh", weekday, setOf(Fact.FOOD_FRUIT)))
        assertNotIn(note, text("meein_shalosh", weekday))
    }

    @Test
    fun israelFruitEnding() {
        val israel = text("meein_shalosh", weekday, setOf(Fact.FOOD_FRUIT, Fact.FRUIT_OF_ISRAEL))
        assertIn("ברוך אתה יהוה על הארץ ועל פרותיה", israel)
        assertNotIn("על הארץ ועל הפרות", israel)
        assertNotIn("בא\"י", israel)
        val abroad = text("meein_shalosh", weekday, setOf(Fact.FOOD_FRUIT))
        assertIn("ברוך אתה יהוה על הארץ ועל הפרות", abroad)
        assertNotIn("פרותיה", abroad)
    }

    @Test
    fun meeinShaloshFoods() {
        val wine = text("meein_shalosh", weekday, setOf(Fact.FOOD_WINE))
        assertIn("על הגפן", wine)
        assertIn("על הארץ ועל פרי הגפן", wine)
        assertNotIn("על המחיה", wine)
        assertNotIn("על העץ", wine)
        val both = text("meein_shalosh", weekday, setOf(Fact.FOOD_MEZONOT, Fact.FOOD_WINE))
        assertIn("על המחיה ועל הכלכלה ועל הגפן ועל פרי הגפן", both)
        assertIn("על הארץ ועל המחיה ועל הכלכלה ועל פרי הגפן", both)
        assertEquals(1, Regex("ברוך אתה יהוה על הארץ").findAll(both).count(), "one closing blessing")
        val mezonot = text("meein_shalosh", weekday, setOf(Fact.FOOD_MEZONOT))
        assertIn("על המחיה", mezonot)
        assertNotIn("הגפן", mezonot)
        val fruit = text("meein_shalosh", weekday, setOf(Fact.FOOD_FRUIT))
        assertIn("על העץ ועל פרי העץ", fruit)
        assertNotIn("פרותיה", fruit)
        // nothing chosen: every form, as printed
        val none = text("meein_shalosh", weekday)
        assertIn("על המחיה", none)
        assertIn("על הגפן", none)
        assertIn("על העץ", none)
    }

    @Test
    fun meeinShaloshRoshChodesh() {
        assertNotIn("ראש החדש הזה", text("meein_shalosh", weekday))
        val rc = text("meein_shalosh", roshChodeshChanukah)
        assertIn("ראש החדש הזה", rc)
        assertNotIn("השבת הזה", rc)
        assertNotIn("הזכרון הזה", rc)
        assertNotIn("ושמחנו ביום חג", rc)
        assertIn("ושמחנו ביום חג", text("meein_shalosh", cholHamoedSukkot))
        assertIn("ורצה והחליצנו ביום השבת הזה", text("meein_shalosh", weekday, setOf(Fact.SHABBAT)))
    }

    private data class Case(val name: String, val id: String, val date: JewishDate, val choices: Set<Fact> = emptySet())

    private val cases = listOf(weekday to "10-cheshvan", roshChodeshChanukah to "30-kislev", cholHamoedSukkot to "17-tishrei")
        .flatMap { (d, n) -> listOf(Case("$n-birkat-hamazon", "birkat_hamazon", d), Case("$n-meein-shalosh", "meein_shalosh", d)) } +
        Case("10-cheshvan-birkat-hamazon-all-choices", "birkat_hamazon", weekday,
            setOf(Fact.ZIMUN, Fact.ZIMUN_ASARA, Fact.SHABBAT, Fact.SHEVA_BRACHOT, Fact.BRIT_MILAH))

    @TestFactory
    fun snapshots(): List<DynamicTest> = cases.map { c ->
        DynamicTest.dynamicTest(c.name) {
            assertSnapshot(dir, c.name, shown(c.id, c.date, c.choices).idLines().joinToString("\n") + "\n")
        }
    }

    /** Writes docs/review/stage4-blessings.md when run with -Preview=blessings. */
    @Test
    fun writeReviewDoc() {
        assumeTrue(System.getProperty("review") == "blessings", "writes the review doc only with -Preview=blessings")
        val fmt = HebrewDateFormatter().apply { isHebrewFormat = true }
        val labels = content.catalog.flatMap { it.choices }.associate { it.fact to it.label }
        val sb = StringBuilder("# בדיקת שלב 4 – ברכת המזון ומעין שלוש\n\n")
        sb.append("לכל תאריך: הפסקאות שמופיעות (מספר הפסקה במקור ותחילת הנוסח). ארוחה ביום (עובדות של שחרית), בארץ ישראל.\n\n")
        sb.append(TO_CHECK)
        for (c in cases) {
            val jc = JewishCalendar(c.date.jewishYear, c.date.jewishMonth, c.date.jewishDayOfMonth)
            val title = content.catalog.first { it.id == c.id }.title
            sb.append("## $title – ${fmt.format(jc)} (${fmt.formatDayOfWeek(jc)})\n")
            sb.append(if (c.choices.isEmpty()) "בלי בחירות\n\n" else "בחירות: ${c.choices.joinToString(", ") { labels[it] ?: it.key }}\n\n")
            for (item in shown(c.id, c.date, c.choices)) when (item) {
                is Shown.Section -> sb.append("- **${item.title}**\n")
                is Shown.Text -> sb.append("  - ${item.id.substringAfterLast(':')}: ${strip(item.text).split(Regex("\\s+")).take(6).joinToString(" ")}…\n")
            }
            sb.append("\n")
        }
        File(root, "docs/review").mkdirs()
        // SpecialTextTest writes its own part after SPECIAL_MARKER; keep it.
        val doc = File(root, "docs/review/stage4-blessings.md")
        val special = doc.takeIf { it.exists() }?.readText()?.substringAfter(SPECIAL_MARKER, "")?.let { SPECIAL_MARKER + it } ?: ""
        doc.writeText(sb.toString() + special)
    }

    private companion object {
        val TO_CHECK = """
            ## לבדוק במיוחד

            - "על נהרות" בימים שאומרים בהם תחנון, "שיר המעלות" בימים בלי תחנון, בשבת ובסעודת ברית או שבע ברכות.
            - זימון בשבע ברכות: "רבותי נברך", "דוי הסר" ו"שהשמחה במעונו" במקום הזימון הרגיל (לא שניהם).
            - זימון בעשרה: "נברך אלהינו שאכלנו" (ה"(בעשרה אלהינו)" שבמקור מוסר כשאין עשרה).
            - "ועל הכל" (סוף ברכת הארץ) תמיד מופיע; "ועל הנסים" רק בחנוכה ובפורים.
            - "הרחמן הוא יברך אותי (ואת אשתי ...)" – לאשה: "ואת בעלי".
            - בסעודת ברית מילה: "הרחמן" של הברית במקום סוף ברכת המזון (פסקאות 51–62 לא מופיעות).
            - לא מופיעים כלל (יום טוב בלבד): יעלה ויבא לשמיני עצרת ולראש השנה, "הרחמן" לראש השנה, ובמעין שלוש – "הזכרון הזה".
            - מעין שלוש: פירות עם מין אחר (יין או מזונות) – במקור אין נוסח משולב: מופיע רק נוסח המזונות/היין, ואחריו הערה "ברכה משולבת עם פירות – הנוסח אינו במקור; יש לברך מסידור מודפס".
            - מעין שלוש, "פירות ארץ ישראל": החתימה "על הארץ ועל פרותיה" (בלי ההערה שבמקור); בלי הבחירה – "על הארץ ועל הפרות".
            - "למי ששכח רצה או יעלה ויבא – לפני ברכת הטוב והמטיב": רק כשנבחר "שכחתי רצה / יעלה ויבא" (בלי קשר להערות), בסוף; בשבת – "אשר נתן שבתות", בראש חודש – "אשר נתן ראשי חדשים"; בשבת ראש חודש – הנוסח המשולב מתורת אמת (פסקאות 80–81 בקובץ, 97–98 בספריא: "בראש חודש שחל בשבת: …אשר נתן שבתות למנוחה… וראשי חדשים לזכרון… מקדש השבת וישראל וראשי חדשים"); בחול המועד – הערה להפנות לסידור מודפס (הנוסח אינו במקור). נוסחי יום טוב (65–68) לא מופיעים.
            - סעודה שלישית שנמשכה למוצאי שבת שהוא ראש חודש (בחירת "שבת" בערבית של יום ראשון): "רצה" בלבד, בלי "יעלה ויבא" ובלי "הרחמן" של ראש חודש (משנה ברורה קפח). אם השבת עצמה הייתה ראש חודש (היום השני חל ביום ראשון) – שניהם.

        """.trimIndent() + "\n\n"
    }
}
