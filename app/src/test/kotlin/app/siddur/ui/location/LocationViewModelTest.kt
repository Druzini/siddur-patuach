package app.siddur.ui.location

import app.siddur.core.place.CityList
import app.siddur.core.place.Place
import app.siddur.core.settings.UserSettings
import app.siddur.data.SettingsStore
import app.siddur.device.Fix
import app.siddur.device.PhoneLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationViewModelTest {
    private val cities = CityList(listOf(
        CityList.Entry(en = "Haifa", he = "חיפה", lat = 32.8156, lon = 34.9892, el = 40.0, tz = "Asia/Jerusalem", il = true),
        CityList.Entry(en = "London", he = "לונדון", lat = 51.5085, lon = -0.1257, el = 25.0, tz = "Europe/London", il = false),
    ))

    private class FakeStore(start: UserSettings = UserSettings()) : SettingsStore {
        override val settings = MutableStateFlow(start)
        override suspend fun update(f: (UserSettings) -> UserSettings) { settings.value = f(settings.value) }
    }

    private class FakePhone(val fix: Fix) : PhoneLocation { override suspend fun current() = fix }

    private fun vm(fix: Fix, store: FakeStore = FakeStore()) = LocationViewModel(cities, FakePhone(fix), store, zoneId = { "Europe/London" }) to store

    @Test fun choosingCitySavesPlaceAndIsrael() = runTest {
        val (m, store) = vm(Fix.NoFix, FakeStore(UserSettings(inIsrael = true)))
        m.choose(cities.search("לונדון").single())
        assertEquals("לונדון", store.settings.value.place.name)
        assertFalse(store.settings.value.inIsrael)
    }

    @Test fun searchShowsResults() {
        val (m, _) = vm(Fix.NoFix)
        m.query.value = "חיפ"
        assertEquals(listOf("חיפה"), m.results().map { it.name })
    }

    @Test fun gpsUsesNearestCityNameAndElevation() = runTest {
        val (m, store) = vm(Fix.At(32.80, 34.99, altitudeM = 500.0))
        assertTrue(m.useGps())
        val p = store.settings.value.place
        assertEquals("ליד חיפה", p.name); assertEquals(40.0, p.elevationM, 0.0); assertTrue(p.inIsrael)
        assertEquals("Europe/London", p.timeZoneId) // the phone's own zone
        assertTrue(store.settings.value.inIsrael)
        assertNull(m.message.value)
    }

    @Test fun gpsFarFromCitiesStillWorks() = runTest {
        val (m, store) = vm(Fix.At(10.0, -30.0, altitudeM = null))
        assertTrue(m.useGps())
        val p = store.settings.value.place
        assertEquals("המיקום שלי", p.name); assertEquals(0.0, p.elevationM, 0.0); assertFalse(p.inIsrael)
        assertEquals(10.0, p.latitude, 0.0)
    }

    @Test fun noPermissionKeepsOldPlace() = runTest {
        val (m, store) = vm(Fix.NoPermission)
        assertFalse(m.useGps())
        assertEquals(Place.JERUSALEM, store.settings.value.place)
        assertEquals("אין הרשאת מיקום", m.message.value)
    }

    @Test fun noFixKeepsOldPlace() = runTest {
        val (m, store) = vm(Fix.NoFix)
        assertFalse(m.useGps())
        assertEquals(Place.JERUSALEM, store.settings.value.place)
        assertEquals("לא התקבל מיקום – נסו שוב בחוץ או בחרו עיר", m.message.value)
    }
}
