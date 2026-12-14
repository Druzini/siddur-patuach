package app.siddur.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.LevanaEnd
import app.siddur.core.settings.UserSettings
import app.siddur.ui.hebrew
import app.siddur.ui.levanaFromHebrew
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryTest {
    private fun repo(scope: TestScope): SettingsRepository {
        val dir = Files.createTempDirectory("ds").toFile()
        val store = PreferenceDataStoreFactory.create(scope = scope.backgroundScope) { File(dir, "s.preferences_pb") }
        return SettingsRepository(store, CustomsProfile.SEFARD_DEFAULT)
    }

    @Test
    fun freshStoreEmitsDefaults() = runTest(UnconfinedTestDispatcher()) {
        val r = repo(this)
        assertEquals(UserSettings(), r.settings.first())
        assertEquals(CustomsProfile.SEFARD_DEFAULT, r.customs.first())
    }

    @Test
    fun updatesArePersisted() = runTest(UnconfinedTestDispatcher()) {
        val r = repo(this)
        r.update { it.copy(woman = true, sickName = "משה בן שרה") }
        r.updateCustoms { it.copy(tachanunPesachSheni = true) }
        assertTrue(r.settings.first().woman)
        assertEquals("משה בן שרה", r.settings.first().sickName)
        assertTrue(r.customs.first().tachanunPesachSheni)
    }

    @Test
    fun levanaCustomsPersistOnlyAllowedValues() = runTest(UnconfinedTestDispatcher()) {
        val r = repo(this)
        r.updateCustoms { it.copy(kiddushLevanaFromDays = 3, kiddushLevanaUntil = LevanaEnd.HALF_MONTH) }
        assertEquals(3, r.customs.first().kiddushLevanaFromDays)
        assertEquals(LevanaEnd.HALF_MONTH, r.customs.first().kiddushLevanaUntil)
        // a value that is not offered is not saved: the last allowed one stays
        r.updateCustoms { it.copy(kiddushLevanaFromDays = 5) }
        assertEquals(3, r.customs.first().kiddushLevanaFromDays)
        r.updateCustoms { it.copy(kiddushLevanaFromDays = 7) }
        assertEquals(7, r.customs.first().kiddushLevanaFromDays)
    }

    @Test
    fun levanaLabelsCoverEveryOption() {
        assertEquals(listOf("3 ימים אחרי המולד", "7 ימים אחרי המולד"), CustomsProfile.LEVANA_FROM_DAYS.map { levanaFromHebrew(it) })
        assertEquals(LevanaEnd.entries.size, LevanaEnd.entries.map { it.hebrew }.toSet().size)
    }
}
