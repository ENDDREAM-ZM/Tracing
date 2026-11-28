package com.enddream.tracing.ui

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enddream.tracing.Notify
import com.enddream.tracing.data.Prefs
import com.enddream.tracing.data.MetroPredict
import com.enddream.tracing.data.Geo
import com.enddream.tracing.data.MetroTransfer
import com.enddream.tracing.Locate
import com.enddream.tracing.data.MetroTimetable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun MetroPage(
    city: String,
    notifyOn: Boolean,
    onAskNotify: () -> Unit = {},
    onNavigate: (name: String, lat: Double, lng: Double) -> Unit,
    vm: MetroViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var alertStation by remember { mutableStateOf<String?>(null) }
    var alertMinutes by remember { mutableIntStateOf(3) }
    val alertKey = state.selectedLine?.fullName.orEmpty() + "|" + if (state.reverse) 2 else 1
    LaunchedEffect(alertKey) {
        alertStation = com.enddream.tracing.data.AlertStore.get(
            state.selectedLine?.fullName.orEmpty(),
            if (state.reverse) 2 else 1
        )
        val armed = com.enddream.tracing.data.AlertStore.minutes(
            state.selectedLine?.fullName.orEmpty(),
            if (state.reverse) 2 else 1
        )
        if (armed > 0) alertMinutes = armed
    }
    var alerted by remember { mutableStateOf(false) }
    var detailStation by remember { mutableStateOf<com.enddream.tracing.data.RailRow.Station?>(null) }
    var transferAsk by remember { mutableStateOf<com.enddream.tracing.data.MetroLineRow?>(null) }
    var currentStation by remember { mutableStateOf<String?>(null) }
    var alertAsk by remember { mutableStateOf<String?>(null) }
    var alertNoAsk by remember { mutableStateOf(false) }
    var showTimetable by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(city) { vm.loadCities(city, auto = true) }

    LaunchedEffect(Unit) {
        if (Prefs.metroNoticeOff(ctx)) vm.noticeOff = true
        val dm = Prefs.alertMinutes(ctx)
        vm.setAlertDefault(dm)
        alertMinutes = if (dm > 0) dm else 3
        alertNoAsk = Prefs.alertNoAsk(ctx)
    }

    BackHandler(enabled = showTimetable || state.selectedLine != null || state.city != null) {
        when {
            showTimetable -> showTimetable = false
            state.selectedLine != null -> vm.backToLines()
            else -> vm.backToCities()
        }
    }

    LaunchedEffect(state.selectedLine, state.reverse) {
        val line = state.selectedLine ?: return@LaunchedEffect
        vm.loadNotice(line, if (state.reverse) 2 else 1)
    }

    LaunchedEffect(state.selectedLine?.fullName, state.reverse) {
        val line = state.selectedLine ?: return@LaunchedEffect
        currentStation = null
        if (line.stations.isEmpty()) return@LaunchedEffect
        val pos = runCatching { Locate.current(ctx, maxAgeMs = 120_000L) }.getOrNull()
            ?: return@LaunchedEffect
        val best = line.stations
            .filter { it.lat != 0.0 && it.lng != 0.0 }
            .minByOrNull { Geo.meters(pos.lat, pos.lng, it.lat, it.lng) }
            ?: return@LaunchedEffect
        val d = Geo.meters(pos.lat, pos.lng, best.lat, best.lng)
        if (d in 0.0..600.0) currentStation = best.name
    }

    LaunchedEffect(state.selectedLine, alertStation, state.minuteOfDay, alertMinutes) {
        val target = alertStation ?: return@LaunchedEffect
        if (alerted) return@LaunchedEffect
        val line = state.selectedLine ?: return@LaunchedEffect
        val st = line.stations.firstOrNull { it.name == target } ?: return@LaunchedEffect
        val selfIds = lineIdsOf(state.lineIdMap, line)
        val entry = state.times[st.si].orEmpty()
            .filter { selfIds.isEmpty() || it.lineId in selfIds }
        val peak = MetroTimetable.isPeak(state.minuteOfDay)
        val limit = alertMinutes.coerceAtLeast(1)
        val soon = entry.any { t ->
            val first = MetroTimetable.twoArrivals(t.first, t.last, state.minuteOfDay, peak)
                .firstOrNull() ?: return@any false
            val m = minutesOf(first) ?: return@any false
            m <= limit
        }
        if (soon) {
            alerted = true
            alertStation = null
            com.enddream.tracing.data.AlertStore.clear(
                line.fullName,
                if (state.reverse) 2 else 1
            )
            Notify.fire(
                ctx,
                ("metro|${line.fullName}|$target").hashCode(),
                "${displayMetroLine(line.fullName)} 到站提醒",
                "列车${limit}分钟内到达 $target 站，请准备上下车"
            )
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
            .padding(top = LocalTopInset.current)
    ) {
        state.notice?.let { n ->
            Spacer(Modifier.height(2.dp))
            NoticeBanner(
                notice = n,
                onDismiss = { forever ->
                    vm.dismissNotice(forever)
                    if (forever) scope.launch { Prefs.setMetroNoticeOff(ctx, true) }
                }
            )
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.weight(1f)) {
            val line = state.selectedLine
            val mc = state.city

            when {
                state.loading && mc == null -> CenteredProgress()
                line != null -> Column(Modifier.fillMaxSize()) {
                    val cityName = state.city?.cityname.orEmpty()
                    var metroFav by remember(cityName, line.fullName, state.reverse) {
                        mutableStateOf(false)
                    }
                    LaunchedEffect(cityName, line.fullName, state.reverse) {
                        metroFav = Prefs.isFavorite(
                            ctx, cityName, line.fullName,
                            if (state.reverse) 2 else 1, "metro"
                        )
                    }
                    val lengthText = if (state.lineLength > 0) {
                        "全程 " + String.format("%.1f", state.lineLength / 1000.0) + " 公里"
                    } else ""
                    val priceText = if (state.linePrice > 0.0) {
                        "票价 " + if (state.linePriceMin > 0.0 && state.linePriceMin < state.linePrice)
                            "${fmtYuan(state.linePriceMin)}-${fmtYuan(state.linePrice)} 元"
                        else "${fmtYuan(state.linePrice)} 元"
                    } else ""
                    SubHeader(
                        title = line.fullName,
                        subtitle = "往 ${if (state.reverse) line.stations.firstOrNull()?.name else line.stations.lastOrNull()?.name} 方向",
                        reverse = state.reverse,
                        onReverse = { vm.toggleDirection() },
                        lengthText = lengthText,
                        priceText = priceText,
                        onTimetable = { showTimetable = true },
                        isFav = metroFav,
                        onFav = {
                            scope.launch {
                                val fromName = if (state.reverse) line.stations.lastOrNull()?.name.orEmpty()
                                else line.stations.firstOrNull()?.name.orEmpty()
                                val toName = if (state.reverse) line.stations.firstOrNull()?.name.orEmpty()
                                else line.stations.lastOrNull()?.name.orEmpty()
                                val added = Prefs.toggleFavorite(
                                    ctx,
                                    com.enddream.tracing.data.Favorite(
                                        cityName,
                                        line.fullName,
                                        if (state.reverse) 2 else 1,
                                        fromName,
                                        toName,
                                        "metro"
                                    )
                                )
                                metroFav = added
                                android.widget.Toast.makeText(
                                    ctx,
                                    if (added) "已收藏该方向" else "已取消收藏",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) { vm.backToLines() }
                    state.noticeText?.takeIf { it.isNotBlank() }?.let { txt ->
                        Spacer(Modifier.height(8.dp))
                        NoticeCard(txt)
                    }
                    Spacer(Modifier.height(8.dp))
                    GlassPanel(modifier = Modifier.weight(1f)) {
                        val rows = remember(
                            line, state.minuteOfDay, state.tick, state.reverse,
                            state.times, state.lineIdMap
                        ) {
                            MetroPredict.rows(
                                stations = line.stations,
                                minuteOfDay = state.minuteOfDay,
                                color = line.color,
                                times = state.times,
                                lineIdMap = state.lineIdMap,
                                selfLineIds = lineIdsOf(state.lineIdMap, line),
                                reverse = state.reverse,
                                lineColors = state.lineIdMap.entries.associate { e ->
                                    e.key to (state.lines.firstOrNull {
                                        it.fullName == e.value || it.name == e.value
                                    }?.color.orEmpty())
                                }
                            )
                        }
                        PullRefresh(
                            refreshing = state.loading,
                            onRefresh = { vm.reloadDetail() }
                        ) {
                        RailList(
                            rows = rows,
                            alertStation = alertStation,
                            onAlert = { name ->
                                val line2 = state.selectedLine?.fullName.orEmpty()
                                val d2 = if (state.reverse) 2 else 1
                                if (alertStation == name) {
                                    alertStation = null
                                    com.enddream.tracing.data.AlertStore.clear(line2, d2)
                                } else if (alertNoAsk) {
                                    alertStation = name
                                    com.enddream.tracing.data.AlertStore.arm(
                                        line2, d2, name, alertMinutes.coerceAtLeast(1)
                                    )
                                } else {
                                    alertAsk = name
                                }
                                alerted = false
                                onAskNotify()
                            },
                            modifier = Modifier.padding(vertical = 6.dp),
                            alertable = true,
                            alertLabel = "到站提醒",
                            currentStation = currentStation,
                            alertMinutes = com.enddream.tracing.data.AlertStore.minutes(
                                state.selectedLine?.fullName.orEmpty(),
                                if (state.reverse) 2 else 1
                            ),
                            lineColor = line.color.toComposeColor(),
                            onStationClick = { st -> detailStation = st },
                            onTransferClick = { tf ->
                                val hit = state.lines.firstOrNull { line2 ->
                                    displayMetroLine(line2.fullName) == tf.name ||
                                        displayMetroLine(line2.name) == tf.name
                                }
                                if (hit != null) transferAsk = hit
                            }
                        )
                        }
                    }
                }

                mc != null -> Column(Modifier.fillMaxSize()) {
                    SubHeader(
                        title = mc.cityname,
                        subtitle = "${state.lines.size} 条线路",
                        reverse = false,
                        onReverse = null,
                        onBack = { vm.backToCities() }
                    )
                    Spacer(Modifier.height(8.dp))
                    GlassPanel(modifier = Modifier.weight(1f)) {
                        if (state.lines.isEmpty()) {
                            CenteredText(state.error ?: "该城市暂无地铁数据")
                        } else {
                            LazyColumn(
                                Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    bottom = LocalBottomInset.current
                                )
                            ) {
                                itemsIndexed(state.lines, key = { i, r -> "ml-$i-${r.fullName}" }) { _, row ->
                                    val fl = vm.lineFirstLast(row)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { vm.selectLine(row) }
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = row.color.toComposeColor(),
                                            modifier = Modifier.size(11.dp)
                                        ) {}
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                row.fullName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (fl != null) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    TimeBadge(true, fl.first, 9)
                                                    TimeBadge(false, fl.second, 9)
                                                }
                                            } else {
                                                Text(
                                                    "往 ${row.stations.lastOrNull()?.name.orEmpty()} 方向",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                        Text(
                                            "›",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextMuted.copy(alpha = 0.7f)
                                        )
                                    }
                                    RowDivider()
                                }
                            }
                        }
                    }
                }

                else -> GlassPanel(modifier = Modifier.fillMaxSize()) {
                    if (state.cities.isEmpty()) {
                        CenteredText("暂无地铁城市")
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                bottom = LocalBottomInset.current
                            )
                        ) {
                            itemsIndexed(state.cities, key = { i, c2 -> "mc-$i-${c2.citycode}" }) { _, c ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { vm.selectCity(c) }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        c.cityname,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "›",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextMuted.copy(alpha = 0.7f)
                                    )
                                }
                                RowDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimetable) {
        val line = state.selectedLine
        if (line != null) {
            MetroTimetableScreen(
                line = line,
                times = state.times,
                siNames = state.lines.flatMap { it.stations }
                    .associate { it.si to it.name },
                selfLineIds = lineIdsOf(state.lineIdMap, line),
                minuteOfDay = state.minuteOfDay,
                initialReverse = state.reverse,
                onBack = { showTimetable = false }
            )
            return
        }
    }

    alertAsk?.let { name ->
        AlertMinutesDialog(
            station = name,
            defaultMinutes = alertMinutes,
            onDismiss = { alertAsk = null },
            onConfirm = { minutes, noAsk ->
                val line2 = state.selectedLine?.fullName.orEmpty()
                val d2 = if (state.reverse) 2 else 1
                alertStation = name
                alertMinutes = minutes
                com.enddream.tracing.data.AlertStore.arm(line2, d2, name, minutes)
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
                    com.enddream.tracing.data.AlertStore.clear(
                        state.selectedLine?.fullName.orEmpty(),
                        if (state.reverse) 2 else 1
                    )
                }
            } else null
        )
    }

    transferAsk?.let { target ->
        GlassDialog(
            onDismissRequest = { transferAsk = null },
            title = "切换线路",
            buttons = {
                GlassDialogButton("取消") { transferAsk = null }
                Spacer(Modifier.width(8.dp))
                GlassDialogButton("跳转") {
                    vm.selectLine(target)
                    transferAsk = null
                }
            }
        ) {
            Text(
                "是否跳转至 ${displayMetroLine(target.fullName)}？",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "将离开当前线路并打开该线路的站点详情",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }

    detailStation?.let { st ->
        GlassDialog(
            onDismissRequest = { detailStation = null },
            title = st.name,
            buttons = {
                GlassDialogButton("取消") { detailStation = null }
                Spacer(Modifier.width(8.dp))
                GlassDialogButton("导航") {
                    val target = state.selectedLine?.stations?.firstOrNull { it.name == st.name }
                    if (target != null) {
                        onNavigate(target.name, target.lat, target.lng)
                    } else if (st.lat != 0.0 && st.lng != 0.0) {
                        onNavigate(st.name, st.lat, st.lng)
                    }
                    detailStation = null
                }
            }
        ) {
                Column {
                    Text(
                        "是否导航到「${st.name}」站？",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    if (st.transfers.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            st.transfers.forEach { tf ->
                                Box(
                                    Modifier
                                        .background(
                                            tf.color.toComposeColor(),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        tf.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
        }
    }
}

internal fun lineIdOf(idMap: Map<String, String>, line: com.enddream.tracing.data.MetroLineRow): String =
    idMap.entries.firstOrNull { it.value == line.fullName }?.key ?: ""

internal fun lineIdsOf(idMap: Map<String, String>, line: com.enddream.tracing.data.MetroLineRow): Set<String> =
    idMap.entries.filter { it.value == line.fullName }.map { it.key }.toSet()

private fun clockToMin(text: String): Int {
    val h = text.substringBefore(":").toIntOrNull() ?: return -999
    val m = text.substringAfter(":").toIntOrNull() ?: return -999
    return h * 60 + m
}

@Composable
private fun NoticeBanner(
    notice: MetroNotice,
    onDismiss: (Boolean) -> Unit
) {
    var askClose by remember { mutableStateOf(false) }
    var forever by remember { mutableStateOf(false) }
    if (askClose) {
        GlassDialog(
            onDismissRequest = { askClose = false },
            title = "关闭提示",
            buttons = {
                GlassDialogButton("取消") { askClose = false }
                Spacer(Modifier.width(8.dp))
                GlassDialogButton("关闭") {
                    askClose = false
                    onDismiss(forever)
                }
            }
        ) {
                Column {
                    Text(
                        "关闭后不再提示「${notice.city} 暂无地铁」",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = forever, onCheckedChange = { forever = it })
                        Text(
                            "永久关闭",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
        }
    }
    GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(
            Modifier.padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${notice.city} 暂无地铁",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "已切换为距离你最近的 ${notice.shown}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                "关闭",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier
                    .clickable { askClose = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
private fun CenteredProgress() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(30.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun CenteredText(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
}

@Composable
private fun SubHeader(
    title: String,
    subtitle: String,
    reverse: Boolean,
    onReverse: (() -> Unit)?,
    lengthText: String = "",
    priceText: String = "",
    onTimetable: (() -> Unit)? = null,
    isFav: Boolean = false,
    onFav: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    modifier = Modifier.size(20.dp),
                    tint = TextPrimary
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    displayMetroLine(title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onFav != null || onReverse != null) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(SlotGap)
                ) {
                    if (onFav != null) {
                        FavButton(
                            fav = isFav,
                            showLabel = true,
                            modifier = Modifier.width(SlotW),
                            onClick = onFav
                        )
                    }
                    if (onReverse != null) {
                        Pill(if (reverse) "正向" else "换向", Modifier.width(SlotW), onReverse)
                    }
                }
            }
        }
        if (lengthText.isNotBlank() || priceText.isNotBlank() || onTimetable != null) {
            Spacer(Modifier.height(SlotGap))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lengthText.isNotBlank()) {
                        Text(
                            lengthText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (priceText.isNotBlank()) {
                        Text(
                            priceText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onTimetable != null) {
                    Pill("时刻表", Modifier.width(SlotW), onTimetable)
                }
            }
        }
    }
}

internal fun displayMetroLine(name: String): String =
    name.trim().removePrefix("地铁")

@Composable
private fun Pill(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassChip(modifier = modifier, corner = 12.dp, onClick = onClick) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                style = MaterialTheme.typography.labelMedium,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}

private val SlotW = 62.dp
private val SlotGap = 6.dp

private fun String.toComposeColor(): Color = runCatching {
    if (isBlank()) Color(0xFF4FD6C0) else Color(("FF" + this).toLong(16))
}.getOrDefault(Color(0xFF4FD6C0))

private fun fmtYuan(v: Double): String =
    if (kotlin.math.abs(v - v.toInt()) < 0.05) v.toInt().toString() else String.format("%.1f", v)

@Composable
private fun NoticeCard(text: String) {
    var expanded by remember(text) { mutableStateOf(false) }
    val accent = Color(0xFFE5484D)
    val dark = LocalDark.current
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        shadow = false
    ) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            androidx.compose.foundation.Canvas(
                Modifier
                    .padding(top = 4.dp)
                    .size(14.dp)
            ) {
                drawCircle(accent)
                val barH = size.height * 0.18f
                val barW = size.width * 0.56f
                drawRoundRect(
                    color = Color.White,
                    topLeft = androidx.compose.ui.geometry.Offset(
                        (size.width - barW) / 2f,
                        (size.height - barH) / 2f
                    ),
                    size = androidx.compose.ui.geometry.Size(barW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(barH / 2f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = if (dark) Color(0xFFF2C7C7) else Color(0xFF8C2F33),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (text.length > 40) {
                Spacer(Modifier.width(6.dp))
                Text(
                    if (expanded) "收起" else "更多",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier
                        .clickable { expanded = !expanded }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
    }
}
