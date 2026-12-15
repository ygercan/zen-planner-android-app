package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ZenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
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

private enum class SkyArcMode { LIVE, MANUAL, PLAY }

private data class SkyStop(
    val t: Float,
    val top: Color,
    val bottom: Color
)

private val SKY_STOPS = listOf(
    SkyStop(0.0f, Color(0xFFF3C9A5), Color(0xFFFBE8D0)),
    SkyStop(0.5f, Color(0xFFBFDCEB), Color(0xFFF6F0E2)),
    SkyStop(1.0f, Color(0xFFE59A6B), Color(0xFFF5C9A0)),
    SkyStop(1.2f, Color(0xFF141B3A), Color(0xFF2A3160)),
    SkyStop(1.8f, Color(0xFF141B3A), Color(0xFF2A3160)),
    SkyStop(2.0f, Color(0xFFF3C9A5), Color(0xFFFBE8D0))
)

private data class SkyStar(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float
)

private val NIGHT_STARS: List<SkyStar> = run {
    var s = 7
    fun nextFloat(): Float {
        s += 0x6D2B79F5
        var r = (s xor (s ushr 15)) * (1 or s)
        r = (r + (r xor (r ushr 7)) * (61 or r)) xor r
        val unsigned = (r xor (r ushr 14)).toLong() and 0xFFFFFFFFL
        return unsigned.toFloat() / 4294967296f
    }
    List(34) {
        SkyStar(
            xFrac = nextFloat(),
            yFrac = nextFloat() * 0.72f,
            radiusDp = 0.8f + nextFloat() * 1.6f
        )
    }
}

private fun computeCelestialT(
    minuteOfDay: Float,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): Float {
    val safeStart = dayStartMinutes.coerceIn(240, 660).toFloat()
    val safeEnd = dayEndMinutes.coerceIn(safeStart.toInt() + 240, 1380).toFloat()
    val m = ((minuteOfDay % 1440f) + 1440f) % 1440f
    val dayLen = (safeEnd - safeStart).coerceAtLeast(1f)
    val nightLen = (1440f - dayLen).coerceAtLeast(1f)
    return if (m >= safeStart && m < safeEnd) {
        ((m - safeStart) / dayLen).coerceIn(0f, 0.9999f)
    } else {
        val elapsed = if (m >= safeEnd) m - safeEnd else m + 1440f - safeEnd
        1f + (elapsed / nightLen).coerceIn(0f, 0.9999f)
    }
}

private fun skyGradientColors(t: Float): Pair<Color, Color> {
    val clamped = t.coerceIn(0f, 2f)
    for (i in 0 until SKY_STOPS.lastIndex) {
        val a = SKY_STOPS[i]
        val b = SKY_STOPS[i + 1]
        if (clamped <= b.t) {
            val span = (b.t - a.t).coerceAtLeast(0.0001f)
            val f = ((clamped - a.t) / span).coerceIn(0f, 1f)
            return lerp(a.top, b.top, f) to lerp(a.bottom, b.bottom, f)
        }
    }
    val last = SKY_STOPS.last()
    return last.top to last.bottom
}

private fun nightFactor(t: Float): Float = when {
    t < 1f -> 0f
    t < 1.2f -> (t - 1f) / 0.2f
    t < 1.8f -> 1f
    t < 2f -> (2f - t) / 0.2f
    else -> 0f
}.coerceIn(0f, 1f)

private fun phaseLabelForMinute(
    minuteOfDay: Float,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): String {
    val safeStart = dayStartMinutes.coerceIn(240, 660)
    val safeEnd = dayEndMinutes.coerceIn(safeStart + 240, 1380)
    val m = ((minuteOfDay % 1440f) + 1440f) % 1440f
    return if (m >= safeStart && m < safeEnd) {
        when {
            m < safeStart + 90 -> "Şafak"
            m > safeEnd - 90 -> "Gün batımı"
            else -> "Gündüz"
        }
    } else {
        "Gece"
    }
}

private fun remainingPhaseText(
    minuteOfDay: Float,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): String {
    val safeStart = dayStartMinutes.coerceIn(240, 660)
    val safeEnd = dayEndMinutes.coerceIn(safeStart + 240, 1380)
    val m = (((minuteOfDay % 1440f) + 1440f) % 1440f).toInt()
    return if (m in safeStart until safeEnd) {
        val rem = (safeEnd - m).coerceAtLeast(0)
        "Gün batımına ${formatDurationShortTr(rem)}"
    } else {
        val elapsed = if (m >= safeEnd) m - safeEnd else m + 1440 - safeEnd
        val nightLen = (1440 - (safeEnd - safeStart)).coerceAtLeast(1)
        val rem = (nightLen - elapsed).coerceAtLeast(0)
        "Gün doğumuna ${formatDurationShortTr(rem)}"
    }
}

private fun arcPoint(cx: Float, cy: Float, r: Float, u: Float): Offset {
    val a = PI * (1.0 - u.toDouble())
    return Offset(
        x = cx + r * cos(a).toFloat(),
        y = cy - r * sin(a).toFloat()
    )
}

private fun bodyU(f: Float): Float = -0.07f + 1.14f * f

@Composable
fun DayArcHeroSection(
    dailyPct: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(SkyArcMode.LIVE) }
    var controlsOpen by remember { mutableStateOf(false) }
    var displayMinutes by remember { mutableFloatStateOf(currentMinuteOfDay().toFloat()) }
    val celT = remember { Animatable(0f) }
    var introTrigger by remember { mutableIntStateOf(0) }
    val introEasing = remember { CubicBezierEasing(0.65f, 0f, 0.35f, 1f) }

    // Opening sweep: sunrise (t=0) -> current live time
    LaunchedEffect(introTrigger) {
        mode = SkyArcMode.LIVE
        val now = currentMinuteOfDay().toFloat()
        displayMinutes = now
        celT.snapTo(0f)
        val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
        celT.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = 2800, easing = introEasing)
        )
    }

    // Re-sync smoothly if user changes sunrise/sunset window in Settings
    var skipFirstWindowSync by remember { mutableStateOf(true) }
    LaunchedEffect(dayStartMinutes, dayEndMinutes) {
        if (skipFirstWindowSync) {
            skipFirstWindowSync = false
        } else if (mode == SkyArcMode.LIVE) {
            val now = currentMinuteOfDay().toFloat()
            displayMinutes = now
            val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
            celT.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 700, easing = introEasing)
            )
        }
    }

    // Periodic 30s live tick or 24h continuous playback loop
    LaunchedEffect(mode, dayStartMinutes, dayEndMinutes) {
        when (mode) {
            SkyArcMode.LIVE -> {
                while (isActive) {
                    delay(30_000L)
                    val now = currentMinuteOfDay().toFloat()
                    displayMinutes = now
                    val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
                    if (target < celT.value - 1f) {
                        celT.snapTo(target)
                    } else {
                        celT.animateTo(
                            targetValue = target,
                            animationSpec = tween(durationMillis = 700, easing = introEasing)
                        )
                    }
                }
            }
            SkyArcMode.PLAY -> {
                var lastNanos = 0L
                while (isActive) {
                    withFrameNanos { nanos ->
                        if (lastNanos != 0L) {
                            val dtSec = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                            displayMinutes = (displayMinutes + dtSec * 60f) % 1440f
                        }
                        lastNanos = nanos
                    }
                    celT.snapTo(computeCelestialT(displayMinutes, dayStartMinutes, dayEndMinutes))
                }
            }
            SkyArcMode.MANUAL -> Unit
        }
    }

    // Ambient solar breathing & star twinkle
    val infiniteTransition = rememberInfiniteTransition(label = "sky_ambient")
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_breath_phase"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle_phase"
    )

    val t = celT.value.coerceIn(0f, 2f)
    val na = nightFactor(t)
    val displayIntMinutes = floor(displayMinutes).toInt()
    val clockLabel = formatMinutesAsClock(displayIntMinutes)
    val phaseLabel = phaseLabelForMinute(displayMinutes, dayStartMinutes, dayEndMinutes)
    val rangeLabel = "${formatMinutesAsClock(dayStartMinutes)}–${formatMinutesAsClock(dayEndMinutes)}"
    val countdownLabel = remainingPhaseText(displayMinutes, dayStartMinutes, dayEndMinutes)

    Column(modifier = modifier.fillMaxWidth()) {
        // 1. Full-bleed Sky & Horizon Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controlsOpen = !controlsOpen
                }
                .semantics {
                    contentDescription = "$phaseLabel, saat $clockLabel, günlük denge yüzde $dailyPct"
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val cx = w / 2f
                val cy = h * 0.88f
                val r = minOf(w * 0.42f, cy * 0.92f).coerceAtLeast(24f)

                // Sky vertical gradient
                val (skyTop, skyBottom) = skyGradientColors(t)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(skyTop, skyBottom),
                        startY = 0f,
                        endY = cy
                    ),
                    topLeft = Offset.Zero,
                    size = Size(w, cy)
                )

                // 34 Twinkling night stars
                if (na > 0.01f) {
                    val tw = twinklePhase * 2f * PI.toFloat()
                    NIGHT_STARS.forEachIndexed { idx, star ->
                        val alpha = (na * (0.55f + 0.45f * sin(tw + idx * 1.7f))).coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = star.radiusDp.dp.toPx(),
                            center = Offset(star.xFrac * w, star.yFrac * cy)
                        )
                    }
                }

                // Sun and Moon clipped cleanly at the horizon line
                clipRect(left = 0f, top = 0f, right = w, bottom = cy) {
                    val breath = 1f + 0.06f * sin(breathPhase * 2f * PI.toFloat())

                    // Daytime Sun (t <= 1.08 so it sets smoothly below the horizon)
                    if (t <= 1.08f) {
                        val p = arcPoint(cx, cy, r, bodyU(t))
                        val sr = r * 0.115f
                        val hz = 1f - minOf(1f, abs(t - 0.5f) * 2f)
                        val core = lerp(Color(0xFFFFC857), Color(0xFFF08A4B), hz)
                        val sunGlowR = (sr * 3.6f * breath).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(core.copy(alpha = 0.55f), Color(0x00FFC857)),
                                center = p,
                                radius = sunGlowR
                            ),
                            center = p,
                            radius = sunGlowR
                        )
                        drawCircle(
                            color = core,
                            radius = sr,
                            center = p
                        )
                    }

                    // Nighttime Crescent Moon (t >= 0.92 so it rises smoothly from the horizon)
                    if (t >= 0.92f) {
                        val q = arcPoint(cx, cy, r, bodyU(t - 1f))
                        val mr = r * 0.10f
                        val moonGlowR = (mr * 3.2f).coerceAtLeast(1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x66F4EFD8), Color(0x00F4EFD8)),
                                center = q,
                                radius = moonGlowR
                            ),
                            center = q,
                            radius = moonGlowR
                        )

                        val fullMoonPath = Path().apply {
                            addOval(Rect(q.x - mr, q.y - mr, q.x + mr, q.y + mr))
                        }
                        val cutCx = q.x + mr * 0.50f
                        val cutCy = q.y - mr * 0.18f
                        val cutR = mr * 0.85f
                        val cutPath = Path().apply {
                            addOval(Rect(cutCx - cutR, cutCy - cutR, cutCx + cutR, cutCy + cutR))
                        }
                        val crescent = Path.combine(PathOperation.Difference, fullMoonPath, cutPath)
                        drawPath(path = crescent, color = Color(0xFFF4EFD8))
                    }
                }

                // Trajectory arc (dashed remaining + solid traveled)
                val tc = lerp(Color(0xFF8A6A4F), Color.White, na)
                val arcTopLeft = Offset(cx - r, cy - r)
                val arcSize = Size(r * 2f, r * 2f)
                drawArc(
                    color = tc.copy(alpha = 0.35f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(7.dp.toPx(), 10.dp.toPx()),
                            0f
                        )
                    )
                )

                val tr = (if (t <= 1f) t else t - 1f).coerceIn(0f, 1f)
                if (tr > 0.002f) {
                    drawArc(
                        color = tc.copy(alpha = 0.82f),
                        startAngle = 180f,
                        sweepAngle = 180f * tr,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Horizon ground band + crisp horizon line
                drawRect(
                    color = lerp(Color(0xFFE6D5BC), Color(0xFF1B2147), na),
                    topLeft = Offset(0f, cy),
                    size = Size(w, (h - cy).coerceAtLeast(0f))
                )
                drawLine(
                    color = tc.copy(alpha = 0.40f),
                    start = Offset(0f, cy),
                    end = Offset(w, cy),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // Subtle top-right pill to open/close interactive 24h controls
            val pillBg = if (na > 0.5f) Color(0x52141B3A) else Color(0x99FFFDF9)
            val pillBorder = if (na > 0.5f) Color(0x40FFFFFF) else Color(0x458A6A4F)
            val pillFg = if (na > 0.5f) Color(0xFFF4EFE6) else Color(0xFF2B2118)
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    controlsOpen = !controlsOpen
                },
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (controlsOpen) Icons.Outlined.Close else Icons.Outlined.Tune,
                        contentDescription = if (controlsOpen) "Kontrolleri gizle" else "Saat önizleme kontrolleri",
                        tint = pillFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (controlsOpen) "Kapat" else "Önizle",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = pillFg
                    )
                }
            }
        }

        // 2. Clock + Phase + Daily Balance + Collapsible 24h Scrubber Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = clockLabel,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.inkPrimary
                        )
                        Text(
                            text = phaseLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkMuted,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = if (mode == SkyArcMode.LIVE) {
                            "$rangeLabel • $countdownLabel"
                        } else {
                            "$rangeLabel • Önizleme ($countdownLabel)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "%$dailyPct",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "Günlük Denge",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }

            AnimatedVisibility(visible = controlsOpen) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Slider(
                        value = displayMinutes.coerceIn(0f, 1439f),
                        onValueChange = { nextMin ->
                            mode = SkyArcMode.MANUAL
                            displayMinutes = nextMin
                            scope.launch {
                                celT.snapTo(computeCelestialT(nextMin, dayStartMinutes, dayEndMinutes))
                            }
                        },
                        valueRange = 0f..1439f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.solarAmber,
                            activeTrackColor = colors.solarAmber,
                            inactiveTrackColor = colors.subtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkyControlPill(
                            label = "Şimdi",
                            selected = mode == SkyArcMode.LIVE,
                            accent = colors.solarAmber,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = SkyArcMode.LIVE
                                val now = currentMinuteOfDay().toFloat()
                                displayMinutes = now
                                val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
                                scope.launch {
                                    if (target < celT.value - 1f) celT.snapTo(target)
                                    celT.animateTo(
                                        targetValue = target,
                                        animationSpec = tween(durationMillis = 900, easing = introEasing)
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SkyControlPill(
                            label = if (mode == SkyArcMode.PLAY) "Durdur" else "Günü oynat",
                            selected = mode == SkyArcMode.PLAY,
                            accent = colors.solarAmber,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = if (mode == SkyArcMode.PLAY) SkyArcMode.MANUAL else SkyArcMode.PLAY
                            },
                            modifier = Modifier.weight(1.25f)
                        )
                        SkyControlPill(
                            label = "Açılış",
                            selected = false,
                            accent = colors.solarAmber,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                introTrigger++
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkyControlPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        color = if (selected) accent else colors.surfaceSoft,
        border = if (selected) null else BorderStroke(1.dp, colors.border)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) Color.White else colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
