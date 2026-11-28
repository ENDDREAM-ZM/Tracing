package com.enddream.tracing.ui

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enddream.tracing.Notify
import com.enddream.tracing.Locate
import com.enddream.tracing.data.Prefs
import com.enddream.tracing.data.RouteRows
import kotlinx.coroutines.launch

@Composable
fun RouteScreen(
    city: String,
    line: String,
    direction: Int,
    from: String,
    to: String,
    refreshSec: Int,
    notifyOn: Boolean,
    onAskNotify: () -> Unit = {},
    highlightStation: String?,
    onNavigate: (Double, Double, String) -> Unit,
    onBack: () -> Unit,
    vm: RouteViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var isFav by remember { mutableStateOf(false) }
    var dir by remember { mutableIntStateOf(direction) }
    var alertStation by remember(line, dir) {
        mutableStateOf(com.enddream.tracing.data.AlertStore.get(line, dir))
    }
    var alerted by remember { mutableStateOf(false) }
    var hereStation by remember { mutableStateOf<String?>(null) }
    var alertAsk by remember { mutableStateOf<String?>(null) }
    var alertNoAsk by remember { mutableStateOf(false) }
    var alertMinutes by remember(line, dir) {
        mutableIntStateOf(
            com.enddream.tracing.data.AlertStore.minutes(line, dir).takeIf { it > 0 } ?: 3
        )
    }
    var navStation by remember { mutableStateOf<com.enddream.tracing.data.RailRow.Station?>(null) }
    var picked by remember(city, line, dir) { mutableStateOf(highlightStation.orEmpty()) }
    var showTimetable by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val headTo = RouteRows.lastStation(state.detail).ifBlank {
        if (dir == 1) to else from
    }
    val stationNames = state.detail?.data.orEmpty()
        .map { it.stationName.ifBlank { it.showName } }
    val favFrom = stationNames.firstOrNull().orEmpty()
    val favTo = RouteRows.lastStation(state.detail).ifBlank { to }

    LaunchedEffect(Unit) {
        alertNoAsk = Prefs.alertNoAsk(ctx)
        val armed = com.enddream.tracing.data.AlertStore.minutes(line, dir)
        if (armed > 0) {
            alertMinutes = armed
        } else {
            val dm = Prefs.alertMinutes(ctx)
            if (dm > 0) alertMinutes = dm
        }
    }

    LaunchedEffect(city, line, dir) {
        isFav = Prefs.isFavorite(ctx, city, line, dir, "bus")
        vm.load(city, line, dir)
        vm.loadRealtime(city, line, dir)
    }

    LaunchedEffect(city, line, dir, refreshSec) {
        while (true) {
            kotlinx.coroutines.delay(refreshSec * 1000L)
            vm.loadRealtime(city, line, dir)
        }
    }

    LaunchedEffect(state.detail, line, dir) {
        val d = state.detail ?: return@LaunchedEffect
        hereStation = null
        val pos = runCatching { Locate.current(ctx, maxAgeMs = 120_000L) }.getOrNull()
            ?: return@LaunchedEffect
        val stations = d.data.filter { it.lat != 0.0 && it.lon != 0.0 }
        val best = stations.minByOrNull {
            com.enddream.tracing.data.Geo.meters(pos.lat, pos.lng, it.lat, it.lon)
        } ?: return@LaunchedEffect
        val dist = com.enddream.tracing.data.Geo.meters(pos.lat, pos.lng, best.lat, best.lon)
        if (dist in 0.0..300.0) hereStation = best.stationName.ifBlank { best.showName }
    }

    LaunchedEffect(highlightStation, state.detail, state.buses) {
        val target = picked.ifBlank { highlightStation } ?: return@LaunchedEffect
        if (state.detail == null) return@LaunchedEffect
        val rows = RouteRows.build(state.detail, state.buses, state.speeds, state.etas)
        val idx = rows.indexOfFirst {
            it is com.enddream.tracing.data.RailRow.Station && it.name == target
        }
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    LaunchedEffect(alertStation, notifyOn, refreshSec) {
        val target = alertStation ?: return@LaunchedEffect
        if (!notifyOn) return@LaunchedEffect
        while (true) {
            vm.pollAlert(city, line, dir, target)
            kotlinx.coroutines.delay(refreshSec.coerceAtLeast(5) * 1000L)
        }
    }

    LaunchedEffect(state.alertRemain, alertStation, notifyOn, alertMinutes) {
        val target = alertStation ?: return@LaunchedEffect
        if (!notifyOn) return@LaunchedEffect
        if (alerted) return@LaunchedEffect
        val remain = state.alertRemain ?: return@LaunchedEffect
        if (remain <= alertMinutes.coerceAtLeast(1)) {
            alerted = true
            alertStation = null
            com.enddream.tracing.data.AlertStore.clear(line, dir)
            Notify.fire(
                ctx,
                ("$line|$target").hashCode(),
                "${displayLine(line)} 到站提醒",
                "车辆${alertMinutes}分钟内到达 $target 站，请准备上下车"
            )
        }
    }

    if (showTimetable) {
        BusTimetableScreen(
            city = city,
            line = line,
            direction = dir,
            onBack = { showTimetable = false }
        )
        return
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = TextPrimary
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "线路详情",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }
                Box(Modifier.width(48.dp))
            }

            GlassPanel(
                modifier = Modifier
                    .padding(horizontal = 14.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            displayLine(state.detail?.routeName ?: line),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "往 $headTo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        FavButton(
                            fav = isFav,
                            showLabel = true,
                            onClick = {
                                scope.launch {
                                    Prefs.toggleFavorite(
                                        ctx,
                                        com.enddream.tracing.data.Favorite(
                                            city, line, dir, favFrom, favTo, "bus"
                                        )
                                    )
                                    isFav = Prefs.isFavorite(ctx, city, line, dir, "bus")
                                }
                            }
                        )
                    }
                    val d0 = state.detail
                    if (d0 != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (d0.beginTime.isNotBlank()) TimeBadge(true, d0.beginTime, 10)
                            if (d0.endTime.isNotBlank()) TimeBadge(false, d0.endTime, 10)
                            Text(
                                "共 ${d0.data.size} 站",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                            Spacer(Modifier.weight(1f))
                        }
                        if (d0.commonts.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                d0.commonts,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpeedLegend()
                Spacer(Modifier.weight(1f))
                GlassChip(
                    corner = 12.dp,
                    onClick = {
                        dir = if (dir == 1) 2 else 1
                        alerted = false
                    }
                ) {
                    Text(
                        "换向",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                GlassChip(corner = 12.dp, onClick = { showTimetable = true }) {
                    Text(
                        "时刻表",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            when {
                state.loading && state.detail == null -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                state.error != null && state.detail == null -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.error ?: "加载失败", color = TextMuted)
                }

                else -> {
                    val d = state.detail
                    if (d != null) {
                        GlassPanel(
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 10.dp)
                                .weight(1f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            val rows = remember(d, state.buses, state.speeds, state.etas) {
                                RouteRows.build(d, state.buses, state.speeds, state.etas)
                            }
                            PullRefresh(
                                refreshing = state.loading,
                                onRefresh = {
                                    vm.load(city, line, dir)
                                    vm.loadRealtime(city, line, dir)
                                }
                            ) {
                            RailList(
                                rows = rows,
                                alertStation = alertStation,
                                onAlert = { name ->
                                    if (alertStation == name) {
                                        alertStation = null
                                        com.enddream.tracing.data.AlertStore.clear(line, dir)
                                    } else if (alertNoAsk) {
                                        alertStation = name
                                        com.enddream.tracing.data.AlertStore.arm(
                                            line, dir, name, alertMinutes.coerceAtLeast(1)
                                        )
                                    } else {
                                        alertAsk = name
                                    }
                                    alerted = false
                                    onAskNotify()
                                },
                                modifier = Modifier.padding(vertical = 6.dp),
                                alertLabel = "到站提醒",
                                currentStation = hereStation,
                                alertMinutes = alertMinutes,
                                highlightStation = picked.ifBlank { highlightStation },
                                listState = listState,
                                onStationClick = { st ->
                                    picked = st.name
                                    navStation = st
                                }
                            )
                            }
                        }
                    }
                }
            }
        }

        alertAsk?.let { name ->
            AlertMinutesDialog(
                station = name,
                defaultMinutes = alertMinutes,
                onDismiss = { alertAsk = null },
                onConfirm = { minutes, noAsk ->
                    alertStation = name
                    alertMinutes = minutes
                    com.enddream.tracing.data.AlertStore.arm(line, dir, name, minutes)
                    if (noAsk) {
                        alertNoAsk = true
                        scope.launch { Prefs.setAlertNoAsk(ctx, true) }
                    }
                    alerted = false
                    alertAsk = null
                },
                onCancelAlert = if (alertStation == name) {
                    {
                        alertStation = null
                        com.enddream.tracing.data.AlertStore.clear(line, dir)
                    }
                } else null
            )
        }

        navStation?.let { st ->
            GlassDialog(
                onDismissRequest = { navStation = null },
                title = st.name,
                buttons = {
                    GlassDialogButton("取消") { navStation = null }
                    Spacer(Modifier.width(8.dp))
                    GlassDialogButton("导航") {
                        navStation = null
                        onNavigate(st.lat, st.lng, "${st.name}站")
                    }
                }
            ) {
                Text(
                    "是否导航到「${st.name}」站？",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
