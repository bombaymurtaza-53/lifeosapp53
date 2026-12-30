package com.buraqstudios.lifeos.ui.components

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LifeOsBackground
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

@Composable
fun PasskeyLockScreen(
    userName: String,
    biometricEnabled: Boolean,
    hasPinConfigured: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val context = LocalContext.current

    var pin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val shakeOffset = remember { Animatable(0f) }

    val biometricAvailable = remember(context) {
        val mgr = BiometricManager.from(context)
        val res = mgr.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        res == BiometricManager.BIOMETRIC_SUCCESS
    }

    val launchBiometric: () -> Unit = {
        val activity = context as? FragmentActivity
        if (activity != null && biometricAvailable) {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        haptics?.perform(HapticStyle.SUCCESS, view)
                        onUnlocked()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                        ) {
                            errorText = errString.toString()
                        }
                    }

                    override fun onAuthenticationFailed() {
                        haptics?.perform(HapticStyle.ERROR, view)
                        errorText = "Biometric not recognized. Try again or enter 6-digit PIN."
                    }
                }
            )
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Life OS")
                .setSubtitle("Use Fingerprint or Face Unlock to continue")
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
                .setNegativeButtonText(if (hasPinConfigured) "Use 6-Digit PIN" else "Cancel")
                .build()
            prompt.authenticate(promptInfo)
        }
    }

    LaunchedEffect(biometricEnabled, biometricAvailable) {
        if (biometricEnabled && biometricAvailable) {
            launchBiometric()
        }
    }

    LaunchedEffect(pin) {
        if (pin.length == 6 && hasPinConfigured) {
            if (onVerifyPin(pin)) {
                haptics?.perform(HapticStyle.SUCCESS, view)
                onUnlocked()
            } else {
                haptics?.perform(HapticStyle.ERROR, view)
                errorText = "Incorrect 6-digit PIN"
                pin = ""
                listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, animationSpec = tween(45))
                }
            }
        }
    }

    LifeOsBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(tokens.accent, tokens.accentLight)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Welcome back, $userName",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hasPinConfigured) "Enter your 6-digit passkey PIN or use Biometrics" else "Authenticate with Fingerprint or Face Unlock",
                    fontSize = 13.sp,
                    color = tokens.textMuted,
                    textAlign = TextAlign.Center
                )

                if (hasPinConfigured) {
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.graphicsLayer { translationX = shakeOffset.value },
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(6) { idx ->
                            val filled = idx < pin.length
                            val dotScale by animateFloatAsState(
                                targetValue = if (filled) 1.2f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "pin_dot"
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(if (filled) tokens.accent else tokens.cardBorder)
                            )
                        }
                    }
                }

                errorText?.let { err ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = err,
                        color = tokens.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (hasPinConfigured) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val rows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9")
                        )
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { digit ->
                                    PinPadButton(
                                        label = digit,
                                        onClick = {
                                            haptics?.perform(HapticStyle.SELECTION, view)
                                            errorText = null
                                            if (pin.length < 6) pin += digit
                                        }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (biometricEnabled && biometricAvailable) {
                                PinPadIconButton(
                                    icon = Icons.Rounded.Fingerprint,
                                    tint = tokens.accent,
                                    onClick = {
                                        haptics?.perform(HapticStyle.MEDIUM, view)
                                        launchBiometric()
                                    }
                                )
                            } else {
                                Spacer(Modifier.size(68.dp))
                            }

                            PinPadButton(
                                label = "0",
                                onClick = {
                                    haptics?.perform(HapticStyle.SELECTION, view)
                                    errorText = null
                                    if (pin.length < 6) pin += "0"
                                }
                            )

                            PinPadIconButton(
                                icon = Icons.AutoMirrored.Rounded.Backspace,
                                tint = tokens.textMuted,
                                onClick = {
                                    haptics?.perform(HapticStyle.LIGHT, view)
                                    if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                }
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        haptics?.perform(HapticStyle.MEDIUM, view)
                        launchBiometric()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Icon(Icons.Rounded.Fingerprint, null)
                    Spacer(Modifier.width(10.dp))
                    Text("Unlock with Fingerprint / Face", fontWeight = FontWeight.SemiBold)
                }
            }

            if (biometricEnabled && biometricAvailable && hasPinConfigured) {
                TextButton(
                    onClick = {
                        haptics?.perform(HapticStyle.MEDIUM, view)
                        launchBiometric()
                    }
                ) {
                    Icon(Icons.Rounded.Fingerprint, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Fingerprint or Face Unlock", color = tokens.accent, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PinPadButton(label: String, onClick: () -> Unit) {
    val tokens = LocalLifeOsTokens.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "pad_scale"
    )
    Surface(
        shape = CircleShape,
        color = tokens.pillFill.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, tokens.cardBorder),
        modifier = Modifier
            .size(68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary
            )
        }
    }
}

@Composable
private fun PinPadIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tokens.pillFill.copy(alpha = 0.5f),
        modifier = Modifier.size(68.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        }
    }
}
