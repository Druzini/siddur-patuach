package app.siddur.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.siddur.core.settings.CustomsProfile
import app.siddur.core.settings.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Saves the user's settings and customs on the device, as JSON in DataStore. */
class SettingsRepository(private val store: DataStore<Preferences>, private val defaultCustoms: CustomsProfile) : SettingsStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val settingsKey = stringPreferencesKey("user_settings")
    private val customsKey = stringPreferencesKey("customs")

    override val settings: Flow<UserSettings> = store.data.map { p ->
        p[settingsKey]?.let { runCatching { json.decodeFromString(UserSettings.serializer(), it) }.getOrNull() } ?: UserSettings()
    }

    val customs: Flow<CustomsProfile> = store.data.map { p ->
        p[customsKey]?.let { runCatching { json.decodeFromString(CustomsProfile.serializer(), it) }.getOrNull()?.validated() } ?: defaultCustoms
    }

    override suspend fun update(f: (UserSettings) -> UserSettings) {
        store.edit { p ->
            val current = p[settingsKey]?.let { runCatching { json.decodeFromString(UserSettings.serializer(), it) }.getOrNull() } ?: UserSettings()
            p[settingsKey] = json.encodeToString(UserSettings.serializer(), f(current))
        }
    }

    suspend fun updateCustoms(f: (CustomsProfile) -> CustomsProfile) {
        store.edit { p ->
            val current = p[customsKey]?.let { runCatching { json.decodeFromString(CustomsProfile.serializer(), it) }.getOrNull()?.validated() } ?: defaultCustoms
            // Only offered values are saved: a Kiddush Levana start other than 3 or 7 days keeps the current one.
            val next = f(current).let { if (it.kiddushLevanaFromDays in CustomsProfile.LEVANA_FROM_DAYS) it else it.copy(kiddushLevanaFromDays = current.kiddushLevanaFromDays) }
            p[customsKey] = json.encodeToString(CustomsProfile.serializer(), next)
        }
    }
}
