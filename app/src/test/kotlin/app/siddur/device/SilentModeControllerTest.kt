package app.siddur.device

import app.siddur.core.settings.SilentMode
import app.siddur.device.SilentModeController.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SilentModeControllerTest {
    // Values of NotificationManager.INTERRUPTION_FILTER_*.
    private val ALL = 1; private val PRIORITY = 2; private val NONE = 3; private val ALARMS = 4

    private class FakeDnd(override var hasAccess: Boolean = true, override var filter: Int = 1) : Dnd
    private class FakeStore(override var savedFilter: Int? = null) : PendingRestore

    @Test fun neverDoesNothing() {
        val dnd = FakeDnd(); val c = SilentModeController(dnd, FakeStore())
        assertEquals(Outcome.NOT_NEEDED, c.enter(SilentMode.NEVER)); assertEquals(ALL, dnd.filter)
    }

    @Test fun alwaysSilencesAndLeaveRestoresUsersOwnFilter() {
        val dnd = FakeDnd(filter = PRIORITY); val store = FakeStore(); val c = SilentModeController(dnd, store)
        assertEquals(Outcome.SILENCED, c.enter(SilentMode.ALWAYS))
        assertEquals(ALARMS, dnd.filter); assertEquals(PRIORITY, store.savedFilter)
        c.leave()
        assertEquals(PRIORITY, dnd.filter); assertNull(store.savedFilter)
    }

    @Test fun askReturnsAskUntilAnswered() {
        val c = SilentModeController(FakeDnd(), FakeStore())
        assertEquals(Outcome.ASK, c.enter(SilentMode.ASK))
        assertEquals(Outcome.SILENCED, c.enter(SilentMode.ASK, answer = true))
        c.leave()
        assertEquals(Outcome.NOT_NEEDED, c.enter(SilentMode.ASK, answer = false))
    }

    @Test fun noAccessAsksForIt() {
        val dnd = FakeDnd(hasAccess = false)
        assertEquals(Outcome.NEED_ACCESS, SilentModeController(dnd, FakeStore()).enter(SilentMode.ALWAYS)); assertEquals(ALL, dnd.filter)
    }

    @Test fun restoreAfterKill() {
        val dnd = FakeDnd(filter = ALARMS); val store = FakeStore(savedFilter = ALL)
        SilentModeController(dnd, store).restoreIfPending()
        assertEquals(ALL, dnd.filter); assertNull(store.savedFilter)
    }

    @Test fun alreadySilentIsLeftAlone() {
        val dnd = FakeDnd(filter = NONE); val c = SilentModeController(dnd, FakeStore())
        assertEquals(Outcome.NOT_NEEDED, c.enter(SilentMode.ALWAYS)); c.leave(); assertEquals(NONE, dnd.filter)
    }

    @Test fun leaveTwiceIsHarmless() {
        val dnd = FakeDnd(); val c = SilentModeController(dnd, FakeStore())
        c.enter(SilentMode.ALWAYS); c.leave(); dnd.filter = PRIORITY; c.leave(); assertEquals(PRIORITY, dnd.filter)
    }
}
