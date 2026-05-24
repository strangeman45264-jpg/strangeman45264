package com.example.ui.screens

import android.net.Uri
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ui.VieronViewModel
import com.example.ui.components.RobotFace
import com.example.ui.theme.*
import com.example.data.model.MemoryItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VieronScreen(
    viewModel: VieronViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val chatListState = rememberLazyListState()

    // Collect dialogue memories from repository
    val memories by viewModel.chatHistory.collectAsState()

    // Scroll to bottom when history grows
    LaunchedEffect(memories.size, viewModel.isLoading) {
        if (memories.isNotEmpty()) {
            chatListState.animateScrollToItem(memories.size - 1)
        }
    }

    // Photo pick launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        viewModel.setPhotoUri(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleVoiceInteraction()
        } else {
            viewModel.systemStatus = "Mic permission denied. Cannot capture voice."
        }
    }

    var manualText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "VIERON CORE OS",
                                color = CyberTeal,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "COGNITIVE SYNAPSE: ONLINE",
                                color = CyberGreen,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "BAT: 98% ",
                                color = CyberGreen,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(CyberGreen)
                            )
                            IconButton(
                                onClick = { viewModel.showSettingsDialog = true },
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "System Settings Params",
                                    tint = CyberLight
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CyberDark,
                    titleContentColor = CyberTeal
                )
            )
        },
        containerColor = CyberDark
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CyberDark, Color(0xFF0C101F))
                    )
                )
        ) {
            // Main structure
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // Center glowing ROBOT FACE and status panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    // Outer sci-fi telemetry ring glows
                    Box(
                        modifier = Modifier
                            .size(310.dp, 230.dp)
                            .drawBehind {
                                // Subtle neon pulsating aura behind faceplate
                                val time = System.currentTimeMillis() / 1500.0
                                val glowRadius = 310f + (kotlin.math.sin(time) * 15f).toFloat()
                                drawCircle(
                                    color = when (viewModel.currentEmotion) {
                                        "HAPPY" -> CyberTeal.copy(alpha = 0.08f)
                                        "SAD" -> CyberBlue.copy(alpha = 0.08f)
                                        "SURPRISED" -> CyberGold.copy(alpha = 0.08f)
                                        "THINKING" -> Color(0xFFCC66FF).copy(alpha = 0.08f)
                                        "EXCITED" -> CyberPink.copy(alpha = 0.08f)
                                        else -> CyberMuted.copy(alpha = 0.03f)
                                    },
                                    radius = glowRadius,
                                    center = center
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        RobotFace(
                            emotion = viewModel.currentEmotion,
                            isListening = viewModel.isVieronListening,
                            listeningVolume = viewModel.listeningRmsDb,
                            modifier = Modifier.testTag("robot_face_screen")
                        )
                    }

                    // Side sound waves
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Cyber Equalizer Bar
                        VieronSoundWave(
                            isSpeaking = viewModel.isVieronSpeaking,
                            isListening = viewModel.isVieronListening,
                            rmsLevel = viewModel.listeningRmsDb,
                            color = when (viewModel.currentEmotion) {
                                "HAPPY" -> CyberTeal
                                "SAD" -> CyberBlue
                                "SURPRISED" -> CyberGold
                                "THINKING" -> Color(0xFFCC66FF)
                                "EXCITED" -> CyberPink
                                else -> CyberMuted
                            }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        // Right Cyber Equalizer Bar
                        VieronSoundWave(
                            isSpeaking = viewModel.isVieronSpeaking,
                            isListening = viewModel.isVieronListening,
                            rmsLevel = viewModel.listeningRmsDb,
                            color = when (viewModel.currentEmotion) {
                                "HAPPY" -> CyberTeal
                                "SAD" -> CyberBlue
                                "SURPRISED" -> CyberGold
                                "THINKING" -> Color(0xFFCC66FF)
                                "EXCITED" -> CyberPink
                                else -> CyberMuted
                            }
                        )
                    }
                }

                // Sub-Face Diagnostics Bar
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberCard.copy(alpha = 0.7f)),
                    border = BorderStroke(1.dp, CyberMuted.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EMO: ${viewModel.currentEmotion}",
                            color = when(viewModel.currentEmotion) {
                                "HAPPY" -> CyberTeal
                                "SAD" -> CyberBlue
                                "SURPRISED" -> CyberGold
                                "THINKING" -> Color(0xFFCC66FF)
                                "EXCITED" -> CyberPink
                                "SLEEP" -> CyberMuted
                                else -> CyberTeal
                            },
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "SYS_LOG: ${viewModel.systemStatus}",
                            color = CyberLight.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                            textAlign = TextAlign.Start,
                            maxLines = 1
                        )
                        Text(
                            text = "TEMP: 39.4°C",
                            color = CyberPink,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Scrollable visual conversational text log card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberCard.copy(alpha = 0.85f)),
                    border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.15f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Scanning CRT effect background
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Draw light horizontal rows to simulate CRT display scans
                            val space = 12f
                            val numLines = (size.height / space).toInt()
                            for (i in 0..numLines) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.08f),
                                    start = Offset(0f, i * space),
                                    end = Offset(size.width, i * space),
                                    strokeWidth = 2f
                                )
                            }
                        }

                        if (memories.isEmpty()) {
                            // Friendly, futuristic vacant state
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Face,
                                    contentDescription = "Sensor empty prompt indicator",
                                    tint = CyberTeal.copy(alpha = 0.4f),
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Vieron Synaptic Memory Core Empty",
                                    color = CyberTeal.copy(alpha = 0.7f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Send a message or tap the microphone to begin talking. Vieron automatically adapts emotion and speaks naturally.",
                                    color = CyberLight.copy(alpha = 0.5f),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                state = chatListState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .testTag("chat_history_list"),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(memories) { memory ->
                                    ChatLogItem(memory = memory)
                                }

                                if (viewModel.isLoading) {
                                    item {
                                        ThinkingIndicator()
                                    }
                                }
                            }
                        }
                    }
                }

                // Live dynamic listening caption overlay
                AnimatedVisibility(visible = viewModel.speechPartialResult.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = CyberPink.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, CyberPink.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(CyberPink)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STT Tense: ${viewModel.speechPartialResult}",
                                color = CyberLight,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Instant Task Commands shortcut list
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandPill(label = "Translate Mode", id = "TRANSLATE", onClick = { viewModel.executeSmartTask("TRANSLATE") })
                    CommandPill(label = "Compose Code", id = "CODE", onClick = { viewModel.executeSmartTask("CODE") })
                    CommandPill(label = "Explain AI", id = "SUMMARIZE", onClick = { viewModel.executeSmartTask("SUMMARIZE") })
                    CommandPill(label = "Creative Names", id = "CREATIVE", onClick = { viewModel.executeSmartTask("CREATIVE") })
                    CommandPill(label = "Smart House System", id = "SMART_HOME", onClick = { viewModel.executeSmartTask("SMART_HOME") })
                }

                // User Input controls Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Image selector activation button
                    IconButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (viewModel.selectedImageUri != null) CyberPink.copy(alpha = 0.3f) else CyberCard)
                            .border(
                                1.dp,
                                if (viewModel.selectedImageUri != null) CyberPink else CyberMuted.copy(alpha = 0.3f),
                                CircleShape
                            )
                            .testTag("camera_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add, // Standard representation for attach/adding photo
                            contentDescription = "Attach Optical Sensors Input",
                            tint = if (viewModel.selectedImageUri != null) CyberPink else CyberLight
                        )
                    }

                    // Main typing fields
                    TextField(
                        value = manualText,
                        onValueChange = { manualText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("text_input_field"),
                        placeholder = {
                            Text(
                                "Command Vieron...",
                                color = CyberMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CyberCard,
                            unfocusedContainerColor = CyberCard,
                            disabledContainerColor = CyberCard,
                            focusedTextColor = CyberLight,
                            unfocusedTextColor = CyberLight,
                            focusedIndicatorColor = CyberTeal,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        trailingIcon = {
                            if (manualText.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        viewModel.sendManualPrompt(manualText)
                                        manualText = ""
                                    },
                                    modifier = Modifier.testTag("send_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow, // represents sending actions
                                        contentDescription = "Send text prompt to AI",
                                        tint = CyberTeal
                                    )
                                }
                            }
                        }
                    )

                    // Glowing floating action voice microphone toggle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                if (viewModel.isVieronListening) {
                                    Brush.radialGradient(listOf(CyberPink, CyberPink.copy(alpha = 0.3f)))
                                } else {
                                    Brush.radialGradient(listOf(CyberTeal, CyberTeal.copy(alpha = 0.3f)))
                                }
                            )
                            .clickable {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                
                                if (hasPermission) {
                                    viewModel.toggleVoiceInteraction()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("voice_toggle_mic")
                    ) {
                        Icon(
                            imageVector = if (viewModel.isVieronListening) Icons.Default.Close else Icons.Default.Mic,
                            contentDescription = "Control voice input toggle",
                            tint = Color.Black,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Show mini attached photo preview
                if (viewModel.selectedImageUri != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = viewModel.selectedImageUri,
                                contentDescription = "Imported optics",
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CyberCard),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Optic frame loaded. (Ready for analysis)",
                                color = CyberPink,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setPhotoUri(null) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Discard Optics Input",
                                tint = CyberPink
                            )
                        }
                    }
                }
            }

            // SETTINGS MODAL DIALOG
            if (viewModel.showSettingsDialog) {
                SettingsDialog(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun ThinkingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition()
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing)
            )
        )

        Box(
            modifier = Modifier
                .size(16.dp)
                .drawBehind {
                    drawArc(
                        color = Color(0xFFCC66FF),
                        startAngle = rotation,
                        sweepAngle = 280f,
                        useCenter = false,
                        style = Stroke(width = 3f)
                    )
                }
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Analyzing neural weight matrices...",
            color = Color(0xFFCC66FF),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}

@Composable
fun CommandPill(
    label: String,
    id: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CyberCard)
            .border(1.dp, CyberBlue.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("command_pill_$id")
    ) {
        Text(
            text = label,
            color = CyberBlue,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ChatLogItem(memory: MemoryItem) {
    val isUser = memory.role == "user"
    val timestampStr = remember(memory.timestamp) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        sdf.format(Date(memory.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isUser) Color(0xFF1F2937).copy(alpha = 0.7f)
                    else CyberDark.copy(alpha = 0.9f)
                )
                .border(
                    width = 1.dp,
                    color = if (isUser) CyberMuted.copy(alpha = 0.3f) else CyberTeal.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isUser) ">> USER LOG" else ">> VIERON ASSISTANT [${memory.emotion}]",
                    color = if (isUser) CyberGold else CyberTeal,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = timestampStr,
                    color = CyberMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = memory.textContent,
                color = CyberLight,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun VieronSoundWave(
    isSpeaking: Boolean,
    isListening: Boolean,
    rmsLevel: Float,
    color: Color
) {
    val barsCount = 5
    val infiniteTransition = rememberInfiniteTransition()

    Row(
        modifier = Modifier.height(60.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barsCount) {
            val animDuration = (600..1200).random()
            val scaleAnim by if (isSpeaking) {
                infiniteTransition.animateFloat(
                    initialValue = 0.15f,
                    targetValue = 0.95f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(animDuration, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            } else if (isListening) {
                remember { mutableStateOf(rmsLevel) }
            } else {
                remember { mutableStateOf(0.1f) }
            }

            // Real voice level multiplier, add subtle random base lines
            val calculatedHeight = (50.dp * (scaleAnim + 0.12f).coerceIn(0.1f, 1f))

            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = calculatedHeight)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun SettingsDialog(viewModel: VieronViewModel) {
    Dialog(onDismissRequest = { viewModel.showSettingsDialog = false }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("settings_modal_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CyberCard),
            border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "VIERON PARAM SYSTEM",
                    color = CyberTeal,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Configure vocal frequencies & testing rigs",
                    color = CyberMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Voice Pitch Setting
                Text(
                    text = "Vocal Pitch Frequency: ${String.format("%.2f", viewModel.customVoicePitch)} Hz",
                    color = CyberLight,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.Start)
                )
                Slider(
                    value = viewModel.customVoicePitch,
                    onValueChange = { viewModel.customVoicePitch = it },
                    valueRange = 0.5f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = CyberTeal,
                        activeTrackColor = CyberTeal,
                        inactiveTrackColor = CyberMuted.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("pitch_slider")
                )

                // Voice Speed Setting
                Text(
                    text = "Synaptic Transmission Velocity: ${String.format("%.2f", viewModel.customVoiceSpeed)}x",
                    color = CyberLight,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.Start)
                )
                Slider(
                    value = viewModel.customVoiceSpeed,
                    onValueChange = { viewModel.customVoiceSpeed = it },
                    valueRange = 0.5f..1.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = CyberTeal,
                        activeTrackColor = CyberTeal,
                        inactiveTrackColor = CyberMuted.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.testTag("speed_slider")
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = CyberMuted.copy(alpha = 0.2f))
                Spacer(modifier = Modifier.height(12.dp))

                // MANUAL EMOTION RIG TEST
                Text(
                    text = "FORCED EMOTION SENSR MATRIX TEST",
                    color = CyberPink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.Start)
                )
                Text(
                    text = "Tap to test animated eye expressions",
                    color = CyberMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.align(Alignment.Start).padding(bottom = 8.dp)
                )

                // Quick Grid of expressions
                val emotionsList = listOf("HAPPY", "SAD", "SURPRISED", "THINKING", "EXCITED", "SLEEP")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        emotionsList.take(3).forEach { emo ->
                            Button(
                                onClick = { viewModel.currentEmotion = emo },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (viewModel.currentEmotion == emo) CyberTeal else CyberDark
                                ),
                                border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.weight(1f).height(32.dp).testTag("forced_emotion_$emo")
                            ) {
                                Text(
                                    emo,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (viewModel.currentEmotion == emo) Color.Black else CyberLight
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        emotionsList.drop(3).forEach { emo ->
                            Button(
                                onClick = { viewModel.currentEmotion = emo },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (viewModel.currentEmotion == emo) CyberTeal else CyberDark
                                ),
                                border = BorderStroke(1.dp, CyberTeal.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.weight(1f).height(32.dp).testTag("forced_emotion_$emo")
                            ) {
                                Text(
                                    emo,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (viewModel.currentEmotion == emo) Color.Black else CyberLight
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // CLEAR DATABASE LOGS
                Button(
                    onClick = {
                        viewModel.clearCoreHistory()
                        viewModel.showSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_history_btn")
                ) {
                    Text(
                        "Wipe Syntactic Core Memory",
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Close Button
                TextButton(
                    onClick = { viewModel.showSettingsDialog = false },
                    modifier = Modifier.testTag("close_settings_btn")
                ) {
                    Text("Close Telemetry Screen", color = CyberTeal, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        }
    }
}
