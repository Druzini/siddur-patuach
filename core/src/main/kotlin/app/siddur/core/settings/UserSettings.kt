package app.siddur.core.settings

import app.siddur.core.place.Place
import app.siddur.core.reminders.Reminder
import app.siddur.core.zmanim.ZmanimSettings
import kotlinx.serialization.Serializable

enum class DateChange { SUNSET, SUNSET_PLUS_5, TZEIT }
enum class PrayerMode { REGULAR, CHAZAN, YACHID }
enum class PurimDay { FOURTEEN, FIFTEEN }
enum class NightMode { SYSTEM, LIGHT, DARK }
enum class PrayerFont { FRANK_RUHL, DAVID, NOTO_SERIF }
enum class SilentMode { NEVER, ALWAYS, ASK }

fun clampScale(x: Float): Float = x.coerceIn(0.7f, 2.5f)
fun clampSpeed(n: Int): Int = n.coerceIn(1, 10)

/** How the prayer text looks and behaves on screen; changes no words. */
@Serializable
data class ReadingSettings(
    val nightMode: NightMode = NightMode.SYSTEM,
    val showHeadings: Boolean = true,
    val lineSpacing: Float = 1.6f,
    val font: PrayerFont = PrayerFont.FRANK_RUHL,
    val textScale: Float = 1.0f,
    val scrollSpeed: Int = 3,
    val keepScreenOn: Boolean = true,
    val portraitLock: Boolean = false,
    val silentMode: SilentMode = SilentMode.NEVER,
)

/** Everything the user sets that changes the text or the times. */
@Serializable
data class UserSettings(
    val woman: Boolean = false,
    val mode: PrayerMode = PrayerMode.REGULAR,
    val showMoridHatal: Boolean = true,
    val personalVerse: String = "",
    val sickName: String = "",
    val purimDay: PurimDay = PurimDay.FOURTEEN,
    val nationalHolidays: Boolean = false,
    val vaaneinu: Boolean = false,
    val nachemAlways: Boolean = false,
    val inIsrael: Boolean = true,
    val showNotes: Boolean = false,
    val dateChange: DateChange = DateChange.SUNSET,
    val place: Place = Place.JERUSALEM,
    val reading: ReadingSettings = ReadingSettings(),
    val zmanim: ZmanimSettings = ZmanimSettings(),
    val reminders: List<Reminder> = emptyList(),
)

/** Per-prayer toggles from the prayer screen; not saved. */
data class DayOverrides(val beitAvel: Boolean = false, val noTachanun: Boolean = false)
