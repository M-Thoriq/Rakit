package com.thoriiiq.rakit.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.thoriiiq.rakit.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private const val MaxVisibleLayers = 3
private const val DismissFraction = 0.3f
private const val DragRotationDegrees = 12f
private val FlingVelocityThreshold = 700.dp
private val CardShadow = Color.Black.copy(alpha = 0.25f)

/** Rotasi (derajat) tiap kedalaman tumpukan, dari Figma: depan 0°, tengah -0.2°, belakang -1.94°. */
private fun restRotation(depth: Float): Float {
    val d = depth.coerceIn(0f, 2f)
    return if (d <= 1f) lerp(0f, -0.2f, d) else lerp(-0.2f, -1.94f, d - 1f)
}

/**
 * State tumpukan kartu. [topIndex] selalu dibaca dengan modulo jumlah item, jadi
 * swipe bisa dilakukan tanpa batas (siklus).
 */
@Stable
class CyclingCardStackState internal constructor(initialTopIndex: Int = 0) {
    var topIndex: Int by mutableIntStateOf(initialTopIndex)
        private set

    internal var dragOffset: Float by mutableFloatStateOf(0f)

    internal fun dragBy(delta: Float) {
        dragOffset += delta
    }

    /** Lempar kartu teratas keluar layar, lalu kartu berikutnya jadi teratas (kartu lama ke belakang). */
    internal suspend fun flingOut(itemCount: Int, exitDistance: Float, direction: Float, velocity: Float) {
        animate(
            initialValue = dragOffset,
            targetValue = direction * exitDistance,
            initialVelocity = velocity,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        ) { value, _ -> dragOffset = value }
        // Dua write berurutan tanpa suspend → diterapkan di frame yang sama (tanpa kedip).
        topIndex = (topIndex + 1) % itemCount
        dragOffset = 0f
    }

    internal suspend fun settleBack(velocity: Float) {
        animate(
            initialValue = dragOffset,
            targetValue = 0f,
            initialVelocity = velocity,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        ) { value, _ -> dragOffset = value }
    }

    companion object {
        val StateSaver: Saver<CyclingCardStackState, Int> = Saver(
            save = { it.topIndex },
            restore = { CyclingCardStackState(it) },
        )
    }
}

@Composable
fun rememberCyclingCardStackState(initialTopIndex: Int = 0): CyclingCardStackState =
    rememberSaveable(saver = CyclingCardStackState.StateSaver) { CyclingCardStackState(initialTopIndex) }

private class JobHolder {
    var job: Job? = null
}

/**
 * Tumpukan kartu yang bisa di-swipe tanpa batas. Kartu teratas bisa diseret ke kiri/kanan;
 * jika cukup jauh atau cukup cepat, kartu terlempar dan masuk ke belakang tumpukan.
 *
 * @param itemKey kunci stabil per item agar animasi kedalaman tiap kartu tetap menyatu.
 * @param content isi kartu; [isTop] true hanya untuk kartu paling depan (gunakan untuk menonaktifkan aksi).
 */
@Composable
fun <T : Any> CyclingCardStack(
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    state: CyclingCardStackState = rememberCyclingCardStackState(),
    cardSize: DpSize = DpSize(274.dp, 410.dp),
    cardShape: Shape = RoundedCornerShape(24.dp),
    content: @Composable (item: T, isTop: Boolean) -> Unit,
) {
    val count = items.size
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val cardWidthPx = with(density) { cardSize.width.toPx() }
    val velocityThresholdPx = with(density) { FlingVelocityThreshold.toPx() }
    val scope = rememberCoroutineScope()
    val settleJob = remember { JobHolder() }
    val draggableState = rememberDraggableState { delta -> state.dragBy(delta) }

    val top = if (count > 0) state.topIndex.mod(count) else 0
    val positionText = stringResource(R.string.card_position, top + 1, count)
    val nextLabel = stringResource(R.string.action_next_app)

    fun launchSettle(block: suspend () -> Unit) {
        settleJob.job?.cancel()
        settleJob.job = scope.launch { block() }
    }

    Box(
        modifier = modifier
            .size(cardSize)
            .semantics {
                stateDescription = positionText
                customActions = listOf(
                    CustomAccessibilityAction(nextLabel) {
                        launchSettle { state.flingOut(count, screenWidthPx, -1f, 0f) }
                        true
                    },
                )
            }
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = count > 1,
                onDragStarted = { settleJob.job?.cancel() },
                onDragStopped = { velocity ->
                    val offset = state.dragOffset
                    val flick = abs(velocity) > velocityThresholdPx
                    val pastThreshold = abs(offset) > cardWidthPx * DismissFraction
                    if (flick || pastThreshold) {
                        val direction = if (flick) sign(velocity) else sign(offset)
                        launchSettle { state.flingOut(count, screenWidthPx, direction, velocity) }
                    } else {
                        launchSettle { state.settleBack(velocity) }
                    }
                },
            ),
    ) {
        if (count > 0) {
            // Komposisi dari belakang ke depan → kartu depan tergambar paling atas.
            for (depth in minOf(count, MaxVisibleLayers) - 1 downTo 0) {
                val item = items[(top + depth) % count]
                key(itemKey(item)) {
                    StackLayer(depth, state, cardWidthPx, cardShape) { content(item, depth == 0) }
                }
            }
        }
    }
}

@Composable
private fun StackLayer(
    depth: Int,
    state: CyclingCardStackState,
    cardWidthPx: Float,
    shape: Shape,
    content: @Composable () -> Unit,
) {
    // Kedalaman dianimasikan, sehingga kartu yang naik/turun posisi berputar halus ke sudut barunya.
    val animatedDepth = animateFloatAsState(
        targetValue = depth.toFloat(),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "stackDepth",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                var rotation = restRotation(animatedDepth.value)
                if (depth == 0) {
                    translationX = state.dragOffset
                    rotation += state.dragOffset / cardWidthPx * DragRotationDegrees
                }
                rotationZ = rotation
            }
            .shadow(elevation = 12.dp, shape = shape, ambientColor = CardShadow, spotColor = CardShadow)
            .clip(shape)
            .then(if (depth == 0) Modifier else Modifier.clearAndSetSemantics {}),
    ) {
        content()
    }
}
