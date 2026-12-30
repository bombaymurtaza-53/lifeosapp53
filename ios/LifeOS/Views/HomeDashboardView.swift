import SwiftUI

struct HomeDashboardView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    let onOpenTasks: () -> Void
    let onOpenBudget: () -> Void
    let onOpenAssistant: () -> Void
    let onOpenJournal: () -> Void
    let onOpenTimetable: () -> Void
    let onOpenGoals: () -> Void

    private var greeting: String {
        let hr = Calendar.current.component(.hour, from: Date())
        if hr < 12 { return "Good morning" }
        if hr < 17 { return "Good afternoon" }
        return "Good evening"
    }

    var body: some View {
        let openTasks = store.state.tasks.filter { !$0.isDone }
        let doneTasks = store.state.tasks.filter { $0.isDone }.count
        let totalTasks = store.state.tasks.count
        let taskProgress = totalTasks == 0 ? 0.0 : Double(doneTasks) / Double(totalTasks)

        let monthPrefix = String(DateHelpers.todayString().prefix(7))
        let monthSpend = store.state.transactions
            .filter { $0.type == .expense && $0.date.hasPrefix(monthPrefix) }
            .reduce(0) { $0 + $1.amount }
        let walletTotal = store.state.wallets.reduce(0) { $0 + $1.balance }
        let todayBlocks = store.state.timeBlocks.filter { $0.date == DateHelpers.todayString() }

        ScrollView {
            VStack(spacing: 14) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(Date().formatted(.dateTime.weekday(.wide).day().month(.wide)).uppercased())
                            .font(.caption2.bold())
                            .tracking(1.3)
                            .foregroundStyle(tokens.accent)
                        Text("\(greeting), \(store.state.profile.name)")
                            .font(.system(size: 23, weight: .semibold, design: .serif))
                        Text("Calmness, clarity, and intentional focus.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    }
                    Spacer()
                    HStack(spacing: 4) {
                        Image(systemName: "bolt.fill")
                            .font(.caption2)
                        Text("\(store.state.profile.xp) XP")
                            .font(.caption.bold())
                            .monospacedDigit()
                    }
                    .foregroundStyle(tokens.accent)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(.ultraThinMaterial, in: Capsule())
                }

                // Bento Row 1
                HStack(spacing: 12) {
                    Button {
                        HapticEngine.shared.play(.light)
                        onOpenTasks()
                    } label: {
                        LiquidGlassCard(tokens: tokens) {
                            VStack(alignment: .leading, spacing: 10) {
                                Text("TASKS")
                                    .font(.caption2.bold())
                                    .tracking(1.2)
                                    .foregroundStyle(.secondary)
                                HStack(spacing: 12) {
                                    EditorialStatRing(progress: taskProgress, centerText: "\(doneTasks)/\(totalTasks)", tokens: tokens, size: 50)
                                    VStack(alignment: .leading) {
                                        Text("\(openTasks.count)")
                                            .font(.title2.bold())
                                            .monospacedDigit()
                                        Text("open")
                                            .font(.caption2)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                    .buttonStyle(LiquidPressStyle())

                    Button {
                        HapticEngine.shared.play(.light)
                        onOpenBudget()
                    } label: {
                        LiquidGlassCard(tokens: tokens) {
                            VStack(alignment: .leading, spacing: 8) {
                                Text("SPENT THIS MONTH")
                                    .font(.caption2.bold())
                                    .tracking(1.1)
                                    .foregroundStyle(.secondary)
                                Text("₹\(Int(monthSpend))")
                                    .font(.title2.bold())
                                    .monospacedDigit()
                                Text("Wallet ₹\(Int(walletTotal))")
                                    .font(.caption2.bold())
                                    .foregroundStyle(.green)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 4)
                                    .background(Color.green.opacity(0.12), in: RoundedRectangle(cornerRadius: 8))
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                    .buttonStyle(LiquidPressStyle())
                }

                // Hero Card: Priorities
                LiquidGlassCard(tokens: tokens) {
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            Label("Your priorities", systemImage: "checklist")
                                .font(.headline)
                                .foregroundStyle(tokens.accent)
                            Spacer()
                            Button("All tasks") {
                                HapticEngine.shared.play(.light)
                                onOpenTasks()
                            }
                            .font(.caption.bold())
                            .foregroundStyle(tokens.accent)
                        }
                        if openTasks.isEmpty {
                            Text("All caught up. Enjoy a calm day.")
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        } else {
                            ForEach(openTasks.prefix(3)) { task in
                                HStack {
                                    Circle()
                                        .fill(task.priority == .high ? Color.red : tokens.accent)
                                        .frame(width: 8, height: 8)
                                    Text(task.title)
                                        .font(.subheadline.weight(.medium))
                                        .lineLimit(1)
                                    Spacer()
                                    Text(task.priority.label)
                                        .font(.caption2.bold())
                                        .foregroundStyle(task.priority == .high ? .red : .secondary)
                                }
                                .padding(.horizontal, 12)
                                .padding(.vertical, 9)
                                .background(Color.primary.opacity(0.05), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                    }
                }

                // Bento Row 2: Schedule & Journal
                HStack(spacing: 12) {
                    Button {
                        HapticEngine.shared.play(.light)
                        onOpenTimetable()
                    } label: {
                        LiquidGlassCard(tokens: tokens) {
                            VStack(alignment: .leading, spacing: 8) {
                                Image(systemName: "calendar.badge.clock")
                                    .font(.title3)
                                    .foregroundStyle(tokens.accent)
                                Text("Schedule")
                                    .font(.headline)
                                Text(todayBlocks.isEmpty ? "No blocks today" : "\(todayBlocks.count) blocks (24h)")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                    .buttonStyle(LiquidPressStyle())

                    Button {
                        HapticEngine.shared.play(.light)
                        onOpenJournal()
                    } label: {
                        LiquidGlassCard(tokens: tokens) {
                            VStack(alignment: .leading, spacing: 8) {
                                Image(systemName: "book.closed.fill")
                                    .font(.title3)
                                    .foregroundStyle(tokens.accent)
                                Text("Journal")
                                    .font(.headline)
                                Text("Namaz, Hifz & diary")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                    .buttonStyle(LiquidPressStyle())
                }

                // Goals summary card
                if store.state.plugins.goalsEnabled, let topGoal = store.state.goals.first(where: { !$0.isCompleted }) ?? store.state.goals.first {
                    Button {
                        HapticEngine.shared.play(.light)
                        onOpenGoals()
                    } label: {
                        LiquidGlassCard(tokens: tokens) {
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Label("Goals (\(topGoal.cadence.label))", systemImage: "flag.fill")
                                        .font(.headline)
                                        .foregroundStyle(tokens.accent)
                                    Spacer()
                                    Text("\(store.state.goals.filter(\.isCompleted).count)/\(store.state.goals.count) done")
                                        .font(.caption.bold())
                                        .foregroundStyle(tokens.accent)
                                }
                                Text(topGoal.title)
                                    .font(.subheadline.weight(.medium))
                                GradientProgressBar(progress: topGoal.currentValue / max(1, topGoal.targetValue), tokens: tokens, height: 6)
                            }
                        }
                    }
                    .buttonStyle(LiquidPressStyle())
                }

                // Ask Buraq Quick Card
                Button {
                    HapticEngine.shared.play(.medium)
                    onOpenAssistant()
                } label: {
                    LiquidGlassCard(tokens: tokens) {
                        HStack {
                            Image(systemName: "sparkles")
                                .font(.title2)
                                .foregroundStyle(tokens.accent)
                            VStack(alignment: .leading, spacing: 2) {
                                Text("Ask Buraq")
                                    .font(.headline)
                                Text("Speak or type to manage tasks, money & reminders.")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer()
                            Image(systemName: "arrow.right")
                                .foregroundStyle(tokens.accent)
                        }
                    }
                }
                .buttonStyle(LiquidPressStyle())
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .padding(.bottom, 74)
        }
    }
}
