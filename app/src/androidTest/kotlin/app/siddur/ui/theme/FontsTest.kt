package app.siddur.ui.theme

import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import app.siddur.core.settings.PrayerFont
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FontsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun everyFontLoads() {
        rule.setContent {
            androidx.compose.foundation.layout.Column {
                PrayerFont.entries.forEach { Text("בָּרוּךְ אַתָּה", Modifier.testTag(it.name), fontFamily = it.family()) }
            }
        }
        PrayerFont.entries.forEach {
            val node = rule.onNodeWithTag(it.name).assertIsDisplayed().fetchSemanticsNode()
            assertTrue(node.size.width > 0)
        }
    }
}
