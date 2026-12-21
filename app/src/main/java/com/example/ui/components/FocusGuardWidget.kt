package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.BlockableAppInfo
import com.example.domain.FocusGuardState
import com.example.domain.FocusProfile
import com.example.ui.theme.JarvisBackground
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisRedAlert
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun FocusGuardWidget(
    focusState: FocusGuardState,
    blockableApps: List<BlockableAppInfo>,
    isAccessibilityConnected: Boolean,
    onSelectProfile: (FocusProfile) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleStrictMode: (Boolean) -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onToggleBlockedApp: (String) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppPicker by remember { mutableStateOf(false) }

    val accentColor = if (focusState.isActive) JarvisTeal else Color(0xFF38BDF8)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(JarvisSurfaceVariant)
            .border(
                1.5.dp,
                Brush.horizontalGradient(listOf(accentColor, Color(0xFF818CF8))),
                RoundedCornerShape(20.dp)
            )
            .padding(14.dp)
            .testTag("focus_guard_widget"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Stats Badge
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
                        .background(accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (focusState.isActive) "🛡️ FOCUS GUARD ACTIVE" else "FOCUS GUARD PRO",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "${focusState.focusMinutesToday}m focused • ${focusState.blockedAttemptsToday} distractions blocked",
                        color = JarvisTextSecondary,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Surface(
                color = accentColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "${focusState.blockedPackages.size} APPS",
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Active Countdown Banner OR Profile/Duration Setup
        if (focusState.isActive) {
            val totalSecs = (focusState.durationMinutes * 60L).coerceAtLeast(1L)
            val progress = (focusState.remainingSeconds.toFloat() / totalSecs.toFloat()).coerceIn(0f, 1f)
            val mins = focusState.remainingSeconds / 60
            val secs = focusState.remainingSeconds % 60

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisSurfaceElevated)
                    .border(1.dp, JarvisTeal.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${focusState.profile.title} (${focusState.profile.titleBn})",
                            color = JarvisTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (focusState.strictMode) "🔒 Strict Mode Locked" else "Distraction Shield Engaged",
                            color = JarvisTeal,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        color = JarvisTeal,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = JarvisTeal,
                    trackColor = JarvisBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Button(
                    onClick = onStopFocus,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (focusState.strictMode) JarvisSurfaceVariant else JarvisRedAlert
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("stop_focus_button")
                ) {
                    Icon(
                        imageVector = if (focusState.strictMode) Icons.Default.Lock else Icons.Default.Stop,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (focusState.strictMode) "STRICT MODE LOCKED" else "END FOCUS SESSION",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        } else {
            // Focus Profile Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusProfile.values().forEach { profile ->
                    val selected = profile == focusState.profile
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accentColor.copy(alpha = 0.2f) else JarvisSurfaceElevated)
                            .border(
                                1.dp,
                                if (selected) accentColor else JarvisBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectProfile(profile) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("focus_profile_${profile.id.lowercase()}")
                    ) {
                        Text(
                            text = profile.title,
                            color = if (selected) accentColor else JarvisTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = profile.titleBn,
                            color = JarvisTextSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                }
            }

            // Duration Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15, 25, 45, 60, 90).forEach { mins ->
                    val selected = focusState.durationMinutes == mins
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) accentColor else JarvisSurfaceElevated)
                            .border(1.dp, if (selected) accentColor else JarvisBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectDuration(mins) }
                            .testTag("focus_duration_$mins"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            color = if (selected) Color.Black else JarvisTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Strict Mode Switch + Blocked Apps Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "STRICT LOCK MODE",
                            color = JarvisTextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Prevent stopping timer early",
                            color = JarvisTextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }
                Switch(
                    checked = focusState.strictMode,
                    onCheckedChange = onToggleStrictMode,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = JarvisGold)
                )
            }

            if (!isAccessibilityConnected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(JarvisGold.copy(alpha = 0.12f))
                        .border(1.dp, JarvisGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable { onOpenAccessibilitySettings() }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tap to enable Accessibility so Focus Guard auto-blocks distracting apps!",
                        color = JarvisGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAppPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("manage_blocked_apps_button")
                ) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BLOCK APPS",
                        color = JarvisCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Button(
                    onClick = onStartFocus,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisTeal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("start_focus_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "START FOCUS",
                        color = Color.Black,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        BlockedAppsPickerDialog(
            apps = blockableApps,
            onToggleApp = onToggleBlockedApp,
            onDismiss = { showAppPicker = false }
        )
    }
}

@Composable
private fun BlockedAppsPickerDialog(
    apps: List<BlockableAppInfo>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        if (query.isBlank()) apps else apps.filter {
            it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, JarvisTeal, RoundedCornerShape(22.dp)),
            color = JarvisBackground
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DISTRACTION SHIELD APPS",
                        color = JarvisTeal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = JarvisTextSecondary)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter installed apps...", color = JarvisTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(JarvisSurfaceVariant)
                                .clickable { onToggleApp(app.packageName) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = JarvisTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, color = JarvisTextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                            }
                            Checkbox(
                                checked = app.isBlocked,
                                onCheckedChange = { onToggleApp(app.packageName) },
                                colors = CheckboxDefaults.colors(checkedColor = JarvisTeal)
                            )
                        }
                    }
                }
            }
        }
    }
}
