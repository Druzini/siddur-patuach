package app.siddur.privacy

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** What the privacy policy promises, checked on the installed app (so a library cannot add a permission unnoticed). */
class PrivacyTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)

    @Test
    fun onlyTheKnownPermissionsAndNoInternet() {
        val asked = info.requestedPermissions.orEmpty().toSet()
        assertFalse(Manifest.permission.INTERNET in asked)
        // androidx.core adds its own app-private permission, named after the app.
        assertEquals(
            setOf("ACCESS_NOTIFICATION_POLICY", "ACCESS_COARSE_LOCATION", "ACCESS_FINE_LOCATION", "POST_NOTIFICATIONS",
                "SCHEDULE_EXACT_ALARM", "RECEIVE_BOOT_COMPLETED").map { "android.permission.$it" }.toSet(),
            asked.filterNot { it.startsWith(context.packageName) }.toSet(),
        )
    }

    @Test
    fun settingsAreNotBackedUpToTheCloud() =
        assertEquals(0, requireNotNull(info.applicationInfo).flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
}
