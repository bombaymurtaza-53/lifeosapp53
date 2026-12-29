package com.buraqstudios.lifeos.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.AppPalette
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.LifeOsBackground
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

enum class BottomTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Outlined.Home),
    TASKS("Tasks", Icons.Outlined.Checklist),
    BUDGET("Budget", Icons.Outlined.AccountBalanceWallet),
    ASSISTANT("Ask Buraq", Icons.Outlined.AutoAwesome),
    MORE("More", Icons.Rounded.MoreHoriz)
}

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val tokens = LocalLifeOsTokens.current
    var startAnim by remember { mutableStateOf(false) }
    val progress by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.1f,
        animationSpec = tween(durationMillis = 1200),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        kotlinx.coroutines.delay(1350)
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
            Text(
                text = "LIFE OS",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                fontSize = 44.sp,
                letterSpacing = (-1).sp,
                color = tokens.accentDeep
            )
            Text(
                text = "Built to Keep You Ahead.",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textMuted
            )
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(CircleShape),
                color = tokens.accent,
                trackColor = tokens.cardBorder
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
    onLogin: (email: String, name: String?) -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    var mode by remember { mutableStateOf(AuthMode.LOGIN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("bombaymurtaza@gmail.com") }
    var password by remember { mutableStateOf("••••••••") }
    var showPassword by remember { mutableStateOf(false) }
    var resetSent by remember { mutableStateOf(false) }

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
            // Masthead with wordmark + colour theme dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "LIFE OS",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = tokens.accent
                    )
                    Text(
                        text = "Built to Keep You Ahead.",
                        fontSize = 10.sp,
                        color = tokens.textMuted
                    )
                }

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
                            onSelectPalette(AppPalette.BLUE)
                        }
                        PaletteDot(Color(0xFFD97736), currentPalette == AppPalette.BROWN) {
                            onSelectPalette(AppPalette.BROWN)
                        }
                        PaletteDot(Color(0xFFF97066), currentPalette == AppPalette.PEACH) {
                            onSelectPalette(AppPalette.PEACH)
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "YOUR LIFE. A LITTLE LIGHTER.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.accentLight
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
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(tokens.pillFill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = null,
                            tint = tokens.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Welcome back."
                            AuthMode.SIGNUP -> "Begin your next chapter."
                            AuthMode.FORGOT -> "Find your way back."
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Step into a calmer, more intentional day."
                            AuthMode.SIGNUP -> "Create your account. Make room for what matters."
                            AuthMode.FORGOT -> "Enter your email address to receive a 6-digit verification code."
                        },
                        fontSize = 13.sp,
                        color = tokens.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    if (mode == AuthMode.SIGNUP) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Name") },
                            placeholder = { Text("Your name") },
                            leadingIcon = { Icon(Icons.Outlined.Person, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        placeholder = { Text("you@example.com") },
                        leadingIcon = { Icon(Icons.Outlined.Email, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mode != AuthMode.FORGOT) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            placeholder = { Text("Enter your password") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (resetSent && mode == AuthMode.FORGOT) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Verification code sent to $email.",
                            color = tokens.success,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (mode == AuthMode.FORGOT) {
                                resetSent = true
                            } else {
                                onLogin(email, if (mode == AuthMode.SIGNUP) name else null)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = when (mode) {
                                AuthMode.LOGIN -> "Log in"
                                AuthMode.SIGNUP -> "Create account"
                                AuthMode.FORGOT -> "Send verification code"
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White
                        )
                    }

                    if (mode != AuthMode.FORGOT) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onLogin(email, "Murtaza Pvt") },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tokens.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.AccountCircle, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Continue with Google", color = tokens.textPrimary)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            resetSent = false
                            mode = if (mode == AuthMode.SIGNUP) AuthMode.LOGIN else AuthMode.SIGNUP
                        }) {
                            Text(
                                text = if (mode == AuthMode.SIGNUP) "Have an account? Log in" else "Create an account",
                                fontSize = 12.sp,
                                color = tokens.accent
                            )
                        }
                        TextButton(onClick = {
                            resetSent = false
                            mode = if (mode == AuthMode.FORGOT) AuthMode.LOGIN else AuthMode.FORGOT
                        }) {
                            Text(
                                text = if (mode == AuthMode.FORGOT) "Back to login" else "Forgot password?",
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
    isDark: Boolean,
    showBack: Boolean,
    onBack: () -> Unit,
    onAssistantClick: () -> Unit,
    onSearchClick: () -> Unit,
    onToggleDark: () -> Unit,
    onProfileClick: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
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
                    IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = tokens.textPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                } else {
                    Column {
                        Text(
                            text = "LIFE OS",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            letterSpacing = (-0.5).sp,
                            color = tokens.accentDeep
                        )
                        Text(
                            text = "Built to Keep You Ahead.",
                            fontSize = 8.sp,
                            color = tokens.textMuted
                        )
                    }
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
                IconButton(onClick = onAssistantClick, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.ChatBubbleOutline, "Assistant", tint = tokens.textMuted, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onSearchClick, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Search, "Search", tint = tokens.textMuted, modifier = Modifier.size(20.dp))
                }
                Surface(
                    onClick = onToggleDark,
                    shape = CircleShape,
                    color = tokens.pillFill,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Box(modifier = Modifier.padding(6.dp)) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.DarkMode else Icons.Outlined.WbSunny,
                            contentDescription = "Toggle theme",
                            tint = if (isDark) tokens.accentLight else Color(0xFFD97706),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(2.dp))
                Surface(
                    onClick = onProfileClick,
                    shape = CircleShape,
                    color = tokens.accent,
                    modifier = Modifier.size(30.dp)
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
        Surface(
            color = tokens.cardFill,
            border = BorderStroke(0.5.dp, tokens.cardBorder),
            shadowElevation = if (tokens.isDark) 0.dp else 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) tokens.pillFill else Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) tokens.accent else tokens.textMuted,
                                modifier = Modifier.size(22.dp)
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
                    LinearProgressIndicator(
                        progress = { progress },
                        color = tokens.accent,
                        trackColor = tokens.pillFill,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )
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
