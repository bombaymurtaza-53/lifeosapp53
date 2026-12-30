import Foundation

enum AppPalette: String, Codable, CaseIterable, Identifiable {
    case blue = "BLUE"
    case brown = "BROWN"
    case peach = "PEACH"

    var id: String { rawValue }
    var label: String {
        switch self {
        case .blue: return "Blue"
        case .brown: return "Brown"
        case .peach: return "Peach"
        }
    }
}

enum TaskPriority: String, Codable, CaseIterable, Identifiable {
    case high = "HIGH"
    case medium = "MEDIUM"
    case low = "LOW"

    var id: String { rawValue }
    var label: String {
        switch self {
        case .high: return "High"
        case .medium: return "Med"
        case .low: return "Low"
        }
    }
}

struct TaskItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var title: String
    var category: String = "General"
    var priority: TaskPriority = .medium
    var isDone: Bool = false
    var inTimetable: Bool = false
    var createdAt: String = DateHelpers.todayString()
    var scheduledTime: String = ""
    var remindVoiceText: String = ""
}

enum TransactionType: String, Codable, CaseIterable, Identifiable {
    case expense = "EXPENSE"
    case income = "INCOME"

    var id: String { rawValue }
    var label: String {
        switch self {
        case .expense: return "Expense"
        case .income: return "Income"
        }
    }
}

struct TransactionItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var amount: Double
    var type: TransactionType = .expense
    var date: String = DateHelpers.todayString()
    var category: String = "Other"
    var description: String
    var walletId: String = ""
    var eventTag: String = ""
}

struct WalletItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var name: String
    var walletType: String = "Cash & UPI"
    var balance: Double = 0.0
}

struct SavedCardItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var cardName: String
    var last4: String
    var network: String = "Visa"
    var cardType: String = "Debit Card"
}

struct BorrowLendItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var isLent: Bool = true
    var personName: String
    var amount: Double
    var dueDate: String = ""
    var email: String = ""
    var isPaid: Bool = false
}

struct BillSplitItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var title: String
    var totalAmount: Double
    var participants: [String]
    var sharePerPerson: Double
    var createdAt: String = DateHelpers.todayString()
}

struct TimeBlockItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var date: String = DateHelpers.todayString()
    var time: String = "09:00"
    var title: String
    var category: String = "General"
    var isDone: Bool = false
}

struct HifzRecord: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var practiceType: String = "New memorization"
    var progress: String = "Practising"
    var surahNumber: Int = 1
    var fromAyah: Int = 1
    var toAyah: Int = 7
    var juz: Int = 1
    var notes: String = ""
    var date: String = DateHelpers.todayString()
}

struct JournalEntry: Codable, Equatable {
    var date: String
    var dayType: String = "Weekday"
    var title: String = ""
    var notes: String = ""
    var attendanceMarked: Bool = false
    var namazCompleted: [String] = []
}

struct HealthEntry: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var date: String = DateHelpers.todayString()
    var sleepHours: Float = 7.0
    var workoutMinutes: Int = 0
    var workoutType: String = "Walk"
    var calories: Int = 2000
    var proteinGrams: Int = 80
}

struct FocusSession: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var taskTitle: String
    var mode: String
    var durationMinutes: Int
    var completedAt: String
}

enum GoalCadence: String, Codable, CaseIterable, Identifiable {
    case daily = "DAILY"
    case weekly = "WEEKLY"
    case monthly = "MONTHLY"
    case yearly = "YEARLY"

    var id: String { rawValue }
    var label: String {
        switch self {
        case .daily: return "Daily"
        case .weekly: return "Weekly"
        case .monthly: return "Monthly"
        case .yearly: return "Yearly"
        }
    }
}

struct GoalItem: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var title: String
    var cadence: GoalCadence = .daily
    var targetValue: Double = 1.0
    var currentValue: Double = 0.0
    var unit: String = "times"
    var category: String = "Personal"
    var isCompleted: Bool = false
    var createdAt: String = DateHelpers.todayString()
    var lastUpdated: String = DateHelpers.todayString()
}

struct ChatMessage: Codable, Identifiable, Equatable {
    var id: String = UUID().uuidString
    var isUser: Bool
    var text: String
    var timestamp: String
}

struct ToolkitPlugins: Codable, Equatable {
    var attendanceEnabled: Bool = true
    var namazEnabled: Bool = true
    var hifzEnabled: Bool = true
    var goalsEnabled: Bool = true
    var customDayTypes: [String] = ["Weekday", "Weekend", "Holiday", "Exam Day"]
}

struct UserProfile: Codable, Equatable {
    var userId: String = ""
    var authProvider: String = "email"
    var name: String = "Life OS User"
    var email: String = ""
    var upiId: String = ""
    var payeeName: String = ""
    var includeUpiInEmails: Bool = true
    var palette: AppPalette = .blue
    var isDarkMode: Bool = false
    var blackHatMode: Bool = false
    var remindersEnabled: Bool = true
    var alwaysVoiceOutput: Bool = true
    var hapticsEnabled: Bool = true
    var passkeyEnabled: Bool = false
    var passkeyPinHash: String = ""
    var biometricEnabled: Bool = true
    var lockOnBackground: Bool = true
    var xp: Int = 0
}

struct LifeOsState: Codable, Equatable {
    var isLoggedIn: Bool = false
    var profile: UserProfile = UserProfile()
    var plugins: ToolkitPlugins = ToolkitPlugins()
    var tasks: [TaskItem] = []
    var transactions: [TransactionItem] = []
    var wallets: [WalletItem] = []
    var savedCards: [SavedCardItem] = []
    var borrowLends: [BorrowLendItem] = []
    var billSplits: [BillSplitItem] = []
    var timeBlocks: [TimeBlockItem] = []
    var journalEntries: [String: JournalEntry] = [:]
    var hifzRecords: [HifzRecord] = []
    var healthEntries: [HealthEntry] = []
    var focusSessions: [FocusSession] = []
    var goals: [GoalItem] = []
    var chatMessages: [ChatMessage] = []
    var categoryBudgets: [String: Double] = [
        "Food": 4000,
        "Transport": 1500,
        "Shopping": 3000,
        "Bills": 2500,
        "Other": 2000
    ]
}

enum DateHelpers {
    private static let dayFormatter: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd"
        f.locale = Locale(identifier: "en_US_POSIX")
        return f
    }()

    private static let timeFormatter: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "HH:mm"
        f.locale = Locale(identifier: "en_US_POSIX")
        return f
    }()

    static func todayString(_ date: Date = Date()) -> String {
        dayFormatter.string(from: date)
    }

    static func nowTimeString(_ date: Date = Date()) -> String {
        timeFormatter.string(from: date)
    }

    static func dateFromISO(_ iso: String) -> Date? {
        dayFormatter.date(from: iso)
    }
}
