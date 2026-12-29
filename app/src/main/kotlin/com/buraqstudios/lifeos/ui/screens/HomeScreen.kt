package com.buraqstudios.lifeos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.model.TaskPriority
import com.buraqstudios.lifeos.model.TransactionType
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.IconBadge
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    state: LifeOsState,
    onOpenTasks: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val todayDate = LocalDate.now()
    val formattedDate = todayDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    val openTasks = state.tasks.filter { !it.isDone }
    val todayStr = todayDate.toString()
    val todayBlocks = state.timeBlocks.filter { it.date == todayStr }

    val currentMonthPrefix = todayStr.substring(0, 7)
    val monthExpenses = state.transactions
        .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonthPrefix) }
        .sumOf { it.amount }
    val monthIncome = state.transactions
        .filter { it.type == TransactionType.INCOME && it.date.startsWith(currentMonthPrefix) }
        .sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Greeting Header + XP Badge
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LIFE, IN BALANCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    color = tokens.textMuted
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Good morning, ${state.profile.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary
                )
                Text(
                    text = "A little clarity for the day ahead.",
                    fontSize = 13.sp,
                    color = tokens.textMuted
                )
            }

            Surface(
                shape = CircleShape,
                color = tokens.pillFill,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.Bolt, null, tint = tokens.accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${state.profile.xp} XP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accent,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }

        // Your priorities card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(Icons.Outlined.Checklist, size = 34.dp, iconSize = 18.dp)
                        Text(
                            text = "Your priorities",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    TextButton(onClick = onOpenTasks) {
                        Text("All tasks", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.accent)
                    }
                }

                Spacer(Modifier.height(8.dp))

                if (openTasks.isEmpty()) {
                    Text(
                        text = "All caught up! Add a new task to stay ahead.",
                        fontSize = 13.sp,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        openTasks.take(4).forEach { task ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tokens.pillFill.copy(alpha = 0.65f),
                                border = BorderStroke(0.5.dp, tokens.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.accent
                                                )
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = task.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.textPrimary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (task.priority == TaskPriority.HIGH) tokens.danger.copy(alpha = 0.12f) else tokens.cardFill
                                    ) {
                                        Text(
                                            text = task.priority.label,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.textMuted,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onOpenTasks,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.pillFill, contentColor = tokens.accent),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Icon(Icons.Outlined.Checklist, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Manage ${openTasks.size} open tasks", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Today's Timetable Preview
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenTimetable) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(Icons.Outlined.Schedule, size = 34.dp, iconSize = 18.dp)
                        Text(
                            text = if (todayBlocks.isEmpty()) "Today's Schedule" else "Today's Schedule (${todayBlocks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.textPrimary
                        )
                    }
                    Text("Plan time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.accent)
                }
                Spacer(Modifier.height(10.dp))
                if (todayBlocks.isEmpty()) {
                    Text(
                        text = "No scheduled blocks today. Tap to plan your time.",
                        fontSize = 13.sp,
                        color = tokens.textMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        todayBlocks.take(3).forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${b.time} · ${b.title}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textPrimary,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Text(b.category, fontSize = 11.sp, color = tokens.textMuted)
                            }
                        }
                    }
                }
            }
        }

        // Daily Journal Card
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenJournal) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconBadge(Icons.Outlined.Book, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Your daily journal", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Capture today, Namaz, attendance, or Hifz & Murajah.",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            }
        }

        // Money this month Card
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenBudget) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(Icons.Outlined.AccountBalanceWallet, size = 34.dp, iconSize = 18.dp)
                        Text("Money this month", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    }
                    Text("Open budget", fontSize = 12.sp, color = tokens.accent, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pillFill.copy(alpha = 0.7f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Expenses", fontSize = 11.sp, color = tokens.textMuted)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "₹${"%.0f".format(monthExpenses)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pillFill.copy(alpha = 0.7f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Income", fontSize = 11.sp, color = tokens.textMuted)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "₹${"%.0f".format(monthIncome)}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.success,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }

        // Need a hand? Assistant Card
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenAssistant) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconBadge(Icons.Outlined.AutoAwesome, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Need a hand?", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            "Speak or type to add tasks, log expenses, or plan your day.",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            }
        }

        Text(
            text = "Life OS · Buraq Studios",
            fontSize = 11.sp,
            color = tokens.textMuted,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 4.dp, bottom = 12.dp)
        )
    }
}
