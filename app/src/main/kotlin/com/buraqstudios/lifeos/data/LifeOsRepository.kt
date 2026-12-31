package com.buraqstudios.lifeos.data

import android.content.Context
import com.buraqstudios.lifeos.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class LifeOsRepository(private val context: Context) {

    val db = LifeOsDatabaseHelper.getInstance(context)

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    private val legacyStateFile: File
        get() = File(context.filesDir, "lifeos_state_v1.json")

    fun loadState(): LifeOsState {
        // Clear old legacy single-user file if present so every user gets a fresh database
        if (legacyStateFile.exists()) {
            try {
                legacyStateFile.delete()
            } catch (_: Exception) {
            }
        }

        val activeUserId = db.getActiveUserId() ?: return LifeOsState(isLoggedIn = false)
        val user = db.getUserById(activeUserId) ?: run {
            db.setActiveUserId(null)
            return LifeOsState(isLoggedIn = false)
        }

        return loadOrCreateUserState(user)
    }

    fun loadOrCreateUserState(user: DbUserRecord): LifeOsState {
        val raw = db.loadUserStateJson(user.userId)
        if (!raw.isNullOrBlank()) {
            return try {
                val decoded = json.decodeFromString<LifeOsState>(raw)
                decoded.copy(
                    isLoggedIn = true,
                    profile = decoded.profile.copy(
                        userId = user.userId,
                        email = user.email,
                        name = decoded.profile.name.ifBlank { user.name },
                        authProvider = user.authProvider
                    )
                )
            } catch (_: Exception) {
                createFreshUserState(user).also { saveState(it) }
            }
        }
        return createFreshUserState(user).also { saveState(it) }
    }

    fun saveState(state: LifeOsState) {
        val userId = state.profile.userId.ifBlank { db.getActiveUserId().orEmpty() }
        if (userId.isBlank()) return
        try {
            db.saveUserStateJson(userId, json.encodeToString(state))
        } catch (_: Exception) {
        }
    }

    fun registerWithEmail(name: String, email: String, password: String): Pair<AuthResult, LifeOsState?> {
        val res = db.registerUser(name, email, password)
        return if (res is AuthResult.Success) {
            val state = loadOrCreateUserState(res.user)
            res to state
        } else {
            res to null
        }
    }

    fun loginWithEmail(email: String, password: String): Pair<AuthResult, LifeOsState?> {
        val res = db.loginWithEmail(email, password)
        return if (res is AuthResult.Success) {
            val state = loadOrCreateUserState(res.user)
            res to state
        } else {
            res to null
        }
    }

    fun loginWithGoogle(email: String, name: String?, googleSub: String?): Pair<AuthResult, LifeOsState?> {
        val res = db.loginWithGoogle(email, name, googleSub)
        return if (res is AuthResult.Success) {
            val state = loadOrCreateUserState(res.user)
            res to state
        } else {
            res to null
        }
    }

    fun requestResetOtp(email: String): OtpRequestResult = db.requestPasswordResetOtp(email)

    fun verifyOtpAndReset(email: String, otp: String, newPassword: String): Pair<AuthResult, LifeOsState?> {
        val res = db.verifyOtpAndResetPassword(email, otp, newPassword)
        return if (res is AuthResult.Success) {
            val state = loadOrCreateUserState(res.user)
            res to state
        } else {
            res to null
        }
    }

    fun signOut() {
        db.setActiveUserId(null)
    }

    fun createFreshUserState(user: DbUserRecord): LifeOsState {
        return LifeOsState(
            isLoggedIn = true,
            profile = UserProfile(
                userId = user.userId,
                authProvider = user.authProvider,
                name = user.name,
                email = user.email,
                upiId = "",
                payeeName = user.name,
                alwaysVoiceOutput = true,
                hapticsEnabled = true,
                xp = 0
            ),
            plugins = ToolkitPlugins(
                attendanceEnabled = true,
                namazEnabled = true,
                hifzEnabled = true,
                goalsEnabled = true
            ),
            wallets = listOf(
                WalletItem(UUID.randomUUID().toString(), "Main Wallet", "Cash & UPI", 0.0)
            ),
            chatMessages = listOf(
                ChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = "Welcome to Life OS, ${user.name}! Your fresh workspace is ready. Ask me to add tasks, log expenses, set goals, or launch Life Wallet payments.",
                    timestamp = "Just now"
                )
            )
        )
    }
}
