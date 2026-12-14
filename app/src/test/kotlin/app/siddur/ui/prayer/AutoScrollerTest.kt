package app.siddur.ui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoScrollerTest {
    @Test fun volumeKeysPassThroughWhenNotRunning() { val a = AutoScroller(3); assertFalse(a.onVolumeKey(up = true)); assertEquals(3, a.speed.value) }

    @Test fun volumeKeysChangeSpeedWhileRunning() {
        val a = AutoScroller(3); a.toggle()
        assertTrue(a.onVolumeKey(true)); assertEquals(4, a.speed.value)
        a.onVolumeKey(false); a.onVolumeKey(false); assertEquals(2, a.speed.value)
    }

    @Test fun speedIsClamped() { val a = AutoScroller(10); a.toggle(); a.onVolumeKey(true); assertEquals(10, a.speed.value) }

    @Test fun afterStopVolumeKeysPassThroughAgain() { val a = AutoScroller(3); a.toggle(); a.stop(); assertFalse(a.onVolumeKey(true)) }

    @Test fun pixelsPerSecondGrowsWithSpeed() { val a = AutoScroller(2); assertEquals(24f * 3f, a.pixelsPerSecond(density = 3f)) }

    @Test fun savedSpeedArrivesLater() { val a = AutoScroller(3); a.setSpeed(7); assertEquals(7, a.speed.value); a.setSpeed(99); assertEquals(10, a.speed.value) }

    @Test fun longPauseDoesNotJump() {
        val a = AutoScroller(3)
        val sixtySeconds = 60_000_000_000L
        assertEquals(a.pixelsPerSecond(1f) * 0.05f, a.step(sixtySeconds, 1f), 0.001f)
        assertEquals(a.pixelsPerSecond(1f) * 0.016f, a.step(16_000_000L, 1f), 0.001f)
    }
}
