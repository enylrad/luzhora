package es.enylrad.luzhora.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.tariff.TariffPeriod

/**
 * Original animated radial energy orb reflecting the active [TariffPeriod].
 * Calm pulse for [TariffPeriod.LOW], steady for [TariffPeriod.MEDIUM], faster for [TariffPeriod.HIGH].
 */
@Composable
fun TariffOrb(
    period: TariffPeriod,
    modifier: Modifier = Modifier,
    size: Dp = DefaultOrbSize,
) {
    val targetColor = period.accentColor()
    val accent by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = COLOR_TRANSITION_MS),
        label = "tariffOrbColor",
    )

    val pulseDurationMs = when (period) {
        TariffPeriod.LOW -> LOW_PULSE_MS
        TariffPeriod.MEDIUM -> MEDIUM_PULSE_MS
        TariffPeriod.HIGH -> HIGH_PULSE_MS
    }

    val transition = rememberInfiniteTransition(label = "tariffOrbPulse")
    val wave1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave1",
    )
    val wave2 = (wave1 + WAVE_PHASE_OFFSET) % 1f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val maxRadius = this.size.minDimension / 2f
            val coreRadius = maxRadius * CORE_RADIUS_RATIO

            // Expanding energy waves
            listOf(wave1, wave2).forEach { progress ->
                val radius = coreRadius + (maxRadius - coreRadius) * progress
                val alpha = (1f - progress) * WAVE_MAX_ALPHA
                drawCircle(
                    color = accent.copy(alpha = alpha),
                    radius = radius,
                    style = Stroke(width = WAVE_STROKE_PX),
                )
            }

            // Soft outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = GLOW_INNER_ALPHA),
                        accent.copy(alpha = 0f),
                    ),
                    radius = maxRadius * GLOW_RADIUS_RATIO,
                ),
                radius = maxRadius * GLOW_RADIUS_RATIO,
            )

            // Solid glowing energy core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = CORE_HIGHLIGHT_ALPHA),
                        accent,
                    ),
                    radius = coreRadius,
                ),
                radius = coreRadius,
            )
        }

        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * ICON_SIZE_RATIO),
        )
    }
}

@PreviewLightDark
@Composable
private fun TariffOrbLowPreview() {
    LuzhoraTheme {
        TariffOrb(period = TariffPeriod.LOW)
    }
}

@PreviewLightDark
@Composable
private fun TariffOrbHighPreview() {
    LuzhoraTheme {
        TariffOrb(period = TariffPeriod.HIGH)
    }
}

private val DefaultOrbSize = 132.dp
private const val COLOR_TRANSITION_MS = 500
private const val LOW_PULSE_MS = 2800
private const val MEDIUM_PULSE_MS = 2000
private const val HIGH_PULSE_MS = 1300
private const val WAVE_PHASE_OFFSET = 0.5f
private const val WAVE_MAX_ALPHA = 0.45f
private const val WAVE_STROKE_PX = 4f
private const val CORE_RADIUS_RATIO = 0.52f
private const val GLOW_RADIUS_RATIO = 0.85f
private const val GLOW_INNER_ALPHA = 0.30f
private const val CORE_HIGHLIGHT_ALPHA = 0.80f
private const val ICON_SIZE_RATIO = 0.36f
