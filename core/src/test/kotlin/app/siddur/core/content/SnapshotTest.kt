package app.siddur.core.content

import app.siddur.core.day.DayFactsCalculator
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.hebrewcalendar.JewishDate.*
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.fail

/** Approved lists of shown paragraph ids per date and prayer. A new or changed list must be reviewed against a printed siddur. */
class SnapshotTest {
    private val root = File(System.getProperty("repoRoot"))
    private val content = SiddurContent.load(File(root, "app/src/main/assets/siddur_sefard.json").readText())
    private val assembler = PrayerAssembler(content)
    private val calc = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT)
    private val dir = File(root, "core/src/test/resources/snapshots")

    private data class Case(val name: String, val month: Int, val day: Int, val inIsrael: Boolean = true)

    private val cases = listOf(
        Case("03-tishrei-tzom-gedalia", TISHREI, 3),
        Case("10-cheshvan-ordinary", CHESHVAN, 10),
        Case("10-cheshvan-ordinary-diaspora", CHESHVAN, 10, inIsrael = false),
        // A Friday (20 Nov 2026): Friday Mincha. The plan's 13 Kislev 5787 is a Monday; 10 Kislev is the nearest Friday.
        Case("10-kislev-friday", KISLEV, 10),
        Case("30-kislev-rosh-chodesh-chanukah", KISLEV, 30),
        Case("10-tevet-fast", TEVES, 10),
        Case("14-adar1-purim-katan", ADAR, 14),
        Case("14-adar2-purim", ADAR_II, 14),
        Case("18-nisan-chol-hamoed", NISSAN, 18),
        Case("18-nisan-chol-hamoed-diaspora", NISSAN, 18, inIsrael = false),
        Case("17-tishrei-chol-hamoed-sukkot", TISHREI, 17),
        Case("17-tishrei-chol-hamoed-sukkot-diaspora", TISHREI, 17, inIsrael = false),
        Case("21-tishrei-hoshana-rabba", TISHREI, 21),
        Case("14-iyar-pesach-sheni", IYAR, 14),
        Case("18-iyar-lag-baomer", IYAR, 18),
        Case("09-av-tisha-bav", AV, 9),
    )

    private fun shown(c: Case, service: Service): List<Shown> {
        val s = UserSettings(inIsrael = c.inIsrael)
        val date = JewishDate(5787, c.month, c.day)
        val omerDay = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).dayOfOmer
        return assembler.assemble(service, calc.facts(date, service, s), s, omerDay)
    }

    private fun idsOf(list: List<Shown>) = list.map { if (it is Shown.Section) "§ ${it.title}" else (it as Shown.Text).id }

    @TestFactory
    fun snapshots(): List<DynamicTest> = cases.flatMap { c ->
        Service.entries.map { service ->
            DynamicTest.dynamicTest("${c.name}/${service.name.lowercase()}") {
                val actual = idsOf(shown(c, service)).joinToString("\n") + "\n"
                val file = File(dir, "${c.name}-${service.name.lowercase()}.txt")
                if (!file.exists()) {
                    dir.mkdirs(); file.writeText(actual)
                    fail("new snapshot ${file.name} written; review it and run again")
                }
                assertEquals(file.readText(), actual, "snapshot ${file.name} changed; review the change, delete the file to accept")
            }
        }
    }

    @Test
    fun sickNameIsFilledInRealText() {
        val s = UserSettings(sickName = "משה בן שרה")
        val list = assembler.assemble(Service.SHACHARIT, calc.facts(JewishDate(5787, CHESHVAN, 10), Service.SHACHARIT, s), s)
        val t = list.filterIsInstance<Shown.Text>().single { it.id == "sick_name" }
        assertTrue("משה בן שרה" in t.text && "פלוני" !in t.text, t.text)
    }

    private fun ids(month: Int, day: Int, service: Service, inIsrael: Boolean = true) = idsOf(shown(Case("x", month, day, inIsrael), service))

    @Test
    fun roshChodeshHasOneTorahTakeoutAndNoClosingPrayersInMusaf() {
        val list = ids(KISLEV, 30, Service.SHACHARIT)
        assertTrue(list.none { it.startsWith("Weekday Shacharit, Torah Reading:") }, "weekday takeout on Rosh Chodesh")
        assertTrue("Rosh Chodesh, Torah Reading:3" in list)
        assertTrue(list.none { it.startsWith("Rosh Chodesh, Mussaf:") && it.substringAfter(":").toInt() > 44 }, "closing prayers inside Musaf")
        assertTrue("Weekday Shacharit, Ashrei:21" !in list, "Titkabal before Musaf")
    }

    @Test
    fun returnOfTorahComesBeforeAshrei() {
        val list = ids(TEVES, 10, Service.SHACHARIT)
        assertTrue(list.indexOf("Weekday Shacharit, Ashrei:24") in 0 until list.indexOf("Weekday Shacharit, Ashrei:1"))
    }

    @Test
    fun torahReadingTachanunPartsOnlyOnTachanunDays() {
        assertTrue("Weekday Shacharit, Torah Reading:2" !in ids(ADAR_II, 14, Service.SHACHARIT))
        assertTrue("Weekday Shacharit, Torah Reading:36" !in ids(ADAR_II, 14, Service.SHACHARIT))
        assertTrue("Weekday Shacharit, Torah Reading:36" in ids(TISHREI, 3, Service.SHACHARIT))
    }

    @Test
    fun baruchHashemLeolamOnlyOutsideIsrael() {
        assertTrue("Weekday Maariv, The Shema:28" !in ids(CHESHVAN, 10, Service.MAARIV))
        assertTrue("Weekday Maariv, The Shema:28" in ids(CHESHVAN, 10, Service.MAARIV, inIsrael = false))
    }

    @Test
    fun noTefillinOnCholHamoed() {
        assertTrue(ids(NISSAN, 18, Service.SHACHARIT).none { it.startsWith("Upon Arising, Tefilin:") })
        assertTrue("Weekday Shacharit, Ashrei:21" !in ids(NISSAN, 18, Service.SHACHARIT), "Titkabal before Musaf on Chol HaMoed")
    }

    @Test
    fun attaChonantanuOnMotzaeiYomTov() {
        assertTrue("Weekday Maariv, Amidah:28" in ids(TISHREI, 23, Service.MAARIV))
    }

    @Test
    fun cholHamoedHasReadingAndMusaf() {
        val list = ids(NISSAN, 18, Service.SHACHARIT)
        assertTrue("Torah Readings, Torah Reading for Chol Hamoed Pesach:11" in list, "day's reading (קדש)")
        assertTrue("Torah Readings, Torah Reading for Chol Hamoed Pesach:17" !in list)
        assertTrue("Holidays, Yom Tov Musaf Amidah:43" in list, "Musaf of Chol HaMoed Pesach")
        assertTrue("Holidays, Yom Tov Musaf Amidah:48" !in list)
        assertTrue(list.none { it.startsWith("Rosh Chodesh, Mussaf:") })
        assertTrue(list.indexOf("Rosh Chodesh, Torah Reading:3") < list.indexOf("Torah Readings, Torah Reading for Chol Hamoed Pesach:11"))
    }

    @Test
    fun sukkotReadingDiffersByLocation() {
        val il = ids(TISHREI, 17, Service.SHACHARIT)
        val chul = ids(TISHREI, 17, Service.SHACHARIT, inIsrael = false)
        assertTrue(il.none { it.startsWith("Weekday Shacharit, Torah Reading:") }, "Monday reading on Chol HaMoed")
        val r = "Torah Readings, Torah Reading for Chol Hamoed Sukkot:"
        assertEquals(listOf(r + 4), il.filter { it.startsWith(r) && it != r + 1 && it != r + 2 })
        assertEquals(listOf(r + 3, r + 4, r + 5), chul.filter { it.startsWith(r) && it != r + 1 && it != r + 2 })
        assertTrue("Holidays, Yom Tov Musaf Amidah:52" in il && "Holidays, Yom Tov Musaf Amidah:48" !in il)
        assertTrue("Holidays, Yom Tov Musaf Amidah:48" in chul && "Holidays, Yom Tov Musaf Amidah:52" in chul)
    }

    @Test
    fun hoshanotOnlyOnSukkot() {
        assertTrue(ids(NISSAN, 18, Service.SHACHARIT).none { it.startsWith("Sukkot,") })
        val list = ids(TISHREI, 17, Service.SHACHARIT)
        assertTrue("Sukkot, First Day & Chol HaMoed:28" in list, "אערוך שועי on day 3")
        assertTrue("Sukkot, First Day & Chol HaMoed:13" !in list)
        assertTrue(list.indexOf("Sukkot, First Day & Chol HaMoed:28") < list.indexOf("Rosh Chodesh, Torah Reading:3"))
        assertTrue(ids(TISHREI, 21, Service.SHACHARIT).any { it.startsWith("Sukkot, Hoshana Rabba:") })
    }

    @Test
    fun cholHamoedMusafHasTheSentenceAfterTheFestivalName() {
        val list = ids(NISSAN, 18, Service.SHACHARIT)
        assertTrue(list.indexOf("Holidays, Yom Tov Musaf Amidah:27b") == list.indexOf("Holidays, Yom Tov Musaf Amidah:24") + 1)
    }

    @Test
    fun shabbatCholHamoedShowsNoWeekdayCholHamoedParts() {
        val list = ids(NISSAN, 17, Service.SHACHARIT)
        assertTrue(list.none { it.startsWith("Holidays,") || it.startsWith("Sukkot,") || it.startsWith("Rosh Chodesh, Torah Reading:") }, list.toString())
    }

    @Test
    fun kaddishAfterHoshanot() {
        val list = ids(TISHREI, 17, Service.SHACHARIT)
        assertTrue(list.indexOf("Rosh Chodesh, Hallel:29") > list.indexOf("Sukkot, First Day & Chol HaMoed:31"))
    }

    /** Writes docs/review/stage1-snapshots.md when run with -Preview=true. */
    @Test
    fun writeReviewDoc() {
        if (System.getProperty("review") != "true") return
        val conditional = content.prayers.values.flatten().flatMap { item ->
            when (item) {
                is SiddurContent.Segment -> if (item.condition != null) listOf(item.id) else emptyList()
                is SiddurContent.Group -> item.alternatives.flatMap { a -> a.second.map { it.id } }
                is SiddurContent.Dynamic -> listOf(item.id)
                else -> emptyList()
            }
        }.toSet()
        val fmt = HebrewDateFormatter().apply { isHebrewFormat = true }
        val sb = StringBuilder("# בדיקת שלב 1 – מה מופיע בכל תאריך\n\n")
        sb.append("לכל תאריך ותפילה: הכותרות של הקטעים שמופיעים, ומתחת לכל אחת – רק הפסקאות **התלויות ביום** שמופיעות (עם תחילת הנוסח). פסקאות קבועות לא מופיעות ברשימה.\n\n")
        sb.append(CUSTOMS_REVIEW)
        for (c in cases) {
            val jc = JewishCalendar(5787, c.month, c.day).apply { inIsrael = c.inIsrael }
            sb.append("## ${fmt.format(jc)} – ${fmt.formatDayOfWeek(jc)}${if (c.inIsrael) "" else " (חו\"ל)"}  \n`${c.name}`\n\n")
            for (service in Service.entries) {
                sb.append("### ${mapOf(Service.SHACHARIT to "שחרית", Service.MINCHA to "מנחה", Service.MAARIV to "ערבית")[service]}\n\n")
                for (item in shown(c, service)) when (item) {
                    is Shown.Section -> sb.append("- **${item.title}**\n")
                    is Shown.Text -> if (item.id in conditional) sb.append("  - ${item.text.split(Regex("\\s+")).take(6).joinToString(" ")}…\n")
                }
                sb.append("\n")
            }
        }
        File(root, "docs/review").mkdirs()
        File(root, "docs/review/stage1-snapshots.md").writeText(sb.toString())
    }

    private companion object {
        val CUSTOMS_REVIEW = """
            ## מנהגים לאישור (ברירת מחדל מוצעת לנוסח ספרד)

            | מנהג | מוצע |
            |---|---|
            | תחנון מאחרי יוה"כ עד סוף תשרי | לא אומרים |
            | תחנון בשבוע שאחרי שבועות (עד י"ב סיון) | לא אומרים |
            | תחנון בפסח שני (י"ד אייר) | לא אומרים |
            | תחנון במנחה של ערב ל"ג בעומר | לא אומרים |
            | תחנון בשבעת ימי המילואים (כ"ג–כ"ט אדר) | לא אומרים |
            | תחנון בשבוע של "הוד שבהוד" (י"ד–כ' אייר) | אומרים |
            | תחנון בשבוע של פורים | אומרים |
            | תחנון ביום שישי בשחרית | אומרים |
            | תחנון ביום ראשון | אומרים |
            | תחנון במנחה כל השנה | אומרים |
            | הלל ביום העצמאות / יום ירושלים | לא אומרים |
            | מזמור לתודה | לא אומרים בחוה"מ פסח, ערב פסח וערב יוה"כ |
            | אבינו מלכנו | בעשרת ימי תשובה ובתעניות (לא בט' באב), רק בימים שאומרים תחנון |
            | לדוד ה' אורי | מא' אלול עד הושענא רבה |
            | מוסף ראש חודש | אחרי אשרי ובא לציון, לפני שיר של יום – **לבדוק** |

            ## דברים שעוד לא מפוצלים בשלב 1 (מופיע הכול)
            - ברכות השחר – נוסח לאשה (שעשני כרצונו) נמצא בתוך אותה פסקה.
            - ספירת העומר – כל 49 הימים מוצגים; בחירת היום בשלב 4.
            - אבינו מלכנו – השורות של עשי"ת ושל תענית מוצגות יחד עם ההוראות.
            - קדישים במצב יחיד – מוסתרים רק בעמידה, אשרי, מנחה וערבית.
            - "ועננו" (עצירת גשמים) – הטקסט לא קיים במקור.
            - תשעה באב בשחרית – טלית ותפילין מוצגים, ואין קריאת תורה ייחודית לט' באב.

        """.trimIndent() + "\n\n"
    }
}
