package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ZenTheme
import java.util.Calendar
import java.util.Locale

data class HeroPillarMetric(
    val label: String,
    val valueText: String,
    val progress: Float,
    val accent: Color,
    val softBg: Color,
    val icon: ImageVector,
    val onClick: () -> Unit
)

data class HeroNextReminder(
    val timeText: String,
    val title: String,
    val remainingText: String,
    val accent: Color
)

fun currentMinuteOfDay(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

fun formatMinutesAsClock(minutes: Int): String {
    val normalized = ((minutes % 1440) + 1440) % 1440
    val h = normalized / 60
    val m = normalized % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

@Composable
fun greetingForMinute(minuteOfDay: Int): String {
    val hour = ((minuteOfDay % 1440) + 1440) % 1440 / 60
    return when (hour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..17 -> stringResource(R.string.greeting_day)
        in 18..22 -> stringResource(R.string.greeting_evening)
        else -> stringResource(R.string.greeting_night)
    }
}

/**
 * Progress-reactive living strata hero card (Option B).
 *
 * Intentionally avoids any tab-switch replay or infinite animation loop:
 * state animates smoothly ONLY when `dailyPct` or a pillar metric changes.
 */
@Composable
fun DayProgressHeroSection(
    dailyPct: Int,
    pillars: List<HeroPillarMetric>,
    nextReminder: HeroNextReminder?,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val clampedPct = dailyPct.coerceIn(0, 100)

    val animatedProgress by animateFloatAsState(
        targetValue = clampedPct / 100f,
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "day_hero_progress"
    )

    val (targetPrimary, targetGlow, targetWash) = when {
        clampedPct >= 100 -> Triple(
            colors.accentWork,
            if (colors.isDark) colors.accentWork.copy(alpha = 0.42f) else colors.solarGold.copy(alpha = 0.34f),
            if (colors.isDark) Color(0xFF1A2D28) else colors.pastelSage
        )
        clampedPct >= 80 -> Triple(
            colors.accentSelfCare,
            colors.solarGold.copy(alpha = if (colors.isDark) 0.34f else 0.28f),
            if (colors.isDark) Color(0xFF232033) else colors.pastelLavender
        )
        clampedPct >= 40 -> Triple(
            colors.accentWork,
            colors.accentWater.copy(alpha = if (colors.isDark) 0.30f else 0.24f),
            if (colors.isDark) Color(0xFF17272A) else colors.pastelSage.copy(alpha = 0.85f)
        )
        clampedPct >= 1 -> Triple(
            colors.solarAmber,
            colors.solarGold.copy(alpha = if (colors.isDark) 0.28f else 0.24f),
            if (colors.isDark) Color(0xFF262121) else colors.pastelAmber.copy(alpha = 0.90f)
        )
        else -> Triple(
            colors.accentWater,
            colors.accentWater.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
            if (colors.isDark) Color(0xFF172030) else colors.pastelSky.copy(alpha = 0.78f)
        )
    }

    val primaryTint by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 480),
        label = "hero_primary_tint"
    )
    val glowTint by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(durationMillis = 520),
        label = "hero_glow_tint"
    )
    val washTint by animateColorAsState(
        targetValue = targetWash,
        animationSpec = tween(durationMillis = 520),
        label = "hero_wash_tint"
    )

    val stageTitle = stringResource(
        when {
            clampedPct >= 100 -> R.string.hero_stage_complete
            clampedPct >= 80 -> R.string.hero_stage_almost
            clampedPct >= 40 -> R.string.hero_stage_flow
            clampedPct >= 1 -> R.string.hero_stage_warming
            else -> R.string.hero_stage_start
        }
    )
    val stageSubtitle = stringResource(
        when {
            clampedPct >= 100 -> R.string.hero_sub_complete
            clampedPct >= 80 -> R.string.hero_sub_almost
            clampedPct >= 40 -> R.string.hero_sub_flow
            clampedPct >= 1 -> R.string.hero_sub_warming
            else -> R.string.hero_sub_start
        }
    )
    val a11yDesc = stringResource(R.string.hero_a11y_desc, clampedPct, stageTitle)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_progress_hero")
            .semantics { contentDescription = a11yDesc },
        shape = RoundedCornerShape(28.dp),
        color = colors.cardSolid,
        border = BorderStroke(1.dp, primaryTint.copy(alpha = if (colors.isDark) 0.34f else 0.24f)),
        shadowElevation = if (colors.isDark) 8.dp else 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Living abstract strata + ambient bloom driven solely by completion progress
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val p = animatedProgress.coerceIn(0f, 1f)

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.cardSolid,
                            washTint.copy(alpha = if (colors.isDark) 0.55f else 0.42f)
                        )
                    )
                )

                val bloomRadius = (w * (0.42f + 0.30f * p)).coerceAtLeast(1f)
                val bloomCenter = Offset(
                    x = w * (0.24f + 0.56f * p),
                    y = h * (0.86f - 0.58f * p)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowTint,
                            primaryTint.copy(alpha = (0.08f + 0.14f * p)),
                            Color.Transparent
                        ),
                        center = bloomCenter,
                        radius = bloomRadius
                    ),
                    radius = bloomRadius,
                    center = bloomCenter
                )

                // Back organic stratum
                val backLevel = h * (1f - (0.14f + 0.66f * p))
                val backPath = Path().apply {
                    moveTo(0f, backLevel + h * 0.04f)
                    cubicTo(
                        w * 0.30f, backLevel - h * 0.08f,
                        w * 0.68f, backLevel + h * 0.10f,
                        w, backLevel - h * 0.02f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = backPath,
                    color = primaryTint.copy(alpha = (if (colors.isDark) 0.12f else 0.09f) + 0.09f * p)
                )

                // Middle translucent stratum
                val midLevel = h * (1f - (0.10f + 0.52f * p))
                val midPath = Path().apply {
                    moveTo(0f, midLevel - h * 0.02f)
                    cubicTo(
                        w * 0.36f, midLevel + h * 0.08f,
                        w * 0.72f, midLevel - h * 0.09f,
                        w, midLevel + h * 0.03f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = midPath,
                    color = washTint.copy(alpha = (if (colors.isDark) 0.40f else 0.48f) + 0.14f * p)
                )

                // Front soft stratum
                val frontLevel = h * (1f - (0.06f + 0.36f * p))
                val frontPath = Path().apply {
                    moveTo(0f, frontLevel + h * 0.03f)
                    cubicTo(
                        w * 0.28f, frontLevel - h * 0.05f,
                        w * 0.64f, frontLevel + h * 0.06f,
                        w, frontLevel - h * 0.01f
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = frontPath,
                    color = primaryTint.copy(alpha = (if (colors.isDark) 0.14f else 0.10f) + 0.08f * p)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Row: Stage Copy + Live Completion Ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stageTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier.size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 6.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            drawArc(
                                color = colors.inkMuted.copy(alpha = if (colors.isDark) 0.22f else 0.14f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = primaryTint,
                                startAngle = -90f,
                                sweepAngle = animatedProgress.coerceIn(0f, 1f) * 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$clampedPct%",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.inkPrimary
                        )
                    }
                }

                // Middle Row: Interactive Core Pillar Tiles
                if (pillars.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pillars.forEach { pillar ->
                            val pillarProgress by animateFloatAsState(
                                targetValue = pillar.progress.coerceIn(0f, 1f),
                                animationSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioNoBouncy
                                ),
                                label = "pillar_prog_${pillar.label}"
                            )
                            Surface(
                                onClick = pillar.onClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.cardSolid.copy(alpha = if (colors.isDark) 0.72f else 0.78f),
                                border = BorderStroke(1.dp, pillar.accent.copy(alpha = if (colors.isDark) 0.28f else 0.18f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(pillar.softBg.copy(alpha = if (colors.isDark) 0.45f else 0.9f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = pillar.icon,
                                                contentDescription = null,
                                                tint = pillar.accent,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = pillar.valueText,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = pillar.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(colors.subtle.copy(alpha = if (colors.isDark) 0.7f else 0.9f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(pillarProgress)
                                                .clip(CircleShape)
                                                .background(pillar.accent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Optional Pill: Next Upcoming Reminder
                if (nextReminder != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.cardSolid.copy(alpha = if (colors.isDark) 0.78f else 0.84f))
                            .clickable(onClick = onOpenReminders)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("hero_next_reminder_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = null,
                            tint = nextReminder.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = nextReminder.timeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = nextReminder.accent
                        )
                        Text(
                            text = nextReminder.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = nextReminder.accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f)
                        ) {
                            Text(
                                text = nextReminder.remainingText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = nextReminder.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
