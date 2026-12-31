package com.buraqstudios.lifeos.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.buraqstudios.lifeos.MainActivity
import com.buraqstudios.lifeos.data.LifeOsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_TITLE = "title"
        const val EXTRA_VOICE_TEXT = "voice_text"
        const val EXTRA_EMAIL = "email"
        const val EXTRA_SMTP_URL = "smtp_url"
        const val EXTRA_REMIND_EMAIL = "remind_email"
        const val EXTRA_REMIND_WA = "remind_wa"
        const val EXTRA_WA_NUMBER = "wa_number"
        const val EXTRA_IS_PAYMENT = "is_payment"

        fun scheduleReminder(
            context: Context,
            requestCode: Int,
            triggerAtMillis: Long,
            title: String,
            voiceText: String,
            email: String,
            smtpUrl: String,
            remindEmail: Boolean,
            remindWhatsapp: Boolean,
            waNumber: String,
            isPayment: Boolean = false
        ) {
            val safeTrigger = maxOf(triggerAtMillis, System.currentTimeMillis() + 1500L)
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_VOICE_TEXT, voiceText)
                putExtra(EXTRA_EMAIL, email)
                putExtra(EXTRA_SMTP_URL, smtpUrl)
                putExtra(EXTRA_REMIND_EMAIL, remindEmail)
                putExtra(EXTRA_REMIND_WA, remindWhatsapp)
                putExtra(EXTRA_WA_NUMBER, waNumber)
                putExtra(EXTRA_IS_PAYMENT, isPayment)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val showIntent = PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmMgr.canScheduleExactAlarms()) {
                        alarmMgr.setAlarmClock(AlarmManager.AlarmClockInfo(safeTrigger, showIntent), pi)
                    } else {
                        alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
                    }
                } else {
                    alarmMgr.setAlarmClock(AlarmManager.AlarmClockInfo(safeTrigger, showIntent), pi)
                }
            } catch (_: SecurityException) {
                try {
                    alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
                } catch (_: SecurityException) {
                    alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Life OS Reminder"
        val voiceText = intent.getStringExtra(EXTRA_VOICE_TEXT).orEmpty()
        val email = intent.getStringExtra(EXTRA_EMAIL).orEmpty()
        val smtpUrl = intent.getStringExtra(EXTRA_SMTP_URL).orEmpty()
        val remindEmail = intent.getBooleanExtra(EXTRA_REMIND_EMAIL, false)
        val remindWa = intent.getBooleanExtra(EXTRA_REMIND_WA, false)
        val waNumber = intent.getStringExtra(EXTRA_WA_NUMBER).orEmpty()
        val isPayment = intent.getBooleanExtra(EXTRA_IS_PAYMENT, false)

        val state = LifeOsRepository(context.applicationContext).loadState()
        val shouldSpeak = voiceText.isNotBlank() || state.profile.alwaysVoiceOutput
        val textToSpeak = voiceText.ifBlank {
            if (isPayment) "Payment reminder: $title" else "Reminder: $title"
        }

        if (isPayment) {
            LifeOsNotificationManager.showPaymentNotification(
                context = context,
                title = title,
                body = textToSpeak,
                speakVoice = false
            )
        } else {
            LifeOsNotificationManager.showReminderNotification(
                context = context,
                title = title,
                body = textToSpeak,
                speakVoice = false
            )
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = try {
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "lifeos:reminder_wake").apply {
                acquire(16_000L)
            }
        } catch (_: Exception) {
            null
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if ((remindEmail || remindWa) && smtpUrl.isNotBlank()) {
                    if (remindEmail && email.isNotBlank()) {
                        postJson(
                            "$smtpUrl/api/email/reminder",
                            JSONObject().apply {
                                put("to_email", email)
                                put("subject", "Life OS Reminder: $title")
                                put("body", "Reminder for: $title\n\n$textToSpeak")
                            }
                        )
                    }
                    if (remindWa && waNumber.isNotBlank()) {
                        postJson(
                            "$smtpUrl/api/whatsapp/remind",
                            JSONObject().apply {
                                put("phone", waNumber)
                                put("message", "Life OS Reminder: $title — $textToSpeak")
                            }
                        )
                    }
                }

                if (shouldSpeak) {
                    speakAndAwaitOnMain(context.applicationContext, textToSpeak)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                } catch (_: Exception) {
                }
                pendingResult.finish()
            }
        }
    }

    private suspend fun speakAndAwaitOnMain(appContext: Context, rawText: String) {
        val clean = rawText
            .replace("•", ". ")
            .replace("\n", ". ")
            .replace("₹", " rupees ")
            .trim()
            .take(260)
        if (clean.isBlank()) return

        var done = false
        var tts: TextToSpeech? = null
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            try {
                tts = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts
                        engine?.language = Locale.getDefault()
                        engine?.setSpeechRate(0.90f)
                        engine?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) { done = true }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) { done = true }
                        })
                        engine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "lifeos_reminder")
                    } else {
                        done = true
                    }
                }
            } catch (_: Exception) {
                done = true
            }
        }
        var waited = 0
        while (!done && waited < 12000) {
            delay(200)
            waited += 200
        }
        mainHandler.post {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    private fun postJson(endpoint: String, payload: JSONObject) {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        conn.outputStream.use { it.write(payload.toString().toByteArray()) }
        conn.responseCode
        conn.disconnect()
    }
}
