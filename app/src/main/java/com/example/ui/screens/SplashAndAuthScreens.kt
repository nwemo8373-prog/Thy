package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.auth.LocalAuthStore
import com.example.core.firebase.FirebaseAvailability
import com.example.core.firebase.onGoogleSignInClicked
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixCardElevated
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixRed
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import kotlinx.coroutines.delay

@Composable
fun CinematicSplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
) {
    val logoAlpha = remember { Animatable(0f) }
    val handsetScale = remember { Animatable(0.75f) }
    val wave1 = remember { Animatable(0f) }
    val wave2 = remember { Animatable(0f) }
    val wave3 = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        logoAlpha.animateTo(1f, animationSpec = tween(450, easing = FastOutSlowInEasing))
        handsetScale.animateTo(1.08f, animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        handsetScale.animateTo(1.0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
        wave1.animateTo(1f, animationSpec = tween(420))
        wave2.animateTo(1f, animationSpec = tween(420))
        wave3.animateTo(1f, animationSpec = tween(420))
        delay(350L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(420)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CallixBlack)
                .clickable(onClick = onFinished),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.alpha(logoAlpha.value),
            ) {
                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        listOf(
                            wave1.value to 0.34f,
                            wave2.value to 0.43f,
                            wave3.value to 0.52f,
                        ).forEach { (progress, maxFraction) ->
                            if (progress > 0f) {
                                val radius = size.minDimension * maxFraction * progress
                                drawCircle(
                                    color = ElectricBlue.copy(alpha = (1f - progress * 0.72f) * 0.55f),
                                    radius = radius,
                                    center = center,
                                    style = Stroke(width = 3.dp.toPx()),
                                )
                            }
                        }
                        if (wave1.value > 0.1f) {
                            drawArc(
                                color = ElectricBlue.copy(alpha = wave1.value),
                                startAngle = -72f,
                                sweepAngle = 62f,
                                useCenter = false,
                                topLeft = Offset(center.x - 44.dp.toPx(), center.y - 54.dp.toPx()),
                                size = Size(92.dp.toPx(), 92.dp.toPx()),
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        if (wave2.value > 0.1f) {
                            drawArc(
                                color = CyanGlow.copy(alpha = wave2.value),
                                startAngle = -76f,
                                sweepAngle = 68f,
                                useCenter = false,
                                topLeft = Offset(center.x - 56.dp.toPx(), center.y - 66.dp.toPx()),
                                size = Size(116.dp.toPx(), 116.dp.toPx()),
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .scale(handsetScale.value)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(0xFF0B0B0D))
                            .border(1.dp, Color(0xFF232329), RoundedCornerShape(26.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Phone,
                            contentDescription = "Callix Emblem",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Callix",
                    style = MaterialTheme.typography.displayLarge,
                    color = CallixTextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Call. Video. Protect.",
                    style = MaterialTheme.typography.titleMedium,
                    color = CallixTextSecondary,
                )
            }
        }
    }
}

@Composable
fun CallixAuthScreen(
    localAuthStore: LocalAuthStore,
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseAvailable = remember(context) { FirebaseAvailability.isFirebaseAvailable(context) }
    val hasWebClientId = remember(context) { !FirebaseAvailability.getGoogleWebClientId(context).isNullOrBlank() }
    val cloudGoogleReady = firebaseAvailable && hasWebClientId

    // 0 = Sign In, 1 = Create Account
    var authTab by remember { mutableIntStateOf(0) }
    var fullName by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val pulseTransition = rememberInfiniteTransition(label = "auth_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "glow_alpha",
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ElectricBlue,
        unfocusedBorderColor = CallixSeparator,
        focusedTextColor = CallixTextPrimary,
        unfocusedTextColor = CallixTextPrimary,
        focusedLabelColor = ElectricBlue,
        unfocusedLabelColor = CallixTextSecondary,
        cursorColor = ElectricBlue,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF041428),
                        CallixBlack,
                        CallixBlack,
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CallixBlack)
                    .border(1.5.dp, ElectricBlue.copy(alpha = glowAlpha), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.callix_logo),
                    contentDescription = "Callix Logo",
                    modifier = Modifier.size(72.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Welcome to Callix",
                style = MaterialTheme.typography.headlineMedium,
                color = CallixTextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Sign in with Google for Cloud Sync, create a local Callix account, or continue offline anytime.",
                style = MaterialTheme.typography.bodyMedium,
                color = CallixTextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))

            // Cloud status indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (cloudGoogleReady) CallixGreen.copy(alpha = 0.12f) else CallixAmber.copy(alpha = 0.12f))
                    .border(
                        0.6.dp,
                        if (cloudGoogleReady) CallixGreen.copy(alpha = 0.35f) else CallixAmber.copy(alpha = 0.35f),
                        RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (cloudGoogleReady) Icons.Filled.CloudQueue else Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = if (cloudGoogleReady) CallixGreen else CallixAmber,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (cloudGoogleReady) {
                        "Firebase Cloud Ready · Google Sign-In & AI active"
                    } else {
                        "Local Build Mode · Add google-services.json for Cloud Sync, or use Local Account / Offline below."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (cloudGoogleReady) CallixGreen else CallixAmber,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Segmented Sign In / Create Account Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CallixCard)
                    .border(0.6.dp, CallixSeparator, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CallixCardElevated)
                        .padding(4.dp),
                ) {
                    listOf("Sign In", "Create Account").forEachIndexed { idx, label ->
                        val selected = authTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) ElectricBlue else Color.Transparent)
                                .clickable {
                                    authTab = idx
                                    errorMessage = null
                                }
                                .padding(vertical = 10.dp)
                                .testTag(if (idx == 0) "auth_tab_signin" else "auth_tab_register"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else CallixTextSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }

                if (authTab == 1) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_name_input"),
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Phone Number (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_phone_input"),
                    )
                }

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("Email or Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_identifier_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Toggle password",
                                tint = CallixTextSecondary,
                            )
                        }
                    },
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CallixRed,
                    )
                }

                Button(
                    onClick = {
                        errorMessage = null
                        val res = if (authTab == 1) {
                            localAuthStore.registerAccount(
                                displayName = fullName,
                                phoneNumber = phoneNumber,
                                identifier = identifier,
                                password = password,
                            )
                        } else {
                            localAuthStore.signIn(
                                identifier = identifier,
                                password = password,
                            )
                        }
                        if (res.isSuccess) {
                            onAuthSuccess()
                        } else {
                            errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Authentication failed"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("local_auth_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = if (authTab == 1) Icons.Filled.PersonAdd else Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (authTab == 1) "Create Local Account" else "Sign In Locally",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (cloudGoogleReady) {
                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            },
                        )
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.Black,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CloudQueue,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sign in with Google (Cloud Sync)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            OutlinedButton(
                onClick = {
                    errorMessage = null
                    localAuthStore.continueOfflineGuest()
                    onAuthSuccess()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("offline_guest_button"),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, CallixSeparator),
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = CallixTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue Offline (No Account Needed)",
                    style = MaterialTheme.typography.labelLarge,
                    color = CallixTextPrimary,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Local accounts & offline data stay stored privately on your device.",
                style = MaterialTheme.typography.labelMedium,
                color = CallixTextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
