package com.enddream.tracing

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.location.CoordinateConverter
import com.amap.api.location.DPoint
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object LocImpl {

    private const val SAFE = "loc_safe"

    private val lock = Mutex()

    @Volatile
    private var ready = false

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

    fun isBroken(ctx: Context): Boolean = runCatching {
        ctx.getSharedPreferences(SAFE, Context.MODE_PRIVATE).getBoolean("broken", false)
    }.getOrDefault(false)

    fun init(ctx: Context) {
        if (ready) return
        ready = true
        runCatching {
            val app = ctx.applicationContext
            AMapLocationClient.updatePrivacyShow(app, true, true)
            AMapLocationClient.updatePrivacyAgree(app, true)
            AMapLocationClientOption.setLocationProtocol(
                AMapLocationClientOption.AMapLocationProtocol.HTTPS
            )
        }
    }

    private fun option(timeout: Long): AMapLocationClientOption =
        AMapLocationClientOption().apply {
            setLocationMode(AMapLocationClientOption.AMapLocationMode.Hight_Accuracy)
            setOnceLocation(true)
            setOnceLocationLatest(true)
            setNeedAddress(true)
            setMockEnable(false)
            setLocationCacheEnable(true)
            setHttpTimeOut(timeout.coerceIn(3000L, 15000L))
            setGeoLanguage(AMapLocationClientOption.GeoLanguage.ZH)
        }

    private fun fixOf(a: AMapLocation): Loc.Fix = Loc.Fix(
        lat = a.latitude,
        lng = a.longitude,
        accuracy = a.accuracy,
        city = a.city?.trim()?.takeIf { it.isNotBlank() },
        district = a.district?.trim()?.takeIf { it.isNotBlank() },
        aoi = a.aoiName?.trim()?.takeIf { it.isNotBlank() },
        address = a.address?.trim()?.takeIf { it.isNotBlank() },
        adcode = a.adCode?.trim()?.takeIf { it.isNotBlank() }
    )

    private val main = Handler(Looper.getMainLooper())

    private fun post(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching(block)
        } else {
            main.post { runCatching(block) }
        }
    }

    private suspend fun locClientOf(ctx: Context): AMapLocationClient? {
        var made: AMapLocationClient? = null
        withContext(Dispatchers.Main.immediate) {
            made = runCatching {
                AMapLocationClient(Looper.getMainLooper(), ctx.applicationContext).also { c ->
                    c.setLocationListener { loc ->
                        val cont = pending ?: return@setLocationListener
                        if (!cont.isActive) return@setLocationListener
                        val fix = if (loc != null && loc.errorCode == 0) {
                            runCatching { fixOf(loc) }.getOrNull()
                        } else {
                            null
                        }
                        cont.resume(fix)
                    }
                }
            }.getOrNull()
        }
        return made
    }

    suspend fun once(ctx: Context, timeoutMs: Long = 8000L): Loc.Fix? = lock.withLock {
        markInflight(ctx)
        init(ctx)
        val client = locClientOf(ctx)
        if (client == null) {
            return@withLock null
        }
        val fix = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<Loc.Fix?> { cont ->
                pending = cont
                post {
                    client.setLocationOption(option(timeoutMs))
                    client.startLocation()
                }
            }
        }
        pending = null
        post {
            client.stopLocation()
            client.onDestroy()
        }
        clearInflight(ctx)
        if (fix != null) remember(fix)
        fix
    }

    private var lastKnown: Pair<Long, Loc.Fix>? = null

    fun remember(fix: Loc.Fix) {
        lastKnown = System.currentTimeMillis() to fix
    }

    fun fixAt(ctx: Context, lat: Double, lng: Double): Loc.Fix? {
        val cached = lastKnown?.second
        if (cached != null) {
            val d = distance(lat, lng, cached.lat, cached.lng)
            if (d in 0f..1500f) return cached
        }
        return null
    }

    fun toGcj02(ctx: Context, lat: Double, lng: Double): Pair<Double, Double> {
        if (lat == 0.0 || lng == 0.0) return lat to lng
        init(ctx)
        val sdk = runCatching {
            val c = CoordinateConverter(ctx.applicationContext)
            c.from(CoordinateConverter.CoordType.GPS)
            c.coord(DPoint(lat, lng))
            val p = c.convert()
            p.latitude to p.longitude
        }.getOrNull()
        if (sdk != null && sdk.first != 0.0) return sdk
        return Gcj02.local(lat, lng)
    }

    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float =
        runCatching {
            CoordinateConverter.calculateLineDistance(
                DPoint(lat1, lng1),
                DPoint(lat2, lng2)
            )
        }.getOrDefault(-1f)
}
