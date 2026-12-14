package app.siddur.ui.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import app.siddur.AppContainer
import app.siddur.MainActivity
import app.siddur.core.content.SiddurContent
import org.junit.Rule
import org.junit.Test

class HomeBlessingsTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val container = AppContainer.get(InstrumentationRegistry.getInstrumentation().targetContext)

    /** "רבותי נברך" exactly as stored (with niqqud). */
    private val zimunWords: String = container.content.prayers.getValue("birkat_hamazon")
        .filterIsInstance<SiddurContent.Group>().single { it.id == "bh_zimun" }.alternatives.last().second.first().text

    @Test
    fun openBirkatHamazonAndChooseZimun() {
        rule.onNodeWithText("ברכת המזון").performScrollTo().performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasText("אפשרויות")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("אפשרויות").performClick()
        rule.onNodeWithText("זימון (שלושה)").performClick()
        // The menu stays open after a choice; the prayer list behind it is still scrollable by test action.
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(zimunWords, substring = true))
        rule.onNode(hasText(zimunWords, substring = true)).assertIsDisplayed()
    }

    @Test
    fun moreBlessingsOpens() {
        rule.onNodeWithText("ברכות נוספות").performScrollTo().performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasText("תפילת הדרך לטסים באוירון")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("תפילת הדרך לטסים באוירון").performScrollTo().assertIsDisplayed()
    }
}
