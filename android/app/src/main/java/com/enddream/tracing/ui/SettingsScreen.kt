package com.enddream.tracing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    city: String,
    refreshSec: Int,
    notifyOn: Boolean,
    alertDefault: Int,
    onAlertDefaultChange: (Int) -> Unit,
    themeMode: String,
    uiStyle: UiStyle,
    onStyleChange: (UiStyle) -> Unit,
    floatBar: Boolean,
    liquidGlass: Boolean,
    barBlur: Boolean,
    onPickCity: () -> Unit,
    onRefreshChange: (Int) -> Unit,
    onNotifyChange: (Boolean) -> Unit,
    onThemeChange: (String) -> Unit,
    onFloatBarChange: (Boolean) -> Unit,
    onLiquidGlassChange: (Boolean) -> Unit,
    onBarBlurChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
) {
    var showSources by remember { mutableStateOf(false) }
    var showPerms by remember { mutableStateOf(false) }
    val ctx = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Spacer(Modifier.height(LocalTopInset.current))
        Group("外观") {
            LabeledRowSeg("风格") {
                SegRow(
                    listOf(UiStyle.MATERIAL.key to "Material", UiStyle.MIUIX.key to "Miuix"),
                    uiStyle.key
                ) { onStyleChange(UiStyle.of(it)) }
            }
            RowDivider()
            LabeledRowSeg("主题") {
                SegRow(
                    listOf("auto" to "跟随系统", "light" to "浅色", "dark" to "暗色"),
                    themeMode
                ) { onThemeChange(it) }
            }
            RowDivider()
            ToggleRow(
                title = "模糊",
                subtitle = "启用顶栏和底栏的模糊效果",
                checked = barBlur,
                onChange = onBarBlurChange
            )
            RowDivider()
            ToggleRow(
                title = "悬浮底栏",
                subtitle = if (isMiuix) "使用 Apple 风格的悬浮底栏" else null,
                checked = floatBar,
                onChange = onFloatBarChange
            )
            if (isMiuix && floatBar) {
                RowDivider()
                ToggleRow(
                    title = "液态玻璃",
                    subtitle = "启用悬浮底栏的液态玻璃效果",
                    checked = liquidGlass,
                    onChange = onLiquidGlassChange
                )
            }
        }

        Group("数据") {
            CityButton(city = city, onClick = onPickCity)
            RowDivider()
            LabeledRowSeg("刷新频率") {
                SegRow(listOf("10" to "10 秒", "15" to "15 秒", "30" to "30 秒"), refreshSec.toString()) {
                    onRefreshChange(it.toInt())
                }
            }
        }

        Group("提醒") {
            ToggleRow(
                title = "消息提醒",
                subtitle = "车辆到站前提醒并振动",
                checked = notifyOn,
                onChange = onNotifyChange
            )
            RowDivider()
            AlertDefaultRow(alertDefault, onAlertDefaultChange)
        }

        Group("关于") {
            LinkRow("关于追迹", "查看", onOpenAbout)
            RowDivider()
            LinkRow("数据来源", "查看") { showSources = true }
            RowDivider()
            LinkRow("权限说明", "查看") { showPerms = true }
            RowDivider()
            LinkRow("用户协议", "查看") {
                openUrl(ctx, TERMS_URL)
            }
            RowDivider()
            LinkRow("隐私政策", "查看") {
                openUrl(ctx, PRIVACY_URL)
            }
        }

        Spacer(Modifier.height(LocalBottomInset.current + 40.dp))
    }

    if (showPerms) {
        GlassDialog(
            onDismissRequest = { showPerms = false },
            title = "权限说明",
            subtitle = "追迹申请的全部权限及用途",
            buttons = {
                GlassDialogButton("关闭") { showPerms = false }
            }
        ) {
            Column(Modifier.fillMaxWidth()) {
                permList.forEach { p ->
                    Row(Modifier.padding(vertical = 6.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Text(
                                p.why,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Text(
                            if (p.required) "必需" else "可选",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (p.required) MaterialTheme.colorScheme.primary else TextMuted
                        )
                    }
                }
            }
        }
    }

    if (showSources) {
        GlassDialog(
            onDismissRequest = { showSources = false },
            title = "数据来源",
            buttons = {
                GlassDialogButton("知道了") { showSources = false }
            }
        ) {
            Column {
                listOf(
                    "公交数据" to "掌上公交",
                    "地铁线网" to "高德地图",
                    "地铁首末班" to "高德地图",
                    "地铁公告" to "高德地图",
                    "地铁城市表" to "掌上公交",
                    "定位" to "高德定位 SDK 与系统定位",
                    "导航" to "已安装的地图应用"
                ).forEach { (k, v) ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text(
                            k,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.width(80.dp)
                        )
                        Text(
                            v,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 7.dp)
    )
    GlassPanel(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(content = content)
    }
}

@Composable
private fun RowDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.5.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    )

}

@Composable
private fun LinkRow(label: String, hint: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            hint,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun CityButton(city: String, onClick: () -> Unit) {
    Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        GlassPanel(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(14.dp),
            shadow = false,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "默认城市",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        city,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "更换",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AlertDefaultRow(current: Int, onChange: (Int) -> Unit) {
    val presets = listOf(1, 3, 5)
    var customText by remember {
        mutableStateOf(if (current in presets) "8" else current.toString())
    }
    val customSelected = current !in presets
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text("默认提前提醒", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { m ->
                val selected = current == m
                GlassChip(
                    modifier = Modifier.weight(1f),
                    corner = 11.dp,
                    selected = selected,
                    onClick = { onChange(m) }
                ) {
                    Box(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$m 分",
                            style = MaterialTheme.typography.labelMedium,
                            color = chipContentColor(selected),
                            maxLines = 1
                        )
                    }
                }
            }
            GlassChip(
                modifier = Modifier.weight(1f),
                corner = 11.dp,
                selected = customSelected,
                onClick = {
                    customText.toIntOrNull()?.let { if (it in 1..60) onChange(it) }
                }
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    BasicTextField(
                        value = customText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            customText = digits
                            digits.toIntOrNull()?.let { if (it in 1..60) onChange(it) }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(
                            color = chipContentColor(customSelected),
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(22.dp)
                    )
                    Text(
                        " 分",
                        style = MaterialTheme.typography.labelMedium,
                        color = chipContentColor(customSelected),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledRowSeg(label: String, content: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }
        if (isMiuix) {
            top.yukonga.miuix.kmp.basic.Switch(checked = checked, onCheckedChange = onChange)
        } else {
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun RowScope.SegRow(
    options: List<Pair<String, String>>,
    current: String,
    onPick: (String) -> Unit
) {
    options.forEach { (key, label) ->
        val selected = current == key
        GlassChip(
            modifier = Modifier.weight(1f),
            corner = 11.dp,
            selected = selected,
            onClick = { onPick(key) }
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = chipContentColor(selected),
                    maxLines = 1
                )
            }
        }
    }
}

private data class PermItem(
    val name: String,
    val why: String,
    val required: Boolean
)

private val permList = listOf(
    PermItem("位置信息", "定位所在城市、附近站点与最近车辆", false),
    PermItem("通知", "公交、地铁的到站提醒", false),
    PermItem("振动", "到站提醒时用振动提示", false),
    PermItem("网络", "获取线路、站点、实时车辆、地铁线网与导航数据", true)
)

val TextPrimary: Color
    @Composable get() = if (isMiuix) MaterialTheme.colorScheme.onSurface
    else if (LocalDark.current) Color(0xFFE8EAEC) else Color(0xFF1A1C1B)

val TextSecondary: Color
    @Composable get() = if (isMiuix) MaterialTheme.colorScheme.onSurfaceVariant
    else if (LocalDark.current) Color(0xFFB6BCC2) else Color(0xFF4A504E)

val TextMuted: Color
    @Composable get() = if (isMiuix) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    else if (LocalDark.current) Color(0xFF868D93) else Color(0xFF868C8A)
