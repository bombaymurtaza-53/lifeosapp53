package com.buraqstudios.lifeos.data

import android.content.Context
import com.buraqstudios.lifeos.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class LifeOsRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val stateFile: File
        get() = File(context.filesDir, "lifeos_state_v1.json")

    fun loadState(): LifeOsState {
        return try {
            if (stateFile.exists()) {
                val raw = stateFile.readText()
                json.decodeFromString<LifeOsState>(raw)
            } else {
                val initial = createSeedState()
                saveState(initial)
                initial
            }
        } catch (_: Exception) {
            createSeedState()
        }
    }

    fun saveState(state: LifeOsState) {
        try {
            stateFile.writeText(json.encodeToString(state))
        } catch (_: Exception) {
        }
    }

    fun createSeedState(): LifeOsState {
        return LifeOsState(
            isLoggedIn = false,
            profile = UserProfile(),
            plugins = ToolkitPlugins(),
            tasks = listOf(
                TaskItem("t1", "Qasida Hifz", "Study", TaskPriority.HIGH, false, true, "2026-12-30"),
                TaskItem("t2", "Lisan e Arabic", "Study", TaskPriority.MEDIUM, false, true, "2026-12-30"),
                TaskItem("t3", "Muntaza Morning", "Personal", TaskPriority.MEDIUM, false, true, "2026-12-30"),
                TaskItem("t4", "Ifteteh after Qasida", "Study", TaskPriority.MEDIUM, false, true, "2026-12-30"),
                TaskItem("t5", "Dua Tilawat", "Study", TaskPriority.MEDIUM, true, false, "2026-12-29"),
                TaskItem("t6", "Hikam", "Study", TaskPriority.MEDIUM, true, false, "2026-12-29"),
                TaskItem("t7", "Quran Hifz Murajaah", "General", TaskPriority.MEDIUM, true, true, "2026-12-29")
            ),
            wallets = listOf(
                WalletItem("w1", "Pocket", "Cash Wallet", 700.0),
                WalletItem("w2", "Axis Savings", "Bank Account", 12500.0)
            ),
            transactions = listOf(
                TransactionItem("tx1", 398.0, TransactionType.EXPENSE, "2026-12-30", "Other", "Fcg", "w1", "#istefadah"),
                TransactionItem("tx2", 566.0, TransactionType.EXPENSE, "2026-10-25", "Other", "Other", "w1", ""),
                TransactionItem("tx3", 90.0, TransactionType.EXPENSE, "2026-09-29", "Food", "Ganno and aalo poori", "w1", "#istefadah"),
                TransactionItem("tx4", 55.0, TransactionType.EXPENSE, "2026-09-28", "Other", "Liberty Teacher stall", "w1", "")
            ),
            borrowLends = listOf(
                BorrowLendItem("bl1", true, "Pantry", 395.0, "2026-10-27", "bombaymurtaza@gmail.com", false)
            ),
            billSplits = listOf(
                BillSplitItem("bs1", "Dinner at Cafe", 900.0, listOf("Me", "Ali", "Ahmed"), 300.0, "2026-12-28")
            ),
            timeBlocks = listOf(
                TimeBlockItem("tb1", "2026-12-30", "09:00", "Najah 20 safa", "Study", false),
                TimeBlockItem("tb2", "2026-12-30", "11:30", "Lisan e Arabic", "Study", false)
            ),
            journalEntries = mapOf(
                "2026-12-30" to JournalEntry(
                    date = "2026-12-30",
                    dayType = "Weekday",
                    title = "Focused morning routine",
                    notes = "Starting the day with clarity and intention.",
                    attendanceMarked = true,
                    namazCompleted = listOf("Fajr", "Zuhr")
                )
            ),
            hifzRecords = listOf(
                HifzRecord("h1", "New memorization", "Practising", 1, 1, 7, 1, "Al-Fatihah revision", "2026-12-30")
            ),
            healthEntries = listOf(
                HealthEntry("he1", "2026-12-30", 7.5f, 35, "Brisk Walk", 2100, 88),
                HealthEntry("he2", "2026-12-29", 6.5f, 45, "Gym", 2250, 95)
            ),
            focusSessions = listOf(
                FocusSession("fs1", "Qasida Hifz", "Deep Work", 25, "2026-12-29")
            ),
            chatMessages = listOf(
                ChatMessage(
                    "m1",
                    false,
                    "Assalamu alaikum! I'm your Life OS Assistant. Ask me to add a task, log an expense (e.g. \"spent 150 on food\"), plan your day, or summarize your spending.",
                    "Just now"
                )
            )
        )
    }
}
