package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.AppLanguage
import com.example.domain.ContactEntry
import com.example.ui.theme.JarvisBackground
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanBright
import com.example.ui.theme.JarvisGodGold
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisSurfaceVariant
import com.example.ui.theme.JarvisSweetPink
import com.example.ui.theme.JarvisSweetPinkBright
import com.example.ui.theme.JarvisTeal
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary

@Composable
fun BackgroundOrbControlWidget(
    appLanguage: AppLanguage,
    isOverlayGranted: Boolean,
    isFloatingOrbVisible: Boolean,
    isBackgroundRunning: Boolean,
    isAutoRunBoot: Boolean,
    isAccessibilityConnected: Boolean,
    hasCallAndContactsPermission: Boolean,
    contacts: List<ContactEntry>,
    isGodMode: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleFloatingOrb: () -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onToggleAutoRunBoot: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestCallContactsPermission: () -> Unit,
    onCallTarget: (String) -> Unit,
    onRunHumanCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showContactsDialog by remember { mutableStateOf(false) }
    var dialInput by remember { mutableStateOf("") }
    var showHumanActions by remember { mutableStateOf(true) }

    val borderBrush = if (isGodMode) {
        Brush.horizontalGradient(listOf(JarvisGodGold, JarvisSweetPink))
    } else {
        Brush.horizontalGradient(listOf(JarvisCyan.copy(alpha = 0.7f), JarvisSweetPink.copy(alpha = 0.7f)))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(JarvisSurfaceVariant)
            .border(1.5.dp, borderBrush, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("background_orb_control_widget"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(JarvisSweetPink, JarvisCyan))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "BANGLA • FLOATING ORB • HUMAN CONTROL",
                        color = JarvisCyanBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Always-On Background AI • One-Click Screen Control",
                        color = JarvisTextSecondary,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // 1. Language Switcher (বাংলা + EN / বাংলা / English)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JarvisSurfaceElevated)
                .border(1.dp, JarvisBorder, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Translate, contentDescription = null, tint = JarvisSweetPinkBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "VOICE & UNDERSTANDING LANGUAGE (বাংলা / EN)",
                    color = JarvisSweetPinkBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppLanguage.values().forEach { lang ->
                    val selected = lang == appLanguage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) JarvisSweetPink else JarvisBackground)
                            .border(
                                1.dp,
                                if (selected) JarvisSweetPinkBright else JarvisBorder,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectLanguage(lang) }
                            .padding(horizontal = 4.dp)
                            .testTag("lang_chip_${lang.id.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lang.shortBadge,
                            color = if (selected) Color.White else JarvisTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 2. Floating One-Click Orb & Auto-Run in Background
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JarvisSurfaceElevated)
                .border(1.dp, JarvisBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFloatingOrbVisible) "🟢 FLOATING ORB ACTIVE" else "FLOATING ONE-CLICK ORB",
                        color = if (isFloatingOrbVisible) JarvisTeal else JarvisTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (!isOverlayGranted) {
                            "Grant 'Display over other apps' so J.A.R.V.I.S. floats on screen"
                        } else {
                            "Tap the floating orb anywhere to speak in Bangla & execute"
                        },
                        color = JarvisTextSecondary,
                        fontSize = 10.sp
                    )
                }

                Button(
                    onClick = onToggleFloatingOrb,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFloatingOrbVisible) JarvisTeal else JarvisCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("toggle_floating_orb_button")
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            !isOverlayGranted -> "GRANT"
                            isFloatingOrbVisible -> "HIDE"
                            else -> "SHOW ORB"
                        },
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Background Auto-Run Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALWAYS-ON BACKGROUND SERVICE",
                        color = JarvisTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Runs even when app is closed • Auto-starts on boot",
                        color = JarvisTextSecondary,
                        fontSize = 9.5.sp
                    )
                }
                Switch(
                    checked = isBackgroundRunning && isAutoRunBoot,
                    onCheckedChange = { enabled ->
                        onToggleAutoRunBoot(enabled)
                        onToggleBackgroundService(enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = JarvisTeal
                    ),
                    modifier = Modifier.testTag("background_autorun_switch")
                )
            }
        }

        // 3. Human-Like Mobile Control (Accessibility Service)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JarvisSurfaceElevated)
                .border(
                    1.dp,
                    if (isAccessibilityConnected) JarvisTeal.copy(alpha = 0.6f) else JarvisGold.copy(alpha = 0.5f),
                    RoundedCornerShape(14.dp)
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessibilityNew,
                        contentDescription = null,
                        tint = if (isAccessibilityConnected) JarvisTeal else JarvisGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isAccessibilityConnected) "🟢 HUMAN CONTROL CONNECTED" else "HUMAN-LIKE PHONE CONTROL",
                            color = if (isAccessibilityConnected) JarvisTeal else JarvisGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = if (isAccessibilityConnected) {
                                "Tap, scroll, back, home, type & Focus Guard blocker active"
                            } else {
                                "Enable J.A.R.V.I.S. Accessibility to control screen & block apps"
                            },
                            color = JarvisTextSecondary,
                            fontSize = 9.5.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_accessibility_button")
                ) {
                    Text(
                        text = if (isAccessibilityConnected) "ACTIVE" else "ENABLE",
                        color = if (isAccessibilityConnected) JarvisTeal else JarvisGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Quick human-like test actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HumanQuickChip("Home", Icons.Default.Home) { onRunHumanCommand("হোম স্ক্রিনে যাও") }
                HumanQuickChip("Back", Icons.AutoMirrored.Filled.ArrowBack) { onRunHumanCommand("ব্যাক করো") }
                HumanQuickChip("Scroll", Icons.Default.SwipeDown) { onRunHumanCommand("নিচে স্ক্রল করো") }
                HumanQuickChip("Shot", Icons.Default.Screenshot) { onRunHumanCommand("স্ক্রিনশট নাও") }
                HumanQuickChip("Read", Icons.Default.RecordVoiceOver) { onRunHumanCommand("স্ক্রিন পড়ো") }
            }
        }

        // 4. Call Someone & Contacts Control
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(JarvisSurfaceElevated)
                .border(1.dp, JarvisBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Call, contentDescription = null, tint = JarvisTeal, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DIRECT VOICE & CONTACT CALLING",
                        color = JarvisTeal,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (!hasCallAndContactsPermission) {
                    Text(
                        text = "GRANT ACCESS",
                        color = JarvisGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onRequestCallContactsPermission() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("grant_call_contacts_button")
                    )
                } else {
                    Text(
                        text = "CONTACTS (${contacts.size})",
                        color = JarvisCyanBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { showContactsDialog = true }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("open_contacts_picker_button")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = dialInput,
                    onValueChange = { dialInput = it },
                    placeholder = {
                        Text(
                            text = "নাম বা নম্বর লিখুন (e.g. Ammu / 017...)",
                            fontSize = 11.sp,
                            color = JarvisTextMuted
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JarvisTeal,
                        unfocusedBorderColor = JarvisBorder,
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("call_contact_input")
                )

                Button(
                    onClick = {
                        if (dialInput.isNotBlank()) {
                            onCallTarget(dialInput.trim())
                        } else if (!hasCallAndContactsPermission) {
                            onRequestCallContactsPermission()
                        } else {
                            showContactsDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisTeal),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("call_now_button")
                ) {
                    Icon(Icons.Default.Phone, contentDescription = "Call", tint = Color.Black, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showContactsDialog) {
        ContactsPickerDialog(
            contacts = contacts,
            onCallContact = { contact ->
                showContactsDialog = false
                onCallTarget(contact.phoneNumber)
            },
            onDismiss = { showContactsDialog = false }
        )
    }
}

@Composable
private fun HumanQuickChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(JarvisBackground)
            .border(1.dp, JarvisBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = JarvisCyanBright, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = JarvisTextPrimary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun ContactsPickerDialog(
    contacts: List<ContactEntry>,
    onCallContact: (ContactEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(search, contacts) {
        if (search.isBlank()) contacts else contacts.filter {
            it.name.contains(search, ignoreCase = true) || it.phoneNumber.contains(search)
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
                        text = "CALL CONTACT (কল করুন)",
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
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search name or phone...", color = JarvisTextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(JarvisSurfaceVariant)
                                .clickable { onCallContact(entry) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, color = JarvisTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(entry.phoneNumber, color = JarvisTextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                            Icon(Icons.Default.Call, contentDescription = "Call ${entry.name}", tint = JarvisTeal)
                        }
                    }
                }
            }
        }
    }
}
