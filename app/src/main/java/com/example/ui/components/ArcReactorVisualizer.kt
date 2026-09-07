package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisRedAlert
import com.example.ui.theme.JarvisTeal
import kotlin.math.cos
import kotlin.math.sin

enum class JarvisState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

@Composable
fun ArcReactorVisualizer(
    state: JarvisState,
    speechVolume: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "arc_reactor_anim")

    // Outer slow rotation
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == JarvisState.PROCESSING) 3000 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )

    // Inner reverse rotation
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == JarvisState.PROCESSING) 2000 else 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_angle"
    )

    // Pulsing core scale
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == JarvisState.LISTENING) 600 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val primaryColor = when (state) {
        JarvisState.LISTENING -> JarvisGold
        JarvisState.PROCESSING -> JarvisCyanBright
        JarvisState.SPEAKING -> JarvisTeal
        JarvisState.IDLE -> JarvisCyan
    }

    Box(
        modifier = modifier
            .size(230.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .testTag("arc_reactor_touch_target"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = (size.minDimension / 2f) * 0.95f

            // Dynamic amplitude effect
            val dynamicRadius = maxRadius * (1f + speechVolume * 0.15f)

            // Outer glow background
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
                    center = center,
                    radius = maxRadius * 1.15f
                ),
                radius = maxRadius * 1.15f,
                center = center
            )

            // Outer dashed ring
            rotate(outerAngle, pivot = center) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.4f),
                    radius = maxRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // 12 Outer perimeter ticks
                val tickCount = 12
                for (i in 0 until tickCount) {
                    val rad = Math.toRadians((i * (360f / tickCount)).toDouble())
                    val startR = maxRadius - 10.dp.toPx()
                    val endR = maxRadius + 3.dp.toPx()
                    val startX = center.x + (startR * cos(rad)).toFloat()
                    val startY = center.y + (startR * sin(rad)).toFloat()
                    val endX = center.x + (endR * cos(rad)).toFloat()
                    val endY = center.y + (endR * sin(rad)).toFloat()

                    drawLine(
                        color = if (i % 3 == 0) primaryColor else primaryColor.copy(alpha = 0.35f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (i % 3 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Middle segmented arcs (reverse rotation)
            rotate(innerAngle, pivot = center) {
                val midRadius = maxRadius * 0.76f
                // 3 segments of 80 degrees with gaps
                for (arcIndex in 0 until 3) {
                    val startAngle = arcIndex * 120f + 10f
                    drawArc(
                        color = primaryColor.copy(alpha = 0.7f),
                        startAngle = startAngle,
                        sweepAngle = 75f,
                        useCenter = false,
                        topLeft = Offset(center.x - midRadius, center.y - midRadius),
                        size = androidx.compose.ui.geometry.Size(midRadius * 2, midRadius * 2),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Inner Core Ring
            val coreRadius = maxRadius * 0.48f * pulseScale
            drawCircle(
                color = primaryColor.copy(alpha = 0.85f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            // Core Solid Radial Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.9f),
                        primaryColor,
                        primaryColor.copy(alpha = 0.2f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = coreRadius
                ),
                radius = coreRadius,
                center = center
            )
        }

        // Center Icon & Label
        Box(contentAlignment = Alignment.Center) {
            when (state) {
                JarvisState.LISTENING -> {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Listening",
                        tint = Color(0xFF070E1A),
                        modifier = Modifier.size(34.dp)
                    )
                }
                JarvisState.SPEAKING -> {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Speaking",
                        tint = Color(0xFF070E1A),
                        modifier = Modifier.size(34.dp)
                    )
                }
                JarvisState.PROCESSING -> {
                    Text(
                        text = "AI",
                        color = Color(0xFF070E1A),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
                JarvisState.IDLE -> {
                    Text(
                        text = "J.A.R.V.I.S",
                        color = Color(0xFF05101F),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}
