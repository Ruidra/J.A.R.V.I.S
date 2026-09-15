package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun AiStudioDeck(
    isGodMode: Boolean,
    onOpenGeminiChat: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenVeoVideo: () -> Unit,
    onOpenLyriaMusic: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    onOpenAudioTranscribe: () -> Unit,
    onOpenMapsGrounding: () -> Unit,
    onOpenFirebaseCloud: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isGodMode) JarvisGodGold.copy(alpha = 0.6f) else JarvisCyan.copy(alpha = 0.4f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF090E1B))
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("ai_studio_deck")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF00E5FF), Color(0xFF005588)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "NEURAL GENESIS & CLOUD MATRIX",
                        color = if (isGodMode) JarvisGodGold else JarvisCyanBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "GEMINI 3.5 • VEO 3 • LYRIA • GOOGLE MAPS • FIREBASE",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Surface(
                color = Color(0xFF00E5FF).copy(alpha = 0.15f),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "ALL ACTIVE",
                    color = Color(0xFF00E5FF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Grid of flagship suites: Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioSuiteCard(
                title = "Gemini Chat",
                model = "gemini-3.5-flash",
                icon = Icons.Default.Chat,
                accentColor = Color(0xFF00E5FF),
                onClick = onOpenGeminiChat,
                modifier = Modifier.weight(1f)
            )

            StudioSuiteCard(
                title = "Live Voice",
                model = "gemini-3.1-live",
                icon = Icons.Default.GraphicEq,
                accentColor = Color(0xFFFFD700),
                onClick = onOpenLiveVoice,
                modifier = Modifier.weight(1f)
            )

            StudioSuiteCard(
                title = "Transcribe",
                model = "gemini-3.5-transcribe",
                icon = Icons.Default.Mic,
                accentColor = Color(0xFF69F0AE),
                onClick = onOpenAudioTranscribe,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Grid of flagship suites: Row 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioSuiteCard(
                title = "Image Studio",
                model = "gemini-3.1-image",
                icon = Icons.Default.Brush,
                accentColor = Color(0xFFFF007F),
                onClick = onOpenImageStudio,
                modifier = Modifier.weight(1f)
            )

            StudioSuiteCard(
                title = "Veo 3 Video",
                model = "veo-3.1-fast",
                icon = Icons.Default.Movie,
                accentColor = Color(0xFFFF5252),
                onClick = onOpenVeoVideo,
                modifier = Modifier.weight(1f)
            )

            StudioSuiteCard(
                title = "Lyria Music",
                model = "lyria-3-clip/pro",
                icon = Icons.Default.MusicNote,
                accentColor = Color(0xFFFFB300),
                onClick = onOpenLyriaMusic,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Grounding & Cloud Row: Maps & Firebase
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GroundingWideCard(
                title = "Google Maps Grounding",
                subtitle = "Grounded place recommendations & direct navigation",
                icon = Icons.Default.Place,
                accentColor = Color(0xFF4CAF50),
                onClick = onOpenMapsGrounding,
                modifier = Modifier.weight(1.1f)
            )

            GroundingWideCard(
                title = "Firebase Matrix",
                subtitle = "Google Sign-In & Firestore sync",
                icon = Icons.Default.CloudSync,
                accentColor = Color(0xFFFF9800),
                onClick = onOpenFirebaseCloud,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun StudioSuiteCard(
    title: String,
    model: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11182B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = model,
                color = accentColor,
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GroundingWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11182B)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 8.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}
