package app.siddur.reminders

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAlarmsTest {
    @Test fun inexactStillWakesThePhone() {
        // Without exact-alarm permission the alarm must still fire in deep sleep (Doze), not wait for a maintenance window.
        assertEquals(AlarmCall.EXACT_WHILE_IDLE, alarmCall(exact = true))
        assertEquals(AlarmCall.WHILE_IDLE, alarmCall(exact = false))
    }
}
