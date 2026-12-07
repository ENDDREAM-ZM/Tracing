package com.enddream.tracing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

enum class MainTab(val label: String, val icon: ImageVector) {
    BUS("公交", Icons.Filled.Place),
    METRO("地铁", Icons.Filled.Menu),
    NAV("导航", Icons.Filled.Share),
    FAVORITE("收藏", Icons.Filled.Favorite),
    SETTINGS("设置", Icons.Filled.Settings)
}

private val TopBarHeight = 52.dp
private val TopBarGap = 4.dp
private val BarHeight = 62.dp

@Composable
fun MainScaffold(
    tab: MainTab,
    onTabChange: (MainTab) -> Unit,
    city: String,
    onPickCity: () -> Unit,
    floatBar: Boolean,
    liquidGlass: Boolean = false,
    barBlur: Boolean = true,
    topSlot: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val sysTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val sysBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val backdrop = LocalBarBackdrop.current
    val miuixBackdrop = if (isMiuix) rememberLayerBackdrop() else null
    val density = LocalDensity.current
    val dark = LocalDark.current
    val miuix = isMiuix
    val scheme = MaterialTheme.colorScheme

    var barH by remember { mutableStateOf(TopBarHeight) }
    val topInset: Dp = sysTop + TopBarGap + barH + 6.dp
    val bottomInset: Dp = if (floatBar) BarHeight + 12.dp + sysBottom else BarHeight + sysBottom

    Box(Modifier.fillMaxSize()) {
        val contentModifier = Modifier
            .fillMaxSize()
            .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
            .then(if (miuixBackdrop != null) Modifier.miuixLayerBackdrop(miuixBackdrop) else Modifier)
        CompositionLocalProvider(
            LocalTopInset provides topInset,
            LocalBottomInset provides bottomInset
        ) {
            Box(contentModifier) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind { paintBackdrop(dark, scheme, miuix) }
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(tab) {
                            var dx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dx = 0f },
                                onHorizontalDrag = { _, drag -> dx += drag },
                                onDragEnd = {
                                    val th = 110.dp.toPx()
                                    val i = MainTab.entries.indexOf(tab)
                                    if (dx <= -th && i < MainTab.entries.lastIndex) {
                                        onTabChange(MainTab.entries[i + 1])
                                    } else if (dx >= th && i > 0) {
                                        onTabChange(MainTab.entries[i - 1])
                                    }
                                }
                            )
                        }
                ) {
                    content()
                }
            }
        }

        GlassBar(
            modifier = Modifier
                .padding(top = sysTop + TopBarGap)
                .padding(horizontal = 12.dp)
                .fillMaxWidth(),
            blur = barBlur
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { barH = with(density) { it.height.toDp() } }
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(TopBarHeight)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "追迹",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(12.dp))
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPickCity),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Place,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            city,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            "›",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                }
                if (topSlot != null) {
                    Box(Modifier.fillMaxWidth()) { topSlot() }
                }
            }
        }

        if (isMiuix) {
            if (floatBar) {
                MiuixBottomBar(
                    tab = tab,
                    onTabChange = onTabChange,
                    floating = true,
                    blur = barBlur,
                    liquid = liquidGlass,
                    backdrop = miuixBackdrop,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 14.dp, end = 14.dp, bottom = sysBottom + 10.dp)
                        .fillMaxWidth()
                        .height(64.dp)
                )
            } else {
                MiuixBottomBar(
                    tab = tab,
                    onTabChange = onTabChange,
                    floating = false,
                    blur = barBlur,
                    liquid = liquidGlass,
                    backdrop = miuixBackdrop,
                    bottomInset = sysBottom,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(BarHeight + sysBottom)
                )
            }
        } else if (floatBar) {
            MaterialBottomBar(
                tab = tab,
                onTabChange = onTabChange,
                floating = true,
                blur = barBlur,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 14.dp, end = 14.dp, bottom = sysBottom + 10.dp)
                    .fillMaxWidth()
                    .height(BarHeight)
            )
        } else {
            MaterialBottomBar(
                tab = tab,
                onTabChange = onTabChange,
                floating = false,
                blur = barBlur,
                bottomInset = sysBottom,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(BarHeight + sysBottom)
            )
        }
    }
}
