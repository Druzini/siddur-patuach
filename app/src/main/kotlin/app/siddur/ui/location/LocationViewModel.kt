package app.siddur.ui.location

import androidx.lifecycle.ViewModel
import app.siddur.core.place.CityList
import app.siddur.core.place.Place
import app.siddur.data.SettingsStore
import app.siddur.device.Fix
import app.siddur.device.PhoneLocation
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow

/** Choosing where the user is: a city from the built-in list, or the phone's GPS. */
class LocationViewModel(
    private val cities: CityList,
    private val phone: PhoneLocation,
    private val store: SettingsStore,
    private val zoneId: () -> String = { ZoneId.systemDefault().id },
) : ViewModel() {
    val query = MutableStateFlow("")
    val message = MutableStateFlow<String?>(null)

    fun results(): List<Place> = cities.search(query.value)

    /** Saves the place; "I'm in Israel" follows it (the user can still change it in settings). */
    suspend fun choose(p: Place) {
        message.value = null
        store.update { it.copy(place = p, inIsrael = p.inIsrael) }
    }

    /** True when a position was found and saved; otherwise the old place stays and [message] says why. */
    suspend fun useGps(): Boolean = when (val f = phone.current()) {
        Fix.NoPermission -> { message.value = "אין הרשאת מיקום"; false }
        Fix.NoFix -> { message.value = "לא התקבל מיקום – נסו שוב בחוץ או בחרו עיר"; false }
        is Fix.At -> {
            val near = cities.nearest(f.lat, f.lon)
            choose(Place(near?.let { "ליד " + it.name } ?: "המיקום שלי", f.lat, f.lon, near?.elevationM ?: 0.0, zoneId(), near?.inIsrael ?: false))
            true
        }
    }
}
