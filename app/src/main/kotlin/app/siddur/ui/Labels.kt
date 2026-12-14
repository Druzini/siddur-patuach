package app.siddur.ui

import app.siddur.core.day.Service
import app.siddur.core.settings.DateChange
import app.siddur.core.settings.LevanaEnd
import app.siddur.core.settings.NightMode
import app.siddur.core.settings.PrayerFont
import app.siddur.core.settings.SilentMode
import app.siddur.core.settings.PrayerMode
import app.siddur.core.settings.PurimDay
import app.siddur.core.zmanim.Alos
import app.siddur.core.zmanim.DayMethod
import app.siddur.core.zmanim.ShabbatEnd
import app.siddur.core.zmanim.SunriseKind
import app.siddur.core.zmanim.Tzeit

val Service.hebrew get() = when (this) { Service.SHACHARIT -> "שחרית"; Service.MINCHA -> "מנחה"; Service.MAARIV -> "ערבית" }
val PrayerMode.hebrew get() = when (this) { PrayerMode.REGULAR -> "רגיל (במניין)"; PrayerMode.CHAZAN -> "חזן"; PrayerMode.YACHID -> "יחיד" }
val PurimDay.hebrew get() = when (this) { PurimDay.FOURTEEN -> "י\"ד באדר"; PurimDay.FIFTEEN -> "ט\"ו באדר (מוקפות חומה)" }
val DateChange.hebrew get() = when (this) { DateChange.SUNSET -> "בשקיעה"; DateChange.SUNSET_PLUS_5 -> "5 דקות אחרי השקיעה"; DateChange.TZEIT -> "בצאת הכוכבים" }
val NightMode.hebrew get() = when (this) { NightMode.SYSTEM -> "לפי המכשיר"; NightMode.LIGHT -> "בהיר"; NightMode.DARK -> "לילה" }
val PrayerFont.hebrew get() = when (this) { PrayerFont.FRANK_RUHL -> "פרנק רוהל"; PrayerFont.DAVID -> "דוד"; PrayerFont.NOTO_SERIF -> "נוטו סריף" }
val SilentMode.hebrew get() = when (this) { SilentMode.NEVER -> "לעולם לא"; SilentMode.ALWAYS -> "תמיד"; SilentMode.ASK -> "לשאול בכל פעם" }
val lineSpacings = listOf(1.3f, 1.6f, 2.0f)
fun spacingHebrew(x: Float) = when (x) { 1.3f -> "צפוף"; 1.6f -> "רגיל"; else -> "מרווח" }
val Alos.hebrew get() = when (this) { Alos.MIN_90 -> "90 דקות לפני הנץ"; Alos.MIN_72 -> "72 דקות לפני הנץ"; Alos.DEG_16_1 -> "72 דקות במעלות (16.1°)" }
val SunriseKind.hebrew get() = when (this) { SunriseKind.VISIBLE -> "הנץ הנראה (קירוב)"; SunriseKind.SEA_LEVEL -> "הנץ במישור" }
val DayMethod.hebrew get() = when (this) { DayMethod.MGA -> "מגן אברהם"; DayMethod.GRA -> "גר״א"; DayMethod.BAAL_HATANYA -> "בעל התניא" }
val Tzeit.hebrew get() = when (this) {
    Tzeit.MIN_13_5 -> "13.5 דקות (ר׳ יוסף)"; Tzeit.MIN_18 -> "18 דקות (גר״א)"; Tzeit.MIN_24 -> "24 דקות (בעל התניא)"
    Tzeit.MIN_40 -> "40 דקות (חזון איש)"; Tzeit.MIN_72 -> "72 דקות (ר״ת)"
}
val ShabbatEnd.hebrew get() = when (this) {
    ShabbatEnd.MIN_20 -> "20 דקות אחרי השקיעה"; ShabbatEnd.MIN_40 -> "40 דקות אחרי השקיעה"
    ShabbatEnd.MIN_72 -> "72 דקות אחרי השקיעה (ר״ת)"; ShabbatEnd.SMALL_STARS -> "צאת שלושה כוכבים קטנים"
}
val candleMinuteChoices = listOf(15, 18, 20, 22, 30, 40)
fun levanaFromHebrew(days: Int) = "$days ימים אחרי המולד"
val LevanaEnd.hebrew get() = when (this) { LevanaEnd.FIFTEEN_DAYS -> "15 ימים אחרי המולד"; LevanaEnd.HALF_MONTH -> "חצי הזמן שבין מולד למולד" }
