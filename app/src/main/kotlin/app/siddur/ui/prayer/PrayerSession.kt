package app.siddur.ui.prayer

import android.content.Intent
import android.provider.Settings
import android.os.PowerManager
import android.view.WindowManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.siddur.MainActivity
import app.siddur.core.settings.ReadingSettings
import app.siddur.device.AndroidDnd
import app.siddur.device.PrayerSilence
import app.siddur.device.PrefsPendingRestore
import app.siddur.device.SilentModeController
import app.siddur.device.SilentModeController.Outcome

/** While a prayer is open: keeps the screen on and silences the phone as the settings say; gives everything back on leaving. */
@Composable
fun PrayerSession(reading: ReadingSettings) {
    val activity = LocalContext.current as? MainActivity ?: return
    val silence = remember { PrayerSilence(SilentModeController(AndroidDnd(activity), PrefsPendingRestore(activity))) }
    var answer by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var outcome by remember { mutableStateOf<Outcome?>(null) }
    val mode by rememberUpdatedState(reading.silentMode)
    val currentAnswer by rememberUpdatedState(answer)
    val owner = LocalLifecycleOwner.current
    val power = remember { activity.getSystemService(PowerManager::class.java) }

    DisposableEffect(reading.keepScreenOn) {
        if (reading.keepScreenOn) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> outcome = silence.onStart(mode, currentAnswer)
                Lifecycle.Event.ON_STOP -> silence.onStop(screenOn = power.isInteractive)
                else -> {}
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); silence.onLeave() }
    }
    // The saved mode (or the user's answer) can arrive after ON_START.
    LaunchedEffect(reading.silentMode, answer) { silence.onModeChanged(reading.silentMode, answer)?.let { outcome = it } }

    when (outcome) {
        Outcome.ASK -> AlertDialog(
            onDismissRequest = { answer = false },
            title = { Text("מצב שקט") },
            text = { Text("להשתיק את הטלפון בזמן התפילה? שעונים מעוררים ימשיכו לצלצל.") },
            confirmButton = { TextButton(onClick = { answer = true }) { Text("כן") } },
            dismissButton = { TextButton(onClick = { answer = false }) { Text("לא") } },
        )
        Outcome.NEED_ACCESS -> AlertDialog(
            onDismissRequest = { outcome = null },
            title = { Text("צריך הרשאה") },
            text = { Text("כדי להשתיק את הטלפון בזמן התפילה, צריך לאשר לסידור גישה ל\"נא לא להפריע\".") },
            confirmButton = { TextButton(onClick = {
                outcome = null
                activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }) { Text("לאישור") } },
            dismissButton = { TextButton(onClick = { outcome = null }) { Text("לא עכשיו") } },
        )
        else -> {}
    }
}
