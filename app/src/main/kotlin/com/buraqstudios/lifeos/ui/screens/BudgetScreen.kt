package com.buraqstudios.lifeos.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.SendToMobile
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buraqstudios.lifeos.model.*
import com.buraqstudios.lifeos.service.TransactionNotificationListener
import com.buraqstudios.lifeos.ui.theme.GlassCard
import com.buraqstudios.lifeos.ui.theme.GradientProgressBar
import com.buraqstudios.lifeos.ui.theme.HapticStyle
import com.buraqstudios.lifeos.ui.theme.LiquidGradientButton
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsHaptics
import com.buraqstudios.lifeos.ui.theme.LocalLifeOsTokens
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.time.LocalDate

private enum class BudgetTab(val label: String) {
    OVERVIEW("Overview"),
    LIFE_WALLET("Life Wallet"),
    TRANSACTIONS("Transactions"),
    WALLETS("Wallets"),
    BORROW_LEND("Borrow & Lend"),
    BILL_SPLITS("Bill Splits"),
    CATEGORY_BUDGETS("Category Budgets")
}

private data class PendingUpiCheckout(
    val amount: Double,
    val recipientName: String,
    val recipientUpi: String,
    val recipientPhone: String = "",
    val upiAppLabel: String,
    val category: String,
    val walletId: String,
    val eventTag: String
)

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
    onSendBorrowReminder: (BorrowLendItem) -> Unit,
    onAddSavedCard: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeleteSavedCard: (String) -> Unit = {},
    onRecordLifeWalletPayment: (Double, String, String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateCategoryBudget: (String, Double) -> Unit = { _, _ -> }
) {
    val tokens = LocalLifeOsTokens.current
    val haptics = LocalLifeOsHaptics.current
    val view = LocalView.current
    val context = LocalContext.current

    var activeTab by remember { mutableStateOf(BudgetTab.OVERVIEW) }
    var showMoreToolsDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }
    var showAddWalletDialog by remember { mutableStateOf(false) }
    var showAddBorrowDialog by remember { mutableStateOf(false) }
    var editingBudgetCat by remember { mutableStateOf<Pair<String, Double>?>(null) }

    var pendingUpiCheckout by remember { mutableStateOf<PendingUpiCheckout?>(null) }
    var showConfirmUpiDialog by remember { mutableStateOf<PendingUpiCheckout?>(null) }

    val upiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingUpiCheckout ?: return@rememberLauncherForActivityResult
        pendingUpiCheckout = null
        val resp = result.data?.getStringExtra("response").orEmpty()
        val lower = resp.lowercase()
        val txnRef = Regex("""(?:txnid|txnref)=([^&]+)""", RegexOption.IGNORE_CASE)
            .find(resp)?.groupValues?.get(1).orEmpty()

        if (lower.contains("status=success")) {
            haptics?.perform(HapticStyle.SUCCESS, view)
            onRecordLifeWalletPayment(
                pending.amount,
                pending.recipientName.ifBlank { pending.recipientUpi.ifBlank { pending.recipientPhone } },
                pending.upiAppLabel,
                pending.category,
                pending.walletId,
                pending.eventTag,
                txnRef,
                pending.recipientUpi,
                pending.recipientPhone
            )
        } else if (!lower.contains("status=failure")) {
            // Many UPI apps return RESULT_CANCELED or empty extras even after user completes/cancels;
            // offer 1-tap instant confirmation so the record is never lost.
            showConfirmUpiDialog = pending
        }
    }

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
                Icon(Icons.Rounded.AutoAwesome, null, tint = tokens.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ask Assistant", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = tokens.textPrimary)
            }
        }

        // Top sub-tab bar: Overview | Life Wallet | Transactions | More
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple("Overview", BudgetTab.OVERVIEW, activeTab == BudgetTab.OVERVIEW),
                Triple("Life Wallet", BudgetTab.LIFE_WALLET, activeTab == BudgetTab.LIFE_WALLET),
                Triple("Transactions", BudgetTab.TRANSACTIONS, activeTab == BudgetTab.TRANSACTIONS)
            ).forEach { (label, tab, selected) ->
                Surface(
                    onClick = {
                        haptics?.perform(HapticStyle.SELECTION, view)
                        activeTab = tab
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tokens.pillFill else tokens.cardFill,
                    border = BorderStroke(1.dp, if (selected) tokens.accent else tokens.cardBorder)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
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
                onClick = {
                    haptics?.perform(HapticStyle.LIGHT, view)
                    showMoreToolsDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                color = if (activeTab !in listOf(BudgetTab.OVERVIEW, BudgetTab.LIFE_WALLET, BudgetTab.TRANSACTIONS)) tokens.pillFill else tokens.cardFill,
                border = BorderStroke(1.dp, tokens.cardBorder)
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text("More", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
                }
            }
        }

        // Action row: Pay with Life Wallet + Add transaction
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiquidGradientButton(
                text = "Life Wallet Pay",
                icon = Icons.Rounded.QrCodeScanner,
                onClick = { activeTab = BudgetTab.LIFE_WALLET },
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    haptics?.perform(HapticStyle.LIGHT, view)
                    showAddTxDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tokens.cardBorder),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Entry", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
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

                // Auto-Read Bank/UPI/SMS Notifications Card + Live Audit Log
                val listenerActive = remember(state.upiAuditLog.size) {
                    TransactionNotificationListener.isNotificationAccessEnabled(context)
                }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Auto-Read Payment Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = tokens.textPrimary)
                            Surface(
                                shape = CircleShape,
                                color = (if (listenerActive) tokens.success else tokens.danger).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (listenerActive) "Active ✓" else "Access Off",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (listenerActive) tokens.success else tokens.danger,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            "Captures Google Pay, PhonePe, Paytm, Bank & SMS debit/credit notifications automatically.",
                            fontSize = 11.sp,
                            color = tokens.textMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenNotificationAccess,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text(if (listenerActive) "Settings" else "Enable Access", fontSize = 12.sp) }
                            Button(
                                onClick = onTestAutoRead,
                                colors = ButtonDefaults.buttonColors(containerColor = tokens.accent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Test Sample Alert", fontSize = 12.sp) }
                        }

                        if (state.upiAuditLog.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Recent Scan Log", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = tokens.textMuted)
                            state.upiAuditLog.take(3).forEach { log ->
                                val statusColor = when (log.status) {
                                    UpiAuditStatus.ACCEPTED -> tokens.success
                                    UpiAuditStatus.DUPLICATE -> tokens.accent
                                    UpiAuditStatus.REJECTED -> tokens.danger
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${log.appName}: ${log.reason}",
                                        fontSize = 11.sp,
                                        color = tokens.textMuted,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    Text(
                                        log.status.name,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BudgetTab.LIFE_WALLET -> {
                var payMethod by remember { mutableStateOf("Scan QR") } // "Scan QR", "Phone", "UPI ID", "Card"
                var recipientUpi by remember { mutableStateOf("") }
                var recipientPhone by remember { mutableStateOf("") }
                var selectedPhoneHandle by remember { mutableStateOf("@okaxis") }
                var recipientName by remember { mutableStateOf("") }
                var amountStr by remember { mutableStateOf("") }
                var payCategory by remember { mutableStateOf("Food") }
                var payTag by remember { mutableStateOf("#lifewallet") }
                var selectedUpiApp by remember { mutableStateOf("Any UPI App" to "") }
                var selectedWalletId by remember { mutableStateOf(state.wallets.firstOrNull()?.id.orEmpty()) }
                var selectedCardId by remember { mutableStateOf(state.savedCards.firstOrNull()?.id.orEmpty()) }
                var showAddCardDialog by remember { mutableStateOf(false) }
                var qrStatusMsg by remember { mutableStateOf<String?>(null) }

                val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { res ->
                    val contents = res.contents
                    if (!contents.isNullOrBlank()) {
                        haptics?.perform(HapticStyle.SUCCESS, view)
                        try {
                            val parsed = Uri.parse(contents)
                            if (parsed.scheme.equals("upi", true)) {
                                val pa = parsed.getQueryParameter("pa").orEmpty()
                                val pn = parsed.getQueryParameter("pn").orEmpty()
                                val am = parsed.getQueryParameter("am").orEmpty()
                                if (pa.isNotBlank()) recipientUpi = pa
                                if (pn.isNotBlank()) recipientName = pn
                                if (am.isNotBlank() && (am.toDoubleOrNull() ?: 0.0) > 0) amountStr = am
                                qrStatusMsg = "QR Scanned: ${pn.ifBlank { pa }} ($pa)"
                            } else {
                                qrStatusMsg = "Scanned code: $contents"
                            }
                        } catch (_: Exception) {
                            qrStatusMsg = "Scanned: $contents"
                        }
                    }
                }

                val cameraPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        qrLauncher.launch(
                            ScanOptions().apply {
                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                setPrompt("Scan any UPI QR Code (GPay, PhonePe, Paytm, BharatPe)")
                                setBeepEnabled(true)
                                setOrientationLocked(false)
                            }
                        )
                    } else {
                        qrStatusMsg = "Camera permission is needed to scan UPI QR codes."
                    }
                }

                fun launchQrScanner() {
                    haptics?.perform(HapticStyle.MEDIUM, view)
                    val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.CAMERA
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        qrLauncher.launch(
                            ScanOptions().apply {
                                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                setPrompt("Scan any UPI QR Code (GPay, PhonePe, Paytm, BharatPe)")
                                setBeepEnabled(true)
                                setOrientationLocked(false)
                            }
                        )
                    } else {
                        cameraPermLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                }

                val upiApps = listOf(
                    "Any UPI App" to "",
                    "Google Pay" to "com.google.android.apps.nbu.paisa.user",
                    "PhonePe" to "com.phonepe.app",
                    "Paytm" to "net.one97.paytm",
                    "BHIM" to "in.org.npci.upiapp"
                )
                val phoneHandles = listOf("@okaxis", "@ybl", "@paytm", "@ibl", "@axl", "@upi")
                val categories = listOf("Food", "Transport", "Shopping", "Bills", "Other")

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.accentGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Life Wallet", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                                Text("Scan QR, enter Phone Number, or Card — auto-recorded in Life OS", fontSize = 11.sp, color = tokens.textMuted)
                            }
                        }

                        if (state.recentPayees.isNotEmpty()) {
                            Text("Quick Pay Recent", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                state.recentPayees.forEach { p ->
                                    AssistChip(
                                        onClick = {
                                            haptics?.perform(HapticStyle.SELECTION, view)
                                            recipientName = p.name
                                            if (p.upiId.isNotBlank()) {
                                                recipientUpi = p.upiId
                                                payMethod = "UPI ID"
                                            } else if (p.phoneNumber.isNotBlank()) {
                                                recipientPhone = p.phoneNumber
                                                payMethod = "Phone"
                                            }
                                            payCategory = p.defaultCategory
                                            if (p.lastAmount > 0) amountStr = "%.0f".format(p.lastAmount)
                                        },
                                        label = { Text("${p.name} (₹${"%.0f".format(p.lastAmount)})", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Scan QR", "Phone", "UPI ID", "Card").forEach { m ->
                                FilterChip(
                                    selected = payMethod == m,
                                    onClick = {
                                        haptics?.perform(HapticStyle.SELECTION, view)
                                        payMethod = m
                                    },
                                    label = { Text(m, fontSize = 12.sp) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount (₹)") },
                            placeholder = { Text("250") },
                            leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        when (payMethod) {
                            "Scan QR" -> {
                                OutlinedButton(
                                    onClick = { launchQrScanner() },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, tokens.accent),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.QrCodeScanner, null, tint = tokens.accent)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (recipientUpi.isBlank()) "Scan Merchant / Friend UPI QR" else "Rescan UPI QR",
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accent
                                    )
                                }
                                qrStatusMsg?.let { msg ->
                                    Text(msg, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tokens.success)
                                }
                                if (recipientUpi.isNotBlank()) {
                                    OutlinedTextField(
                                        value = recipientName,
                                        onValueChange = { recipientName = it },
                                        label = { Text("Merchant Name (from QR)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text("UPI ID: $recipientUpi", fontSize = 11.sp, color = tokens.textMuted)
                                }
                            }

                            "Phone" -> {
                                OutlinedTextField(
                                    value = recipientPhone,
                                    onValueChange = {
                                        val digits = it.filter { ch -> ch.isDigit() }.take(10)
                                        recipientPhone = digits
                                    },
                                    label = { Text("10-Digit Mobile Number") },
                                    placeholder = { Text("9876543210") },
                                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("Recipient Name (optional)") },
                                    placeholder = { Text("Friend / Shop Name") },
                                    leadingIcon = { Icon(Icons.Rounded.Person, null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Phone UPI Handle (or open app directly below)", fontSize = 11.sp, color = tokens.textMuted)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    phoneHandles.forEach { handle ->
                                        FilterChip(
                                            selected = selectedPhoneHandle == handle,
                                            onClick = {
                                                haptics?.perform(HapticStyle.SELECTION, view)
                                                selectedPhoneHandle = handle
                                            },
                                            label = { Text(handle, fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }

                            "UPI ID" -> {
                                OutlinedTextField(
                                    value = recipientUpi,
                                    onValueChange = { recipientUpi = it },
                                    label = { Text("Recipient UPI ID") },
                                    placeholder = { Text("merchant@okaxis") },
                                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("Recipient / Merchant Name") },
                                    placeholder = { Text("Swiggy, Cafe, Friend") },
                                    leadingIcon = { Icon(Icons.Rounded.Storefront, null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            else -> {
                                OutlinedTextField(
                                    value = recipientName,
                                    onValueChange = { recipientName = it },
                                    label = { Text("Merchant / Payee Name") },
                                    placeholder = { Text("Amazon, Fuel Station") },
                                    leadingIcon = { Icon(Icons.Rounded.CreditCard, null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Saved Cards", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                                    TextButton(onClick = { showAddCardDialog = true }) {
                                        Text("+ Add Card", fontSize = 12.sp, color = tokens.accent)
                                    }
                                }
                                if (state.savedCards.isEmpty()) {
                                    Text(
                                        "No saved cards yet. Tap + Add Card to link your Debit/Credit card.",
                                        fontSize = 12.sp,
                                        color = tokens.textMuted
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.savedCards.forEach { card ->
                                            FilterChip(
                                                selected = selectedCardId == card.id,
                                                onClick = {
                                                    haptics?.perform(HapticStyle.SELECTION, view)
                                                    selectedCardId = card.id
                                                },
                                                label = { Text("${card.cardName} ••${card.last4}", fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (payMethod != "Card") {
                            Text("Choose UPI App", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                upiApps.forEach { pair ->
                                    FilterChip(
                                        selected = selectedUpiApp.first == pair.first,
                                        onClick = {
                                            haptics?.perform(HapticStyle.SELECTION, view)
                                            selectedUpiApp = pair
                                        },
                                        label = { Text(pair.first, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = payCategory == cat,
                                    onClick = {
                                        haptics?.perform(HapticStyle.SELECTION, view)
                                        payCategory = cat
                                    },
                                    label = { Text(cat, fontSize = 11.sp) }
                                )
                            }
                        }

                        if (state.wallets.isNotEmpty()) {
                            Text("Deduct from Wallet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.textMuted)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.wallets.forEach { w ->
                                    FilterChip(
                                        selected = selectedWalletId == w.id,
                                        onClick = { selectedWalletId = w.id },
                                        label = { Text("${w.name} (₹${"%.0f".format(w.balance)})", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = payTag,
                            onValueChange = { payTag = it },
                            label = { Text("Event Tag") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        LiquidGradientButton(
                            text = if (payMethod != "Card") "Pay via ${selectedUpiApp.first} & Auto-Record" else "Pay & Log Card Expense",
                            icon = if (payMethod != "Card") Icons.AutoMirrored.Rounded.SendToMobile else Icons.Rounded.CreditScore,
                            hapticStyle = HapticStyle.HEAVY,
                            onClick = {
                                val amt = amountStr.toDoubleOrNull() ?: 0.0
                                if (amt <= 0.0) {
                                    haptics?.perform(HapticStyle.ERROR, view)
                                    return@LiquidGradientButton
                                }
                                if (payMethod != "Card") {
                                    val resolvedUpi = when (payMethod) {
                                        "Phone" -> if (recipientPhone.length == 10) "$recipientPhone$selectedPhoneHandle" else ""
                                        else -> recipientUpi.trim()
                                    }
                                    if (payMethod == "Scan QR" && resolvedUpi.isBlank()) {
                                        launchQrScanner()
                                        return@LiquidGradientButton
                                    }
                                    if (payMethod == "Phone" && recipientPhone.length != 10) {
                                        haptics?.perform(HapticStyle.ERROR, view)
                                        return@LiquidGradientButton
                                    }
                                    if (payMethod == "UPI ID" && !resolvedUpi.contains("@")) {
                                        haptics?.perform(HapticStyle.ERROR, view)
                                        return@LiquidGradientButton
                                    }

                                    val pn = recipientName.trim().ifBlank {
                                        if (recipientPhone.isNotBlank()) recipientPhone else resolvedUpi.substringBefore("@")
                                    }
                                    val upiUri = Uri.Builder()
                                        .scheme("upi")
                                        .authority("pay")
                                        .appendQueryParameter("pa", resolvedUpi)
                                        .appendQueryParameter("pn", pn)
                                        .appendQueryParameter("am", "%.2f".format(amt))
                                        .appendQueryParameter("cu", "INR")
                                        .appendQueryParameter("tn", "Life OS: $payCategory")
                                        .build()

                                    val pending = PendingUpiCheckout(
                                        amount = amt,
                                        recipientName = pn,
                                        recipientUpi = resolvedUpi,
                                        recipientPhone = recipientPhone,
                                        upiAppLabel = selectedUpiApp.first,
                                        category = payCategory,
                                        walletId = selectedWalletId,
                                        eventTag = payTag
                                    )
                                    pendingUpiCheckout = pending

                                    val intent = Intent(Intent.ACTION_VIEW, upiUri).apply {
                                        if (selectedUpiApp.second.isNotBlank()) {
                                            setPackage(selectedUpiApp.second)
                                        }
                                    }
                                    try {
                                        upiLauncher.launch(intent)
                                    } catch (_: Exception) {
                                        try {
                                            upiLauncher.launch(Intent.createChooser(Intent(Intent.ACTION_VIEW, upiUri), "Pay with UPI"))
                                        } catch (_: Exception) {
                                            pendingUpiCheckout = null
                                            showConfirmUpiDialog = pending
                                        }
                                    }
                                } else {
                                    val card = state.savedCards.firstOrNull { it.id == selectedCardId }
                                    val instrument = card?.let { "${it.cardName} ••${it.last4}" } ?: "Debit Card"
                                    onRecordLifeWalletPayment(
                                        amt,
                                        recipientName.ifBlank { "Card Merchant" },
                                        instrument,
                                        payCategory,
                                        selectedWalletId,
                                        payTag,
                                        "",
                                        "",
                                        ""
                                    )
                                    amountStr = ""
                                    recipientName = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (payMethod == "Phone" && selectedUpiApp.second.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                                    val pn = recipientName.ifBlank { recipientPhone.ifBlank { selectedUpiApp.first } }
                                    val pending = PendingUpiCheckout(
                                        amount = if (amt > 0) amt else 100.0,
                                        recipientName = pn,
                                        recipientUpi = "",
                                        recipientPhone = recipientPhone,
                                        upiAppLabel = selectedUpiApp.first,
                                        category = payCategory,
                                        walletId = selectedWalletId,
                                        eventTag = payTag
                                    )
                                    val launchApp = context.packageManager.getLaunchIntentForPackage(selectedUpiApp.second)
                                    if (launchApp != null) {
                                        pendingUpiCheckout = pending
                                        upiLauncher.launch(launchApp)
                                    } else {
                                        showConfirmUpiDialog = pending
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open ${selectedUpiApp.first} App Directly (Pay by Phone) & Log", fontSize = 12.sp)
                            }
                        }
                    }
                }

                if (showAddCardDialog) {
                    var cName by remember { mutableStateOf("") }
                    var cLast4 by remember { mutableStateOf("") }
                    var cNet by remember { mutableStateOf("Visa") }
                    var cType by remember { mutableStateOf("Debit Card") }
                    AlertDialog(
                        onDismissRequest = { showAddCardDialog = false },
                        title = { Text("Add Debit / Credit Card") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Bank / Card Name") }, singleLine = true)
                                OutlinedTextField(
                                    value = cLast4,
                                    onValueChange = { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) cLast4 = it },
                                    label = { Text("Last 4 Digits") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Visa", "Mastercard", "RuPay").forEach { n ->
                                        FilterChip(selected = cNet == n, onClick = { cNet = n }, label = { Text(n, fontSize = 11.sp) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Debit Card", "Credit Card").forEach { t ->
                                        FilterChip(selected = cType == t, onClick = { cType = t }, label = { Text(t, fontSize = 11.sp) })
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                onAddSavedCard(cName, cLast4, cNet, cType)
                                showAddCardDialog = false
                            }) { Text("Save Card") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddCardDialog = false }) { Text("Cancel") }
                        }
                    )
                }
            }

            BudgetTab.TRANSACTIONS -> {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search description or reference...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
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
                                Icon(Icons.Rounded.AccountBalanceWallet, null, tint = tokens.accent)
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Category Budgets", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                        state.categoryBudgets.forEach { (cat, limit) ->
                            val spent = state.transactions
                                .filter { it.type == TransactionType.EXPENSE && it.category == cat }
                                .sumOf { it.amount }
                            val ratio = (spent / limit).toFloat().coerceIn(0f, 1f)
                            Column {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("₹${"%.0f".format(spent)} / ₹${"%.0f".format(limit)}", fontSize = 12.sp, color = tokens.textMuted)
                                        IconButton(
                                            onClick = {
                                                haptics?.perform(HapticStyle.LIGHT, view)
                                                editingBudgetCat = cat to limit
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, "Edit limit", tint = tokens.accent, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                GradientProgressBar(
                                    progress = ratio,
                                    height = 7.dp,
                                    isDanger = ratio >= 0.9f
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

    showConfirmUpiDialog?.let { pending ->
        AlertDialog(
            onDismissRequest = { showConfirmUpiDialog = null },
            icon = { Icon(Icons.Rounded.Verified, null, tint = tokens.accent, modifier = Modifier.size(30.dp)) },
            title = { Text("Confirm Life Wallet Payment", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Did you complete ₹${"%.0f".format(pending.amount)} to ${pending.recipientName} (${pending.recipientUpi}) via ${pending.upiAppLabel}? Tap Log Payment to record it in your Budget & Wallet immediately.",
                    fontSize = 13.sp,
                    color = tokens.textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics?.perform(HapticStyle.SUCCESS, view)
                        onRecordLifeWalletPayment(
                            pending.amount,
                            pending.recipientName,
                            pending.upiAppLabel,
                            pending.category,
                            pending.walletId,
                            pending.eventTag,
                            "",
                            pending.recipientUpi,
                            pending.recipientPhone
                        )
                        showConfirmUpiDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tokens.accent)
                ) { Text("Log Payment") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmUpiDialog = null }) { Text("Cancel") }
            }
        )
    }

    editingBudgetCat?.let { (cat, currentLimit) ->
        var limitText by remember(cat) { mutableStateOf("%.0f".format(currentLimit)) }
        AlertDialog(
            onDismissRequest = { editingBudgetCat = null },
            title = { Text("Edit $cat Monthly Budget") },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Monthly Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val v = limitText.toDoubleOrNull() ?: currentLimit
                    onUpdateCategoryBudget(cat, v)
                    editingBudgetCat = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingBudgetCat = null }) { Text("Cancel") }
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
                Icon(Icons.Rounded.Edit, "Edit", tint = textMuted, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = textMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}
