package app.siddur.device

import app.siddur.core.settings.SilentMode
import app.siddur.device.SilentModeController.Outcome

/**
 * Silence for one open prayer. Settings may arrive after the screen starts, so a mode change while started
 * re-applies it. Turning the screen off keeps the silence (the phone is in a pocket mid-prayer); leaving the
 * app by Home or closing the prayer gives the user's filter back.
 */
class PrayerSilence(private val controller: SilentModeController) {
    private var started = false
    var outcome: Outcome? = null
        private set

    fun onStart(mode: SilentMode, answer: Boolean?): Outcome? {
        started = true
        outcome = controller.enter(mode, answer)
        return outcome
    }

    fun onModeChanged(mode: SilentMode, answer: Boolean?): Outcome? {
        if (!started) return null
        controller.leave()
        outcome = controller.enter(mode, answer)
        return outcome
    }

    fun onStop(screenOn: Boolean) {
        started = false
        if (screenOn) controller.leave()
    }

    fun onLeave() {
        started = false
        controller.leave()
    }

    fun dismiss() { outcome = null }
}
