package com.epeius.app.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LazyListDragReorderState internal constructor(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val haptics: HapticFeedback,
    private val edgeThresholdPx: Float,
    private val maxScrollStepPx: Float,
    private val canSwapProvider: () -> (Any, Any) -> Boolean,
    private val onMoveProvider: () -> (Any, Any) -> Unit,
    private val onDragEndProvider: () -> (Any) -> Unit
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    private var startOffsetY by mutableFloatStateOf(0f)
    private var accumulatedDragY by mutableFloatStateOf(0f)
    private var awaitingSwapFromOffset: Int? = null
    private var autoScrollJob: Job? = null

    fun translationYFor(key: Any): Float {
        if (draggingKey != key) return 0f
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        return (startOffsetY + accumulatedDragY) - info.offset.toFloat()
    }

    internal fun onDragStart(key: Any) {
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        draggingKey = key
        startOffsetY = info.offset.toFloat()
        accumulatedDragY = 0f
        awaitingSwapFromOffset = null
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        startAutoScrollLoop()
    }

    internal fun onDragDelta(deltaY: Float) {
        if (draggingKey == null) return
        accumulatedDragY += deltaY
        checkAndSwap()
    }

    internal fun onDragFinish() {
        val key = draggingKey ?: return
        autoScrollJob?.cancel()
        autoScrollJob = null
        draggingKey = null
        accumulatedDragY = 0f
        awaitingSwapFromOffset = null
        onDragEndProvider().invoke(key)
    }

    private fun checkAndSwap() {
        val key = draggingKey ?: return
        val visible = listState.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { it.key == key } ?: return
        val awaiting = awaitingSwapFromOffset
        if (awaiting != null) {
            if (current.offset == awaiting) return
            awaitingSwapFromOffset = null
        }

        val desiredTop = startOffsetY + accumulatedDragY
        val desiredCenter = desiredTop + current.size / 2f
        val canSwap = canSwapProvider()

        val target = visible
            .filter { it.key != key && canSwap(key, it.key) }
            .let { candidates ->
                val down = candidates
                    .filter { it.offset > current.offset && desiredCenter > it.offset + it.size / 2f }
                    .minByOrNull { it.offset }
                if (down != null) {
                    down
                } else {
                    candidates
                        .filter { it.offset < current.offset && desiredCenter < it.offset + it.size / 2f }
                        .maxByOrNull { it.offset }
                }
            } ?: return

        awaitingSwapFromOffset = current.offset
        onMoveProvider().invoke(key, target.key)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    private fun startAutoScrollLoop() {
        autoScrollJob?.cancel()
        autoScrollJob = scope.launch {
            while (draggingKey != null) {
                val key = draggingKey ?: break
                val layoutInfo = listState.layoutInfo
                val current = layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
                if (current != null && edgeThresholdPx > 0f) {
                    val topEdge = layoutInfo.viewportStartOffset.toFloat()
                    val bottomEdge = layoutInfo.viewportEndOffset.toFloat()
                    val desiredTop = startOffsetY + accumulatedDragY
                    val desiredBottom = desiredTop + current.size
                    val scrollDelta = when {
                        desiredTop < topEdge + edgeThresholdPx -> {
                            val ratio = ((topEdge + edgeThresholdPx - desiredTop) / edgeThresholdPx).coerceIn(0f, 1f)
                            -maxScrollStepPx * ratio
                        }
                        desiredBottom > bottomEdge - edgeThresholdPx -> {
                            val ratio = ((desiredBottom - (bottomEdge - edgeThresholdPx)) / edgeThresholdPx).coerceIn(0f, 1f)
                            maxScrollStepPx * ratio
                        }
                        else -> 0f
                    }
                    if (scrollDelta != 0f) {
                        val consumed = listState.scrollBy(scrollDelta)
                        if (consumed != 0f) {
                            startOffsetY -= consumed
                            checkAndSwap()
                        }
                    }
                }
                delay(16)
            }
        }
    }
}

@Composable
fun rememberLazyListDragReorderState(
    listState: LazyListState,
    canSwap: (fromKey: Any, toKey: Any) -> Boolean = { _, _ -> true },
    onMove: (fromKey: Any, toKey: Any) -> Unit,
    onDragEnd: (key: Any) -> Unit
): LazyListDragReorderState {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val canSwapRef = rememberUpdatedState(canSwap)
    val onMoveRef = rememberUpdatedState(onMove)
    val onDragEndRef = rememberUpdatedState(onDragEnd)
    val edgePx = with(density) { 56.dp.toPx() }
    val stepPx = with(density) { 14.dp.toPx() }
    return remember(listState, haptics, edgePx, stepPx) {
        LazyListDragReorderState(
            listState = listState,
            scope = scope,
            haptics = haptics,
            edgeThresholdPx = edgePx,
            maxScrollStepPx = stepPx,
            canSwapProvider = { canSwapRef.value },
            onMoveProvider = { onMoveRef.value },
            onDragEndProvider = { onDragEndRef.value }
        )
    }
}

@Composable
fun DragHandle(
    state: LazyListDragReorderState,
    itemKey: Any,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    Box(
        modifier = modifier
            .size(32.dp)
            .pointerInput(state, itemKey) {
                detectDragGestures(
                    onDragStart = { state.onDragStart(itemKey) },
                    onDragEnd = { state.onDragFinish() },
                    onDragCancel = { state.onDragFinish() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        state.onDragDelta(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun LazyItemScope.dragReorderModifier(
    state: LazyListDragReorderState,
    itemKey: Any,
    modifier: Modifier = Modifier
): Modifier {
    val isDragging = state.draggingKey == itemKey
    val density = LocalDensity.current
    val elevPx = with(density) { 6.dp.toPx() }
    return if (isDragging) {
        modifier
            .zIndex(1f)
            .graphicsLayer {
                translationY = state.translationYFor(itemKey)
                shadowElevation = elevPx
                scaleX = 1.015f
                scaleY = 1.015f
            }
    } else {
        modifier.animateItem()
    }
}

class ColumnDragReorderState internal constructor(
    private val haptics: HapticFeedback,
    private val onMoveProvider: () -> (fromKey: Any, toKey: Any) -> Unit
) {
    var draggingKey by mutableStateOf<Any?>(null)
        private set
    private var startOffsetY by mutableFloatStateOf(0f)
    private var accumulatedDragY by mutableFloatStateOf(0f)
    private var awaitingSwapFromOffset: Float? = null
    private val bounds = mutableStateMapOf<Any, Pair<Float, Float>>()

    fun updateBounds(key: Any, top: Float, height: Float) {
        bounds[key] = top to height
    }

    fun removeBounds(key: Any) {
        bounds.remove(key)
    }

    fun translationYFor(key: Any): Float {
        if (draggingKey != key) return 0f
        val (top, _) = bounds[key] ?: return 0f
        return (startOffsetY + accumulatedDragY) - top
    }

    internal fun onDragStart(key: Any) {
        val (top, _) = bounds[key] ?: return
        draggingKey = key
        startOffsetY = top
        accumulatedDragY = 0f
        awaitingSwapFromOffset = null
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    internal fun onDragDelta(deltaY: Float) {
        val key = draggingKey ?: return
        accumulatedDragY += deltaY
        val (curTop, curH) = bounds[key] ?: return
        val awaiting = awaitingSwapFromOffset
        if (awaiting != null) {
            if (curTop == awaiting) return
            awaitingSwapFromOffset = null
        }
        val desiredCenter = startOffsetY + accumulatedDragY + curH / 2f
        val target = bounds.entries
            .filter { it.key != key }
            .let { list ->
                val down = list
                    .filter { it.value.first > curTop && desiredCenter > it.value.first + it.value.second / 2f }
                    .minByOrNull { it.value.first }
                if (down != null) down else list
                    .filter { it.value.first < curTop && desiredCenter < it.value.first + it.value.second / 2f }
                    .maxByOrNull { it.value.first }
            } ?: return
        awaitingSwapFromOffset = curTop
        onMoveProvider().invoke(key, target.key)
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    internal fun onDragFinish() {
        draggingKey = null
        accumulatedDragY = 0f
        awaitingSwapFromOffset = null
    }
}

@Composable
fun rememberColumnDragReorderState(
    onMove: (fromKey: Any, toKey: Any) -> Unit
): ColumnDragReorderState {
    val haptics = LocalHapticFeedback.current
    val onMoveRef = rememberUpdatedState(onMove)
    return remember(haptics) {
        ColumnDragReorderState(haptics = haptics, onMoveProvider = { onMoveRef.value })
    }
}

@Composable
fun ColumnDragHandle(
    state: ColumnDragReorderState,
    itemKey: Any,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    Box(
        modifier = modifier
            .size(32.dp)
            .pointerInput(state, itemKey) {
                detectDragGestures(
                    onDragStart = { state.onDragStart(itemKey) },
                    onDragEnd = { state.onDragFinish() },
                    onDragCancel = { state.onDragFinish() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        state.onDragDelta(dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.DragHandle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun Modifier.columnDragReorderItem(
    state: ColumnDragReorderState,
    itemKey: Any
): Modifier {
    DisposableEffect(state, itemKey) {
        onDispose { state.removeBounds(itemKey) }
    }
    val isDragging = state.draggingKey == itemKey
    val elevPx = with(LocalDensity.current) { 6.dp.toPx() }
    return this
        .onGloballyPositioned { coords ->
            state.updateBounds(itemKey, coords.positionInParent().y, coords.size.height.toFloat())
        }
        .then(
            if (isDragging) {
                Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        translationY = state.translationYFor(itemKey)
                        shadowElevation = elevPx
                    }
            } else Modifier
        )
}

fun <T> MutableList<T>.swapByIndex(fromIndex: Int, toIndex: Int) {
    if (fromIndex == toIndex || fromIndex !in indices || toIndex !in indices) return
    val item = removeAt(fromIndex)
    add(toIndex, item)
}
