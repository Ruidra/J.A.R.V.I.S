package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.api.ChatMessage
import com.example.data.api.GeminiClient
import com.example.data.api.GeminiRole
import com.example.data.api.GroundingCitation
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeminiChatDialog(
    initialPrompt: String? = null,
    bossName: String,
    bossTitle: String,
    customEncryptedApiKey: String?,
    onSpeak: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf(initialPrompt ?: "") }
    var isLoading by remember { mutableStateOf(false) }

    // Multi-turn messages state
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    sender = "model",
                    text = "All neural channels synchronized, $bossTitle $bossName! How may I assist your mission today? ✨",
                    modelUsed = "gemini-3.5-flash"
                )
            )
        )
    }

    // Role & Model selection
    var selectedRole by remember { mutableStateOf(GeminiRole.TACTICAL_JARVIS) }
    var selectedModel by remember { mutableStateOf("gemini-3.5-flash") } // gemini-3.5-flash, gemini-3.1-pro-preview, gemini-3.1-flash-lite-preview
    var useSearchGrounding by remember { mutableStateOf(false) }
    var useMapsGrounding by remember { mutableStateOf(false) }
    var showConfigPanel by remember { mutableStateOf(false) }

    fun sendMessage(textToSend: String) {
        if (textToSend.isBlank() || isLoading) return
        val userMsg = ChatMessage(
            sender = "user",
            text = textToSend.trim(),
            modelUsed = selectedModel
        )
        messages = messages + userMsg
        inputText = ""
        isLoading = true

        coroutineScope.launch {
            // Build history pairs
            val historyPairs = messages.filter { it.sender == "user" || it.sender == "model" }
                .zipWithNext()
                .filter { it.first.sender == "user" && it.second.sender == "model" }
                .map { Pair(it.first.text, it.second.text) }

            val (responseText, citations) = GeminiClient.generateChatResponse(
                prompt = textToSend,
                bossName = bossName,
                bossTitle = bossTitle,
                customEncryptedApiKey = customEncryptedApiKey,
                conversationHistory = historyPairs,
                modelName = selectedModel,
                role = selectedRole,
                useSearchGrounding = useSearchGrounding,
                useMapsGrounding = useMapsGrounding
            )

            val modelMsg = ChatMessage(
                sender = "model",
                text = responseText,
                modelUsed = selectedModel,
                citations = citations
            )
            messages = messages + modelMsg
            isLoading = false
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Auto-send initial prompt if provided
    LaunchedEffect(Unit) {
        if (!initialPrompt.isNullOrBlank()) {
            sendMessage(initialPrompt)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFFD700).copy(alpha = 0.5f))),
                    RoundedCornerShape(24.dp)
                ),
            color = Color(0xFF080D1A)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFF00E5FF), Color(0xFF005577)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "GEMINI INTELLIGENCE HUB",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${selectedRole.displayName} • $selectedModel",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { showConfigPanel = !showConfigPanel },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Configure",
                                tint = if (showConfigPanel) Color(0xFFFFD700) else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                messages = listOf(
                                    ChatMessage(
                                        sender = "model",
                                        text = "Conversation buffer cleared, $bossTitle. Ready for new operational directives! ✨",
                                        modelUsed = selectedModel
                                    )
                                )
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear",
                                tint = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Config Drawer
                AnimatedVisibility(visible = showConfigPanel) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF10192C)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "MODEL ARCHITECTURE",
                                color = Color(0xFF00E5FF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedModel == "gemini-3.5-flash",
                                    onClick = { selectedModel = "gemini-3.5-flash" },
                                    label = { Text("Flash 3.5 (General)", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = selectedModel == "gemini-3.1-pro-preview",
                                    onClick = { selectedModel = "gemini-3.1-pro-preview" },
                                    label = { Text("Pro 3.1 (STEM)", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = selectedModel == "gemini-3.1-flash-lite-preview",
                                    onClick = { selectedModel = "gemini-3.1-flash-lite-preview" },
                                    label = { Text("Flash Lite", fontSize = 11.sp) }
                                )
                            }

                            Divider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "ROLE & PERSONA",
                                color = Color(0xFFFFD700),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedRole == GeminiRole.TACTICAL_JARVIS,
                                    onClick = { selectedRole = GeminiRole.TACTICAL_JARVIS },
                                    label = { Text("Mark 85", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = selectedRole == GeminiRole.STRATEGIC_STEM_PRODIGY,
                                    onClick = { selectedRole = GeminiRole.STRATEGIC_STEM_PRODIGY },
                                    label = { Text("STEM Genius", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = selectedRole == GeminiRole.LIGHTNING_REFLEX,
                                    onClick = { selectedRole = GeminiRole.LIGHTNING_REFLEX },
                                    label = { Text("Fast Reflex", fontSize = 11.sp) }
                                )
                            }

                            Divider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "GROUNDING CO-PROCESSORS",
                                color = Color(0xFF69F0AE),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = useSearchGrounding,
                                    onClick = { useSearchGrounding = !useSearchGrounding },
                                    label = { Text("🌐 Search Grounding", fontSize = 11.sp) },
                                    leadingIcon = {
                                        if (useSearchGrounding) Icon(Icons.Default.Check, null, Modifier.size(14.dp))
                                    }
                                )
                                FilterChip(
                                    selected = useMapsGrounding,
                                    onClick = { useMapsGrounding = !useMapsGrounding },
                                    label = { Text("🗺️ Maps Grounding", fontSize = 11.sp) },
                                    leadingIcon = {
                                        if (useMapsGrounding) Icon(Icons.Default.Check, null, Modifier.size(14.dp))
                                    }
                                )
                            }
                        }
                    }
                }

                // Chat Messages Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatMessageItem(
                            message = msg,
                            onSpeak = { onSpeak(msg.text) },
                            onCopy = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("JARVIS Intelligence", msg.text)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            onOpenUrl = { url ->
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                        )
                    }

                    if (isLoading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color(0xFF00E5FF),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$selectedModel calculating at hyper-speed...",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141F36))
                        .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                "Ask Gemini ($selectedModel)...",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        maxLines = 4
                    )

                    IconButton(
                        onClick = { sendMessage(inputText) },
                        enabled = inputText.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (inputText.isNotBlank()) Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF0088FF)))
                                else Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f)))
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (inputText.isNotBlank()) Color.Black else Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val isUser = message.sender == "user"
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .border(
                    width = 1.dp,
                    color = if (isUser) Color(0xFF00E5FF).copy(alpha = 0.6f) else Color(0xFFFFD700).copy(alpha = 0.4f),
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) Color(0xFF0B2844) else Color(0xFF131D33)
            ),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Sender label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "COMMANDER" else "J.A.R.V.I.S. (${message.modelUsed})",
                        color = if (isUser) Color(0xFF00E5FF) else Color(0xFFFFD700),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = timeStr,
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 9.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = message.text,
                    color = Color.White,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                // Grounding Citations
                if (message.citations.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🌐 VERIFIED SOURCES:",
                        color = Color(0xFF69F0AE),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    message.citations.take(3).forEach { citation ->
                        Text(
                            text = "• ${citation.title}",
                            color = Color(0xFF00E5FF),
                            fontSize = 10.sp,
                            modifier = Modifier
                                .clickable { onOpenUrl(citation.uri) }
                                .padding(vertical = 2.dp)
                        )
                    }
                }

                // Action icons for model messages
                if (!isUser) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Read Aloud",
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Text",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
