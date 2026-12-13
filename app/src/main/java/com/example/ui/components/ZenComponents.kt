package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.TabId
import com.example.ui.theme.ZenTheme
import com.example.ui.theme.moduleMoodPalette

@Composable
fun PastelAmbientBackdrop(
    activeTab: TabId,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val mood = moduleMoodPalette(activeTab, colors)
    val blob1 by animateColorAsState(mood.blob1, tween(650), label = "ambient_blob_1")
    val blob2 by animateColorAsState(mood.blob2, tween(650), label = "ambient_blob_2")
    val blob3 by animateColorAsState(mood.blob3, tween(650), label = "ambient_blob_3")
    val blobAlpha = if (colors.isDark) 0.56f else 0.72f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(56.dp)
        ) {
            val w = size.width
            val h = size.height
            val r1 = maxOf(w, h) * 0.54f
            val r2 = maxOf(w, h) * 0.50f
            val r3 = maxOf(w, h) * 0.48f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blob1.copy(alpha = blobAlpha), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.11f),
                    radius = r1
                ),
                center = Offset(w * 0.14f, h * 0.11f),
                radius = r1
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blob2.copy(alpha = blobAlpha * 0.92f), Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.34f),
                    radius = r2
                ),
                center = Offset(w * 0.90f, h * 0.34f),
                radius = r2
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blob3.copy(alpha = blobAlpha * 0.85f), Color.Transparent),
                    center = Offset(w * 0.28f, h * 0.84f),
                    radius = r3
                ),
                center = Offset(w * 0.28f, h * 0.84f),
                radius = r3
            )
        }
    }
}

@Composable
fun ZenCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    accentGlow: Color? = null,
    showDotGrid: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ZenTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val shadowTint = if (accentGlow != null && !colors.isDark) {
        accentGlow.copy(alpha = 0.22f)
    } else {
        colors.cardShadow
    }
    val rimBrush = Brush.linearGradient(
        colors = listOf(colors.cardRimLight, colors.cardRimDark)
    )
    val surfaceColor = if (accentGlow != null) {
        if (colors.isDark) colors.card else Color(
            red = (colors.card.red * 0.94f + accentGlow.red * 0.06f).coerceIn(0f, 1f),
            green = (colors.card.green * 0.94f + accentGlow.green * 0.06f).coerceIn(0f, 1f),
            blue = (colors.card.blue * 0.94f + accentGlow.blue * 0.06f).coerceIn(0f, 1f),
            alpha = colors.card.alpha
        )
    } else {
        colors.card
    }

    Surface(
        modifier = modifier.shadow(
            elevation = if (colors.isDark) 10.dp else 14.dp,
            shape = shape,
            ambientColor = shadowTint,
            spotColor = shadowTint,
            clip = false
        ),
        shape = shape,
        color = surfaceColor,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = 0.dp
    ) {
        Box {
            if (showDotGrid) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val step = 16.dp.toPx()
                    val dotColor = colors.inkPrimary.copy(alpha = if (colors.isDark) 0.06f else 0.055f)
                    var y = step
                    while (y < size.height) {
                        var x = step
                        while (x < size.width) {
                            drawCircle(
                                color = dotColor,
                                radius = 1.1.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        y += step
                    }
                }
            }
            Column(modifier = Modifier.padding(padding), content = content)
        }
    }
}

@Composable
fun ZenEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = ZenTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.inkPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(12.dp))
            ZenPillButton(
                label = actionLabel,
                selected = true,
                onClick = onAction,
                activeColor = accentColor,
                activeTextColor = Color.White
            )
        }
    }
}

@Composable
fun ZenProgressBar(
    percentage: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp
) {
    val colors = ZenTheme.colors
    val animatedFraction by animateFloatAsState(
        targetValue = (percentage.coerceIn(0, 100) / 100f),
        animationSpec = tween(450),
        label = "progress_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(colors.subtle.copy(alpha = 0.85f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedFraction)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(accentColor.copy(alpha = 0.82f), accentColor)
                    )
                )
        )
    }
}

@Composable
fun ZenCheckbox(
    checked: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circular: Boolean = false
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = if (circular) CircleShape else RoundedCornerShape(7.dp)
    val bg by animateColorAsState(
        targetValue = if (checked) accentColor else colors.cardSolid.copy(alpha = 0.85f),
        label = "checkbox_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) accentColor else colors.inkMuted.copy(alpha = 0.35f),
        label = "checkbox_border"
    )
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(shape)
                .background(bg)
                .border(1.5.dp, borderColor, shape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun ZenTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onDone: (() -> Unit)? = null,
    backgroundColor: Color = ZenTheme.colors.surfaceSoft
) {
    val colors = ZenTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted.copy(alpha = 0.8f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.inkPrimary),
            cursorBrush = SolidColor(colors.inkPrimary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ZenPillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = ZenTheme.colors.pillActiveBg,
    activeTextColor: Color = ZenTheme.colors.pillActiveText
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val bg by animateColorAsState(if (selected) activeColor else colors.surfaceSoft, label = "pill_bg")
    val fg by animateColorAsState(if (selected) activeTextColor else colors.inkMuted, label = "pill_fg")
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else colors.border,
                shape = CircleShape
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 15.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1
        )
    }
}

private data class StoneSpec(
    val threshold: Int,
    val activeFill: Color,
    val activeStroke: Color,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val hlCx: Float,
    val hlCy: Float,
    val hlRx: Float,
    val hlRy: Float
)

private val ZEN_STONES = listOf(
    StoneSpec(15, Color(0xFFD9D0E3), Color(0xFFC4B9D1), 36f, 104f, 108f, 38f, 74f, 115f, 18f, 3.5f),
    StoneSpec(35, Color(0xFFA9CCE0), Color(0xFF90B8CE), 48f, 74f, 84f, 33f, 77f, 83f, 14f, 3f),
    StoneSpec(55, Color(0xFFF0C2A8), Color(0xFFDFA98C), 58f, 48f, 64f, 28f, 79f, 56f, 11f, 2.5f),
    StoneSpec(75, Color(0xFFE49582), Color(0xFFD07E6A), 66f, 25f, 48f, 25f, 82f, 32f, 8f, 2f),
    StoneSpec(92, Color(0xFF6DA686), Color(0xFF569070), 73f, 6f, 34f, 20f, 84f, 11.5f, 5.5f, 1.5f)
)

@Composable
fun ZenStonesCanvas(
    percentage: Int,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val animatedAlphas = ZEN_STONES.mapIndexed { idx, spec ->
        val lit = percentage >= spec.threshold
        animateFloatAsState(
            targetValue = if (lit) 1f else (0.68f - idx * 0.06f).coerceAtLeast(0.4f),
            animationSpec = tween(450),
            label = "stone_alpha_$idx"
        ).value
    }
    val animatedFills = ZEN_STONES.mapIndexed { idx, spec ->
        val lit = percentage >= spec.threshold
        animateColorAsState(
            targetValue = if (lit) spec.activeFill else colors.stoneInactiveFill,
            animationSpec = tween(450),
            label = "stone_fill_$idx"
        ).value
    }
    val animatedStrokes = ZEN_STONES.mapIndexed { idx, spec ->
        val lit = percentage >= spec.threshold
        animateColorAsState(
            targetValue = if (lit) spec.activeStroke else colors.stoneInactiveStroke,
            animationSpec = tween(450),
            label = "stone_stroke_$idx"
        ).value
    }
    val animatedOffsets = ZEN_STONES.mapIndexed { idx, spec ->
        val lit = percentage >= spec.threshold
        animateDpAsState(
            targetValue = if (lit || idx == 0) 0.dp else (idx + 2).dp,
            animationSpec = tween(450),
            label = "stone_offset_$idx"
        ).value
    }

    Canvas(
        modifier = modifier
            .size(width = 148.dp, height = 126.dp)
            .semantics { contentDescription = "Günlük denge yüzde $percentage" }
    ) {
        val sx = size.width / 180f
        val sy = size.height / 155f

        drawOval(
            color = colors.inkPrimary.copy(alpha = 0.08f),
            topLeft = Offset(36f * sx, 138.5f * sy),
            size = Size(108f * sx, 11f * sy)
        )

        ZEN_STONES.forEachIndexed { idx, spec ->
            val dy = animatedOffsets[idx].toPx() * 0.6f
            val alpha = animatedAlphas[idx]
            val l = spec.left * sx
            val t = spec.top * sy + dy
            val w = spec.width * sx
            val h = spec.height * sy

            val path = Path().apply {
                moveTo(l, t + h * 0.56f)
                cubicTo(l, t + h * 0.14f, l + w * 0.22f, t, l + w * 0.5f, t)
                cubicTo(l + w * 0.78f, t, l + w, t + h * 0.14f, l + w, t + h * 0.56f)
                cubicTo(l + w, t + h * 0.88f, l + w * 0.78f, t + h, l + w * 0.5f, t + h)
                cubicTo(l + w * 0.22f, t + h, l, t + h * 0.88f, l, t + h * 0.56f)
                close()
            }

            drawPath(path = path, color = animatedFills[idx].copy(alpha = alpha))
            drawPath(
                path = path,
                color = animatedStrokes[idx].copy(alpha = alpha),
                style = Stroke(width = 1.4f * sx)
            )
            drawOval(
                color = Color.White.copy(alpha = 0.38f * alpha),
                topLeft = Offset((spec.hlCx - spec.hlRx) * sx, (spec.hlCy - spec.hlRy) * sy + dy),
                size = Size((spec.hlRx * 2f) * sx, (spec.hlRy * 2f) * sy)
            )
        }
    }
}
