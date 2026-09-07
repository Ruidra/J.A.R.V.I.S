package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ArcReactorVisualizer
import com.example.ui.components.DeviceCockpitWidget
import com.example.ui.components.FirstBootDialog
import com.example.ui.components.HabitInsightsWidget
import com.example.ui.components.HydrationWidget
import com.example.ui.components.JarvisState
import com.example.ui.components.TelemetryHeader
import com.example.ui.components.VoiceCommandBar
import com.example.ui.theme.JarvisBackground
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun JarvisScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberLazyListState()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisBackground),
        containerColor = JarvisBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            LazyColumn(
                state = scrollState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Top Telemetry Header
                item {
                    TelemetryHeader(
                        bossName = uiState.bossProfile?.bossName ?: "Unassigned",
                        bossTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                        telemetry = uiState.telemetry,
                        onOpenSettings = { viewModel.openSettingsDialog() },
                        modifier = Modifier.testTag("telemetry_header")
                    )
                }

                // 2. Arc Reactor Visualizer & State Badge
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ArcReactorVisualizer(
                            state = uiState.jarvisState,
                            speechVolume = uiState.speechVolume,
                            onClick = { viewModel.toggleListening() }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // State Label
                        val (statusText, statusColor) = when (uiState.jarvisState) {
                            JarvisState.LISTENING -> "VOICE STREAM ACTIVE - LISTENING" to JarvisGold
                            JarvisState.PROCESSING -> "NEURAL CORE PROCESSING" to JarvisCyanBright
                            JarvisState.SPEAKING -> "VOCALIZING RESPONSE" to JarvisTeal
                            JarvisState.IDLE -> "JARVIS ONLINE - TAP REACTOR TO SPEAK" to JarvisCyan
                        }

                        Text(
                            text = statusText,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("reactor_status_label")
                        )
                    }
                }

                // 3. Spoken Response / Transmission Display
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(JarvisSurfaceVariant)
                            .border(1.dp, JarvisBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = JarvisCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "JARVIS TRANSMISSION",
                                    color = JarvisCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Text(
                                text = "ENCRYPTED",
                                color = JarvisTeal,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = uiState.latestResponse,
                            color = JarvisTextPrimary,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 18.sp,
                            modifier = Modifier.testTag("latest_response_text")
                        )
                    }
                }

                // 4. Voice & Command Input Bar
                item {
                    VoiceCommandBar(
                        isListening = uiState.jarvisState == JarvisState.LISTENING,
                        onStartListening = { viewModel.startListening() },
                        onStopListening = { viewModel.stopListening() },
                        onSubmitCommand = { viewModel.processCommand(it, isVoice = false) },
                        modifier = Modifier.testTag("voice_command_bar")
                    )
                }

                // 5. Hardware Cockpit Widget (Volume, Wi-Fi, Permissions, Storage, Media)
                item {
                    DeviceCockpitWidget(
                        currentVolume = uiState.telemetry.volumePercent,
                        onSetVolume = { viewModel.setVolume(it) },
                        onOpenWifi = { viewModel.controller.openWifiSettings() },
                        onOpenPermissions = { viewModel.controller.openAppPermissions() },
                        onOpenStorage = { viewModel.controller.openLocalStorage() },
                        onOpenYouTube = { viewModel.controller.openYouTube() },
                        onOpenInstagram = { viewModel.controller.openInstagram() },
                        onOpenTikTok = { viewModel.controller.openTikTok() },
                        onOpenFacebook = { viewModel.controller.openFacebook() },
                        onOpenWhatsApp = { viewModel.controller.openWhatsApp() },
                        onToggleFlashlight = { viewModel.processCommand("toggle flashlight", isVoice = false) },
                        onOpenBluetooth = { viewModel.controller.openBluetoothSettings() },
                        onOpenCamera = { viewModel.controller.openCamera() },
                        onOpenCalculator = { viewModel.controller.openCalculator() },
                        isFlashlightOn = uiState.telemetry.isFlashlightActive,
                        onSetAlarm = { viewModel.controller.setAlarm(7, 0, "Jarvis Alarm") },
                        onSetTimer = { viewModel.controller.setTimer(300, "5 Min Timer") },
                        modifier = Modifier.testTag("device_cockpit")
                    )
                }

                // 6. Hydration Protocol Widget
                item {
                    HydrationWidget(
                        waterTotalMl = uiState.waterTotalMl,
                        onLogWater = { viewModel.logWater(it) },
                        onTriggerVoiceReminder = { viewModel.triggerWaterReminder() },
                        modifier = Modifier.testTag("hydration_widget")
                    )
                }

                // 7. Neural Habit Learning Widget
                item {
                    HabitInsightsWidget(
                        habitCount = uiState.habits.size,
                        suggestions = uiState.suggestions,
                        onExecuteSuggestion = { viewModel.processCommand(it, isVoice = false) },
                        modifier = Modifier.testTag("habit_widget")
                    )
                }

                // 8. Recent Commands Log
                if (uiState.logs.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(JarvisSurfaceVariant)
                                .border(1.dp, JarvisBorder, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = JarvisCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "COMMAND PROTOCOL LOGS",
                                    color = JarvisCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            uiState.logs.take(5).forEach { log ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "> ${log.command}",
                                        color = JarvisCyanBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = log.response,
                                        color = JarvisTextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // First Boot / Settings Dialog
            if (uiState.isFirstBootRequired || uiState.showSettingsDialog) {
                FirstBootDialog(
                    onSaveBossProfile = { name, title, passcode, apiKey, details ->
                        viewModel.saveBossProfile(name, title, passcode, apiKey, details)
                    },
                    initialName = uiState.bossProfile?.bossName ?: "",
                    initialTitle = uiState.bossProfile?.bossTitle ?: "Sir",
                    initialDetails = uiState.bossProfile?.bossDetails ?: "",
                    isUpdateMode = !uiState.isFirstBootRequired,
                    onDismiss = { viewModel.closeSettingsDialog() }
                )
            }
        }
    }
}
