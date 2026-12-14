package com.efenlbnt.fitnesslog.ui.records

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val PARTICLE_COUNT = 48
private const val DURATION_MS = 2_500

/** Latest start of a particle's fall, as a fraction of the whole animation. */
private const val MAX_DELAY = 0.35f

/** Shortest fall as a fraction of the whole animation; [MAX_DELAY] + longest fall is at most 1. */
private const val MIN_FALL = 0.5f
private const val FALL_RANGE = 0.15f

private const val SWAY_WAVES = 1.5f
private const val FULL_TURN_DEG = 360f
private const val MAX_SPINS = 3f

private val PARTICLE_WIDTH = 8.dp
private val PARTICLE_HEIGHT = 5.dp
private val MAX_SWAY = 16.dp

/**
 * Confetti falling once from the top to the bottom of the given area within [DURATION_MS], in the theme's accent
 * colors. Decorative: hidden from accessibility services. Only the draw phase follows the animation, so it does not
 * recompose per frame.
 */
@Composable
internal fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
    )
    val particles = remember { List(PARTICLE_COUNT) { Particle(Random) } }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = DURATION_MS, easing = LinearEasing))
    }
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        val time = progress.value
        if (time < 1f) particles.forEach { it.draw(this, time, colors) }
    }
}

/** `false` if the system animations are turned off ("Remove animations" or an animator duration scale of 0). */
@Composable
internal fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/** A confetti piece; positions are fractions of the area, times fractions of the whole animation. */
private class Particle(random: Random) {
    private val x = random.nextFloat()
    private val delay = random.nextFloat() * MAX_DELAY
    private val fall = MIN_FALL + random.nextFloat() * FALL_RANGE
    private val swayPhase = random.nextFloat() * 2 * PI.toFloat()
    private val spins = (random.nextFloat() * 2 - 1) * MAX_SPINS
    private val colorIndex = random.nextInt(Int.MAX_VALUE)

    fun draw(scope: DrawScope, time: Float, colors: List<Color>) = with(scope) {
        val fallen = (time - delay) / fall
        if (fallen <= 0f || fallen >= 1f) return@with
        val particleSize = Size(PARTICLE_WIDTH.toPx(), PARTICLE_HEIGHT.toPx())
        val sway = sin(fallen * SWAY_WAVES * 2 * PI.toFloat() + swayPhase) * MAX_SWAY.toPx()
        val center = Offset(
            x = x * size.width + sway,
            y = -particleSize.width + fallen * (size.height + 2 * particleSize.width),
        )
        rotate(degrees = spins * fallen * FULL_TURN_DEG, pivot = center) {
            drawRect(
                color = colors[colorIndex % colors.size],
                topLeft = center - Offset(particleSize.width / 2, particleSize.height / 2),
                size = particleSize,
            )
        }
    }
}
