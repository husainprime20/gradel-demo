package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.logic.DigitalInkManager
import com.example.logic.LogType
import com.example.logic.MathSolver
import com.example.logic.VortexLog
import com.example.logic.VortexLogManager
import com.example.ui.components.AmbientBackground
import com.example.ui.components.DrawingCanvas
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun MainScreen() {
    var initError by remember { mutableStateOf<String?>(null) }
    var digitalInkManager by remember { mutableStateOf<DigitalInkManager?>(null) }
    var isInitializing by remember { mutableStateOf(true) }
    
    if (initError != null) {
        Box(Modifier.fillMaxSize().background(Color.Black).padding(16.dp), contentAlignment = Alignment.Center) {
            Text("INITIALIZATION ERROR:\n$initError", color = Color.White)
        }
        return
    }

    LaunchedEffect(Unit) {
        try {
            digitalInkManager = withContext(Dispatchers.IO) {
                DigitalInkManager()
            }
            isInitializing = false
        } catch (e: Throwable) {
            initError = "Manager Crash: ${e.message}\n${e.stackTraceToString()}"
            isInitializing = false
        }
    }

    if (isInitializing) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Color.White.copy(alpha = 0.3f))
                Spacer(Modifier.height(16.dp))
                Text("VORTEX ENGINE STARTING...", color = Color.Gray, letterSpacing = 2.sp)
            }
        }
        return
    }

    val manager = digitalInkManager
    if (manager == null) return

    val isModelDownloaded by manager.isModelDownloaded.collectAsState()
    val isDownloading by manager.isDownloading.collectAsState()
    val haptic = LocalHapticFeedback.current

    var transcription by remember { mutableStateOf("") }
    var solvedResult by remember { mutableStateOf("") }
    var lastInk by remember { mutableStateOf<Ink?>(null) }
    var isSolving by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var canvasClearTrigger by remember { mutableIntStateOf(0) }
    val logs by VortexLogManager.logs.collectAsState()

    // Logic to solve when transcription changes
    LaunchedEffect(transcription) {
        if (transcription.isNotEmpty()) {
            isSolving = true
            val result = withContext(Dispatchers.Default) {
                MathSolver.solve(transcription)
            }
            if (result.isNotEmpty()) {
                solvedResult = result
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            isSolving = false
        }
    }

    // Timer for 500ms pause
    LaunchedEffect(lastInk) {
        lastInk?.let {
            delay(500)
            manager.recognize(it) { text ->
                transcription = text
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0D15))) {
        // Simple diagnostic indicator
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "VORTEX",
                color = Color.White,
                letterSpacing = 8.sp,
                style = MaterialTheme.typography.labelSmall
            )
        }

        AmbientBackground()

        if (!isModelDownloaded) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App Logo
                GlassCard(
                    modifier = Modifier.size(100.dp).padding(bottom = 16.dp),
                    cornerRadius = 50.dp,
                    backgroundColor = Color.White.copy(alpha = 0.03f),
                    borderColor = Color.White.copy(alpha = 0.1f)
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.img_app_icon),
                        contentDescription = "Vortex Logo",
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentScale = ContentScale.Fit,
                        alpha = 0.8f
                    )
                }

                GlassCard(
                    modifier = Modifier.padding(16.dp),
                    cornerRadius = 32.dp,
                    backgroundColor = Color.White.copy(alpha = 0.05f),
                    borderColor = Color.White.copy(alpha = 0.15f)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Setup Engine",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "Initialize the locally-hosted\nmath recognition model.",
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            color = Color.White.copy(alpha = 0.6f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(40.dp))
                        Button(
                            onClick = { 
                                VortexLogManager.log("Download initiation triggered", LogType.INFO)
                                manager.downloadModel() 
                            },
                            enabled = !isDownloading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0D0D15)
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.height(64.dp).fillMaxWidth()
                        ) {
                            if (isDownloading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Download Model")
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        TextButton(
                            onClick = { showLogs = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "View System Logs",
                                color = Color.White.copy(alpha = 0.4f),
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.weight(0.1f))

                // App Title
                Text(
                    text = "VORTEX BY VOID",
                    fontSize = 12.sp,
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.4f),
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Main Canvas Panel
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.6f),
                    cornerRadius = 32.dp,
                    backgroundColor = Color.White.copy(alpha = 0.08f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DrawingCanvas(
                            onInkChanged = { lastInk = it },
                            onStrokeStarted = { isSolving = true },
                            onStrokeEnded = { isSolving = false },
                            clearTrigger = canvasClearTrigger
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showLogs = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "Logs",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    IconButton(
                        onClick = { 
                            transcription = ""
                            solvedResult = ""
                            canvasClearTrigger++
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            VortexLogManager.log("Canvas cleared", LogType.INFO)
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    IconButton(
                        onClick = { showInfo = true },
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Info",
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                androidx.compose.animation.AnimatedVisibility(
                    visible = solvedResult.isNotEmpty() || transcription.isNotEmpty(),
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn()
                ) {
                    GlassCard(
                        modifier = Modifier
                            .padding(bottom = 32.dp)
                            .height(80.dp)
                            .fillMaxWidth(),
                        cornerRadius = 40.dp,
                        backgroundColor = Color.White.copy(alpha = 0.15f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (solvedResult.isNotEmpty()) solvedResult else transcription,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = if (solvedResult.isEmpty()) 2.sp else 0.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Log Overlay
    AnimatedVisibility(
        visible = showLogs,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .pointerInput(Unit) {
                    detectTapGestures { showLogs = false }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.6f)
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
                cornerRadius = 0.dp,
                backgroundColor = Color.DarkGray.copy(alpha = 0.95f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SYSTEM LOGS",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                        IconButton(onClick = { showLogs = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(logs) { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = log.timestamp,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.4f),
                                    modifier = Modifier.width(80.dp)
                                )
                                Text(
                                    text = log.message,
                                    fontSize = 13.sp,
                                    color = when (log.type) {
                                        LogType.SUCCESS -> Color(0xFF81C784)
                                        LogType.ERROR -> Color(0xFFE57373)
                                        LogType.RECOGNITION -> Color(0xFF64B5F6)
                                        else -> Color.White.copy(alpha = 0.8f)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.1f),
                                thickness = 0.5.dp
                            )
                        }
                    }
                }
            }
        }
    }

    // Info Overlay
    AnimatedVisibility(
        visible = showInfo,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .pointerInput(Unit) {
                    detectTapGestures { showInfo = false }
                },
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .padding(32.dp)
                    .fillMaxWidth()
                    .wrapContentHeight(),
                cornerRadius = 32.dp,
                backgroundColor = Color.Black.copy(alpha = 0.8f),
                borderColor = Color.White.copy(alpha = 0.2f)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "VORTEX",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Advanced Handwritten Math Engine",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        "Made by void",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "vighneshpagar19821@protonmail.com",
                        fontSize = 13.sp,
                        color = Color.Cyan.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Button(
                        onClick = { showInfo = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.05f)),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text("Dismiss", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 32.dp,
    backgroundColor: Color = Color(0x33FFFFFF),
    borderColor: Color = Color(0x66FFFFFF),
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tilt")
    val tiltX by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tiltX"
    )
    val tiltY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tiltY"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .blur(radius = 2.dp) // Experimental slight blur for frosting effect
            .border(0.5.dp, borderColor, RoundedCornerShape(cornerRadius))
    ) {
        content()
    }
}
