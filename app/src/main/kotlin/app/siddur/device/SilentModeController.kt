package app.siddur.device

import android.app.NotificationManager
import android.content.Context
import app.siddur.core.settings.SilentMode

/** The phone's Do Not Disturb filter (NotificationManager.INTERRUPTION_FILTER_*). */
interface Dnd { val hasAccess: Boolean; var filter: Int }

/** Where the filter to give back is kept, so it survives the app being killed mid-prayer. */
interface PendingRestore { var savedFilter: Int? }

class AndroidDnd(context: Context) : Dnd {
    private val nm = context.getSystemService(NotificationManager::class.java)
    override val hasAccess get() = nm.isNotificationPolicyAccessGranted
    override var filter: Int
        get() = nm.currentInterruptionFilter
        set(v) { nm.setInterruptionFilter(v) }
}

class PrefsPendingRestore(context: Context) : PendingRestore {
    private val prefs = context.getSharedPreferences("silent_mode", Context.MODE_PRIVATE)
    override var savedFilter: Int?
        get() = if (prefs.contains(KEY)) prefs.getInt(KEY, 0) else null
        set(v) { prefs.edit().apply { if (v == null) remove(KEY) else putInt(KEY, v) }.commit() }
    private companion object { const val KEY = "pending_dnd_restore" }
}

/** Silences the phone for a prayer (alarms still ring) and always gives back the user's own filter. */
class SilentModeController(private val dnd: Dnd, private val store: PendingRestore) {
    enum class Outcome { SILENCED, NOT_NEEDED, NEED_ACCESS, ASK }

    fun enter(mode: SilentMode, answer: Boolean? = null): Outcome {
        val wanted = when (mode) {
            SilentMode.NEVER -> false
            SilentMode.ALWAYS -> true
            SilentMode.ASK -> answer ?: return Outcome.ASK
        }
        if (!wanted) return Outcome.NOT_NEEDED
        if (!dnd.hasAccess) return Outcome.NEED_ACCESS
        val current = dnd.filter
        if (current == NONE || current == ALARMS) return Outcome.NOT_NEEDED
        if (store.savedFilter == null) store.savedFilter = current
        dnd.filter = ALARMS
        return Outcome.SILENCED
    }

    fun leave() {
        val saved = store.savedFilter ?: return
        if (dnd.hasAccess) dnd.filter = saved
        store.savedFilter = null
    }

    /** Call at app start: gives back the filter if the app died while a prayer had silenced the phone. */
    fun restoreIfPending() = leave()

    private companion object {
        const val NONE = NotificationManager.INTERRUPTION_FILTER_NONE
        const val ALARMS = NotificationManager.INTERRUPTION_FILTER_ALARMS
    }
}
