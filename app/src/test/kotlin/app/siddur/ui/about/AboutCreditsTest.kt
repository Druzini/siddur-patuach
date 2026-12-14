package app.siddur.ui.about

import app.siddur.core.content.SiddurContent
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The About screen names each text source once; Tikkun Chatzot's source is named in Hebrew, with its licence and link. */
class AboutCreditsTest {
    private val sources = SiddurContent.load(File("src/main/assets/siddur_sefard.json").readText()).sources

    @Test
    fun everySourceOnceAndTikkunChatzotInHebrew() {
        val lines = sourceCredits(sources)
        assertEquals(sources.size, lines.size)
        val all = lines.joinToString("\n") { "${it.first}\n${it.second}" }
        assertEquals(1, Regex("תיקון חצות").findAll(all).count())
        assertEquals(1, Regex("Shaliehsaboo").findAll(all).count())
        val chatzot = lines.single { "תיקון חצות" in it.first }
        assertTrue(chatzot.first, "סידור עדות המזרח" in chatzot.first && "CC0" in chatzot.first)
        assertTrue(chatzot.second, "https://www.sefaria.org/Siddur_Edot_HaMizrach" in chatzot.second)
        // nothing else is lost: every source keeps its licence and link
        sources.forEach { s -> assertTrue(lines.any { s.license in it.first && s.url in it.second }) }
    }
}
