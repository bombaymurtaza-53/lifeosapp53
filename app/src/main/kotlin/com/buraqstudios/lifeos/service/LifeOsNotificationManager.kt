package com.buraqstudios.lifeos.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import com.buraqstudios.lifeos.MainActivity
import com.buraqstudios.lifeos.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

object LifeOsNotificationManager {

    const val CHANNEL_REMINDERS = "lifeos_reminders_v2"
    const val CHANNEL_PAYMENTS = "lifeos_payments_v2"
    const val CHANNEL_SECURITY = "lifeos_security_v2"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Tasks, Timetable & Goal Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Task, timetable, and goal reminders with voice alerts"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
            setSound(soundUri, audioAttrs)
        }

        val payments = NotificationChannel(
            CHANNEL_PAYMENTS,
            "Life Wallet & Payment Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Payment confirmations, borrow/lend reminders, and auto-recorded UPI alerts"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 140, 70, 220)
            setSound(soundUri, audioAttrs)
        }

        val security = NotificationChannel(
            CHANNEL_SECURITY,
            "Security & 6-Digit OTP",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Password reset 6-digit OTP and passkey security alerts"
            enableVibration(true)
            setSound(soundUri, audioAttrs)
        }

        nm.createNotificationChannels(listOf(reminders, payments, security))
    }

    fun showPaymentNotification(
        context: Context,
        title: String,
        body: String,
        speakVoice: Boolean = true
    ) {
        notifyInternal(
            context = context,
            channelId = CHANNEL_PAYMENTS,
            smallIcon = android.R.drawable.ic_menu_send,
            title = title,
            body = body
        )
        if (speakVoice) {
            speakAsync(context.applicationContext, "$title. $body")
        }
    }

    fun showReminderNotification(
        context: Context,
        title: String,
        body: String,
        speakVoice: Boolean = true
    ) {
        notifyInternal(
            context = context,
            channelId = CHANNEL_REMINDERS,
            smallIcon = android.R.drawable.ic_lock_idle_alarm,
            title = title,
            body = body
        )
        if (speakVoice) {
            speakAsync(context.applicationContext, body.ifBlank { title })
        }
    }

    fun showSecurityOtpNotification(
        context: Context,
        email: String,
        otp: String
    ) {
        val title = "Life OS Verification Code: $otp"
        val body = "Your 6-digit password reset OTP for $email is $otp (valid for 10 minutes)."
        notifyInternal(
            context = context,
            channelId = CHANNEL_SECURITY,
            smallIcon = android.R.drawable.ic_lock_lock,
            title = title,
            body = body
        )
    }

    private fun notifyInternal(
        context: Context,
        channelId: String,
        smallIcon: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifId = (System.currentTimeMillis() % 100000).toInt()
        val tapIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val largeBitmap = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.lifeos_brand_icon_tight)
        } catch (_: Exception) {
            null
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)

        if (largeBitmap != null) {
            builder.setLargeIcon(largeBitmap)
        }

        nm.notify(notifId, builder.build())
    }

    fun speakAsync(appContext: Context, rawText: String) {
        val clean = rawText
            .replace("•", ". ")
            .replace("\n", ". ")
            .replace("₹", " rupees ")
            .trim()
            .take(260)
        if (clean.isBlank()) return

        val mainHandler = Handler(Looper.getMainLooper())
        CoroutineScope(Dispatchers.Default).launch {
            var done = false
            var tts: TextToSpeech? = null
            mainHandler.post {
                try {
                    tts = TextToSpeech(appContext) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            val engine = tts
                            engine?.language = Locale.getDefault()
                            engine?.setSpeechRate(0.92f)
                            engine?.setPitch(1.0f)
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
                            engine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "lifeos_voice_alert")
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
                delay(150)
                waited += 150
            }
            mainHandler.post {
                try {
                    tts?.stop()
                    tts?.shutdown()
                } catch (_: Exception) {
                }
            }
        }
    }
}
