package com.v4x1.tawba.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

private val RECENT = 2.hours
private val WAIT = 10.seconds

/** One approximate position from Android itself. No Google services and no network code of our own. */
@Singleton
class DeviceLocation @Inject constructor(@ApplicationContext private val context: Context) {

    private val manager = context.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun isEnabled(): Boolean = manager != null && LocationManagerCompat.isLocationEnabled(manager)

    /**
     * Where the phone is, in ten seconds at most. A position it already has is used at once when it
     * is recent; otherwise all its ways of finding one are asked together and the first answer wins.
     */
    suspend fun current(): Location? {
        if (manager == null || !hasPermission()) return null
        val known = lastKnown()
        if (known != null && age(known) < RECENT) return known

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }

        val fresh = withTimeoutOrNull(WAIT) {
            channelFlow {
                providers.forEach { provider -> launch { request(provider)?.let { send(it) } } }
            }.firstOrNull()
        }
        // An older position is still far better than none: prayer times change little over a few kilometres.
        return fresh ?: known ?: lastKnown()
    }

    /** The newest position any app on the phone has already received. */
    @SuppressLint("MissingPermission")
    private fun lastKnown(): Location? = manager?.allProviders.orEmpty()
        .mapNotNull { runCatching { manager?.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.elapsedRealtimeNanos }

    private fun age(location: Location): Duration =
        (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos).nanoseconds

    @SuppressLint("MissingPermission")
    private suspend fun request(provider: String): Location? = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        try {
            LocationManagerCompat.getCurrentLocation(
                manager!!,
                provider,
                signal,
                ContextCompat.getMainExecutor(context),
            ) { if (continuation.isActive) continuation.resume(it) }
        } catch (_: SecurityException) {
            // Older Android versions refuse the GPS provider with approximate permission only.
            continuation.resume(null)
        } catch (_: IllegalArgumentException) {
            continuation.resume(null)
        }
    }
}
