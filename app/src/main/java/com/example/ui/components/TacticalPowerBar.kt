package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.domain.VoicePreset
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGodCrimson
import com.example.ui.theme.JarvisGodGold
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisSweetGold
import com.example.ui.theme.JarvisSweetPink
import com.example.ui.theme.JarvisSweetPinkBright
import com.example.ui.theme.JarvisSweetPurple
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun TacticalPowerBar(
    isOverdriveActive: Boolean,
    currentVoicePreset: VoicePreset,
    tacticalNotes: List<String>,
    onToggleOverdrive: () -> Unit,
    onOpenVoiceStudio: () -> Unit,
    onTriggerStrobe: () -> Unit,
    onSaveNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showNotesSection by remember { mutableStateOf(false) }
    var newNoteText by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(JarvisSurfaceVariant)
            .border(
                1.5.dp,
                if (isOverdriveActive) {
                    Brush.horizontalGradient(listOf(JarvisGodCrimson, JarvisGodGold, JarvisSweetPink))
                } else {
                    Brush.horizontalGradient(listOf(JarvisSweetPink.copy(alpha = 0.6f), JarvisCyan.copy(alpha = 0.4f)))
                },
                RoundedCornerShape(18.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isOverdriveActive) JarvisGodCrimson else JarvisSweetPink)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isOverdriveActive) "⚡ OVERDRIVE ACTIVE (HYPER COMPUTE)" else "✨ ENERGETIC NEURAL MATRIX",
                    color = if (isOverdriveActive) JarvisGodGold else JarvisSweetPinkBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }

            Text(
                text = "SWEET & POWERFUL",
                color = JarvisSweetGold,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        // Action Buttons Row: Overdrive, Voice Studio, Strobe
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Overdrive Toggle
            val overdriveBg = if (isOverdriveActive) {
                Brush.horizontalGradient(listOf(JarvisGodCrimson, Color(0xFFB3002D)))
            } else {
                Brush.horizontalGradient(listOf(JarvisSurfaceElevated, JarvisSurfaceElevated))
            }

            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(overdriveBg)
                    .border(
                        1.dp,
                        if (isOverdriveActive) JarvisGodGold else JarvisBorder,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onToggleOverdrive() }
                    .padding(horizontal = 8.dp)
                    .testTag("toggle_overdrive_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = if (isOverdriveActive) JarvisGodGold else JarvisGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isOverdriveActive) "OVERDRIVE ON" else "OVERDRIVE",
                        color = if (isOverdriveActive) Color.White else JarvisTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Voice Studio Button
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(JarvisSweetPink.copy(alpha = 0.25f), JarvisSweetPurple.copy(alpha = 0.35f))
                        )
                    )
                    .border(1.dp, JarvisSweetPink, RoundedCornerShape(12.dp))
                    .clickable { onOpenVoiceStudio() }
                    .padding(horizontal = 8.dp)
                    .testTag("open_voice_studio_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = JarvisSweetPinkBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val presetName = when (currentVoicePreset) {
                        VoicePreset.SWEET_GIRLY -> "SWEET VOICE"
                        VoicePreset.AI_PRODIGY -> "AI PRODIGY"
                        VoicePreset.WARM_COMPANION -> "COMPANION"
                        VoicePreset.CLASSIC_BUTLER -> "CLASSIC"
                    }
                    Text(
                        text = "VOICE: $presetName",
                        color = JarvisSweetPinkBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }
            }

            // Emergency Strobe Beacon
            Box(
                modifier = Modifier
                    .weight(0.7f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(JarvisSurfaceElevated)
                    .border(1.dp, JarvisCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onTriggerStrobe() }
                    .padding(horizontal = 6.dp)
                    .testTag("trigger_strobe_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashOn,
                        contentDescription = null,
                        tint = JarvisCyanBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "STROBE",
                        color = JarvisCyanBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Quick Tactical Memo Toggle & Display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showNotesSection = !showNotesSection },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.BookmarkBorder,
                    contentDescription = null,
                    tint = JarvisTextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "TACTICAL MEMOS (${tacticalNotes.size})",
                    color = JarvisTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = if (showNotesSection) "COLLAPSE ▲" else "EXPAND ▼",
                color = JarvisSweetPink,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        AnimatedVisibility(visible = showNotesSection) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newNoteText,
                        onValueChange = { newNoteText = it },
                        placeholder = {
                            Text(
                                "Log tactical note / reminder...",
                                fontSize = 11.sp,
                                color = JarvisTextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisSweetPink,
                            unfocusedBorderColor = JarvisBorder,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tactical_note_input")
                    )

                    Button(
                        onClick = {
                            if (newNoteText.isNotBlank()) {
                                onSaveNote(newNoteText.trim())
                                newNoteText = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisSweetPink),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("save_tactical_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Save Note",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Recent notes list
                if (tacticalNotes.isEmpty()) {
                    Text(
                        text = "No notes recorded yet. Say 'Take a note [text]' or type above!",
                        color = JarvisTextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                } else {
                    tacticalNotes.take(4).forEach { note ->
                        Text(
                            text = "• $note",
                            color = JarvisTextPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
