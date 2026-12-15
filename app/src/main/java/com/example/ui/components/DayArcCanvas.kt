package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZenTheme
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun formatMinutesAsClock(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val h = norm / 60
    val m = norm % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun currentMinuteOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

fun greetingForMinute(
    minuteOfDay: Int,
    dayStartMinutes: Int = 390,
    dayEndMinutes: Int = 1170
): String {
    val norm = ((minuteOfDay % 1440) + 1440) % 1440
    val safeStart = dayStartMinutes.coerceIn(240, 660)
    val safeEnd = dayEndMinutes.coerceIn(safeStart + 240, 1380)
    val dawnThreshold = (safeStart - 60).coerceAtLeast(0)
    val eveningThreshold = (safeEnd - 90).coerceAtLeast(720)
    return when {
        norm in dawnThreshold until 720 -> "Günaydın"
        norm in 720 until eveningThreshold -> "İyi Günler"
        norm in eveningThreshold until 1350 -> "İyi Akşamlar"
        else -> "İyi Geceler"
    }
}

data class CelestialArcState(
    val isDaytime: Boolean,
    val progress: Float,
    val leftClock: String,
    val rightClock: String,
    val currentClock: String,
    val remainingMinutes: Int,
    val phaseLabel: String
)

fun computeCelestialArcState(
    nowMinutes: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): CelestialArcState {
    val safeStart = dayStartMinutes.coerceIn(240, 660)
    val safeEnd = dayEndMinutes.coerceIn(safeStart + 240, 1380)
    val now = ((nowMinutes % 1440) + 1440) % 1440
    val currentClock = formatMinutesAsClock(now)

    return if (now in safeStart until safeEnd) {
        val daySpan = (safeEnd - safeStart).coerceAtLeast(1)
        val progress = ((now - safeStart).toFloat() / daySpan.toFloat()).coerceIn(0f, 1f)
        CelestialArcState(
            isDaytime = true,
            progress = progress,
            leftClock = formatMinutesAsClock(safeStart),
            rightClock = formatMinutesAsClock(safeEnd),
            currentClock = currentClock,
            remainingMinutes = (safeEnd - now).coerceAtLeast(0),
            phaseLabel = "Gündüz Akışı"
        )
    } else {
        val nightSpan = (1440 - (safeEnd - safeStart)).coerceAtLeast(1)
        val elapsedNight = if (now >= safeEnd) now - safeEnd else (1440 - safeEnd) + now
        val progress = (elapsedNight.toFloat() / nightSpan.toFloat()).coerceIn(0f, 1f)
        CelestialArcState(
            isDaytime = false,
            progress = progress,
            leftClock = formatMinutesAsClock(safeEnd),
            rightClock = formatMinutesAsClock(safeStart),
            currentClock = currentClock,
            remainingMinutes = (nightSpan - elapsedNight).coerceAtLeast(0),
            phaseLabel = "Gece Sakinliği"
        )
    }
}

fun formatDurationShortTr(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}s ${m}dk"
        h > 0 -> "${h}s"
        else -> "${m}dk"
    }
}

@Composable
fun DayArcHeroSection(
    dailyPct: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current

    var liveMinute by remember { mutableIntStateOf(currentMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            liveMinute = currentMinuteOfDay()
        }
    }

    // Tap the horizon arc or phase pill to preview sunrise / noon / golden hour / night moon
    val previewSteps = remember { listOf<Int?>(null, 510, 780, 1110, 1350) }
    var previewIndex by remember { mutableIntStateOf(0) }
    val previewMinute = previewSteps[previewIndex]
    val activeMinute = previewMinute ?: liveMinute
    val isPreview = previewMinute != null

    val arcState = computeCelestialArcState(
        nowMinutes = activeMinute,
        dayStartMinutes = dayStartMinutes,
        dayEndMinutes = dayEndMinutes
    )

    val animatedProgress by animateFloatAsState(
        targetValue = arcState.progress,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "day_arc_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "celestial_ambient")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "celestial_halo_pulse"
    )
    val sunRayRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_ray_rotation"
    )
    val starTwinkle by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "night_star_twinkle"
    )

    val phaseTint = if (arcState.isDaytime) colors.solarAmber else colors.lunarIndigo
    val phaseBadgeBg = if (arcState.isDaytime) {
        colors.pastelAmber
    } else if (colors.isDark) {
        colors.lunarIndigo.copy(alpha = 0.24f)
    } else {
        colors.lunarSilver.copy(alpha = 0.55f)
    }

    val cyclePreview = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        previewIndex = (previewIndex + 1) % previewSteps.size
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Top row: Time-of-day pill + Daily Balance %
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = cyclePreview,
                shape = CircleShape,
                color = phaseBadgeBg,
                border = BorderStroke(1.dp, phaseTint.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (arcState.isDaytime) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                        contentDescription = null,
                        tint = phaseTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isPreview) "Önizleme • ${arcState.currentClock}" else "${arcState.phaseLabel} • ${arcState.currentClock}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "%$dailyPct",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary
                )
                Text(
                    text = "Günlük Denge",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Animated Weather-Style Horizon Arc
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = cyclePreview)
                .semantics {
                    contentDescription = "${arcState.phaseLabel}, saat ${arcState.currentClock}, günlük denge yüzde $dailyPct"
                }
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas

            val padX = 22.dp.toPx()
            val topPad = 22.dp.toPx()
            val horizonY = size.height - 14.dp.toPx()
            val rx = ((size.width - padX * 2f) / 2f).coerceAtLeast(24f)
            val ry = (horizonY - topPad).coerceAtLeast(24f)
            val cx = size.width / 2f
            val arcTopLeft = Offset(cx - rx, horizonY - ry)
            val arcSize = Size(rx * 2f, ry * 2f)

            // 1. Subtle sky dome glow under the arc
            val domeCenter = Offset(cx, horizonY - ry * 0.25f)
            val domeRadius = (maxOf(rx, ry) * 1.15f).coerceAtLeast(1f)
            val domeGlowColor = if (arcState.isDaytime) {
                colors.solarGold.copy(alpha = if (colors.isDark) 0.10f else 0.14f)
            } else {
                colors.lunarIndigo.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(domeGlowColor, Color.Transparent),
                    center = domeCenter,
                    radius = domeRadius
                ),
                center = domeCenter,
                radius = domeRadius
            )

            // 2. Soft faded horizon baseline
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, colors.horizonLine, colors.horizonLine, Color.Transparent),
                    startX = 0f,
                    endX = size.width
                ),
                start = Offset(6.dp.toPx(), horizonY),
                end = Offset(size.width - 6.dp.toPx(), horizonY),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 3. Full dashed trajectory arc
            drawArc(
                color = colors.inkMuted.copy(alpha = if (colors.isDark) 0.28f else 0.22f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            )

            // 4. Elapsed gradient progress arc
            if (animatedProgress > 0.005f) {
                val activeBrush = if (arcState.isDaytime) {
                    Brush.horizontalGradient(
                        colors = listOf(colors.solarGold, colors.solarAmber, colors.accentPrivate),
                        startX = cx - rx,
                        endX = cx + rx
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(colors.lunarIndigo, colors.lunarSilver),
                        startX = cx - rx,
                        endX = cx + rx
                    )
                }
                drawArc(
                    brush = activeBrush,
                    startAngle = 180f,
                    sweepAngle = 180f * animatedProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 5. Horizon anchor dots
            val anchorRadius = 3.dp.toPx()
            drawCircle(
                color = if (arcState.isDaytime) colors.solarGold else colors.lunarIndigo,
                radius = anchorRadius,
                center = Offset(cx - rx, horizonY)
            )
            drawCircle(
                color = colors.inkMuted.copy(alpha = 0.45f),
                radius = anchorRadius,
                center = Offset(cx + rx, horizonY)
            )

            // 6. Celestial body position along the half-ellipse
            val angleRad = PI * (1.0 - animatedProgress.toDouble())
            val orbX = cx + rx * cos(angleRad).toFloat()
            val orbY = horizonY - ry * sin(angleRad).toFloat()
            val orbCenter = Offset(orbX, orbY)

            if (arcState.isDaytime) {
                // Warm solar aura
                val auraRadius = (24.dp.toPx() * haloPulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.solarGold.copy(alpha = 0.48f),
                            colors.solarAmber.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = orbCenter,
                        radius = auraRadius
                    ),
                    center = orbCenter,
                    radius = auraRadius
                )

                // Slowly rotating delicate sun rays
                val rayInner = 11.5.dp.toPx()
                val rayOuter = 15.dp.toPx()
                for (i in 0 until 8) {
                    val rayAngle = Math.toRadians((sunRayRotation + i * 45f).toDouble())
                    val dx = cos(rayAngle).toFloat()
                    val dy = sin(rayAngle).toFloat()
                    drawLine(
                        color = colors.solarGold.copy(alpha = 0.72f),
                        start = Offset(orbX + dx * rayInner, orbY + dy * rayInner),
                        end = Offset(orbX + dx * rayOuter, orbY + dy * rayOuter),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Sun core + bright inner disk
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF4C7), colors.solarGold, colors.solarAmber),
                        center = Offset(orbX - 2.dp.toPx(), orbY - 2.dp.toPx()),
                        radius = 11.dp.toPx()
                    ),
                    radius = 9.5.dp.toPx(),
                    center = orbCenter
                )
            } else {
                // Night sky stars (twinkling softly inside the upper dome)
                val starCoords = listOf(
                    Triple(cx - rx * 0.62f, horizonY - ry * 0.48f, 2.0.dp.toPx()),
                    Triple(cx - rx * 0.34f, horizonY - ry * 0.78f, 1.5.dp.toPx()),
                    Triple(cx - rx * 0.08f, horizonY - ry * 0.56f, 2.2.dp.toPx()),
                    Triple(cx + rx * 0.18f, horizonY - ry * 0.82f, 1.6.dp.toPx()),
                    Triple(cx + rx * 0.44f, horizonY - ry * 0.64f, 2.1.dp.toPx()),
                    Triple(cx + rx * 0.66f, horizonY - ry * 0.40f, 1.4.dp.toPx()),
                    Triple(cx - rx * 0.48f, horizonY - ry * 0.25f, 1.4.dp.toPx())
                )
                starCoords.forEachIndexed { idx, (sx, sy, sr) ->
                    val alpha = if (idx % 2 == 0) starTwinkle else (1.28f - starTwinkle).coerceIn(0.25f, 0.95f)
                    val starColor = if (colors.isDark) colors.lunarSilver else colors.lunarIndigo
                    drawCircle(
                        color = starColor.copy(alpha = alpha),
                        radius = sr,
                        center = Offset(sx, sy)
                    )
                }

                // Cool moonlight aura
                val moonAuraRadius = (24.dp.toPx() * haloPulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colors.lunarSilver.copy(alpha = if (colors.isDark) 0.42f else 0.55f),
                            colors.lunarIndigo.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = orbCenter,
                        radius = moonAuraRadius
                    ),
                    center = orbCenter,
                    radius = moonAuraRadius
                )

                // Crescent moon via boolean path difference
                val moonR = 9.5.dp.toPx()
                val cutR = 8.4.dp.toPx()
                val cutOffsetX = orbX + 4.2.dp.toPx()
                val cutOffsetY = orbY - 2.6.dp.toPx()

                val fullMoonPath = Path().apply {
                    addOval(Rect(orbX - moonR, orbY - moonR, orbX + moonR, orbY + moonR))
                }
                val cutPath = Path().apply {
                    addOval(Rect(cutOffsetX - cutR, cutOffsetY - cutR, cutOffsetX + cutR, cutOffsetY + cutR))
                }
                val crescentPath = Path.combine(PathOperation.Difference, fullMoonPath, cutPath)
                drawPath(
                    path = crescentPath,
                    color = if (colors.isDark) colors.lunarSilver else colors.lunarIndigo
                )
            }
        }

        // Horizon footer row: sunrise/sunset clocks + countdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (arcState.isDaytime) Icons.Outlined.WbTwilight else Icons.Outlined.NightsStay,
                    contentDescription = null,
                    tint = phaseTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = arcState.leftClock,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkPrimary
                )
            }

            Text(
                text = if (isPreview) {
                    "Canlıya dönmek için dokun"
                } else if (arcState.isDaytime) {
                    "Gün batımına ${formatDurationShortTr(arcState.remainingMinutes)}"
                } else {
                    "Gün doğumuna ${formatDurationShortTr(arcState.remainingMinutes)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = arcState.rightClock,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.inkMuted
            )
        }
    }
}
