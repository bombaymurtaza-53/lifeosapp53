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

class TransactionNotificationListener : NotificationListenerService() {

    companion object {
        const val ACTION_AUTO_TX_ADDED = "com.buraqstudios.lifeos.AUTO_TX_ADDED"
        private val AMOUNT_REGEX = Regex("""(?:₹|Rs\.?|INR)\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
        private val DEBIT_KEYWORDS = listOf("debited", "spent", "paid", "sent", "withdrawn", "purchase", "payment of")
        private val CREDIT_KEYWORDS = listOf("credited", "received", "deposited", "refund", "cashback")
        private val FINANCE_HINTS = listOf("upi", "bank", "a/c", "acct", "gpay", "phonepe", "paytm", "hdfc", "icici", "sbi", "axis", "kotak", "debited", "credited", "₹", "rs.", "inr")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val combined = "$title $text $bigText".trim()
        if (combined.isBlank()) return

        val lower = combined.lowercase()
        if (FINANCE_HINTS.none { lower.contains(it) }) return

        val match = AMOUNT_REGEX.find(combined) ?: return
        val amount = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return
        if (amount <= 0) return

        val repo = LifeOsRepository(applicationContext)
        val state = repo.loadState()
        if (!state.profile.autoReadNotifications) return

        val isIncome = CREDIT_KEYWORDS.any { lower.contains(it) } && DEBIT_KEYWORDS.none { lower.contains(it) }
        val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        val merchant = title.ifBlank { text.take(40) }.ifBlank { "Auto-detected" }
        val walletId = state.wallets.firstOrNull()?.id.orEmpty()

        val tx = TransactionItem(
            id = UUID.randomUUID().toString(),
            amount = amount,
            type = txType,
            date = LocalDate.now().toString(),
            category = guessCategory(lower),
            description = "$merchant (Auto)",
            walletId = walletId,
            eventTag = "#auto"
        )

        val updatedWallets = state.wallets.map { w ->
            if (w.id == walletId) {
                val delta = if (txType == TransactionType.INCOME) amount else -amount
                w.copy(balance = w.balance + delta)
            } else w
        }

        repo.saveState(
            state.copy(
                transactions = listOf(tx) + state.transactions,
                wallets = updatedWallets
            )
        )

        sendBroadcast(Intent(ACTION_AUTO_TX_ADDED).setPackage(packageName))
    }

    private fun guessCategory(lower: String): String = when {
        listOf("swiggy", "zomato", "food", "cafe", "restaurant", "tea", "coffee", "wada", "vada", "snack").any { lower.contains(it) } -> "Food"
        listOf("uber", "ola", "rapido", "metro", "petrol", "fuel", "irctc", "flight").any { lower.contains(it) } -> "Transport"
        listOf("amazon", "flipkart", "myntra", "mart", "store", "shop").any { lower.contains(it) } -> "Shopping"
        listOf("jio", "airtel", "electricity", "bill", "recharge", "wifi").any { lower.contains(it) } -> "Bills"
        else -> "Other"
    }
}
