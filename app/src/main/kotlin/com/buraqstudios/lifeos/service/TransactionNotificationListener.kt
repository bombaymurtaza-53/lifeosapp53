package com.buraqstudios.lifeos.service

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.buraqstudios.lifeos.data.LifeOsRepository
import com.buraqstudios.lifeos.model.TransactionItem
import com.buraqstudios.lifeos.model.TransactionType
import java.time.LocalDate
import java.util.UUID

data class ParsedBankNotification(
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val description: String
)

object NotificationTxParser {
    private val AMOUNT_REGEX = Regex("""(?:₹|Rs\.?|INR)\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val DEBIT_KEYWORDS = listOf("debited", "spent", "paid", "sent", "withdrawn", "purchase", "payment of")
    private val CREDIT_KEYWORDS = listOf("credited", "received", "deposited", "refund", "cashback")
    private val FINANCE_HINTS = listOf("upi", "bank", "a/c", "acct", "gpay", "phonepe", "paytm", "hdfc", "icici", "sbi", "axis", "kotak", "debited", "credited", "₹", "rs.", "inr")

    fun parse(title: String, text: String, bigText: String = ""): ParsedBankNotification? {
        val combined = "$title $text $bigText".trim()
        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        if (FINANCE_HINTS.none { lower.contains(it) }) return null

        val match = AMOUNT_REGEX.find(combined) ?: return null
        val amount = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0) return null

        val isIncome = CREDIT_KEYWORDS.any { lower.contains(it) } && DEBIT_KEYWORDS.none { lower.contains(it) }
        val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        val toMatch = Regex("""(?:to|at|from)\s+([A-Za-z0-9 &._-]{2,28})(?:\s+(?:via|on|ref|upi|$))""", RegexOption.IGNORE_CASE).find(combined)
        val merchant = toMatch?.groupValues?.get(1)?.trim()
            ?: title.ifBlank { text.take(36) }.ifBlank { "Auto-detected" }

        return ParsedBankNotification(
            amount = amount,
            type = txType,
            category = guessCategory(lower),
            description = "$merchant (Auto)"
        )
    }

    private fun guessCategory(lower: String): String = when {
        listOf("swiggy", "zomato", "food", "cafe", "restaurant", "tea", "coffee", "wada", "vada", "snack").any { lower.contains(it) } -> "Food"
        listOf("uber", "ola", "rapido", "metro", "petrol", "fuel", "irctc", "flight").any { lower.contains(it) } -> "Transport"
        listOf("amazon", "flipkart", "myntra", "mart", "store", "shop").any { lower.contains(it) } -> "Shopping"
        listOf("jio", "airtel", "electricity", "bill", "recharge", "wifi").any { lower.contains(it) } -> "Bills"
        else -> "Other"
    }
}

class TransactionNotificationListener : NotificationListenerService() {

    companion object {
        const val ACTION_AUTO_TX_ADDED = "com.buraqstudios.lifeos.AUTO_TX_ADDED"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val parsed = NotificationTxParser.parse(title, text, bigText) ?: return

        val repo = LifeOsRepository(applicationContext)
        val state = repo.loadState()
        if (!state.profile.autoReadNotifications) return

        val walletId = state.wallets.firstOrNull()?.id.orEmpty()
        val tx = TransactionItem(
            id = UUID.randomUUID().toString(),
            amount = parsed.amount,
            type = parsed.type,
            date = LocalDate.now().toString(),
            category = parsed.category,
            description = parsed.description,
            walletId = walletId,
            eventTag = "#auto"
        )

        val updatedWallets = state.wallets.map { w ->
            if (w.id == walletId) {
                val delta = if (parsed.type == TransactionType.INCOME) parsed.amount else -parsed.amount
                w.copy(balance = w.balance + delta)
            } else w
        }

        repo.saveState(
            state.copy(
                transactions = listOf(tx) + state.transactions,
                wallets = updatedWallets
            )
        )

        postAutoTxNotification(parsed.amount, parsed.category, parsed.description)
        com.buraqstudios.lifeos.widget.LifeOsWidgetProvider.refreshAll(applicationContext)
        sendBroadcast(Intent(ACTION_AUTO_TX_ADDED).setPackage(packageName))
    }

    private fun postAutoTxNotification(amount: Double, category: String, desc: String) {
        val nm = getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.createNotificationChannel(
            android.app.NotificationChannel("lifeos_auto_tx", "Auto-Read Transactions", android.app.NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notif = androidx.core.app.NotificationCompat.Builder(this, "lifeos_auto_tx")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("Auto-Captured: ₹${"%.0f".format(amount)} ($category)")
            .setContentText("$desc · Tap to edit category or event tag")
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }
}
