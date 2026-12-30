import SwiftUI

enum MoreModule: String, CaseIterable, Identifiable {
    case journal = "Journal"
    case plugins = "Plugins & Goals"
    case timetable = "Timetable"
    case health = "Health"
    case reports = "Reports"
    case focus = "Focus Studio"
    case profile = "Profile & Security"
    var id: String { rawValue }

    var icon: String {
        switch self {
        case .journal: return "book.fill"
        case .plugins: return "flag.fill"
        case .timetable: return "calendar"
        case .health: return "heart.fill"
        case .reports: return "chart.bar.fill"
        case .focus: return "headphones"
        case .profile: return "gearshape.fill"
        }
    }

    var subtitle: String {
        switch self {
        case .journal: return "Diary, attendance, Namaz & Hifz"
        case .plugins: return "Daily, weekly, monthly & yearly goals"
        case .timetable: return "Time blocks & schedule"
        case .health: return "Sleep, workouts & nutrition"
        case .reports: return "Progress summary & share"
        case .focus: return "Deep work timer"
        case .profile: return "Face ID, PIN, haptics & themes"
        }
    }
}

struct MoreHubView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @Binding var selectedModule: MoreModule?

    var body: some View {
        ScrollView {
            VStack(spacing: 10) {
                ForEach(MoreModule.allCases) { mod in
                    Button {
                        HapticEngine.shared.play(.light)
                        selectedModule = mod
                    } label: {
                        LiquidGlassCard(cornerRadius: 20, tokens: tokens) {
                            HStack(spacing: 12) {
                                RoundedRectangle(cornerRadius: 12)
                                    .fill(tokens.accent.opacity(0.15))
                                    .frame(width: 40, height: 40)
                                    .overlay(Image(systemName: mod.icon).foregroundStyle(tokens.accent))
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(mod.rawValue).font(.headline)
                                    Text(mod.subtitle).font(.caption).foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: "chevron.right").foregroundStyle(.secondary)
                            }
                        }
                    }
                    .buttonStyle(LiquidPressStyle())
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .padding(.bottom, 74)
        }
    }
}

struct JournalView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @State private var selectedDate = Date()
    @State private var title = ""
    @State private var notes = ""
    @State private var dayType = "Weekday"

    private var dateKey: String { DateHelpers.todayString(selectedDate) }

    var body: some View {
        let entry = store.state.journalEntries[dateKey] ?? JournalEntry(date: dateKey)
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    DatePicker("Journal Date", selection: $selectedDate, displayedComponents: .date)
                        .datePickerStyle(.graphical)
                        .tint(tokens.accent)
                }

                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Daily Entry · \(dateKey)").font(.headline)
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                ForEach(store.state.plugins.customDayTypes, id: \.self) { dt in
                                    Button(dt) { dayType = dt }
                                        .font(.caption.bold())
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 5)
                                        .background(dayType == dt ? tokens.accent.opacity(0.2) : Color.primary.opacity(0.06), in: Capsule())
                                }
                            }
                        }
                        TextField("Title", text: $title).textFieldStyle(.roundedBorder)
                        TextField("Notes / reflection", text: $notes, axis: .vertical).lineLimit(3...6).textFieldStyle(.roundedBorder)
                        LiquidGradientButton(title: "Save Journal Entry", tokens: tokens) {
                            store.saveJournal(date: dateKey, dayType: dayType, title: title, notes: notes)
                        }
                    }
                }

                if store.state.plugins.attendanceEnabled {
                    LiquidGlassCard(tokens: tokens) {
                        HStack {
                            VStack(alignment: .leading) {
                                Text("Attendance").font(.headline)
                                Text(entry.attendanceMarked ? "Present recorded" : "Not marked").font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Button(entry.attendanceMarked ? "Recorded ✓" : "Mark Present") {
                                store.toggleAttendance(date: dateKey)
                            }
                            .buttonStyle(.borderedProminent)
                            .tint(entry.attendanceMarked ? .green : tokens.accent)
                        }
                    }
                }

                if store.state.plugins.namazEnabled {
                    LiquidGlassCard(tokens: tokens) {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Namaz Tracker").font(.headline)
                            HStack {
                                ForEach(["Fajr", "Zuhr", "Asr", "Maghrib", "Isha"], id: \.self) { p in
                                    let done = entry.namazCompleted.contains(p)
                                    Button(p) { store.toggleNamaz(date: dateKey, prayer: p) }
                                        .font(.caption2.bold())
                                        .padding(.horizontal, 8)
                                        .padding(.vertical, 6)
                                        .background(done ? tokens.accent : Color.primary.opacity(0.07), in: Capsule())
                                        .foregroundStyle(done ? .white : .primary)
                                }
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 74)
            .onChange(of: dateKey) { _, _ in
                let cur = store.state.journalEntries[dateKey] ?? JournalEntry(date: dateKey)
                title = cur.title; notes = cur.notes; dayType = cur.dayType
            }
            .onAppear {
                title = entry.title; notes = entry.notes; dayType = entry.dayType
            }
        }
    }
}

struct PluginsGoalsView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @State private var goalTitle = ""
    @State private var goalTarget = "1"
    @State private var goalUnit = "times"
    @State private var cadence: GoalCadence = .daily
    @State private var filterCadence: GoalCadence? = nil

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Plugins Toolkit").font(.headline)
                        Toggle("Goal Setting (Daily/Weekly/Monthly/Yearly)", isOn: Binding(get: { store.state.plugins.goalsEnabled }, set: { store.togglePlugin(goals: $0) }))
                        Toggle("Attendance", isOn: Binding(get: { store.state.plugins.attendanceEnabled }, set: { store.togglePlugin(attendance: $0) }))
                        Toggle("Namaz", isOn: Binding(get: { store.state.plugins.namazEnabled }, set: { store.togglePlugin(namaz: $0) }))
                        Toggle("Qur'an Hifz", isOn: Binding(get: { store.state.plugins.hifzEnabled }, set: { store.togglePlugin(hifz: $0) }))
                    }
                }

                if store.state.plugins.goalsEnabled {
                    LiquidGlassCard(tokens: tokens) {
                        VStack(alignment: .leading, spacing: 10) {
                            Label("Create Goal", systemImage: "flag.fill").font(.headline).foregroundStyle(tokens.accent)
                            Picker("Cadence", selection: $cadence) {
                                ForEach(GoalCadence.allCases) { c in Text(c.label).tag(c) }
                            }.pickerStyle(.segmented)
                            TextField("Goal title (e.g. Read 20 pages)", text: $goalTitle).textFieldStyle(.roundedBorder)
                            HStack {
                                TextField("Target", text: $goalTarget).textFieldStyle(.roundedBorder).keyboardType(.decimalPad)
                                TextField("Unit (pages, hrs, ₹)", text: $goalUnit).textFieldStyle(.roundedBorder)
                            }
                            LiquidGradientButton(title: "Add \(cadence.label) Goal", systemImage: "plus.circle.fill", tokens: tokens) {
                                store.addGoal(title: goalTitle, cadence: cadence, target: Double(goalTarget) ?? 1, unit: goalUnit)
                                goalTitle = ""
                            }
                        }
                    }

                    LiquidGlassCard(tokens: tokens) {
                        VStack(alignment: .leading, spacing: 10) {
                            Text("Your Goals (\(store.state.goals.count))").font(.headline)
                            ScrollView(.horizontal, showsIndicators: false) {
                                HStack(spacing: 6) {
                                    Button("All") { filterCadence = nil }
                                        .font(.caption.bold()).padding(.horizontal, 10).padding(.vertical, 5)
                                        .background(filterCadence == nil ? tokens.accent : Color.primary.opacity(0.08), in: Capsule())
                                        .foregroundStyle(filterCadence == nil ? .white : .primary)
                                    ForEach(GoalCadence.allCases) { c in
                                        Button(c.label) { filterCadence = c }
                                            .font(.caption.bold()).padding(.horizontal, 10).padding(.vertical, 5)
                                            .background(filterCadence == c ? tokens.accent : Color.primary.opacity(0.08), in: Capsule())
                                            .foregroundStyle(filterCadence == c ? .white : .primary)
                                    }
                                }
                            }
                            let list = store.state.goals.filter { filterCadence == nil || $0.cadence == filterCadence }
                            if list.isEmpty {
                                Text("No goals yet.").font(.caption).foregroundStyle(.secondary)
                            } else {
                                ForEach(list) { g in
                                    VStack(alignment: .leading, spacing: 6) {
                                        HStack {
                                            VStack(alignment: .leading) {
                                                Text(g.title).font(.subheadline.weight(.semibold))
                                                Text("\(g.cadence.label) · \(Int(g.currentValue)) / \(Int(g.targetValue)) \(g.unit)")
                                                    .font(.caption2).foregroundStyle(g.isCompleted ? .green : .secondary)
                                            }
                                            Spacer()
                                            if !g.isCompleted {
                                                Button("+1") { store.incrementGoal(g.id) }
                                                    .buttonStyle(.borderedProminent).tint(tokens.accent)
                                            } else {
                                                Image(systemName: "checkmark.circle.fill").foregroundStyle(.green)
                                            }
                                            Button { store.deleteGoal(g.id) } label: {
                                                Image(systemName: "trash").font(.caption).foregroundStyle(.secondary)
                                            }
                                        }
                                        GradientProgressBar(progress: g.currentValue / max(1, g.targetValue), tokens: tokens, height: 6)
                                    }
                                    .padding(10)
                                    .background(Color.primary.opacity(0.04), in: RoundedRectangle(cornerRadius: 12))
                                }
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 74)
        }
    }
}

struct TimetableView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @State private var time = "09:00"
    @State private var title = ""

    var body: some View {
        let today = DateHelpers.todayString()
        let blocks = store.state.timeBlocks.filter { $0.date == today }
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    VStack(spacing: 8) {
                        Text("Add Time Block (\(today))").font(.headline).frame(maxWidth: .infinity, alignment: .leading)
                        HStack {
                            TextField("HH:mm", text: $time).textFieldStyle(.roundedBorder).frame(width: 90)
                            TextField("Activity / Task", text: $title).textFieldStyle(.roundedBorder)
                        }
                        LiquidGradientButton(title: "Add Time Block", tokens: tokens) {
                            store.addTimeBlock(date: today, time: time, title: title)
                            title = ""
                        }
                    }
                }
                ForEach(blocks) { b in
                    LiquidGlassCard(tokens: tokens) {
                        HStack {
                            Button { store.toggleTimeBlock(b.id) } label: {
                                Image(systemName: b.isDone ? "checkmark.circle.fill" : "circle").foregroundStyle(tokens.accent)
                            }
                            Text("\(b.time) · \(b.title)").strikethrough(b.isDone)
                            Spacer()
                        }
                    }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 74)
        }
    }
}

struct HealthView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @State private var sleep = "7.5"
    @State private var workoutMins = "30"
    @State private var workoutType = "Walk"
    @State private var calories = "2100"
    @State private var protein = "85"

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    VStack(spacing: 8) {
                        Text("Log Today's Health").font(.headline).frame(maxWidth: .infinity, alignment: .leading)
                        TextField("Sleep Hours", text: $sleep).textFieldStyle(.roundedBorder).keyboardType(.decimalPad)
                        TextField("Workout Minutes", text: $workoutMins).textFieldStyle(.roundedBorder).keyboardType(.numberPad)
                        TextField("Workout Type", text: $workoutType).textFieldStyle(.roundedBorder)
                        TextField("Calories (kcal)", text: $calories).textFieldStyle(.roundedBorder).keyboardType(.numberPad)
                        TextField("Protein (g)", text: $protein).textFieldStyle(.roundedBorder).keyboardType(.numberPad)
                        LiquidGradientButton(title: "Save Health Log", tokens: tokens) {
                            store.logHealth(sleepHours: Float(sleep) ?? 7, workoutMins: Int(workoutMins) ?? 0, workoutType: workoutType, calories: Int(calories) ?? 2000, protein: Int(protein) ?? 80)
                        }
                    }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 74)
        }
    }
}

struct ReportsView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens

    var body: some View {
        let doneTasks = store.state.tasks.filter(\.isDone).count
        let totalExp = store.state.transactions.filter { $0.type == .expense }.reduce(0) { $0 + $1.amount }
        let reportText = "Life OS Report for \(store.state.profile.name)\nXP: \(store.state.profile.xp)\nTasks Done: \(doneTasks)/\(store.state.tasks.count)\nGoals Done: \(store.state.goals.filter(\.isCompleted).count)/\(store.state.goals.count)\nTotal Expenses: ₹\(Int(totalExp))"
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Progress Summary").font(.headline)
                        Text(reportText).font(.subheadline)
                        ShareLink(item: reportText) {
                            Label("Export & Share Summary", systemImage: "square.and.arrow.up")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(tokens.accent)
                    }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 74)
        }
    }
}

struct FocusStudioView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens

    var body: some View {
        let mins = store.focusSecondsLeft / 60
        let secs = store.focusSecondsLeft % 60
        ScrollView {
            VStack(spacing: 14) {
                LiquidGlassCard(tokens: tokens) {
                    VStack(spacing: 16) {
                        Picker("Mode", selection: Binding(get: { store.focusMode }, set: { store.selectFocusMode($0) })) {
                            ForEach(FocusMode.allCases) { m in Text(m.rawValue).tag(m) }
                        }.pickerStyle(.segmented)

                        Text(String(format: "%02d:%02d", mins, secs))
                            .font(.system(size: 54, weight: .bold, design: .rounded))
                            .monospacedDigit()
                            .foregroundStyle(tokens.accent)

                        Text(store.focusTaskTitle)
                            .font(.subheadline).foregroundStyle(.secondary)

                        LiquidGradientButton(
                            title: store.focusRunning ? "Pause Sprint" : "Start Focus Sprint",
                            systemImage: store.focusRunning ? "pause.fill" : "play.fill",
                            tokens: tokens
                        ) {
                            store.toggleFocusTimer()
                        }
                    }
                }
            }
            .padding(.horizontal, 16).padding(.bottom, 74)
        }
    }
}

struct ProfileSettingsView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    @State private var showPinDialog = false
    @State private var pinInput = ""
    @State private var upiId = ""
    @State private var payeeName = ""

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                LiquidGlassCard(tokens: tokens) {
                    HStack {
                        Circle()
                            .fill(tokens.accentGradient)
                            .frame(width: 46, height: 46)
                            .overlay(Text(store.state.profile.name.prefix(1).uppercased()).bold().foregroundStyle(.white))
                        VStack(alignment: .leading) {
                            Text(store.state.profile.name).font(.headline)
                            Text(store.state.profile.email).font(.caption).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text(store.state.profile.authProvider.uppercased())
                            .font(.caption2.bold())
                            .padding(.horizontal, 8).padding(.vertical, 4)
                            .background(tokens.accent.opacity(0.15), in: Capsule())
                    }
                }

                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 8) {
                        Label("Screen Passkey Lock", systemImage: "faceid").font(.headline).foregroundStyle(tokens.accent)
                        Toggle("Enable Passkey Lock", isOn: Binding(
                            get: { store.state.profile.passkeyEnabled },
                            set: { en in if en { showPinDialog = true } else { store.disablePasskeyLock() } }
                        ))
                        if store.state.profile.passkeyEnabled {
                            Toggle("Allow Face ID / Touch ID", isOn: Binding(
                                get: { store.state.profile.biometricEnabled },
                                set: { store.setBiometricUnlock($0) }
                            ))
                            Button("Set / Change 6-Digit PIN") { showPinDialog = true }
                                .font(.caption.bold())
                                .foregroundStyle(tokens.accent)
                        }
                    }
                }

                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Haptics & Voice").font(.headline)
                        Toggle("Strong Taptic Engine Haptics", isOn: Binding(
                            get: { store.state.profile.hapticsEnabled },
                            set: { store.setHapticsEnabled($0) }
                        ))
                        Toggle("Always-on Voice Alerts", isOn: Binding(
                            get: { store.state.profile.alwaysVoiceOutput },
                            set: { store.setAlwaysVoiceOutput($0) }
                        ))
                    }
                }

                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Appearance").font(.headline)
                        Toggle("Black Hat Monochrome", isOn: Binding(
                            get: { store.state.profile.blackHatMode },
                            set: { store.setBlackHat($0) }
                        ))
                        Toggle("Dark Mode", isOn: Binding(
                            get: { store.state.profile.isDarkMode },
                            set: { _ in store.toggleDarkMode() }
                        ))
                        Picker("Palette", selection: Binding(get: { store.state.profile.palette }, set: { store.setPalette($0) })) {
                            ForEach(AppPalette.allCases) { p in Text(p.label).tag(p) }
                        }.pickerStyle(.segmented)
                    }
                }

                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Receive Repayments (UPI)").font(.headline)
                        TextField("Your UPI ID", text: $upiId).textFieldStyle(.roundedBorder)
                        TextField("Payee Name", text: $payeeName).textFieldStyle(.roundedBorder)
                        LiquidGradientButton(title: "Save UPI Details", tokens: tokens) {
                            store.updateUpiDetails(upiId: upiId, payeeName: payeeName)
                        }
                    }
                }

                Button(role: .destructive) {
                    store.signOut()
                } label: {
                    Text("Sign Out")
                        .frame(maxWidth: .infinity)
                        .frame(height: 46)
                }
                .buttonStyle(.bordered)
            }
            .padding(.horizontal, 16).padding(.bottom, 74)
            .onAppear {
                upiId = store.state.profile.upiId
                payeeName = store.state.profile.payeeName
            }
        }
        .alert("Set 6-Digit Passkey PIN", isPresented: $showPinDialog) {
            TextField("6-digit PIN", text: $pinInput).keyboardType(.numberPad)
            Button("Save") {
                store.setPasskeyPin(pinInput, biometricEnabled: true)
                pinInput = ""
            }
            Button("Cancel", role: .cancel) { pinInput = "" }
        }
    }
}
