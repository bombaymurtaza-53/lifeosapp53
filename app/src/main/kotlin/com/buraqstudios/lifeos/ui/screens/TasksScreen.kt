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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.LifeOsState
import com.buraqstudios.lifeos.model.TaskItem
import com.buraqstudios.lifeos.model.TaskPriority
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens

private enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    HIGH("High Priority"),
    DONE("Done")
}

@Composable
fun TasksScreen(
    state: LifeOsState,
    onAddTask: (String, String, TaskPriority) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (TaskItem) -> Unit,
    onScheduleTask: (TaskItem) -> Unit,
    onResetTasks: () -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    val categories = listOf("General", "Study", "Personal", "Work", "Health")

    var newTaskCategory by remember { mutableStateOf("General") }
    var filterCategory by remember { mutableStateOf("All") }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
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

        // Quick Add Row
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
            Row(
                modifier = Modifier.padding(10.dp),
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
                        onAddTask(newTaskTitle, newTaskCategory, newTaskPriority)
                        newTaskTitle = ""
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isDone,
                            onCheckedChange = { onToggleTask(task.id) },
                            colors = CheckboxDefaults.colors(checkedColor = tokens.accent)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (task.isDone) tokens.textMuted else tokens.textPrimary,
                                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${task.priority.label} priority",
                                    fontSize = 11.sp,
                                    color = if (task.priority == TaskPriority.HIGH) tokens.danger else tokens.accent
                                )
                                Text("·", color = tokens.textMuted)
                                Text(task.category, fontSize = 11.sp, color = tokens.textMuted)
                                if (task.inTimetable) {
                                    Text("· In Timetable", fontSize = 11.sp, color = tokens.success)
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { onFocusTask(task) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.pillFill
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Headphones, null, modifier = Modifier.size(12.dp), tint = tokens.accent)
                                        Spacer(Modifier.width(3.dp))
                                        Text("Focus", fontSize = 11.sp, color = tokens.accent, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Surface(
                                    onClick = { onScheduleTask(task) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = tokens.pillFill
                                ) {
                                    Text(
                                        "Schedule",
                                        fontSize = 11.sp,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Delete",
                                    tint = tokens.textMuted,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable { onDeleteTask(task.id) }
                                )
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
}
