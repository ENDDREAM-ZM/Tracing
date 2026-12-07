package com.enddream.tracing.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

@Composable
fun MaterialBottomBar(
    tab: MainTab,
    onTabChange: (MainTab) -> Unit,
    floating: Boolean,
    blur: Boolean,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val items = MainTab.entries
    val target = items.indexOf(tab).coerceAtLeast(0).toFloat()
    val anim by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "barPill"
    )
    val backdrop = LocalBarBackdrop.current
    val useBlur = blur && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val surfaceColor = MaterialTheme.colorScheme.surface
    val barShape: Shape = RoundedCornerShape(
        topStart = if (floating) 32.dp else 20.dp,
        topEnd = if (floating) 32.dp else 20.dp,
        bottomStart = if (floating) 32.dp else 0.dp,
        bottomEnd = if (floating) 32.dp else 0.dp
    )
    val barTint = glassTint()
    val barModifier = if (useBlur) {
        modifier.drawBackdrop(
            backdrop = backdrop!!,
            shape = { barShape },
            effects = {
                blur(10.dp.toPx())
            },
            highlight = {
                Highlight.Default.copy(alpha = 0.55f)
            },
            shadow = null,
            onDrawSurface = { drawRect(barTint) }
        )
    } else {
        modifier.clip(barShape).background(surfaceColor)
    }
    BoxWithConstraints(barModifier) {
        val itemW = maxWidth / items.size
        val padH = if (floating) 6.dp else 2.dp
        val padV = if (floating) 6.dp else 4.dp
        val pillShape: Shape = RoundedCornerShape(50)
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = itemW * anim + padH)
                .width(itemW - padH * 2)
                .fillMaxHeight()
                .padding(top = padV, bottom = padV + bottomInset)
                .clip(pillShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
        )
        Row(
            Modifier.fillMaxSize().padding(bottom = bottomInset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            items.forEach { item ->
                BarItem(
                    item = item,
                    selected = item == tab,
                    onClick = { onTabChange(item) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BarItem(
    item: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = MaterialTheme.colorScheme.primary
    val idle = TextMuted
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            item.icon,
            contentDescription = item.label,
            modifier = Modifier.size(18.dp),
            tint = if (selected) active else idle
        )
        Spacer(Modifier.height(2.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) active else idle,
            maxLines = 1
        )
    }
}
