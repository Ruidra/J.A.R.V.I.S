package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun FirstBootDialog(
    onSaveBossProfile: (name: String, title: String, passcode: String, apiKey: String, details: String) -> Unit,
    initialName: String = "",
    initialTitle: String = "Sir",
    initialDetails: String = "",
    isUpdateMode: Boolean = false,
    onDismiss: (() -> Unit)? = null
) {
    var bossName by remember { mutableStateOf(initialName) }
    var bossTitle by remember { mutableStateOf(initialTitle) }
    var passcode by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var bossDetails by remember { mutableStateOf(initialDetails) }
    var errorMessage by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = { if (isUpdateMode && onDismiss != null) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = isUpdateMode, dismissOnClickOutside = isUpdateMode)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(JarvisSurface)
                .border(2.dp, JarvisCyan, RoundedCornerShape(20.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF003747)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = JarvisCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isUpdateMode) "JARVIS SECURITY PROTOCOLS" else "FIRST BOOT: BOSS IDENTIFICATION",
                        color = JarvisCyanBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Encrypted Local Identity Bonding",
                        color = JarvisTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Jarvis requires identity verification. State who is your boss now, preferred callsign, and configure your Gemini API key (prompted only once on initial setup).",
                color = JarvisTextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Boss Name
            OutlinedTextField(
                value = bossName,
                onValueChange = { bossName = it },
                label = { Text("Who is my Boss? (Name)", color = JarvisCyan, fontSize = 11.sp) },
                placeholder = { Text("e.g. Dr. Biswas", color = Color(0xFF4C688C)) },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = JarvisCyan) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_boss_name"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Preferred Title
            OutlinedTextField(
                value = bossTitle,
                onValueChange = { bossTitle = it },
                label = { Text("Preferred Callsign / Title", color = JarvisCyan, fontSize = 11.sp) },
                placeholder = { Text("e.g. Sir, Doctor, Boss, Commander", color = Color(0xFF4C688C)) },
                leadingIcon = { Icon(Icons.Default.Title, contentDescription = null, tint = JarvisTeal) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_boss_title"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Boss Details / Special Instructions
            OutlinedTextField(
                value = bossDetails,
                onValueChange = { bossDetails = it },
                label = { Text("Boss Details & Directives", color = JarvisCyan, fontSize = 11.sp) },
                placeholder = { Text("e.g. Lead Engineer, prefers concise voice reports", color = Color(0xFF4C688C)) },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_boss_details"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Passcode / PIN
            OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                label = { Text("Security Passcode / PIN", color = JarvisCyan, fontSize = 11.sp) },
                placeholder = { Text("e.g. 1234", color = Color(0xFF4C688C)) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = JarvisGold) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_passcode"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Gemini API Key (One-time ask on fast boot)
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("Gemini API Key (Fast Boot Only)", color = JarvisCyan, fontSize = 11.sp) },
                placeholder = { Text("AI Studio Gemini Key (or leave empty to use .env)", color = Color(0xFF4C688C)) },
                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = JarvisCyan) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_api_key"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedBorderColor = JarvisCyan,
                    unfocusedBorderColor = JarvisBorder
                )
            )

            if (errorMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    color = Color(0xFFFF4B6B),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Submit Button
            ElevatedButton(
                onClick = {
                    if (bossName.isBlank()) {
                        errorMessage = "Boss identity name is required to bond protocols."
                        return@ElevatedButton
                    }
                    onSaveBossProfile(
                        bossName.trim(),
                        bossTitle.ifBlank { "Sir" }.trim(),
                        passcode.ifBlank { "0000" }.trim(),
                        apiKey.trim(),
                        bossDetails.trim()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("commit_boss_profile_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = JarvisCyan,
                    contentColor = Color(0xFF040812)
                )
            ) {
                Text(
                    text = if (isUpdateMode) "UPDATE SECURITY PROTOCOLS" else "INITIALIZE & BOND TO BOSS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
