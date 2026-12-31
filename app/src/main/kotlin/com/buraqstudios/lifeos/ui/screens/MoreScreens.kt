package com.buraqstudios.lifeos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.*
import com.buraqstudios.lifeos.ui.components.GlassyCalendarCard
import com.buraqstudios.lifeos.ui.components.GlassyRulerTimePicker
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.GradientProgressBar
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LiquidGradientButton
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import com.buraqstudios.lifeos.viewmodel.FocusMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

enum class MoreSubScreen(val title: String, val subtitle: String, val icon: ImageVector) {
    MENU("More", "All Life OS modules", Icons.Rounded.GridView),
    SHOPPING("Smart Shopping", "Cheapest deals across Amazon, Flipkart, Myntra & Meesho", Icons.Rounded.LocalOffer),
    JOURNAL("Journal", "Your diary, photos and daily trackers", Icons.AutoMirrored.Rounded.MenuBook),
    PLUGINS("Plugins & Goals", "Daily, weekly, monthly & yearly goals + trackers", Icons.Rounded.Extension),
    TIMETABLE("Timetable", "Plan time blocks and reminders", Icons.Rounded.CalendarMonth),
    HEALTH("Health", "Sleep, workouts and meals", Icons.Rounded.Favorite),
    REPORTS("Reports", "Review progress and export", Icons.Rounded.Assessment),
    FOCUS("Focus Studio", "Timer and focus sessions", Icons.Rounded.Headphones),
    PROFILE("Profile", "Security, haptics, theme & notifications", Icons.Rounded.Settings)
}

@Composable
fun MoreHubScreen(onSelectSubScreen: (MoreSubScreen) -> Unit) {
    val tokens = LocalLifeOsTokens.current
    val items = listOf(
        MoreSubScreen.SHOPPING,
        MoreSubScreen.JOURNAL,
        MoreSubScreen.PLUGINS,
        MoreSubScreen.TIMETABLE,
        MoreSubScreen.HEALTH,
        MoreSubScreen.REPORTS,
        MoreSubScreen.FOCUS,
        MoreSubScreen.PROFILE
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("More", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
        items.forEach { screen ->
            GlassCard(onClick = { onSelectSubScreen(screen) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(shape = RoundedCornerShape(12.dp), color = tokens.pillFill, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(screen.icon, null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(screen.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = tokens.textPrimary)
                            Text(screen.subtitle, fontSize = 12.sp, color = tokens.textMuted)
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.textMuted)
                }
            }
        }
    }
}

@Composable
fun JournalScreen(
    state: LifeOsState,
    onSaveJournal: (String, String, String, String) -> Unit,
    onToggleAttendance: (String) -> Unit,
    onToggleNamaz: (String, String) -> Unit,
    onAddHifz: (String, String, Int, Int, Int, Int, String, String) -> Unit,
    onOpenPlugins: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val dateStr = selectedDate.toString()
    val entry = state.journalEntries[dateStr] ?: JournalEntry(dateStr)

    var dayType by remember(dateStr) { mutableStateOf(entry.dayType) }
    var title by remember(dateStr) { mutableStateOf(entry.title) }
    var notes by remember(dateStr) { mutableStateOf(entry.notes) }

    // Hifz form
    var practiceType by remember { mutableStateOf("New memorization") }
    var progress by remember { mutableStateOf("Practising") }
    var surah by remember { mutableStateOf("1") }
    var fromAyah by remember { mutableStateOf("1") }
    var toAyah by remember { mutableStateOf("7") }
    var juz by remember { mutableStateOf("1") }
    var hifzNotes by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Journal", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            TextButton(onClick = onOpenPlugins) {
                Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Customize", fontSize = 12.sp)
            }
        }

        // Calendar card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, null)
                    }
                    Text(
                        "${currentMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${currentMonth.year}",
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronRight, null)
                    }
                }
                val daysInMonth = currentMonth.lengthOfMonth()
                val rows = (1..daysInMonth).chunked(7)
                rows.forEach { week ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        week.forEach { day ->
                            val d = currentMonth.atDay(day)
                            val isSel = d == selectedDate
                            Surface(
                                onClick = { selectedDate = d },
                                shape = CircleShape,
                                color = if (isSel) tokens.accent else Color.Transparent,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "$day",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSel) Color.White else tokens.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Day Entry
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${selectedDate.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }} ${selectedDate.dayOfMonth} ${selectedDate.month.name.lowercase().replaceFirstChar { it.uppercase() }}", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.plugins.customDayTypes.forEach { dt ->
                        FilterChip(
                            selected = dayType == dt,
                            onClick = { dayType = dt },
                            label = { Text(dt, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Daily reflection / notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onSaveJournal(dateStr, dayType, title, notes) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Journal Entry") }
            }
        }

        if (state.plugins.attendanceEnabled) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Attendance", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                        Text(if (entry.attendanceMarked) "Present recorded" else "Not marked today", fontSize = 12.sp, color = tokens.textMuted)
                    }
                    Button(
                        onClick = { onToggleAttendance(dateStr) },
                        colors = ButtonDefaults.buttonColors(containerColor = if (entry.attendanceMarked) tokens.success else tokens.accent),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(if (entry.attendanceMarked) "Recorded ✓" else "+ Record attendance", fontSize = 12.sp) }
                }
            }
        }

        if (state.plugins.namazEnabled) {
            val prayers = listOf("Fajr", "Zuhr", "Asr", "Maghrib", "Isha")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Namaz Tracker", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        prayers.forEach { p ->
                            val checked = entry.namazCompleted.contains(p)
                            FilterChip(
                                selected = checked,
                                onClick = { onToggleNamaz(dateStr, p) },
                                label = { Text(p, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        }

        if (state.plugins.hifzEnabled) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Qur'an Hifz & Murajah", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("New memorization", "Murajah").forEach { pt ->
                            FilterChip(selected = practiceType == pt, onClick = { practiceType = pt }, label = { Text(pt, fontSize = 11.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = surah, onValueChange = { surah = it }, label = { Text("Surah #") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(value = juz, onValueChange = { juz = it }, label = { Text("Juz") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = fromAyah, onValueChange = { fromAyah = it }, label = { Text("From ayah") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        OutlinedTextField(value = toAyah, onValueChange = { toAyah = it }, label = { Text("To ayah") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    OutlinedTextField(value = hifzNotes, onValueChange = { hifzNotes = it }, label = { Text("Notes / next revision") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onAddHifz(
                                practiceType,
                                progress,
                                surah.toIntOrNull() ?: 1,
                                fromAyah.toIntOrNull() ?: 1,
                                toAyah.toIntOrNull() ?: 7,
                                juz.toIntOrNull() ?: 1,
                                hifzNotes,
                                dateStr
                            )
                            hifzNotes = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Record practice") }
                }
            }
        }
    }
}

@Composable
fun PluginsScreen(
    state: LifeOsState,
    onTogglePlugin: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onAddCustomDayType: (String) -> Unit,
    onRemoveCustomDayType: (String) -> Unit = {},
    onAddGoal: (String, GoalCadence, Float, String, String, String, String, Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onIncrementGoal: (String, Float) -> Unit = { _, _ -> },
    onDeleteGoal: (String) -> Unit = {},
    onOpenJournal: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current

    var customName by remember { mutableStateOf("") }
    var goalTitle by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("1") }
    var goalUnit by remember { mutableStateOf("times") }
    var goalCadence by remember { mutableStateOf(GoalCadence.DAILY) }
    var goalFilter by remember { mutableStateOf<GoalCadence?>(null) }
    var goalTargetDate by remember { mutableStateOf(LocalDate.now()) }
    var goalTargetTime by remember { mutableStateOf(LocalTime.of(9, 0)) }
    var goalRemindVoice by remember { mutableStateOf(true) }
    var showGoalPickers by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Plugins & Goals", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            TextButton(onClick = onOpenJournal) { Text("Open journal", fontSize = 12.sp) }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Your daily toolkit", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text("Turn on trackers and Goal Setting. Their records appear across your Journal and Home dashboard.", fontSize = 12.sp, color = tokens.textMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.plugins.goalsEnabled, onCheckedChange = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        onTogglePlugin(null, null, null, it)
                    })
                    Text("Goal Setting (Daily / Weekly / Monthly / Yearly)", color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.plugins.attendanceEnabled, onCheckedChange = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        onTogglePlugin(it, null, null, null)
                    })
                    Text("Attendance", color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.plugins.namazEnabled, onCheckedChange = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        onTogglePlugin(null, it, null, null)
                    })
                    Text("Namaz", color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.plugins.hifzEnabled, onCheckedChange = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        onTogglePlugin(null, null, it, null)
                    })
                    Text("Qur'an Hifz & Murajah", color = tokens.textPrimary)
                }
            }
        }

        if (state.plugins.goalsEnabled) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Flag, null, tint = tokens.accent, modifier = Modifier.size(20.dp))
                            Text("Goal Setting", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        }
                        TextButton(
                            onClick = {
                                haptics?.perform(HapticStyle.LIGHT, view)
                                showGoalPickers = !showGoalPickers
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (showGoalPickers) "Collapse Calendar" else "Live Calendar & Time",
                                fontSize = 11.sp,
                                color = tokens.accent
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GoalCadence.entries.forEach { cad ->
                            FilterChip(
                                selected = goalCadence == cad,
                                onClick = {
                                    haptics?.perform(HapticStyle.SELECTION, view)
                                    goalCadence = cad
                                    goalTargetDate = when (cad) {
                                        GoalCadence.DAILY -> LocalDate.now()
                                        GoalCadence.WEEKLY -> LocalDate.now().plusDays(7)
                                        GoalCadence.MONTHLY -> LocalDate.now().plusMonths(1)
                                        GoalCadence.YEARLY -> LocalDate.now().plusYears(1)
                                    }
                                    showGoalPickers = true
                                },
                                label = { Text(cad.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it },
                        label = { Text("Goal title (e.g. Read 20 pages, Save ₹5000)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = goalTarget,
                            onValueChange = { goalTarget = it },
                            label = { Text("Target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalUnit,
                            onValueChange = { goalUnit = it },
                            label = { Text("Unit (pages, hrs, ₹)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    if (showGoalPickers) {
                        val goalMarkedDates = remember(state.goals) {
                            state.goals.mapNotNull { runCatching { LocalDate.parse(it.targetDate) }.getOrNull() }.toSet()
                        }
                        GlassyCalendarCard(
                            selectedDate = goalTargetDate,
                            onSelectDate = { goalTargetDate = it },
                            markedDates = goalMarkedDates
                        )
                        GlassyRulerTimePicker(
                            selectedTime = goalTargetTime,
                            onTimeChange = { goalTargetTime = it },
                            label = "Goal Reminder Time"
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = goalRemindVoice, onCheckedChange = { goalRemindVoice = it })
                            Text("Speak voice reminder for this goal", fontSize = 12.sp, color = tokens.textPrimary)
                        }
                    }

                    LiquidGradientButton(
                        text = "Add ${goalCadence.label} Goal (${goalTargetDate.format(DateTimeFormatter.ofPattern("MMM d"))} · ${goalTargetTime.format(DateTimeFormatter.ofPattern("hh:mm a"))})",
                        icon = Icons.Rounded.AddTask,
                        onClick = {
                            onAddGoal(
                                goalTitle,
                                goalCadence,
                                goalTarget.toFloatOrNull() ?: 1f,
                                goalUnit,
                                "Personal",
                                goalTargetDate.toString(),
                                goalTargetTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                                goalRemindVoice
                            )
                            goalTitle = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Active Goals List
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your Goals (${state.goals.size})", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = goalFilter == null,
                            onClick = { goalFilter = null },
                            label = { Text("All", fontSize = 11.sp) }
                        )
                        GoalCadence.entries.forEach { cad ->
                            FilterChip(
                                selected = goalFilter == cad,
                                onClick = { goalFilter = cad },
                                label = { Text(cad.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    val shownGoals = state.goals.filter { goalFilter == null || it.cadence == goalFilter }
                    if (shownGoals.isEmpty()) {
                        Text("No goals yet for this cadence. Create one above!", fontSize = 12.sp, color = tokens.textMuted)
                    } else {
                        shownGoals.forEach { g ->
                            val ratio = (g.currentValue / g.targetValue.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.pillFill.copy(alpha = 0.7f),
                                border = BorderStroke(0.5.dp, tokens.cardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = tokens.textPrimary)
                                            Text(
                                                "${g.cadence.label} · ${"%.0f".format(g.currentValue)} / ${"%.0f".format(g.targetValue)} ${g.unit}",
                                                fontSize = 11.sp,
                                                color = if (g.isCompleted) tokens.success else tokens.textMuted
                                            )
                                            if (g.targetDate.isNotBlank() || g.targetTime.isNotBlank()) {
                                                Text(
                                                    text = "Target: ${g.targetDate.ifBlank { "Today" }} ${g.targetTime}".trim(),
                                                    fontSize = 10.sp,
                                                    color = tokens.accent,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!g.isCompleted) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        haptics?.perform(HapticStyle.SUCCESS, view)
                                                        onIncrementGoal(g.id, 1f)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Text("+1", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                Icon(Icons.Rounded.CheckCircle, null, tint = tokens.success, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(onClick = { onDeleteGoal(g.id) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, "Delete goal", tint = tokens.textMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    GradientProgressBar(progress = ratio, height = 6.dp)
                                }
                            }
                        }
                    }
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Custom Day Types", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.plugins.customDayTypes.forEach { dt ->
                        InputChip(
                            selected = false,
                            onClick = { onRemoveCustomDayType(dt) },
                            label = { Text(dt, fontSize = 11.sp) },
                            trailingIcon = { Icon(Icons.Rounded.Close, null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("New Type of Day option") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onAddCustomDayType(customName)
                        customName = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Add option") }
            }
        }
    }
}

@Composable
fun TimetableScreen(
    state: LifeOsState,
    onAddBlock: (String, String, String, String, Int, Boolean) -> Unit,
    onToggleBlock: (String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onCopyDay: (String, String) -> Unit,
    onTestReminderVoice: () -> Unit = {}
) {
    val tokens = LocalLifeOsTokens.current
    var selectedLocalDate by remember { mutableStateOf(LocalDate.now()) }
    val selectedDate = selectedLocalDate.toString()
    var destDate by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var selectedLocalTime by remember { mutableStateOf(LocalTime.of(9, 0)) }
    var title by remember { mutableStateOf("") }
    var remindMinutes by remember { mutableStateOf(5) }
    var voiceAlert by remember { mutableStateOf(true) }

    val dayBlocks = state.timeBlocks.filter { it.date == selectedDate }
    val markedDates = remember(state.timeBlocks) {
        state.timeBlocks.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Timetable", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            OutlinedButton(
                onClick = onTestReminderVoice,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Test Voice", fontSize = 12.sp)
            }
        }

        GlassyCalendarCard(
            selectedDate = selectedLocalDate,
            onSelectDate = { selectedLocalDate = it },
            markedDates = markedDates,
            noteText = title,
            onNoteChange = { title = it },
            actionLabel = "+ Add Block",
            onActionClick = {
                if (title.isNotBlank()) {
                    onAddBlock(
                        selectedDate,
                        selectedLocalTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                        title,
                        "General",
                        remindMinutes,
                        voiceAlert
                    )
                    title = ""
                }
            }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Set Time Block & Reminder ($selectedDate)",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textPrimary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity / Task") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                GlassyRulerTimePicker(
                    selectedTime = selectedLocalTime,
                    onTimeChange = { selectedLocalTime = it },
                    label = "Block Start Time",
                    reminderOffsetMinutes = remindMinutes
                )
                Text("Reminder lead time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "On time", 5 to "5m early", 10 to "10m early", 15 to "15m early").forEach { (mins, label) ->
                        FilterChip(
                            selected = remindMinutes == mins,
                            onClick = { remindMinutes = mins },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = voiceAlert, onCheckedChange = { voiceAlert = it })
                    Text("Speak voice announcement when block is due", fontSize = 12.sp, color = tokens.textPrimary)
                }
                Button(
                    onClick = {
                        onAddBlock(
                            selectedDate,
                            selectedLocalTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                            title,
                            "General",
                            remindMinutes,
                            voiceAlert
                        )
                        title = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ Add Time Block & Schedule Alert") }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Copy this day's timetable", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Text("Copies start incomplete and are independent of the original tasks.", fontSize = 12.sp, color = tokens.textMuted)
                OutlinedTextField(value = destDate, onValueChange = { destDate = it }, label = { Text("Destination date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onCopyDay(selectedDate, destDate) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Copy to destination date") }
            }
        }

        if (dayBlocks.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No blocks for $selectedDate.", color = tokens.textMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
            }
        } else {
            dayBlocks.forEach { block ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(checked = block.isDone, onCheckedChange = { onToggleBlock(block.id) })
                            Column {
                                Text("${block.time} · ${block.title}", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                Text(block.category, fontSize = 11.sp, color = tokens.textMuted)
                            }
                        }
                        IconButton(onClick = { onDeleteBlock(block.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = tokens.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HealthScreen(
    state: LifeOsState,
    onLogHealth: (Float, Int, String, Int, Int) -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val latest = state.healthEntries.firstOrNull()
    var sleep by remember { mutableStateOf((latest?.sleepHours ?: 7.0f).toString()) }
    var workoutMin by remember { mutableStateOf((latest?.workoutMinutes ?: 30).toString()) }
    var workoutType by remember { mutableStateOf(latest?.workoutType ?: "Gym") }
    var calories by remember { mutableStateOf((latest?.calories ?: 2100).toString()) }
    var protein by remember { mutableStateOf((latest?.proteinGrams ?: 85).toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Health, Sleep & Nutrition", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Log Today's Wellness", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sleep, onValueChange = { sleep = it }, label = { Text("Sleep (hrs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = workoutMin, onValueChange = { workoutMin = it }, label = { Text("Workout (min)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = workoutType, onValueChange = { workoutType = it }, label = { Text("Workout Type") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = calories, onValueChange = { calories = it }, label = { Text("Calories") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = protein, onValueChange = { protein = it }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onLogHealth(
                            sleep.toFloatOrNull() ?: 7f,
                            workoutMin.toIntOrNull() ?: 0,
                            workoutType,
                            calories.toIntOrNull() ?: 2000,
                            protein.toIntOrNull() ?: 80
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Health Log") }
            }
        }

        state.healthEntries.forEach { entry ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(entry.date, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                        Text("${entry.sleepHours}h sleep · ${entry.workoutMinutes}m ${entry.workoutType}", fontSize = 12.sp, color = tokens.textMuted)
                    }
                    Text("${entry.calories} kcal", fontWeight = FontWeight.SemiBold, color = tokens.accent)
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(state: LifeOsState) {
    val tokens = LocalLifeOsTokens.current
    val totalTasks = state.tasks.size
    val doneTasks = state.tasks.count { it.isDone }
    val sleepGoalDays = state.healthEntries.count { it.sleepHours >= 7f }
    val totalExpenses = state.transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Goal Adherence & Performance", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)

        listOf("Weekly Progress (7-Day)" to "Past 7 Days", "Monthly Progress (30-Day)" to "Past 30 Days").forEach { (heading, sub) ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(heading, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text(sub, fontSize = 11.sp, color = tokens.accent)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tasks Completed", fontSize = 13.sp, color = tokens.textPrimary)
                        Text("$doneTasks / $totalTasks", fontWeight = FontWeight.Bold, color = tokens.accent)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sleep Goal (7h+ nights)", fontSize = 13.sp, color = tokens.textPrimary)
                        Text("$sleepGoalDays / ${state.healthEntries.size.coerceAtLeast(1)}", fontWeight = FontWeight.Bold, color = tokens.accent)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expenses logged in this period", fontSize = 13.sp, color = tokens.textPrimary)
                        Text("₹${"%.0f".format(totalExpenses)}", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
fun FocusStudioScreen(
    state: LifeOsState,
    mode: FocusMode,
    secondsLeft: Int,
    isRunning: Boolean,
    taskTitle: String,
    onSelectMode: (FocusMode) -> Unit,
    onToggleRun: () -> Unit,
    onReset: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val mins = secondsLeft / 60
    val secs = secondsLeft % 60
    val timeStr = "%02d:%02d".format(mins, secs)
    val totalMinutesLogged = state.focusSessions.sumOf { it.durationMinutes }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Focus Studio (Pro)", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary, modifier = Modifier.fillMaxWidth())

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = tokens.accent, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Headphones, null, tint = Color.White)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Pro Deep Work Studio", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    Text("${totalMinutesLogged}m Focus Logged · ${state.focusSessions.size} Sessions", fontSize = 12.sp, color = tokens.textMuted)
                }
            }
        }

        // Mode selector
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FocusMode.entries.forEach { m ->
                val selected = m == mode
                Surface(
                    onClick = { onSelectMode(m) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tokens.accent else tokens.cardFill,
                    border = BorderStroke(1.dp, tokens.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(m.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else tokens.textPrimary)
                        Text("${m.minutes}m", fontSize = 11.sp, color = if (selected) Color.White.copy(alpha = 0.8f) else tokens.textMuted)
                    }
                }
            }
        }

        // Timer Card
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(taskTitle, fontSize = 13.sp, color = tokens.textMuted)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = timeStr,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Text(
                    text = if (isRunning) "● FOCUSING" else "● PAUSED",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isRunning) tokens.success else tokens.textMuted
                )
                Spacer(Modifier.height(20.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onToggleRun,
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunning) "Pause Sprint" else "Start Focus Sprint", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedIconButton(onClick = onReset, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Refresh, "Reset")
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(
    state: LifeOsState,
    onSetBlackHat: (Boolean) -> Unit,
    onSelectPalette: (AppPalette) -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleReminders: (Boolean?, Boolean?) -> Unit,
    onSaveUpi: (String, String, Boolean) -> Unit,
    onSaveSmtpAndWhatsapp: (String, String, Boolean) -> Unit,
    onToggleAutoRead: (Boolean) -> Unit,
    onToggleAlwaysVoice: (Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onSendTestEmail: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onSignOut: () -> Unit,
    onSetPasskeyPin: (String, Boolean) -> Unit = { _, _ -> },
    onDisablePasskeyLock: () -> Unit = {},
    onToggleBiometricUnlock: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onTestReminderVoice: () -> Unit = {}
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val context = LocalContext.current

    var upiId by remember(state.profile.upiId) { mutableStateOf(state.profile.upiId) }
    var payeeName by remember(state.profile.payeeName) { mutableStateOf(state.profile.payeeName) }
    var includeUpi by remember(state.profile.includeUpiInEmails) { mutableStateOf(state.profile.includeUpiInEmails) }
    var smtpUrl by remember(state.profile.smtpServerUrl) { mutableStateOf(state.profile.smtpServerUrl) }
    var waNumber by remember(state.profile.whatsappNumber) { mutableStateOf(state.profile.whatsappNumber) }
    var waEnabled by remember(state.profile.whatsappReminders) { mutableStateOf(state.profile.whatsappReminders) }
    var showGuide by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profile & Settings", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)

        // Account Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = tokens.accent, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(state.profile.name.take(1).uppercase().ifEmpty { "U" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(state.profile.name, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                        Text(state.profile.email, fontSize = 12.sp, color = tokens.textMuted)
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = tokens.pillFill) {
                    Text(
                        if (state.profile.authProvider == "google") "Google Auth" else "Account Active",
                        fontSize = 10.sp,
                        color = tokens.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Screen Passkey Lock (6-Digit PIN + Fingerprint / Face Unlock)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Fingerprint, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                            Text("Screen Passkey Lock", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                        }
                        Text("6-digit PIN, Fingerprint, and Face Unlock protection.", fontSize = 12.sp, color = tokens.textMuted)
                    }
                    Switch(
                        checked = state.profile.passkeyEnabled,
                        onCheckedChange = { enabled ->
                            haptics?.perform(HapticStyle.MEDIUM, view)
                            if (enabled) {
                                showPinSetupDialog = true
                            } else {
                                onDisablePasskeyLock()
                            }
                        }
                    )
                }

                if (state.profile.passkeyEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.profile.biometricEnabled,
                            onCheckedChange = {
                                haptics?.perform(HapticStyle.SELECTION, view)
                                onToggleBiometricUnlock(it)
                            }
                        )
                        Text("Allow Fingerprint & Face Unlock", fontSize = 13.sp, color = tokens.textPrimary)
                    }
                    OutlinedButton(
                        onClick = { showPinSetupDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (state.profile.passkeyPinHash.isNotBlank()) "Change 6-Digit Passkey PIN" else "Set 6-Digit Passkey PIN",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Strong Haptics
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Strong Taptic Haptics", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    Text("Crisp tactile feedback on taps, keypad, payments & completions.", fontSize = 12.sp, color = tokens.textMuted)
                }
                Switch(
                    checked = state.profile.hapticsEnabled,
                    onCheckedChange = {
                        haptics?.perform(HapticStyle.HEAVY, view)
                        onToggleHaptics(it)
                    }
                )
            }
        }

        // Black Hat mode
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Black Hat", fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    Text("Pure monochrome. Smoked glass, silver edges, and crisp white type.", fontSize = 12.sp, color = tokens.textMuted)
                }
                Switch(checked = state.profile.blackHatMode, onCheckedChange = onSetBlackHat)
            }
        }

        // Color Palette & Dark Mode
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Color Palette", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppPalette.BLUE to Color(0xFF2563EB),
                        AppPalette.BROWN to Color(0xFF9C481A),
                        AppPalette.PEACH to Color(0xFFF97066)
                    ).forEach { (pal, swatch) ->
                        val selected = state.profile.palette == pal && !state.profile.blackHatMode
                        Surface(
                            onClick = { onSelectPalette(pal) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) tokens.pillFill else Color.Transparent,
                            border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(22.dp).clip(CircleShape).background(swatch))
                                Spacer(Modifier.height(6.dp))
                                Text(pal.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Light / Dark Mode", fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                    OutlinedButton(onClick = onToggleDarkMode, shape = RoundedCornerShape(10.dp)) {
                        Text(if (state.profile.isDarkMode) "Dark Mode" else "Light Mode", fontSize = 12.sp)
                    }
                }
            }
        }

        // Reminders
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Reminders & Voice Alerts", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.profile.browserReminders, onCheckedChange = { onToggleReminders(it, null) })
                    Text("Show notifications for due reminders", fontSize = 13.sp, color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.profile.emailReminders, onCheckedChange = { onToggleReminders(null, it) })
                    Text("Email my scheduled reminders (Python SMTP)", fontSize = 13.sp, color = tokens.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.profile.alwaysVoiceOutput, onCheckedChange = onToggleAlwaysVoice)
                    Text("Always-on voice output for reminders & alerts", fontSize = 13.sp, color = tokens.textPrimary)
                }
                Button(
                    onClick = onTestReminderVoice,
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Test App & Voice Notification", fontSize = 12.sp)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmMgr = context.getSystemService(AlarmManager::class.java)
                    val canExact = alarmMgr?.canScheduleExactAlarms() == true
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (canExact) "Exact Alarms Active ✓ (Tap to review)" else "Allow Exact Alarms for On-Time Reminders",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Python SMTP & WhatsApp Integration
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SMTP Email & WhatsApp", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                OutlinedTextField(
                    value = smtpUrl,
                    onValueChange = { smtpUrl = it },
                    label = { Text("Python SMTP Server URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = waNumber,
                    onValueChange = { waNumber = it },
                    label = { Text("WhatsApp Number (with country code)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = waEnabled, onCheckedChange = { waEnabled = it })
                    Text("Enable WhatsApp reminders", fontSize = 13.sp, color = tokens.textPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveSmtpAndWhatsapp(smtpUrl, waNumber, waEnabled) },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save", fontSize = 12.sp) }
                    OutlinedButton(
                        onClick = onSendTestEmail,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Test SMTP", fontSize = 12.sp) }
                }
            }
        }

        // Auto-Read Transaction Notifications
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Auto-Read Transactions", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.profile.autoReadNotifications, onCheckedChange = onToggleAutoRead)
                    Text("Auto-capture UPI/Bank notifications into Budget", fontSize = 13.sp, color = tokens.textPrimary)
                }
                OutlinedButton(
                    onClick = onOpenNotificationAccess,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Grant Notification Access in Android Settings", fontSize = 12.sp) }
            }
        }

        // Receive Repayments (UPI)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Receive repayments", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("UPI ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = payeeName, onValueChange = { payeeName = it }, label = { Text("Payee name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = includeUpi, onCheckedChange = { includeUpi = it })
                    Text("Include these payment details in emails for money I have lent.", fontSize = 12.sp, color = tokens.textPrimary)
                }
                Button(
                    onClick = { onSaveUpi(upiId, payeeName, includeUpi) },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save payment details") }
            }
        }

        // App Updates (GitHub OTA)
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onCheckForUpdates) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("App Updates (GitHub OTA)", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                    Text("Download & install new Life OS APK releases automatically", fontSize = 12.sp, color = tokens.textMuted)
                }
                Text("Check Now", color = tokens.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }

        // Help & Sign out
        GlassCard(modifier = Modifier.fillMaxWidth(), onClick = { showGuide = true }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Life OS User Guide", fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                    Text("Interactive tour of features, timetable & wealth tools", fontSize = 12.sp, color = tokens.textMuted)
                }
                Text("View Guide", color = tokens.accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, tokens.danger),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sign out of Life OS", color = tokens.danger)
        }
    }

    if (showPinSetupDialog) {
        var pinInput by remember { mutableStateOf("") }
        var bioChecked by remember { mutableStateOf(state.profile.biometricEnabled) }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            icon = { Icon(Icons.Rounded.Lock, null, tint = tokens.accent, modifier = Modifier.size(28.dp)) },
            title = { Text("Set 6-Digit Passkey PIN", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter a 6-digit PIN to lock Life OS. You can also unlock with Fingerprint or Face Unlock.", fontSize = 12.sp, color = tokens.textMuted)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinInput = it },
                        label = { Text("6-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = bioChecked, onCheckedChange = { bioChecked = it })
                        Text("Enable Fingerprint & Face Unlock", fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = pinInput.length == 6,
                    onClick = {
                        haptics?.perform(HapticStyle.SUCCESS, view)
                        onSetPasskeyPin(pinInput, bioChecked)
                        showPinSetupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                ) { Text("Save Passkey") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showGuide) {
        var step by remember { mutableIntStateOf(1) }
        val guideSteps = listOf(
            "Home & Priorities" to "Start every morning with your top 4 priorities, today's schedule, and monthly financial summary.",
            "Tasks & Focus Studio" to "Track tasks by category and urgency, earn +25 XP on completion, or launch a 25-minute Focus Sprint.",
            "Health, Sleep & Nutrition Targets" to "Log sleep hours, gym workouts, daily meals, and view weekly 7-hour sleep goal adherence.",
            "Budget & Borrow/Lend" to "Manage transactions, wallets, equal bill splits, and track money lent with your UPI payment ID.",
            "Journal & Daily Toolkit" to "Record Namaz, attendance, and Qur'an Hifz & Murajah in your daily calendar."
        )
        val (gTitle, gBody) = guideSteps[step - 1]
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text("Step $step of 5 · $gTitle") },
            text = { Text(gBody, fontSize = 14.sp) },
            confirmButton = {
                Button(onClick = { if (step < 5) step++ else showGuide = false }) {
                    Text(if (step < 5) "Next →" else "Done")
                }
            },
            dismissButton = {
                if (step > 1) {
                    TextButton(onClick = { step-- }) { Text("Back") }
                } else {
                    TextButton(onClick = { showGuide = false }) { Text("Close") }
                }
            }
        )
    }
}
