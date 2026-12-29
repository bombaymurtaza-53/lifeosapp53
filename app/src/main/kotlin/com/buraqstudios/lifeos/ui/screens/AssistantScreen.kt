package com.buraqstudios.lifeos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.IconBadge
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

@Composable
fun AssistantScreen(
    state: LifeOsState,
    onSendMessage: (String) -> Unit,
    onStartVoiceCommand: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    var input by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Summary of money transactions",
        "What are my priorities?",
        "Today's schedule",
        "Add 500₹ wada paav party for 7 people"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Outlined.AutoAwesome, size = 38.dp, iconSize = 20.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Ask Buraq", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                    Text("Smart voice & productivity assistant", fontSize = 11.sp, color = tokens.textMuted)
                }
            }
            FilledTonalIconButton(onClick = onStartVoiceCommand) {
                Icon(Icons.Rounded.Mic, "Speak to Buraq", tint = tokens.accent)
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { prompt ->
                SuggestionChip(
                    onClick = { onSendMessage(prompt) },
                    label = { Text(prompt, fontSize = 12.sp) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.chatMessages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (msg.isUser) tokens.accent else tokens.cardFill,
                        border = if (msg.isUser) null else BorderStroke(1.dp, tokens.cardBorder),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text(
                                text = msg.text,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = if (msg.isUser) {
                                    if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White
                                } else tokens.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = msg.timestamp,
                                fontSize = 10.sp,
                                color = if (msg.isUser) Color.White.copy(alpha = 0.7f) else tokens.textMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onStartVoiceCommand) {
                    Icon(Icons.Rounded.Mic, "Voice input", tint = tokens.accent)
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask Buraq or tap Mic...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        onSendMessage(input)
                        input = ""
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = tokens.accent)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        "Send",
                        tint = if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White
                    )
                }
            }
        }
    }
}
