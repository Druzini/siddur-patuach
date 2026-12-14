package app.siddur.reminders

import app.siddur.core.reminders.ReminderPlanner
import app.siddur.core.settings.UserSettings
import java.time.Instant

/** The phone's alarm clock for reminders (AlarmManager, or a fake in tests). */
interface Alarms {
    val canExact: Boolean
    fun set(id: String, at: Instant, exact: Boolean)
    fun cancel(id: String)
}

/** Which reminders have an alarm set, and for when (epoch millis): survives the app being closed. */
interface ScheduledStore { var scheduled: Map<String, Long> }

/** Keeps exactly one alarm per enabled reminder, at its next time; cancels the rest. */
class ReminderSync(private val alarms: Alarms, private val store: ScheduledStore) {
    fun sync(s: UserSettings, now: Instant) {
        val next = s.reminders.mapNotNull { r -> ReminderPlanner.next(r, now, s)?.let { r.id to it } }.toMap()
        (store.scheduled.keys + s.reminders.map { it.id } - next.keys).forEach(alarms::cancel)
        next.forEach { (id, at) -> alarms.set(id, at, alarms.canExact) }
        store.scheduled = next.mapValues { it.value.toEpochMilli() }
    }
}
