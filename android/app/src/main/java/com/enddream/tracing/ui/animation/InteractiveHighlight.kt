package com.enddream.tracing.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class InteractiveHighlight(
    private val animationScope: CoroutineScope,
    private val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset }
) {
    private val pressAnimation = Animatable(0f, 0.001f)
    private val centerAnimation = Animatable(Offset.Zero, Offset.VectorConverter)

    val offset: Offset get() = centerAnimation.value

    val modifier: Modifier = Modifier.drawWithContent {
        val progress = pressAnimation.value
        if (progress > 0f) {
            val center = position(size, centerAnimation.value)
            val radius = size.minDimension * 1.1f
            drawRect(Color.White.copy(alpha = 0.05f * progress), blendMode = BlendMode.Plus)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f * progress),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                blendMode = BlendMode.Plus
            )
        }
        drawContent()
    }

    val gestureModifier: Modifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { down ->
                animationScope.launch { centerAnimation.snapTo(down) }
                animationScope.launch { pressAnimation.animateTo(1f, spring(0.5f, 300f, 0.001f)) }
            },
            onDragEnd = {
                animationScope.launch { pressAnimation.animateTo(0f, spring(0.5f, 300f, 0.001f)) }
            },
            onDragCancel = {
                animationScope.launch { pressAnimation.animateTo(0f, spring(0.5f, 300f, 0.001f)) }
            },
            onDrag = { change, _ ->
                animationScope.launch { centerAnimation.snapTo(change.position) }
                change.consume()
            }
        )
    }
}
