package com.buraqstudios.lifeos.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppPalette(val label: String) {
    BLUE("Blue"),
    BROWN("Brown"),
    PEACH("Peach")
}

@Serializable
enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Med"),
    LOW("Low")
}

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val category: String = "General",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isDone: Boolean = false,
    val inTimetable: Boolean = false,
    val createdAt: String = "2026-12-30",
    val scheduledTime: String = "",
    val reminderMinutesBefore: Int = 5,
    val remindEmail: Boolean = false,
    val remindWhatsapp: Boolean = false,
    val remindVoiceText: String = ""
)

@Serializable
enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income")
}

@Serializable
data class TransactionItem(
    val id: String,
    val amount: Double,
    val type: TransactionType = TransactionType.EXPENSE,
    val date: String,
    val category: String = "Other",
    val description: String,
    val walletId: String = "",
    val eventTag: String = ""
)

@Serializable
data class WalletItem(
    val id: String,
    val name: String,
    val walletType: String = "Cash Wallet",
    val balance: Double = 0.0
)

@Serializable
data class BorrowLendItem(
    val id: String,
    val isLent: Boolean = true,
    val personName: String,
    val amount: Double,
    val dueDate: String = "",
    val email: String = "",
    val isPaid: Boolean = false
)

@Serializable
data class BillSplitItem(
    val id: String,
    val title: String,
    val totalAmount: Double,
    val participants: List<String>,
    val sharePerPerson: Double,
    val createdAt: String = "2026-12-30"
)

@Serializable
data class TimeBlockItem(
    val id: String,
    val date: String,
    val time: String,
    val title: String,
    val category: String = "General",
    val isDone: Boolean = false
)

@Serializable
data class HifzRecord(
    val id: String,
    val practiceType: String = "New memorization",
    val progress: String = "Practising",
    val surahNumber: Int = 1,
    val fromAyah: Int = 1,
    val toAyah: Int = 7,
    val juz: Int = 1,
    val notes: String = "",
    val date: String = "2026-12-30"
)

@Serializable
data class JournalEntry(
    val date: String,
    val dayType: String = "Weekday",
    val title: String = "",
    val notes: String = "",
    val attendanceMarked: Boolean = false,
    val namazCompleted: List<String> = emptyList()
)

@Serializable
data class HealthEntry(
    val id: String,
    val date: String,
    val sleepHours: Float = 7.0f,
    val workoutMinutes: Int = 0,
    val workoutType: String = "Walk",
    val calories: Int = 2000,
    val proteinGrams: Int = 80
)

@Serializable
data class FocusSession(
    val id: String,
    val taskTitle: String,
    val mode: String,
    val durationMinutes: Int,
    val completedAt: String
)

@Serializable
data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestamp: String
)

@Serializable
enum class GoalCadence(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Serializable
data class GoalItem(
    val id: String,
    val title: String,
    val cadence: GoalCadence = GoalCadence.DAILY,
    val targetValue: Float = 1f,
    val currentValue: Float = 0f,
    val unit: String = "times",
    val category: String = "General",
    val isCompleted: Boolean = false,
    val createdAt: String = "2026-12-30",
    val lastUpdated: String = "2026-12-30",
    val targetDate: String = "",
    val targetTime: String = "",
    val remindVoice: Boolean = true
)

@Serializable
data class SavedCardItem(
    val id: String,
    val cardName: String,
    val last4: String,
    val network: String = "Visa",
    val cardType: String = "Debit Card"
)

@Serializable
data class ToolkitPlugins(
    val attendanceEnabled: Boolean = true,
    val namazEnabled: Boolean = true,
    val hifzEnabled: Boolean = true,
    val goalsEnabled: Boolean = true,
    val customDayTypes: List<String> = listOf("Weekday", "Weekend", "Holiday", "Exam Day")
)

@Serializable
data class UserProfile(
    val userId: String = "",
    val authProvider: String = "email",
    val name: String = "Life OS User",
    val email: String = "",
    val upiId: String = "",
    val payeeName: String = "",
    val includeUpiInEmails: Boolean = true,
    val palette: AppPalette = AppPalette.BLUE,
    val isDarkMode: Boolean = false,
    val blackHatMode: Boolean = false,
    val browserReminders: Boolean = true,
    val emailReminders: Boolean = true,
    val whatsappReminders: Boolean = false,
    val whatsappNumber: String = "",
    val smtpServerUrl: String = "http://10.0.2.2:8080",
    val autoReadNotifications: Boolean = true,
    val alwaysVoiceOutput: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val passkeyEnabled: Boolean = false,
    val passkeyPinHash: String = "",
    val biometricEnabled: Boolean = true,
    val lockOnBackground: Boolean = true,
    val xp: Int = 0
)

@Serializable
enum class UpiAuditStatus {
    ACCEPTED,
    REJECTED,
    DUPLICATE
}

@Serializable
data class UpiAuditEntry(
    val id: String,
    val timestamp: String,
    val appName: String,
    val packageName: String,
    val status: UpiAuditStatus,
    val reason: String,
    val amount: Double? = null,
    val rawSnippet: String = ""
)

@Serializable
data class RecentPayee(
    val id: String,
    val name: String,
    val upiId: String = "",
    val phoneNumber: String = "",
    val defaultCategory: String = "Other",
    val lastAmount: Double = 0.0
)

@Serializable
data class AffiliateTags(
    val amazonTag: String = "lifeos-21",
    val flipkartAffId: String = "lifeos",
    val myntraUtm: String = "lifeos_app",
    val meeshoRef: String = "lifeos_deals"
)

@Serializable
data class LifeOsState(
    val isLoggedIn: Boolean = false,
    val profile: UserProfile = UserProfile(),
    val plugins: ToolkitPlugins = ToolkitPlugins(),
    val tasks: List<TaskItem> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val wallets: List<WalletItem> = emptyList(),
    val savedCards: List<SavedCardItem> = emptyList(),
    val recentPayees: List<RecentPayee> = emptyList(),
    val borrowLends: List<BorrowLendItem> = emptyList(),
    val billSplits: List<BillSplitItem> = emptyList(),
    val timeBlocks: List<TimeBlockItem> = emptyList(),
    val journalEntries: Map<String, JournalEntry> = emptyMap(),
    val hifzRecords: List<HifzRecord> = emptyList(),
    val healthEntries: List<HealthEntry> = emptyList(),
    val focusSessions: List<FocusSession> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val upiAuditLog: List<UpiAuditEntry> = emptyList(),
    val upiFingerprints: List<String> = emptyList(),
    val affiliateTags: AffiliateTags = AffiliateTags(),
    val categoryBudgets: Map<String, Double> = mapOf(
        "Food" to 4000.0,
        "Transport" to 1500.0,
        "Shopping" to 3000.0,
        "Bills" to 2500.0,
        "Other" to 2000.0
    )
)
