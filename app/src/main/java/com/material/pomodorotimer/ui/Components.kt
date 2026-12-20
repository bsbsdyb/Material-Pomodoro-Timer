package com.material.pomodorotimer.ui

import android.animation.ValueAnimator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material.pomodorotimer.theme.M3Motion
import com.material.pomodorotimer.timer.FocusMode
import com.material.pomodorotimer.timer.TimerStatus
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The focus ring is a small motion system of its own, following the Material 3 physics model:
 * - progress arc and color/alpha use critically damped "effects" springs (no overshoot)
 * - the orbiting comet uses continuous spatial rotation; the ring scales with a spatial spring
 * - when paused the orbit fades and freezes, the arc shifts to tertiary and dims
 * - when completed the ring gives one expressive spring pulse
 * - reduced-motion settings disable the orbit, halo, pulse and springs
 */
@Composable
fun DynamicTimerRing(
    progress: Float,
    status: TimerStatus,
    modifier: Modifier = Modifier,
    progressAnimation: AnimationSpec<Float> = M3Motion.effectsDefault,
    ringSize: Dp = 224.dp,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val running = status == TimerStatus.RUNNING
    val paused = status == TimerStatus.PAUSED
    val completed = status == TimerStatus.COMPLETED
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }

    val progressAnim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (animationsEnabled) progressAnimation else snap(),
        label = "ringProgress"
    )
    val orbitAlpha by animateFloatAsState(
        targetValue = if (running && animationsEnabled) 1f else 0f,
        animationSpec = if (animationsEnabled) M3Motion.alphaDefault else snap(),
        label = "orbitAlpha"
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (paused) 0.84f else 1f,
        animationSpec = if (animationsEnabled) M3Motion.alphaDefault else snap(),
        label = "ringAlpha"
    )
    val arcColor by animateColorAsState(
        targetValue = if (paused) colors.tertiary else colors.primary,
        animationSpec = if (animationsEnabled) M3Motion.colorDefault else snap(),
        label = "arcColor"
    )
    val ringScale by animateFloatAsState(
        targetValue = when {
            paused -> 0.975f
            status == TimerStatus.IDLE -> 0.985f
            else -> 1f
        },
        animationSpec = if (animationsEnabled) M3Motion.expressiveSpatial else snap(),
        label = "ringScale"
    )

    val pulse = remember { Animatable(1f) }
    LaunchedEffect(status, animationsEnabled) {
        if (!animationsEnabled) {
            pulse.snapTo(1f)
            return@LaunchedEffect
        }
        if (status == TimerStatus.COMPLETED) {
            pulse.snapTo(1.055f)
            pulse.animateTo(1f, M3Motion.expressiveBounce)
        } else {
            pulse.snapTo(1f)
        }
    }

    val orbitPhase = remember { mutableFloatStateOf(0f) }
    val breathPhase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running, animationsEnabled) {
        if (!running || !animationsEnabled) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                orbitPhase.floatValue = (orbitPhase.floatValue + dt * 46f) % 360f
                breathPhase.floatValue = (breathPhase.floatValue + dt * 1.7f) % (2f * PI.toFloat())
            }
        }
    }

    val trackColor = colors.surfaceContainerHighest
    val orbitColor = colors.tertiary
    val surfaceColor = colors.surface

    Box(
        modifier = modifier
            .size(ringSize)
            .graphicsLayer {
                scaleX = ringScale * pulse.value
                scaleY = ringScale * pulse.value
                alpha = ringAlpha
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val stroke = 10.dp.toPx()
            val mainRadius = size.width / 2f - 22.dp.toPx()
            val orbitRadius = mainRadius + 15.dp.toPx()
            val oa = orbitAlpha
            val ac = arcColor

            if (oa > 0.01f) {
                val breathe = 0.5f + 0.5f * sin(breathPhase.floatValue)
                val haloR = mainRadius + 18.dp.toPx() + 4.dp.toPx() * breathe
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ac.copy(alpha = 0.13f * oa * (0.65f + 0.35f * breathe)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = haloR
                    ),
                    radius = haloR,
                    center = center
                )
            }

            drawCircle(color = trackColor, radius = mainRadius, center = center, style = Stroke(width = stroke))

            val sweep = 360f * progressAnim
            if (sweep > 0.4f) {
                drawArc(
                    color = ac,
                    startAngle = -90f,
                    sweepAngle = sweep.coerceIn(0f, 360f),
                    useCenter = false,
                    topLeft = Offset(center.x - mainRadius, center.y - mainRadius),
                    size = Size(mainRadius * 2f, mainRadius * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            if (sweep > 1.5f && sweep < 359.5f) {
                val angle = Math.toRadians((-90f + sweep).toDouble())
                val head = Offset(
                    center.x + mainRadius * cos(angle).toFloat(),
                    center.y + mainRadius * sin(angle).toFloat()
                )
                drawCircle(color = surfaceColor, radius = 7.5.dp.toPx(), center = head)
                drawCircle(color = ac, radius = 5.dp.toPx(), center = head)
            }

            if (oa > 0.01f) {
                val base = orbitPhase.floatValue - 90f
                val orbitStroke = 4.5.dp.toPx()
                drawArc(
                    color = orbitColor.copy(alpha = 0.32f * oa),
                    startAngle = base - 38f,
                    sweepAngle = 26f,
                    useCenter = false,
                    topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                    size = Size(orbitRadius * 2f, orbitRadius * 2f),
                    style = Stroke(width = orbitStroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = orbitColor.copy(alpha = 0.95f * oa),
                    startAngle = base,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                    size = Size(orbitRadius * 2f, orbitRadius * 2f),
                    style = Stroke(width = orbitStroke, cap = StrokeCap.Round)
                )
                val headAngle = Math.toRadians((base + 52f).toDouble())
                val head = Offset(
                    center.x + orbitRadius * cos(headAngle).toFloat(),
                    center.y + orbitRadius * sin(headAngle).toFloat()
                )
                drawCircle(color = surfaceColor, radius = 4.5.dp.toPx(), center = head)
                drawCircle(color = orbitColor.copy(alpha = oa), radius = 3.dp.toPx(), center = head)
            }
        }
        content()
    }
}

@Composable
fun ModeSegmentedControl(
    selected: FocusMode,
    enabled: Boolean,
    onSelect: (FocusMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceContainerHigh)
            .selectableGroup()
            .padding(2.dp)
    ) {
        FocusMode.entries.forEach { mode ->
            val isSelected = mode == selected
            val itemEnabled = if (isSelected) true else enabled
            val container by animateColorAsState(
                targetValue = if (isSelected) colors.secondaryContainer else Color.Transparent,
                animationSpec = M3Motion.colorDefault,
                label = "segmentContainer"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                animationSpec = M3Motion.colorDefault,
                label = "segmentContent"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .alpha(if (itemEnabled) 1f else 0.38f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(container)
                    .selectable(
                        selected = isSelected,
                        enabled = itemEnabled,
                        role = Role.RadioButton,
                        onClick = { if (!isSelected) onSelect(mode) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 8.dp),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.2.sp
    )
}
