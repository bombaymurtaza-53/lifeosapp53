import SwiftUI

enum MainTab: String, CaseIterable, Identifiable {
    case home = "Home"
    case tasks = "Tasks"
    case budget = "Budget"
    case assistant = "Ask Buraq"
    case more = "More"
    var id: String { rawValue }

    var icon: String {
        switch self {
        case .home: return "house.fill"
        case .tasks: return "checkmark.circle.fill"
        case .budget: return "wallet.pass.fill"
        case .assistant: return "sparkles"
        case .more: return "square.grid.2x2.fill"
        }
    }
}

struct ContentView: View {
    @StateObject private var store = LifeOsStore()
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.horizontalSizeClass) private var sizeClass

    @State private var showSplash = true
    @State private var selectedTab: MainTab = .home
    @State private var selectedMore: MoreModule? = nil
    @State private var showSearch = false
    @State private var searchText = ""

    var body: some View {
        let tokens = LifeOsPaletteTokens.resolve(
            palette: store.state.profile.palette,
            isDark: store.state.profile.isDarkMode,
            blackHat: store.state.profile.blackHatMode
        )

        Group {
            if showSplash {
                SplashView(tokens: tokens)
                    .onAppear {
                        NotificationVoiceManager.shared.requestPermissions()
                        DispatchQueue.main.asyncAfter(deadline: .now() + 1.35) {
                            withAnimation(.easeInOut(duration: 0.35)) { showSplash = false }
                        }
                    }
            } else if !store.state.isLoggedIn {
                AuthView(store: store, tokens: tokens)
            } else if store.isAppLocked {
                PasskeyLockView(store: store, tokens: tokens)
            } else {
                mainWorkspace(tokens: tokens)
            }
        }
        .preferredColorScheme(tokens.isDark ? .dark : .light)
        .onChange(of: scenePhase) { _, phase in
            if phase == .background && store.state.isLoggedIn && store.state.profile.passkeyEnabled && store.state.profile.lockOnBackground {
                store.isAppLocked = true
            }
        }
        .overlay(alignment: .top) {
            if let toast = store.toastMessage {
                Text(toast)
                    .font(.caption.bold())
                    .padding(.horizontal, 14)
                    .padding(.vertical, 9)
                    .background(.ultraThinMaterial, in: Capsule())
                    .shadow(radius: 8)
                    .padding(.top, 54)
                    .transition(.move(edge: .top).combined(with: .opacity))
                    .onAppear {
                        DispatchQueue.main.asyncAfter(deadline: .now() + 2.4) {
                            withAnimation { store.toastMessage = nil }
                        }
                    }
            }
        }
        .sheet(isPresented: $showSearch) {
            NavigationStack {
                List {
                    let taskHits = store.state.tasks.filter { !searchText.isEmpty && $0.title.localizedCaseInsensitiveContains(searchText) }
                    let txHits = store.state.transactions.filter { !searchText.isEmpty && $0.description.localizedCaseInsensitiveContains(searchText) }
                    if !taskHits.isEmpty {
                        Section("Tasks") {
                            ForEach(taskHits) { t in Text(t.title) }
                        }
                    }
                    if !txHits.isEmpty {
                        Section("Transactions") {
                            ForEach(txHits) { tx in Text("\(tx.description) (₹\(Int(tx.amount)))") }
                        }
                    }
                }
                .searchable(text: $searchText, prompt: "Search tasks or transactions")
                .navigationTitle("Quick Search")
                .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Done") { showSearch = false } } }
            }
        }
    }

    @ViewBuilder
    private func mainWorkspace(tokens: LifeOsPaletteTokens) -> some View {
        if sizeClass == .regular {
            NavigationSplitView {
                List(MainTab.allCases, selection: Binding<MainTab?>(
                    get: { selectedTab },
                    set: { if let v = $0 { selectedTab = v; if v == .more { selectedMore = nil } } }
                )) { tab in
                    Label(tab.rawValue, systemImage: tab.icon)
                        .tag(tab)
                }
                .navigationTitle("Life OS")
            } detail: {
                LiquidGlassBackground(tokens: tokens) {
                    activeScreen(tokens: tokens)
                        .navigationTitle(selectedTab == .more ? (selectedMore?.rawValue ?? "More") : selectedTab.rawValue)
                }
            }
        } else {
            LiquidGlassBackground(tokens: tokens) {
                VStack(spacing: 0) {
                    topBar(tokens: tokens)
                    activeScreen(tokens: tokens)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
                .overlay(alignment: .bottom) {
                    floatingGlassTabBar(tokens: tokens)
                }
            }
        }
    }

    private func topBar(tokens: LifeOsPaletteTokens) -> some View {
        HStack {
            if selectedTab == .more, selectedMore != nil {
                Button {
                    HapticEngine.shared.play(.light)
                    selectedMore = nil
                } label: {
                    Image(systemName: "chevron.left")
                        .font(.headline)
                }
                Text(selectedMore?.rawValue ?? "More")
                    .font(.headline)
            } else {
                LifeOsBrandLogoView(iconSize: 28, showWordmark: true, tokens: tokens)
                Divider().frame(height: 16).padding(.horizontal, 4)
                Text(selectedTab.rawValue)
                    .font(.subheadline.weight(.semibold))
            }
            Spacer()
            Button { showSearch = true } label: {
                Image(systemName: "magnifyingglass").foregroundStyle(.secondary)
            }
            Button { store.toggleDarkMode() } label: {
                Image(systemName: tokens.isDark ? "moon.fill" : "sun.max.fill")
                    .foregroundStyle(tokens.isDark ? tokens.accentLight : .orange)
                    .padding(6)
                    .background(.ultraThinMaterial, in: Circle())
            }
            Button {
                selectedTab = .more
                selectedMore = .profile
            } label: {
                Circle()
                    .fill(tokens.accentGradient)
                    .frame(width: 28, height: 28)
                    .overlay(Text(store.state.profile.name.prefix(1).uppercased()).font(.caption.bold()).foregroundStyle(.white))
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(.ultraThinMaterial)
    }

    private func floatingGlassTabBar(tokens: LifeOsPaletteTokens) -> some View {
        HStack(spacing: 4) {
            ForEach(MainTab.allCases) { tab in
                let active = selectedTab == tab
                Button {
                    HapticEngine.shared.play(.selection)
                    withAnimation(.spring(response: 0.28, dampingFraction: 0.72)) {
                        selectedTab = tab
                        if tab == .more { selectedMore = nil }
                    }
                } label: {
                    VStack(spacing: 3) {
                        Image(systemName: tab.icon)
                            .font(.system(size: 18, weight: .semibold))
                        Text(tab.rawValue)
                            .font(.system(size: 10, weight: active ? .bold : .medium))
                    }
                    .foregroundStyle(active ? tokens.accent : .secondary)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 7)
                    .background(active ? tokens.accent.opacity(0.14) : .clear, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                }
                .buttonStyle(LiquidPressStyle())
            }
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .strokeBorder(.white.opacity(tokens.isDark ? 0.22 : 0.7), lineWidth: 1)
        )
        .shadow(color: .black.opacity(0.14), radius: 14, y: 6)
        .padding(.horizontal, 16)
        .padding(.bottom, 6)
    }

    @ViewBuilder
    private func activeScreen(tokens: LifeOsPaletteTokens) -> some View {
        switch selectedTab {
        case .home:
            HomeDashboardView(
                store: store,
                tokens: tokens,
                onOpenTasks: { selectedTab = .tasks },
                onOpenBudget: { selectedTab = .budget },
                onOpenAssistant: { selectedTab = .assistant },
                onOpenJournal: { selectedTab = .more; selectedMore = .journal },
                onOpenTimetable: { selectedTab = .more; selectedMore = .timetable },
                onOpenGoals: { selectedTab = .more; selectedMore = .plugins }
            )
        case .tasks:
            TasksView(store: store, tokens: tokens) { title in
                store.focusTaskTitle = title
                selectedTab = .more
                selectedMore = .focus
            }
        case .budget:
            BudgetWalletView(store: store, tokens: tokens) {
                selectedTab = .assistant
            }
        case .assistant:
            AssistantView(store: store, tokens: tokens)
        case .more:
            switch selectedMore {
            case nil: MoreHubView(store: store, tokens: tokens, selectedModule: $selectedMore)
            case .journal: JournalView(store: store, tokens: tokens)
            case .plugins: PluginsGoalsView(store: store, tokens: tokens)
            case .timetable: TimetableView(store: store, tokens: tokens)
            case .health: HealthView(store: store, tokens: tokens)
            case .reports: ReportsView(store: store, tokens: tokens)
            case .focus: FocusStudioView(store: store, tokens: tokens)
            case .profile: ProfileSettingsView(store: store, tokens: tokens)
            }
        }
    }
}
