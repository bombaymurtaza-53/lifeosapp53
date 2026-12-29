package com.buraqstudios.lifeos

import com.buraqstudios.lifeos.model.TransactionType
import com.buraqstudios.lifeos.nlp.ParsedVoiceAction
import com.buraqstudios.lifeos.nlp.VoiceCommandProcessor
import com.buraqstudios.lifeos.service.NotificationTxParser
import org.junit.Assert.*
import org.junit.Test

class LifeOsParserTest {

    @Test
    fun parsesUpiBankNotification() {
        val parsed = NotificationTxParser.parse(
            title = "HDFC Bank UPI Alert",
            text = "Rs. 245.00 debited from A/c **1234 to Swiggy via UPI Ref 634219"
        )
        assertNotNull(parsed)
        assertEquals(245.0, parsed!!.amount, 0.01)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals("Food", parsed.category)
        assertTrue(parsed.description.contains("Swiggy"))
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
}
