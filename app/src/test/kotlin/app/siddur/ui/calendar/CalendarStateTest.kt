package app.siddur.ui.calendar

import app.siddur.core.settings.UserSettings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarStateTest {
    private val today = LocalDate.of(2026, 12, 10) // 30 Kislev 5787

    @Test fun hebrewMonthStepsForwardAndBack() {
        assertEquals(LocalDate.of(2026, 11, 11), hebrewMonthStart(today, 0)) // 1 Kislev 5787
        assertEquals(LocalDate.of(2026, 12, 11), hebrewMonthStart(today, 1)) // 1 Tevet
        assertEquals(LocalDate.of(2026, 10, 12), hebrewMonthStart(today, -1)) // 1 Cheshvan
    }

    @Test fun stateShowsTheMonthAndTheChosenDay() {
        val s = calendarState(UserSettings(), CalendarMode.HEBREW, 0, today, today)
        assertEquals(30, s.days.size)
        assertTrue(s.title, s.title.startsWith("כסלו"))
        assertEquals(today, s.selected.date)
        val g = calendarState(UserSettings(), CalendarMode.GREGORIAN, 2, today, today)
        assertEquals(LocalDate.of(2027, 2, 1), g.days.first().date)
        assertEquals(today, g.selected.date) // a chosen day outside the shown month still has its details
    }
}
