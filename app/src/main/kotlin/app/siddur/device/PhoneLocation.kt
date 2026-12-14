package app.siddur.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

sealed interface Fix {
    data class At(val lat: Double, val lon: Double, val altitudeM: Double?) : Fix
    data object NoPermission : Fix
    data object NoFix : Fix
}

/** The phone's position, from its own GPS receiver only: nothing is sent to any location service. */
interface PhoneLocation { suspend fun current(): Fix }

class AndroidPhoneLocation(context: Context) : PhoneLocation {
    private val app = context.applicationContext
    private val lm = app.getSystemService(LocationManager::class.java)

    override suspend fun current(): Fix {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return Fix.NoPermission
        val loc = try {
            withTimeoutOrNull(30_000) { fresh() } ?: recent()
        } catch (_: SecurityException) { return Fix.NoPermission }
        return loc?.let { Fix.At(it.latitude, it.longitude, if (it.hasAltitude()) it.altitude else null) } ?: Fix.NoFix
    }

    @Suppress("MissingPermission")
    private suspend fun fresh(): Location? = suspendCancellableCoroutine { cont ->
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) { cont.resume(null); return@suspendCancellableCoroutine }
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(lm, LocationManager.GPS_PROVIDER, signal, Executors.newSingleThreadExecutor()) { cont.resume(it) }
    }

    /** A GPS fix from the last 30 minutes, if the phone has one. */
    @Suppress("MissingPermission")
    private fun recent(): Location? = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        ?.takeIf { System.currentTimeMillis() - it.time < 30 * 60_000 }
}
