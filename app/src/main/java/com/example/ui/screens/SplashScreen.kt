package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(onAnimationComplete: () -> Unit) {
    // 1. Color Palette Definitions matching User's SVG exactly
    val splashCoral = Color(0xFFE8633A)
    val splashCoralLight = Color(0xFFF07A52)
    val splashCoralDark = Color(0xFFC84E28)
    val splashBg = Color(0xFFF8F5F2)
    val splashTextDark = Color(0xFF1A1A1A)
    val splashTextMid = Color(0xFF8A8A8A)
    val splashGlow = Color(0xFFE8633A).copy(alpha = 0.35f)

    // 2. Animatable states for precise timeline choreography
    val ambientScale = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.6f) }
    val logoTranslateY = remember { Animatable(20f) }

    val textAlpha = remember { Animatable(0f) }
    val textTranslateY = remember { Animatable(16f) }

    val loaderAlpha = remember { Animatable(0f) }
    val loaderProgress = remember { Animatable(0f) }

    // 3. Infinite Transition animations for continuous ambient pulse and glow
    val infiniteTransition = rememberInfiniteTransition(label = "splash_infinite")
    
    // Pulse animation for the soft glow around the logo icon
    val glowPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse_scale"
    )
    val glowPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse_alpha"
    )

    // Floating animation for the leaf inside the icon
    val leafFloatY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leaf_float"
    )

    // Scanning animation for AI scan line on the leaf
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = EaseInOut),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_line"
    )

    // 4. Chronological timeline orchestrator
    LaunchedEffect(Unit) {
        // 0.3s Delay: Ambient expands
        delay(300)
        launch {
            ambientScale.animateTo(1f, animationSpec = tween(1200, easing = FastOutSlowInEasing))
        }

        // 0.5s Delay: Logo reveals
        delay(200) // 300 + 200 = 500ms
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1.0f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            logoTranslateY.animateTo(0f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        }

        // 1.0s Delay: Title text reveals
        delay(500) // 500 + 500 = 1000ms
        launch {
            textAlpha.animateTo(1f, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }
        launch {
            textTranslateY.animateTo(0f, animationSpec = tween(800, easing = FastOutSlowInEasing))
        }

        // 1.4s Delay: Progress loader track fades in
        delay(400) // 1000 + 400 = 1400ms
        launch {
            loaderAlpha.animateTo(1f, animationSpec = tween(500, easing = LinearEasing))
        }

        // 1.5s Delay: Progress loader fill sweeps
        delay(100) // 1400 + 100 = 1500ms
        launch {
            loaderProgress.animateTo(1f, animationSpec = tween(1800, easing = FastOutSlowInEasing))
        }

        // Wait to finish total transition smoothly
        delay(1200) // 1500 + 1200 = 2700ms total elapsed
        onAnimationComplete()
    }

    // 5. User Interface layout structure
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBg)
            .testTag("splash_screen_container"),
        contentAlignment = Alignment.Center
    ) {
        // Decorative Soft Radial Ambient Blob
        Box(
            modifier = Modifier
                .size(320.dp)
                .scale(ambientScale.value)
                .alpha(ambientScale.value * 0.15f)
                .blur(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(splashCoral, Color.Transparent),
                        center = Offset.Unspecified
                    )
                )
        )

        // Stage containing Logo, Text block, and Loader
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Logo Container with soft pulsing glows
            Box(
                modifier = Modifier
                    .offset(y = logoTranslateY.value.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value),
                contentAlignment = Alignment.Center
            ) {
                // Secondary outer soft ring
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .scale(glowPulseScale * 0.95f)
                        .alpha(glowPulseAlpha * 0.4f)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(splashCoral.copy(alpha = 0.08f), Color.Transparent)
                            )
                        )
                )

                // Soft glow ring
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(glowPulseScale)
                        .alpha(glowPulseAlpha)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(splashGlow, Color.Transparent)
                            )
                        )
                )

                // App Icon (Rounded square with linear gradient fill & shadows)
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(splashCoralLight, splashCoral, splashCoralDark),
                                start = Offset(0f, 0f),
                                end = Offset(250f, 250f)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Shimmer specular overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.15f), Color.Transparent),
                                    center = Offset(30f, 30f),
                                    radius = 120f
                                )
                            )
                    )

                    // Leaf SVG drawing mapped to vector paths
                    Canvas(
                        modifier = Modifier
                            .size(58.dp)
                            .offset(y = leafFloatY.dp)
                    ) {
                        val scaleX = size.width / 58f
                        val scaleY = size.height / 58f

                        // Bottom bowl/cup shape
                        val bowlPath = Path().apply {
                            moveTo(14f * scaleX, 36f * scaleY)
                            quadraticTo(29f * scaleX, 48f * scaleY, 44f * scaleX, 36f * scaleY)
                        }
                        drawPath(
                            path = bowlPath,
                            color = Color.White,
                            style = Stroke(width = 4f * scaleX, cap = StrokeCap.Round)
                        )

                        // Left leaf path
                        val leftLeafPath = Path().apply {
                            moveTo(29f * scaleX, 34f * scaleY)
                            quadraticTo(18f * scaleX, 26f * scaleY, 20f * scaleX, 14f * scaleY)
                            quadraticTo(20f * scaleX, 14f * scaleY, 29f * scaleX, 22f * scaleY)
                            close()
                        }
                        drawPath(
                            path = leftLeafPath,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        // Right leaf path
                        val rightLeafPath = Path().apply {
                            moveTo(29f * scaleX, 34f * scaleY)
                            quadraticTo(40f * scaleX, 26f * scaleY, 38f * scaleX, 14f * scaleY)
                            quadraticTo(38f * scaleX, 14f * scaleY, 29f * scaleX, 22f * scaleY)
                            close()
                        }
                        drawPath(
                            path = rightLeafPath,
                            color = Color.White.copy(alpha = 0.9f)
                        )

                        // Center stem dot
                        drawCircle(
                            color = Color.White,
                            radius = 4f * scaleX,
                            center = Offset(29f * scaleX, 18f * scaleY)
                        )

                        // Floating AI scanner line on the leaf
                        val lineY = (14f + (36f - 14f) * scanProgress) * scaleY
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.8f), Color.Transparent)
                            ),
                            start = Offset(16f * scaleX, lineY),
                            end = Offset(42f * scaleX, lineY),
                            strokeWidth = 2f * scaleY,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Text block (Scale + Fade reveal)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = textTranslateY.value.dp)
                    .alpha(textAlpha.value)
            ) {
                // Main Title with "AI" in Coral, rest in Dark Charcoal
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = splashCoral, fontWeight = FontWeight.Bold)) {
                            append("AI")
                        }
                        withStyle(style = SpanStyle(color = splashTextDark, fontWeight = FontWeight.Bold)) {
                            append(" Calorie Tracker")
                        }
                    },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Tagline text
                Text(
                    text = "EAT SMART · LIVE WELL",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = splashTextMid,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Loading bar wrapper
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .alpha(loaderAlpha.value),
                contentAlignment = Alignment.CenterStart
            ) {
                // Loader track background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(splashCoral.copy(alpha = 0.15f))
                )

                // Loader progress fill
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = loaderProgress.value)
                        .height(2.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(splashCoralLight, splashCoral)
                            )
                        )
                )
            }
        }
    }
}
