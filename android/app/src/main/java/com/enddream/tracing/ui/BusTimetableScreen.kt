package com.enddream.tracing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.enddream.tracing.data.RouteCache
import com.enddream.tracing.data.api.AmapTransitApi
import com.enddream.tracing.data.api.BusApi
import com.enddream.tracing.data.api.DepartGroup
import com.enddream.tracing.data.api.RouteDetail

@Composable
fun BusTimetableScreen(
    city: String,
    line: String,
    direction: Int,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var detail by remember(line, direction) { mutableStateOf<RouteDetail?>(null) }
    var groups by remember(line, direction) { mutableStateOf<List<DepartGroup>>(emptyList()) }
    var loading by remember(line, direction) { mutableStateOf(true) }
    var amapSeg by remember(line, direction) {
        mutableStateOf<AmapTransitApi.BusSegment?>(null)
    }
    var amapTried by remember(line, direction) { mutableStateOf(false) }

    LaunchedEffect(city, line, direction) {
        loading = true
        val api = BusApi()
        val d = runCatching { RouteCache.get(api, city, line, direction) }.getOrNull()
        detail = d
        val list = if (d != null) {
            runCatching { api.depart(city, d.routeId, direction) }.getOrDefault(emptyList())
        } else emptyList()
        groups = list
        loading = false
        val first0 = d?.data?.firstOrNull()
        val last0 = d?.data?.lastOrNull()
        if (first0 != null && last0 != null) {
            val segs = runCatching {
                AmapTransitApi().busSegments(
                    first0.lon, first0.lat, last0.lon, last0.lat, reqNum = 10
                )
            }.getOrDefault(emptyList())
            amapSeg = AmapTransitApi.pick(segs, line, first0.stationName.ifBlank { first0.showName })
        }
        amapTried = true
    }

    val start = detail?.data?.firstOrNull()?.let { it.stationName.ifBlank { it.showName } }.orEmpty()
    val end = detail?.data?.lastOrNull()?.let { it.stationName.ifBlank { it.showName } }.orEmpty()
    val first = detail?.beginTime.orEmpty()
        .ifBlank { detail?.firstLast?.firstOrNull()?.first.orEmpty() }
    val last = detail?.endTime.orEmpty()
        .ifBlank { detail?.firstLast?.firstOrNull()?.last.orEmpty() }
    val nowMinute = remember { java.util.Calendar.getInstance().let { it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE) } }
    var openPalm by remember(groups) {
        mutableStateOf(groups.indexOfFirst { it.isNow == 1 })
    }

    Box(Modifier.fillMaxSize()) {
        GlassFrosted(modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp)) {}

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = TextPrimary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        displayLine(line),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        "$start → $end",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            GlassPanel(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TimeBadge(true, first.ifBlank { "—" }, 11)
                        Spacer(Modifier.width(10.dp))
                        TimeBadge(false, last.ifBlank { "—" }, 11)
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (detail?.planTime.orEmpty().isNotBlank())
                                "起点预计发车 ${detail?.planTime}"
                            else "",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            if (amapTried) {
                Spacer(Modifier.height(10.dp))
                GlassPanel(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        val a = amapSeg
                        val groups = estimatedGroups(a)
                        Text(
                            "高德地图发车时刻表",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        NoticeBar("发车时刻按固定发车间隔推算，仅供参考，请提前候车")
                        Spacer(Modifier.height(6.dp))
                        if (a == null) {
                            Text(
                                "高德未收录该线路",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else if (groups.isEmpty()) {
                            Text(
                                "暂无时刻表",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            AmapHourGroups(groups, nowMinute)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            GlassPanel(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 10.dp)
                    .weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("正在获取时刻表…", color = TextMuted)
                    }

                    groups.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("该线路无发车时刻表", color = TextMuted)
                    }

                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        item {
                            Text(
                                "掌上公交发车时刻表",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                            )
                            NoticeBar(
                                "时刻表基于历史数据统计，仅供参考，请提前候车",
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        itemsIndexed(groups) { i, g ->
                            DepartGroupRow(
                                group = g,
                                nowMinute = nowMinute,
                                last = i == groups.lastIndex,
                                expanded = oneRowOf(g) || i == openPalm,
                                collapsible = !oneRowOf(g),
                                onToggle = { openPalm = if (i == openPalm) -1 else i }
                            )
                        }
                        item { Spacer(Modifier.height(10.dp)) }
                    }
                }
            }
        }
    }
}

private data class HourGroup(val label: String, val from: Int, val to: Int, val times: List<String>)

private fun estimatedGroups(seg: AmapTransitApi.BusSegment?): List<HourGroup> {
    if (seg == null) return emptyList()
    val step = seg.intervalMinutes
    if (step <= 0) return emptyList()
    val start = clockMinutes(seg.firstAtBoard)
    val end = clockMinutes(seg.lastAtBoard)
    if (start < 0 || end < 0 || end <= start) return emptyList()
    val bounds = listOf(
        start to minOf(10 * 60, end),
        10 * 60 to minOf(16 * 60, end),
        16 * 60 to end
    )
    val out = ArrayList<HourGroup>(3)
    bounds.forEach { (a, b) ->
        if (b <= a) return@forEach
        val times = ArrayList<String>()
        var t = start + ((a - start).coerceAtLeast(0) / step) * step
        if (t < a) t += step
        while (t < b && times.size < 120) {
            times.add(String.format(java.util.Locale.CHINA, "%02d:%02d", t / 60, t % 60))
            t += step
        }
        if (times.isNotEmpty()) {
            out.add(
                HourGroup(
                    label = String.format(java.util.Locale.CHINA, "%02d:%02d-%02d:%02d", a / 60, a % 60, b / 60, b % 60),
                    from = a,
                    to = b,
                    times = times
                )
            )
        }
    }
    return out
}

@Composable
private fun AmapHourGroups(groups: List<HourGroup>, nowMinute: Int) {
    var openIdx by remember(groups) {
        mutableStateOf(groups.indexOfFirst { nowMinute >= it.from && nowMinute < it.to }.coerceAtLeast(0))
    }
    groups.forEachIndexed { i, g ->
        val open = i == openIdx
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { openIdx = if (open) -1 else i }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    g.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    color = if (open) MaterialTheme.colorScheme.primary else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (open) {
                FlowTimes(g.times, nowMinute)
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun NoticeBar(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(13.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "!",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = androidx.compose.ui.graphics.Color.White
            )
        }
        Spacer(Modifier.width(7.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
    }
}

private const val ONE_ROW_TIMES = 5

private fun oneRowOf(group: DepartGroup): Boolean =
    group.times.count { it.time.isNotBlank() } <= ONE_ROW_TIMES

@Composable
private fun DepartGroupRow(
    group: DepartGroup,
    nowMinute: Int,
    last: Boolean,
    expanded: Boolean = true,
    collapsible: Boolean = false,
    onToggle: () -> Unit = {}
) {
    val times = group.times.filter { it.time.isNotBlank() }
    if (times.isEmpty()) return
    val current = group.isNow == 1
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (collapsible) Modifier.clickable { onToggle() } else Modifier)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(
                        if (current) MaterialTheme.colorScheme.primary else TextMuted.copy(alpha = 0.5f),
                        RoundedCornerShape(3.dp)
                    )
            )
            Spacer(Modifier.width(7.dp))
            Text(
                group.group,
                style = MaterialTheme.typography.titleSmall,
                fontSize = 13.sp,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                color = if (current) MaterialTheme.colorScheme.primary else TextPrimary
            )
            Spacer(Modifier.width(6.dp))
            Text(
                when (group.peak) {
                    1 -> "高峰"
                    2 -> "晚高峰"
                    else -> ""
                },
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.primary
            )
            if (collapsible) {
                Spacer(Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (expanded) FlowTimes(times.map { it.time }, nowMinute)
        if (!last) {
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FlowTimes(times: List<String>, nowMinute: Int) {
    val next = times.firstOrNull { clockMinutes(it) >= nowMinute }
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        times.forEach { t ->
            val isNext = t == next
            GlassChip(corner = 7.dp, selected = isNext) {
                Text(
                    t,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 12.sp,
                    color = chipContentColor(isNext),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private fun clockMinutes(text: String): Int {
    val t = text.trim()
    val h = t.substringBefore(":").toIntOrNull() ?: return -1
    val m = t.substringAfter(":", "").take(2).toIntOrNull() ?: return -1
    return h * 60 + m
}
