import SwiftUI

struct TasksView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    let onFocusTask: (String) -> Void

    @State private var newTitle = ""
    @State private var newCategory = "General"
    @State private var newPriority: TaskPriority = .medium
    @State private var enableReminder = false
    @State private var reminderDate = Date().addingTimeInterval(1800)
    @State private var voiceAlert = true
    @State private var filterStatus = "All"

    private let categories = ["General", "Study", "Personal", "Work", "Health"]

    var body: some View {
        let total = store.state.tasks.count
        let done = store.state.tasks.filter(\.isDone).count
        let progress = total == 0 ? 0.0 : Double(done) / Double(total)
        let filtered = store.state.tasks.filter { t in
            switch filterStatus {
            case "Active": return !t.isDone
            case "High": return !t.isDone && t.priority == .high
            case "Done": return t.isDone
            default: return true
            }
        }

        ScrollView {
            VStack(spacing: 12) {
                HStack(spacing: 10) {
                    LiquidGlassCard(cornerRadius: 18, tokens: tokens) {
                        HStack(spacing: 10) {
                            EditorialStatRing(progress: progress, centerText: "\(Int(progress * 100))%", tokens: tokens, size: 42)
                            VStack(alignment: .leading) {
                                Text("\(done)/\(total)")
                                    .font(.headline)
                                Text("Completed")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    LiquidGlassCard(cornerRadius: 18, tokens: tokens) {
                        HStack(spacing: 10) {
                            Image(systemName: "checkmark.circle.fill")
                                .font(.title2)
                                .foregroundStyle(tokens.accent)
                            VStack(alignment: .leading) {
                                Text("\(total - done)")
                                    .font(.headline)
                                Text("Active Tasks")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }

                // Quick add + reminder scheduler
                LiquidGlassCard(cornerRadius: 20, tokens: tokens) {
                    VStack(spacing: 10) {
                        HStack(spacing: 8) {
                            TextField("What do you want to accomplish?", text: $newTitle)
                                .textFieldStyle(.roundedBorder)
                            Picker("Priority", selection: $newPriority) {
                                ForEach(TaskPriority.allCases) { p in
                                    Text(p.label).tag(p)
                                }
                            }
                            .pickerStyle(.menu)
                        }

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 6) {
                                ForEach(categories, id: \.self) { cat in
                                    Button(cat) {
                                        HapticEngine.shared.play(.selection)
                                        newCategory = cat
                                    }
                                    .font(.caption.bold())
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 5)
                                    .background(newCategory == cat ? tokens.accent.opacity(0.2) : Color.primary.opacity(0.06), in: Capsule())
                                    .foregroundStyle(newCategory == cat ? tokens.accent : .primary)
                                }
                            }
                        }

                        Toggle("Set App & Voice Reminder", isOn: $enableReminder)
                            .font(.caption.weight(.semibold))
                        if enableReminder {
                            DatePicker("Reminder Time", selection: $reminderDate, displayedComponents: [.date, .hourAndMinute])
                                .font(.caption)
                            Toggle("Speak reminder aloud", isOn: $voiceAlert)
                                .font(.caption)
                        }

                        LiquidGradientButton(title: "Add Task", systemImage: "plus.circle.fill", tokens: tokens) {
                            store.addTask(
                                title: newTitle,
                                category: newCategory,
                                priority: newPriority,
                                reminderDate: enableReminder ? reminderDate : nil,
                                voiceAlert: voiceAlert
                            )
                            newTitle = ""
                            enableReminder = false
                        }
                    }
                }

                // Filter bar
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(["All", "Active", "High", "Done"], id: \.self) { f in
                            Button(f) {
                                HapticEngine.shared.play(.selection)
                                filterStatus = f
                            }
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(filterStatus == f ? tokens.accent : Color.primary.opacity(0.08), in: Capsule())
                            .foregroundStyle(filterStatus == f ? .white : .primary)
                        }
                    }
                }

                if filtered.isEmpty {
                    LiquidGlassCard(tokens: tokens) {
                        Text("No tasks match this filter.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .frame(maxWidth: .infinity)
                    }
                } else {
                    ForEach(filtered) { task in
                        LiquidGlassCard(cornerRadius: 18, tokens: tokens) {
                            HStack(spacing: 12) {
                                Button {
                                    store.toggleTaskDone(task.id)
                                } label: {
                                    Image(systemName: task.isDone ? "checkmark.circle.fill" : "circle")
                                        .font(.title3)
                                        .foregroundStyle(task.isDone ? .green : tokens.accent)
                                }
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(task.title)
                                        .font(.subheadline.weight(.semibold))
                                        .strikethrough(task.isDone)
                                    Text("\(task.category) · \(task.priority.label)\(task.scheduledTime.isEmpty ? "" : " · ⏰ \(task.scheduledTime)")")
                                        .font(.caption2)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                Button {
                                    HapticEngine.shared.play(.light)
                                    onFocusTask(task.title)
                                } label: {
                                    Image(systemName: "timer")
                                        .foregroundStyle(tokens.accent)
                                }
                                Button {
                                    store.deleteTask(task.id)
                                } label: {
                                    Image(systemName: "trash")
                                        .foregroundStyle(.red.opacity(0.8))
                                }
                            }
                        }
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .padding(.bottom, 74)
        }
    }
}
