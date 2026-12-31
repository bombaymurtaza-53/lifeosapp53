package com.buraqstudios.lifeos.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

data class DbUserRecord(
    val userId: String,
    val email: String,
    val name: String,
    val authProvider: String,
    val googleSub: String?
)

sealed class AuthResult {
    data class Success(val user: DbUserRecord, val isNewUser: Boolean) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class OtpRequestResult {
    data class Sent(val otp: String, val email: String, val userName: String) : OtpRequestResult()
    data class Error(val message: String) : OtpRequestResult()
}

class LifeOsDatabaseHelper private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    init {
        setWriteAheadLoggingEnabled(true)
    }

    companion object {
        private const val DB_NAME = "lifeos_multiuser.db"
        private const val DB_VERSION = 1

        private const val TABLE_USERS = "users"
        private const val TABLE_OTP = "otp_codes"
        private const val TABLE_STATES = "user_states"
        private const val TABLE_SESSION = "active_session"

        @Volatile
        private var INSTANCE: LifeOsDatabaseHelper? = null

        fun getInstance(context: Context): LifeOsDatabaseHelper {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LifeOsDatabaseHelper(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun isValidEmail(email: String): Boolean {
            return email.contains("@") && email.contains(".") && email.length >= 5
        }

        fun generateSalt(): String {
            val bytes = ByteArray(16)
            SecureRandom().nextBytes(bytes)
            return Base64.getEncoder().encodeToString(bytes)
        }

        fun hashWithSalt(value: String, salt: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = digest.digest("$salt:$value".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_USERS (
                user_id TEXT PRIMARY KEY,
                email TEXT UNIQUE NOT NULL,
                name TEXT NOT NULL,
                password_hash TEXT,
                password_salt TEXT,
                auth_provider TEXT NOT NULL,
                google_sub TEXT,
                created_at INTEGER NOT NULL,
                last_login_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_OTP (
                email TEXT PRIMARY KEY,
                code_hash TEXT NOT NULL,
                expires_at INTEGER NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_STATES (
                user_id TEXT PRIMARY KEY,
                state_json TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_SESSION (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                active_user_id TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun getActiveUserId(): String? {
        readableDatabase.rawQuery(
            "SELECT active_user_id FROM $TABLE_SESSION WHERE id = 1",
            null
        ).use { c ->
            return if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
        }
    }

    fun setActiveUserId(userId: String?) {
        val cv = ContentValues().apply {
            put("id", 1)
            if (userId == null) putNull("active_user_id") else put("active_user_id", userId)
        }
        writableDatabase.insertWithOnConflict(TABLE_SESSION, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getUserById(userId: String): DbUserRecord? {
        readableDatabase.rawQuery(
            "SELECT user_id, email, name, auth_provider, google_sub FROM $TABLE_USERS WHERE user_id = ?",
            arrayOf(userId)
        ).use { c ->
            return if (c.moveToFirst()) {
                DbUserRecord(
                    userId = c.getString(0),
                    email = c.getString(1),
                    name = c.getString(2),
                    authProvider = c.getString(3),
                    googleSub = if (c.isNull(4)) null else c.getString(4)
                )
            } else null
        }
    }

    fun registerUser(name: String, email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim()
        if (cleanName.isBlank()) return AuthResult.Error("Please enter your full name.")
        if (!isValidEmail(cleanEmail)) return AuthResult.Error("Please enter a valid email address.")
        if (password.length < 6) return AuthResult.Error("Password must be at least 6 characters.")

        readableDatabase.rawQuery(
            "SELECT user_id FROM $TABLE_USERS WHERE email = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (c.moveToFirst()) {
                return AuthResult.Error("An account with this email already exists. Please log in.")
            }
        }

        val salt = generateSalt()
        val hash = hashWithSalt(password, salt)
        val userId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val cv = ContentValues().apply {
            put("user_id", userId)
            put("email", cleanEmail)
            put("name", cleanName)
            put("password_hash", hash)
            put("password_salt", salt)
            put("auth_provider", "email")
            putNull("google_sub")
            put("created_at", now)
            put("last_login_at", now)
        }
        writableDatabase.insertOrThrow(TABLE_USERS, null, cv)
        setActiveUserId(userId)
        return AuthResult.Success(
            user = DbUserRecord(userId, cleanEmail, cleanName, "email", null),
            isNewUser = true
        )
    }

    fun loginWithEmail(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) return AuthResult.Error("Please enter a valid email address.")
        if (password.isBlank()) return AuthResult.Error("Please enter your password.")

        readableDatabase.rawQuery(
            "SELECT user_id, email, name, password_hash, password_salt, auth_provider, google_sub FROM $TABLE_USERS WHERE email = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (!c.moveToFirst()) {
                return AuthResult.Error("No account found for $cleanEmail. Please create an account.")
            }
            val userId = c.getString(0)
            val storedHash = if (c.isNull(3)) "" else c.getString(3)
            val storedSalt = if (c.isNull(4)) "" else c.getString(4)
            val provider = c.getString(5)
            val googleSub = if (c.isNull(6)) null else c.getString(6)

            if (storedHash.isBlank() || storedSalt.isBlank()) {
                return AuthResult.Error("This account uses Google Sign-In. Tap \"Continue with Google\" or use Forgot Password to set a password.")
            }
            val computed = hashWithSalt(password, storedSalt)
            if (computed != storedHash) {
                return AuthResult.Error("Incorrect password. Please try again or reset via 6-digit OTP.")
            }

            val cv = ContentValues().apply { put("last_login_at", System.currentTimeMillis()) }
            writableDatabase.update(TABLE_USERS, cv, "user_id = ?", arrayOf(userId))
            setActiveUserId(userId)

            return AuthResult.Success(
                user = DbUserRecord(userId, c.getString(1), c.getString(2), provider, googleSub),
                isNewUser = false
            )
        }
    }

    fun loginWithGoogle(email: String, name: String?, googleSub: String?): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) return AuthResult.Error("Invalid Google account email.")
        val derivedName = name?.trim()?.takeIf { it.isNotEmpty() }
            ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() }

        val now = System.currentTimeMillis()
        readableDatabase.rawQuery(
            "SELECT user_id, email, name, google_sub FROM $TABLE_USERS WHERE email = ? OR (google_sub IS NOT NULL AND google_sub = ?)",
            arrayOf(cleanEmail, googleSub.orEmpty())
        ).use { c ->
            if (c.moveToFirst()) {
                val userId = c.getString(0)
                val existingName = c.getString(2).ifBlank { derivedName }
                val cv = ContentValues().apply {
                    put("last_login_at", now)
                    if (!googleSub.isNullOrBlank()) put("google_sub", googleSub)
                }
                writableDatabase.update(TABLE_USERS, cv, "user_id = ?", arrayOf(userId))
                setActiveUserId(userId)
                return AuthResult.Success(
                    user = DbUserRecord(userId, c.getString(1), existingName, "google", googleSub ?: c.getString(3)),
                    isNewUser = false
                )
            }
        }

        val userId = UUID.randomUUID().toString()
        val cv = ContentValues().apply {
            put("user_id", userId)
            put("email", cleanEmail)
            put("name", derivedName)
            putNull("password_hash")
            putNull("password_salt")
            put("auth_provider", "google")
            if (googleSub.isNullOrBlank()) putNull("google_sub") else put("google_sub", googleSub)
            put("created_at", now)
            put("last_login_at", now)
        }
        writableDatabase.insertOrThrow(TABLE_USERS, null, cv)
        setActiveUserId(userId)
        return AuthResult.Success(
            user = DbUserRecord(userId, cleanEmail, derivedName, "google", googleSub),
            isNewUser = true
        )
    }

    fun requestPasswordResetOtp(email: String): OtpRequestResult {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) return OtpRequestResult.Error("Enter a valid email address.")

        var userName = ""
        readableDatabase.rawQuery(
            "SELECT name FROM $TABLE_USERS WHERE email = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (!c.moveToFirst()) {
                return OtpRequestResult.Error("No account registered with $cleanEmail.")
            }
            userName = c.getString(0)
        }

        val otpInt = 100000 + SecureRandom().nextInt(900000)
        val otp = otpInt.toString()
        val otpHash = hashWithSalt(otp, cleanEmail)
        val expiresAt = System.currentTimeMillis() + 10 * 60 * 1000L // 10 minutes

        val cv = ContentValues().apply {
            put("email", cleanEmail)
            put("code_hash", otpHash)
            put("expires_at", expiresAt)
            put("attempts", 0)
        }
        writableDatabase.insertWithOnConflict(TABLE_OTP, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return OtpRequestResult.Sent(otp = otp, email = cleanEmail, userName = userName)
    }

    fun verifyOtpAndResetPassword(email: String, otp: String, newPassword: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        val cleanOtp = otp.trim()
        if (cleanOtp.length != 6 || !cleanOtp.all { it.isDigit() }) {
            return AuthResult.Error("Enter the 6-digit verification OTP.")
        }
        if (newPassword.length < 6) {
            return AuthResult.Error("New password must be at least 6 characters.")
        }

        readableDatabase.rawQuery(
            "SELECT code_hash, expires_at, attempts FROM $TABLE_OTP WHERE email = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (!c.moveToFirst()) {
                return AuthResult.Error("No active OTP found. Request a new 6-digit code.")
            }
            val codeHash = c.getString(0)
            val expiresAt = c.getLong(1)
            val attempts = c.getInt(2)

            if (System.currentTimeMillis() > expiresAt) {
                writableDatabase.delete(TABLE_OTP, "email = ?", arrayOf(cleanEmail))
                return AuthResult.Error("OTP expired. Please request a new 6-digit code.")
            }
            if (attempts >= 5) {
                writableDatabase.delete(TABLE_OTP, "email = ?", arrayOf(cleanEmail))
                return AuthResult.Error("Too many failed attempts. Request a new 6-digit code.")
            }
            val computed = hashWithSalt(cleanOtp, cleanEmail)
            if (computed != codeHash) {
                val up = ContentValues().apply { put("attempts", attempts + 1) }
                writableDatabase.update(TABLE_OTP, up, "email = ?", arrayOf(cleanEmail))
                return AuthResult.Error("Invalid 6-digit OTP (${4 - attempts} attempts left).")
            }
        }

        val salt = generateSalt()
        val hash = hashWithSalt(newPassword, salt)
        val cv = ContentValues().apply {
            put("password_hash", hash)
            put("password_salt", salt)
            put("last_login_at", System.currentTimeMillis())
        }
        writableDatabase.update(TABLE_USERS, cv, "email = ?", arrayOf(cleanEmail))
        writableDatabase.delete(TABLE_OTP, "email = ?", arrayOf(cleanEmail))

        readableDatabase.rawQuery(
            "SELECT user_id, email, name, auth_provider, google_sub FROM $TABLE_USERS WHERE email = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (c.moveToFirst()) {
                val userId = c.getString(0)
                setActiveUserId(userId)
                return AuthResult.Success(
                    user = DbUserRecord(
                        userId = userId,
                        email = c.getString(1),
                        name = c.getString(2),
                        authProvider = c.getString(3),
                        googleSub = if (c.isNull(4)) null else c.getString(4)
                    ),
                    isNewUser = false
                )
            }
        }
        return AuthResult.Error("Account not found.")
    }

    fun loadUserStateJson(userId: String): String? {
        readableDatabase.rawQuery(
            "SELECT state_json FROM $TABLE_STATES WHERE user_id = ?",
            arrayOf(userId)
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun saveUserStateJson(userId: String, stateJson: String) {
        val cv = ContentValues().apply {
            put("user_id", userId)
            put("state_json", stateJson)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(TABLE_STATES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getUserCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_USERS", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }
}
