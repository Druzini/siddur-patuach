package app.siddur.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.siddur.AppContainer
import app.siddur.MainActivity
import app.siddur.R
import app.siddur.core.reminders.ReminderPlanner
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val ACTION_REMIND = "app.siddur.REMIND"
private const val CHANNEL = "reminders"

enum class AlarmCall { EXACT_WHILE_IDLE, WHILE_IDLE }

/** Both kinds fire in deep sleep (Doze); without exact-alarm permission Android may delay an alarm by up to an hour. */
fun alarmCall(exact: Boolean) = if (exact) AlarmCall.EXACT_WHILE_IDLE else AlarmCall.WHILE_IDLE

class AndroidAlarms(context: Context) : Alarms {
    private val app = context.applicationContext
    private val am = app.getSystemService(AlarmManager::class.java)

    override val canExact: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()

    private fun intent(id: String) = PendingIntent.getBroadcast(app, 0,
        Intent(app, ReminderReceiver::class.java).setAction(ACTION_REMIND).setData(Uri.parse("siddur://reminder/$id")),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    override fun set(id: String, at: Instant, exact: Boolean) {
        val ms = at.toEpochMilli()
        when (alarmCall(exact)) {
            AlarmCall.EXACT_WHILE_IDLE -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intent(id))
            AlarmCall.WHILE_IDLE -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, intent(id))
        }
    }

    override fun cancel(id: String) = am.cancel(intent(id))
}

class PrefsScheduled(context: Context) : ScheduledStore {
    private val prefs = context.applicationContext.getSharedPreferences("reminders", Context.MODE_PRIVATE)
    override var scheduled: Map<String, Long>
        get() = prefs.getString("scheduled", "").orEmpty().split(';').filter { '=' in it }
            .associate { it.substringBefore('=') to it.substringAfter('=').toLong() }
        set(v) { prefs.edit().putString("scheduled", v.entries.joinToString(";") { "${it.key}=${it.value}" }).commit() }
}

object Notifier {
    fun enabled(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun post(context: Context, id: String, text: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "תזכורות", NotificationManager.IMPORTANCE_HIGH))
        if (!enabled(context)) return
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        nm.notify(id.hashCode(), n)
    }
}

/** An alarm went off: show the reminder and set the next one. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.lastPathSegment ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val c = AppContainer.get(context)
                val s = c.settings.settings.first()
                val r = s.reminders.firstOrNull { it.id == id }
                if (r != null && r.enabled) {
                    val at = c.scheduled.scheduled[id]?.let(Instant::ofEpochMilli) ?: Instant.now()
                    Notifier.post(context, id, ReminderPlanner.text(r, at, s))
                }
                c.reminderSync.sync(s, Instant.now().plusSeconds(1))
            } finally { pending.finish() }
        }
    }
}

/** After a restart, an update, a clock or time-zone change, or a change in exact-alarm permission: set every alarm again. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val c = AppContainer.get(context)
                c.reminderSync.sync(c.settings.settings.first(), Instant.now())
            } finally { pending.finish() }
        }
    }
}
