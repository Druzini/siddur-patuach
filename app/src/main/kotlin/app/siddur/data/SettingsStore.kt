package app.siddur.data

import app.siddur.core.settings.UserSettings
import kotlinx.coroutines.flow.Flow

/** Read and change the saved settings (the DataStore repository, or a fake in tests). */
interface SettingsStore {
    val settings: Flow<UserSettings>
    suspend fun update(f: (UserSettings) -> UserSettings)
}
