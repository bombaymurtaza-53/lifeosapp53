package com.buraqstudios.lifeos.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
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
        const val CHANNEL_ID = "lifeos_reminders"
        const val EXTRA_TITLE = "title"
        const val EXTRA_VOICE_TEXT = "voice_text"
        const val EXTRA_EMAIL = "email"
        const val EXTRA_SMTP_URL = "smtp_url"
        const val EXTRA_REMIND_EMAIL = "remind_email"
        const val EXTRA_REMIND_WA = "remind_wa"
        const val EXTRA_WA_NUMBER = "wa_number"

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
            waNumber: String
        ) {
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_VOICE_TEXT, voiceText)
                putExtra(EXTRA_EMAIL, email)
                putExtra(EXTRA_SMTP_URL, smtpUrl)
                putExtra(EXTRA_REMIND_EMAIL, remindEmail)
                putExtra(EXTRA_REMIND_WA, remindWhatsapp)
                putExtra(EXTRA_WA_NUMBER, waNumber)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmMgr.canScheduleExactAlarms()) {
                    alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    alarmMgr.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } catch (_: SecurityException) {
                alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }

        fun showNotification(context: Context, title: String, body: String) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(CHANNEL_ID, "Life OS Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)

            val tapIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )

            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(tapIntent)
                .build()

            nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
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

        val state = LifeOsRepository(context.applicationContext).loadState()
        val shouldSpeak = voiceText.isNotBlank() || state.profile.alwaysVoiceOutput
        val textToSpeak = voiceText.ifBlank { "Reminder: $title" }

        showNotification(context, title, textToSpeak)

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
                                put("body", "Reminder for your task: $title\n\n$textToSpeak")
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
                    speakAndAwait(context.applicationContext, textToSpeak)
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun speakAndAwait(appContext: Context, text: String) {
        var done = false
        var tts: TextToSpeech? = null
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setSpeechRate(0.86f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { done = true }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { done = true }
                })
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "lifeos_reminder")
            } else {
                done = true
            }
        }
        var waited = 0
        while (!done && waited < 12000) {
            delay(200)
            waited += 200
        }
        tts?.shutdown()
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
