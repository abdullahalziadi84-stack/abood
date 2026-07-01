package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodel.NutriViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: NutriViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val googleSignInLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            if (account != null) {
                val idToken = account.idToken
                if (idToken != null) {
                    val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(idToken, null)
                    com.google.firebase.auth.FirebaseAuth.getInstance()
                        .signInWithCredential(credential)
                        .addOnSuccessListener { authResult ->
                            val firebaseUser = authResult.user
                            val uid = firebaseUser?.uid ?: ""
                            val email = firebaseUser?.email ?: ""
                            val displayName = firebaseUser?.displayName
                            val photoUrl = firebaseUser?.photoUrl?.toString()
                            viewModel.signInWithGoogleAccount(uid, email, displayName, photoUrl)
                        }
                        .addOnFailureListener { e ->
                            android.util.Log.e("LoginScreen", "Firebase Auth credential sign-in failed: ${e.message}", e)
                            android.widget.Toast.makeText(context, "Firebase auth sign-in failed: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                } else {
                    android.widget.Toast.makeText(context, "Failed to retrieve Google ID Token", android.widget.Toast.LENGTH_SHORT).show()
                }
            } else {
                android.widget.Toast.makeText(context, "Failed to retrieve Google account info", android.widget.Toast.LENGTH_SHORT).show()
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            android.util.Log.e("GoogleSignIn_DEBUG", "=== SIGN IN FAILED ===")
            android.util.Log.e("GoogleSignIn_DEBUG", "Status code: ${e.statusCode}")
            android.util.Log.e("GoogleSignIn_DEBUG", "Message: ${e.message}")
            android.util.Log.e("GoogleSignIn_DEBUG", "Status: ${e.status}")
            android.util.Log.e("GoogleSignIn", "ApiException Error code: ${e.statusCode}", e)
            android.widget.Toast.makeText(context, "Error code: " + e.statusCode + " - " + e.message, android.widget.Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            android.util.Log.e("LoginScreen", "Google Sign-In General Exception: ${e.message}", e)
            android.widget.Toast.makeText(context, "Google Sign-In failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val isAuthenticating by viewModel.isAuthenticating.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val authSuccessMessage by viewModel.authSuccessMessage.collectAsState()

    var isSignUpMode by remember { mutableStateOf(false) }
    
    // Form Inputs
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }

    // Local Validation State
    var localError by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    // Smoothly clear local errors and reset viewModel states on switching mode
    LaunchedEffect(isSignUpMode) {
        localError = null
        viewModel.resetAuthSuccess()
        viewModel.clearAuthError()
    }

    LaunchedEffect(nameInput, emailInput, passwordInput, confirmPasswordInput) {
        localError = null
        viewModel.resetAuthSuccess()
    }

    val activeError = localError ?: authError

    // --- Entrance animations ---
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        animateIn = true
    }

    val logoAlpha by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = EaseOutCubic),
        label = "logoAlpha"
    )
    val logoTranslationY by animateFloatAsState(
        targetValue = if (animateIn) 0f else -25f,
        animationSpec = tween(durationMillis = 700, easing = EaseOutCubic),
        label = "logoTranslationY"
    )

    val formAlpha by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 700, delayMillis = 150, easing = EaseOutCubic),
        label = "formAlpha"
    )
    val formTranslationY by animateFloatAsState(
        targetValue = if (animateIn) 0f else 35f,
        animationSpec = tween(durationMillis = 700, delayMillis = 150, easing = EaseOutCubic),
        label = "formTranslationY"
    )

    // --- Interactive 3D Parallax Drift & Tilt ---
    var dragX by remember { mutableStateOf(0f) }
    var dragY by remember { mutableStateOf(0f) }

    val animatedDragX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "dragX"
    )
    val animatedDragY by animateFloatAsState(
        targetValue = dragY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "dragY"
    )

    // Gentle floating loop
    val infiniteTransition = rememberInfiniteTransition(label = "IdleFloat")
    val driftX by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(4500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftX"
    )
    val driftY by infiniteTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftY"
    )

    val finalTiltX = animatedDragX + driftX
    val finalTiltY = animatedDragY + driftY

    // Pulse transition for the logo ambient ring
    val pulseTransition = rememberInfiniteTransition(label = "LogoPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFF0F0F0F) // Premium pure dark background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragX = (dragX + dragAmount.y * 0.12f).coerceIn(-12f, 12f)
                            dragY = (dragY - dragAmount.x * 0.12f).coerceIn(-12f, 12f)
                        },
                        onDragEnd = {
                            dragX = 0f
                            dragY = 0f
                        },
                        onDragCancel = {
                            dragX = 0f
                            dragY = 0f
                        }
                    )
                }
        ) {
            // --- Custom Sci-Fi Grid and Ambient Mesh Background ---
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -finalTiltY * 2f
                        translationY = finalTiltX * 2f
                    }
            ) {
                // Background linear gradient #0F0F0F -> #0A0A0A
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF0F0F0F), Color(0xFF050505))
                    )
                )

                // Top-right premium coral radial glow (80% 10%)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE8633A).copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.8f, size.height * 0.1f),
                        radius = size.width * 0.7f
                    ),
                    center = Offset(size.width * 0.8f, size.height * 0.1f),
                    radius = size.width * 0.7f
                )

                // Bottom-left coral radial glow (10% 80%)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE8633A).copy(alpha = 0.06f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.8f),
                        radius = size.width * 0.5f
                    ),
                    center = Offset(size.width * 0.1f, size.height * 0.8f),
                    radius = size.width * 0.5f
                )

                // High-precision Grid Lines Overlay
                val gridSpacing = 32.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.025f)
                
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                    x += gridSpacing
                }

                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += gridSpacing
                }
            }

            // --- Slide down Spring-Ease Error Toast ---
            AnimatedVisibility(
                visible = activeError != null,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                ) + fadeIn(animationSpec = tween(300)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(animationSpec = tween(200)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .zIndex(50f)
            ) {
                ErrorToast(
                    message = activeError ?: "",
                    onDismiss = {
                        localError = null
                        viewModel.clearAuthError()
                    }
                )
            }

            // --- Main Content Scrollable Layer ---
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(36.dp))

                // --- 1. Logo Section (Icon + App Name + Tagline) ---
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = logoAlpha
                            translationY = logoTranslationY * density
                        }
                ) {
                    // Logo Box with Animated Outer Pulse Ring
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Pulse Ring
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                    alpha = pulseAlpha
                                }
                                .clip(RoundedCornerShape(26.dp))
                                .background(Color(0xFFE8633A).copy(alpha = 0.08f))
                                .border(1.dp, Color(0xFFE8633A).copy(alpha = 0.2f), RoundedCornerShape(26.dp))
                        )

                        // Main Logo Container
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFFF07A52), Color(0xFFE8633A), Color(0xFFC84E28))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Custom Vector Leaf Leaflet Logo
                            Canvas(modifier = Modifier.size(38.dp)) {
                                val scaleX = size.width / 58f
                                val scaleY = size.height / 58f
                                
                                val smilePath = Path().apply {
                                    moveTo(14f * scaleX, 38f * scaleY)
                                    quadraticTo(29f * scaleX, 50f * scaleY, 44f * scaleX, 38f * scaleY)
                                }
                                drawPath(
                                    path = smilePath,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 4f * scaleX,
                                        cap = StrokeCap.Round
                                    )
                                )

                                val leftLeafPath = Path().apply {
                                    moveTo(29f * scaleX, 36f * scaleY)
                                    quadraticTo(18f * scaleX, 28f * scaleY, 20f * scaleX, 16f * scaleY)
                                    quadraticTo(20f * scaleX, 16f * scaleY, 29f * scaleX, 24f * scaleY)
                                    close()
                                }
                                drawPath(
                                    path = leftLeafPath,
                                    color = Color.White.copy(alpha = 0.95f)
                                )

                                val rightLeafPath = Path().apply {
                                    moveTo(29f * scaleX, 36f * scaleY)
                                    quadraticTo(40f * scaleX, 28f * scaleY, 38f * scaleX, 16f * scaleY)
                                    quadraticTo(38f * scaleX, 16f * scaleY, 29f * scaleX, 24f * scaleY)
                                    close()
                                }
                                drawPath(
                                    path = rightLeafPath,
                                    color = Color.White.copy(alpha = 0.95f)
                                )

                                drawCircle(
                                    color = Color.White,
                                    radius = 4.5f * scaleX,
                                    center = Offset(29f * scaleX, 20f * scaleY)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "AI ",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = Color(0xFFE8633A),
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "Calorie Tracker",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                    }

                    Text(
                        text = "YOUR FOOD, DECODED BY AI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF888888),
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(40.dp))

                // --- 2. Form Section ---
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = formAlpha
                            translationY = formTranslationY * density
                        }
                ) {
                    Text(
                        text = if (isSignUpMode) "Create an Account" else "Welcome Back",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = (-0.8).sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (isSignUpMode) "Sign up to track your food and activity logs" else "Sign in to your account",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF888888),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 28.dp)
                    )

                    // Error Box Fallback inside card if not using toast, but Toast is primary.
                    // We'll show Firebase success feedback elegantly inside form
                    AnimatedVisibility(
                        visible = authSuccessMessage != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF2DC48C).copy(alpha = 0.12f))
                                .border(BorderStroke(1.dp, Color(0xFF2DC48C).copy(alpha = 0.3f)), RoundedCornerShape(14.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2DC48C)
                                )
                                Text(
                                    text = authSuccessMessage ?: "",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // In Sign Up Mode: Full Name Input
                    AnimatedVisibility(
                        visible = isSignUpMode,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        DarkPremiumInput(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = "Full Name",
                            placeholder = "John Doe",
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF555555)) },
                            testTag = "auth_name_input"
                        )
                    }

                    // Email Address Input
                    DarkPremiumInput(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = "Email address",
                        placeholder = "demo@nutrifit.ai",
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF555555)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        testTag = "auth_email_input"
                    )

                    // Password Input
                    DarkPremiumInput(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = "Password",
                        placeholder = "••••••••••••",
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF555555)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color(0xFF555555)
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        testTag = "auth_password_input"
                    )

                    // In Sign Up Mode: Confirm Password
                    AnimatedVisibility(
                        visible = isSignUpMode,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        DarkPremiumInput(
                            value = confirmPasswordInput,
                            onValueChange = { confirmPasswordInput = it },
                            label = "Confirm Password",
                            placeholder = "••••••••••••",
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF555555)) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            testTag = "auth_confirm_password_input"
                        )
                    }

                    // Remember Me & Forgot Password Row (Only in login mode)
                    if (!isSignUpMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 22.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Custom checkbox wrapper matching HTML layout
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { rememberMe = !rememberMe }
                            ) {
                                Checkbox(
                                    checked = rememberMe,
                                    onCheckedChange = { rememberMe = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color(0xFFE8633A),
                                        uncheckedColor = Color(0xFF555555),
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .size(24.dp)
                                        .testTag("remember_me_checkbox")
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Remember me",
                                    fontSize = 13.sp,
                                    color = Color(0xFF888888),
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text(
                                text = "Forgot password?",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF07A52),
                                modifier = Modifier
                                    .clickable {
                                        localError = "A reset link has been simulated for your account."
                                    }
                                    .testTag("forgot_password_button")
                            )
                        }
                    }

                    // Primary Sign In / Sign Up Button with Gradient & Spring Press Scale
                    val buttonInteractionSource = remember { MutableInteractionSource() }
                    val isButtonPressed by buttonInteractionSource.collectIsPressedAsState()
                    val buttonScale by animateFloatAsState(
                        targetValue = if (isButtonPressed) 0.97f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                        label = "buttonScale"
                    )

                    Button(
                        onClick = {
                            if (isSignUpMode) {
                                if (nameInput.isBlank()) {
                                    localError = "Please enter your name."
                                } else if (!emailInput.contains("@") || !emailInput.contains(".")) {
                                    localError = "Please enter a valid email address."
                                } else if (passwordInput.length < 6) {
                                    localError = "Password must be at least 6 characters."
                                } else if (passwordInput != confirmPasswordInput) {
                                    localError = "Passwords do not match."
                                } else {
                                    viewModel.signUpWithEmail(nameInput, emailInput, passwordInput)
                                }
                            } else {
                                if (!emailInput.contains("@") || !emailInput.contains(".")) {
                                    localError = "Please enter a valid email address."
                                } else if (passwordInput.length < 6) {
                                    localError = "Password must be at least 6 characters."
                                } else {
                                    viewModel.signInWithEmail(emailInput, passwordInput)
                                }
                            }
                        },
                        enabled = !isAuthenticating,
                        interactionSource = buttonInteractionSource,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent, // Managed by gradient
                            disabledContainerColor = Color(0xFFE8633A).copy(alpha = 0.5f)
                        ),
                        contentPadding = PaddingValues(0.dp), // Clear padding to let gradient fill completely
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFF07A52), Color(0xFFE8633A), Color(0xFFC84E28))
                                )
                            )
                            .testTag("auth_primary_button")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isAuthenticating) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            } else {
                                Text(
                                    text = if (isSignUpMode) "Sign Up" else "Sign In",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Switch Mode Toggle Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSignUpMode) "Already have an account?" else "Don't have an account?",
                            fontSize = 13.sp,
                            color = Color(0xFF888888)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSignUpMode) "Log In" else "Create one",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF07A52),
                            modifier = Modifier
                                .clickable { isSignUpMode = !isSignUpMode }
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                                .testTag("auth_mode_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- "or continue with" Section ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = Color(0xFF2E2E2E))
                        Text(
                            text = "or continue with",
                            fontSize = 12.sp,
                            color = Color(0xFF444444),
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), thickness = 1.dp, color = Color(0xFF2E2E2E))
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // --- Google & Apple Social Login Buttons ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Google Button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF242424))
                                .border(1.dp, Color(0xFF2E2E2E), RoundedCornerShape(14.dp))
                                .clickable(enabled = !isAuthenticating) {
                                    try {
                                        try {
                                            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                                        } catch (fe: Exception) {
                                            android.util.Log.d("LoginScreen", "Firebase Auth signOut ignored/uninitialized: ${fe.message}")
                                        }
                                        val webClientId = "129834643086-valamkflndgg4kpe6cltrnf02ghc7v69.apps.googleusercontent.com"
                                        val gso = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                                            .requestEmail()
                                            .requestProfile()
                                            .requestIdToken(webClientId)
                                            .build()
                                        val googleSignInClient = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(context, gso)
                                        // Force account picker: signOut and revokeAccess MUST be completed before launching sign-in intent
                                        googleSignInClient.signOut().addOnCompleteListener {
                                            googleSignInClient.revokeAccess().addOnCompleteListener {
                                                try {
                                                    googleSignInLauncher.launch(googleSignInClient.signInIntent)
                                                } catch (e2: Exception) {
                                                    android.util.Log.e("LoginScreen", "Error launching Google intent: ${e2.message}")
                                                    viewModel.setAuthError("Failed to launch Google Sign-In: ${e2.message}")
                                                }
                                            }
                                        }
                                    } catch (e: Exception) {
                                        android.util.Log.e("LoginScreen", "Google Sign-In initialization failed: ${e.message}")
                                        viewModel.setAuthError("Google Sign-In initialization failed: ${e.message}")
                                    }
                                }
                                .testTag("google_login_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                GoogleLogoIcon(modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Google",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }
                        }

                        // Apple Button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF242424))
                                .border(1.dp, Color(0xFF2E2E2E), RoundedCornerShape(14.dp))
                                .clickable(enabled = !isAuthenticating) { viewModel.signInWithApple() }
                                .testTag("apple_login_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                AppleLogoIcon(modifier = Modifier.size(16.dp), tint = Color.White, cutoutColor = Color(0xFF242424))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Apple",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // --- Quick-fill demo account button at bottom ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(BorderStroke(1.dp, Color(0xFF2E2E2E)), RoundedCornerShape(12.dp))
                            .clickable {
                                emailInput = "demo@nutrifit.ai"
                                passwordInput = "password123"
                                isSignUpMode = false
                            }
                            .testTag("demo_quick_fill_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = Color(0xFFE8633A),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Quick-fill demo account",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF888888)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun DarkPremiumInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    testTag: String = ""
) {
    var isFocused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF888888),
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color(0xFF444444), fontSize = 15.sp) },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF242424),
                unfocusedContainerColor = Color(0xFF242424),
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                cursorColor = Color(0xFFE8633A),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .onFocusChanged { isFocused = it.isFocused }
                .graphicsLayer {
                    if (isFocused) {
                        shadowElevation = 10.dp.toPx()
                    }
                }
                .border(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) Color(0xFFE8633A) else Color(0xFF2E2E2E),
                    shape = RoundedCornerShape(14.dp)
                )
        )
    }
}

@Composable
fun ErrorToast(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF1E0A0A).copy(alpha = 0.95f),
                        Color(0xFF280F0A).copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.dp, Color(0xFFDC3030).copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Red Icon circle
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFFDC3030)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "!",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sign-in failed",
                color = Color(0xFFFF6B6B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                color = Color(0xFFAA7070),
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 14.sp
            )
        }

        // Close button
        Text(
            text = "×",
            color = Color(0xFF555555),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable { onDismiss() }
                .padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun GoogleLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val cx = width / 2
        val cy = height / 2
        val radius = width / 2

        // Draw Google arcs/bars using direct drawing coordinates
        // Red sector
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = true
        )
        // Yellow sector
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = true
        )
        // Green sector
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 90f,
            useCenter = true
        )
        // Blue sector
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 315f,
            sweepAngle = 90f,
            useCenter = true
        )

        // Draw overlay inner white circle to create G shape ring
        drawCircle(
            color = Color(0xFF242424), // Matches the button background for transparent cutout!
            radius = radius * 0.55f,
            center = Offset(cx, cy)
        )

        // Draw horizontal blue bar in the middle
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(cx, cy - radius * 0.15f),
            size = androidx.compose.ui.geometry.Size(radius * 0.95f, radius * 0.3f)
        )

        // Clean background color wedge cutout for Google "G" gap
        drawArc(
            color = Color(0xFF242424), // Matches the button background
            startAngle = 325f,
            sweepAngle = 45f,
            useCenter = true
        )
    }
}

@Composable
fun AppleLogoIcon(modifier: Modifier = Modifier, tint: Color = Color.White, cutoutColor: Color = Color(0xFF242424)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2
        val cy = h * 0.58f

        // Draw Apple bite-body shapes
        drawCircle(
            color = tint,
            radius = w * 0.28f,
            center = Offset(cx - w * 0.14f, cy)
        )
        drawCircle(
            color = tint,
            radius = w * 0.28f,
            center = Offset(cx + w * 0.14f, cy)
        )

        // Draw top indent
        drawCircle(
            color = tint,
            radius = w * 0.22f,
            center = Offset(cx, cy - h * 0.12f)
        )

        // Draw bite cutout on the right
        drawCircle(
            color = cutoutColor,
            radius = w * 0.18f,
            center = Offset(cx + w * 0.38f, cy - h * 0.05f)
        )

        // Leaf shape
        drawArc(
            color = tint,
            startAngle = 210f,
            sweepAngle = 100f,
            useCenter = true,
            topLeft = Offset(cx - w * 0.12f, cy - h * 0.55f),
            size = androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.35f)
        )
    }
}
