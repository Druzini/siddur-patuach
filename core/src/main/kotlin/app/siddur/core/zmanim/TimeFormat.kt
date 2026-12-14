package app.siddur.core.zmanim

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val h24 = DateTimeFormatter.ofPattern("HH:mm")
private val h12 = DateTimeFormatter.ofPattern("h:mm")

/** A time in the place's zone, rounded to the minute in the safe direction; "—" when there is no such time that day. */
fun formatTime(t: Instant?, tz: ZoneId, z: ZmanimSettings, r: Rounding): String {
    if (t == null) return "—"
    val down = t.truncatedTo(ChronoUnit.MINUTES)
    val m = if (r == Rounding.UP && down != t) down.plus(1, ChronoUnit.MINUTES) else down
    return m.atZone(tz).format(if (z.use24h) h24 else h12)
}
