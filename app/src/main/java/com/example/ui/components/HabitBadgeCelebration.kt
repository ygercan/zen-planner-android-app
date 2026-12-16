package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HabitBadgeId
import com.example.ui.theme.ZenColors
import com.example.ui.theme.ZenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class BadgeVisualStyle(
    val icon: ImageVector,
    val primaryColor: Color,
    val secondaryColor: Color,
    val pastelTint: Color
)

fun badgeVisualStyle(badge: HabitBadgeId, colors: ZenColors): BadgeVisualStyle = when (badge) {
    HabitBadgeId.FIRST_SPARK -> BadgeVisualStyle(
        icon = Icons.Filled.Bolt,
        primaryColor = colors.accentFitness,
        secondaryColor = Color(0xFFF2BE6B),
        pastelTint = colors.pastelAmber
    )
    HabitBadgeId.THREE_DAY_FLOW -> BadgeVisualStyle(
        icon = Icons.Filled.LocalFireDepartment,
        primaryColor = colors.accentPrivate,
        secondaryColor = Color(0xFFF3A286),
        pastelTint = colors.pastelPeach
    )
    HabitBadgeId.WEEK_MASTER -> BadgeVisualStyle(
        icon = Icons.Filled.WorkspacePremium,
        primaryColor = colors.accentWork,
        secondaryColor = Color(0xFF83C9A3),
        pastelTint = colors.pastelSage
    )
    HabitBadgeId.PERFECT_DAY -> BadgeVisualStyle(
        icon = Icons.Filled.WbSunny,
        primaryColor = colors.accentWater,
        secondaryColor = Color(0xFF8ECAE6),
        pastelTint = colors.pastelSky
    )
    HabitBadgeId.FOURTEEN_RHYTHM -> BadgeVisualStyle(
        icon = Icons.Filled.Diamond,
        primaryColor = colors.accentSelfCare,
        secondaryColor = Color(0xFFC5B4F5),
        pastelTint = colors.pastelLavender
    )
    HabitBadgeId.CONSISTENCY_25 -> BadgeVisualStyle(
        icon = Icons.Filled.EmojiEvents,
        primaryColor = Color(0xFFD1933D),
        secondaryColor = Color(0xFFF7D07A),
        pastelTint = colors.pastelAmber
    )
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val spinSpeed: Float,
    val color: Color,
    val isCircle: Boolean
)

@Composable
fun BadgeUnlockCelebrationOverlay(
    badge: HabitBadgeId?,
    onDismiss: () -> Unit
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = badge != null,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(200))
    ) {
        if (badge == null) return@AnimatedVisibility
        val style = badgeVisualStyle(badge, colors)

        val burstProgress = remember(badge) { Animatable(0f) }
        val medalScale = remember(badge) { Animatable(0.25f) }
        val medalFlipY = remember(badge) { Animatable(-180f) }
        val ringPulse = remember(badge) { Animatable(0f) }

        val particles = remember(badge) {
            val palette = listOf(
                style.primaryColor,
                style.secondaryColor,
                colors.accentWork,
                colors.accentSelfCare,
                colors.accentPrivate,
                colors.accentWater,
                colors.accentFitness
            )
            val rnd = Random(badge.ordinal * 97 + 13)
            List(42) {
                ConfettiParticle(
                    angleRad = (rnd.nextFloat() * 2f * PI.toFloat()),
                    speed = 0.45f + rnd.nextFloat() * 0.85f,
                    sizeDp = 5f + rnd.nextFloat() * 6f,
                    spinSpeed = (rnd.nextFloat() - 0.5f) * 520f,
                    color = palette[rnd.nextInt(palette.size)],
                    isCircle = rnd.nextBoolean()
                )
            }
        }

        val infiniteTransition = rememberInfiniteTransition(label = "medal_shimmer")
        val glowBreath by infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "medal_glow_breath"
        )

        LaunchedEffect(badge) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            launch {
                medalScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                medalFlipY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                ringPulse.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(900, easing = FastOutSlowInEasing)
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(1650, easing = LinearOutSlowInEasing)
                )
            }
            delay(180)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isDark) 0.68f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("badge_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Pastel Confetti & Sparkle Burst Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = burstProgress.value
                val cx = size.width / 2f
                val cy = size.height * 0.43f
                val maxDist = minOf(size.width, size.height) * 0.56f
                val alphaFade = (1f - ((t - 0.55f) / 0.45f).coerceIn(0f, 1f))

                // Expanding pastel shockwave rings
                val ringT = ringPulse.value
                if (ringT < 1f) {
                    drawCircle(
                        color = style.primaryColor.copy(alpha = (1f - ringT) * 0.35f),
                        radius = 48.dp.toPx() + ringT * 150.dp.toPx(),
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = style.secondaryColor.copy(alpha = (1f - ringT) * 0.25f),
                        radius = 30.dp.toPx() + ringT * 110.dp.toPx(),
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }

                // Confetti particles with gravity arc
                if (alphaFade > 0.01f) {
                    particles.forEach { p ->
                        val dist = maxDist * p.speed * t
                        val gravity = 190.dp.toPx() * t * t
                        val px = cx + cos(p.angleRad) * dist
                        val py = cy + sin(p.angleRad) * dist + gravity
                        val sz = p.sizeDp.dp.toPx()

                        if (p.isCircle) {
                            drawCircle(
                                color = p.color.copy(alpha = alphaFade),
                                radius = sz * 0.55f,
                                center = Offset(px, py)
                            )
                        } else {
                            rotate(degrees = p.spinSpeed * t, pivot = Offset(px, py)) {
                                drawRect(
                                    color = p.color.copy(alpha = alphaFade),
                                    topLeft = Offset(px - sz / 2f, py - sz * 0.32f),
                                    size = Size(sz, sz * 0.64f)
                                )
                            }
                        }
                    }
                }
            }

            // Frosted Celebration Card
            AnimatedVisibility(
                visible = true,
                enter = scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 28.dp)
                        .widthIn(max = 360.dp)
                        .shadow(
                            elevation = 24.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = style.primaryColor.copy(alpha = 0.35f),
                            spotColor = style.primaryColor.copy(alpha = 0.35f)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        ),
                    shape = RoundedCornerShape(32.dp),
                    color = colors.sheetSurface,
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(style.primaryColor.copy(alpha = 0.65f), colors.cardRimLight)
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = style.pastelTint
                        ) {
                            Text(
                                text = stringResource(R.string.badge_unlock_banner),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                ),
                                color = style.primaryColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }

                        // Animated 3D Flip + Breathing Glow Medallion
                        Box(
                            modifier = Modifier
                                .size(118.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((104 * glowBreath).dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                style.primaryColor.copy(alpha = 0.28f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .graphicsLayer {
                                        scaleX = medalScale.value
                                        scaleY = medalScale.value
                                        rotationY = medalFlipY.value
                                        cameraDistance = 12f * density
                                    }
                                    .shadow(
                                        elevation = 16.dp,
                                        shape = CircleShape,
                                        ambientColor = style.primaryColor.copy(alpha = 0.45f),
                                        spotColor = style.primaryColor.copy(alpha = 0.45f)
                                    )
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(style.secondaryColor, style.primaryColor)
                                        )
                                    )
                                    .border(3.dp, Color.White.copy(alpha = 0.75f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = style.icon,
                                    contentDescription = stringResource(badge.titleRes),
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(badge.titleRes),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(badge.subtitleRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("badge_celebration_close_btn"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = style.primaryColor,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.badge_celebrate_cta),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}
