package app.siddur.device

import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.siddur.MainActivity
import app.siddur.core.settings.ReadingSettings
import app.siddur.core.settings.SilentMode
import app.siddur.ui.prayer.PrayerSession
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test

/** Runs on a phone where the siddur has no Do Not Disturb access yet: "always" must ask for it. */
class PrayerSessionDeviceTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun noAccess() = assumeFalse(AndroidDnd(rule.activity).hasAccess)

    @Test fun alwaysAsksForAccess() {
        noAccess()
        rule.runOnUiThread { rule.activity.setContent { PrayerSession(ReadingSettings(silentMode = SilentMode.ALWAYS)) } }
        rule.onNodeWithText("צריך הרשאה").assertIsDisplayed()
    }

    @Test fun openingAPrayerFromHomeAsksForAccess() {
        noAccess()
        val settings = app.siddur.AppContainer.get(rule.activity).settings
        kotlinx.coroutines.runBlocking { settings.update { it.copy(reading = it.reading.copy(silentMode = SilentMode.ALWAYS)) } }
        // The home specials block (Chanukah, Omer, Kiddush Levanah) can push the buttons down: scroll first.
        rule.onNodeWithText("שחרית", substring = true).performScrollTo().performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("צריך הרשאה").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun alwaysArrivingLateAsksForAccess() {
        noAccess()
        var reading by mutableStateOf(ReadingSettings())
        rule.runOnUiThread { rule.activity.setContent { PrayerSession(reading) } }
        rule.waitForIdle()
        reading = ReadingSettings(silentMode = SilentMode.ALWAYS)
        rule.onNodeWithText("צריך הרשאה").assertIsDisplayed()
    }
}
