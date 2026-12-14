package app.siddur.core.content

import app.siddur.core.day.Fact.*
import app.siddur.core.day.Service
import app.siddur.core.settings.UserSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PrayerAssemblerTest {
    private val json = """
    {"version":1,"sources":[{"title":"V","license":"CC-BY","url":"u"}],
     "prayers":{"shacharit":[
       {"type":"section","title":"עמידה"},
       {"type":"segment","id":"A:1","kind":"heading","text":"אבות","source":"V"},
       {"type":"segment","id":"A:2","kind":"text","text":"זכרנו","source":"V","when":"aseret_yemei_teshuva"},
       {"type":"group","id":"g","alternatives":[
          {"when":"morid_hatal","segments":[{"id":"A:3","kind":"text","text":"טל","source":"V"}]},
          {"when":"mashiv_haruach","segments":[{"id":"A:4","kind":"text","text":"גשם","source":"V"}]}]},
       {"type":"dynamic","id":"sick_name","when":"has_sick_name","text":"רפואה לַחוֹלֶה (פלוני/פלונית) בֶּן/בַּת (פלונית) בְּתוֹךְ"},
       {"type":"dynamic","id":"personal_verse","when":"has_personal_verse"},
       {"type":"section","title":"הלל","when":"hallel"},
       {"type":"segment","id":"H:1","kind":"instruction","text":"הלל","source":"V","when":"hallel"}
     ],"mincha":[],"maariv":[
       {"type":"section","title":"ספירה"},
       {"type":"segment","id":"O:4","kind":"text","text":"ברכה","source":"V"},
       {"type":"dynamic","id":"omer_day","texts":[
         {"id":"O:5","kind":"text","text":"יום אחד","source":"V"},
         {"id":"O:6","kind":"text","text":"שני ימים","source":"V"},
         {"id":"O:7","kind":"text","text":"שלשה ימים","source":"V"}]},
       {"type":"segment","id":"O:8","kind":"text","text":"הרחמן","source":"V"}
     ]},
     "catalog":[
       {"id":"shacharit","title":"שחרית","group":"daily","choices":[]},
       {"id":"birkat_hamazon","title":"ברכת המזון","group":"blessings","choices":[{"fact":"zimun","label":"זימון"}]},
       {"id":"havdala","title":"הבדלה","group":"special","choices":[]}]}
    """.trimIndent()
    private val assembler = PrayerAssembler(SiddurContent.load(json))
    private val s = UserSettings()

    private fun ids(shown: List<Shown>) = shown.map {
        when (it) { is Shown.Section -> "§" + it.title; is Shown.Text -> it.id }
    }

    @Test
    fun droppedWhenFalse() {
        assertEquals(listOf("§עמידה", "A:1"), ids(assembler.assemble(Service.SHACHARIT, emptySet(), s)))
    }

    @Test
    fun groupFirstTrueWins() {
        assertEquals(listOf("§עמידה", "A:1", "A:3"), ids(assembler.assemble(Service.SHACHARIT, setOf(MORID_HATAL, MASHIV_HARUACH), s)))
        assertEquals(listOf("§עמידה", "A:1", "A:4"), ids(assembler.assemble(Service.SHACHARIT, setOf(MASHIV_HARUACH), s)))
    }

    @Test
    fun sectionHiddenWithItsWhen() {
        assertEquals(listOf("§עמידה", "A:1", "§הלל", "H:1"), ids(assembler.assemble(Service.SHACHARIT, setOf(HALLEL), s)))
    }

    @Test
    fun dynamicSickNameFillsTemplate() {
        val shown = assembler.assemble(Service.SHACHARIT, setOf(HAS_SICK_NAME), s.copy(sickName = "משה בן שרה"))
        val t = shown.filterIsInstance<Shown.Text>().single { it.id == "sick_name" }
        assertEquals("רפואה לַחוֹלֶה משה בן שרה בְּתוֹךְ", t.text)
        assertEquals(Kind.TEXT, t.kind)
    }

    @Test
    fun dynamicPersonalVerse() {
        val shown = assembler.assemble(Service.SHACHARIT, setOf(HAS_PERSONAL_VERSE), s.copy(personalVerse = "פסוק"))
        assertEquals("פסוק", shown.filterIsInstance<Shown.Text>().single { it.id == "personal_verse" }.text)
    }

    @Test
    fun assemblesByIdAndServiceAlike() {
        for (service in Service.entries) {
            assertEquals(assembler.assemble(service, setOf(HALLEL), s), assembler.assemble(service.name.lowercase(), setOf(HALLEL), s))
        }
        assertEquals(listOf("§עמידה", "A:1"), ids(assembler.assemble("shacharit", emptySet(), s)))
        assertEquals(emptyList<Shown>(), assembler.assemble("no_such_prayer", emptySet(), s))
    }

    @Test
    fun catalogLoads() {
        val catalog = SiddurContent.load(json).catalog
        assertEquals(listOf("shacharit", "birkat_hamazon", "havdala"), catalog.map { it.id })
        assertEquals(PrayerGroup.BLESSINGS, catalog.single { it.id == "birkat_hamazon" }.group)
        assertEquals(PrayerGroup.SPECIAL, catalog.single { it.id == "havdala" }.group)
        assertEquals(listOf(Choice(ZIMUN, "זימון")), catalog.single { it.id == "birkat_hamazon" }.choices)
        assertEquals("ברכת המזון", catalog.single { it.id == "birkat_hamazon" }.title)
    }

    @Test
    fun omerShowsOnlyTodaysLine() {
        fun maariv(day: Int) = ids(assembler.assemble("maariv", emptySet(), s, omerDay = day))
        assertEquals(listOf("§ספירה", "O:4", "O:6", "O:8"), maariv(2))
        assertEquals(listOf("§ספירה", "O:4", "O:7", "O:8"), maariv(3))
        assertEquals(listOf("§ספירה", "O:4", "O:8"), maariv(0))
        assertEquals(listOf("§ספירה", "O:4", "O:8"), maariv(4))
        assertEquals(listOf("§ספירה", "O:4", "O:8"), ids(assembler.assemble(Service.MAARIV, emptySet(), s)))
        assertEquals(listOf("§ספירה", "O:4", "O:5", "O:8"), ids(assembler.assemble(Service.MAARIV, emptySet(), s, omerDay = 1)))
    }
}
