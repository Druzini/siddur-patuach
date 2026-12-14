package app.siddur

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import android.view.KeyEvent
import app.siddur.device.AndroidDnd
import app.siddur.device.PrefsPendingRestore
import app.siddur.device.SilentModeController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    /** Set by the prayer screen; returns true when it used a volume key (auto-scroll speed). */
    var volumeHandler: ((up: Boolean) -> Boolean)? = null
    private var consumedKey: Int? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> if (volumeHandler?.invoke(code == KeyEvent.KEYCODE_VOLUME_UP) == true) { consumedKey = code; return true }
                KeyEvent.ACTION_UP -> if (consumedKey == code) { consumedKey = null; return true }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // If the app died while a prayer had silenced the phone, give the user's filter back now.
        SilentModeController(AndroidDnd(this), PrefsPendingRestore(this)).restoreIfPending()
        setContent { SiddurApp() }
        // Reminders follow every change of place, methods or the reminders themselves.
        val container = AppContainer.get(this)
        lifecycleScope.launch(Dispatchers.Default) {
            container.settings.settings.distinctUntilChangedBy { listOf(it.place, it.zmanim, it.inIsrael, it.reminders) }
                .collect { container.reminderSync.sync(it, Instant.now()) }
        }
    }
}
