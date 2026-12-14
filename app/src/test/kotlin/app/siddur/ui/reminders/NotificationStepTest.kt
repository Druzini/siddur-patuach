package app.siddur.ui.reminders

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationStepTest {
    @Test fun asksWhenTheSystemWillStillShowTheQuestion() {
        assertEquals(NotificationStep.ASK, notificationStep(sdk = 34, askedBefore = false, rationale = false))
        assertEquals(NotificationStep.ASK, notificationStep(sdk = 34, askedBefore = true, rationale = true))
    }

    @Test fun opensSettingsAfterAPermanentRefusalOrOnOldAndroid() {
        // Asked before and no rationale: Android will not show the question again.
        assertEquals(NotificationStep.OPEN_SETTINGS, notificationStep(sdk = 34, askedBefore = true, rationale = false))
        assertEquals(NotificationStep.OPEN_SETTINGS, notificationStep(sdk = 30, askedBefore = false, rationale = false))
    }
}
