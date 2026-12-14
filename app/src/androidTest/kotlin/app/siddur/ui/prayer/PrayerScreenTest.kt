package app.siddur.ui.prayer

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import app.siddur.AppContainer
import app.siddur.core.content.SiddurContent
import app.siddur.core.day.DayFactsCalculator
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.UserSettings
import app.siddur.ui.theme.SiddurTheme
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import app.siddur.core.content.Shown
import app.siddur.core.settings.NightMode
import app.siddur.core.settings.ReadingSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.doubleClick
import org.junit.Rule
import org.junit.Test

class PrayerScreenTest {
    @get:Rule val rule = createComposeRule()

    private val container = AppContainer.get(InstrumentationRegistry.getInstrumentation().targetContext)

    /** The opening words of Yaaleh V'Yavo exactly as stored in the asset. */
    private val yaalehWords: String = container.content.prayers.getValue("shacharit")
        .filterIsInstance<SiddurContent.Segment>().single { it.id == "Weekday Shacharit, Amidah:85" }
        .text.split(" ").drop(4).take(2).joinToString(" ")

    private fun show(month: Int, day: Int) {
        val s = UserSettings()
        val facts = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT).facts(JewishDate(5787, month, day), Service.SHACHARIT, s)
        val shown = container.assembler.assemble(Service.SHACHARIT, facts, s)
        rule.setContent { SiddurTheme(NightMode.SYSTEM) { PrayerText(shown, ReadingSettings()) } }
    }

    @Test
    fun prayerScreen_showsYaalehVeyavoOnRoshChodesh() {
        show(JewishDate.KISLEV, 30)
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(yaalehWords, substring = true))
        assertEquals(1, rule.onAllNodesWithText(yaalehWords, substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun prayerScreen_noYaalehVeyavoOnOrdinaryDay() {
        show(JewishDate.CHESHVAN, 10)
        val found = runCatching {
            rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(yaalehWords, substring = true))
        }.isSuccess
        assertEquals(false, found)
    }

    private fun shownFor(month: Int, day: Int): List<Shown> {
        val s = UserSettings()
        val facts = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT).facts(JewishDate(5787, month, day), Service.SHACHARIT, s)
        return container.assembler.assemble(Service.SHACHARIT, facts, s)
    }

    @Test
    fun headingsHiddenButJumpStillWorks() {
        val shown = shownFor(JewishDate.KISLEV, 30)
        val i = shown.indexOfFirst { it is Shown.Text && it.id.startsWith("Rosh Chodesh, Hallel:") } - 1
        val firstWords = (shown[i + 1] as Shown.Text).text.split(" ").take(2).joinToString(" ")
        val state = LazyListState()
        rule.setContent { SiddurTheme(NightMode.SYSTEM) { PrayerText(shown, ReadingSettings(showHeadings = false), state) } }
        assertEquals(0, rule.onAllNodesWithText((shown[i] as Shown.Section).title).fetchSemanticsNodes().size)
        rule.runOnIdle { runBlocking { state.scrollToItem(i) } }
        rule.onNodeWithText(firstWords, substring = true).assertIsDisplayed()
    }

    @Test
    fun pinchZoomChangesAndClampsScale() {
        var last = 1f
        rule.setContent { SiddurTheme(NightMode.SYSTEM) { PrayerText(shownFor(JewishDate.CHESHVAN, 10), ReadingSettings(), onScale = { last = it }) } }
        rule.onNodeWithTag(PRAYER_LIST).performTouchInput {
            pinch(center - Offset(20f, 0f), center - Offset(400f, 0f), center + Offset(20f, 0f), center + Offset(400f, 0f))
        }
        rule.waitForIdle()
        assertEquals(2.5f, last)
    }
}

class AutoScrollDeviceTest {
    @get:Rule val rule = createComposeRule()
    private val container = AppContainer.get(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun doubleTapStartsAndStopsScroll() {
        val s = UserSettings()
        val facts = DayFactsCalculator(CustomsProfile.SEFARD_DEFAULT).facts(JewishDate(5787, JewishDate.CHESHVAN, 10), Service.SHACHARIT, s)
        val shown = container.assembler.assemble(Service.SHACHARIT, facts, s)
        val state = LazyListState()
        val scroller = AutoScroller(10)
        rule.setContent { SiddurTheme(NightMode.SYSTEM) { AutoScrollingPrayer(shown, ReadingSettings(), state, scroller) } }
        // By hand: on auto-advance, "idle" comes only when the scroll has run to the very end of the prayer.
        rule.mainClock.autoAdvance = false
        fun position() = state.firstVisibleItemIndex * 100_000 + state.firstVisibleItemScrollOffset
        fun doubleTap() { rule.onNodeWithTag(PRAYER_LIST).performTouchInput { doubleClick() }; rule.mainClock.advanceTimeBy(500) }

        doubleTap()
        assertTrue("running", scroller.running.value)
        rule.mainClock.advanceTimeBy(2_000)
        assertTrue("did not scroll", position() > 0)
        assertTrue("still mid-text", state.canScrollForward)
        doubleTap()
        assertEquals(false, scroller.running.value)
        val stoppedAt = position()
        rule.mainClock.advanceTimeBy(1_000)
        assertEquals(stoppedAt, position())
    }
}
