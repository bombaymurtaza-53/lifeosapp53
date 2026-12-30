import SwiftUI
import UIKit

private enum BudgetSubTab: String, CaseIterable, Identifiable {
    case overview = "Overview"
    case lifeWallet = "Life Wallet"
    case transactions = "Transactions"
    case wallets = "Wallets"
    case borrowLend = "Borrow & Lend"
    case billSplits = "Bill Splits"
    case budgets = "Category Budgets"
    var id: String { rawValue }
}

struct BudgetWalletView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens
    let onOpenAssistant: () -> Void

    @State private var activeTab: BudgetSubTab = .overview
    @State private var showAddTx = false
    @State private var showAddWallet = false
    @State private var showAddCard = false
    @State private var showAddBorrow = false

    // Life Wallet form
    @State private var payMethod = "UPI App"
    @State private var recipientUpi = ""
    @State private var recipientName = ""
    @State private var amountStr = ""
    @State private var payCategory = "Food"
    @State private var payTag = "#lifewallet"
    @State private var selectedUpiScheme = "gpay"
    @State private var selectedWalletId = ""
    @State private var selectedCardId = ""
    @State private var confirmPendingAlert = false
    @State private var searchQuery = ""

    // Bill Split
    @State private var splitTitle = ""
    @State private var splitTotal = ""
    @State private var splitPeople = "Me, Ali, Ahmed"

    // Edit budget
    @State private var editingBudgetCat: String? = nil
    @State private var editingBudgetVal = ""

    private let upiApps: [(name: String, scheme: String)] = [
        ("Google Pay", "gpay"),
        ("PhonePe", "phonepe"),
        ("Paytm", "paytmmp"),
        ("BHIM", "bhim"),
        ("Any UPI", "upi")
    ]

    var body: some View {
        ScrollView {
            VStack(spacing: 12) {
                Button {
                    HapticEngine.shared.play(.light)
                    onOpenAssistant()
                } label: {
                    LiquidGlassCard(cornerRadius: 16, tokens: tokens) {
                        HStack {
                            Image(systemName: "sparkles").foregroundStyle(tokens.accent)
                            Text("Ask Assistant to log or summarize money")
                                .font(.subheadline.weight(.semibold))
                        }
                        .frame(maxWidth: .infinity)
                    }
                }
                .buttonStyle(LiquidPressStyle())

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(BudgetSubTab.allCases) { tab in
                            Button(tab.rawValue) {
                                HapticEngine.shared.play(.selection)
                                activeTab = tab
                            }
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(activeTab == tab ? tokens.accent : Color.primary.opacity(0.08), in: Capsule())
                            .foregroundStyle(activeTab == tab ? .white : .primary)
                        }
                    }
                }

                HStack(spacing: 8) {
                    LiquidGradientButton(title: "Life Wallet Pay", systemImage: "qrcode.viewfinder", tokens: tokens) {
                        activeTab = .lifeWallet
                    }
                    Button {
                        HapticEngine.shared.play(.light)
                        showAddTx = true
                    } label: {
                        Label("Add Entry", systemImage: "plus")
                            .font(.subheadline.weight(.semibold))
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: 15))
                    }
                    .buttonStyle(LiquidPressStyle())
                }

                switch activeTab {
                case .overview:
                    overviewSection
                case .lifeWallet:
                    lifeWalletSection
                case .transactions:
                    transactionsSection
                case .wallets:
                    walletsSection
                case .borrowLend:
                    borrowLendSection
                case .billSplits:
                    billSplitsSection
                case .budgets:
                    categoryBudgetsSection
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .padding(.bottom, 74)
        }
        .onAppear {
            if selectedWalletId.isEmpty { selectedWalletId = store.state.wallets.first?.id ?? "" }
            if selectedCardId.isEmpty { selectedCardId = store.state.savedCards.first?.id ?? "" }
        }
        .alert("Confirm Life Wallet Payment", isPresented: $confirmPendingAlert) {
            Button("Log Payment") {
                if let amt = Double(amountStr), amt > 0 {
                    let appName = upiApps.first(where: { $0.scheme == selectedUpiScheme })?.name ?? "UPI"
                    store.recordLifeWalletPayment(
                        amount: amt,
                        recipientName: recipientName.isEmpty ? recipientUpi : recipientName,
                        instrument: appName,
                        category: payCategory,
                        walletId: selectedWalletId,
                        eventTag: payTag
                    )
                    amountStr = ""; recipientName = ""; recipientUpi = ""
                }
            }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Tap Log Payment after completing ₹\(amountStr) in your UPI app to record it automatically in Life OS.")
        }
        .sheet(isPresented: $showAddTx) { AddTransactionSheet(store: store) }
        .sheet(isPresented: $showAddWallet) { AddWalletSheet(store: store) }
        .sheet(isPresented: $showAddCard) { AddCardSheet(store: store) }
        .sheet(isPresented: $showAddBorrow) { AddBorrowSheet(store: store) }
        .alert("Edit Category Budget", isPresented: Binding(get: { editingBudgetCat != nil }, set: { if !$0 { editingBudgetCat = nil } })) {
            TextField("Monthly limit (₹)", text: $editingBudgetVal)
                .keyboardType(.decimalPad)
            Button("Save") {
                if let cat = editingBudgetCat, let val = Double(editingBudgetVal) {
                    store.updateCategoryBudget(category: cat, limit: val)
                }
                editingBudgetCat = nil
            }
            Button("Cancel", role: .cancel) { editingBudgetCat = nil }
        }
    }

    private var overviewSection: some View {
        VStack(spacing: 12) {
            let monthPrefix = String(DateHelpers.todayString().prefix(7))
            let thisMonth = store.state.transactions.filter { $0.type == .expense && $0.date.hasPrefix(monthPrefix) }
            let grouped = Dictionary(grouping: thisMonth, by: \.category).mapValues { $0.reduce(0) { $0 + $1.amount } }

            LiquidGlassCard(tokens: tokens) {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Spending by Category (This Month)")
                        .font(.headline)
                    if grouped.isEmpty {
                        Text("No expenses yet this month.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(grouped.keys.sorted(), id: \.self) { cat in
                            HStack {
                                Text(cat).font(.subheadline)
                                Spacer()
                                Text("₹\(Int(grouped[cat] ?? 0))")
                                    .font(.subheadline.bold())
                                    .foregroundStyle(tokens.accent)
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(tokens: tokens) {
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text("Recent Transactions").font(.headline)
                        Spacer()
                        Button("View all (\(store.state.transactions.count))") {
                            activeTab = .transactions
                        }
                        .font(.caption.bold())
                        .foregroundStyle(tokens.accent)
                    }
                    if store.state.transactions.isEmpty {
                        Text("No transactions yet. Use Life Wallet Pay or Add Entry.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                    } else {
                        ForEach(store.state.transactions.prefix(5)) { tx in
                            txRow(tx)
                        }
                    }
                }
            }
        }
    }

    private var lifeWalletSection: some View {
        LiquidGlassCard(tokens: tokens) {
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 10) {
                    RoundedRectangle(cornerRadius: 12)
                        .fill(tokens.accentGradient)
                        .frame(width: 38, height: 38)
                        .overlay(Image(systemName: "wallet.pass.fill").foregroundStyle(.white))
                    VStack(alignment: .leading) {
                        Text("Life Wallet").font(.headline)
                        Text("Pay via GPay, PhonePe, Paytm or Card — auto-recorded in Life OS")
                            .font(.caption2)
                            .foregroundStyle(.secondary)
                    }
                }

                Picker("Method", selection: $payMethod) {
                    Text("UPI App").tag("UPI App")
                    Text("Debit / Credit Card").tag("Card")
                }
                .pickerStyle(.segmented)

                TextField("Amount (₹)", text: $amountStr)
                    .textFieldStyle(.roundedBorder)
                    .keyboardType(.decimalPad)

                if payMethod == "UPI App" {
                    TextField("Recipient UPI ID (e.g. merchant@okaxis)", text: $recipientUpi)
                        .textFieldStyle(.roundedBorder)
                        .textInputAutocapitalization(.never)
                    TextField("Recipient / Merchant Name", text: $recipientName)
                        .textFieldStyle(.roundedBorder)

                    Text("Choose UPI App").font(.caption.bold()).foregroundStyle(.secondary)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(upiApps, id: \.scheme) { app in
                                Button(app.name) {
                                    HapticEngine.shared.play(.selection)
                                    selectedUpiScheme = app.scheme
                                }
                                .font(.caption.bold())
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(selectedUpiScheme == app.scheme ? tokens.accent.opacity(0.2) : Color.primary.opacity(0.06), in: Capsule())
                                .foregroundStyle(selectedUpiScheme == app.scheme ? tokens.accent : .primary)
                            }
                        }
                    }
                } else {
                    TextField("Merchant Name", text: $recipientName)
                        .textFieldStyle(.roundedBorder)

                    HStack {
                        Text("Saved Cards").font(.caption.bold()).foregroundStyle(.secondary)
                        Spacer()
                        Button("+ Add Card") { showAddCard = true }
                            .font(.caption.bold())
                            .foregroundStyle(tokens.accent)
                    }
                    if store.state.savedCards.isEmpty {
                        Text("No saved cards yet.").font(.caption).foregroundStyle(.secondary)
                    } else {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(store.state.savedCards) { c in
                                    Button("\(c.cardName) ••\(c.last4)") {
                                        selectedCardId = c.id
                                    }
                                    .font(.caption.bold())
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 6)
                                    .background(selectedCardId == c.id ? tokens.accent.opacity(0.2) : Color.primary.opacity(0.06), in: Capsule())
                                }
                            }
                        }
                    }
                }

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(["Food", "Transport", "Shopping", "Bills", "Other"], id: \.self) { cat in
                            Button(cat) { payCategory = cat }
                                .font(.caption.bold())
                                .padding(.horizontal, 10)
                                .padding(.vertical, 5)
                                .background(payCategory == cat ? tokens.accent.opacity(0.2) : Color.primary.opacity(0.06), in: Capsule())
                        }
                    }
                }

                TextField("Event Tag", text: $payTag)
                    .textFieldStyle(.roundedBorder)

                LiquidGradientButton(
                    title: payMethod == "UPI App" ? "Launch UPI App & Auto-Record" : "Pay & Log Card Expense",
                    systemImage: payMethod == "UPI App" ? "arrow.up.forward.app.fill" : "creditcard.fill",
                    tokens: tokens,
                    haptic: .heavy
                ) {
                    guard let amt = Double(amountStr), amt > 0 else {
                        HapticEngine.shared.play(.error)
                        return
                    }
                    if payMethod == "UPI App" {
                        let cleanUpi = recipientUpi.trimmingCharacters(in: .whitespaces)
                        guard cleanUpi.contains("@") else {
                            HapticEngine.shared.play(.error)
                            store.showToast("Enter a valid UPI ID (e.g. name@okaxis).")
                            return
                        }
                        let pn = recipientName.isEmpty ? (cleanUpi.components(separatedBy: "@").first ?? "Merchant") : recipientName
                        var comps = URLComponents()
                        comps.scheme = selectedUpiScheme
                        comps.host = "upi"
                        comps.path = "/pay"
                        comps.queryItems = [
                            URLQueryItem(name: "pa", value: cleanUpi),
                            URLQueryItem(name: "pn", value: pn),
                            URLQueryItem(name: "am", value: String(format: "%.2f", amt)),
                            URLQueryItem(name: "cu", value: "INR"),
                            URLQueryItem(name: "tn", value: "Life OS: \(payCategory)")
                        ]
                        if let url = comps.url, UIApplication.shared.canOpenURL(url) {
                            UIApplication.shared.open(url)
                        }
                        confirmPendingAlert = true
                    } else {
                        let card = store.state.savedCards.first(where: { $0.id == selectedCardId })
                        let instr = card.map { "\($0.cardName) ••\($0.last4)" } ?? "Debit Card"
                        store.recordLifeWalletPayment(
                            amount: amt,
                            recipientName: recipientName.isEmpty ? "Card Merchant" : recipientName,
                            instrument: instr,
                            category: payCategory,
                            walletId: selectedWalletId,
                            eventTag: payTag
                        )
                        amountStr = ""; recipientName = ""
                    }
                }
            }
        }
    }

    private var transactionsSection: some View {
        VStack(spacing: 10) {
            TextField("Search description or category...", text: $searchQuery)
                .textFieldStyle(.roundedBorder)
            let list = store.state.transactions.filter {
                searchQuery.isEmpty || $0.description.localizedCaseInsensitiveContains(searchQuery) || $0.category.localizedCaseInsensitiveContains(searchQuery)
            }
            LiquidGlassCard(tokens: tokens) {
                VStack(spacing: 10) {
                    if list.isEmpty {
                        Text("No transactions found.").font(.caption).foregroundStyle(.secondary)
                    } else {
                        ForEach(list) { tx in txRow(tx) }
                    }
                }
            }
        }
    }

    private var walletsSection: some View {
        VStack(spacing: 10) {
            HStack {
                Text("Wallets & Accounts").font(.headline)
                Spacer()
                Button("+ Add Wallet") { showAddWallet = true }
                    .font(.caption.bold())
                    .foregroundStyle(tokens.accent)
            }
            ForEach(store.state.wallets) { w in
                LiquidGlassCard(tokens: tokens) {
                    HStack {
                        VStack(alignment: .leading) {
                            Text(w.name).font(.headline)
                            Text(w.walletType).font(.caption).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text("₹\(Int(w.balance))")
                            .font(.title3.bold())
                            .foregroundStyle(tokens.accent)
                    }
                }
            }
        }
    }

    private var borrowLendSection: some View {
        VStack(spacing: 10) {
            HStack {
                Text("Borrow & Lend").font(.headline)
                Spacer()
                Button("+ Add Record") { showAddBorrow = true }
                    .font(.caption.bold())
                    .foregroundStyle(tokens.accent)
            }
            if store.state.borrowLends.isEmpty {
                LiquidGlassCard(tokens: tokens) {
                    Text("No borrow or lend records yet.").font(.caption).foregroundStyle(.secondary)
                }
            } else {
                ForEach(store.state.borrowLends) { item in
                    LiquidGlassCard(tokens: tokens) {
                        HStack {
                            VStack(alignment: .leading) {
                                Text(item.personName).font(.headline)
                                Text(item.isLent ? "Owed to you" : "You owe").font(.caption).foregroundStyle(.secondary)
                            }
                            Spacer()
                            Button(item.isPaid ? "Paid ✓" : "₹\(Int(item.amount))") {
                                store.toggleBorrowPaid(item.id)
                            }
                            .font(.subheadline.bold())
                            .foregroundStyle(item.isPaid ? .green : tokens.accent)
                        }
                    }
                }
            }
        }
    }

    private var billSplitsSection: some View {
        VStack(spacing: 10) {
            LiquidGlassCard(tokens: tokens) {
                VStack(spacing: 8) {
                    Text("Split a Bill").font(.headline).frame(maxWidth: .infinity, alignment: .leading)
                    TextField("Bill title", text: $splitTitle).textFieldStyle(.roundedBorder)
                    TextField("Total (₹)", text: $splitTotal).textFieldStyle(.roundedBorder).keyboardType(.decimalPad)
                    TextField("Participants (comma-separated)", text: $splitPeople).textFieldStyle(.roundedBorder)
                    LiquidGradientButton(title: "Save Bill Split", tokens: tokens) {
                        store.addBillSplit(title: splitTitle, total: Double(splitTotal) ?? 0, participantsCsv: splitPeople)
                        splitTitle = ""; splitTotal = ""
                    }
                }
            }
            ForEach(store.state.billSplits) { s in
                LiquidGlassCard(tokens: tokens) {
                    HStack {
                        VStack(alignment: .leading) {
                            Text(s.title).font(.headline)
                            Text("\(s.participants.joined(separator: ", ")) · ₹\(Int(s.sharePerPerson)) each")
                                .font(.caption).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text("₹\(Int(s.totalAmount))").font(.headline).foregroundStyle(tokens.accent)
                    }
                }
            }
        }
    }

    private var categoryBudgetsSection: some View {
        LiquidGlassCard(tokens: tokens) {
            VStack(alignment: .leading, spacing: 12) {
                Text("Category Budgets").font(.headline)
                ForEach(store.state.categoryBudgets.keys.sorted(), id: \.self) { cat in
                    let limit = store.state.categoryBudgets[cat] ?? 1000
                    let spent = store.state.transactions.filter { $0.type == .expense && $0.category == cat }.reduce(0) { $0 + $1.amount }
                    let ratio = spent / max(1, limit)
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(cat).font(.subheadline.weight(.semibold))
                            Spacer()
                            Text("₹\(Int(spent)) / ₹\(Int(limit))").font(.caption).foregroundStyle(.secondary)
                            Button {
                                editingBudgetCat = cat
                                editingBudgetVal = "\(Int(limit))"
                            } label: {
                                Image(systemName: "pencil").font(.caption).foregroundStyle(tokens.accent)
                            }
                        }
                        GradientProgressBar(progress: ratio, tokens: tokens, isDanger: ratio >= 0.9)
                    }
                }
            }
        }
    }

    private func txRow(_ tx: TransactionItem) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(tx.description).font(.subheadline.weight(.semibold)).lineLimit(1)
                Text([tx.date, tx.category, tx.eventTag].filter { !$0.isEmpty }.joined(separator: " · "))
                    .font(.caption2).foregroundStyle(.secondary)
            }
            Spacer()
            Text("\(tx.type == .expense ? "-" : "+")₹\(Int(tx.amount))")
                .font(.subheadline.bold())
                .foregroundStyle(tx.type == .expense ? .red : .green)
            Button {
                store.deleteTransaction(tx.id)
            } label: {
                Image(systemName: "trash").font(.caption).foregroundStyle(.secondary)
            }
        }
    }
}

private struct AddTransactionSheet: View {
    @ObservedObject var store: LifeOsStore
    @Environment(\.dismiss) private var dismiss
    @State private var amount = ""
    @State private var type: TransactionType = .expense
    @State private var category = "Food"
    @State private var desc = ""
    @State private var tag = ""

    var body: some View {
        NavigationStack {
            Form {
                TextField("Amount (₹)", text: $amount).keyboardType(.decimalPad)
                Picker("Type", selection: $type) {
                    ForEach(TransactionType.allCases) { t in Text(t.label).tag(t) }
                }.pickerStyle(.segmented)
                TextField("Category", text: $category)
                TextField("Description", text: $desc)
                TextField("Event Tag (optional)", text: $tag)
                Button("Save Transaction") {
                    if let amt = Double(amount), amt > 0 {
                        store.addTransaction(amount: amt, type: type, date: DateHelpers.todayString(), category: category, description: desc, walletId: store.state.wallets.first?.id ?? "", eventTag: tag)
                        dismiss()
                    }
                }
            }
            .navigationTitle("Add Transaction")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Close") { dismiss() } } }
        }
    }
}

private struct AddWalletSheet: View {
    @ObservedObject var store: LifeOsStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var type = "Bank Account"
    @State private var balance = ""

    var body: some View {
        NavigationStack {
            Form {
                TextField("Wallet Name", text: $name)
                TextField("Type (Cash, Bank, UPI)", text: $type)
                TextField("Starting Balance (₹)", text: $balance).keyboardType(.decimalPad)
                Button("Save Wallet") {
                    store.addWallet(name: name, type: type, balance: Double(balance) ?? 0)
                    dismiss()
                }
            }
            .navigationTitle("Add Wallet")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Close") { dismiss() } } }
        }
    }
}

private struct AddCardSheet: View {
    @ObservedObject var store: LifeOsStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var last4 = ""
    @State private var network = "Visa"
    @State private var cardType = "Debit Card"

    var body: some View {
        NavigationStack {
            Form {
                TextField("Bank / Card Name", text: $name)
                TextField("Last 4 Digits", text: $last4).keyboardType(.numberPad)
                Picker("Network", selection: $network) {
                    ForEach(["Visa", "Mastercard", "RuPay"], id: \.self) { Text($0) }
                }
                Picker("Card Type", selection: $cardType) {
                    ForEach(["Debit Card", "Credit Card"], id: \.self) { Text($0) }
                }
                Button("Save Card") {
                    store.addSavedCard(name: name, last4: last4, network: network, cardType: cardType)
                    dismiss()
                }
            }
            .navigationTitle("Add Card")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Close") { dismiss() } } }
        }
    }
}

private struct AddBorrowSheet: View {
    @ObservedObject var store: LifeOsStore
    @Environment(\.dismiss) private var dismiss
    @State private var isLent = true
    @State private var person = ""
    @State private var amount = ""
    @State private var dueDate = ""
    @State private var email = ""

    var body: some View {
        NavigationStack {
            Form {
                Picker("Type", selection: $isLent) {
                    Text("I Lent").tag(true)
                    Text("I Borrowed").tag(false)
                }.pickerStyle(.segmented)
                TextField("Person Name", text: $person)
                TextField("Amount (₹)", text: $amount).keyboardType(.decimalPad)
                TextField("Due Date (YYYY-MM-DD)", text: $dueDate)
                TextField("Email (optional)", text: $email).keyboardType(.emailAddress)
                Button("Save Record") {
                    store.addBorrowLend(isLent: isLent, person: person, amount: Double(amount) ?? 0, dueDate: dueDate, email: email)
                    dismiss()
                }
            }
            .navigationTitle("Borrow / Lend")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Close") { dismiss() } } }
        }
    }
}
