package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.api.GeminiClient
import com.example.data.api.GeneratedMediaResult
import kotlinx.coroutines.launch

enum class CreativeTab {
    IMAGE_STUDIO,
    VEO_VIDEO,
    LYRIA_MUSIC
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreativeStudioDialog(
    initialTab: CreativeTab = CreativeTab.IMAGE_STUDIO,
    initialPrompt: String? = null,
    bossTitle: String,
    customEncryptedApiKey: String?,
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentTab by remember { mutableStateOf(initialTab) }

    // Image Studio state (gemini-3.1-flash-image-preview)
    var imagePrompt by remember { mutableStateOf(if (initialTab == CreativeTab.IMAGE_STUDIO) initialPrompt ?: "" else "") }
    var selectedImageRatio by remember { mutableStateOf("1:1") } // 1:1, 16:9, 9:16
    var selectedInputImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedInputBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGeneratingImage by remember { mutableStateOf(false) }
    var generatedImageResult by remember { mutableStateOf<GeneratedMediaResult?>(null) }

    // Veo 3 Video state (veo-3.1-fast-generate-preview)
    var videoPrompt by remember { mutableStateOf(if (initialTab == CreativeTab.VEO_VIDEO) initialPrompt ?: "" else "") }
    var selectedVideoRatio by remember { mutableStateOf("16:9") } // 16:9 or 9:16
    var selectedVideoResolution by remember { mutableStateOf("1080p") }
    var selectedVideoInputUri by remember { mutableStateOf<Uri?>(null) }
    var selectedVideoInputBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isGeneratingVideo by remember { mutableStateOf(false) }
    var generatedVideoResult by remember { mutableStateOf<GeneratedMediaResult?>(null) }

    // Lyria Music state (lyria-3-clip-preview & lyria-3-pro-preview)
    var musicPrompt by remember { mutableStateOf(if (initialTab == CreativeTab.LYRIA_MUSIC) initialPrompt ?: "" else "") }
    var isFullLengthMusic by remember { mutableStateOf(false) } // false = clip (30s), true = pro
    var isGeneratingMusic by remember { mutableStateOf(false) }
    var generatedMusicResult by remember { mutableStateOf<GeneratedMediaResult?>(null) }
    var isSimulatedPlaying by remember { mutableStateOf(false) }

    // Photo pickers
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        selectedImageUri(uri, context) { uriVal, bitmapVal ->
            selectedInputImageUri = uriVal
            selectedInputBitmap = bitmapVal
        }
    }

    val videoImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        selectedImageUri(uri, context) { uriVal, bitmapVal ->
            selectedVideoInputUri = uriVal
            selectedVideoInputBitmap = bitmapVal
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
                    Brush.verticalGradient(listOf(Color(0xFFFF007F), Color(0xFF00E5FF))),
                    RoundedCornerShape(24.dp)
                ),
            color = Color(0xFF070B16)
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
                                .background(Brush.radialGradient(listOf(Color(0xFFFF007F), Color(0xFF880044)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "CREATIVE GENESIS STUDIO",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "GEMINI 3.1 • VEO 3 • LYRIA",
                                color = Color(0xFFFF007F),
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

                // Tab Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF101728))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TabItem(
                        title = "🎨 Image",
                        subtitle = "gemini-3.1",
                        isSelected = currentTab == CreativeTab.IMAGE_STUDIO,
                        onClick = { currentTab = CreativeTab.IMAGE_STUDIO },
                        modifier = Modifier.weight(1f)
                    )
                    TabItem(
                        title = "🎬 Veo 3 Video",
                        subtitle = "veo-3.1-fast",
                        isSelected = currentTab == CreativeTab.VEO_VIDEO,
                        onClick = { currentTab = CreativeTab.VEO_VIDEO },
                        modifier = Modifier.weight(1f)
                    )
                    TabItem(
                        title = "🎵 Lyria Music",
                        subtitle = "lyria-3",
                        isSelected = currentTab == CreativeTab.LYRIA_MUSIC,
                        onClick = { currentTab = CreativeTab.LYRIA_MUSIC },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Main Tab Content
                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        CreativeTab.IMAGE_STUDIO -> {
                            ImageStudioView(
                                prompt = imagePrompt,
                                onPromptChange = { imagePrompt = it },
                                aspectRatio = selectedImageRatio,
                                onRatioChange = { selectedImageRatio = it },
                                inputBitmap = selectedInputBitmap,
                                onPickImage = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearInputImage = {
                                    selectedInputBitmap = null
                                    selectedInputImageUri = null
                                },
                                isGenerating = isGeneratingImage,
                                result = generatedImageResult,
                                onGenerate = {
                                    if (imagePrompt.isBlank()) return@ImageStudioView
                                    isGeneratingImage = true
                                    coroutineScope.launch {
                                        val res = GeminiClient.generateOrEditImage(
                                            prompt = imagePrompt,
                                            inputBitmap = selectedInputBitmap,
                                            aspectRatio = selectedImageRatio,
                                            customEncryptedApiKey = customEncryptedApiKey
                                        )
                                        generatedImageResult = res
                                        isGeneratingImage = false
                                    }
                                },
                                onSaveToNotes = { noteText ->
                                    onSaveNote(noteText)
                                    Toast.makeText(context, "Hologram saved to Tactical Notes!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        CreativeTab.VEO_VIDEO -> {
                            VeoVideoStudioView(
                                prompt = videoPrompt,
                                onPromptChange = { videoPrompt = it },
                                aspectRatio = selectedVideoRatio,
                                onRatioChange = { selectedVideoRatio = it },
                                resolution = selectedVideoResolution,
                                onResolutionChange = { selectedVideoResolution = it },
                                inputBitmap = selectedVideoInputBitmap,
                                onPickImage = {
                                    videoImagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearInputImage = {
                                    selectedVideoInputBitmap = null
                                    selectedVideoInputUri = null
                                },
                                isGenerating = isGeneratingVideo,
                                result = generatedVideoResult,
                                onGenerate = {
                                    if (videoPrompt.isBlank()) return@VeoVideoStudioView
                                    isGeneratingVideo = true
                                    coroutineScope.launch {
                                        val res = GeminiClient.generateVeoVideo(
                                            prompt = videoPrompt,
                                            inputBitmap = selectedVideoInputBitmap,
                                            aspectRatio = selectedVideoRatio,
                                            resolution = selectedVideoResolution,
                                            customEncryptedApiKey = customEncryptedApiKey
                                        )
                                        generatedVideoResult = res
                                        isGeneratingVideo = false
                                    }
                                }
                            )
                        }

                        CreativeTab.LYRIA_MUSIC -> {
                            LyriaMusicStudioView(
                                prompt = musicPrompt,
                                onPromptChange = { musicPrompt = it },
                                isFullLength = isFullLengthMusic,
                                onToggleFullLength = { isFullLengthMusic = it },
                                isGenerating = isGeneratingMusic,
                                result = generatedMusicResult,
                                isPlaying = isSimulatedPlaying,
                                onTogglePlay = { isSimulatedPlaying = !isSimulatedPlaying },
                                onGenerate = {
                                    if (musicPrompt.isBlank()) return@LyriaMusicStudioView
                                    isGeneratingMusic = true
                                    coroutineScope.launch {
                                        val res = GeminiClient.generateMusic(
                                            prompt = musicPrompt,
                                            isFullTrack = isFullLengthMusic,
                                            customEncryptedApiKey = customEncryptedApiKey
                                        )
                                        generatedMusicResult = res
                                        isGeneratingMusic = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun selectedImageUri(
    uri: Uri?,
    context: android.content.Context,
    onResult: (Uri?, Bitmap?) -> Unit
) {
    if (uri == null) {
        onResult(null, null)
        return
    }
    try {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        onResult(uri, bitmap)
    } catch (e: Exception) {
        onResult(null, null)
    }
}

@Composable
fun TabItem(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0xFF1E2B48) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp
            )
            Text(
                text = subtitle,
                color = if (isSelected) Color(0xFF00E5FF) else Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// ---------------------- 1. IMAGE STUDIO VIEW ----------------------
@Composable
fun ImageStudioView(
    prompt: String,
    onPromptChange: (String) -> Unit,
    aspectRatio: String,
    onRatioChange: (String) -> Unit,
    inputBitmap: Bitmap?,
    onPickImage: () -> Unit,
    onClearInputImage: () -> Unit,
    isGenerating: Boolean,
    result: GeneratedMediaResult?,
    onGenerate: () -> Unit,
    onSaveToNotes: (String) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Text(
            text = "CREATE & EDIT HOLOGRAPHIC IMAGES",
            color = Color(0xFF00E5FF),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Text(
            text = "Powered by gemini-3.1-flash-image-preview. Enter a prompt to synthesize from scratch, or attach a photo to edit/remix.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Prompt Input
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Visual Prompt", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) },
            placeholder = { Text("e.g. Iron Man Mark 85 holographic blueprint on obsidian desk with arc reactor glow", fontSize = 12.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF00E5FF),
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Prompt presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetChip("Mark 85 Armor") { onPromptChange("Iron Man Mark 85 nanofiber battle armor holographic concept art") }
            PresetChip("Cyberpunk City") { onPromptChange("Futuristic neon Cyberpunk skyscraper command center with rain reflections") }
            PresetChip("Quantum Core") { onPromptChange("Arc reactor quantum core glowing with vibrant cobalt blue plasma energy") }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Ratio & Photo Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ASPECT RATIO", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1:1", "16:9", "9:16").forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { onRatioChange(ratio) },
                            label = { Text(ratio, fontSize = 10.sp) }
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("IMAGE EDITING", color = Color(0xFFFF007F), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (inputBitmap == null) {
                    Button(
                        onClick = onPickImage,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF261E38)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, Modifier.size(16.dp), tint = Color(0xFFFF007F))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Attach Photo", fontSize = 11.sp, color = Color(0xFFFF007F))
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Photo Attached", color = Color(0xFF69F0AE), fontSize = 10.sp)
                        IconButton(onClick = onClearInputImage, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.Red, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Generate Button
        Button(
            onClick = onGenerate,
            enabled = prompt.isNotBlank() && !isGenerating,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Synthesizing Hologram with gemini-3.1-flash...", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.Brush, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (inputBitmap != null) "Edit & Transform Image" else "Generate Holographic Image",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Result Card
        if (result != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10192A)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = result.text,
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (result.imageBitmap != null) {
                        Image(
                            bitmap = result.imageBitmap.asImageBitmap(),
                            contentDescription = "Generated Hologram",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = {
                                    onSaveToNotes("Generated Image Dossier: \"$prompt\"")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0B2D48)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.BookmarkAdd, null, tint = Color(0xFF00E5FF), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pin to Notes", fontSize = 11.sp, color = Color(0xFF00E5FF))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- 2. VEO 3 VIDEO STUDIO VIEW ----------------------
@Composable
fun VeoVideoStudioView(
    prompt: String,
    onPromptChange: (String) -> Unit,
    aspectRatio: String, // 16:9 or 9:16
    onRatioChange: (String) -> Unit,
    resolution: String,
    onResolutionChange: (String) -> Unit,
    inputBitmap: Bitmap?,
    onPickImage: () -> Unit,
    onClearInputImage: () -> Unit,
    isGenerating: Boolean,
    result: GeneratedMediaResult?,
    onGenerate: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Text(
            text = "VEO 3 HIGH-SPEED VIDEO ENGINE",
            color = Color(0xFFFF5252),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Text(
            text = "Powered by veo-3.1-fast-generate-preview. Generate cinema-grade video from text or animate an uploaded photo with motion physics.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Prompt Input
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Cinematic Video Prompt", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) },
            placeholder = { Text("e.g. Iron Man Mark 85 breaking the sound barrier over supersonic clouds in 4k", fontSize = 12.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFFF5252),
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Video Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetChip("Hypersonic Flight") { onPromptChange("Supersonic fighter flight breaking sonic shockwaves through golden sunset") }
            PresetChip("Neural Matrix") { onPromptChange("Camera zooming through neon quantum neural networks and data rivers") }
            PresetChip("Avengers Launch") { onPromptChange("Mark 85 armor thrusters activating with intense flame and launching into sky") }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Aspect Ratio: MUST be 16:9 or 9:16
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ASPECT RATIO (VEO 3)", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = aspectRatio == "16:9",
                        onClick = { onRatioChange("16:9") },
                        label = { Text("16:9 (Landscape)", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = aspectRatio == "9:16",
                        onClick = { onRatioChange("9:16") },
                        label = { Text("9:16 (Portrait)", fontSize = 11.sp) }
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("RESOLUTION", color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("1080p", "720p").forEach { res ->
                        FilterChip(
                            selected = resolution == res,
                            onClick = { onResolutionChange(res) },
                            label = { Text(res, fontSize = 10.sp) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Image to Video animation feature
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1624)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ANIMATE IMAGE INTO VIDEO", color = Color(0xFFFF007F), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Upload photo to infuse with Veo 3 motion", color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp)
                }
                if (inputBitmap == null) {
                    Button(
                        onClick = onPickImage,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF007F)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload Photo", fontSize = 11.sp, color = Color.White)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Photo Loaded", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = onClearInputImage, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, null, tint = Color.Red, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Generate Veo Video Button
        Button(
            onClick = onGenerate,
            enabled = prompt.isNotBlank() && !isGenerating,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Rendering Veo 3 Video Stream...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.Movie, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (inputBitmap != null) "Animate Photo into Veo Video" else "Render Veo 3 Video ($aspectRatio)",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Result Card
        if (result != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A121A)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "VEO 3 VIDEO PRODUCTION DISPATCH",
                        color = Color(0xFFFF5252),
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = result.text,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0D0D14)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Veo 3 Stream Ready ($aspectRatio • $resolution)", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------- 3. LYRIA MUSIC STUDIO VIEW ----------------------
@Composable
fun LyriaMusicStudioView(
    prompt: String,
    onPromptChange: (String) -> Unit,
    isFullLength: Boolean,
    onToggleFullLength: (Boolean) -> Unit,
    isGenerating: Boolean,
    result: GeneratedMediaResult?,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onGenerate: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Text(
            text = "LYRIA 3 NEURAL MUSIC COMPOSER",
            color = Color(0xFFFFD700),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Text(
            text = "Synthesize custom soundtracks with lyria-3-clip-preview (up to 30s clips) or lyria-3-pro-preview for full-length tracks.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Prompt Input
        OutlinedTextField(
            value = prompt,
            onValueChange = onPromptChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Music Concept & Vibe", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp) },
            placeholder = { Text("e.g. Energetic orchestral brass theme with pulsing synthesizer and heavy percussion", fontSize = 12.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFFFD700),
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp),
            maxLines = 3
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Music Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PresetChip("Avengers Epic") { onPromptChange("Heroic orchestral brass and heavy war drums with triumphant crescendos") }
            PresetChip("Cyberpunk Beat") { onPromptChange("Futuristic darksynth with retro 80s analog synthesizers and punchy 808 bass") }
            PresetChip("Calm Focus") { onPromptChange("Warm ambient lo-fi piano and mellow binaural rain soundscapes for deep focus") }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Track Duration Selector
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B10)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isFullLength) "MODEL: lyria-3-pro-preview" else "MODEL: lyria-3-clip-preview",
                        color = Color(0xFFFFD700),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (isFullLength) "Full-length extended score composition" else "Short tactical clip (up to 30s)",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 10.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isFullLength,
                        onClick = { onToggleFullLength(false) },
                        label = { Text("30s Clip", fontSize = 10.sp) }
                    )
                    FilterChip(
                        selected = isFullLength,
                        onClick = { onToggleFullLength(true) },
                        label = { Text("Full Track", fontSize = 10.sp) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Generate Music Button
        Button(
            onClick = onGenerate,
            enabled = prompt.isNotBlank() && !isGenerating,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Synthesizing Lyria Waveforms...", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFullLength) "Compose Full Track (Lyria Pro)" else "Compose 30s Clip (Lyria Clip)",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Music Player Result Card
        if (result != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1A14)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "LYRIA 3 AUDIO SYNTHESIS COMPLETE",
                                color = Color(0xFFFFD700),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                            Text(
                                text = result.text,
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }

                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD700))
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Simulated Audio Waveform Visualizer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF0F0E0B))
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val heights = listOf(14, 28, 40, 22, 35, 12, 30, 42, 18, 38, 26, 16, 32, 20, 36)
                        heights.forEachIndexed { idx, h ->
                            val activeHeight = if (isPlaying) (h * (0.6f + ((idx % 3) * 0.2f))).dp else (h * 0.3f).dp
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(activeHeight)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (isPlaying) Color(0xFFFFD700) else Color.Gray.copy(alpha = 0.5f))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PresetChip(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        color = Color(0xFF192237)
    ) {
        Text(
            text = label,
            color = Color(0xFF00E5FF),
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
