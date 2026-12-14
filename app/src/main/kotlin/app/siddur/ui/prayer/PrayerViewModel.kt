package app.siddur.ui.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.siddur.AppContainer
import app.siddur.core.content.PrayerAssembler
import app.siddur.core.content.Shown
import app.siddur.core.day.Fact
import app.siddur.data.SettingsRepository
import app.siddur.core.day.DayFactsCalculator
import app.siddur.core.day.Service
import app.siddur.core.settings.DayOverrides
import app.siddur.core.settings.PrayerMode
import com.kosherjava.zmanim.hebrewcalendar.JewishCalendar
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import app.siddur.core.settings.ReadingSettings
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * [id] is the prayer id in the content ("shacharit", "birkat_hamazon", ...); [service] only decides the day's facts.
 * Choices (zimun, food eaten...) belong to this visit and are not saved.
 */
class PrayerViewModel(
    private val assembler: PrayerAssembler,
    private val settings: SettingsRepository,
    val id: String,
    val date: JewishDate,
    val service: Service,
    val choiceLabels: List<Pair<Fact, String>> = emptyList(),
    val title: String = "",
) : ViewModel() {
    constructor(container: AppContainer, id: String, date: JewishDate, service: Service) :
        this(container.assembler, container.settings, id, date, service,
            container.content.catalog.firstOrNull { it.id == id }?.choices.orEmpty().map { it.fact to it.label },
            container.content.catalog.firstOrNull { it.id == id }?.title.orEmpty())

    private val _choices = MutableStateFlow<Set<Fact>>(emptySet())
    val choices: StateFlow<Set<Fact>> = _choices

    /** A zimun of ten needs a zimun; dropping the zimun drops it too. */
    fun toggleChoice(f: Fact) {
        val cur = _choices.value
        _choices.value = when {
            f in cur -> if (f == Fact.ZIMUN) cur - Fact.ZIMUN - Fact.ZIMUN_ASARA else cur - f
            f == Fact.ZIMUN_ASARA && Fact.ZIMUN !in cur -> cur
            else -> cur + f
        }
    }

    private val foodFacts = setOf(Fact.FOOD_MEZONOT, Fact.FOOD_WINE, Fact.FOOD_FRUIT)
    /** Me'ein Shalosh with no food chosen shows every form, as printed; this asks the screen to prompt for the food. */
    val needsFoodChoice: StateFlow<Boolean> = _choices.map { c -> foodFacts.all { f -> choiceLabels.any { it.first == f } } && c.none { it in foodFacts } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, foodFacts.all { f -> choiceLabels.any { it.first == f } })

    private val _overrides = MutableStateFlow(DayOverrides())
    val overrides: StateFlow<DayOverrides> = _overrides
    val mode: StateFlow<PrayerMode?> = MutableStateFlow<PrayerMode?>(null).also { m ->
        viewModelScope.launch { settings.settings.collect { m.value = it.mode } }
    }

    val shown: StateFlow<List<Shown>> = combine(settings.settings, settings.customs, _overrides, _choices) { s, c, o, ch ->
        val omerDay = JewishCalendar(date.jewishYear, date.jewishMonth, date.jewishDayOfMonth).dayOfOmer
        // A meal that began by day and is benched at night takes the day it began on (Rema 695): the previous date's
        // Mincha facts. The choices are added on top as always.
        val (factsDate, factsService) = if (Fact.MEAL_STARTED_BY_DAY in ch && service == Service.MAARIV)
            (date.clone() as JewishDate).apply { back() } to Service.MINCHA
        else date to service
        assembler.assemble(id, DayFactsCalculator(c).facts(factsDate, factsService, s, o) + ch, s, omerDay)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val reading: StateFlow<ReadingSettings> = settings.settings.map { it.reading }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReadingSettings())

    fun setReading(f: (ReadingSettings) -> ReadingSettings) = viewModelScope.launch { settings.update { it.copy(reading = f(it.reading)) } }

    fun setOverrides(o: DayOverrides) { _overrides.value = o }
    fun setMode(m: PrayerMode) = viewModelScope.launch { settings.update { it.copy(mode = m) } }
}
