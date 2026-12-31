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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.model.TaskPriority
import com.buraqstudios.lifeos.model.TransactionType
import com.buraqstudios.lifeos.ui.theme.EditorialStatRing
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.GradientProgressBar
import com.buraqstudios.lifeos.ui.theme.IconBadge
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import com.buraqstudios.lifeos.ui.theme.StaggeredEntrance
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    state: LifeOsState,
    onOpenTasks: () -> Unit,
    onOpenTimetable: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenGoals: () -> Unit = {},
    onOpenShopping: () -> Unit = {}
) {
    val tokens = LocalLifeOsTokens.current
    val todayDate = LocalDate.now()
    val formattedDate = todayDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val openTasks = state.tasks.filter { !it.isDone }
    val doneCount = state.tasks.count { it.isDone }
    val totalCount = state.tasks.size
    val taskProgress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount

    val todayStr = todayDate.toString()
    val todayBlocks = state.timeBlocks.filter { it.date == todayStr }

    val currentMonthPrefix = todayStr.substring(0, 7)
    val monthExpenses = state.transactions
        .filter { it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonthPrefix) }
        .sumOf { it.amount }
    val walletTotal = state.wallets.sumOf { it.balance }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Greeting Header + XP Pill
        StaggeredEntrance(delayMillis = 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedDate.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accent
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$greeting, ${state.profile.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.textPrimary
                    )
                    Text(
                        text = "Calmness, clarity, and intentional focus.",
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
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, null, tint = tokens.accent, modifier = Modifier.size(14.dp))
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
        }

        // BENTO ROW 1: Tasks Ring + Monthly Spend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenTasks
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TASKS", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EditorialStatRing(
                            progress = taskProgress,
                            centerText = "$doneCount/$totalCount",
                            size = 52.dp
                        )
                        Column {
                            Text(
                                text = "${openTasks.size}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text("open", fontSize = 11.sp, color = tokens.textMuted)
                        }
                    }
                }
            }

            GlassCard(
                modifier = Modifier.weight(1f),
                onClick = onOpenBudget
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SPENT THIS MONTH", style = MaterialTheme.typography.labelSmall, color = tokens.textMuted)
                    Text(
                        text = "₹${"%.0f".format(monthExpenses)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.pillFill
                    ) {
                        Text(
                            text = "Wallet ₹${"%.0f".format(walletTotal)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.success,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // HERO CARD: Your Priorities
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconBadge(Icons.Rounded.Checklist, size = 34.dp, iconSize = 18.dp)
                        Text("Your priorities", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    }
                    TextButton(onClick = onOpenTasks) {
                        Text("All tasks", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.accent)
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (openTasks.isEmpty()) {
                    Text(
                        text = "All caught up. Enjoy a calm day.",
                        fontSize = 13.sp,
                        color = tokens.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        openTasks.take(3).forEach { task ->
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
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.accent)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = task.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = task.priority.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // BENTO ROW 2: Today's Schedule + Daily Journal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(modifier = Modifier.weight(1f), onClick = onOpenTimetable) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBadge(Icons.Rounded.Schedule, size = 34.dp, iconSize = 18.dp)
                    Text("Schedule", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text(
                        text = if (todayBlocks.isEmpty()) "No blocks today" else "${todayBlocks.size} blocks (24h)",
                        fontSize = 12.sp,
                        color = tokens.textMuted
                    )
                }
            }

            GlassCard(modifier = Modifier.weight(1f), onClick = onOpenJournal) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBadge(Icons.Rounded.Book, size = 34.dp, iconSize = 18.dp)
                    Text("Journal", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text(
                        text = "Namaz, Hifz & diary",
                        fontSize = 12.sp,
                        color = tokens.textMuted
                    )
                }
            }
        }

        if (state.plugins.goalsEnabled && state.goals.isNotEmpty()) {
            val topGoal = state.goals.firstOrNull { !it.isCompleted } ?: state.goals.first()
            val ratio = (topGoal.currentValue / topGoal.targetValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenGoals) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconBadge(Icons.Rounded.Flag, size = 32.dp, iconSize = 16.dp)
                            Text("Goals (${topGoal.cadence.label})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        }
                        Text("${state.goals.count { it.isCompleted }}/${state.goals.size} done", fontSize = 12.sp, color = tokens.accent, fontWeight = FontWeight.SemiBold)
                    }
                    Text(topGoal.title, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = tokens.textPrimary)
                    GradientProgressBar(progress = ratio, height = 6.dp)
                }
            }
        }

        // LIFE-SMART SHOPPING
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenShopping) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconBadge(Icons.Rounded.LocalOffer, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Life-Smart Shopping", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            "Compare Amazon, Flipkart, Myntra & Meesho to grab the cheapest deal.",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            }
        }

        // ASK BURAQ QUICK ACTION
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenAssistant) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconBadge(Icons.Rounded.AutoAwesome, size = 40.dp, iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Ask Buraq", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(
                            "Speak or type to manage tasks, money, & reminders.",
                            fontSize = 12.sp,
                            color = tokens.textMuted
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}
