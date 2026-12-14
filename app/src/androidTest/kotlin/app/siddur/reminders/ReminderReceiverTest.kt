package app.siddur.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import app.siddur.AppContainer
import app.siddur.core.reminders.Kind
import app.siddur.core.reminders.Reminder
import app.siddur.core.zmanim.Zman
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderReceiverTest {
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val c = AppContainer.get(ctx)
    private val nm = ctx.getSystemService(NotificationManager::class.java)

    @After fun clean() = runBlocking {
        c.settings.update { it.copy(reminders = emptyList()) }
        c.reminderSync.sync(c.settings.settings.first(), java.time.Instant.now())
        nm.cancelAll()
    }

    @Test fun firingPostsNotificationAndSchedulesNext() = runBlocking {
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation
            .grantRuntimePermission(ctx.packageName, Manifest.permission.POST_NOTIFICATIONS)
        c.settings.update { it.copy(reminders = listOf(Reminder("test-sunset", Kind.ZMAN, Zman.SUNSET))) }
        c.scheduled.scheduled = emptyMap()
        val start = System.currentTimeMillis()
        ctx.sendBroadcast(Intent(ctx, ReminderReceiver::class.java).setAction("app.siddur.REMIND").setData(Uri.parse("siddur://reminder/test-sunset")))
        var shown = false
        repeat(50) {
            if (!shown) {
                shown = nm.activeNotifications.any { it.notification.extras.getString(Notification.EXTRA_TITLE).orEmpty().contains("שקיעה") }
                if (!shown) Thread.sleep(200)
            }
        }
        assertTrue("notification shown", shown)
        // The receiver posts first and stores the next time right after, on its own thread.
        repeat(50) { if ((c.scheduled.scheduled["test-sunset"] ?: 0) <= start) Thread.sleep(200) }
        assertTrue("next time stored", (c.scheduled.scheduled["test-sunset"] ?: 0) > start)
    }
}
