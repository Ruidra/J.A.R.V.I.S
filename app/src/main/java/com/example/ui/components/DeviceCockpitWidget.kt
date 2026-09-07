package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceCockpitWidget(
    currentVolume: Int,
    onSetVolume: (Int) -> Unit,
    onOpenWifi: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenTikTok: () -> Unit,
    onOpenFacebook: () -> Unit,
    onSetAlarm: () -> Unit,
    onSetTimer: () -> Unit,
    onToggleFlashlight: () -> Unit = {},
    onOpenBluetooth: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onOpenWhatsApp: () -> Unit = {},
    isFlashlightOn: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisSurfaceVariant)
            .border(1.dp, JarvisBorder, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        // Section Title
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HARDWARE & APP CONTROLS",
                color = JarvisCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "ONLINE",
                color = JarvisTeal,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Volume Controller Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF070E1A))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (currentVolume == 0) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Volume",
                        tint = JarvisCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AUDIO MASTER",
                        color = JarvisTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "$currentVolume%",
                    color = JarvisCyanBright,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Slider(
                value = currentVolume.toFloat(),
                onValueChange = { onSetVolume(it.toInt()) },
                valueRange = 0f..100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("volume_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = JarvisCyan,
                    activeTrackColor = JarvisCyan,
                    inactiveTrackColor = Color(0xFF1B3252)
                )
            )

            // Volume presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val presets = listOf(0 to "MUTE", 30 to "30%", 75 to "75%", 100 to "MAX")
                presets.forEach { (pct, label) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (currentVolume == pct) JarvisCyan else Color(0xFF0F1E36))
                            .clickable { onSetVolume(pct) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (currentVolume == pct) Color(0xFF040812) else JarvisTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // System Settings & File Access Action Buttons
        Text(
            text = "SYSTEM CONTROLS",
            color = Color(0xFF6B8AB2),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlActionButton(
                icon = Icons.Default.Wifi,
                label = "Wi-Fi",
                onClick = onOpenWifi,
                testTag = "btn_wifi"
            )
            ControlActionButton(
                icon = Icons.Default.Bluetooth,
                label = "Bluetooth",
                onClick = onOpenBluetooth,
                testTag = "btn_bluetooth"
            )
            ControlActionButton(
                icon = Icons.Default.FlashOn,
                label = if (isFlashlightOn) "Torch: ON" else "Torch",
                onClick = onToggleFlashlight,
                testTag = "btn_flashlight",
                isActive = isFlashlightOn
            )
            ControlActionButton(
                icon = Icons.Default.Security,
                label = "Permissions",
                onClick = onOpenPermissions,
                testTag = "btn_permissions"
            )
            ControlActionButton(
                icon = Icons.Default.Folder,
                label = "Files",
                onClick = onOpenStorage,
                testTag = "btn_storage"
            )
            ControlActionButton(
                icon = Icons.Default.CameraAlt,
                label = "Camera",
                onClick = onOpenCamera,
                testTag = "btn_camera"
            )
            ControlActionButton(
                icon = Icons.Default.Calculate,
                label = "Calculator",
                onClick = onOpenCalculator,
                testTag = "btn_calculator"
            )
            ControlActionButton(
                icon = Icons.Default.Alarm,
                label = "Alarm",
                onClick = onSetAlarm,
                testTag = "btn_alarm"
            )
            ControlActionButton(
                icon = Icons.Default.Timer,
                label = "Timer",
                onClick = onSetTimer,
                testTag = "btn_timer"
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Media & Social Launch Matrix
        Text(
            text = "MEDIA & SOCIAL PROTOCOLS",
            color = Color(0xFF6B8AB2),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaAppButton(label = "YouTube", color = Color(0xFFFF334B), onClick = onOpenYouTube, modifier = Modifier.weight(1f, fill = false))
            MediaAppButton(label = "Instagram", color = Color(0xFFE1306C), onClick = onOpenInstagram, modifier = Modifier.weight(1f, fill = false))
            MediaAppButton(label = "TikTok", color = Color(0xFF00F2FE), onClick = onOpenTikTok, modifier = Modifier.weight(1f, fill = false))
            MediaAppButton(label = "Facebook", color = Color(0xFF1877F2), onClick = onOpenFacebook, modifier = Modifier.weight(1f, fill = false))
            MediaAppButton(label = "WhatsApp", color = Color(0xFF25D366), onClick = onOpenWhatsApp, modifier = Modifier.weight(1f, fill = false))
        }
    }
}

@Composable
private fun ControlActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    isActive: Boolean = false
) {
    val bg = if (isActive) Color(0xFF004D40) else Color(0xFF0B172E)
    val borderCol = if (isActive) JarvisTeal else JarvisBorder
    val iconTint = if (isActive) JarvisCyanBright else JarvisCyan

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (isActive) JarvisCyanBright else JarvisTextPrimary,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MediaAppButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF081224))
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}
