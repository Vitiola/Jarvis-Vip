package com.jarvis.personalassistant.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.personalassistant.ui.theme.JarvisPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AssistantState(val label: String, val detail: String) {
    IDLE("Idle", "Ready when you tap the microphone."),
    LISTENING("Listening", "Capturing voice input (en-IN / hi-IN / en-US)."),
    THINKING("Thinking", "Reviewing local context and memories."),
    SPEAKING("Speaking", "Playing synthesized response. Tap to interrupt."),
    PROCESSING("Processing action", "Validating permissions and running intent."),
    ERROR("Attention needed", "Check permission state or network connection.")
}

/**
 * Battery-conscious animated AI orb communicating all six assistant states
 * using lightweight Canvas primitives and shared infinite transitions.
 */
@Composable
fun JarvisOrb(
    state: AssistantState,
    audioLevel: Float = 0f,
    size: Dp = 248.dp,
    modifier: Modifier = Modifier
) {
    val targetPrimary = when (state) {
        AssistantState.IDLE -> JarvisPalette.Sapphire
        AssistantState.LISTENING -> Color(0xFF38BDF8)
        AssistantState.THINKING -> JarvisPalette.Indigo
        AssistantState.SPEAKING -> JarvisPalette.Sapphire
        AssistantState.PROCESSING -> JarvisPalette.Amber
        AssistantState.ERROR -> JarvisPalette.Rose
    }
    val primaryColor by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 360),
        label = "orbPrimaryColor"
    )

    val transition = rememberInfiniteTransition(label = "jarvisOrbTransition")
    val breathDuration = when (state) {
        AssistantState.IDLE -> 3800
        AssistantState.LISTENING -> 1400
        AssistantState.THINKING -> 1600
        AssistantState.SPEAKING -> 900
        AssistantState.PROCESSING -> 1300
        AssistantState.ERROR -> 2200
    }
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = breathDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbPulse"
    )

    val orbitDuration = when (state) {
        AssistantState.IDLE -> 22000
        AssistantState.LISTENING -> 9000
        AssistantState.THINKING -> 4200
        AssistantState.SPEAKING -> 6400
        AssistantState.PROCESSING -> 3200
        AssistantState.ERROR -> 16000
    }
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = orbitDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbOrbit"
    )

    val clampedLevel = audioLevel.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "JARVIS orb state: ${state.label}" }
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.24f
            val reactiveBoost = when (state) {
                AssistantState.LISTENING, AssistantState.SPEAKING -> clampedLevel * 18f
                else -> 0f
            }
            val coreRadius = baseRadius + (pulse * 7f) + reactiveBoost

            // Soft ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (state == AssistantState.IDLE) 0.22f else 0.34f),
                        primaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension * 0.49f
                ),
                radius = this.size.minDimension * 0.49f,
                center = center
            )

            // Outer calibrated hairline ring
            drawCircle(
                color = primaryColor.copy(alpha = 0.22f),
                radius = this.size.minDimension * 0.43f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Rotating holographic arc ring
            rotate(degrees = orbitAngle, pivot = center) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.72f),
                    startAngle = 0f,
                    sweepAngle = if (state == AssistantState.PROCESSING) 110f else 78f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x - this.size.minDimension * 0.37f,
                        center.y - this.size.minDimension * 0.37f
                    ),
                    size = androidx.compose.ui.geometry.Size(
                        this.size.minDimension * 0.74f,
                        this.size.minDimension * 0.74f
                    ),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = JarvisPalette.Platinum.copy(alpha = 0.32f),
                    startAngle = 180f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(
                        center.x - this.size.minDimension * 0.37f,
                        center.y - this.size.minDimension * 0.37f
                    ),
                    size = androidx.compose.ui.geometry.Size(
                        this.size.minDimension * 0.74f,
                        this.size.minDimension * 0.74f
                    ),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                )
            }

            // Counter-rotating subtle energy ring
            rotate(degrees = -orbitAngle * 0.65f, pivot = center) {
                val ringRadius = this.size.minDimension * 0.32f
                drawCircle(
                    color = primaryColor.copy(alpha = 0.16f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.2f)
                )
                val nodeAngle = (PI / 4.0).toFloat()
                drawCircle(
                    color = primaryColor.copy(alpha = 0.85f),
                    radius = 4f,
                    center = Offset(
                        center.x + ringRadius * cos(nodeAngle),
                        center.y + ringRadius * sin(nodeAngle)
                    )
                )
            }

            // Central luminous sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JarvisPalette.Platinum.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.82f),
                        JarvisPalette.Cobalt.copy(alpha = 0.65f),
                        JarvisPalette.Obsidian.copy(alpha = 0.9f)
                    ),
                    center = Offset(center.x - coreRadius * 0.28f, center.y - coreRadius * 0.28f),
                    radius = coreRadius * 1.45f
                ),
                radius = coreRadius,
                center = center
            )
        }
    }
}
