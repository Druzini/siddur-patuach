package app.siddur.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.siddur.core.day.DayInfo
import app.siddur.core.day.DayInfos
import app.siddur.core.settings.UserSettings
import app.siddur.data.SettingsStore
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

enum class CalendarMode { HEBREW, GREGORIAN }

data class CalendarState(val mode: CalendarMode, val title: String, val days: List<DayInfo>, val selected: DayInfo, val today: LocalDate, val settings: UserSettings)

private val gregorianTitle = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.forLanguageTag("he"))

/** The first day of the Hebrew month [offset] months away from the one containing [day]. */
fun hebrewMonthStart(day: LocalDate, offset: Int): LocalDate {
    fun start(d: LocalDate) = d.minusDays(JewishCalendar(d).jewishDayOfMonth - 1L)
    var first = start(day)
    repeat(kotlin.math.abs(offset)) {
        first = if (offset > 0) first.plusDays(JewishCalendar(first).daysInJewishMonth.toLong()) else start(first.minusDays(1))
    }
    return first
}

fun calendarState(s: UserSettings, mode: CalendarMode, offset: Int, selected: LocalDate, today: LocalDate): CalendarState {
    val (title, days) = when (mode) {
        CalendarMode.GREGORIAN -> YearMonth.from(today).plusMonths(offset.toLong()).let { ym -> ym.format(gregorianTitle) to DayInfos.gregorianMonth(ym, s) }
        CalendarMode.HEBREW -> {
            val jc = JewishCalendar(hebrewMonthStart(today, offset))
            val f = HebrewDateFormatter().apply { isHebrewFormat = true }
            "${f.formatMonth(jc)} ${f.formatHebrewNumber(jc.jewishYear)}" to DayInfos.hebrewMonth(jc.jewishYear, jc.jewishMonth, s)
        }
    }
    return CalendarState(mode, title, days, days.firstOrNull { it.date == selected } ?: DayInfos.of(selected, s), today, s)
}

class CalendarViewModel(store: SettingsStore, private val today: () -> LocalDate = { LocalDate.now() }) : ViewModel() {
    private val mode = MutableStateFlow(CalendarMode.HEBREW)
    private val offset = MutableStateFlow(0)
    private val selected = MutableStateFlow(today())

    val state: StateFlow<CalendarState?> = combine(store.settings, mode, offset, selected) { s, m, o, sel -> calendarState(s, m, o, sel, today()) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleMode() { mode.value = if (mode.value == CalendarMode.HEBREW) CalendarMode.GREGORIAN else CalendarMode.HEBREW; offset.value = 0 }
    fun move(by: Int) { offset.value += by }
    fun select(d: LocalDate) { selected.value = d }
}
