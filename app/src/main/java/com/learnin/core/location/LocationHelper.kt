package com.learnin.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Device location for the booking sheet's "Lokasi" field. Everything stays on the device: it reads the
 * phone's position once, turns it into a street-level text with [Geocoder], and fills the field. The student can
 * always edit that text, and can type it by hand when permission is denied or nothing is detected.
 */
object LocationHelper {
    /** Asked together; Android 12+ lets the person grant "approximate" only, which is enough here. */
    val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun hasPermission(context: Context): Boolean = permissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    /** The current address as text, or null when location is off, not available, or the lookup failed. */
    suspend fun currentAddress(context: Context): String? {
        if (!hasPermission(context)) return null
        val location = currentLocation(context) ?: return null
        return reverseGeocode(context, location)
    }

    @SuppressLint("MissingPermission") // checked by hasPermission() above
    private suspend fun currentLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        for (provider in providers) {
            val fix = runCatching {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }
            }.getOrNull()
            if (fix != null) return fix
        }
        return null
    }

    private suspend fun reverseGeocode(context: Context, location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("id", "ID"))
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(location.latitude, location.longitude, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) { if (cont.isActive) cont.resume(addresses.firstOrNull()) }
                    override fun onError(errorMessage: String?) { if (cont.isActive) cont.resume(null) }
                })
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull() }.getOrNull()
            }
        }
        return address?.toReadableLine()
    }

    /** "Jl. Contoh, Cengkareng, Jakarta Barat"; falls back to the full address line if those parts are missing. */
    private fun Address.toReadableLine(): String? {
        val parts = listOfNotNull(thoroughfare, subLocality, subAdminArea ?: locality)
            .filter { it.isNotBlank() }.distinct()
        return parts.joinToString(", ").ifBlank { getAddressLine(0) }?.ifBlank { null }
    }
}
