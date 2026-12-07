package com.enddream.tracing.ui

import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun MiuixBottomBar(
    tab: MainTab,
    onTabChange: (MainTab) -> Unit,
    floating: Boolean,
    blur: Boolean,
    liquid: Boolean,
    backdrop: LayerBackdrop?,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val items = MainTab.entries
    val index = items.indexOf(tab).coerceAtLeast(0)
    val blurActive = blur && backdrop != null
    if (!floating) {
        androidx.compose.foundation.layout.Box(modifier) {
            BlurredBar(backdrop = if (blur) backdrop else null) {
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = bottomInset),
                    color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
                ) {
                    items.forEachIndexed { i, item ->
                        NavigationBarItem(
                            modifier = Modifier.weight(1f),
                            selected = i == index,
                            onClick = { onTabChange(item) },
                            icon = item.icon,
                            label = item.label
                        )
                    }
                }
            }
        }
        return
    }
    val bd = backdrop ?: return
    MiuixFloatingBar(
        modifier = modifier,
        selectedIndex = index,
        onSelected = { onTabChange(items[it]) },
        backdrop = bd,
        tabsCount = items.size,
        isBlurEnabled = blur,
        liquid = liquid
    ) { activateTab ->
        items.forEachIndexed { i, item ->
            MiuixFloatingBarItem(
                selected = i == index,
                onClick = { activateTab(i) },
                modifier = Modifier.defaultMinSize(minWidth = 64.dp)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label
                )
                Text(
                    text = item.label,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible
                )
            }
        }
    }
}
