package com.buraqstudios.lifeos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.model.TaskItem
import com.buraqstudios.lifeos.model.TaskPriority
import com.buraqstudios.lifeos.ui.components.GlassyCalendarCard
import com.buraqstudios.lifeos.ui.components.GlassyRulerTimePicker
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    HIGH("High Priority"),
    DONE("Done")
}

@Composable
fun TasksScreen(
    state: LifeOsState,
    onAddTask: (String, String, TaskPriority, String, Boolean, String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (TaskItem) -> Unit,
    onScheduleTask: (TaskItem, String, String) -> Unit,
    onResetTasks: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val categories = listOf("General", "Study", "Personal", "Work", "Health")

    var newTaskCategory by remember { mutableStateOf("General") }
    var filterCategory by remember { mutableStateOf("All") }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var reminderDate by remember { mutableStateOf(LocalDate.now()) }
    var reminderLocalTime by remember { mutableStateOf(LocalTime.now().plusHours(1).withSecond(0).withNano(0)) }
    var voiceReminder by remember { mutableStateOf(true) }
    var showReminderOpts by remember { mutableStateOf(false) }
    var showReminderCalendar by remember { mutableStateOf(false) }
    var schedulingTask by remember { mutableStateOf<TaskItem?>(null) }
    var statusFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    var catExpanded by remember { mutableStateOf(false) }
    var filterCatExpanded by remember { mutableStateOf(false) }
    var prioExpanded by remember { mutableStateOf(false) }

    val total = state.tasks.size
    val doneCount = state.tasks.count { it.isDone }
    val activeCount = state.tasks.count { !it.isDone }
    val highCount = state.tasks.count { !it.isDone && it.priority == TaskPriority.HIGH }
    val progressPct = if (total == 0) 0 else (doneCount * 100 / total)

    val filtered = state.tasks.filter { t ->
        val matchesCat = filterCategory == "All" || t.category == filterCategory
        val matchesStatus = when (statusFilter) {
            TaskFilter.ALL -> true
            TaskFilter.ACTIVE -> !t.isDone
            TaskFilter.HIGH -> !t.isDone && t.priority == TaskPriority.HIGH
            TaskFilter.DONE -> t.isDone
        }
        val matchesSearch = searchQuery.isBlank() || t.title.contains(searchQuery, ignoreCase = true)
        matchesCat && matchesStatus && matchesSearch
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tasks & Priorities", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)

        // Category dropdowns
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                GlassCard(onClick = { catExpanded = true }, cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("New task category", fontSize = 10.sp, color = tokens.textMuted)
                            Text(newTaskCategory, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                        }
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = tokens.textMuted)
                    }
                }
                DropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                    categories.forEach { cat ->
                        DropdownMenuItem(text = { Text(cat) }, onClick = {
                            newTaskCategory = cat
                            catExpanded = false
                        })
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                GlassCard(onClick = { filterCatExpanded = true }, cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Filter by category", fontSize = 10.sp, color = tokens.textMuted)
                            Text(filterCategory, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                        }
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = tokens.textMuted)
                    }
                }
                DropdownMenu(expanded = filterCatExpanded, onDismissRequest = { filterCatExpanded = false }) {
                    (listOf("All") + categories).forEach { cat ->
                        DropdownMenuItem(text = { Text(cat) }, onClick = {
                            filterCategory = cat
                            filterCatExpanded = false
                        })
                    }
                }
            }
        }

        // Stats cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp)) {
                        CircularProgressIndicator(
                            progress = { if (total == 0) 0f else doneCount.toFloat() / total },
                            color = tokens.accent,
                            trackColor = tokens.pillFill,
                            strokeWidth = 4.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Text("$progressPct%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("$doneCount/$total", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.textPrimary)
                        Text("Completed", fontSize = 11.sp, color = tokens.textMuted)
                    }
                }
            }

            GlassCard(modifier = Modifier.weight(1f), cornerRadius = 16.dp) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = tokens.pillFill, modifier = Modifier.size(34.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("$activeCount", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.textPrimary)
                        Text("Active Tasks", fontSize = 11.sp, color = tokens.textMuted)
                    }
                }
            }
        }

        if (highCount > 0) {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.ErrorOutline, null, tint = tokens.danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("$highCount High Urgency", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = tokens.danger)
                }
            }
        }

        // Quick Add Row + Optional Reminder
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTaskTitle,
                        onValueChange = { newTaskTitle = it },
                        placeholder = { Text("What do you want to accomplish?", fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    Box {
                        Surface(
                            onClick = { prioExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            color = tokens.pillFill,
                            border = BorderStroke(1.dp, tokens.cardBorder)
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(newTaskPriority.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.size(16.dp), tint = tokens.textMuted)
                            }
                        }
                        DropdownMenu(expanded = prioExpanded, onDismissRequest = { prioExpanded = false }) {
                            TaskPriority.entries.forEach { p ->
                                DropdownMenuItem(text = { Text(p.label) }, onClick = {
                                    newTaskPriority = p
                                    prioExpanded = false
                                })
                            }
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            haptics?.perform(HapticStyle.MEDIUM, view)
                            val remTime = if (showReminderOpts) reminderLocalTime.format(DateTimeFormatter.ofPattern("HH:mm")) else ""
                            val remDate = if (showReminderOpts) reminderDate.toString() else ""
                            onAddTask(newTaskTitle, newTaskCategory, newTaskPriority, remTime, voiceReminder, remDate)
                            newTaskTitle = ""
                            showReminderOpts = false
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            "Add Task",
                            tint = if (tokens.isDark && tokens.accent == Color(0xFFF4F4F5)) Color.Black else Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            haptics?.perform(HapticStyle.LIGHT, view)
                            showReminderOpts = !showReminderOpts
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(15.dp), tint = tokens.accent)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (showReminderOpts) "Hide live reminder picker" else "+ Set app & voice reminder",
                            fontSize = 11.sp,
                            color = tokens.accent
                        )
                    }
                    if (showReminderOpts) {
                        FilterChip(
                            selected = voiceReminder,
                            onClick = {
                                haptics?.perform(HapticStyle.SELECTION, view)
                                voiceReminder = !voiceReminder
                            },
                            label = { Text("Voice Alert", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                }

                if (showReminderOpts) {
                    Surface(
                        onClick = {
                            haptics?.perform(HapticStyle.SELECTION, view)
                            showReminderCalendar = !showReminderCalendar
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.pillFill,
                        border = BorderStroke(0.5.dp, tokens.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CalendarToday, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Reminder Date: ${reminderDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                            Text(
                                text = if (showReminderCalendar) "Hide Calendar" else "Change Date",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accent
                            )
                        }
                    }

                    if (showReminderCalendar) {
                        GlassyCalendarCard(
                            selectedDate = reminderDate,
                            onSelectDate = { reminderDate = it }
                        )
                    }

                    GlassyRulerTimePicker(
                        selectedTime = reminderLocalTime,
                        onTimeChange = { reminderLocalTime = it },
                        label = "Task Reminder Time"
                    )
                }
            }
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TaskFilter.entries.forEach { filter ->
                val count = when (filter) {
                    TaskFilter.ALL -> total
                    TaskFilter.ACTIVE -> activeCount
                    TaskFilter.HIGH -> highCount
                    TaskFilter.DONE -> doneCount
                }
                val selected = statusFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { statusFilter = filter },
                    label = { Text("${filter.label} ($count)", fontSize = 12.sp) }
                )
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search tasks...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Task cards
        if (filtered.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No tasks match your filter.",
                    color = tokens.textMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            filtered.forEach { task ->
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = task.isDone,
                                onCheckedChange = { onToggleTask(task.id) },
                                colors = CheckboxDefaults.colors(checkedColor = tokens.accent)
                            )
                            Text(
                                text = task.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = if (task.isDone) tokens.textMuted else tokens.textPrimary,
                                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteTask(task.id) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Delete",
                                    tint = tokens.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (task.priority == TaskPriority.HIGH) tokens.danger.copy(alpha = 0.12f) else tokens.pillFill
                                ) {
                                    Text(
                                        text = "${task.priority.label} priority",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.accent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = task.category,
                                    fontSize = 11.sp,
                                    color = tokens.textMuted,
                                    maxLines = 1
                                )
                                if (task.inTimetable) {
                                    Text(
                                        text = "· In Timetable",
                                        fontSize = 11.sp,
                                        color = tokens.success,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { onFocusTask(task) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.pillFill
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Headphones, null, modifier = Modifier.size(13.dp), tint = tokens.accent)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Focus", fontSize = 11.sp, color = tokens.accent, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        haptics?.perform(HapticStyle.SELECTION, view)
                                        schedulingTask = task
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.pillFill
                                ) {
                                    Text(
                                        "Schedule",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onResetTasks) {
                Text("Reset tasks data", color = tokens.danger, fontSize = 12.sp)
            }
            Text("XP: ${state.profile.xp}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tokens.accent)
        }
    }

    schedulingTask?.let { targetTask ->
        var schedDate by remember(targetTask.id) { mutableStateOf(LocalDate.now()) }
        var schedTime by remember(targetTask.id) { mutableStateOf(LocalTime.now().plusHours(1).withSecond(0).withNano(0)) }

        AlertDialog(
            onDismissRequest = { schedulingTask = null },
            title = {
                Text(
                    text = "Schedule \"${targetTask.title}\"",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassyCalendarCard(
                        selectedDate = schedDate,
                        onSelectDate = { schedDate = it }
                    )
                    GlassyRulerTimePicker(
                        selectedTime = schedTime,
                        onTimeChange = { schedTime = it },
                        label = "Reminder & Start Time",
                        reminderOffsetMinutes = 5
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics?.perform(HapticStyle.SUCCESS, view)
                        onScheduleTask(
                            targetTask,
                            schedTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                            schedDate.toString()
                        )
                        schedulingTask = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Schedule & Remind") }
            },
            dismissButton = {
                TextButton(onClick = { schedulingTask = null }) { Text("Cancel") }
            }
        )
    }
}
