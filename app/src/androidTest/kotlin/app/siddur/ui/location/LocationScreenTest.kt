package app.siddur.ui.location

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.siddur.AppContainer
import app.siddur.MainActivity
import app.siddur.core.place.Place
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test

class LocationScreenTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @After fun backToJerusalem() = runBlocking {
        AppContainer.get(rule.activity).settings.update { it.copy(place = Place.JERUSALEM, inIsrael = true) }
    }

    @Test fun searchAndChooseCity() {
        // Home: the specials block can push the buttons down, so scroll before clicking.
        rule.onNodeWithText("מיקום:", substring = true).performScrollTo().performClick()
        rule.onNodeWithTag(LOCATION_SEARCH).performTextInput("חיפה")
        rule.waitUntil(5000) { rule.onAllNodesWithText("חיפה").fetchSemanticsNodes().size >= 2 } // field + result
        rule.onAllNodesWithText("חיפה")[1].performClick()
        rule.waitUntil(5000) { rule.onAllNodes(hasText("מיקום: חיפה")).fetchSemanticsNodes().isNotEmpty() }
    }
}
