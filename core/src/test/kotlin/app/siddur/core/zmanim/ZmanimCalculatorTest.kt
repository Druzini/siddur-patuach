package app.siddur.core.zmanim

import app.siddur.core.place.Place
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.double
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ZmanimCalculatorTest {
    private val jerusalem = Place.JERUSALEM
    private val newYork = Place("ניו יורק", 40.7128, -74.006, 10.0, "America/New_York", false)
    private val tromso = Place("טרומסו", 69.6496, 18.956, 10.0, "Europe/Oslo", false)
    private val base = ZmanimSettings(sunrise = SunriseKind.SEA_LEVEL)

    private fun day(date: String, place: Place = jerusalem, z: ZmanimSettings = base) =
        ZmanimCalculator.day(LocalDate.parse(date), place, z, place.inIsrael)

    /** Which of our times each published key is, and under which settings. */
    private val mapping: List<Triple<String, ZmanimSettings, Zman>> = listOf(
        Triple("sunrise", base, Zman.SUNRISE), Triple("sunset", base, Zman.SUNSET),
        Triple("sofZmanShma", base, Zman.SHMA), Triple("sofZmanTfilla", base, Zman.TEFILA),
        Triple("chatzot", base, Zman.CHATZOT), Triple("minchaGedola", base, Zman.MINCHA_GEDOLA),
        Triple("minchaKetana", base, Zman.MINCHA_KETANA), Triple("plagHaMincha", base, Zman.PLAG),
        Triple("alotHaShachar", base.copy(alos = Alos.DEG_16_1), Zman.ALOS),
        Triple("sofZmanShmaMGA16Point1", base.copy(day = DayMethod.MGA, alos = Alos.DEG_16_1), Zman.SHMA),
        Triple("sofZmanTfillaMGA16Point1", base.copy(day = DayMethod.MGA, alos = Alos.DEG_16_1), Zman.TEFILA),
        Triple("sofZmanShmaBaalHatanya", base.copy(day = DayMethod.BAAL_HATANYA), Zman.SHMA),
        Triple("sofZmanTfilaBaalHatanya", base.copy(day = DayMethod.BAAL_HATANYA), Zman.TEFILA),
        Triple("minchaGedolaBaalHatanya", base.copy(day = DayMethod.BAAL_HATANYA), Zman.MINCHA_GEDOLA),
        Triple("minchaKetanaBaalHatanya", base.copy(day = DayMethod.BAAL_HATANYA), Zman.MINCHA_KETANA),
        Triple("plagHaminchaBaalHatanya", base.copy(day = DayMethod.BAAL_HATANYA), Zman.PLAG),
    )

    @Test
    fun matchesPublishedValues() {
        val root = Json.parseToJsonElement(javaClass.getResource("/zmanim/published.json")!!.readText()).jsonObject
        var checked = 0
        for (c in root.getValue("cases").jsonArray) {
            val o = c.jsonObject
            val place = Place(o["place"]!!.jsonPrimitive.content, o["lat"]!!.jsonPrimitive.double, o["lon"]!!.jsonPrimitive.double,
                o["elevationM"]!!.jsonPrimitive.double, o["tz"]!!.jsonPrimitive.content, false)
            val date = LocalDate.parse(o["date"]!!.jsonPrimitive.content)
            val times = o["times"]!!.jsonObject
            val zone = ZoneId.of(place.timeZoneId)
            fun published(key: String) = ZonedDateTime.of(date, LocalTime.parse(times[key]!!.jsonPrimitive.content), zone).toInstant()
            for ((key, z, zman) in mapping) {
                val ours = ZmanimCalculator.day(date, place, z, false)[zman]
                assertNotNull(ours, "$key ${o["date"]}")
                // Published values are rounded to the minute: allow 1 minute plus that rounding.
                val diff = Duration.between(published(key), ours).abs().seconds
                assertTrue(diff <= 90, "$key ${place.name} $date: ours ${ours!!.atZone(zone).toLocalTime()} vs ${times[key]}")
                checked++
            }
            val stars = ZmanimCalculator.shabbatEnd(date, place, base.copy(shabbatEnd = ShabbatEnd.SMALL_STARS))
            assertTrue(Duration.between(published("tzeit85deg"), stars).abs().seconds <= 90, "small stars $date")
        }
        assertEquals(4 * mapping.size, checked)
    }

    @Test
    fun eachMethodChangesItsOwnTimes() {
        val d = "2027-03-15"
        val a72 = day(d, z = base.copy(alos = Alos.MIN_72))[Zman.ALOS]!!
        val a90 = day(d, z = base.copy(alos = Alos.MIN_90))[Zman.ALOS]!!
        assertEquals(18 * 60L, Duration.between(a90, a72).seconds)
        assertEquals(72 * 60L, Duration.between(a72, day(d)[Zman.SUNRISE]!!).seconds)
        assertTrue(day(d, z = base.copy(day = DayMethod.MGA))[Zman.SHMA]!! < day(d)[Zman.SHMA]!!)
        val visible = day(d, z = base.copy(sunrise = SunriseKind.VISIBLE))[Zman.SUNRISE]!!
        assertTrue(visible < day(d)[Zman.SUNRISE]!!, "elevation makes the sun rise earlier in Jerusalem")
        assertEquals(18 * 60L, Duration.between(day(d)[Zman.SUNSET]!!, day(d)[Zman.TZEIT]!!).seconds)
        assertEquals(40 * 60L, Duration.between(day(d)[Zman.SUNSET]!!, day(d, z = base.copy(tzeit = Tzeit.MIN_40))[Zman.TZEIT]!!).seconds)
    }

    @Test
    fun fridayHasCandlesShabbatHasEnd() {
        val fri = day("2027-03-19")
        assertEquals(20 * 60L, Duration.between(fri[Zman.CANDLES]!!, fri[Zman.SUNSET]!!).seconds)
        assertFalse(fri.containsKey(Zman.SHABBAT_END))
        val sat = day("2027-03-20", z = base.copy(shabbatEnd = ShabbatEnd.MIN_40))
        assertEquals(40 * 60L, Duration.between(sat[Zman.SUNSET]!!, sat[Zman.SHABBAT_END]!!).seconds)
        assertFalse(sat.containsKey(Zman.CANDLES))
        assertFalse(day("2027-03-15").containsKey(Zman.CANDLES))
    }

    @Test fun fastEndsLikeItimLeBina() {
        // Itim LeBina: the customary end is "18 minutes in degrees" (4.61°: 18 minutes after sea-level sunset
        // in Jerusalem at the equinox); the stricter end is 6.45°. Taanit Esther 5787 = 2027-03-22, near the equinox.
        val esther = day("2027-03-22")
        val after = java.time.Duration.between(esther[Zman.SUNSET], esther[Zman.FAST_END]).seconds
        assertTrue(after in 17 * 60..19 * 60, "$after s")
        val strict = java.time.Duration.between(esther[Zman.SUNSET], esther[Zman.FAST_END_STRICT]).seconds
        assertTrue(strict in 25 * 60..30 * 60, "$strict s")
        // In summer the same depth takes longer than 18 minutes, so it is not the fixed-minute tzeit.
        val summer = day("2027-07-22")
        assertTrue(summer[Zman.FAST_END]!! > summer[Zman.TZEIT]!!)
        assertTrue(summer[Zman.FAST_END_STRICT]!! > summer[Zman.FAST_END]!!)
        // Tisha B'Av ends the same way; ordinary days have no fast times.
        val av = day("2027-08-12")
        assertNotNull(av[Zman.FAST_END_STRICT])
        assertEquals(null, day("2027-03-24")[Zman.FAST_END_STRICT])
    }

    @Test
    fun yomTovFastsAndChametz() {
        // 14 Nisan 5787 = 2027-04-21 (Wednesday): chametz times and candles for the first day of Pesach.
        val erev = day("2027-04-21")
        assertNotNull(erev[Zman.CHAMETZ_EAT]); assertNotNull(erev[Zman.CHAMETZ_BURN]); assertNotNull(erev[Zman.CANDLES])
        assertTrue(erev[Zman.CHAMETZ_EAT]!! < erev[Zman.CHAMETZ_BURN]!!)
        // 15 Nisan in Israel is followed by a weekday: it ends with SHABBAT_END ("צאת החג").
        assertNotNull(day("2027-04-22")[Zman.SHABBAT_END])
        // 17 Tammuz 5787 = 2027-07-22: a minor fast from alos to tzeit.
        val fast = day("2027-07-22")
        assertEquals(fast[Zman.ALOS], fast[Zman.FAST_START]); assertNotNull(fast[Zman.FAST_END])
        // Tisha B'Av 5787 = 2027-08-12: starts at sunset of the eve, listed on the eve.
        val eve = day("2027-08-11")
        assertEquals(eve[Zman.SUNSET], eve[Zman.FAST_START])
        assertNotNull(day("2027-08-12")[Zman.FAST_END])
    }

    @Test
    fun timesInPlaceZone() {
        val old = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jerusalem"))
            val ny = day("2027-06-21", newYork)
            assertEquals("05:25", formatTime(ny[Zman.SUNRISE], ZoneId.of(newYork.timeZoneId), base, Zman.SUNRISE.rounding))
        } finally { TimeZone.setDefault(old) }
    }

    @Test
    fun dstDayIsCorrect() {
        // Israel moves the clock forward on Friday 2027-03-26.
        val zone = ZoneId.of("Asia/Jerusalem")
        val before = day("2027-03-25")[Zman.SUNRISE]!!.atZone(zone).toLocalTime()
        val after = day("2027-03-26")[Zman.SUNRISE]!!.atZone(zone).toLocalTime()
        val minutes = Duration.between(before, after).toMinutes()
        assertTrue(minutes in 58..60, "clock sunrise moves by about an hour, was $minutes")
    }

    @Test
    fun polarDayHasNoSunsetNoCrash() {
        val t = day("2027-06-21", tromso)
        assertNull(t[Zman.SUNSET]); assertNull(t[Zman.TZEIT])
        assertEquals("—", formatTime(t[Zman.SUNSET], ZoneId.of(tromso.timeZoneId), base, Rounding.DOWN))
    }

    @Test
    fun roundingDirection() {
        val zone = ZoneId.of("Asia/Jerusalem")
        val t = ZonedDateTime.of(2027, 3, 15, 5, 7, 40, 0, zone).toInstant()
        assertEquals("05:07", formatTime(t, zone, base, Rounding.DOWN))
        assertEquals("05:08", formatTime(t, zone, base, Rounding.UP))
        assertEquals("05:07", formatTime(ZonedDateTime.of(2027, 3, 15, 5, 7, 0, 0, zone).toInstant(), zone, base, Rounding.UP))
        val pm = ZonedDateTime.of(2027, 3, 15, 17, 47, 10, 0, zone).toInstant()
        assertEquals("5:47", formatTime(pm, zone, base.copy(use24h = false), Rounding.DOWN))
    }

    @Test
    fun everyZmanHasARoundingThatLeansSafe() {
        assertEquals(Rounding.DOWN, Zman.SHMA.rounding); assertEquals(Rounding.DOWN, Zman.CANDLES.rounding)
        assertEquals(Rounding.UP, Zman.SUNRISE.rounding) // the start of praying with sunrise
        assertEquals(Rounding.UP, Zman.TZEIT.rounding); assertEquals(Rounding.UP, Zman.SHABBAT_END.rounding)
    }
}
