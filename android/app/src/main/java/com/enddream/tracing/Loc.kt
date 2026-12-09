package com.enddream.tracing

import android.content.Context

object Loc {

    data class Fix(
        val lat: Double,
        val lng: Double,
        val accuracy: Float,
        val city: String?,
        val district: String?,
        val aoi: String?,
        val address: String?,
        val adcode: String?
    )

    fun init(ctx: Context) = LocImpl.init(ctx)

    suspend fun once(ctx: Context, timeoutMs: Long = 8000L): Fix? = LocImpl.once(ctx, timeoutMs)

    fun fixAt(ctx: Context, lat: Double, lng: Double): Fix? = LocImpl.fixAt(ctx, lat, lng)

    fun toGcj02(ctx: Context, lat: Double, lng: Double): Pair<Double, Double> =
        LocImpl.toGcj02(ctx, lat, lng)

    fun localGcj02(lat: Double, lng: Double): Pair<Double, Double> = Gcj02.local(lat, lng)

    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float =
        LocImpl.distance(lat1, lng1, lat2, lng2)

    fun markInflight(ctx: Context) = LocImpl.markInflight(ctx)

    fun clearInflight(ctx: Context) = LocImpl.clearInflight(ctx)

    fun wasInflight(ctx: Context): Boolean = LocImpl.wasInflight(ctx)

    fun markBroken(ctx: Context) = LocImpl.markBroken(ctx)

    fun clearBroken(ctx: Context) = LocImpl.clearBroken(ctx)

    fun isBroken(ctx: Context): Boolean = LocImpl.isBroken(ctx)

    fun remember(fix: Fix) = LocImpl.remember(fix)
}
