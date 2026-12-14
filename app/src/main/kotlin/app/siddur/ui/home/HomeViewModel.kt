package app.siddur.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.siddur.AppContainer
import app.siddur.core.content.CatalogEntry
import app.siddur.core.content.PrayerGroup
import app.siddur.core.day.DayInfos
import app.siddur.core.day.SpecialTimes
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.day.EffectiveDate
import app.siddur.core.day.Service
import app.siddur.core.settings.UserSettings
import com.kosherjava.zmanim.hebrewcalendar.HebrewDateFormatter
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class HomeState(
    val date: JewishDate, val current: Service, val dateText: String, val dayText: String, val events: List<String>, val place: String = "",
    /** Prayers that belong to this moment (entry + short note such as the candle number); only those that exist in the catalog. */
    val special: List<Pair<CatalogEntry, String?>> = emptyList(),
    /** Daily prayers other than the three services, which keep their own buttons. */
    val daily: List<CatalogEntry> = emptyList(),
    val blessings: List<CatalogEntry> = emptyList(),
)

private val services = Service.entries.map { it.name.lowercase() }.toSet()

fun homeState(now: Instant, s: UserSettings, customs: CustomsProfile, catalog: List<CatalogEntry>): HomeState {
    val (date, service) = EffectiveDate.at(now, s)
    val jc = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).apply { inIsrael = s.inIsrael; isUseModernHolidays = s.nationalHolidays }
    val fmt = HebrewDateFormatter().apply { isHebrewFormat = true }
    val events = DayInfos.events(jc)
    val byId = catalog.associateBy { it.id }
    val special = SpecialTimes.at(now, s, customs).mapNotNull { sp -> byId[sp.id]?.let { it to sp.note } }
    return HomeState(
        date, service, fmt.format(jc), "יום " + fmt.formatDayOfWeek(jc), events, s.place.name, special,
        catalog.filter { it.group == PrayerGroup.DAILY && it.id !in services },
        catalog.filter { it.group == PrayerGroup.BLESSINGS },
    )
}

/** Recomputes the home state whenever settings change or the clock ticks, so a resumed app never shows yesterday. */
fun homeStates(settings: Flow<UserSettings>, customs: Flow<CustomsProfile>, catalog: List<CatalogEntry>, clock: Flow<Instant>): Flow<HomeState> =
    combine(settings, customs, clock) { s, c, now -> homeState(now, s, c, catalog) }.distinctUntilChanged()

private val everyMinute = flow { while (true) { emit(Instant.now()); delay(60_000) } }

class HomeViewModel(container: AppContainer) : ViewModel() {
    val moreBlessings: List<CatalogEntry> = container.content.catalog.filter { it.group == PrayerGroup.MORE_BLESSINGS }

    // WhileSubscribed: the ticker stops in the background and restarts with a fresh time on resume.
    val state: StateFlow<HomeState?> = homeStates(container.settings.settings, container.settings.customs, container.content.catalog, everyMinute)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
