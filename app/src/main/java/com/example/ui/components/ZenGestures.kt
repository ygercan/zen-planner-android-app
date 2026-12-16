package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ZenTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ZenSwipeRow(
    itemKey: String,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    completeAccent: Color = ZenTheme.colors.accentWork,
    onSwipeComplete: (() -> Unit)? = null,
    onSwipeDelete: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(18.dp)

    key(itemKey) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        if (onSwipeComplete != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwipeComplete()
                        }
                        false
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        if (onSwipeDelete != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSwipeDelete()
                            true
                        } else {
                            false
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> false
                }
            }
        )

        SwipeToDismissBox(
            state = dismissState,
            modifier = modifier.fillMaxWidth(),
            enableDismissFromStartToEnd = onSwipeComplete != null,
            enableDismissFromEndToStart = onSwipeDelete != null,
            backgroundContent = {
                val direction = dismissState.dismissDirection
                val bgColor by animateColorAsState(
                    targetValue = when (direction) {
                        SwipeToDismissBoxValue.StartToEnd -> completeAccent.copy(alpha = if (colors.isDark) 0.32f else 0.22f)
                        SwipeToDismissBoxValue.EndToStart -> colors.accentPrivate.copy(alpha = if (colors.isDark) 0.35f else 0.24f)
                        SwipeToDismissBoxValue.Settled -> Color.Transparent
                    },
                    label = "swipe_bg"
                )
                val align = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(bgColor)
                        .padding(horizontal = 18.dp),
                    contentAlignment = align
                ) {
                    if (direction == SwipeToDismissBoxValue.StartToEnd && onSwipeComplete != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isCompleted) Icons.Filled.Undo else Icons.Filled.Check,
                                contentDescription = null,
                                tint = completeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (isCompleted) R.string.swipe_undo_complete else R.string.swipe_complete
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = completeAccent
                            )
                        }
                    } else if (direction == SwipeToDismissBoxValue.EndToStart && onSwipeDelete != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.swipe_delete),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentPrivate
                            )
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.accentPrivate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            },
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .combinedClickable(
                            enabled = onClick != null || onLongClick != null,
                            onClick = { onClick?.invoke() },
                            onLongClick = {
                                if (onLongClick != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongClick()
                                }
                            }
                        )
                ) {
                    content()
                }
            }
        )
    }
}

@Composable
fun <T> SwipeDateContainer(
    targetState: T,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { 64.dp.toPx() }
    var slideDirection by remember { mutableIntStateOf(1) }

    val updatedPrev by rememberUpdatedState(onSwipePrevious)
    val updatedNext by rememberUpdatedState(onSwipeNext)

    Box(
        modifier = modifier.pointerInput(Unit) {
            var totalDragX = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDragX = 0f },
                onHorizontalDrag = { _, dragAmount ->
                    totalDragX += dragAmount
                },
                onDragEnd = {
                    if (totalDragX > thresholdPx) {
                        slideDirection = -1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        updatedPrev()
                    } else if (totalDragX < -thresholdPx) {
                        slideDirection = 1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        updatedNext()
                    }
                    totalDragX = 0f
                },
                onDragCancel = { totalDragX = 0f }
            )
        }
    ) {
        AnimatedContent(
            targetState = targetState,
            transitionSpec = {
                val enterOffset = if (slideDirection >= 0) { fullWidth: Int -> fullWidth / 5 } else { fullWidth: Int -> -fullWidth / 5 }
                val exitOffset = if (slideDirection >= 0) { fullWidth: Int -> -fullWidth / 5 } else { fullWidth: Int -> fullWidth / 5 }
                (slideInHorizontally(tween(240), enterOffset) + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(200), exitOffset) + fadeOut(tween(180)))
            },
            label = "swipe_date_transition"
        ) { state ->
            content(state)
        }
    }
}
