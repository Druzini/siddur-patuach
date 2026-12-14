package app.siddur.core.day

import app.siddur.core.settings.DateChange
import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.ZmanimCalculator
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.Instant
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** Which Hebrew date and prayer apply at a moment: before dawn still Maariv, before chatzot Shacharit, until the date change Mincha, then next day's Maariv. */
object EffectiveDate {
    fun at(instant: Instant, s: UserSettings): Pair<JewishDate, Service> {
        val tz = TimeZone.getTimeZone(s.place.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { time = Date.from(instant) }
        val local = instant.atZone(tz.toZoneId()).toLocalDate()
        val z = ZmanimCalculator.calendar(local, s.place)
        val sunset = ZmanimCalculator.sunset(z, s.zmanim)
        val change = when (s.dateChange) {
            DateChange.SUNSET -> sunset
            DateChange.SUNSET_PLUS_5 -> sunset?.let { Date(it.time + 5 * 60_000) }
            DateChange.TZEIT -> ZmanimCalculator.tzeit(z, s.zmanim)
        }
        val alos = ZmanimCalculator.alos(z, s.zmanim)
        val today = JewishDate(cal)
        val now = Date.from(instant)
        return when {
            // After midnight but before dawn people are still saying last night's Maariv, which belongs to today's Hebrew date.
            alos != null && now.before(alos) -> today to Service.MAARIV
            z.chatzos != null && now.before(z.chatzos) -> today to Service.SHACHARIT
            change != null && now.before(change) -> today to Service.MINCHA
            else -> (today.clone() as JewishDate).apply { forward(Calendar.DATE, 1) } to Service.MAARIV
        }
    }
}
