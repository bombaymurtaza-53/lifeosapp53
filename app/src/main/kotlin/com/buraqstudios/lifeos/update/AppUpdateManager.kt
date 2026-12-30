package com.buraqstudios.lifeos.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.buraqstudios.lifeos.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String
)

object AppUpdateManager {

    private const val VERSION_JSON_URL =
        "https://raw.githubusercontent.com/bombaymurtaza-53/lifeosapp53/main/releases/version.json"
    private const val VERSION_API_URL =
        "https://api.github.com/repos/bombaymurtaza-53/lifeosapp53/contents/releases/version.json"
    private const val CHANNEL_ID = "lifeos_updates"

    fun getCurrentVersionCode(context: Context): Long {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
        } catch (_: Exception) {
            1L
        }
    }

    fun getCurrentVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdate(context: Context): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val localCode = getCurrentVersionCode(context)
        val candidates = listOf(
            VERSION_API_URL to "application/vnd.github.raw",
            "$VERSION_JSON_URL?t=${System.currentTimeMillis()}" to "application/json"
        )
        for ((url, acceptHeader) in candidates) {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    useCaches = false
                    requestMethod = "GET"
                    setRequestProperty("Accept", acceptHeader)
                    setRequestProperty("Cache-Control", "no-cache, no-store")
                    setRequestProperty("Pragma", "no-cache")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    conn.disconnect()
                    continue
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val json = JSONObject(body)
                val remoteCode = json.optLong("versionCode", 0L)
                val remoteName = json.optString("versionName", "")
                val apkUrl = json.optString("apkUrl", "")
                val notes = json.optString("releaseNotes", "New improvements and bug fixes.")

                if (remoteCode > localCode && apkUrl.isNotBlank()) {
                    val info = AppUpdateInfo(remoteCode, remoteName, apkUrl, notes)
                    postUpdateNotification(context, info)
                    return@withContext info
                } else if (remoteCode > 0L) {
                    return@withContext null
                }
            } catch (_: Exception) {
            }
        }
        null
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "lifeos-update.apk")
            if (outFile.exists()) outFile.delete()

            val conn = openFollowingRedirects(apkUrl) ?: return@withContext null
            val totalBytes = conn.contentLengthLong

            conn.inputStream.use { input ->
                outFile.outputStream().use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            conn.disconnect()
            if (outFile.length() < 100_000L) {
                outFile.delete()
                return@withContext null
            }
            onProgress(1f)
            outFile
        } catch (_: Exception) {
            null
        }
    }

    fun installApk(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection? {
        var currentUrl = initialUrl
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10000
                readTimeout = 20000
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) return null
                currentUrl = loc
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                return null
            }
        }
        return null
    }

    private fun postUpdateNotification(context: Context, info: AppUpdateInfo) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Life OS App Updates", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val tapIntent = PendingIntent.getActivity(
            context,
            901,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Life OS v${info.versionName} Available")
            .setContentText(info.releaseNotes)
            .setAutoCancel(true)
            .setContentIntent(tapIntent)
            .build()
        nm.notify(901, notif)
    }
}
