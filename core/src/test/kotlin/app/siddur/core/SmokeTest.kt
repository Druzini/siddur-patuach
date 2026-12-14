package app.siddur.core

import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SmokeTest {
    @Test
    fun kosherJavaLoads() {
        assertTrue(JewishCalendar(5787, JewishDate.KISLEV, 30).isRoshChodesh)
    }
}
