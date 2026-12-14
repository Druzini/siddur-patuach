package app.siddur.reminders

import app.siddur.core.place.Place
import app.siddur.core.reminders.Kind
import app.siddur.core.reminders.Reminder
import app.siddur.core.reminders.ReminderPlanner
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSyncTest {
    private class FakeAlarms(override var canExact: Boolean = true) : Alarms {
        val set = mutableMapOf<String, Pair<Instant, Boolean>>()
        val cancelled = mutableListOf<String>()
        override fun set(id: String, at: Instant, exact: Boolean) { set[id] = at to exact }
        override fun cancel(id: String) { cancelled += id; set.remove(id) }
    }
    private class FakeScheduled : ScheduledStore { override var scheduled: Map<String, Long> = emptyMap() }

    private val now = ZonedDateTime.of(2027, 3, 15, 6, 0, 0, 0, ZoneId.of("Asia/Jerusalem")).toInstant()
    private val shma = Reminder("shma", Kind.ZMAN, Zman.SHMA, minutesBefore = 10)
    private val sunset = Reminder("sunset", Kind.ZMAN, Zman.SUNSET)

    @Test fun setsNextForEachEnabled() {
        val alarms = FakeAlarms(); val store = FakeScheduled()
        val s = UserSettings(reminders = listOf(shma, sunset))
        ReminderSync(alarms, store).sync(s, now)
        assertEquals(ReminderPlanner.next(shma, now, s), alarms.set["shma"]!!.first)
        assertEquals(ReminderPlanner.next(sunset, now, s), alarms.set["sunset"]!!.first)
        assertEquals(setOf("shma", "sunset"), store.scheduled.keys)
        assertTrue(alarms.set.values.all { it.second })
    }

    @Test fun cancelsDisabledAndRemoved() {
        val alarms = FakeAlarms(); val store = FakeScheduled(); val sync = ReminderSync(alarms, store)
        sync.sync(UserSettings(reminders = listOf(shma, sunset)), now)
        sync.sync(UserSettings(reminders = listOf(shma.copy(enabled = false))), now)
        assertTrue(alarms.cancelled.containsAll(listOf("shma", "sunset")))
        assertTrue(alarms.set.isEmpty())
        assertTrue(store.scheduled.isEmpty())
    }

    @Test fun inexactWhenExactNotAllowed() {
        val alarms = FakeAlarms(canExact = false)
        ReminderSync(alarms, FakeScheduled()).sync(UserSettings(reminders = listOf(shma)), now)
        assertFalse(alarms.set["shma"]!!.second)
    }

    @Test fun changeOfPlaceMovesTheAlarm() {
        val alarms = FakeAlarms(); val sync = ReminderSync(alarms, FakeScheduled())
        sync.sync(UserSettings(reminders = listOf(sunset)), now)
        val jerusalem = alarms.set["sunset"]!!.first
        sync.sync(UserSettings(reminders = listOf(sunset), place = Place("חיפה", 32.8156, 34.9892, 40.0, "Asia/Jerusalem", true)), now)
        assertNotEquals(jerusalem, alarms.set["sunset"]!!.first)
    }

    @Test fun firedTimeIsRemembered() {
        val store = FakeScheduled()
        ReminderSync(FakeAlarms(), store).sync(UserSettings(reminders = listOf(shma)), now)
        assertEquals(ReminderPlanner.next(shma, now, UserSettings(reminders = listOf(shma)))!!.toEpochMilli(), store.scheduled["shma"])
    }
}
