package com.buraqstudios.lifeos.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CalendarViewMode(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

/**
 * Frosted glass Weekly/Monthly live calendar card modeled on the uploaded curved-arc
 * translucent aura calendar design (`August 23` / `Weekly` / `Monthly` / curved week strip).
 */
@Composable
fun GlassyCalendarCard(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    markedDates: Set<LocalDate> = emptySet(),
    noteText: String = "",
    onNoteChange: ((String) -> Unit)? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current

    var mode by remember { mutableStateOf(CalendarViewMode.WEEKLY) }
    var viewedMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    var liveNow by remember { mutableStateOf(ZonedDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            liveNow = ZonedDateTime.now()
            delay(15_000L)
        }
    }

    val today = liveNow.toLocalDate()
    val monthTitle = selectedDate.month.getDisplayName(JavaTextStyle.FULL, Locale.getDefault())
    val dayNumberText = selectedDate.dayOfMonth.toString()
    val liveTimeBadge = liveNow.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))

    val auraStart = if (tokens.isDark) Color(0x55A855F7) else Color(0x45D946EF)
    val auraEnd = if (tokens.isDark) Color(0x44F97316) else Color(0x42FB923C)
    val glassSurface = if (tokens.isDark) Color(0xD6181A24) else Color(0xDCEEEAF2)
    val activeDayBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFC026D3), Color(0xFFF97316))
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(glassSurface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(tokens.specularTop, tokens.cardBorder, tokens.specularTop.copy(alpha = 0.25f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        // Soft multi-color gradient mesh aura behind the dates (matching reference UI)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraStart, Color.Transparent),
                    center = Offset(size.width * 0.34f, size.height * 0.72f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.34f, size.height * 0.72f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraEnd, Color.Transparent),
                    center = Offset(size.width * 0.74f, size.height * 0.62f),
                    radius = size.width * 0.58f
                ),
                center = Offset(size.width * 0.74f, size.height * 0.62f),
                radius = size.width * 0.58f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top segmented switcher (Weekly / Monthly) + Live Today button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (tokens.isDark) Color(0x40FFFFFF) else Color(0x55FFFFFF),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        CalendarViewMode.entries.forEach { tab ->
                            val selected = mode == tab
                            Surface(
                                onClick = {
                                    haptics?.perform(HapticStyle.SELECTION, view)
                                    mode = tab
                                },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) {
                                    if (tokens.isDark) Color(0xFF282B3A) else Color.White
                                } else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) tokens.textPrimary else tokens.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                Surface(
                    onClick = {
                        haptics?.perform(HapticStyle.MEDIUM, view)
                        onSelectDate(today)
                        viewedMonth = YearMonth.from(today)
                    },
                    shape = CircleShape,
                    color = if (tokens.isDark) Color(0x40FFFFFF) else Color(0x80FFFFFF),
                    border = BorderStroke(0.5.dp, tokens.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Text(
                            text = "Today",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.textPrimary
                        )
                    }
                }
            }

            // Giant editorial Month + Day header + Live clock chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = monthTitle,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tokens.isDark) Color.White else Color(0xFF1F1627),
                        letterSpacing = (-0.8).sp
                    )
                    Text(
                        text = dayNumberText,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tokens.isDark) Color.White.copy(alpha = 0.92f) else Color(0xFF2D1E38),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${selectedDate.year}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textMuted
                    )
                    Text(
                        text = liveTimeBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accent,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            AnimatedContent(targetState = mode, label = "calendar_mode") { currentMode ->
                if (currentMode == CalendarViewMode.WEEKLY) {
                    // Curved arc 7-day strip centered on selectedDate
                    val weekDays = (-3L..3L).map { selectedDate.plusDays(it) }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    haptics?.perform(HapticStyle.LIGHT, view)
                                    onSelectDate(selectedDate.minusWeeks(1))
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev week", tint = tokens.textMuted)
                            }
                            Text(
                                text = "Curved Week Strip · Tap any date",
                                fontSize = 10.sp,
                                color = tokens.textMuted
                            )
                            IconButton(
                                onClick = {
                                    haptics?.perform(HapticStyle.LIGHT, view)
                                    onSelectDate(selectedDate.plusWeeks(1))
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next week", tint = tokens.textMuted)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (tokens.isDark) Color(0x26FFFFFF) else Color(0x3DFFFFFF),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceAround,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                weekDays.forEachIndexed { idx, date ->
                                    val distFromCenter = abs(idx - 3)
                                    val arcOffset = when (distFromCenter) {
                                        0 -> 0.dp
                                        1 -> 4.dp
                                        2 -> 10.dp
                                        else -> 16.dp
                                    }
                                    val isSelected = date == selectedDate
                                    val isToday = date == today
                                    val hasMark = markedDates.contains(date)
                                    val dayShort = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())

                                    Column(
                                        modifier = Modifier
                                            .offset(y = arcOffset)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics?.perform(HapticStyle.SELECTION, view)
                                                onSelectDate(date)
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = dayShort,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                if (tokens.isDark) Color.White else Color(0xFF1F1627)
                                            } else tokens.textMuted
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier.background(activeDayBrush)
                                                    } else if (isToday) {
                                                        Modifier.border(1.dp, tokens.accent, CircleShape)
                                                    } else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else tokens.textPrimary,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(if (hasMark) tokens.accent else Color.Transparent)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Live Full Monthly Calendar Grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    haptics?.perform(HapticStyle.LIGHT, view)
                                    viewedMonth = viewedMonth.minusMonths(1)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Prev month", tint = tokens.textPrimary)
                            }
                            Text(
                                text = "${viewedMonth.month.getDisplayName(JavaTextStyle.FULL, Locale.getDefault())} ${viewedMonth.year}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                            IconButton(
                                onClick = {
                                    haptics?.perform(HapticStyle.LIGHT, view)
                                    viewedMonth = viewedMonth.plusMonths(1)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month", tint = tokens.textPrimary)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                                Text(
                                    text = wd,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val firstDay = viewedMonth.atDay(1)
                        val leadBlanks = firstDay.dayOfWeek.value - 1 // Mon=1 -> 0 blanks
                        val totalDays = viewedMonth.lengthOfMonth()
                        val cells = leadBlanks + totalDays
                        val rows = (cells + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (r in 0 until rows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val idx = r * 7 + c
                                        val dayNum = idx - leadBlanks + 1
                                        if (dayNum in 1..totalDays) {
                                            val cellDate = viewedMonth.atDay(dayNum)
                                            val isSel = cellDate == selectedDate
                                            val isTod = cellDate == today
                                            val hasMark = markedDates.contains(cellDate)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(36.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        haptics?.perform(HapticStyle.SELECTION, view)
                                                        onSelectDate(cellDate)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(29.dp)
                                                            .clip(CircleShape)
                                                            .then(
                                                                if (isSel) Modifier.background(activeDayBrush)
                                                                else if (isTod) Modifier.border(1.dp, tokens.accent, CircleShape)
                                                                else Modifier
                                                            ),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = dayNum.toString(),
                                                            fontSize = 12.sp,
                                                            fontWeight = if (isSel || isTod) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSel) Color.White else tokens.textPrimary,
                                                            style = TextStyle(fontFeatureSettings = "tnum")
                                                        )
                                                    }
                                                    if (hasMark) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(3.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSel) Color.White else tokens.accent)
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f).height(36.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom frosted footer ("Add a note..." + Action Pill)
            if (onNoteChange != null || actionLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onNoteChange != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, null, tint = tokens.textMuted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = noteText,
                                onValueChange = onNoteChange,
                                singleLine = true,
                                textStyle = TextStyle(color = tokens.textPrimary, fontSize = 12.sp),
                                decorationBox = { inner ->
                                    if (noteText.isBlank()) {
                                        Text("Add a note...", fontSize = 12.sp, color = tokens.textMuted)
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text(
                            text = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d yyyy")),
                            fontSize = 12.sp,
                            color = tokens.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (actionLabel != null && onActionClick != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                haptics?.perform(HapticStyle.MEDIUM, view)
                                onActionClick()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (tokens.isDark) Color(0xCCFFFFFF) else Color.White.copy(alpha = 0.88f),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = actionLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF141517),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dark luminous horizontal tick-ruler Time Picker modeled directly on `photo-20261231-171647-rkwmx0.jpg`
 * (`Local Time` / `08:23 AM` / glowing center vertical capsule / `GMT +5:30` / horizontal scrubbable ticks).
 */
@Composable
fun GlassyRulerTimePicker(
    selectedTime: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Local Time",
    reminderOffsetMinutes: Int = 0
) {
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val density = LocalDensity.current

    val totalMinutes = selectedTime.hour * 60 + selectedTime.minute
    var dragRemainderPx by remember { mutableStateOf(0f) }
    var rulerWidthPx by remember { mutableStateOf(0f) }

    // 2.0.dp per minute => 120.dp per hour (~3 hours visible in ruler window like 06..09)
    val pxPerMinute = with(density) { 2.0.dp.toPx() }

    val formatted12h = selectedTime.format(DateTimeFormatter.ofPattern("hh:mm", Locale.getDefault()))
    val amPm = if (selectedTime.hour < 12) "AM" else "PM"
    val formatted24h = selectedTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    val reminderAt = selectedTime.minusMinutes(reminderOffsetMinutes.toLong())
    val reminderDisplay = reminderAt.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))

    val zoneOffsetLabel = remember {
        val offset = ZonedDateTime.now(ZoneId.systemDefault()).offset
        val id = offset.id
        if (id == "Z") "GMT +0:00" else "GMT $id"
    }

    fun shiftMinutes(delta: Int) {
        val next = ((totalMinutes + delta) % 1440 + 1440) % 1440
        val newTime = LocalTime.of(next / 60, next % 60)
        if (newTime != selectedTime) {
            if (newTime.minute % 5 == 0 || abs(delta) == 1) {
                haptics?.perform(HapticStyle.SELECTION, view)
            }
            onTimeChange(newTime)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF071122), Color(0xFF0C1C36))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color(0x557DD3FC), Color(0x223B82F6), Color(0x4460A5FA))
                ),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        // Luminous blue ambient glow arc at the bottom (matching reference UI)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4D3B82F6), Color(0x142563EB), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 1.08f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 1.08f),
                radius = size.width * 0.65f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Badge + Large selected time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0x24FFFFFF),
                    border = BorderStroke(0.5.dp, Color(0x33FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(13.dp))
                        Text(label, fontSize = 11.sp, color = Color(0xFFE2E8F0), fontWeight = FontWeight.Medium)
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatted12h,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Light,
                        color = Color.White,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Surface(
                        onClick = {
                            haptics?.perform(HapticStyle.MEDIUM, view)
                            shiftMinutes(if (selectedTime.hour < 12) 720 else -720)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x267DD3FC),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = amPm,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF7DD3FC),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Horizontal Tick Ruler + Glowing Vertical Center Capsule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
                    .onSizeChanged { rulerWidthPx = it.width.toFloat() }
                    .pointerInput(totalMinutes) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragRemainderPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                // Dragging left advances time forward; dragging right goes back
                                dragRemainderPx -= dragAmount
                                val stepMinutes = (dragRemainderPx / pxPerMinute).toInt()
                                if (stepMinutes != 0) {
                                    dragRemainderPx -= stepMinutes * pxPerMinute
                                    shiftMinutes(stepMinutes)
                                }
                            }
                        )
                    }
                    .pointerInput(totalMinutes, rulerWidthPx) {
                        detectTapGestures { offset ->
                            if (rulerWidthPx > 0f) {
                                val deltaPx = offset.x - (rulerWidthPx / 2f)
                                val deltaMins = (deltaPx / pxPerMinute).roundToInt()
                                // Snap tap to nearest 5 minutes for effortless quick jump
                                val target = (((totalMinutes + deltaMins) + 2) / 5) * 5
                                val delta = target - totalMinutes
                                shiftMinutes(delta)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Ruler ticks + hour labels above + 24h offset hours below
                Box(modifier = Modifier.fillMaxSize()) {
                    val centerHour = selectedTime.hour
                    val minuteOffsetFrac = selectedTime.minute / 60f

                    // Hour labels above & below tick line
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val minPerTick = 12 // 5 ticks per hour

                        val visibleMinutesRadius = ((size.width / 2f) / pxPerMinute).toInt() + 15
                        val startM = totalMinutes - visibleMinutesRadius
                        val endM = totalMinutes + visibleMinutesRadius

                        val firstTick = (startM / minPerTick) * minPerTick
                        var m = firstTick
                        while (m <= endM) {
                            val x = cx + (m - totalMinutes) * pxPerMinute
                            val normM = ((m % 1440) + 1440) % 1440
                            val isHour = normM % 60 == 0
                            val distRatio = (abs(x - cx) / (size.width * 0.52f)).coerceIn(0f, 1f)
                            val alpha = (1f - distRatio * 0.82f).coerceIn(0.12f, 0.95f)

                            val tickHalf = if (isHour) 12.dp.toPx() else 5.dp.toPx()
                            drawLine(
                                color = if (isHour) Color.White.copy(alpha = alpha) else Color(0xFF94A3B8).copy(alpha = alpha * 0.7f),
                                start = Offset(x, cy - tickHalf),
                                end = Offset(x, cy + tickHalf),
                                strokeWidth = if (isHour) 1.8.dp.toPx() else 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            m += minPerTick
                        }
                    }

                    // Crisp Compose Text hour labels positioned smoothly around center
                    val visibleHours = (-3..3)
                    visibleHours.forEach { hOffset ->
                        val labelHour = ((centerHour + hOffset) % 24 + 24) % 24
                        val offsetMins = (hOffset * 60) - selectedTime.minute
                        val offsetDp = with(density) { (offsetMins * pxPerMinute).toDp() }
                        val distHours = abs(hOffset - minuteOffsetFrac)
                        val alpha = (1f - (distHours / 3.2f)).coerceIn(0.15f, 1f)

                        if (abs(offsetDp.value) < 150f) {
                            Text(
                                text = "%02d".format(labelHour),
                                fontSize = 12.sp,
                                fontWeight = if (abs(offsetMins) <= 30) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White.copy(alpha = alpha),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(x = offsetDp, y = 8.dp)
                            )
                            Text(
                                text = "%02d".format((labelHour + 2) % 24),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF94A3B8).copy(alpha = alpha * 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset(x = offsetDp, y = (-8).dp)
                            )
                        }
                    }
                }

                // Glowing Center Vertical Capsule Selector
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(84.dp)
                        .shadow(12.dp, CircleShape, ambientColor = Color(0xFF38BDF8), spotColor = Color(0xFF38BDF8))
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x4438BDF8), Color(0x220EA5E9), Color(0x331D4ED8))
                            )
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color(0xCCBAE6FD), Color(0x6638BDF8), Color(0xAA7DD3FC))
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }

            // Fine-minute nudge chips + quick presets + Bottom readout row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(-15 to "-15m", -1 to "-1m", 1 to "+1m", 15 to "+15m").forEach { (delta, title) ->
                    Surface(
                        onClick = { shiftMinutes(delta) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x1FFFFFFF),
                        border = BorderStroke(0.5.dp, Color(0x2EFFFFFF)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1D4ED8)
                ) {
                    Text(
                        text = zoneOffsetLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = if (reminderOffsetMinutes > 0) {
                        "Alert $reminderDisplay ($formatted24h)"
                    } else {
                        "24h: $formatted24h · Drag ruler"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFCBD5E1),
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}
