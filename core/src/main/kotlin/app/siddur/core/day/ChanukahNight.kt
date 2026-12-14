package app.siddur.core.day

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.util.Calendar

/** Which night's candles the prayer at this date and service goes with (1 = first night), or null when none are lit then. */
object ChanukahNight {
    fun candle(date: JewishDate, service: Service): Int? = when (service) {
        // The Maariv of a Chanukah date belongs to the evening before it. On Friday night the candles were lit before Shabbat.
        Service.MAARIV -> calendar(date).takeIf { it.isChanukah && it.dayOfWeek != Calendar.SATURDAY }?.dayOfChanukah
        // Friday afternoon: the candles for tomorrow's night are lit before Shabbat starts.
        Service.MINCHA -> calendar(date).takeIf { it.dayOfWeek == Calendar.FRIDAY }
            ?.let { calendar((it.clone() as JewishDate).apply { forward(Calendar.DATE, 1) }) }
            ?.takeIf { it.isChanukah }?.dayOfChanukah
        Service.SHACHARIT -> null
    }

    private fun calendar(d: JewishDate) = JewishCalendar(d.jewishYear, d.jewishMonth, d.jewishDayOfMonth)
}
