package com.buraqstudios.lifeos

import com.buraqstudios.lifeos.model.TransactionType
import com.buraqstudios.lifeos.nlp.ParsedVoiceAction
import com.buraqstudios.lifeos.nlp.VoiceCommandProcessor
import com.buraqstudios.lifeos.service.UpiNotificationScanner
import com.buraqstudios.lifeos.service.UpiScanResult
import org.junit.Assert.*
import org.junit.Test

class LifeOsParserTest {

    @Test
    fun acceptsVerifiedGooglePayUpiPayment() {
        val result = UpiNotificationScanner.scan(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "Paid ₹245.00 to Swiggy via UPI Ref 6342198812"
        )
        assertTrue(result is UpiScanResult.Accepted)
        val tx = (result as UpiScanResult.Accepted).tx
        assertEquals(245.0, tx.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, tx.type)
        assertEquals("Food", tx.category)
        assertEquals("6342198812", tx.transactionId)
        assertEquals("REF:6342198812", tx.fingerprint)
    }

    @Test
    fun rejectsUnrecognizedAppAndOtpAndCollectRequests() {
        val nonUpi = UpiNotificationScanner.scan("com.instagram.android", "Instagram", "Paid ₹500")
        assertTrue(nonUpi is UpiScanResult.Rejected)

        val otp = UpiNotificationScanner.scan(
            "com.phonepe.app",
            "PhonePe",
            "Your OTP for ₹500 payment is 482910. Do not share."
        )
        assertTrue(otp is UpiScanResult.Rejected)

        val collect = UpiNotificationScanner.scan(
            "com.google.android.apps.nbu.paisa.user",
            "Google Pay",
            "Rahul requested ₹350.00. Tap to approve."
        )
        assertTrue(collect is UpiScanResult.Rejected)

        val failed = UpiNotificationScanner.scan(
            "net.one97.paytm",
            "Paytm",
            "Payment of ₹120 to Metro failed."
        )
        assertTrue(failed is UpiScanResult.Rejected)

        val promo = UpiNotificationScanner.scan(
            "com.dreamplug.androidapp",
            "CRED",
            "Win ₹1000 cashback on your next UPI payment!"
        )
        assertTrue(promo is UpiScanResult.Rejected)
    }

    @Test
    fun parsesVoiceTransactionWithBillSplit() {
        val action = VoiceCommandProcessor.parse(
            "Hello LifeOS add a 500₹ transaction for my wada paav i have a party to 7 people including me"
        )
        assertTrue(action is ParsedVoiceAction.AddTransaction)
        val tx = action as ParsedVoiceAction.AddTransaction
        assertEquals(500.0, tx.amount, 0.01)
        assertEquals("Food", tx.category)
        assertEquals("#party", tx.eventTag)
        assertEquals(7, tx.splitPeopleCount)
    }

    @Test
    fun parsesVoiceTaskWithMultiChannelReminder() {
        val action = VoiceCommandProcessor.parse(
            "Hey LifeOS add a task for washing clothes tomorrow at 11:06 pm and remind me before 5 mins through email whatsapp and playing a voice \"wash your clothes hello wash your clothes\""
        )
        assertTrue(action is ParsedVoiceAction.AddTaskWithReminder)
        val task = action as ParsedVoiceAction.AddTaskWithReminder
        assertEquals("Washing clothes", task.title)
        assertEquals(5, task.remindMinutesBefore)
        assertTrue(task.remindEmail)
        assertTrue(task.remindWhatsapp)
        assertEquals("wash your clothes hello wash your clothes", task.voiceMessage)
    }

    @Test
    fun acceptsBankDebitWithAvailableBalanceAndCreditCardAndSms() {
        val gpayWithBal = UpiNotificationScanner.scan(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "Debited ₹245.00 to Swiggy via UPI Ref 6342198812. Avl Bal ₹4,120.50"
        )
        assertTrue(gpayWithBal is UpiScanResult.Accepted)
        assertEquals(245.0, (gpayWithBal as UpiScanResult.Accepted).tx.amount, 0.01)

        val hdfcCard = UpiNotificationScanner.scan(
            packageName = "com.snapwork.hdfc",
            title = "HDFC Bank",
            text = "Spent ₹499 on HDFC Credit Card at Swiggy on 31-12-2026. Avl Bal ₹18,500"
        )
        assertTrue(hdfcCard is UpiScanResult.Accepted)
        val cardTx = (hdfcCard as UpiScanResult.Accepted).tx
        assertEquals(499.0, cardTx.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, cardTx.type)

        val smsDebit = UpiNotificationScanner.scan(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "Rs.1,250.00 debited from a/c **1234 via UPI Ref 9988776655 to Zomato. Avl Bal Rs.9,000.00"
        )
        assertTrue(smsDebit is UpiScanResult.Accepted)
        assertEquals(1250.0, (smsDebit as UpiScanResult.Accepted).tx.amount, 0.01)

        val nonFinancialSms = UpiNotificationScanner.scan(
            packageName = "com.google.android.apps.messaging",
            title = "Mom",
            text = "Dinner is ready at 8pm"
        )
        assertTrue(nonFinancialSms is UpiScanResult.Rejected)

        val balanceOnly = UpiNotificationScanner.scan(
            packageName = "com.csam.icici.bank.imobile",
            title = "ICICI Bank",
            text = "Your account balance is ₹12,400.00"
        )
        assertTrue(balanceOnly is UpiScanResult.Rejected)
    }

    @Test
    fun smartShoppingHighlightsCheapestPlatformAndSavings() {
        val deals = com.buraqstudios.lifeos.shopping.SmartShoppingEngine.analyzeDeals("Shoe", "Shoes")
        assertTrue(deals.isNotEmpty())
        val nikeDeal = deals.firstOrNull { it.product.id == "shoe_nike_run" }
        assertNotNull(nikeDeal)
        nikeDeal!!
        assertEquals(com.buraqstudios.lifeos.shopping.ShoppingPlatform.AMAZON, nikeDeal.bestListing.platform)
        // Amazon: 2299 - 200 coupon - 300 bank = 1799 vs Flipkart: 2699 - 200 = 2499 => savings 700
        assertEquals(1799.0, nikeDeal.bestListing.effectivePrice, 0.01)
        assertEquals(700.0, nikeDeal.savingsVsNextBest, 0.01)

        val url = com.buraqstudios.lifeos.shopping.SmartShoppingEngine.buildAffiliateUrl(
            nikeDeal.bestListing,
            com.buraqstudios.lifeos.model.AffiliateTags(amazonTag = "testlifeos-21")
        )
        assertTrue(url.contains("amazon.in"))
        assertTrue(url.contains("tag=testlifeos-21"))
    }
}
