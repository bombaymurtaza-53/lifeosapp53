import Foundation
import SwiftUI

enum FocusMode: String, CaseIterable, Identifiable {
    case deepWork = "Deep Work"
    case shortRest = "Short Rest"
    case longRest = "Long Rest"

    var id: String { rawValue }
    var minutes: Int {
        switch self {
        case .deepWork: return 25
        case .shortRest: return 5
        case .longRest: return 15
        }
    }
}

@MainActor
final class LifeOsStore: ObservableObject {
    @Published var state: LifeOsState
    @Published var toastMessage: String? = nil
    @Published var isAppLocked: Bool = false

    @Published var focusMode: FocusMode = .deepWork
    @Published var focusSecondsLeft: Int = 25 * 60
    @Published var focusRunning: Bool = false
    @Published var focusTaskTitle: String = "Deep Work Session"

    private let db = LifeOsDatabase.shared
    private var timerTask: Task<Void, Never>? = nil

    init() {
        let loaded = db.loadActiveState()
        self.state = loaded
        self.isAppLocked = loaded.isLoggedIn && loaded.profile.passkeyEnabled
        HapticEngine.shared.enabled = loaded.profile.hapticsEnabled
    }

    private func updateAndSave(_ transform: (inout LifeOsState) -> Void) {
        var next = state
        transform(&next)
        state = next
        HapticEngine.shared.enabled = next.profile.hapticsEnabled
        db.saveState(next)
    }

    func showToast(_ message: String) {
        toastMessage = message
    }

    // MARK: - Auth
    func loginWithEmail(email: String, password: String) -> String? {
        switch db.loginWithEmail(email: email, password: password) {
        case .success(let user, _):
            let loaded = db.loadOrCreateState(for: user)
            state = loaded
            isAppLocked = loaded.profile.passkeyEnabled
            HapticEngine.shared.enabled = loaded.profile.hapticsEnabled
            HapticEngine.shared.play(.success)
            showToast("Welcome back, \(user.name)!")
            return nil
        case .error(let msg):
            HapticEngine.shared.play(.error)
            return msg
        }
    }

    func createAccount(name: String, email: String, password: String) -> String? {
        switch db.registerUser(name: name, email: email, password: password) {
        case .success(let user, _):
            let loaded = db.loadOrCreateState(for: user)
            state = loaded
            isAppLocked = false
            HapticEngine.shared.enabled = loaded.profile.hapticsEnabled
            HapticEngine.shared.play(.success)
            showToast("Fresh workspace created for \(user.name)!")
            return nil
        case .error(let msg):
            HapticEngine.shared.play(.error)
            return msg
        }
    }

    func loginWithOAuth(provider: String, email: String, name: String?, subjectId: String?) -> String? {
        switch db.loginWithOAuth(provider: provider, email: email, name: name, subjectId: subjectId) {
        case .success(let user, let isNew):
            let loaded = db.loadOrCreateState(for: user)
            state = loaded
            isAppLocked = loaded.profile.passkeyEnabled
            HapticEngine.shared.enabled = loaded.profile.hapticsEnabled
            HapticEngine.shared.play(.success)
            showToast(isNew ? "\(provider.capitalized) connected — fresh workspace ready!" : "Signed in as \(user.name)")
            return nil
        case .error(let msg):
            HapticEngine.shared.play(.error)
            return msg
        }
    }

    func requestResetOtp(email: String) -> (error: String?, otp: String?) {
        switch db.requestPasswordResetOtp(email: email) {
        case .sent(let otp, let cleanEmail, _):
            NotificationVoiceManager.shared.postImmediateNotification(
                title: "Life OS Verification Code: \(otp)",
                body: "Your 6-digit password reset OTP for \(cleanEmail) is \(otp) (valid 10 mins).",
                speakVoice: false
            )
            HapticEngine.shared.play(.success)
            return (nil, otp)
        case .error(let msg):
            HapticEngine.shared.play(.error)
            return (msg, nil)
        }
    }

    func verifyOtpAndReset(email: String, otp: String, newPassword: String) -> String? {
        switch db.verifyOtpAndResetPassword(email: email, otp: otp, newPassword: newPassword) {
        case .success(let user, _):
            let loaded = db.loadOrCreateState(for: user)
            state = loaded
            isAppLocked = false
            HapticEngine.shared.play(.success)
            showToast("Password updated! Signed in as \(user.name).")
            return nil
        case .error(let msg):
            HapticEngine.shared.play(.error)
            return msg
        }
    }

    func signOut() {
        db.setActiveUserId(nil)
        state = LifeOsState(isLoggedIn: false)
        isAppLocked = false
        HapticEngine.shared.play(.medium)
    }

    // MARK: - Passkey Lock & Haptics
    func setPasskeyPin(_ pin: String, biometricEnabled: Bool) {
        guard pin.count == 6, pin.allSatisfy(\.isNumber) else {
            showToast("Passkey PIN must be 6 digits.")
            return
        }
        let uid = state.profile.userId.isEmpty ? "lifeos" : state.profile.userId
        let hash = LifeOsDatabase.hashWithSalt(pin, salt: uid)
        updateAndSave { s in
            s.profile.passkeyEnabled = true
            s.profile.passkeyPinHash = hash
            s.profile.biometricEnabled = biometricEnabled
        }
        HapticEngine.shared.play(.success)
        showToast("Screen Passkey Lock enabled.")
    }

    func disablePasskeyLock() {
        updateAndSave { s in
            s.profile.passkeyEnabled = false
            s.profile.passkeyPinHash = ""
        }
        isAppLocked = false
        showToast("Screen Passkey Lock disabled.")
    }

    func verifyPasskeyPin(_ pin: String) -> Bool {
        let uid = state.profile.userId.isEmpty ? "lifeos" : state.profile.userId
        return !state.profile.passkeyPinHash.isEmpty && LifeOsDatabase.hashWithSalt(pin, salt: uid) == state.profile.passkeyPinHash
    }

    func setBiometricUnlock(_ enabled: Bool) {
        updateAndSave { s in
            s.profile.biometricEnabled = enabled
            if enabled { s.profile.passkeyEnabled = true }
        }
    }

    func setHapticsEnabled(_ enabled: Bool) {
        updateAndSave { $0.profile.hapticsEnabled = enabled }
        HapticEngine.shared.enabled = enabled
        if enabled { HapticEngine.shared.play(.heavy) }
    }

    // MARK: - Theme
    func setPalette(_ palette: AppPalette) {
        HapticEngine.shared.play(.selection)
        updateAndSave { $0.profile.palette = palette }
    }

    func toggleDarkMode() {
        HapticEngine.shared.play(.medium)
        updateAndSave { $0.profile.isDarkMode.toggle() }
    }

    func setBlackHat(_ enabled: Bool) {
        HapticEngine.shared.play(.medium)
        updateAndSave { $0.profile.blackHatMode = enabled }
    }

    func setAlwaysVoiceOutput(_ enabled: Bool) {
        updateAndSave { $0.profile.alwaysVoiceOutput = enabled }
    }

    func updateUpiDetails(upiId: String, payeeName: String) {
        updateAndSave {
            $0.profile.upiId = upiId.trimmingCharacters(in: .whitespacesAndNewlines)
            $0.profile.payeeName = payeeName.trimmingCharacters(in: .whitespacesAndNewlines)
        }
        HapticEngine.shared.play(.success)
        showToast("UPI details saved.")
    }

    // MARK: - Tasks
    func addTask(title: String, category: String, priority: TaskPriority, reminderDate: Date? = nil, voiceAlert: Bool = false) {
        let clean = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        let taskId = UUID().uuidString
        let today = DateHelpers.todayString()
        let timeStr = reminderDate.map { DateHelpers.nowTimeString($0) } ?? ""
        let dateStr = reminderDate.map { DateHelpers.todayString($0) } ?? today

        let task = TaskItem(
            id: taskId,
            title: clean,
            category: category,
            priority: priority,
            isDone: false,
            inTimetable: reminderDate != nil,
            createdAt: today,
            scheduledTime: reminderDate != nil ? "\(dateStr) \(timeStr)" : "",
            remindVoiceText: voiceAlert ? "Task reminder: \(clean)" : ""
        )

        updateAndSave { s in
            s.tasks.insert(task, at: 0)
            if reminderDate != nil {
                s.timeBlocks.append(TimeBlockItem(date: dateStr, time: timeStr, title: clean, category: category))
                s.timeBlocks.sort { $0.time < $1.time }
            }
        }

        if let reminderDate {
            NotificationVoiceManager.shared.scheduleReminder(
                id: taskId,
                title: "Life OS Task Reminder",
                body: clean,
                date: reminderDate,
                speakAfter: voiceAlert || state.profile.alwaysVoiceOutput
            )
            showToast("Task scheduled with notification at \(timeStr).")
        } else {
            showToast("Task added.")
        }
        HapticEngine.shared.play(.medium)
    }

    func toggleTaskDone(_ id: String) {
        var awarded = false
        updateAndSave { s in
            if let idx = s.tasks.firstIndex(where: { $0.id == id }) {
                if !s.tasks[idx].isDone { awarded = true }
                s.tasks[idx].isDone.toggle()
            }
            if awarded { s.profile.xp += 25 }
        }
        if awarded {
            HapticEngine.shared.play(.success)
            showToast("Task completed! +25 XP")
        } else {
            HapticEngine.shared.play(.light)
        }
    }

    func deleteTask(_ id: String) {
        HapticEngine.shared.play(.light)
        updateAndSave { $0.tasks.removeAll { $0.id == id } }
    }

    func scheduleTaskToTimetable(_ task: TaskItem) {
        let block = TimeBlockItem(date: DateHelpers.todayString(), time: "09:00", title: task.title, category: task.category)
        updateAndSave { s in
            if let idx = s.tasks.firstIndex(where: { $0.id == task.id }) {
                s.tasks[idx].inTimetable = true
            }
            s.timeBlocks.append(block)
        }
        HapticEngine.shared.play(.success)
        showToast("Added \"\(task.title)\" to Timetable.")
    }

    // MARK: - Budget & Life Wallet
    func addTransaction(amount: Double, type: TransactionType, date: String, category: String, description: String, walletId: String, eventTag: String) {
        guard amount > 0 else { return }
        let tag = eventTag.trimmingCharacters(in: .whitespacesAndNewlines)
        let cleanTag = tag.isEmpty ? "" : (tag.hasPrefix("#") ? tag : "#\(tag)")
        let tx = TransactionItem(
            amount: amount,
            type: type,
            date: date.isEmpty ? DateHelpers.todayString() : date,
            category: category.isEmpty ? "Other" : category,
            description: description.isEmpty ? category : description,
            walletId: walletId,
            eventTag: cleanTag
        )
        updateAndSave { s in
            s.transactions.insert(tx, at: 0)
            if let idx = s.wallets.firstIndex(where: { $0.id == walletId }) {
                s.wallets[idx].balance += (type == .income ? amount : -amount)
            }
        }
        HapticEngine.shared.play(.success)
        showToast("Transaction recorded.")
    }

    func deleteTransaction(_ id: String) {
        HapticEngine.shared.play(.light)
        updateAndSave { s in
            if let tx = s.transactions.first(where: { $0.id == id }) {
                if let idx = s.wallets.firstIndex(where: { $0.id == tx.walletId }) {
                    s.wallets[idx].balance += (tx.type == .income ? -tx.amount : tx.amount)
                }
            }
            s.transactions.removeAll { $0.id == id }
        }
    }

    func addWallet(name: String, type: String, balance: Double) {
        let clean = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        updateAndSave { $0.wallets.append(WalletItem(name: clean, walletType: type, balance: balance)) }
        HapticEngine.shared.play(.success)
        showToast("Wallet \"\(clean)\" added.")
    }

    func addSavedCard(name: String, last4: String, network: String, cardType: String) {
        let digits = String(last4.filter(\.isNumber).suffix(4))
        guard !name.trimmingCharacters(in: .whitespaces).isEmpty, digits.count == 4 else {
            showToast("Enter card name and last 4 digits.")
            return
        }
        updateAndSave {
            $0.savedCards.insert(SavedCardItem(cardName: name.trimmingCharacters(in: .whitespaces), last4: digits, network: network, cardType: cardType), at: 0)
        }
        HapticEngine.shared.play(.success)
        showToast("Card •••• \(digits) saved.")
    }

    func recordLifeWalletPayment(amount: Double, recipientName: String, instrument: String, category: String, walletId: String, eventTag: String) {
        guard amount > 0 else { return }
        let targetWallet = walletId.isEmpty ? (state.wallets.first?.id ?? "") : walletId
        let desc = "\(recipientName.isEmpty ? "Life Wallet Payment" : recipientName) · \(instrument)"
        let cleanTag = eventTag.isEmpty ? "#lifewallet" : (eventTag.hasPrefix("#") ? eventTag : "#\(eventTag)")
        let tx = TransactionItem(
            amount: amount,
            type: .expense,
            date: DateHelpers.todayString(),
            category: category,
            description: desc,
            walletId: targetWallet,
            eventTag: cleanTag
        )
        updateAndSave { s in
            s.transactions.insert(tx, at: 0)
            if let idx = s.wallets.firstIndex(where: { $0.id == targetWallet }) {
                s.wallets[idx].balance -= amount
            }
            s.profile.xp += 10
        }
        NotificationVoiceManager.shared.postImmediateNotification(
            title: "Paid ₹\(Int(amount)) via \(instrument)",
            body: "To \(recipientName) (\(category)) · Recorded in Life OS (+10 XP)",
            speakVoice: state.profile.alwaysVoiceOutput
        )
        HapticEngine.shared.play(.success)
        showToast("Paid ₹\(Int(amount)) & logged in Life Wallet (+10 XP)!")
    }

    func updateCategoryBudget(category: String, limit: Double) {
        guard limit > 0 else { return }
        updateAndSave { $0.categoryBudgets[category] = limit }
        HapticEngine.shared.play(.medium)
        showToast("Updated \(category) budget.")
    }

    func addBorrowLend(isLent: Bool, person: String, amount: Double, dueDate: String, email: String) {
        guard !person.trimmingCharacters(in: .whitespaces).isEmpty, amount > 0 else { return }
        updateAndSave {
            $0.borrowLends.insert(BorrowLendItem(isLent: isLent, personName: person, amount: amount, dueDate: dueDate, email: email), at: 0)
        }
        HapticEngine.shared.play(.medium)
        showToast("Record saved.")
    }

    func toggleBorrowPaid(_ id: String) {
        updateAndSave { s in
            if let idx = s.borrowLends.firstIndex(where: { $0.id == id }) {
                s.borrowLends[idx].isPaid.toggle()
            }
        }
        HapticEngine.shared.play(.success)
    }

    func addBillSplit(title: String, total: Double, participantsCsv: String) {
        let people = participantsCsv.split(separator: ",").map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
        guard !title.isEmpty, total > 0, !people.isEmpty else { return }
        let share = total / Double(people.count)
        updateAndSave {
            $0.billSplits.insert(BillSplitItem(title: title, totalAmount: total, participants: people, sharePerPerson: share), at: 0)
        }
        HapticEngine.shared.play(.success)
        showToast("Bill split saved.")
    }

    // MARK: - Journal, Plugins & Goals
    func saveJournal(date: String, dayType: String, title: String, notes: String) {
        updateAndSave { s in
            var entry = s.journalEntries[date] ?? JournalEntry(date: date)
            entry.dayType = dayType
            entry.title = title
            entry.notes = notes
            s.journalEntries[date] = entry
        }
        HapticEngine.shared.play(.success)
        showToast("Journal saved.")
    }

    func toggleAttendance(date: String) {
        updateAndSave { s in
            var entry = s.journalEntries[date] ?? JournalEntry(date: date)
            entry.attendanceMarked.toggle()
            s.journalEntries[date] = entry
        }
        HapticEngine.shared.play(.medium)
    }

    func toggleNamaz(date: String, prayer: String) {
        updateAndSave { s in
            var entry = s.journalEntries[date] ?? JournalEntry(date: date)
            if entry.namazCompleted.contains(prayer) {
                entry.namazCompleted.removeAll { $0 == prayer }
            } else {
                entry.namazCompleted.append(prayer)
            }
            s.journalEntries[date] = entry
        }
        HapticEngine.shared.play(.selection)
    }

    func addHifz(practiceType: String, surah: Int, fromAyah: Int, toAyah: Int, juz: Int, notes: String, date: String) {
        updateAndSave {
            $0.hifzRecords.insert(HifzRecord(practiceType: practiceType, surahNumber: surah, fromAyah: fromAyah, toAyah: toAyah, juz: juz, notes: notes, date: date), at: 0)
        }
        HapticEngine.shared.play(.success)
        showToast("Qur'an practice recorded.")
    }

    func togglePlugin(attendance: Bool? = nil, namaz: Bool? = nil, hifz: Bool? = nil, goals: Bool? = nil) {
        updateAndSave { s in
            if let attendance { s.plugins.attendanceEnabled = attendance }
            if let namaz { s.plugins.namazEnabled = namaz }
            if let hifz { s.plugins.hifzEnabled = hifz }
            if let goals { s.plugins.goalsEnabled = goals }
        }
        HapticEngine.shared.play(.selection)
    }

    func addGoal(title: String, cadence: GoalCadence, target: Double, unit: String) {
        let clean = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        let g = GoalItem(title: clean, cadence: cadence, targetValue: max(1, target), unit: unit.isEmpty ? "times" : unit)
        updateAndSave { $0.goals.insert(g, at: 0) }
        HapticEngine.shared.play(.success)
        showToast("\(cadence.label) goal added.")
    }

    func incrementGoal(_ id: String) {
        var completedTitle: String? = nil
        updateAndSave { s in
            if let idx = s.goals.firstIndex(where: { $0.id == id }) {
                let nextVal = min(s.goals[idx].targetValue, s.goals[idx].currentValue + 1)
                let done = nextVal >= s.goals[idx].targetValue
                if done && !s.goals[idx].isCompleted {
                    completedTitle = s.goals[idx].title
                    s.profile.xp += 50
                }
                s.goals[idx].currentValue = nextVal
                s.goals[idx].isCompleted = done
                s.goals[idx].lastUpdated = DateHelpers.todayString()
            }
        }
        if let completedTitle {
            NotificationVoiceManager.shared.postImmediateNotification(
                title: "Goal Completed! +50 XP",
                body: "You achieved: \(completedTitle)",
                speakVoice: state.profile.alwaysVoiceOutput
            )
            HapticEngine.shared.play(.success)
            showToast("Goal completed! +50 XP")
        } else {
            HapticEngine.shared.play(.medium)
        }
    }

    func deleteGoal(_ id: String) {
        HapticEngine.shared.play(.light)
        updateAndSave { $0.goals.removeAll { $0.id == id } }
    }

    // MARK: - Timetable & Health
    func addTimeBlock(date: String, time: String, title: String) {
        let clean = title.trimmingCharacters(in: .whitespaces)
        guard !clean.isEmpty else { return }
        updateAndSave {
            $0.timeBlocks.append(TimeBlockItem(date: date, time: time, title: clean))
            $0.timeBlocks.sort { $0.time < $1.time }
        }
        HapticEngine.shared.play(.medium)
    }

    func toggleTimeBlock(_ id: String) {
        updateAndSave { s in
            if let idx = s.timeBlocks.firstIndex(where: { $0.id == id }) {
                s.timeBlocks[idx].isDone.toggle()
            }
        }
        HapticEngine.shared.play(.selection)
    }

    func logHealth(sleepHours: Float, workoutMins: Int, workoutType: String, calories: Int, protein: Int) {
        let today = DateHelpers.todayString()
        updateAndSave { s in
            s.healthEntries.removeAll { $0.date == today }
            s.healthEntries.insert(HealthEntry(date: today, sleepHours: sleepHours, workoutMinutes: workoutMins, workoutType: workoutType, calories: calories, proteinGrams: protein), at: 0)
        }
        HapticEngine.shared.play(.success)
        showToast("Health entry logged.")
    }

    // MARK: - Focus Timer
    func selectFocusMode(_ mode: FocusMode) {
        timerTask?.cancel()
        focusRunning = false
        focusMode = mode
        focusSecondsLeft = mode.minutes * 60
        HapticEngine.shared.play(.selection)
    }

    func toggleFocusTimer() {
        if focusRunning {
            timerTask?.cancel()
            focusRunning = false
            HapticEngine.shared.play(.light)
        } else {
            focusRunning = true
            HapticEngine.shared.play(.medium)
            timerTask = Task { [weak self] in
                while let self, self.focusRunning, self.focusSecondsLeft > 0 {
                    try? await Task.sleep(nanoseconds: 1_000_000_000)
                    if !self.focusRunning { break }
                    self.focusSecondsLeft -= 1
                    if self.focusSecondsLeft == 0 {
                        self.focusRunning = false
                        self.updateAndSave { s in
                            s.focusSessions.insert(FocusSession(taskTitle: self.focusTaskTitle, mode: self.focusMode.rawValue, durationMinutes: self.focusMode.minutes, completedAt: DateHelpers.todayString()), at: 0)
                            s.profile.xp += 30
                        }
                        NotificationVoiceManager.shared.postImmediateNotification(
                            title: "Focus Sprint Complete!",
                            body: "\(self.focusMode.rawValue) finished (+30 XP).",
                            speakVoice: self.state.profile.alwaysVoiceOutput
                        )
                        HapticEngine.shared.play(.success)
                    }
                }
            }
        }
    }

    // MARK: - Assistant
    @discardableResult
    func sendAssistantMessage(_ prompt: String) -> String {
        let clean = prompt.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return "" }
        let now = DateHelpers.nowTimeString()
        let userMsg = ChatMessage(isUser: true, text: clean, timestamp: now)
        let reply = processCommand(clean)
        let botMsg = ChatMessage(isUser: false, text: reply, timestamp: now)
        updateAndSave { s in
            s.chatMessages.append(userMsg)
            s.chatMessages.append(botMsg)
        }
        if state.profile.alwaysVoiceOutput {
            NotificationVoiceManager.shared.speak(reply)
        }
        HapticEngine.shared.play(.medium)
        return reply
    }

    private func processCommand(_ input: String) -> String {
        switch VoiceCommandParser.parse(input) {
        case .addTransaction(let amount, let type, let category, let desc, let splitCount):
            let walletId = state.wallets.first?.id ?? ""
            addTransaction(amount: amount, type: type, date: DateHelpers.todayString(), category: category, description: desc, walletId: walletId, eventTag: "")
            if let count = splitCount, count > 1 {
                let names = (["Me"] + (2...count).map { "Friend \($0)" }).joined(separator: ", ")
                addBillSplit(title: desc, total: amount, participantsCsv: names)
                return "Added \(type.label): ₹\(Int(amount)) for \"\(desc)\" (\(category)) & split among \(count) people (₹\(Int(amount / Double(count))) each)."
            }
            return "Added \(type.label): ₹\(Int(amount)) for \"\(desc)\" in \(category)."

        case .addTimedTask(let title, let category, let priority, let date, let timeStr):
            addTask(title: title, category: category, priority: priority, reminderDate: date, voiceAlert: true)
            return "Scheduled \"\(title)\" at \(timeStr) with App & Voice reminder."

        case .query(let text):
            let lower = text.lowercased()
            if lower.contains("money") || lower.contains("spend") || lower.contains("budget") || lower.contains("wallet") {
                let exp = state.transactions.filter { $0.type == .expense }.reduce(0) { $0 + $1.amount }
                let inc = state.transactions.filter { $0.type == .income }.reduce(0) { $0 + $1.amount }
                let bal = state.wallets.reduce(0) { $0 + $1.balance }
                return "Money Summary: Expenses ₹\(Int(exp)), Income ₹\(Int(inc)), Wallet Balance ₹\(Int(bal))."
            }
            if lower.contains("task") || lower.contains("priorit") {
                let open = state.tasks.filter { !$0.isDone }
                if open.isEmpty { return "All tasks are complete!" }
                return "Open tasks (\(open.count)):\n" + open.prefix(4).map { "• \($0.title) (\($0.priority.label))" }.joined(separator: "\n")
            }
            if lower.contains("goal") {
                let done = state.goals.filter(\.isCompleted).count
                return "You have completed \(done) of \(state.goals.count) goals and earned \(state.profile.xp) XP."
            }
            return "I'm Ask Buraq on iOS! Try:\n• \"Spent 180 on coffee\"\n• \"Remind me to stretch tomorrow at 7:30 am\"\n• \"Money summary\" or \"What are my priorities?\""
        }
    }
}
