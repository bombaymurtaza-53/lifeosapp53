package com.buraqstudios.lifeos.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.buraqstudios.lifeos.data.LifeOsRepository
import com.buraqstudios.lifeos.model.TransactionItem
import com.buraqstudios.lifeos.model.TransactionType
import com.buraqstudios.lifeos.model.UpiAuditEntry
import com.buraqstudios.lifeos.model.UpiAuditStatus
import com.buraqstudios.lifeos.widget.LifeOsWidgetProvider
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

data class VerifiedUpiTransaction(
    val amount: Double,
    val type: TransactionType,
    val counterparty: String,
    val upiApp: String,
    val transactionId: String,
    val category: String,
    val fingerprint: String
)

sealed class UpiScanResult {
    data class Accepted(val tx: VerifiedUpiTransaction) : UpiScanResult()
    data class Rejected(val appName: String, val reason: String) : UpiScanResult()
}

object UpiNotificationScanner {

    val RECOGNIZED_UPI_APPS: Map<String, String> = mapOf(
        "com.google.android.apps.nbu.paisa.user" to "Google Pay",
        "com.phonepe.app" to "PhonePe",
        "com.phonepe.app.business" to "PhonePe Business",
        "net.one97.paytm" to "Paytm",
        "com.paytm.business" to "Paytm Business",
        "in.org.npci.upiapp" to "BHIM UPI",
        "in.amazon.mShop.android.shopping" to "Amazon Pay",
        "com.whatsapp" to "WhatsApp Pay",
        "com.whatsapp.w4b" to "WhatsApp Pay",
        "com.dreamplug.androidapp" to "CRED",
        "com.bharatpe.app" to "BharatPe",
        "com.mobikwik_new" to "MobiKwik",
        "com.myairtelapp" to "Airtel Thanks",
        "money.super.payments" to "Super.money"
    )

    private val AMOUNT_REGEX = Regex("""(?:₹|Rs\.?|INR)\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    private val UPI_REF_REGEX = Regex("""(?:utr|upi\s*ref(?:\s*no)?|ref(?:\s*no)?|txn\s*id|transaction\s*id)[\s:.-]*([A-Za-z0-9]{8,24})""", RegexOption.IGNORE_CASE)

    private val REJECT_KEYWORDS = listOf(
        "otp", "one time password", "mpin", "pin ", "verification code",
        "failed", "declined", "unsuccessful", "cancelled", "canceled", "could not",
        "pending", "processing", "initiated", "awaiting", "in progress",
        "requested", "collect request", "approve", "pay now", "reminder", "due", "overdue",
        "cashback", "offer", "reward", "scratch card", "win ", "discount", "promo", "voucher",
        "available balance", "avl bal", "account balance", "credit card", "statement", "summary"
    )

    private val SENT_CONFIRM_KEYWORDS = listOf(
        "paid", "sent", "debited", "payment successful", "transferred", "completed payment"
    )

    private val RECEIVED_CONFIRM_KEYWORDS = listOf(
        "received", "credited", "refunded", "refund successful", "reversal", "money received"
    )

    fun scan(
        packageName: String,
        title: String,
        text: String,
        bigText: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): UpiScanResult {
        val appName = RECOGNIZED_UPI_APPS[packageName]
            ?: return UpiScanResult.Rejected(packageName, "Unrecognized non-UPI application")

        val combined = "$title $text $bigText".trim()
        if (combined.isBlank()) {
            return UpiScanResult.Rejected(appName, "Empty notification content")
        }

        val lower = combined.lowercase()

        // WhatsApp is only eligible when it explicitly mentions UPI payment
        if ((packageName == "com.whatsapp" || packageName == "com.whatsapp.w4b") && !lower.contains("upi")) {
            return UpiScanResult.Rejected(appName, "WhatsApp chat message (not a UPI payment)")
        }

        // Strict rejection filter
        val matchedReject = REJECT_KEYWORDS.firstOrNull { lower.contains(it) }
        if (matchedReject != null) {
            return UpiScanResult.Rejected(appName, "Rejected non-completed/promotional/OTP alert ($matchedReject)")
        }

        // Must have explicit INR amount > 0
        val amountMatch = AMOUNT_REGEX.find(combined)
            ?: return UpiScanResult.Rejected(appName, "No explicit INR amount found")
        val amount = amountMatch.groupValues[1].replace(",", "").toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            return UpiScanResult.Rejected(appName, "Invalid or zero amount")
        }

        // Must establish unambiguous direction
        val isSent = SENT_CONFIRM_KEYWORDS.any { lower.contains(it) }
        val isReceived = RECEIVED_CONFIRM_KEYWORDS.any { lower.contains(it) }
        if (isSent == isReceived) {
            return UpiScanResult.Rejected(appName, "Ambiguous transaction direction or unconfirmed status")
        }

        val type = if (isReceived) TransactionType.INCOME else TransactionType.EXPENSE
        val txnId = UPI_REF_REGEX.find(combined)?.groupValues?.get(1)?.trim().orEmpty()
        val counterparty = extractCounterparty(combined)
        val category = guessCategory(lower, counterparty.lowercase())

        val timeBucket = timestampMillis / 120_000L // 2-minute deduplication window
        val fingerprint = if (txnId.isNotBlank()) {
            "REF:${txnId.uppercase()}"
        } else {
            "FP:${"%.2f".format(amount)}:${type.name}:${counterparty.lowercase().take(16)}:$timeBucket"
        }

        return UpiScanResult.Accepted(
            VerifiedUpiTransaction(
                amount = amount,
                type = type,
                counterparty = counterparty,
                upiApp = appName,
                transactionId = txnId,
                category = category,
                fingerprint = fingerprint
            )
        )
    }

    private fun extractCounterparty(combined: String): String {
        val match = Regex("""(?:to|from|at)\s+([A-Za-z0-9 &._-]{2,28})(?:\s+(?:via|on|ref|utr|upi|using|for|$))""", RegexOption.IGNORE_CASE).find(combined)
        return match?.groupValues?.get(1)?.trim().orEmpty()
    }

    private fun guessCategory(lower: String, counterpartyLower: String): String {
        val hay = "$lower $counterpartyLower"
        return when {
            listOf("swiggy", "zomato", "food", "cafe", "restaurant", "tea", "coffee", "wada", "vada", "snack", "bakery").any { hay.contains(it) } -> "Food"
            listOf("uber", "ola", "rapido", "metro", "petrol", "fuel", "irctc", "flight").any { hay.contains(it) } -> "Transport"
            listOf("amazon", "flipkart", "myntra", "mart", "store", "shop", "supermarket").any { hay.contains(it) } -> "Shopping"
            listOf("jio", "airtel", "electricity", "bill", "recharge", "wifi", "broadband").any { hay.contains(it) } -> "Bills"
            else -> "Other"
        }
    }
}

class TransactionNotificationListener : NotificationListenerService() {

    companion object {
        const val ACTION_AUTO_TX_ADDED = "com.buraqstudios.lifeos.AUTO_TX_ADDED"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val pkg = sbn.packageName ?: return
        if (!UpiNotificationScanner.RECOGNIZED_UPI_APPS.containsKey(pkg)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        val repo = LifeOsRepository(applicationContext)
        val state = repo.loadState()
        if (!state.profile.autoReadNotifications) return

        val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        val snippet = "$title $text".trim().take(80)

        when (val result = UpiNotificationScanner.scan(pkg, title, text, bigText, sbn.postTime)) {
            is UpiScanResult.Rejected -> {
                val audit = UpiAuditEntry(
                    id = UUID.randomUUID().toString(),
                    timestamp = nowStr,
                    appName = result.appName,
                    packageName = pkg,
                    status = UpiAuditStatus.REJECTED,
                    reason = result.reason,
                    rawSnippet = snippet
                )
                repo.saveState(state.copy(upiAuditLog = (listOf(audit) + state.upiAuditLog).take(50)))
            }

            is UpiScanResult.Accepted -> {
                val verified = result.tx
                if (state.upiFingerprints.contains(verified.fingerprint)) {
                    val dupAudit = UpiAuditEntry(
                        id = UUID.randomUUID().toString(),
                        timestamp = nowStr,
                        appName = verified.upiApp,
                        packageName = pkg,
                        status = UpiAuditStatus.DUPLICATE,
                        reason = "Duplicate fingerprint (${verified.fingerprint})",
                        amount = verified.amount,
                        rawSnippet = snippet
                    )
                    repo.saveState(state.copy(upiAuditLog = (listOf(dupAudit) + state.upiAuditLog).take(50)))
                    return
                }

                val walletId = state.wallets.firstOrNull()?.id.orEmpty()
                val desc = buildString {
                    append(verified.counterparty.ifBlank { verified.upiApp })
                    if (verified.transactionId.isNotBlank()) append(" · ${verified.transactionId}")
                }
                val tx = TransactionItem(
                    id = UUID.randomUUID().toString(),
                    amount = verified.amount,
                    type = verified.type,
                    date = LocalDate.now().toString(),
                    category = verified.category,
                    description = desc,
                    walletId = walletId,
                    eventTag = "#upi"
                )
                val updatedWallets = state.wallets.map { w ->
                    if (w.id == walletId) {
                        val delta = if (verified.type == TransactionType.INCOME) verified.amount else -verified.amount
                        w.copy(balance = w.balance + delta)
                    } else w
                }
                val okAudit = UpiAuditEntry(
                    id = UUID.randomUUID().toString(),
                    timestamp = nowStr,
                    appName = verified.upiApp,
                    packageName = pkg,
                    status = UpiAuditStatus.ACCEPTED,
                    reason = "Verified ${verified.type.label} via ${verified.upiApp}",
                    amount = verified.amount,
                    rawSnippet = snippet
                )

                repo.saveState(
                    state.copy(
                        transactions = listOf(tx) + state.transactions,
                        wallets = updatedWallets,
                        upiAuditLog = (listOf(okAudit) + state.upiAuditLog).take(50),
                        upiFingerprints = (listOf(verified.fingerprint) + state.upiFingerprints).take(200)
                    )
                )

                postAutoTxNotification(verified.amount, verified.category, desc)
                LifeOsWidgetProvider.refreshAll(applicationContext)
                sendBroadcast(Intent(ACTION_AUTO_TX_ADDED).setPackage(packageName))
            }
        }
    }

    private fun postAutoTxNotification(amount: Double, category: String, desc: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("lifeos_auto_tx", "Verified UPI Transactions", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notif = NotificationCompat.Builder(this, "lifeos_auto_tx")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("UPI Verified: ₹${"%.0f".format(amount)} ($category)")
            .setContentText(desc)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }
}
