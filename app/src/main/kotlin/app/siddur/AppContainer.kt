package app.siddur

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import app.siddur.core.content.PrayerAssembler
import app.siddur.core.content.SiddurContent
import app.siddur.core.place.CityList
import app.siddur.reminders.AndroidAlarms
import app.siddur.reminders.PrefsScheduled
import app.siddur.reminders.ReminderSync
import app.siddur.core.settings.CustomsProfile
import app.siddur.data.SettingsRepository

private val Context.dataStore by preferencesDataStore(name = "settings")

/** App-wide singletons: the siddur content and saved settings. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val content: SiddurContent by lazy { SiddurContent.load(app.assets.open("siddur_sefard.json").bufferedReader().readText()) }
    val assembler: PrayerAssembler by lazy { PrayerAssembler(content) }
    val appContext: Context get() = app
    val alarms by lazy { AndroidAlarms(app) }
    val scheduled by lazy { PrefsScheduled(app) }
    val reminderSync by lazy { ReminderSync(alarms, scheduled) }
    val cities: CityList by lazy { CityList.parse(app.assets.open("cities.json").bufferedReader().readText()) }
    val settings = SettingsRepository(
        app.dataStore,
        CustomsProfile.load(app.assets.open("customs_sefard_default.json").bufferedReader().readText()),
    )

    companion object {
        @Volatile private var instance: AppContainer? = null
        fun get(context: Context) = instance ?: synchronized(this) { instance ?: AppContainer(context).also { instance = it } }
    }
}
