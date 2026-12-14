package app.siddur.device

import app.siddur.core.settings.SilentMode
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerSilenceTest {
    private val ALL = 1; private val PRIORITY = 2; private val ALARMS = 4
    private class FakeDnd(override var hasAccess: Boolean = true, override var filter: Int = 1) : Dnd
    private class FakeStore(override var savedFilter: Int? = null) : PendingRestore

    @Test fun settingsArrivingAfterStartStillSilence() {
        val dnd = FakeDnd(); val p = PrayerSilence(SilentModeController(dnd, FakeStore()))
        p.onStart(SilentMode.NEVER, null)          // defaults, before DataStore answers
        p.onModeChanged(SilentMode.ALWAYS, null)   // the saved setting arrives
        assertEquals(ALARMS, dnd.filter)
    }

    @Test fun modeChangedBeforeStartWaitsForStart() {
        val dnd = FakeDnd(); val p = PrayerSilence(SilentModeController(dnd, FakeStore()))
        p.onModeChanged(SilentMode.ALWAYS, null)
        assertEquals(ALL, dnd.filter)
    }

    @Test fun screenOffKeepsSilenceHomeGivesItBack() {
        val dnd = FakeDnd(filter = PRIORITY); val p = PrayerSilence(SilentModeController(dnd, FakeStore()))
        p.onStart(SilentMode.ALWAYS, null)
        p.onStop(screenOn = false)
        assertEquals(ALARMS, dnd.filter)
        p.onStart(SilentMode.ALWAYS, null)
        p.onStop(screenOn = true)
        assertEquals(PRIORITY, dnd.filter)
    }

    @Test fun leavingThePrayerGivesItBack() {
        val dnd = FakeDnd(filter = PRIORITY); val p = PrayerSilence(SilentModeController(dnd, FakeStore()))
        p.onStart(SilentMode.ALWAYS, null); p.onStop(screenOn = false); p.onLeave()
        assertEquals(PRIORITY, dnd.filter)
    }
}
