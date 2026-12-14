package app.siddur.core.reminders

import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.ZmanimCalculator
import app.siddur.core.zmanim.formatTime
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** When a reminder fires next, and what it says. Never during Shabbat or Yom Tov (candle lighting until the end time). */
object ReminderPlanner {
    private const val SEARCH_DAYS = 400

    private fun times(d: LocalDate, s: UserSettings) = ZmanimCalculator.day(d, s.place, s.zmanim, s.inIsrael)
    private fun jewish(d: LocalDate, s: UserSettings) = JewishCalendar(d).apply { inIsrael = s.inIsrael }

    /** True if [t] falls between a day's candle lighting and the end of Shabbat / Yom Tov. */
    fun isHoly(t: Instant, s: UserSettings): Boolean {
        val d = t.atZone(ZoneId.of(s.place.timeZoneId)).toLocalDate()
        val today = times(d, s)
        val candles = today[Zman.CANDLES]
        if (candles != null && t >= candles) return true
        // No sunset (polar night) means no candle-lighting time: the eve of Shabbat or Yom Tov counts as holy from midday.
        val jc = jewish(d, s)
        if (candles == null && jc.isTomorrowShabbosOrYomTov && !jc.isAssurBemelacha) today[Zman.CHATZOT]?.let { if (t >= it) return true }
        if (jewish(d, s).isAssurBemelacha) {
            val end = today[Zman.SHABBAT_END] ?: return true // tomorrow is holy too
            return t < end
        }
        return false
    }

    fun next(r: Reminder, after: Instant, s: UserSettings): Instant? {
        if (!r.enabled) return null
        val start = after.atZone(ZoneId.of(s.place.timeZoneId)).toLocalDate().minusDays(1)
        for (i in 0..SEARCH_DAYS) {
            val d = start.plusDays(i.toLong())
            val fire = when (r.kind) {
                Kind.ZMAN -> times(d, s)[r.zman ?: return null]?.minusSeconds(r.minutesBefore * 60L)
                Kind.OMER -> omerNight(d, s)?.plusSeconds(r.minutesBefore * 60L)
            } ?: continue
            if (fire > after && !isHoly(fire, s)) return fire
        }
        return null
    }

    /** Nightfall of civil day [d] when that night counts an omer day; after Shabbat or Yom Tov, its end time. */
    private fun omerNight(d: LocalDate, s: UserSettings): Instant? {
        if (jewish(d.plusDays(1), s).dayOfOmer !in 1..49) return null
        val t = times(d, s)
        return t[Zman.SHABBAT_END] ?: t[Zman.TZEIT]
    }

    fun text(r: Reminder, at: Instant, s: UserSettings): String {
        val zone = ZoneId.of(s.place.timeZoneId)
        return when (r.kind) {
            Kind.ZMAN -> {
                val z = r.zman ?: return ""
                val time = formatTime(at.plusSeconds(r.minutesBefore * 60L), zone, s.zmanim, z.rounding)
                (if (r.minutesBefore > 0) "בעוד ${r.minutesBefore} דקות: " else "") + "${z.hebrew} ($time)"
            }
            Kind.OMER -> {
                val local = at.atZone(zone)
                val day = if (local.hour >= 12) local.toLocalDate().plusDays(1) else local.toLocalDate()
                "ספירת העומר: הלילה " + HebrewDateFormatter().apply { isHebrewFormat = true }.formatOmer(jewish(day, s))
            }
        }
    }
}
