package app.siddur.ui.calendar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.siddur.MainActivity
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test

class CalendarScreenTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun tapDayShowsTimes() {
        rule.onNodeWithText("לוח שנה וזמנים").performScrollTo().performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasText("סוף זמן ק״ש")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("calendar_day_${LocalDate.now()}").performClick()
        rule.onNodeWithText("סוף זמן ק״ש").performScrollTo().assertIsDisplayed()
        val time = Regex("^\\d?\\d:\\d\\d$")
        val texts = rule.onAllNodes(androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.isRoot())).fetchSemanticsNodes()
            .flatMap { it.config.getOrElse(androidx.compose.ui.semantics.SemanticsProperties.Text) { emptyList() } }.map { it.text }
        org.junit.Assert.assertTrue("a time like 05:07 is shown", texts.any { time.matches(it) })
    }
}
