package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * RobotFace handles rendering of the digital EMO-style LED faceplate.
 * High-fidelity graphics with ambient breathing, smart looking around, blinking, and emotion-specific eye shapes.
 */
@Composable
fun RobotFace(
    emotion: String, // HAPPY, SAD, SURPRISED, THINKING, EXCITED, SLEEP
    isListening: Boolean = false,
    listeningVolume: Float = 0f,
    modifier: Modifier = Modifier
) {
    // Current coordinate shift for looking around
    var lookOffsetX by remember { mutableStateOf(0f) }
    var lookOffsetY by remember { mutableStateOf(0f) }

    // Blinking trigger state
    var isBlinking by remember { mutableStateOf(false) }

    // Periodically look around and blink
    LaunchedEffect(emotion) {
        if (emotion == "SLEEP") {
            lookOffsetX = 0f
            lookOffsetY = 0f
            return@LaunchedEffect
        }
        while (true) {
            // Wait some random time
            delay((2000..6000).random().toLong())
            // Brief blink
            isBlinking = true
            delay(120)
            isBlinking = false

            // Maybe shift eye focus
            if (emotion != "THINKING") {
                if ((0..10).random() > 6) {
                    lookOffsetX = (-25..25).random().toFloat()
                    lookOffsetY = (-10..15).random().toFloat()
                } else {
                    lookOffsetX = 0f
                    lookOffsetY = 0f
                }
            }
        }
    }

    // Thinking state specific looking shift (looking up and right)
    LaunchedEffect(emotion) {
        if (emotion == "THINKING") {
            // Animate eyes looking up and thinking
            lookOffsetX = 15f
            lookOffsetY = -20f
        }
    }

    // Breathing pulse scale
    val infiniteTransition = rememberInfiniteTransition(label = "face_breathing")
    val breathingValue by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    // Scanning line offset for thinking state
    val scanOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_offset"
    )

    // Speaking/Listening micro-vibes
    val speakingVolumeBonus = if (isListening) listeningVolume * 0.15f else 0f
    val scaleX = breathingValue + speakingVolumeBonus
    val scaleY = if (isBlinking) 0.05f else (breathingValue + speakingVolumeBonus)

    // Base glowing colors determined by emotion
    val neonColor = when (emotion.uppercase()) {
        "HAPPY" -> Color(0xFF00FFCC) // Emerald Teal
        "SAD" -> Color(0xFF3399FF) // Cyan Melancholy
        "SURPRISED" -> Color(0xFFFFB300) // Amber Surprise
        "THINKING" -> Color(0xFFCC66FF) // Purple processor
        "EXCITED" -> Color(0xFFFF2277) // Shocking Pink
        "SLEEP" -> Color(0xFF1E3F66) // Soft low-dim Blue
        else -> Color(0xFF00FFCC)
    }

    Box(
        modifier = modifier
            .padding(16.dp)
            .sizeIn(minWidth = 280.dp, minHeight = 220.dp, maxWidth = 400.dp, maxHeight = 300.dp)
            .aspectRatio(1.5f)
            .clip(RoundedCornerShape(32.dp))
            .border(
                width = 3.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.25f),
                        Color.Black.copy(alpha = 0.8f),
                        neonColor.copy(alpha = 0.6f)
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF141F36),
                        Color(0xFF080D1A)
                    ),
                    center = Offset.Unspecified
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Futuristic grid background on faceplate
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Draw digital micro grid dots for sci-fi details
                    val dotSpacing = 30f
                    val rows = (size.height / dotSpacing).toInt()
                    val cols = (size.width / dotSpacing).toInt()
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            drawCircle(
                                color = Color(0xFF1E2F4D).copy(alpha = 0.4f),
                                radius = 1.5f,
                                center = Offset(c * dotSpacing, r * dotSpacing)
                            )
                        }
                    }
                }
        ) {
            val width = size.width
            val height = size.height

            // Core faceplate spacing calculations
            val eyeSpacing = width * 0.25f
            val eyeCenterY = height * 0.45f + lookOffsetY
            val leftEyeCenterX = (width / 2) - eyeSpacing + lookOffsetX
            val rightEyeCenterX = (width / 2) + eyeSpacing + lookOffsetX

            val baseEyeSize = width * 0.09f

            // DRAW EYE FUNCTION
            fun drawDigitalEye(centerX: Float, isLeft: Boolean) {
                val currentCenter = Offset(centerX, eyeCenterY)

                when (emotion.uppercase()) {
                    "HAPPY" -> {
                        // Smiley upward crescent
                        val path = Path().apply {
                            val sizeHorizontal = baseEyeSize * 1.1f
                            val sizeVertical = baseEyeSize * 0.9f
                            moveTo(centerX - sizeHorizontal, eyeCenterY + sizeVertical * 0.2f)
                            quadraticTo(
                                centerX, eyeCenterY - sizeVertical * 0.8f,
                                centerX + sizeHorizontal, eyeCenterY + sizeVertical * 0.2f
                            )
                        }
                        // Glow shadow effect
                        drawPath(
                            path = path,
                            color = neonColor.copy(alpha = 0.35f),
                            style = Stroke(width = 18f * scaleX, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                        drawPath(
                            path = path,
                            color = neonColor,
                            style = Stroke(width = 8f * scaleX, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                        // Add little sparkling dynamic LED dots
                        drawCircle(
                            color = Color.White,
                            radius = 3f * scaleX,
                            center = Offset(centerX, eyeCenterY - baseEyeSize * 0.3f)
                        )
                    }

                    "SAD" -> {
                        // Drooping downward crescent with micro teardrop for left/right
                        val path = Path().apply {
                            val sizeHorizontal = baseEyeSize * 1.0f
                            val sizeVertical = baseEyeSize * 0.9f
                            moveTo(centerX - sizeHorizontal, eyeCenterY - sizeVertical * 0.2f)
                            quadraticTo(
                                centerX, eyeCenterY + sizeVertical * 1.2f * scaleY,
                                centerX + sizeHorizontal, eyeCenterY - sizeVertical * 0.2f
                            )
                        }
                        drawPath(
                            path = path,
                            color = neonColor.copy(alpha = 0.35f),
                            style = Stroke(width = 16f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                        drawPath(
                            path = path,
                            color = neonColor,
                            style = Stroke(width = 7f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )

                        // If left eye, draw small tear drop moving down occasionally
                        if (isLeft) {
                            val tearOffset = (System.currentTimeMillis() % 2500) / 2500f
                            if (tearOffset < 0.8f) {
                                drawCircle(
                                    color = Color(0xFF66B2FF),
                                    radius = 4f,
                                    center = Offset(centerX - 10f, eyeCenterY + baseEyeSize * 0.5f + (tearOffset * 45f))
                                )
                            }
                        }
                    }

                    "SURPRISED" -> {
                        // Wide round glowing circles
                        val outerRadius = baseEyeSize * 1.15f * scaleX
                        val innerRadius = baseEyeSize * 0.65f * scaleX

                        // Glow layers
                        drawCircle(
                            color = neonColor.copy(alpha = 0.25f),
                            radius = outerRadius + 8f,
                            center = currentCenter,
                            style = Stroke(width = 6f)
                        )
                        drawCircle(
                            color = neonColor,
                            radius = outerRadius,
                            center = currentCenter,
                            style = Stroke(width = 6f)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = innerRadius,
                            center = currentCenter
                        )
                    }

                    "THINKING" -> {
                        // Concentric rotating-like ellipses
                        val eyeR = baseEyeSize * scaleY
                        // Drawing processing dashes
                        for (i in 0 until 6) {
                            val angle = (System.currentTimeMillis() / 400.0 + i * (60.0)).toFloat()
                            val angleRad = Math.toRadians(angle.toDouble())
                            val pointX = centerX + cos(angleRad).toFloat() * eyeR
                            val pointY = eyeCenterY + sin(angleRad).toFloat() * eyeR
                            drawCircle(
                                color = neonColor,
                                radius = 7f * scaleX,
                                center = Offset(pointX, pointY)
                            )
                        }
                        // Tiny dot inside center
                        drawCircle(
                            color = Color.White,
                            radius = 4f,
                            center = currentCenter
                        )
                    }

                    "EXCITED" -> {
                        // Star shape drawn with Paths
                        val starPath = Path().apply {
                            val outer = baseEyeSize * 1.3f * scaleX
                            val inner = baseEyeSize * 0.5f * scaleX
                            val points = 5
                            var angle = -Math.PI / 2
                            val inc = Math.PI / points
                            for (step in 0 until points * 2) {
                                val r = if (step % 2 == 0) outer else inner
                                val px = centerX + cos(angle).toFloat() * r
                                val py = eyeCenterY + sin(angle).toFloat() * r
                                if (step == 0) moveTo(px, py) else lineTo(px, py)
                                angle += inc
                            }
                            close()
                        }
                        // Glow shadow
                        drawPath(
                            path = starPath,
                            color = neonColor.copy(alpha = 0.3f)
                        )
                        drawPath(
                            path = starPath,
                            color = neonColor,
                            style = Stroke(width = 6f)
                        )
                        // Innermost star flare
                        drawCircle(
                            color = Color.White,
                            radius = 6f,
                            center = currentCenter
                        )
                    }

                    "SLEEP" -> {
                        // Closed flat dim neon line representation
                        val halfLen = baseEyeSize * 0.9f
                        val yOffset = eyeCenterY + 10f
                        // Outer low glow
                        drawLine(
                            color = neonColor.copy(alpha = 0.4f),
                            start = Offset(centerX - halfLen, yOffset),
                            end = Offset(centerX + halfLen, yOffset),
                            strokeWidth = 14f * scaleY,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        // Core dim lead
                        drawLine(
                            color = neonColor,
                            start = Offset(centerX - halfLen, yOffset),
                            end = Offset(centerX + halfLen, yOffset),
                            strokeWidth = 5f * scaleY,
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }
            }

            // Draw left and right eyes
            drawDigitalEye(leftEyeCenterX, isLeft = true)
            drawDigitalEye(rightEyeCenterX, isLeft = false)

            // Dynamic futuristic HUD widgets on the side
            // 1. Digital status scanning bar
            val scanY = height * scanOffset
            drawLine(
                color = neonColor.copy(alpha = 0.15f),
                start = Offset(20f, scanY),
                end = Offset(width - 20f, scanY),
                strokeWidth = 3f
            )

            // 2. Corner wireframe bracket panels
            val bSize = 25f
            val bOffset = 20f
            // Top Left
            drawRect(
                color = neonColor.copy(alpha = 0.3f),
                topLeft = Offset(bOffset, bOffset),
                size = Size(bSize, 4f)
            )
            drawRect(
                color = neonColor.copy(alpha = 0.3f),
                topLeft = Offset(bOffset, bOffset),
                size = Size(4f, bSize)
            )
            // Bottom Right
            drawRect(
                color = neonColor.copy(alpha = 0.3f),
                topLeft = Offset(width - bOffset - bSize, height - bOffset),
                size = Size(bSize, 4f)
            )
            drawRect(
                color = neonColor.copy(alpha = 0.3f),
                topLeft = Offset(width - bOffset, height - bOffset - bSize),
                size = Size(4f, bSize)
            )

            // 3. Mini status panels showing diagnostic wave graphs or numeric codes
            // Draw small horizontal lines at the bottom centering
            if (emotion != "SLEEP") {
                val batteryWidth = 30f
                val batteryHeight = 15f
                val battX = width - 60f
                val battY = 25f
                // Outline
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.3f),
                    topLeft = Offset(battX, battY),
                    size = Size(batteryWidth, batteryHeight),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 2f)
                )
                // Inside fill (95% charged standard)
                drawRect(
                    color = Color(0xFF4CAF50),
                    topLeft = Offset(battX + 4f, battY + 4f),
                    size = Size(batteryWidth - 8f, batteryHeight - 8f)
                )

                // Memory core indicator
                val coreX = 40f
                val coreY = 32f
                drawCircle(
                    color = if (isListening) Color.Red else Color(0xFF4CAF50),
                    radius = 4f,
                    center = Offset(coreX, coreY)
                )
            }
        }
    }
}
