package com.buraqstudios.lifeos.nlp

import com.buraqstudios.lifeos.model.TaskPriority
import com.buraqstudios.lifeos.model.TransactionType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

sealed class ParsedVoiceAction {
    data class AddTransaction(
        val amount: Double,
        val type: TransactionType,
        val category: String,
        val description: String,
        val eventTag: String,
        val splitPeopleCount: Int? = null
    ) : ParsedVoiceAction()

    data class AddTaskWithReminder(
        val title: String,
        val category: String,
        val priority: TaskPriority,
        val targetDate: LocalDate,
        val targetTime: LocalTime,
        val remindMinutesBefore: Int,
        val remindEmail: Boolean,
        val remindWhatsapp: Boolean,
        val voiceMessage: String,
        val triggerAtMillis: Long
    ) : ParsedVoiceAction()

    data class Query(val text: String) : ParsedVoiceAction()
}

object VoiceCommandProcessor {

    private val WAKE_REGEX = Regex("""^(?:hello|hey|hi|ok|okay)\s+life\s*os[\s,:-]*""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String): ParsedVoiceAction {
        val cleaned = rawInput.replace(WAKE_REGEX, "").trim()
        val lower = cleaned.lowercase()

        // 1. Check if it's a transaction command
        val amountMatch = Regex("""(?:₹|rs\.?|inr)?\s*(\d+(?:\.\d+)?)\s*(?:₹|rs\.?|rupees|inr)?""").find(lower)
        val isTxIntent = lower.contains("transaction") || lower.contains("expense") ||
            lower.contains("spent") || lower.contains("paid") || lower.contains("income") ||
            lower.contains("received") || (amountMatch != null && (lower.contains("₹") || lower.contains("rs") || lower.contains("rupee")))

        if (isTxIntent && amountMatch != null && !lower.contains("add a task") && !lower.contains("add task")) {
            val amount = amountMatch.groupValues[1].toDoubleOrNull() ?: 0.0
            val isIncome = lower.contains("income") || lower.contains("received") || lower.contains("salary")
            val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE
            val category = detectCategory(lower)
            val eventTag = if (lower.contains("party")) "#party" else ""

            val peopleMatch = Regex("""(\d+)\s*(?:people|persons|friends|members)""").find(lower)
            val peopleCount = peopleMatch?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 1 }

            val desc = extractTxDescription(cleaned)
            return ParsedVoiceAction.AddTransaction(
                amount = amount,
                type = type,
                category = category,
                description = desc,
                eventTag = eventTag,
                splitPeopleCount = peopleCount
            )
        }

        // 2. Check if it's a task / reminder command
        if (lower.contains("task") || lower.contains("remind")) {
            val targetDate = if (lower.contains("tomorrow")) LocalDate.now().plusDays(1) else LocalDate.now()
            val targetTime = parseTime(lower) ?: LocalTime.now().plusMinutes(10)

            val beforeMatch = Regex("""before\s+(\d+)\s*(?:min|mins|minutes)""").find(lower)
            val remindBefore = beforeMatch?.groupValues?.get(1)?.toIntOrNull() ?: 5

            val remindEmail = lower.contains("email") || lower.contains("mail")
            val remindWhatsapp = lower.contains("whatsapp") || lower.contains("whats app")

            val voiceMsg = extractVoiceMessage(cleaned)
            val title = extractTaskTitle(cleaned)

            val targetDateTime = LocalDateTime.of(targetDate, targetTime)
            val reminderDateTime = targetDateTime.minusMinutes(remindBefore.toLong())
            val triggerMillis = reminderDateTime
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
                .coerceAtLeast(System.currentTimeMillis() + 5000L)

            return ParsedVoiceAction.AddTaskWithReminder(
                title = title,
                category = detectTaskCategory(lower),
                priority = if (lower.contains("urgent") || lower.contains("high")) TaskPriority.HIGH else TaskPriority.MEDIUM,
                targetDate = targetDate,
                targetTime = targetTime,
                remindMinutesBefore = remindBefore,
                remindEmail = remindEmail,
                remindWhatsapp = remindWhatsapp,
                voiceMessage = voiceMsg.ifBlank { "Reminder: $title" },
                triggerAtMillis = triggerMillis
            )
        }

        return ParsedVoiceAction.Query(cleaned)
    }

    private fun detectCategory(lower: String): String = when {
        listOf("wada", "vada", "paav", "pav", "food", "party", "dinner", "lunch", "breakfast", "snack", "cafe", "tea", "coffee", "pizza", "biryani", "swiggy", "zomato").any { lower.contains(it) } -> "Food"
        listOf("uber", "ola", "auto", "cab", "metro", "petrol", "fuel", "train", "bus").any { lower.contains(it) } -> "Transport"
        listOf("amazon", "flipkart", "clothes", "shopping", "mall", "shoes").any { lower.contains(it) } -> "Shopping"
        listOf("bill", "recharge", "wifi", "electricity", "rent", "water").any { lower.contains(it) } -> "Bills"
        else -> "Other"
    }

    private fun detectTaskCategory(lower: String): String = when {
        listOf("wash", "clean", "laundry", "home", "room").any { lower.contains(it) } -> "Personal"
        listOf("study", "quran", "hifz", "read", "exam", "homework").any { lower.contains(it) } -> "Study"
        listOf("gym", "walk", "sleep", "run", "workout").any { lower.contains(it) } -> "Health"
        listOf("meeting", "office", "project", "client").any { lower.contains(it) } -> "Work"
        else -> "General"
    }

    private fun extractTxDescription(cleaned: String): String {
        val forMatch = Regex("""(?:for\s+my|for|on)\s+([a-zA-Z0-9\s]{2,40}?)(?:\s+(?:i\s+have|to\s+\d+|split|with|$))""", RegexOption.IGNORE_CASE).find(cleaned)
        val candidate = forMatch?.groupValues?.get(1)?.trim()
        return candidate?.replaceFirstChar { it.uppercase() }?.ifEmpty { "Voice Transaction" } ?: "Voice Transaction"
    }

    private fun extractTaskTitle(cleaned: String): String {
        val match = Regex("""(?:add\s+a\s+task\s+(?:for|to)|add\s+task\s+(?:for|to)|task\s+(?:for|to)|remind\s+me\s+to)\s+(.+?)(?:\s+(?:today|tomorrow|at\s+\d|and\s+remind|before\s+\d)|$)""", RegexOption.IGNORE_CASE).find(cleaned)
        val raw = match?.groupValues?.get(1)?.trim() ?: cleaned.take(40)
        return raw.replaceFirstChar { it.uppercase() }.ifEmpty { "Voice Task" }
    }

    private fun extractVoiceMessage(cleaned: String): String {
        val quoted = Regex("""["“']([^"”']+)["”']""").find(cleaned)?.groupValues?.get(1)
        if (!quoted.isNullOrBlank()) return quoted.trim()
        val afterVoice = Regex("""(?:playing\s+a\s+voice|play\s+voice|voice)[\s:-]+(.+)$""", RegexOption.IGNORE_CASE).find(cleaned)?.groupValues?.get(1)
        return afterVoice?.trim()?.trim('"', '”', '“', '\'').orEmpty()
    }

    private fun parseTime(lower: String): LocalTime? {
        val m = Regex("""(\d{1,2})\s*[:.]\s*(\d{1,2})\s*(am|pm)?""").find(lower)
            ?: Regex("""at\s+(\d{1,2})\s*(am|pm)""").find(lower)?.let {
                val h = it.groupValues[1].toIntOrNull() ?: return null
                val ampm = it.groupValues[2]
                val hour24 = when {
                    ampm == "pm" && h < 12 -> h + 12
                    ampm == "am" && h == 12 -> 0
                    else -> h
                }
                return LocalTime.of(hour24.coerceIn(0, 23), 0)
            }
            ?: return null

        var hour = m.groupValues[1].toIntOrNull() ?: return null
        val minute = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
        val ampm = m.groupValues.getOrNull(3).orEmpty()
        if (ampm == "pm" && hour < 12) hour += 12
        if (ampm == "am" && hour == 12) hour = 0
        return LocalTime.of(hour.coerceIn(0, 23), minute)
    }
}
