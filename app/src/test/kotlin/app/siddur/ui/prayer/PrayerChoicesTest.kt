package app.siddur.ui.prayer

import app.siddur.core.content.PrayerAssembler
import app.siddur.core.content.Shown
import app.siddur.core.content.SiddurContent
import app.siddur.core.day.Fact
import app.siddur.core.day.Service
import app.siddur.core.settings.CustomsProfile
import app.siddur.data.SettingsRepository
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerChoicesTest {
    private val content = SiddurContent.load(File("src/main/assets/siddur_sefard.json").readText())
    private val zimunWords = (content.prayers.getValue("birkat_hamazon").filterIsInstance<SiddurContent.Group>()
        .single { it.id == "bh_zimun" }.alternatives.last().second.first().text)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(scope: TestScope, id: String, date: JewishDate = JewishDate(5787, JewishDate.CHESHVAN, 10),
                   service: Service = Service.SHACHARIT): PrayerViewModel {
        val dir = Files.createTempDirectory("ds").toFile()
        val store = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { File(dir, "s.preferences_pb") }
        val repo = SettingsRepository(store, CustomsProfile.SEFARD_DEFAULT)
        return PrayerViewModel(PrayerAssembler(content), repo, id, date, service,
            content.catalog.first { it.id == id }.choices.map { it.fact to it.label })
    }

    private fun texts(vm: PrayerViewModel) = vm.shown.value.filterIsInstance<Shown.Text>().map { it.text }

    @Test
    fun toggleAddsFact() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon")
        assertTrue(texts(vm).isNotEmpty())
        assertFalse(zimunWords in texts(vm))
        vm.toggleChoice(Fact.ZIMUN)
        assertTrue(Fact.ZIMUN in vm.choices.value)
        assertTrue(zimunWords in texts(vm))
        vm.toggleChoice(Fact.ZIMUN)
        assertFalse(zimunWords in texts(vm))
    }

    @Test
    fun uncheckingZimunAlsoUnchecksAsara() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon")
        vm.toggleChoice(Fact.ZIMUN); vm.toggleChoice(Fact.ZIMUN_ASARA)
        assertEquals(setOf(Fact.ZIMUN, Fact.ZIMUN_ASARA), vm.choices.value)
        vm.toggleChoice(Fact.ZIMUN)
        assertTrue(vm.choices.value.isEmpty())
    }

    @Test
    fun asaraNeedsZimun() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon")
        vm.toggleChoice(Fact.ZIMUN_ASARA)
        assertTrue(vm.choices.value.isEmpty())
    }

    @Test
    fun missingTextNotesAreMarkedAsNotes() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "meein_shalosh")
        vm.toggleChoice(Fact.FOOD_FRUIT); vm.toggleChoice(Fact.FOOD_MEZONOT)
        val notes = vm.shown.value.filterIsInstance<Shown.Text>().filter { it.note }
        assertTrue(notes.isNotEmpty())
        assertTrue(notes.all { it.text.contains("הנוסח אינו במקור") })
        assertTrue(vm.shown.value.filterIsInstance<Shown.Text>().any { !it.note })
    }

    @Test
    fun meeinShaloshNeedsAFoodChoice() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "meein_shalosh")
        assertTrue(vm.needsFoodChoice.value)
        vm.toggleChoice(Fact.FOOD_WINE)
        assertFalse(vm.needsFoodChoice.value)
    }

    @Test
    fun otherPrayersNeverNeedFoodChoice() = runTest(UnconfinedTestDispatcher()) {
        assertFalse(vm(this, "birkat_hamazon").needsFoodChoice.value)
    }

    // ---- a meal that began by day and is benched after the date changed (Rema 695) ----

    private fun plain(vm: PrayerViewModel) = vm.shown.value.filterIsInstance<Shown.Text>()
        .joinToString("\n") { it.text.replace(Regex("<[^>]+>"), "").replace(Regex("[\u0591-\u05C7]"), "") }

    @Test
    fun mealStartedByDayIsAChoiceOfBothMealBlessings() {
        for (id in listOf("birkat_hamazon", "meein_shalosh")) {
            assertTrue(id, content.catalog.first { it.id == id }.choices.any { it.fact == Fact.MEAL_STARTED_BY_DAY && it.label == "הסעודה התחילה ביום" })
        }
    }

    /** 14 Adar II 5787 is Tuesday (Purim); the Maariv of 15 Adar II (Tuesday night) is benched after the date change. */
    @Test
    fun purimMealIntoTheNightKeepsAlHanissim() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon", JewishDate(5787, JewishDate.ADAR_II, 15), Service.MAARIV)
        assertFalse(plain(vm).contains("בימי מרדכי ואסתר"))
        vm.toggleChoice(Fact.MEAL_STARTED_BY_DAY)
        assertTrue(plain(vm).contains("בימי מרדכי ואסתר"))
        assertTrue(plain(vm).contains("ועל הנסים"))
        vm.toggleChoice(Fact.MEAL_STARTED_BY_DAY)
        assertFalse(plain(vm).contains("בימי מרדכי ואסתר"))
    }

    /** 1 Sivan 5787 is Sunday, a one-day Rosh Chodesh; the Maariv of 2 Sivan (Sunday night) is an ordinary night. */
    @Test
    fun roshChodeshMealIntoTheNightKeepsYaalehVeyavo() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon", JewishDate(5787, JewishDate.SIVAN, 2), Service.MAARIV)
        assertFalse(plain(vm).contains("ראש החדש הזה"))
        vm.toggleChoice(Fact.MEAL_STARTED_BY_DAY)
        assertTrue(plain(vm).contains("יעלה ויבא"))
        assertTrue(plain(vm).contains("ראש החדש הזה"))
        // Me'ein Shalosh too
        val ms = vm(this, "meein_shalosh", JewishDate(5787, JewishDate.SIVAN, 2), Service.MAARIV)
        ms.toggleChoice(Fact.FOOD_MEZONOT)
        assertFalse(plain(ms).contains("ראש החדש הזה"))
        ms.toggleChoice(Fact.MEAL_STARTED_BY_DAY)
        assertTrue(plain(ms).contains("ראש החדש הזה"))
    }

    /** By day the choice changes nothing: the meal's own day is today. */
    @Test
    fun mealStartedByDayChangesNothingByDay() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(this, "birkat_hamazon", JewishDate(5787, JewishDate.SIVAN, 1), Service.MINCHA)
        val before = plain(vm)
        assertTrue(before.contains("ראש החדש הזה"))
        vm.toggleChoice(Fact.MEAL_STARTED_BY_DAY)
        assertEquals(before, plain(vm))
    }
}
