package com.husnitalip.rekodauto.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class Place(val lat: Double, val lng: Double, val address: String)

object LocationHelper {

    /** Caller must hold a location permission. Returns null if no fix is available. */
    @SuppressLint("MissingPermission")
    suspend fun currentPlace(context: Context): Place? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        val loc: android.location.Location = suspendCancellableCoroutine<android.location.Location?> { cont ->
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
            cont.invokeOnCancellation { cts.cancel() }
        } ?: return null
        val address = reverseGeocode(context, loc.latitude, loc.longitude)
        return Place(loc.latitude, loc.longitude, address ?: "%.5f, %.5f".format(loc.latitude, loc.longitude))
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(context: Context, lat: Double, lng: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            if (Build.VERSION.SDK_INT >= 33) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lng, 1) { list -> cont.resume(list.firstOrNull()?.getAddressLine(0)) }
                }
            } else withContext(Dispatchers.IO) {
                geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0)
            }
        } catch (e: Exception) { null }
    }

    fun openInMaps(context: Context, name: String, address: String, lat: Double?, lng: Double?) {
        val q = Uri.encode(listOf(name, address).filter { it.isNotBlank() }.joinToString(", "))
        val uri = if (lat != null && lng != null) Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(name.ifBlank { "Workshop" })})")
        else Uri.parse("geo:0,0?q=$q")
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
