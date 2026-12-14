package app.siddur.core.day

import app.siddur.core.settings.UserSettings
import app.siddur.core.zmanim.Zman
import app.siddur.core.zmanim.ZmanimCalculator
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** One civil day as the calendar shows it: its Hebrew date (the daytime one), events, the week's parsha, the omer and all its times. */
data class DayInfo(
    val date: LocalDate,
    val hebrew: String,
    val hebrewDay: String,
    val events: List<String>,
    val parsha: String?,
    val omer: Int?,
    val times: Map<Zman, Instant?>,
)

object DayInfos {
    private fun fmt() = HebrewDateFormatter().apply { isHebrewFormat = true; isUseGershGershayim = true }

    fun jewish(date: LocalDate, s: UserSettings) = JewishCalendar(date).apply { inIsrael = s.inIsrael; isUseModernHolidays = s.nationalHolidays }

    fun events(jc: JewishCalendar): List<String> {
        val f = fmt()
        return listOfNotNull(
            f.formatYomTov(jc).ifBlank { null },
            f.formatRoshChodesh(jc).ifBlank { null }?.takeIf { jc.isRoshChodesh },
            f.formatOmer(jc).ifBlank { null },
        ).distinct()
    }

    /** The parsha read on the coming Shabbat (or today, on Shabbat); null when that Shabbat has a holiday reading. */
    private fun parsha(date: LocalDate, s: UserSettings): String? {
        val shabbat = date.plusDays(((6 - date.dayOfWeek.value % 7) + 7L) % 7) // Sunday=0 … Shabbat=6
        return fmt().formatParsha(jewish(shabbat, s)).ifBlank { null }
    }

    fun of(date: LocalDate, s: UserSettings): DayInfo {
        val jc = jewish(date, s)
        val f = fmt()
        return DayInfo(
            date = date,
            hebrew = f.format(jc),
            hebrewDay = f.formatHebrewNumber(jc.jewishDayOfMonth),
            events = events(jc),
            parsha = parsha(date, s),
            omer = jc.dayOfOmer.takeIf { it > 0 },
            times = ZmanimCalculator.day(date, s.place, s.zmanim, s.inIsrael),
        )
    }

    fun hebrewMonth(year: Int, month: Int, s: UserSettings): List<DayInfo> {
        val first = JewishCalendar(year, month, 1)
        val start = first.localDate
        return (0 until first.daysInJewishMonth).map { of(start.plusDays(it.toLong()), s) }
    }

    fun gregorianMonth(ym: YearMonth, s: UserSettings): List<DayInfo> = (1..ym.lengthOfMonth()).map { of(ym.atDay(it), s) }
}
