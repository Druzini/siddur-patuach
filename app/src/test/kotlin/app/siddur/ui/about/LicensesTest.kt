package app.siddur.ui.about

import app.siddur.core.settings.PrayerFont
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every bundled library and font names a licence whose full text ships in the app. */
class LicensesTest {
    private val dir = File("src/main/assets/licenses")

    @Test
    fun everyFontIsCredited() =
        assertEquals(PrayerFont.entries.size, components.count { "OFL" in it.license })

    @Test
    fun everyComponentHasItsLicenceText() {
        assertTrue(components.map { it.name }.containsAll(listOf("KosherJava Zmanim", "Frank Ruhl Libre", "David Libre", "Noto Serif Hebrew")))
        components.forEach { assertTrue("${it.name}: ${it.file}", File(dir, it.file).length() > 1000) }
        assertEquals("no unused licence files", dir.list()!!.toSet(), components.map { it.file }.toSet())
    }
}
