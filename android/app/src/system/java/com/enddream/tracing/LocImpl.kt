package com.enddream.tracing

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

object LocImpl {

    private const val SAFE = "loc_safe"

    private val lock = Mutex()

    @Volatile
    private var pending: CancellableContinuation<Loc.Fix?>? = null

    fun markInflight(ctx: Context) {
        runCatching {
            ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).edit()
                .putBoolean("inflight", true).apply()
        }
    }

    fun clearInflight(ctx: Context) {
        runCatching {
            ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).edit()
                .putBoolean("inflight", false).apply()
        }
    }

    fun wasInflight(ctx: Context): Boolean = runCatching {
        ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).getBoolean("inflight", false)
    }.getOrDefault(false)

    fun markBroken(ctx: Context) {
        runCatching {
            ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).edit()
                .putBoolean("broken", true).apply()
        }
    }

    fun clearBroken(ctx: Context) {
        runCatching {
            ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).edit()
                .putBoolean("broken", false).apply()
        }
    }

    fun isBroken(ctx: Context): Boolean = false

    fun init(ctx: Context) {}

    private fun granted(ctx: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    private fun accuracyOf(l: Location): Float = if (l.hasAccuracy()) l.accuracy else 9999f

    private fun usable(l: Location): Boolean {
        val age = System.currentTimeMillis() - l.time
        if (age > 3 * 60 * 1000) return false
        if (!l.hasAccuracy()) return true
        return l.accuracy <= 500f
    }

    @SuppressLint("MissingPermission")
    private fun bestKnown(lm: LocationManager): Location? = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    ).mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        .filter { usable(it) }
        .minByOrNull { accuracyOf(it) }

    @SuppressLint("MissingPermission")
    private suspend fun awaitFix(ctx: Context, timeoutMs: Long): Location? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val cached = bestKnown(lm)
        val fresh = cached?.takeIf { System.currentTimeMillis() - it.time <= 60_000 && accuracyOf(it) <= 200f }
        if (fresh != null) return fresh
        var best = cached
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Unit> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        val cur = best
                        if (cur == null || accuracyOf(location) < accuracyOf(cur)) best = location
                        if (location.hasAccuracy() && location.accuracy <= 100f) {
                            runCatching { lm.removeUpdates(this) }
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }

                    override fun onProviderEnabled(provider: String) {}

                    override fun onProviderDisabled(provider: String) {}

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                }
                val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                    .filter { p -> runCatching { lm.isProviderEnabled(p) }.getOrDefault(false) }
                if (providers.isEmpty()) {
                    if (cont.isActive) cont.resume(Unit)
                    return@suspendCancellableCoroutine
                }
                providers.forEach { p ->
                    runCatching {
                        lm.requestLocationUpdates(p, 0L, 0f, listener, Looper.getMainLooper())
                    }
                }
                cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
            }
        }
        val pool = listOfNotNull(best, cached)
        return pool.minByOrNull { accuracyOf(it) }
    }

    private fun geocode(ctx: Context, lat: Double, lng: Double): Triple<String?, String?, String?> {
        return runCatching {
            val g = Geocoder(ctx, Locale.CHINA)
            @Suppress("DEPRECATION")
            val a = g.getFromLocation(lat, lng, 1).orEmpty().firstOrNull()
                ?: return@runCatching Triple(null, null, null)
            val city = a.locality?.trim()?.takeIf { it.isNotBlank() }
                ?: a.subAdminArea?.trim()?.takeIf { it.isNotBlank() }
            val district = a.subLocality?.trim()?.takeIf { it.isNotBlank() }
                ?: a.locality?.trim()?.takeIf { it.isNotBlank() }
            val address = listOfNotNull(a.adminArea, a.locality, a.subLocality, a.thoroughfare)
                .joinToString("").takeIf { it.isNotBlank() }
            Triple(city, district, address)
        }.getOrDefault(Triple(null, null, null))
    }

    suspend fun once(ctx: Context, timeoutMs: Long = 8000L): Loc.Fix? = lock.withLock {
        if (!granted(ctx)) return@withLock null
        markInflight(ctx)
        val raw = awaitFix(ctx, timeoutMs)
        clearInflight(ctx)
        if (raw == null) return@withLock null
        val (lat, lng) = Gcj02.local(raw.latitude, raw.longitude)
        val (city, district, address) = geocode(ctx, raw.latitude, raw.longitude)
        val fix = Loc.Fix(
            lat = lat,
            lng = lng,
            accuracy = accuracyOf(raw),
            city = city,
            district = district,
            aoi = null,
            address = address,
            adcode = null
        )
        remember(fix)
        fix
    }

    private var lastKnown: Pair<Long, Loc.Fix>? = null

    fun remember(fix: Loc.Fix) {
        lastKnown = System.currentTimeMillis() to fix
    }

    fun fixAt(ctx: Context, lat: Double, lng: Double): Loc.Fix? {
        val cached = lastKnown?.second ?: return null
        val d = distance(lat, lng, cached.lat, cached.lng)
        return if (d in 0f..1500f) cached else null
    }

    fun toGcj02(ctx: Context, lat: Double, lng: Double): Pair<Double, Double> =
        Gcj02.local(lat, lng)

    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float =
        Gcj02.distance(lat1, lng1, lat2, lng2)
}
