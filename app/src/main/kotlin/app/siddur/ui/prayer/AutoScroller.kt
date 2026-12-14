package app.siddur.ui.prayer

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.siddur.core.content.Shown
import app.siddur.core.settings.ReadingSettings
import app.siddur.core.settings.clampSpeed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Auto-scroll state. Volume keys change the speed only while it runs; otherwise they stay volume keys. */
class AutoScroller(speed: Int) {
    private val _running = MutableStateFlow(false)
    private val _speed = MutableStateFlow(clampSpeed(speed))
    val running: StateFlow<Boolean> = _running
    val speed: StateFlow<Int> = _speed

    fun toggle() { _running.value = !_running.value }
    fun stop() { _running.value = false }

    /** Returns true when the key was used for the speed and must not change the volume. */
    fun onVolumeKey(up: Boolean): Boolean {
        if (!_running.value) return false
        _speed.value = clampSpeed(_speed.value + if (up) 1 else -1)
        return true
    }

    /** The saved speed, which arrives after the screen is built. */
    fun setSpeed(n: Int) { _speed.value = clampSpeed(n) }

    /** Pixels to move for one frame; a long gap (app was in the background) counts as at most 50 ms. */
    fun step(deltaNanos: Long, density: Float): Float = pixelsPerSecond(density) * minOf(deltaNanos, 50_000_000L) / 1e9f

    /** Each speed step is 12dp per second. */
    fun pixelsPerSecond(density: Float): Float = _speed.value * 12f * density
}

/** The prayer text with double tap to start or stop auto-scroll, a speed badge, and stop at the end or on a finger drag. */
@Composable
fun AutoScrollingPrayer(shown: List<Shown>, reading: ReadingSettings, listState: LazyListState, scroller: AutoScroller, onScale: (Float) -> Unit = {}) {
    val running by scroller.running.collectAsState()
    val speed by scroller.speed.collectAsState()
    val density = LocalDensity.current.density

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            listState.scrollBy(scroller.step(now - last, density))
            last = now
            if (!listState.canScrollForward) { scroller.stop(); break }
        }
    }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) scroller.stop() }
    }

    Box {
        PrayerText(shown, reading, listState, onScale, Modifier.pointerInput(scroller) { detectTapGestures(onDoubleTap = { scroller.toggle() }) })
        if (running) Surface(
            Modifier.align(Alignment.BottomCenter).padding(16.dp),
            shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        ) { Text("גלילה · $speed", Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.onPrimary) }
    }
}
