package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGodBorder
import com.example.ui.theme.JarvisGodCrimson
import com.example.ui.theme.JarvisGodGold
import com.example.ui.theme.JarvisGodGoldBright
import com.example.ui.theme.JarvisGodSurface
import com.example.ui.theme.JarvisGodSurfaceVariant
import com.example.ui.theme.JarvisRedAlert
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun GodModeBanner(
    isGodMode: Boolean,
    onToggleGodMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "god_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha_pulse"
    )

    val backgroundBrush = if (isGodMode) {
        Brush.horizontalGradient(
            listOf(
                JarvisGodSurface,
                JarvisGodSurfaceVariant,
                JarvisGodSurface
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                JarvisSurfaceVariant,
                JarvisSurfaceVariant
            )
        )
    }

    val borderColor = if (isGodMode) JarvisGodGold.copy(alpha = pulseAlpha) else JarvisBorder

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundBrush)
            .border(if (isGodMode) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag("god_mode_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isGodMode) JarvisGodCrimson.copy(alpha = 0.25f)
                                else JarvisCyan.copy(alpha = 0.15f)
                            )
                            .border(
                                1.dp,
                                if (isGodMode) JarvisGodGold else JarvisCyan,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (isGodMode) JarvisGodGold else JarvisCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isGodMode) "⚡ GOD PROTOCOL: ENGAGED" else "✦ GOD MODE (MARK 85)",
                                color = if (isGodMode) JarvisGodGold else JarvisTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = if (isGodMode) "100% Autonomous • Unrestricted Throughput" else "Tap switch to unlock supreme override limits",
                            color = if (isGodMode) JarvisGodGoldBright.copy(alpha = 0.85f) else JarvisTextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Switch(
                    checked = isGodMode,
                    onCheckedChange = onToggleGodMode,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = JarvisGodGold,
                        checkedTrackColor = JarvisGodCrimson,
                        uncheckedThumbColor = JarvisTextSecondary,
                        uncheckedTrackColor = JarvisSurfaceVariant
                    ),
                    modifier = Modifier.testTag("god_mode_switch")
                )
            }

            AnimatedVisibility(visible = isGodMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GodTelemetryMetric("CPU BURST", "4.4 GHz (MAX)")
                        GodTelemetryMetric("SAFETY LIMITERS", "BYPASSED")
                        GodTelemetryMetric("NEURAL LATENCY", "< 12 ms")
                    }
                }
            }
        }
    }
}

@Composable
private fun GodTelemetryMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = JarvisGodGold.copy(alpha = 0.7f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            color = JarvisGodGoldBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
