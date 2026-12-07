package com.enddream.tracing.ui.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import com.enddream.tracing.ui.modifier.inspectDragGestures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class DampedDragAnimation(
    private val animationScope: CoroutineScope,
    initialValue: Float,
    private val valueRange: ClosedRange<Float>,
    val visibilityThreshold: Float = 0.001f,
    val initialScale: Float = 1f,
    val pressedScale: Float = 1f,
    val canDrag: (Offset) -> Boolean = { true },
    val onDragStarted: DampedDragAnimation.(position: Offset) -> Unit = {},
    val onDragStopped: DampedDragAnimation.() -> Unit = {},
    val onDragCancelled: DampedDragAnimation.() -> Unit = onDragStopped,
    val onDrag: DampedDragAnimation.(size: IntSize, dragAmount: Offset) -> Unit = { _, _ -> }
) {
    private val positionAnimation = Animatable(initialValue, visibilityThreshold)
    private val pressAnimation = Animatable(0f, 0.001f)
    private val scaleAnimation = Animatable(initialScale, 0.001f)

    val value: Float get() = positionAnimation.value
    val targetValue: Float get() = positionAnimation.targetValue
    val pressProgress: Float get() = pressAnimation.value
    val scaleX: Float get() = scaleAnimation.value
    val scaleY: Float get() = scaleAnimation.value
    val velocity: Float get() = 0f

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        inspectDragGestures(
            onDragStart = { down ->
                onDragStarted(down.position)
                press()
            },
            onDragEnd = {
                onDragStopped()
                release()
            },
            onDragCancel = {
                onDragCancelled()
                release()
            }
        ) { change, dragAmount ->
            if (dragAmount != Offset.Zero && canDrag(change.position)) {
                onDrag(IntSize.Zero, dragAmount)
            }
        }
    }

    fun press() {
        animationScope.launch { pressAnimation.animateTo(1f, spring(1f, 900f, 0.001f)) }
        animationScope.launch { scaleAnimation.animateTo(pressedScale, spring(0.7f, 300f, 0.001f)) }
    }

    fun release() {
        animationScope.launch { pressAnimation.animateTo(0f, spring(1f, 900f, 0.001f)) }
        animationScope.launch { scaleAnimation.animateTo(initialScale, spring(0.7f, 300f, 0.001f)) }
    }

    fun updateValue(value: Float) {
        animationScope.launch {
            positionAnimation.animateTo(
                value.coerceIn(valueRange),
                spring(1f, 900f, visibilityThreshold)
            )
        }
    }

    fun animateToValue(value: Float) {
        press()
        updateValue(value)
        release()
    }
}
