package app.siddur.ui.reminders

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.siddur.core.reminders.Kind
import app.siddur.core.reminders.Reminder
import app.siddur.core.reminders.ReminderPlanner
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.formatTime
import app.siddur.data.SettingsStore
import app.siddur.reminders.AndroidAlarms
import app.siddur.reminders.Notifier
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

/** Times a reminder can be set for; fasts and chametz have their own days and are shown in the calendar only. */
val reminderZmanim = Zman.entries - setOf(Zman.FAST_START, Zman.FAST_END, Zman.FAST_END_STRICT, Zman.CHAMETZ_EAT, Zman.CHAMETZ_BURN)
val minuteChoices = listOf(0, 5, 10, 15, 20, 30, 45, 60, 90, 120)
const val OMER_ID = "omer"

enum class NotificationStep { ASK, OPEN_SETTINGS }

/** Android shows the permission question only before API 33's refusals become final; after that only settings can turn it on. */
fun notificationStep(sdk: Int, askedBefore: Boolean, rationale: Boolean): NotificationStep = when {
    sdk < 33 -> NotificationStep.OPEN_SETTINGS
    askedBefore && !rationale -> NotificationStep.OPEN_SETTINGS
    else -> NotificationStep.ASK
}
private val dayName = DateTimeFormatter.ofPattern("EEEE d.M", Locale.forLanguageTag("he"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(store: SettingsStore, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s by store.settings.collectAsState(initial = null)
    var notificationsOn by remember { mutableStateOf(Notifier.enabled(context)) }
    var exactOn by remember { mutableStateOf(AndroidAlarms(context).canExact) }
    LifecycleResumeEffect(Unit) { notificationsOn = Notifier.enabled(context); exactOn = AndroidAlarms(context).canExact; onPauseOrDispose { } }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsOn = Notifier.enabled(context) }
    val prefs = remember { context.getSharedPreferences("reminders", android.content.Context.MODE_PRIVATE) }
    fun requestNotifications() {
        val activity = context as? android.app.Activity
        val rationale = Build.VERSION.SDK_INT >= 33 && activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
        when (notificationStep(Build.VERSION.SDK_INT, prefs.getBoolean("asked_notifications", false), rationale)) {
            NotificationStep.ASK -> {
                prefs.edit().putBoolean("asked_notifications", true).apply()
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            NotificationStep.OPEN_SETTINGS -> context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
    }
    fun update(f: (List<Reminder>) -> List<Reminder>) = scope.launch {
        store.update { it.copy(reminders = f(it.reminders)) }
        if (!notificationsOn) requestNotifications()
    }
    var adding by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("תזכורות") }, navigationIcon = { TextButton(onClick = onBack) { Text("חזרה") } }) }) { pad ->
        val st = s ?: return@Scaffold
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (!notificationsOn) Banner("ההתראות של הסידור כבויות, ולכן התזכורות לא יופיעו.", "להפעלה") { requestNotifications() }
            if (!exactOn && Build.VERSION.SDK_INT >= 31) Banner("בלי אישור לתזכורות מדויקות, Android עלול לאחר תזכורת עד שעה.", "לאישור תזכורות מדויקות") {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
            }
            Text("תזכורות לא מופיעות בשבת ובחג.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp))
            val omer = st.reminders.firstOrNull { it.kind == Kind.OMER }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ספירת העומר", style = MaterialTheme.typography.bodyLarge)
                    Text("בכל ערב בימי הספירה, בצאת הכוכבים", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = omer?.enabled == true, onCheckedChange = { on ->
                    update { list -> list.filterNot { it.kind == Kind.OMER } + if (on) listOf(Reminder(OMER_ID, Kind.OMER)) else emptyList() }
                })
            }
            HorizontalDivider()
            st.reminders.filter { it.kind == Kind.ZMAN }.forEach { r -> ReminderRow(r, st,
                onToggle = { on -> update { l -> l.map { if (it.id == r.id) it.copy(enabled = on) else it } } },
                onDelete = { update { l -> l.filterNot { it.id == r.id } } }) }
            OutlinedButton(onClick = { adding = true }, Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text("הוספת תזכורת") }
        }
        if (adding) AddDialog(onDismiss = { adding = false }) { zman, minutes ->
            adding = false
            update { it + Reminder("z-" + UUID.randomUUID(), Kind.ZMAN, zman, minutes) }
        }
    }
}

@Composable
private fun Banner(text: String, action: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(top = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(12.dp)) {
            Text(text, color = MaterialTheme.colorScheme.onErrorContainer)
            TextButton(onClick = onClick) { Text(action) }
        }
    }
}

@Composable
private fun ReminderRow(r: Reminder, s: UserSettings, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    val zman = r.zman ?: return
    val zone = ZoneId.of(s.place.timeZoneId)
    val next = ReminderPlanner.next(r, Instant.now(), s)
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(zman.hebrew, style = MaterialTheme.typography.bodyLarge)
            Text(if (r.minutesBefore == 0) "בזמן" else "${r.minutesBefore} דקות לפני", style = MaterialTheme.typography.bodySmall)
            next?.let { Text("הבאה: ${it.atZone(zone).format(dayName)}, ${formatTime(it, zone, s.zmanim, zman.rounding)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        TextButton(onClick = onDelete) { Text("מחיקה") }
        Switch(checked = r.enabled, onCheckedChange = onToggle)
    }
    HorizontalDivider()
}

@Composable
private fun AddDialog(onDismiss: () -> Unit, onAdd: (Zman, Int) -> Unit) {
    var zman by remember { mutableStateOf(Zman.SHMA) }
    var minutes by remember { mutableIntStateOf(15) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("תזכורת חדשה") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                reminderZmanim.forEach { z ->
                    Row(Modifier.fillMaxWidth().clickable { zman = z }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = z == zman, onClick = { zman = z }); Text(z.hebrew)
                    }
                }
                Text("כמה זמן לפני", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
                minuteChoices.forEach { m ->
                    Row(Modifier.fillMaxWidth().clickable { minutes = m }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = m == minutes, onClick = { minutes = m }); Text(if (m == 0) "בזמן" else "$m דקות לפני")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(zman, minutes) }) { Text("הוספה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}
