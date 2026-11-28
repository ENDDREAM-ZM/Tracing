package com.enddream.tracing.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.util.concurrent.TimeUnit

class AmapTransitApi {

    data class BusSegment(
        val lineName: String,
        val bustype: String,
        val startName: String,
        val endName: String,
        val firstAtBoard: String,
        val lastAtBoard: String,
        val intervalMinutes: Int,
        val intervalText: String,
        val passDepotCount: Int,
        val passDepots: List<String>,
        val directionName: String,
        val price: String
    )

    private val client = okhttp3.OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun busSegments(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        type: Int = 5,
        reqNum: Int = 5
    ): List<BusSegment> = withContext(Dispatchers.IO) {
        val url = buildString {
            append("https://webapi.amap.com/subway/service/navigation/busExt?")
            append("x1=$x1&y1=$y1&x2=$x2&y2=$y2")
            append("&type=$type&Ver=3&req_num=$reqNum")
        }
        runCatching {
            val req = Request.Builder().url(url).header("User-Agent", UA).build()
            client.newCall(req).execute().use { r ->
                val root = json.parseToJsonElement(r.body?.string() ?: "{}").jsonObject
                val list = root["buslist"] as? JsonArray ?: return@use emptyList()
                val out = ArrayList<BusSegment>()
                list.forEach { s ->
                    val scheme = s as? JsonObject ?: return@forEach
                    val segs = scheme["segmentlist"] as? JsonArray ?: return@forEach
                    segs.forEach { g ->
                        val seg = g as? JsonObject ?: return@forEach
                        val bt = seg.str("bustype")
                        if (bt != "1" && bt != "16") return@forEach
                        out.add(
                            BusSegment(
                                lineName = seg.str("bus_key_name"),
                                bustype = bt,
                                startName = seg.str("startname"),
                                endName = seg.str("endname"),
                                firstAtBoard = seg.str("stationStartTime"),
                                lastAtBoard = seg.str("stationEndTime"),
                                intervalMinutes = parseInterval(seg.str("interval_desc")),
                                intervalText = seg.str("interval_desc"),
                                passDepotCount = seg.str("passdepotcount").toIntOrNull() ?: 0,
                                passDepots = seg.str("passdepotname")
                                    .split(" ")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() },
                                directionName = seg.str("directionName"),
                                price = seg.str("price")
                            )
                        )
                    }
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun JsonObject.str(k: String): String =
        runCatching { this[k]?.jsonPrimitive?.content.orEmpty() }.getOrDefault("")

    private fun parseInterval(desc: String): Int {
        if (desc.isBlank()) return 0
        val m = Regex("(\\d+)\\s*分钟").find(desc) ?: return 0
        return m.groupValues.getOrNull(1)?.toIntOrNull() ?: 0
    }

    companion object {
        private const val UA =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

        fun pick(
            list: List<BusSegment>,
            lineName: String,
            from: String
        ): BusSegment? {
            val norm = { s: String -> s.replace(" ", "").replace("(", "（").replace(")", "）") }
            val target = norm(lineName)
            val exact = list.filter { norm(it.lineName) == target }
            val fuzzy = list.filter {
                val n = norm(it.lineName)
                n.contains(target) || target.contains(n)
            }
            val pool = exact.ifEmpty { fuzzy }
            if (pool.isEmpty()) return null
            if (from.isBlank()) return pool.first()
            val f = norm(from)
            return pool.firstOrNull { norm(it.startName).contains(f) || f.contains(norm(it.startName)) }
                ?: pool.first()
        }
    }
}
