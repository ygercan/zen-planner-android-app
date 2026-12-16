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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import android.content.Context
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ZenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

fun formatMinutesAsClock(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val h = norm / 60
    val m = norm % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun currentMinuteOfDay(): Int {
    val cal = Calendar.getInstance(TimeZone.getDefault())
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

@Composable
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
    return stringResource(
        when {
            norm in dawnThreshold until 720 -> R.string.greeting_morning
            norm in 720 until eveningThreshold -> R.string.greeting_day
            norm in eveningThreshold until 1350 -> R.string.greeting_evening
            else -> R.string.greeting_night
        }
    )
}

private data class AtmosphericSkyStop(
    val t: Float,
    val top: Color,
    val mid: Color,
    val horizon: Color
)

private val SKY_STOPS = listOf(
    AtmosphericSkyStop(0.00f, Color(0xFF232847), Color(0xFF965D78), Color(0xFFF5A876)),
    AtmosphericSkyStop(0.20f, Color(0xFF2A5687), Color(0xFF679FD1), Color(0xFFF7CF9C)),
    AtmosphericSkyStop(0.50f, Color(0xFF1D5FA8), Color(0xFF4D9EDE), Color(0xFFB3DAF7)),
    AtmosphericSkyStop(0.80f, Color(0xFF2A4575), Color(0xFF875C82), Color(0xFFF29566)),
    AtmosphericSkyStop(1.00f, Color(0xFF1A1D3D), Color(0xFF733862), Color(0xFFEB7257)),
    AtmosphericSkyStop(1.18f, Color(0xFF0B1026), Color(0xFF141D42), Color(0xFF232854)),
    AtmosphericSkyStop(1.82f, Color(0xFF080C1F), Color(0xFF101738), Color(0xFF1B2147)),
    AtmosphericSkyStop(2.00f, Color(0xFF232847), Color(0xFF965D78), Color(0xFFF5A876))
)

private data class SkyStar(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val cycles: Float
)

private val NIGHT_STARS: List<SkyStar> = run {
    var s = 19
    fun nextFloat(): Float {
        s += 0x6D2B79F5
        var r = (s xor (s ushr 15)) * (1 or s)
        r = (r + (r xor (r ushr 7)) * (61 or r)) xor r
        val unsigned = (r xor (r ushr 14)).toLong() and 0xFFFFFFFFL
        return unsigned.toFloat() / 4294967296f
    }
    List(42) { idx ->
        SkyStar(
            xFrac = nextFloat(),
            yFrac = 0.14f + nextFloat() * 0.62f,
            radiusDp = 0.7f + nextFloat() * 1.4f,
            phase = nextFloat() * (2f * PI.toFloat()),
            cycles = (1 + (idx % 3)).toFloat()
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

private fun minutesFromCelestialT(
    t: Float,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): Float {
    val safeStart = dayStartMinutes.coerceIn(240, 660).toFloat()
    val safeEnd = dayEndMinutes.coerceIn(safeStart.toInt() + 240, 1380).toFloat()
    val dayLen = (safeEnd - safeStart).coerceAtLeast(1f)
    val nightLen = (1440f - dayLen).coerceAtLeast(1f)
    val normT = ((t % 2f) + 2f) % 2f
    return if (normT < 1f) {
        safeStart + normT * dayLen
    } else {
        (safeEnd + (normT - 1f) * nightLen) % 1440f
    }
}

private fun skyColorsAt(t: Float): Triple<Color, Color, Color> {
    val c = t.coerceIn(0f, 2f)
    for (i in 0 until SKY_STOPS.lastIndex) {
        val s0 = SKY_STOPS[i]
        val s1 = SKY_STOPS[i + 1]
        if (c <= s1.t) {
            val span = (s1.t - s0.t).coerceAtLeast(0.0001f)
            val f = ((c - s0.t) / span).coerceIn(0f, 1f)
            return Triple(
                lerp(s0.top, s1.top, f),
                lerp(s0.mid, s1.mid, f),
                lerp(s0.horizon, s1.horizon, f)
            )
        }
    }
    val last = SKY_STOPS.last()
    return Triple(last.top, last.mid, last.horizon)
}

private fun nightFactor(t: Float): Float = when {
    t < 0.95f -> 0f
    t < 1.18f -> (t - 0.95f) / 0.23f
    t < 1.82f -> 1f
    t < 2.00f -> (2.00f - t) / 0.18f
    else -> 0f
}.coerceIn(0f, 1f)

private fun phaseMetaForMinute(
    context: Context,
    minuteOfDay: Float,
    dayStartMinutes: Int,
    dayEndMinutes: Int
): Triple<Boolean, String, String> {
    val safeStart = dayStartMinutes.coerceIn(240, 660)
    val safeEnd = dayEndMinutes.coerceIn(safeStart + 240, 1380)
    val m = ((minuteOfDay % 1440f) + 1440f) % 1440f
    return if (m >= safeStart && m < safeEnd) {
        when {
            m < safeStart + 90 -> Triple(
                true,
                context.getString(R.string.arc_phase_dawn),
                context.getString(R.string.arc_phase_dawn_sub)
            )
            m > safeEnd - 90 -> Triple(
                true,
                context.getString(R.string.arc_phase_sunset),
                context.getString(R.string.arc_phase_sunset_sub)
            )
            else -> Triple(
                true,
                context.getString(R.string.arc_phase_day),
                context.getString(R.string.arc_phase_day_sub)
            )
        }
    } else {
        Triple(
            false,
            context.getString(R.string.arc_phase_night),
            context.getString(R.string.arc_phase_night_sub)
        )
    }
}

private fun arcPoint(cx: Float, cy: Float, r: Float, u: Float): Offset {
    val angle = PI * (1.0 - u.toDouble())
    return Offset(
        x = cx + r * cos(angle).toFloat(),
        y = cy - r * sin(angle).toFloat()
    )
}

private fun bodyProgress(f: Float): Float = -0.05f + 1.10f * f

@Composable
fun DayArcHeroSection(
    dailyPct: Int,
    dayStartMinutes: Int,
    dayEndMinutes: Int,
    modifier: Modifier = Modifier
) {
    val colors = ZenTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isLive by remember { mutableStateOf(true) }
    var isDragging by remember { mutableStateOf(false) }
    var displayMinutes by remember { mutableFloatStateOf(currentMinuteOfDay().toFloat()) }
    val celT = remember { Animatable(0f) }
    val introEasing = remember { CubicBezierEasing(0.65f, 0f, 0.35f, 1f) }

    // Opening sunrise-to-now animation on launch
    LaunchedEffect(Unit) {
        val now = currentMinuteOfDay().toFloat()
        displayMinutes = now
        celT.snapTo(0f)
        val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
        celT.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = 2400, easing = introEasing)
        )
    }

    // Re-sync smoothly if sunrise/sunset settings change while live
    var skipFirstWindowSync by remember { mutableStateOf(true) }
    LaunchedEffect(dayStartMinutes, dayEndMinutes) {
        if (skipFirstWindowSync) {
            skipFirstWindowSync = false
        } else if (isLive) {
            val now = currentMinuteOfDay().toFloat()
            displayMinutes = now
            val target = computeCelestialT(now, dayStartMinutes, dayEndMinutes)
            celT.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 700, easing = introEasing)
            )
        }
    }

    // Automatic 30s live clock sync using the phone's real clock
    LaunchedEffect(isLive, dayStartMinutes, dayEndMinutes) {
        if (!isLive) return@LaunchedEffect
        while (isActive) {
            delay(30_000L)
            if (!isDragging) {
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
    }

    // Seamless periodic pulse & star twinkle animations
    val infiniteTransition = rememberInfiniteTransition(label = "embedded_sky_ambient")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "celestial_pulse_phase"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle_phase"
    )

    val t = celT.value.coerceIn(0f, 2f)
    val displayIntMinutes = floor(displayMinutes).toInt()
    val clockLabel = formatMinutesAsClock(displayIntMinutes)
    val (isDayPhase, phaseLabel, subPhaseDesc) = phaseMetaForMinute(context, displayMinutes, dayStartMinutes, dayEndMinutes)
    val rangeLabel = "${formatMinutesAsClock(dayStartMinutes)} – ${formatMinutesAsClock(dayEndMinutes)}"
    val a11yDesc = stringResource(R.string.arc_a11y_desc, phaseLabel, clockLabel, dailyPct)

    Box(modifier = modifier.fillMaxWidth()) {
        // 1. Embedded Full-Bleed Atmospheric Sky Canvas with Soft Vertical Fade Mask
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(264.dp)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .pointerInput(dayStartMinutes, dayEndMinutes) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        if (w <= 0f || h <= 0f) return@awaitEachGesture

                        val cx = w / 2f
                        val horizonY = h * 0.74f
                        val radius = minOf(w * 0.40f, horizonY * 0.74f).coerceAtLeast(24f)

                        val currT = celT.value.coerceIn(0f, 2f)
                        val isSun = currT <= 1f
                        val bodyPos = arcPoint(
                            cx,
                            horizonY,
                            radius,
                            bodyProgress(if (isSun) currT else currT - 1f)
                        )
                        val distToBody = hypot(down.position.x - bodyPos.x, down.position.y - bodyPos.y)
                        val distToArc = abs(hypot(down.position.x - cx, down.position.y - horizonY) - radius)

                        val hitBody = distToBody <= 56.dp.toPx()
                        val hitArc = distToArc <= 36.dp.toPx() && down.position.y <= horizonY + 24.dp.toPx()
                        if (!hitBody && !hitArc) return@awaitEachGesture

                        down.consume()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isDragging = true
                        isLive = false
                        var lastAngle = atan2(horizonY - down.position.y, down.position.x - cx)

                        try {
                            drag(down.id) { change ->
                                change.consume()
                                val curAngle = atan2(horizonY - change.position.y, change.position.x - cx)
                                var deltaAngle = lastAngle - curAngle
                                if (deltaAngle > PI.toFloat()) deltaAngle -= (PI * 2.0).toFloat()
                                if (deltaAngle < -PI.toFloat()) deltaAngle += (PI * 2.0).toFloat()
                                lastAngle = curAngle

                                val nextT = (((celT.value + deltaAngle / PI.toFloat()) % 2f) + 2f) % 2f
                                displayMinutes = minutesFromCelestialT(nextT, dayStartMinutes, dayEndMinutes)
                                scope.launch { celT.snapTo(nextT) }
                            }
                        } finally {
                            isDragging = false
                        }
                    }
                }
                .semantics {
                    contentDescription = a11yDesc
                }
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val cx = w / 2f
            val horizonY = h * 0.74f
            val radius = minOf(w * 0.40f, horizonY * 0.74f).coerceAtLeast(24f)
            val nightAlpha = nightFactor(t)

            // 1.1 Three-stop atmospheric sky gradient
            val (skyTop, skyMid, skyHorizon) = skyColorsAt(t)
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to skyTop,
                    0.45f to skyMid,
                    0.76f to skyHorizon,
                    1.00f to skyHorizon,
                    startY = 0f,
                    endY = h
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )

            // 1.2 Night stars
            if (nightAlpha > 0.02f) {
                val baseAngle = twinklePhase * (2f * PI.toFloat())
                NIGHT_STARS.forEach { star ->
                    val twinkle = 0.5f + 0.5f * sin(baseAngle * star.cycles + star.phase)
                    val alpha = (nightAlpha * (0.30f + 0.70f * twinkle)).coerceIn(0f, 1f)
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = star.radiusDp.dp.toPx(),
                        center = Offset(star.xFrac * w, star.yFrac * horizonY)
                    )
                }
            }

            // 1.3 Sun & Moon clipped above the horizon line
            val pulse = 1f + 0.05f * sin(pulsePhase * (2f * PI.toFloat()))
            var activePos: Offset? = null
            var activeGlow = Color(0xFFFBBF24)

            clipRect(left = 0f, top = 0f, right = w, bottom = horizonY) {
                if (t <= 1.08f) {
                    val sunPos = arcPoint(cx, horizonY, radius, bodyProgress(t))
                    val sunR = radius * 0.11f
                    val horizFactor = minOf(1f, abs(t - 0.5f) * 2f)
                    val coreColor = lerp(Color(0xFFFDE047), Color(0xFFFB7185), horizFactor.pow(1.5f))
                    val glowColor = lerp(Color(0xFFF59E0B), Color(0xFFF97316), horizFactor)

                    activePos = sunPos
                    activeGlow = glowColor

                    val haloR = (sunR * 5.2f * pulse).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to lerp(Color.White, coreColor, 0.35f).copy(alpha = 0.78f),
                            0.35f to lerp(coreColor, glowColor, 0.50f).copy(alpha = 0.32f),
                            1.00f to Color(0x00FB923C),
                            center = sunPos,
                            radius = haloR
                        ),
                        center = sunPos,
                        radius = haloR
                    )

                    drawCircle(
                        color = coreColor,
                        radius = if (isDragging) sunR * 1.12f else sunR,
                        center = sunPos
                    )

                    if (isDragging) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f),
                            radius = sunR * 1.55f,
                            center = sunPos,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }

                if (t >= 0.92f) {
                    val moonPos = arcPoint(cx, horizonY, radius, bodyProgress(t - 1f))
                    val moonR = radius * 0.095f
                    if (t > 1.0f) {
                        activePos = moonPos
                        activeGlow = Color(0xFF93C5FD)
                    }

                    val moonHaloR = (moonR * 4.2f * pulse).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.00f to Color(0xFFE0F2FE).copy(alpha = 0.55f),
                            0.45f to Color(0xFF93C5FD).copy(alpha = 0.16f),
                            1.00f to Color(0x0093C5FD),
                            center = moonPos,
                            radius = moonHaloR
                        ),
                        center = moonPos,
                        radius = moonHaloR
                    )

                    val fullMoonPath = Path().apply {
                        addOval(
                            Rect(
                                moonPos.x - moonR,
                                moonPos.y - moonR,
                                moonPos.x + moonR,
                                moonPos.y + moonR
                            )
                        )
                    }
                    val cutCx = moonPos.x + moonR * 0.48f
                    val cutCy = moonPos.y - moonR * 0.18f
                    val cutR = moonR * 0.84f
                    val cutPath = Path().apply {
                        addOval(Rect(cutCx - cutR, cutCy - cutR, cutCx + cutR, cutCy + cutR))
                    }
                    val crescent = Path.combine(PathOperation.Difference, fullMoonPath, cutPath)
                    drawPath(path = crescent, color = Color(0xFFF8FAFC))

                    if (isDragging && t > 1f) {
                        drawCircle(
                            color = Color(0xFFDBEAFE).copy(alpha = 0.45f),
                            radius = moonR * 1.55f,
                            center = moonPos,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
            }

            // 1.4 Delicate trajectory arc
            val arcTopLeft = Offset(cx - radius, horizonY - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = Color.White.copy(alpha = 0.22f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 7.dp.toPx()),
                        0f
                    )
                )
            )

            val trackProgress = (if (t <= 1f) t else t - 1f).coerceIn(0f, 1f)
            if (trackProgress > 0.005f) {
                // Soft glow under-stroke
                drawArc(
                    color = activeGlow.copy(alpha = 0.26f),
                    startAngle = 180f,
                    sweepAngle = 180f * trackProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (t <= 1f) {
                        Color(0xFFFFF3C4).copy(alpha = 0.88f)
                    } else {
                        Color(0xFFDBEAFE).copy(alpha = 0.85f)
                    },
                    startAngle = 180f,
                    sweepAngle = 180f * trackProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 2.25.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // 1.5 Thin edge-fading horizon line
            drawLine(
                brush = Brush.horizontalGradient(
                    0.00f to Color.Transparent,
                    0.20f to Color.White.copy(alpha = 0.28f),
                    0.50f to Color.White.copy(alpha = 0.48f),
                    0.80f to Color.White.copy(alpha = 0.28f),
                    1.00f to Color.Transparent,
                    startX = 0f,
                    endX = w
                ),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 1.dp.toPx()
            )

            // 1.6 Subtle glow reflection below the horizon directly beneath active Sun/Moon
            val bodyPos = activePos
            if (bodyPos != null && bodyPos.y <= horizonY + 8.dp.toPx()) {
                val reflCenter = Offset(bodyPos.x, horizonY + 14.dp.toPx())
                val reflR = (radius * 0.55f).coerceAtLeast(1f)
                clipRect(left = 0f, top = horizonY, right = w, bottom = h) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                lerp(activeGlow, Color.White, 0.35f).copy(alpha = 0.32f),
                                Color.Transparent
                            ),
                            center = reflCenter,
                            radius = reflR
                        ),
                        center = reflCenter,
                        radius = reflR
                    )
                }
            }

            // 1.7 Vertical alpha melt mask (top & bottom dissolve cleanly into app background)
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.10f to Color.Black.copy(alpha = 0.55f),
                    0.22f to Color.Black,
                    0.68f to Color.Black,
                    0.84f to Color.Black.copy(alpha = 0.38f),
                    0.98f to Color.Transparent,
                    startY = 0f,
                    endY = h
                ),
                topLeft = Offset.Zero,
                size = Size(w, h),
                blendMode = BlendMode.DstIn
            )
        }

        // 2. Floating Overlapping Clock, Phase & Daylight Window Summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 202.dp, start = 18.dp, end = 18.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isDayPhase) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                        contentDescription = null,
                        tint = if (isDayPhase) colors.solarAmber else colors.lunarIndigo,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$phaseLabel • $subPhaseDesc",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = clockLabel,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 36.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.inkPrimary
                    )

                    AnimatedVisibility(visible = !isLive) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isLive = true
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
                            shape = CircleShape,
                            color = colors.pastelAmber,
                            border = BorderStroke(1.dp, colors.solarAmber.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = stringResource(R.string.arc_back_to_live),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.solarAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.arc_daylight),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.inkPrimary
                )
                Surface(
                    shape = CircleShape,
                    color = if (isDayPhase) colors.pastelSage else colors.lunarIndigo.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = stringResource(R.string.arc_balance_pct, dailyPct),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDayPhase) colors.accentWork else colors.lunarIndigo,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
