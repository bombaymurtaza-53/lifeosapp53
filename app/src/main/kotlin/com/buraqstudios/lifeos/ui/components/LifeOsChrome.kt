package com.buraqstudios.lifeos.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.buraqstudios.lifeos.model.AppPalette
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.GradientProgressBar
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LifeOsBackground
import com.buraqstudios.lifeos.ui.theme.LiquidGradientButton
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

enum class BottomTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    TASKS("Tasks", Icons.Rounded.TaskAlt),
    BUDGET("Budget", Icons.Rounded.AccountBalanceWallet),
    ASSISTANT("Ask Buraq", Icons.Rounded.AutoAwesome),
    MORE("More", Icons.Rounded.GridView)
}

@Composable
fun SplashScreen(
    palette: AppPalette = AppPalette.BLUE,
    blackHat: Boolean = false,
    onFinished: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    var startAnim by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.1f,
        animationSpec = tween(durationMillis = 1150),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        kotlinx.coroutines.delay(1300)
        onFinished()
    }

    LifeOsBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LifeOsLogo(
                palette = palette,
                blackHat = blackHat,
                iconSize = 132.dp,
                fontSize = 36.sp,
                showWordmark = false
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Built to Keep You Ahead.",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(24.dp))
            GradientProgressBar(
                progress = progress,
                modifier = Modifier.width(210.dp),
                height = 5.dp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "A little clarity. A fresh start.",
                fontSize = 13.sp,
                color = tokens.textMuted
            )
        }
    }
}

private enum class AuthMode { LOGIN, SIGNUP, FORGOT }

@Composable
fun AuthScreen(
    currentPalette: AppPalette,
    onSelectPalette: (AppPalette) -> Unit,
    onLoginWithEmail: (email: String, password: String) -> String?,
    onCreateAccount: (name: String, email: String, password: String) -> String?,
    onGoogleAuth: (email: String, name: String?, googleSub: String?) -> String?,
    onRequestOtp: (email: String) -> Pair<String?, String?>,
    onVerifyOtpAndReset: (email: String, otp: String, newPassword: String) -> String?
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var resetOtpSent by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showGoogleFallbackSheet by remember { mutableStateOf(false) }
    var googleFallbackEmail by remember { mutableStateOf("") }
    var googleFallbackName by remember { mutableStateOf("") }

    fun launchGoogleAuth() {
        haptics?.perform(HapticStyle.MEDIUM, view)
        errorMsg = null
        scope.launch {
            try {
                // Attempt Android Credential Manager Google Sign-In
                val clientIdRes = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName
                )
                val serverClientId = if (clientIdRes != 0) context.getString(clientIdRes) else ""
                if (serverClientId.isNotBlank()) {
                    val credentialManager = CredentialManager.create(context)
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(serverClientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    val result = credentialManager.getCredential(context, request)
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                        val err = onGoogleAuth(googleCred.id, googleCred.displayName, googleCred.idToken.take(32))
                        if (err != null) {
                            haptics?.perform(HapticStyle.ERROR, view)
                            errorMsg = err
                        } else {
                            haptics?.perform(HapticStyle.SUCCESS, view)
                        }
                        return@launch
                    }
                }
                // Fallback to Google account email sign-in dialog when OAuth Web Client ID is not configured
                googleFallbackEmail = email
                showGoogleFallbackSheet = true
            } catch (_: Exception) {
                googleFallbackEmail = email
                showGoogleFallbackSheet = true
            }
        }
    }

    LifeOsBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LifeOsLogo(
                    palette = currentPalette,
                    blackHat = false,
                    iconSize = 32.dp,
                    fontSize = 19.sp
                )

                Surface(
                    shape = CircleShape,
                    color = tokens.cardFill,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaletteDot(Color(0xFF4C8DFF), currentPalette == AppPalette.BLUE) {
                            haptics?.perform(HapticStyle.SELECTION, view)
                            onSelectPalette(AppPalette.BLUE)
                        }
                        PaletteDot(Color(0xFFD97736), currentPalette == AppPalette.BROWN) {
                            haptics?.perform(HapticStyle.SELECTION, view)
                            onSelectPalette(AppPalette.BROWN)
                        }
                        PaletteDot(Color(0xFFF97066), currentPalette == AppPalette.PEACH) {
                            haptics?.perform(HapticStyle.SELECTION, view)
                            onSelectPalette(AppPalette.PEACH)
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = "YOUR LIFE. A LITTLE LIGHTER.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accent
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildAnnotatedString {
                    append("Space to ")
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append("be you.") }
                },
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.textPrimary
            )

            Spacer(Modifier.height(22.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "auth_mode_anim"
                ) { activeMode ->
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(tokens.accentGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (activeMode) {
                                    AuthMode.LOGIN -> Icons.Rounded.Person
                                    AuthMode.SIGNUP -> Icons.Rounded.PersonAdd
                                    AuthMode.FORGOT -> Icons.Rounded.LockReset
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = when (activeMode) {
                                AuthMode.LOGIN -> "Welcome back."
                                AuthMode.SIGNUP -> "Create fresh workspace."
                                AuthMode.FORGOT -> "Reset via 6-Digit OTP"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (activeMode) {
                                AuthMode.LOGIN -> "Sign in to your private Life OS database."
                                AuthMode.SIGNUP -> "Every new account starts with a fresh, clean database."
                                AuthMode.FORGOT -> "We'll send a 6-digit verification OTP to your device & email."
                            },
                            fontSize = 13.sp,
                            color = tokens.textMuted,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        if (activeMode == AuthMode.SIGNUP) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; errorMsg = null },
                                label = { Text("Full Name") },
                                placeholder = { Text("Your name") },
                                leadingIcon = { Icon(Icons.Rounded.Badge, null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it; errorMsg = null },
                            label = { Text("Email") },
                            placeholder = { Text("you@example.com") },
                            leadingIcon = { Icon(Icons.Rounded.Email, null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (activeMode != AuthMode.FORGOT) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; errorMsg = null },
                                label = { Text("Password") },
                                placeholder = { Text("Minimum 6 characters") },
                                leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        haptics?.perform(HapticStyle.SELECTION, view)
                                        showPassword = !showPassword
                                    }) {
                                        Icon(
                                            if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Toggle password"
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (resetOtpSent) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = {
                                    if (it.length <= 6 && it.all { ch -> ch.isDigit() }) otpCode = it
                                    errorMsg = null
                                },
                                label = { Text("6-Digit OTP") },
                                placeholder = { Text("123456") },
                                leadingIcon = { Icon(Icons.Rounded.Pin, null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it; errorMsg = null },
                                label = { Text("New Password") },
                                placeholder = { Text("Minimum 6 characters") },
                                leadingIcon = { Icon(Icons.Rounded.LockOpen, null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        infoMsg?.let { msg ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.success.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg,
                                    color = tokens.success,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        errorMsg?.let { err ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.danger.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = tokens.danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        LiquidGradientButton(
                            text = when (activeMode) {
                                AuthMode.LOGIN -> "Log in"
                                AuthMode.SIGNUP -> "Create fresh account"
                                AuthMode.FORGOT -> if (resetOtpSent) "Verify OTP & Reset Password" else "Send 6-Digit OTP"
                            },
                            icon = when (activeMode) {
                                AuthMode.LOGIN -> Icons.AutoMirrored.Rounded.Login
                                AuthMode.SIGNUP -> Icons.Rounded.PersonAdd
                                AuthMode.FORGOT -> Icons.Rounded.VerifiedUser
                            },
                            onClick = {
                                errorMsg = null
                                infoMsg = null
                                when (activeMode) {
                                    AuthMode.LOGIN -> {
                                        val err = onLoginWithEmail(email, password)
                                        if (err != null) {
                                            haptics?.perform(HapticStyle.ERROR, view)
                                            errorMsg = err
                                        } else {
                                            haptics?.perform(HapticStyle.SUCCESS, view)
                                        }
                                    }
                                    AuthMode.SIGNUP -> {
                                        val err = onCreateAccount(name, email, password)
                                        if (err != null) {
                                            haptics?.perform(HapticStyle.ERROR, view)
                                            errorMsg = err
                                        } else {
                                            haptics?.perform(HapticStyle.SUCCESS, view)
                                        }
                                    }
                                    AuthMode.FORGOT -> {
                                        if (!resetOtpSent) {
                                            val (err, _) = onRequestOtp(email)
                                            if (err != null) {
                                                haptics?.perform(HapticStyle.ERROR, view)
                                                errorMsg = err
                                            } else {
                                                haptics?.perform(HapticStyle.SUCCESS, view)
                                                resetOtpSent = true
                                                infoMsg = "6-digit OTP sent via Life OS Notification! Check your notification shade."
                                            }
                                        } else {
                                            val err = onVerifyOtpAndReset(email, otpCode, newPassword)
                                            if (err != null) {
                                                haptics?.perform(HapticStyle.ERROR, view)
                                                errorMsg = err
                                            } else {
                                                haptics?.perform(HapticStyle.SUCCESS, view)
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (activeMode != AuthMode.FORGOT) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { launchGoogleAuth() },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, tokens.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.GMobiledata, null, tint = tokens.accent, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Continue with Google", color = tokens.textPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = {
                                haptics?.perform(HapticStyle.LIGHT, view)
                                errorMsg = null
                                infoMsg = null
                                resetOtpSent = false
                                mode = if (activeMode == AuthMode.SIGNUP) AuthMode.LOGIN else AuthMode.SIGNUP
                            }) {
                                Text(
                                    text = if (activeMode == AuthMode.SIGNUP) "Have an account? Log in" else "Create an account",
                                    fontSize = 12.sp,
                                    color = tokens.accent
                                )
                            }
                            TextButton(onClick = {
                                haptics?.perform(HapticStyle.LIGHT, view)
                                errorMsg = null
                                infoMsg = null
                                resetOtpSent = false
                                otpCode = ""
                                newPassword = ""
                                mode = if (activeMode == AuthMode.FORGOT) AuthMode.LOGIN else AuthMode.FORGOT
                            }) {
                                Text(
                                    text = if (activeMode == AuthMode.FORGOT) "Back to login" else "Forgot password?",
                                    fontSize = 12.sp,
                                    color = tokens.textMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "This app is designed by Buraq Studios · Copyright all rights reserved",
                            fontSize = 10.sp,
                            color = tokens.textMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showGoogleFallbackSheet) {
        AlertDialog(
            onDismissRequest = { showGoogleFallbackSheet = false },
            icon = { Icon(Icons.Rounded.AccountCircle, null, tint = tokens.accent, modifier = Modifier.size(32.dp)) },
            title = { Text("Continue with Google", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your Google account details to sign in or create a fresh workspace.",
                        fontSize = 13.sp,
                        color = tokens.textMuted
                    )
                    OutlinedTextField(
                        value = googleFallbackName,
                        onValueChange = { googleFallbackName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = googleFallbackEmail,
                        onValueChange = { googleFallbackEmail = it },
                        label = { Text("Google Email (@gmail.com)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val err = onGoogleAuth(googleFallbackEmail, googleFallbackName.ifBlank { null }, null)
                        if (err != null) {
                            haptics?.perform(HapticStyle.ERROR, view)
                            errorMsg = err
                        } else {
                            haptics?.perform(HapticStyle.SUCCESS, view)
                        }
                        showGoogleFallbackSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                ) {
                    Text("Sign In")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleFallbackSheet = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PaletteDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(if (selected) 20.dp else 16.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun LifeOsTopBar(
    pageTitle: String,
    userInitial: String,
    palette: AppPalette,
    blackHat: Boolean,
    isDark: Boolean,
    showBack: Boolean,
    onBack: () -> Unit,
    onAssistantClick: () -> Unit,
    onSearchClick: () -> Unit,
    onToggleDark: () -> Unit,
    onProfileClick: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current

    Surface(
        color = tokens.cardFill,
        border = BorderStroke(0.5.dp, tokens.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showBack) {
                    IconButton(
                        onClick = {
                            haptics?.perform(HapticStyle.LIGHT, view)
                            onBack()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.textPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                } else {
                    LifeOsLogo(
                        palette = palette,
                        blackHat = blackHat,
                        iconSize = 28.dp,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(tokens.cardBorder)
                    )
                    Spacer(Modifier.width(10.dp))
                }

                Text(
                    text = pageTitle,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics?.perform(HapticStyle.LIGHT, view)
                        onAssistantClick()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, "Assistant", tint = tokens.textMuted, modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = {
                        haptics?.perform(HapticStyle.LIGHT, view)
                        onSearchClick()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Search, "Search", tint = tokens.textMuted, modifier = Modifier.size(20.dp))
                }
                Surface(
                    onClick = {
                        haptics?.perform(HapticStyle.MEDIUM, view)
                        onToggleDark()
                    },
                    shape = CircleShape,
                    color = tokens.pillFill,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Box(modifier = Modifier.padding(6.dp)) {
                        Icon(
                            imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                            contentDescription = "Toggle theme",
                            tint = if (isDark) tokens.accentLight else Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
                Surface(
                    onClick = {
                        haptics?.perform(HapticStyle.LIGHT, view)
                        onProfileClick()
                    },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(tokens.accentGradient)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = userInitial,
                            color = if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LifeOsBottomBar(
    currentTab: BottomTab,
    onSelectTab: (BottomTab) -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = tokens.cardFill,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(tokens.specularTop, tokens.cardBorder, tokens.specularTop.copy(alpha = 0.25f))
                )
            ),
            shadowElevation = if (tokens.isDark) 0.dp else 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        label = "tab_scale"
                    )
                    Surface(
                        onClick = {
                            haptics?.perform(HapticStyle.SELECTION, view)
                            onSelectTab(tab)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) tokens.pillFill else Color.Transparent,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) tokens.accent else tokens.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) tokens.accent else tokens.textMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InAppUpdateDialog(
    versionName: String,
    releaseNotes: String,
    isDownloading: Boolean,
    progress: Float,
    onDownloadAndInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        icon = {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(32.dp))
        },
        title = {
            Text("Life OS v$versionName Available", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(releaseNotes, fontSize = 14.sp, color = tokens.textMuted)
                if (isDownloading) {
                    GradientProgressBar(progress = progress, height = 6.dp)
                    Text(
                        "Downloading update... ${(progress * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadAndInstall,
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isDownloading) "Downloading..." else "Download & Install")
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        }
    )
}
