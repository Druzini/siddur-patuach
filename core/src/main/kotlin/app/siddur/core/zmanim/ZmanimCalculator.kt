package app.siddur.core.zmanim

import app.siddur.core.place.Place
import com.kosherjava.zmanim.ComplexZmanimCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import com.kosherjava.zmanim.util.GeoLocation
import java.time.Instant
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** The day's times by the user's chosen methods. A time that does not occur (polar day or night) is null. */
object ZmanimCalculator {
    private const val MINUTE = 60_000L

    fun calendar(date: LocalDate, place: Place): ComplexZmanimCalendar {
        val tz = TimeZone.getTimeZone(place.timeZoneId)
        val cal = Calendar.getInstance(tz).apply { clear(); set(date.year, date.monthValue - 1, date.dayOfMonth, 12, 0) }
        return ComplexZmanimCalendar(GeoLocation(place.name, place.latitude, place.longitude, place.elevationM, tz)).apply { calendar = cal }
    }

    private fun jewish(date: LocalDate, inIsrael: Boolean) =
        JewishCalendar(date).apply { this.inIsrael = inIsrael }

    private fun plus(d: Date?, minutes: Double): Date? = d?.let { Date(it.time + (minutes * MINUTE).toLong()) }
    private fun hours(start: Date?, end: Date?, h: Double): Date? =
        if (start == null || end == null) null else Date(start.time + ((end.time - start.time) * h / 12).toLong())

    fun sunrise(c: ComplexZmanimCalendar, z: ZmanimSettings): Date? = if (z.sunrise == SunriseKind.VISIBLE) c.sunrise else c.seaLevelSunrise
    fun sunset(c: ComplexZmanimCalendar, z: ZmanimSettings): Date? = if (z.sunrise == SunriseKind.VISIBLE) c.sunset else c.seaLevelSunset

    fun alos(c: ComplexZmanimCalendar, z: ZmanimSettings): Date? = when (z.alos) {
        Alos.MIN_90 -> plus(sunrise(c, z), -90.0)
        Alos.MIN_72 -> plus(sunrise(c, z), -72.0)
        Alos.DEG_16_1 -> c.alos16Point1Degrees
    }

    /**
     * End of a fast as in the Itim LeBina luach: the customary end is "18 minutes in degrees" – the sun 4.61° below
     * the horizon, which is 18 minutes after sunset in Jerusalem at the equinox – and the stricter end is 6.45°.
     * Degrees, unlike fixed minutes, follow the season.
     */
    private fun fastEnd(c: ComplexZmanimCalendar, out: MutableMap<Zman, Date?>) {
        out[Zman.FAST_END] = c.tzaisGeonim4Point61Degrees
        out[Zman.FAST_END_STRICT] = c.tzaisGeonim6Point45Degrees
    }

    fun tzeit(c: ComplexZmanimCalendar, z: ZmanimSettings): Date? = plus(sunset(c, z), z.tzeit.minutes)

    /** The night falls at the chosen "end of Shabbat" time; also used for the end of Yom Tov. */
    fun shabbatEnd(date: LocalDate, place: Place, z: ZmanimSettings): Instant? {
        val c = calendar(date, place)
        val m = z.shabbatEnd.minutes
        return (if (m == null) c.tzaisGeonim8Point5Degrees else plus(sunset(c, z), m.toDouble()))?.toInstant()
    }

    /** Candle-lighting before Shabbat or Yom Tov: sea-level sunset minus the candle minutes. */
    fun candleLighting(date: LocalDate, place: Place, z: ZmanimSettings): Instant? =
        candleLighting(calendar(date, place), z)

    private fun candleLighting(c: ComplexZmanimCalendar, z: ZmanimSettings): Instant? =
        plus(c.seaLevelSunset, -z.candleMinutes.toDouble())?.toInstant()

    /** Start and end of the halachic day for "sha'ot zmaniyot": GRA sunrise–sunset, MGA from the chosen alos to its mirror. */
    private fun dayBounds(c: ComplexZmanimCalendar, z: ZmanimSettings): Pair<Date?, Date?> = when (z.day) {
        DayMethod.GRA, DayMethod.BAAL_HATANYA -> sunrise(c, z) to sunset(c, z)
        DayMethod.MGA -> alos(c, z) to when (z.alos) {
            Alos.MIN_90 -> plus(sunset(c, z), 90.0)
            Alos.MIN_72 -> plus(sunset(c, z), 72.0)
            Alos.DEG_16_1 -> c.tzais16Point1Degrees
        }
    }

    fun day(date: LocalDate, place: Place, z: ZmanimSettings, inIsrael: Boolean): Map<Zman, Instant?> {
        val c = calendar(date, place)
        val (start, end) = dayBounds(c, z)
        val bh = z.day == DayMethod.BAAL_HATANYA
        val out = linkedMapOf<Zman, Date?>(
            Zman.ALOS to alos(c, z),
            Zman.SUNRISE to sunrise(c, z),
            Zman.SHMA to if (bh) c.sofZmanShmaBaalHatanya else hours(start, end, 3.0),
            Zman.TEFILA to if (bh) c.sofZmanTfilaBaalHatanya else hours(start, end, 4.0),
            Zman.CHATZOT to c.chatzos,
            Zman.MINCHA_GEDOLA to if (bh) c.minchaGedolaBaalHatanya else hours(start, end, 6.5),
            Zman.MINCHA_KETANA to if (bh) c.minchaKetanaBaalHatanya else hours(start, end, 9.5),
            Zman.PLAG to if (bh) c.plagHaminchaBaalHatanya else hours(start, end, 10.75),
            Zman.SUNSET to sunset(c, z),
            Zman.TZEIT to tzeit(c, z),
            Zman.CHATZOT_LAYLA to c.solarMidnight,
        )
        val jc = jewish(date, inIsrael)
        val holyToday = jc.isAssurBemelacha
        val holyTomorrow = jc.isTomorrowShabbosOrYomTov
        if (holyTomorrow) {
            // Before Shabbat, or before the first day of Yom Tov: before sunset. Between two holy days: from nightfall.
            out[Zman.CANDLES] = if (holyToday && jc.dayOfWeek != 6) shabbatEnd(date, place, z)?.let { Date.from(it) }
            else candleLighting(c, z)?.let { Date.from(it) }
        }
        if (holyToday && !holyTomorrow) out[Zman.SHABBAT_END] = shabbatEnd(date, place, z)?.let { Date.from(it) }
        val idx = jc.yomTovIndex
        if (jc.isTaanis && idx != JewishCalendar.YOM_KIPPUR && idx != JewishCalendar.TISHA_BEAV) {
            out[Zman.FAST_START] = out[Zman.ALOS]; fastEnd(c, out)
        }
        if (idx == JewishCalendar.TISHA_BEAV) fastEnd(c, out)
        if (jewish(date.plusDays(1), inIsrael).yomTovIndex == JewishCalendar.TISHA_BEAV) out[Zman.FAST_START] = out[Zman.SUNSET]
        if (jc.jewishMonth == JewishDate.NISSAN && jc.jewishDayOfMonth == 14) {
            out[Zman.CHAMETZ_EAT] = if (bh) c.sofZmanAchilasChametzBaalHatanya else hours(start, end, 4.0)
            out[Zman.CHAMETZ_BURN] = if (bh) c.sofZmanBiurChametzBaalHatanya else hours(start, end, 5.0)
        }
        return out.mapValues { it.value?.toInstant() }
    }
}
