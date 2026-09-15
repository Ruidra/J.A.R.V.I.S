package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.data.api.GeminiClient
import com.example.data.api.GeminiRole
import kotlinx.coroutines.launch

@Composable
fun MapsGroundingDialog(
    initialQuery: String? = null,
    bossTitle: String,
    customEncryptedApiKey: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf(initialQuery ?: "") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResultText by remember { mutableStateOf("") }
    var activeDestination by remember { mutableStateOf("") }

    fun executeMapsSearch(query: String) {
        if (query.isBlank() || isSearching) return
        isSearching = true
        activeDestination = query.trim()

        coroutineScope.launch {
            val prompt = "Find accurate Google Maps location information, travel recommendations, and nearby details for: '$query'. Provide structured details with exact addresses and navigation guidance."
            val (result, _) = GeminiClient.generateChatResponse(
                prompt = prompt,
                bossName = "Boss",
                bossTitle = bossTitle,
                customEncryptedApiKey = customEncryptedApiKey,
                modelName = "gemini-3.5-flash",
                role = GeminiRole.TACTICAL_JARVIS,
                useMapsGrounding = true,
                useSearchGrounding = true
            )
            searchResultText = result
            isSearching = false
        }
    }

    LaunchedEffect(Unit) {
        if (!initialQuery.isNullOrBlank()) {
            executeMapsSearch(initialQuery)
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
                    Brush.verticalGradient(listOf(Color(0xFF4CAF50), Color(0xFF2196F3))),
                    RoundedCornerShape(24.dp)
                ),
            color = Color(0xFF091216)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "GOOGLE MAPS GROUNDING",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "gemini-3.5-flash • googleMaps tool",
                                color = Color(0xFF69F0AE),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF122026))
                        .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Search location, coffee, airport, route...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        singleLine = true
                    )

                    IconButton(
                        onClick = { executeMapsSearch(searchQuery) },
                        enabled = searchQuery.isNotBlank() && !isSearching
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF69F0AE))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickSearchChip("Best Coffee Near Me") {
                        searchQuery = "Best specialty coffee roaster near me"
                        executeMapsSearch(searchQuery)
                    }
                    QuickSearchChip("EV Charging Stations") {
                        searchQuery = "High speed electric vehicle charging station"
                        executeMapsSearch(searchQuery)
                    }
                    QuickSearchChip("Nearest Airport") {
                        searchQuery = "Nearest international airport"
                        executeMapsSearch(searchQuery)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Results Container
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D171C)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        item {
                            if (isSearching) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 16.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF4CAF50), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Querying Google Maps grounding telemetry...", color = Color(0xFF69F0AE), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                }
                            } else if (searchResultText.isNotBlank()) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "MAPS GROUNDING INTELLIGENCE",
                                            color = Color(0xFF69F0AE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("LIVE TELEMETRY", color = Color(0xFF2196F3), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = searchResultText,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Navigation, contentDescription = null, tint = Color(0xFF4CAF50).copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Enter any destination or place to query grounded Maps coordinates and live recommendations, $bossTitle.",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Direct Google Maps Launch Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val target = activeDestination.ifBlank { searchQuery }
                            if (target.isNotBlank()) {
                                launchGoogleMaps(context, target, isNavigation = true)
                            } else {
                                Toast.makeText(context, "Enter a destination first", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.NearMe, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Navigation", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val target = activeDestination.ifBlank { searchQuery }
                            if (target.isNotBlank()) {
                                launchGoogleMaps(context, target, isNavigation = false)
                            } else {
                                Toast.makeText(context, "Enter a destination first", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF69F0AE))
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Map", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun launchGoogleMaps(context: Context, query: String, isNavigation: Boolean) {
    try {
        val uri = if (isNavigation) {
            Uri.parse("google.navigation:q=" + Uri.encode(query))
        } else {
            Uri.parse("geo:0,0?q=" + Uri.encode(query))
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query)))
            context.startActivity(webIntent)
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Opening Maps browser fallback: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun QuickSearchChip(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        color = Color(0xFF15262D)
    ) {
        Text(
            text = label,
            color = Color(0xFF69F0AE),
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
