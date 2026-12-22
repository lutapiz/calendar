package com.example.data.local

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class LocalPlaceResult(
    val displayName: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Fetches current device coordinates using Android LocationManager (no Play Services needed)
 * and resolves a readable local place name with Geocoder when available.
 */
object LocationHelper {

    fun formatCoordinates(lat: Double, lng: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        return String.format(Locale.US, "%.4f° %s, %.4f° %s", abs(lat), latDir, abs(lng), lngDir)
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentPlace(context: Context): Result<LocalPlaceResult> =
        withContext(Dispatchers.IO) {
            try {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                    ?: return@withContext Result.failure(IllegalStateException("Location service unavailable."))

                val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
                val netEnabled = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
                val passiveEnabled = runCatching { lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) }.getOrDefault(false)

                val preferredProvider = when {
                    netEnabled -> LocationManager.NETWORK_PROVIDER
                    gpsEnabled -> LocationManager.GPS_PROVIDER
                    passiveEnabled -> LocationManager.PASSIVE_PROVIDER
                    else -> null
                }

                // Prefer a fresh fix when a provider is active, falling back to best last-known fix.
                var location: Location? = if (preferredProvider != null) {
                    withTimeoutOrNull(8_000L) {
                        requestSingleFix(context, lm, preferredProvider)
                    }
                } else {
                    null
                }

                if (location == null) {
                    val candidates = listOf(
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.GPS_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER
                    ).mapNotNull { provider ->
                        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                    }
                    location = candidates.maxByOrNull { it.time }
                }

                if (location == null) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (!gpsEnabled && !netEnabled) {
                                "Turn on device location or type a place name manually."
                            } else {
                                "Couldn't get location right now. You can type it manually."
                            }
                        )
                    )
                }

                val name = reverseGeocodeName(context, location.latitude, location.longitude)
                    .ifBlank { formatCoordinates(location.latitude, location.longitude) }

                Result.success(
                    LocalPlaceResult(
                        displayName = name,
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        lm: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(
                    provider,
                    signal,
                    context.mainExecutor
                ) { loc ->
                    if (cont.isActive) cont.resume(loc)
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { lm.removeUpdates(this) }
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) {
                    runCatching { lm.removeUpdates(this) }
                    if (cont.isActive) cont.resume(null)
                }
            }
            cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
            try {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun reverseGeocodeName(context: Context, lat: Double, lng: Double): String {
        return try {
            if (!Geocoder.isPresent()) return ""
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            val addr = addresses?.firstOrNull() ?: return ""
            val parts = listOfNotNull(
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() } ?: addr.subAdminArea?.takeIf { it.isNotBlank() },
                addr.adminArea?.takeIf { it.isNotBlank() }
            ).distinct()
            if (parts.isNotEmpty()) {
                parts.joinToString(", ")
            } else {
                addr.getAddressLine(0).orEmpty().take(80)
            }
        } catch (_: Exception) {
            ""
        }
    }
}
