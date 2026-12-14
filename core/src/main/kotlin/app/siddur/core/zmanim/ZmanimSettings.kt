package app.siddur.core.zmanim

import kotlinx.serialization.Serializable

enum class Alos { MIN_90, MIN_72, DEG_16_1 }
/** VISIBLE = "הנץ הנראה": corrected for the place's height; an approximation (no terrain data). */
enum class SunriseKind { VISIBLE, SEA_LEVEL }
enum class DayMethod { MGA, GRA, BAAL_HATANYA }
enum class Tzeit(val minutes: Double) { MIN_13_5(13.5), MIN_18(18.0), MIN_24(24.0), MIN_40(40.0), MIN_72(72.0) }
enum class ShabbatEnd(val minutes: Int?) { MIN_20(20), MIN_40(40), MIN_72(72), SMALL_STARS(null) }

/** How the user wants the day's times calculated and shown. */
@Serializable
data class ZmanimSettings(
    val use24h: Boolean = true,
    val candleMinutes: Int = 20,
    val shabbatEnd: ShabbatEnd = ShabbatEnd.SMALL_STARS,
    val alos: Alos = Alos.MIN_72,
    val sunrise: SunriseKind = SunriseKind.SEA_LEVEL,
    val day: DayMethod = DayMethod.GRA,
    val tzeit: Tzeit = Tzeit.MIN_18,
)

/** Which way a time is rounded to the minute so that it leans to the safe side. */
enum class Rounding { DOWN, UP }

enum class Zman(val hebrew: String, val rounding: Rounding) {
    ALOS("עלות השחר", Rounding.DOWN),
    SUNRISE("הנץ החמה", Rounding.UP),
    SHMA("סוף זמן ק״ש", Rounding.DOWN),
    TEFILA("סוף זמן תפילה", Rounding.DOWN),
    CHATZOT("חצות היום", Rounding.DOWN),
    MINCHA_GEDOLA("מנחה גדולה", Rounding.UP),
    MINCHA_KETANA("מנחה קטנה", Rounding.UP),
    PLAG("פלג המנחה", Rounding.DOWN),
    SUNSET("שקיעה", Rounding.DOWN),
    TZEIT("צאת הכוכבים", Rounding.UP),
    CHATZOT_LAYLA("חצות הלילה", Rounding.DOWN),
    CANDLES("הדלקת נרות", Rounding.DOWN),
    SHABBAT_END("צאת השבת / החג", Rounding.UP),
    FAST_START("תחילת הצום", Rounding.DOWN),
    FAST_END("צאת הצום", Rounding.UP),
    FAST_END_STRICT("צאת הצום לחומרא", Rounding.UP),
    CHAMETZ_EAT("סוף זמן אכילת חמץ", Rounding.DOWN),
    CHAMETZ_BURN("סוף זמן ביעור חמץ", Rounding.DOWN),
}
