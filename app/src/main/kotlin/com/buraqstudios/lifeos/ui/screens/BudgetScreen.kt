package com.buraqstudios.lifeos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.*
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import java.time.LocalDate

private enum class BudgetTab(val label: String) {
    OVERVIEW("Overview"),
    TRANSACTIONS("Transactions"),
    WALLETS("Wallets"),
    BORROW_LEND("Borrow & Lend"),
    BILL_SPLITS("Bill Splits"),
    CATEGORY_BUDGETS("Category Budgets")
}

@Composable
fun BudgetScreen(
    state: LifeOsState,
    onOpenAssistant: () -> Unit,
    onAddTransaction: (Double, TransactionType, String, String, String, String, String) -> Unit,
    onUpdateTransaction: (String, Double, TransactionType, String, String, String, String) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onAddWallet: (String, String, Double) -> Unit,
    onAddBorrowLend: (Boolean, String, Double, String, String) -> Unit,
    onToggleBorrowLendPaid: (String) -> Unit,
    onDeleteBorrowLend: (String) -> Unit,
    onAddBillSplit: (String, Double, String) -> Unit,
    onResetBudget: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onTestAutoRead: () -> Unit,
    onSendBorrowReminder: (BorrowLendItem) -> Unit
) {
    val tokens = LocalLifeOsTokens.current
    var activeTab by remember { mutableStateOf(BudgetTab.OVERVIEW) }
    var showMoreToolsDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }
    var showAddWalletDialog by remember { mutableStateOf(false) }
    var showAddBorrowDialog by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("All types") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Budget", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)

        // Ask Gemini / Assistant shortcut
        GlassCard(onClick = onOpenAssistant, cornerRadius = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ask Assistant", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = tokens.textPrimary)
            }
        }

        // Top sub-tab bar: Overview | Transactions | More
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple("Overview", BudgetTab.OVERVIEW, activeTab == BudgetTab.OVERVIEW),
                Triple("Transactions", BudgetTab.TRANSACTIONS, activeTab == BudgetTab.TRANSACTIONS)
            ).forEach { (label, tab, selected) ->
                Surface(
                    onClick = { activeTab = tab },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tokens.pillFill else tokens.cardFill,
                    border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.cardBorder)
                ) {
                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) tokens.accent else tokens.textPrimary
                        )
                    }
                }
            }

            Surface(
                onClick = { showMoreToolsDialog = true },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = if (activeTab !in listOf(BudgetTab.OVERVIEW, BudgetTab.TRANSACTIONS)) tokens.pillFill else tokens.cardFill,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("More", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                }
            }
        }

        // Action row: + Add transaction
        Button(
            onClick = { showAddTxDialog = true },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
            modifier = Modifier.fillMaxWidth().height(44.dp)
        ) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add transaction", fontWeight = FontWeight.SemiBold)
        }

        when (activeTab) {
            BudgetTab.OVERVIEW -> {
                // Monthly bar chart
                val monthlyMap = state.transactions
                    .filter { it.type == TransactionType.EXPENSE }
                    .groupBy { it.date.take(7) }
                    .mapValues { (_, list) -> list.sumOf { it.amount } }
                    .toSortedMap()

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Monthly Expenses", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Spacer(Modifier.height(12.dp))
                        if (monthlyMap.isEmpty()) {
                            Text("No expenses recorded yet.", fontSize = 13.sp, color = tokens.textMuted)
                        } else {
                            val maxVal = monthlyMap.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
                            Row(
                                modifier = Modifier.fillMaxWidth().height(110.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                monthlyMap.entries.toList().takeLast(6).forEach { (month, total) ->
                                    val fraction = (total / maxVal).toFloat().coerceIn(0.1f, 1f)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Text("₹${"%.0f".format(total)}", fontSize = 9.sp, color = tokens.textMuted)
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.65f)
                                                .height((70 * fraction).dp)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                                .background(tokens.accent)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(month.takeLast(2), fontSize = 10.sp, color = tokens.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                // Spending by Category
                val currentMonth = LocalDate.now().toString().take(7)
                val thisMonthExpenses = state.transactions.filter {
                    it.type == TransactionType.EXPENSE && it.date.startsWith(currentMonth)
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Spending by Category (This Month)", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        if (thisMonthExpenses.isEmpty()) {
                            Text("No expenses yet this month. Add a transaction to view category insights.", fontSize = 12.sp, color = tokens.textMuted)
                        } else {
                            thisMonthExpenses.groupBy { it.category }.forEach { (cat, list) ->
                                val sum = list.sumOf { it.amount }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat, fontSize = 13.sp, color = tokens.textPrimary)
                                    Text("₹${"%.0f".format(sum)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = tokens.accent)
                                }
                            }
                        }
                    }
                }

                // Recent Transactions
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                            Text(
                                "View all (${state.transactions.size})",
                                fontSize = 12.sp,
                                color = tokens.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { activeTab = BudgetTab.TRANSACTIONS }
                            )
                        }
                        state.transactions.take(5).forEach { tx ->
                            TransactionRow(
                                tx = tx,
                                dangerColor = tokens.danger,
                                successColor = tokens.success,
                                textPrimary = tokens.textPrimary,
                                textMuted = tokens.textMuted,
                                onEdit = { editingTx = tx },
                                onDelete = { onDeleteTransaction(tx.id) }
                            )
                        }
                    }
                }

                // Auto-Read Bank/UPI Notifications Card
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Auto-Read Payment Notifications", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = tokens.textPrimary)
                        Text("Automatically capture UPI/Bank alerts here, then edit category & event tag.", fontSize = 11.sp, color = tokens.textMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenNotificationAccess,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Enable Access", fontSize = 12.sp) }
                            Button(
                                onClick = onTestAutoRead,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Test Sample Alert", fontSize = 12.sp) }
                        }
                    }
                }
            }

            BudgetTab.TRANSACTIONS -> {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search description or reference...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All types", "Expense", "Income").forEach { f ->
                        FilterChip(
                            selected = typeFilter == f,
                            onClick = { typeFilter = f },
                            label = { Text(f, fontSize = 12.sp) }
                        )
                    }
                }

                val filtered = state.transactions.filter { tx ->
                    val matchesSearch = searchQuery.isBlank() ||
                        tx.description.contains(searchQuery, true) ||
                        tx.category.contains(searchQuery, true) ||
                        tx.eventTag.contains(searchQuery, true)
                    val matchesType = when (typeFilter) {
                        "Expense" -> tx.type == TransactionType.EXPENSE
                        "Income" -> tx.type == TransactionType.INCOME
                        else -> true
                    }
                    matchesSearch && matchesType
                }

                Text("${filtered.size} transactions", fontSize = 12.sp, color = tokens.textMuted)

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (filtered.isEmpty()) {
                            Text("No transactions found.", color = tokens.textMuted, fontSize = 13.sp)
                        } else {
                            filtered.forEach { tx ->
                                TransactionRow(
                                    tx = tx,
                                    dangerColor = tokens.danger,
                                    successColor = tokens.success,
                                    textPrimary = tokens.textPrimary,
                                    textMuted = tokens.textMuted,
                                    onEdit = { editingTx = tx },
                                    onDelete = { onDeleteTransaction(tx.id) }
                                )
                            }
                        }
                    }
                }
            }

            BudgetTab.WALLETS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wallets & Accounts", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Button(
                        onClick = { showAddWalletDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ Add Wallet", fontSize = 12.sp)
                    }
                }

                state.wallets.forEach { w ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.AccountBalanceWallet, null, tint = tokens.accent)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(w.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.textPrimary)
                                    Text(w.walletType, fontSize = 12.sp, color = tokens.textMuted)
                                }
                            }
                            Text("₹${"%.0f".format(w.balance)}", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = tokens.accent)
                        }
                    }
                }
            }

            BudgetTab.BORROW_LEND -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Borrow & Lend Tracker", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text("Keep track of debt & money owed", fontSize = 12.sp, color = tokens.textMuted)
                    }
                    Button(
                        onClick = { showAddBorrowDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ Add Record", fontSize = 12.sp)
                    }
                }

                if (state.borrowLends.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No debt or credit records found. Add one to track money lent or borrowed.",
                            color = tokens.textMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    state.borrowLends.forEach { item ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(item.personName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = tokens.textPrimary)
                                        Text(
                                            text = (if (item.isLent) "Owed to you" else "You owe") +
                                                if (item.dueDate.isNotBlank()) " · Due: ${item.dueDate}" else "",
                                            fontSize = 12.sp,
                                            color = tokens.textMuted
                                        )
                                        if (item.email.isNotBlank()) {
                                            Text(item.email, fontSize = 11.sp, color = tokens.textMuted)
                                        }
                                    }
                                    Text(
                                        text = if (item.isPaid) "Paid" else "₹${"%.0f".format(item.amount)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = if (item.isPaid) tokens.success else tokens.accent
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleBorrowLendPaid(item.id) }, shape = RoundedCornerShape(10.dp)) {
                                         Text(if (item.isPaid) "Reopen" else "Mark paid", fontSize = 12.sp)
                                     }
                                     if (!item.isPaid) {
                                         Button(
                                             onClick = { onSendBorrowReminder(item) },
                                             colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                                             shape = RoundedCornerShape(10.dp)
                                         ) {
                                             Text("Remind", fontSize = 12.sp)
                                         }
                                     }
                                     TextButton(onClick = { onDeleteBorrowLend(item.id) }) {
                                         Text("Delete", color = tokens.danger, fontSize = 12.sp)
                                     }
                                 }
                            }
                        }
                    }
                }
            }

            BudgetTab.BILL_SPLITS -> {
                var billTitle by remember { mutableStateOf("") }
                var billTotal by remember { mutableStateOf("") }
                var participants by remember { mutableStateOf("Me, Ali, Ahmed") }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Split a bill", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        Text("Enter what each person paid. Shares are equal; remaining dues account for every payer.", fontSize = 12.sp, color = tokens.textMuted)
                        OutlinedTextField(
                            value = billTitle,
                            onValueChange = { billTitle = it },
                            label = { Text("Bill title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = billTotal,
                            onValueChange = { billTotal = it },
                            label = { Text("Total (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = participants,
                            onValueChange = { participants = it },
                            label = { Text("Participants separated by commas") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val amt = billTotal.toDoubleOrNull() ?: 0.0
                                onAddBillSplit(billTitle, amt, participants)
                                billTitle = ""
                                billTotal = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save bill split")
                        }
                    }
                }

                state.billSplits.forEach { split ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(split.title, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                                Text("₹${"%.0f".format(split.totalAmount)}", fontWeight = FontWeight.Bold, color = tokens.accent)
                            }
                            Text(
                                "${split.participants.joinToString(", ")} · ₹${"%.0f".format(split.sharePerPerson)} each",
                                fontSize = 12.sp,
                                color = tokens.textMuted
                            )
                        }
                    }
                }
            }

            BudgetTab.CATEGORY_BUDGETS -> {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Category Budgets", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        state.categoryBudgets.forEach { (cat, limit) ->
                            val spent = state.transactions
                                .filter { it.type == TransactionType.EXPENSE && it.category == cat }
                                .sumOf { it.amount }
                            val ratio = (spent / limit).toFloat().coerceIn(0f, 1f)
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cat, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                    Text("₹${"%.0f".format(spent)} / ₹${"%.0f".format(limit)}", fontSize = 12.sp, color = tokens.textMuted)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = if (ratio >= 0.9f) tokens.danger else tokens.accent,
                                    trackColor = tokens.pillFill,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        TextButton(onClick = onResetBudget) {
            Text("Reset budget data", color = tokens.danger, fontSize = 12.sp)
        }
    }

    // More budget tools modal
    if (showMoreToolsDialog) {
        AlertDialog(
            onDismissRequest = { showMoreToolsDialog = false },
            title = { Text("More budget tools") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Category budgets" to BudgetTab.CATEGORY_BUDGETS,
                        "Wallets & accounts" to BudgetTab.WALLETS,
                        "Borrow & lend" to BudgetTab.BORROW_LEND,
                        "Bill splits" to BudgetTab.BILL_SPLITS
                    ).forEach { (label, tab) ->
                        Surface(
                            onClick = {
                                activeTab = tab
                                showMoreToolsDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.pillFill,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoreToolsDialog = false }) { Text("Close") }
            }
        )
    }

    // Add Transaction Dialog
    if (showAddTxDialog) {
        var amount by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(TransactionType.EXPENSE) }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var category by remember { mutableStateOf("Other") }
        var desc by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("") }
        val walletId = state.wallets.firstOrNull()?.id ?: ""

        AlertDialog(
            onDismissRequest = { showAddTxDialog = false },
            title = { Text("Add transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Event tag (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onAddTransaction(amt, type, date, category, desc, walletId, tag)
                        showAddTxDialog = false
                    }
                }) { Text("Add transaction") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTxDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add Wallet Dialog
    if (showAddWalletDialog) {
        var name by remember { mutableStateOf("") }
        var walletType by remember { mutableStateOf("Bank Account") }
        var balance by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddWalletDialog = false },
            title = { Text("Add New Wallet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Wallet Name") }, singleLine = true)
                    OutlinedTextField(value = walletType, onValueChange = { walletType = it }, label = { Text("Type (Bank / Cash)") }, singleLine = true)
                    OutlinedTextField(
                        value = balance,
                        onValueChange = { balance = it },
                        label = { Text("Starting Balance (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddWallet(name, walletType, balance.toDoubleOrNull() ?: 0.0)
                    showAddWalletDialog = false
                }) { Text("Save Wallet") }
            },
            dismissButton = {
                TextButton(onClick = { showAddWalletDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add Borrow / Lend Dialog
    if (showAddBorrowDialog) {
        var isLent by remember { mutableStateOf(true) }
        var person by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddBorrowDialog = false },
            title = { Text("Track Borrow / Lend") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = isLent, onClick = { isLent = true }, label = { Text("I Lent") })
                        FilterChip(selected = !isLent, onClick = { isLent = false }, label = { Text("I Borrowed") })
                    }
                    OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("Person's Name") }, singleLine = true)
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Contact email (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddBorrowLend(isLent, person, amount.toDoubleOrNull() ?: 0.0, due, email)
                    showAddBorrowDialog = false
                }) { Text("Save Record") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBorrowDialog = false }) { Text("Cancel") }
            }
        )
    }

    editingTx?.let { current ->
        var amount by remember(current.id) { mutableStateOf(current.amount.toString()) }
        var type by remember(current.id) { mutableStateOf(current.type) }
        var date by remember(current.id) { mutableStateOf(current.date) }
        var category by remember(current.id) { mutableStateOf(current.category) }
        var desc by remember(current.id) { mutableStateOf(current.description) }
        var tag by remember(current.id) { mutableStateOf(current.eventTag) }

        AlertDialog(
            onDismissRequest = { editingTx = null },
            title = { Text("Edit transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (Food, Bills, etc.)") }, singleLine = true)
                    OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Event tag (e.g. #party)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amount.toDoubleOrNull() ?: current.amount
                    onUpdateTransaction(current.id, amt, type, date, category, desc, tag)
                    editingTx = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTx = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TransactionRow(
    tx: TransactionItem,
    dangerColor: Color,
    successColor: Color,
    textPrimary: Color,
    textMuted: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.description, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = textPrimary)
            Text(
                text = listOf(tx.date, tx.category, tx.eventTag).filter { it.isNotBlank() }.joinToString(" · "),
                fontSize = 11.sp,
                color = textMuted
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val prefix = if (tx.type == TransactionType.EXPENSE) "-" else "+"
            Text(
                text = "${prefix}₹${"%.0f".format(tx.amount)}",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = if (tx.type == TransactionType.EXPENSE) dangerColor else successColor
            )
            IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Edit, "Edit", tint = textMuted, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.DeleteOutline, "Delete", tint = textMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}
