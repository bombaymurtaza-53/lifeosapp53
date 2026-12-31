package com.buraqstudios.lifeos.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.buraqstudios.lifeos.data.AuthResult
import com.buraqstudios.lifeos.data.LifeOsDatabaseHelper
import com.buraqstudios.lifeos.data.LifeOsRepository
import com.buraqstudios.lifeos.data.OtpRequestResult
import com.buraqstudios.lifeos.model.*
import com.buraqstudios.lifeos.nlp.ParsedVoiceAction
import com.buraqstudios.lifeos.nlp.VoiceCommandProcessor
import com.buraqstudios.lifeos.service.LifeOsNotificationManager
import com.buraqstudios.lifeos.service.ReminderReceiver
import com.buraqstudios.lifeos.service.UpiNotificationScanner
import com.buraqstudios.lifeos.service.UpiScanResult
import com.buraqstudios.lifeos.update.AppUpdateInfo
import com.buraqstudios.lifeos.update.AppUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

enum class FocusMode(val label: String, val minutes: Int) {
    DEEP_WORK("Deep Work", 25),
    SHORT_REST("Short Rest", 5),
    LONG_REST("Long Rest", 15)
}

class LifeOsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = LifeOsRepository(application)

    private val _state = MutableStateFlow(repo.loadState())
    val state: StateFlow<LifeOsState> = _state.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Focus Studio live timer state
    private val _focusMode = MutableStateFlow(FocusMode.DEEP_WORK)
    val focusMode: StateFlow<FocusMode> = _focusMode.asStateFlow()

    private val _focusSecondsLeft = MutableStateFlow(FocusMode.DEEP_WORK.minutes * 60)
    val focusSecondsLeft: StateFlow<Int> = _focusSecondsLeft.asStateFlow()

    private val _focusRunning = MutableStateFlow(false)
    val focusRunning: StateFlow<Boolean> = _focusRunning.asStateFlow()

    private val _focusTaskTitle = MutableStateFlow("Deep Work Session")
    val focusTaskTitle: StateFlow<String> = _focusTaskTitle.asStateFlow()

    // In-App OTA Update state
    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isDownloadingUpdate = MutableStateFlow(false)
    val isDownloadingUpdate: StateFlow<Boolean> = _isDownloadingUpdate.asStateFlow()

    private val _updateProgress = MutableStateFlow(0f)
    val updateProgress: StateFlow<Float> = _updateProgress.asStateFlow()

    private var timerJob: Job? = null

    init {
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            val found = AppUpdateManager.checkForUpdate(getApplication())
            _availableUpdate.value = found
            if (manual && found == null) {
                showToast("You're on the latest Life OS v${AppUpdateManager.getCurrentVersionName(getApplication())}.")
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val info = _availableUpdate.value ?: return
        if (_isDownloadingUpdate.value) return
        _isDownloadingUpdate.value = true
        _updateProgress.value = 0f
        viewModelScope.launch {
            val file = AppUpdateManager.downloadApk(getApplication(), info.apkUrl) { p ->
                _updateProgress.value = p
            }
            _isDownloadingUpdate.value = false
            if (file != null) {
                AppUpdateManager.installApk(getApplication(), file)
            } else {
                showToast("Failed to download update. Check your connection.")
            }
        }
    }

    fun dismissUpdate() {
        _availableUpdate.value = null
    }

    private fun updateAndSave(transform: (LifeOsState) -> LifeOsState) {
        _state.update { current ->
            val updated = transform(current)
            repo.saveState(updated)
            updated
        }
        com.buraqstudios.lifeos.widget.LifeOsWidgetProvider.refreshAll(getApplication())
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    // Multi-User Auth (fresh isolated DB per user)
    fun loginWithEmail(email: String, password: String): String? {
        val (res, loaded) = repo.loginWithEmail(email, password)
        return when (res) {
            is AuthResult.Success -> {
                if (loaded != null) _state.value = loaded
                showToast("Welcome back, ${res.user.name}!")
                null
            }
            is AuthResult.Error -> res.message
        }
    }

    fun createAccount(name: String, email: String, password: String): String? {
        val (res, loaded) = repo.registerWithEmail(name, email, password)
        return when (res) {
            is AuthResult.Success -> {
                if (loaded != null) _state.value = loaded
                showToast("Fresh workspace created for ${res.user.name}!")
                null
            }
            is AuthResult.Error -> res.message
        }
    }

    fun loginWithGoogle(email: String, name: String?, googleSub: String?): String? {
        val (res, loaded) = repo.loginWithGoogle(email, name, googleSub)
        return when (res) {
            is AuthResult.Success -> {
                if (loaded != null) _state.value = loaded
                val msg = if (res.isNewUser) "Google account connected — fresh workspace ready!" else "Signed in with Google as ${res.user.name}"
                showToast(msg)
                null
            }
            is AuthResult.Error -> res.message
        }
    }

    fun requestPasswordResetOtp(email: String): Pair<String?, String?> {
        return when (val res = repo.requestResetOtp(email)) {
            is OtpRequestResult.Sent -> {
                LifeOsNotificationManager.showSecurityOtpNotification(
                    context = getApplication(),
                    email = res.email,
                    otp = res.otp
                )
                // Also dispatch via SMTP if user configured a local server
                sendSmtpEmail(
                    endpointPath = "/api/email/reset-code",
                    subject = "Life OS Password Reset OTP: ${res.otp}",
                    body = "Hi ${res.userName}, your 6-digit Life OS password reset code is ${res.otp}. It expires in 10 minutes.",
                    toEmail = res.email
                )
                null to res.otp
            }
            is OtpRequestResult.Error -> res.message to null
        }
    }

    fun verifyOtpAndResetPassword(email: String, otp: String, newPassword: String): String? {
        val (res, loaded) = repo.verifyOtpAndReset(email, otp, newPassword)
        return when (res) {
            is AuthResult.Success -> {
                if (loaded != null) _state.value = loaded
                showToast("Password updated! Signed in as ${res.user.name}.")
                null
            }
            is AuthResult.Error -> res.message
        }
    }

    fun signOut() {
        repo.signOut()
        _state.value = LifeOsState(isLoggedIn = false)
    }

    // Screen Passkey Lock (6-digit PIN + Biometric)
    fun setPasskeyPin(pin: String, biometricEnabled: Boolean) {
        if (pin.length != 6 || !pin.all { it.isDigit() }) {
            showToast("Passkey PIN must be exactly 6 digits.")
            return
        }
        val uid = _state.value.profile.userId.ifBlank { "lifeos" }
        val hash = LifeOsDatabaseHelper.hashWithSalt(pin, uid)
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    passkeyEnabled = true,
                    passkeyPinHash = hash,
                    biometricEnabled = biometricEnabled
                )
            )
        }
        showToast("Screen Passkey Lock enabled.")
    }

    fun disablePasskeyLock() {
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    passkeyEnabled = false,
                    passkeyPinHash = ""
                )
            )
        }
        showToast("Screen Passkey Lock disabled.")
    }

    fun toggleBiometricUnlock(enabled: Boolean) {
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    biometricEnabled = enabled,
                    passkeyEnabled = if (enabled) true else it.profile.passkeyEnabled
                )
            )
        }
    }

    fun verifyPasskeyPin(pin: String): Boolean {
        val profile = _state.value.profile
        if (profile.passkeyPinHash.isBlank()) return false
        val uid = profile.userId.ifBlank { "lifeos" }
        return LifeOsDatabaseHelper.hashWithSalt(pin, uid) == profile.passkeyPinHash
    }

    fun toggleHaptics(enabled: Boolean) {
        updateAndSave { it.copy(profile = it.profile.copy(hapticsEnabled = enabled)) }
        showToast(if (enabled) "Strong Haptics enabled." else "Haptics disabled.")
    }

    // Theme & Profile
    fun setPalette(palette: AppPalette) {
        updateAndSave { it.copy(profile = it.profile.copy(palette = palette)) }
    }

    fun toggleDarkMode() {
        updateAndSave { it.copy(profile = it.profile.copy(isDarkMode = !it.profile.isDarkMode)) }
    }

    fun setBlackHatMode(enabled: Boolean) {
        updateAndSave { it.copy(profile = it.profile.copy(blackHatMode = enabled)) }
    }

    fun updateUpiDetails(upiId: String, payeeName: String, includeInEmails: Boolean) {
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    upiId = upiId.trim(),
                    payeeName = payeeName.trim(),
                    includeUpiInEmails = includeInEmails
                )
            )
        }
        showToast("UPI payment details saved.")
    }

    fun toggleReminders(browser: Boolean? = null, email: Boolean? = null) {
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    browserReminders = browser ?: it.profile.browserReminders,
                    emailReminders = email ?: it.profile.emailReminders
                )
            )
        }
    }

    // Tasks
    fun addTask(
        title: String,
        category: String,
        priority: TaskPriority,
        reminderTimeHHmm: String = "",
        enableVoiceReminder: Boolean = false,
        reminderDate: String = ""
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val taskId = UUID.randomUUID().toString()
        val effectiveDate = reminderDate.trim().ifBlank { LocalDate.now().toString() }
        val cleanTime = reminderTimeHHmm.trim()
        val newTask = TaskItem(
            id = taskId,
            title = clean,
            category = category,
            priority = priority,
            isDone = false,
            inTimetable = cleanTime.isNotBlank(),
            createdAt = LocalDate.now().toString(),
            scheduledTime = if (cleanTime.isNotBlank()) "$effectiveDate $cleanTime" else "",
            remindVoiceText = if (enableVoiceReminder) "Reminder: $clean" else ""
        )
        updateAndSave { cur ->
            val newBlocks = if (cleanTime.isNotBlank()) {
                (cur.timeBlocks + TimeBlockItem(
                    id = UUID.randomUUID().toString(),
                    date = effectiveDate,
                    time = cleanTime,
                    title = clean,
                    category = category
                )).sortedBy { it.time }
            } else cur.timeBlocks
            cur.copy(tasks = listOf(newTask) + cur.tasks, timeBlocks = newBlocks)
        }

        if (cleanTime.isNotBlank()) {
            try {
                val parsedDate = LocalDate.parse(effectiveDate)
                val parsedTime = java.time.LocalTime.parse(cleanTime)
                var targetDt = java.time.LocalDateTime.of(parsedDate, parsedTime)
                if (reminderDate.isBlank() && targetDt.isBefore(java.time.LocalDateTime.now())) {
                    targetDt = targetDt.plusDays(1)
                }
                val millis = targetDt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                val s = _state.value
                ReminderReceiver.scheduleReminder(
                    context = getApplication(),
                    requestCode = taskId.hashCode(),
                    triggerAtMillis = millis,
                    title = clean,
                    voiceText = if (enableVoiceReminder || s.profile.alwaysVoiceOutput) "Task reminder: $clean" else "",
                    email = s.profile.email,
                    smtpUrl = s.profile.smtpServerUrl,
                    remindEmail = false,
                    remindWhatsapp = false,
                    waNumber = s.profile.whatsappNumber
                )
                showToast("Task added with reminder on $effectiveDate at $cleanTime.")
                return
            } catch (_: Exception) {
            }
        }
        showToast("Task added.")
    }

    fun toggleTaskDone(taskId: String) {
        var awarded = false
        updateAndSave { s ->
            val updated = s.tasks.map { t ->
                if (t.id == taskId) {
                    if (!t.isDone) awarded = true
                    t.copy(isDone = !t.isDone)
                } else t
            }
            s.copy(
                tasks = updated,
                profile = if (awarded) s.profile.copy(xp = s.profile.xp + 25) else s.profile
            )
        }
        if (awarded) showToast("Task completed! +25 XP awarded.")
    }

    fun deleteTask(taskId: String) {
        updateAndSave { s -> s.copy(tasks = s.tasks.filterNot { it.id == taskId }) }
    }

    fun scheduleTaskToTimetable(task: TaskItem, time: String = "09:00", date: String = LocalDate.now().toString()) {
        val blockId = UUID.randomUUID().toString()
        val block = TimeBlockItem(
            id = blockId,
            date = date,
            time = time,
            title = task.title,
            category = task.category
        )
        updateAndSave { s ->
            s.copy(
                tasks = s.tasks.map { if (it.id == task.id) it.copy(inTimetable = true, scheduledTime = "$date $time") else it },
                timeBlocks = (s.timeBlocks + block).sortedBy { it.time }
            )
        }
        scheduleBlockAlarm(blockId, date, time, task.title, remindMinutesBefore = 5, voiceAlert = true)
        showToast("Added \"${task.title}\" to Timetable with reminder at $time.")
    }

    fun resetTasks() {
        updateAndSave { it.copy(tasks = emptyList()) }
        showToast("Tasks data cleared.")
    }

    // Budget: Transactions
    fun addTransaction(
        amount: Double,
        type: TransactionType,
        date: String,
        category: String,
        description: String,
        walletId: String,
        eventTag: String
    ) {
        val tx = TransactionItem(
            id = UUID.randomUUID().toString(),
            amount = amount,
            type = type,
            date = date.ifBlank { LocalDate.now().toString() },
            category = category,
            description = description.ifBlank { category },
            walletId = walletId,
            eventTag = eventTag.trim().let { if (it.isNotEmpty() && !it.startsWith("#")) "#$it" else it }
        )
        updateAndSave { s ->
            val updatedWallets = s.wallets.map { w ->
                if (w.id == walletId) {
                    val delta = if (type == TransactionType.INCOME) amount else -amount
                    w.copy(balance = w.balance + delta)
                } else w
            }
            s.copy(
                transactions = listOf(tx) + s.transactions,
                wallets = updatedWallets
            )
        }
        showToast("Transaction added.")
    }

    fun deleteTransaction(txId: String) {
        updateAndSave { s -> s.copy(transactions = s.transactions.filterNot { it.id == txId }) }
    }

    fun addWallet(name: String, walletType: String, startingBalance: Double) {
        if (name.isBlank()) return
        val w = WalletItem(UUID.randomUUID().toString(), name.trim(), walletType, startingBalance)
        updateAndSave { it.copy(wallets = it.wallets + w) }
        showToast("Wallet added.")
    }

    fun addBorrowLend(isLent: Boolean, personName: String, amount: Double, dueDate: String, email: String) {
        if (personName.isBlank() || amount <= 0) return
        val id = UUID.randomUUID().toString()
        val item = BorrowLendItem(
            id = id,
            isLent = isLent,
            personName = personName.trim(),
            amount = amount,
            dueDate = dueDate.trim(),
            email = email.trim(),
            isPaid = false
        )
        updateAndSave { it.copy(borrowLends = listOf(item) + it.borrowLends) }

        if (dueDate.isNotBlank()) {
            try {
                val parsedDate = LocalDate.parse(dueDate.trim())
                val triggerDt = java.time.LocalDateTime.of(parsedDate, java.time.LocalTime.of(9, 0))
                val triggerMs = triggerDt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                val s = _state.value
                val roleWord = if (isLent) "to collect from" else "to pay"
                ReminderReceiver.scheduleReminder(
                    context = getApplication(),
                    requestCode = id.hashCode(),
                    triggerAtMillis = triggerMs,
                    title = "Payment Reminder: ₹${"%.0f".format(amount)}",
                    voiceText = "Payment reminder: ₹${"%.0f".format(amount)} $roleWord ${personName.trim()}",
                    email = email.ifBlank { s.profile.email },
                    smtpUrl = s.profile.smtpServerUrl,
                    remindEmail = false,
                    remindWhatsapp = false,
                    waNumber = s.profile.whatsappNumber,
                    isPayment = true
                )
            } catch (_: Exception) {
            }
        }
        showToast("Borrow & Lend record saved.")
    }

    fun toggleBorrowLendPaid(id: String) {
        updateAndSave { s ->
            s.copy(borrowLends = s.borrowLends.map { if (it.id == id) it.copy(isPaid = !it.isPaid) else it })
        }
    }

    fun deleteBorrowLend(id: String) {
        updateAndSave { s -> s.copy(borrowLends = s.borrowLends.filterNot { it.id == id }) }
    }

    fun addBillSplit(title: String, totalAmount: Double, participantsRaw: String) {
        val participants = participantsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (title.isBlank() || totalAmount <= 0 || participants.isEmpty()) return
        val share = totalAmount / participants.size
        val split = BillSplitItem(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            totalAmount = totalAmount,
            participants = participants,
            sharePerPerson = share,
            createdAt = LocalDate.now().toString()
        )
        updateAndSave { it.copy(billSplits = listOf(split) + it.billSplits) }
        showToast("Bill split saved (₹${"%.0f".format(share)} each).")
    }

    fun resetBudget() {
        updateAndSave {
            it.copy(
                transactions = emptyList(),
                borrowLends = emptyList(),
                billSplits = emptyList()
            )
        }
        showToast("Budget data reset.")
    }

    // Timetable
    fun addTimeBlock(
        date: String,
        time: String,
        title: String,
        category: String,
        remindMinutesBefore: Int = 5,
        voiceAlert: Boolean = true
    ) {
        if (title.isBlank()) return
        val id = UUID.randomUUID().toString()
        val cleanTitle = title.trim()
        val cleanTime = time.trim()
        val block = TimeBlockItem(id, date, cleanTime, cleanTitle, category, false)
        updateAndSave { it.copy(timeBlocks = (it.timeBlocks + block).sortedBy { b -> b.time }) }

        val scheduled = scheduleBlockAlarm(id, date, cleanTime, cleanTitle, remindMinutesBefore, voiceAlert)
        showToast(if (scheduled) "Time block added with reminder ($cleanTime)." else "Time block added.")
    }

    private fun scheduleBlockAlarm(
        blockId: String,
        date: String,
        time: String,
        title: String,
        remindMinutesBefore: Int,
        voiceAlert: Boolean
    ): Boolean {
        return try {
            val d = LocalDate.parse(date.trim())
            val t = java.time.LocalTime.parse(time.trim())
            val dt = java.time.LocalDateTime.of(d, t).minusMinutes(remindMinutesBefore.toLong().coerceAtLeast(0))
            val triggerMs = dt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (triggerMs <= System.currentTimeMillis() - 60_000L) return false
            val s = _state.value
            val voice = if (voiceAlert || s.profile.alwaysVoiceOutput) {
                if (remindMinutesBefore > 0) "Timetable reminder in $remindMinutesBefore minutes: $title"
                else "Timetable reminder now: $title"
            } else ""
            ReminderReceiver.scheduleReminder(
                context = getApplication(),
                requestCode = blockId.hashCode(),
                triggerAtMillis = triggerMs,
                title = "Timetable: $title ($time)",
                voiceText = voice,
                email = s.profile.email,
                smtpUrl = s.profile.smtpServerUrl,
                remindEmail = false,
                remindWhatsapp = false,
                waNumber = s.profile.whatsappNumber,
                isPayment = false
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggleTimeBlockDone(id: String) {
        updateAndSave { s ->
            s.copy(timeBlocks = s.timeBlocks.map { if (it.id == id) it.copy(isDone = !it.isDone) else it })
        }
    }

    fun deleteTimeBlock(id: String) {
        updateAndSave { s -> s.copy(timeBlocks = s.timeBlocks.filterNot { it.id == id }) }
    }

    fun copyTimetableDay(fromDate: String, toDate: String) {
        val source = _state.value.timeBlocks.filter { it.date == fromDate }
        if (source.isEmpty()) {
            showToast("No blocks to copy on $fromDate.")
            return
        }
        val copies = source.map {
            it.copy(id = UUID.randomUUID().toString(), date = toDate, isDone = false)
        }
        updateAndSave { it.copy(timeBlocks = it.timeBlocks + copies) }
        showToast("Copied ${copies.size} blocks to $toDate.")
    }

    // Journal & Plugins
    fun saveJournalEntry(date: String, dayType: String, title: String, notes: String) {
        val existing = _state.value.journalEntries[date] ?: JournalEntry(date)
        val updated = existing.copy(dayType = dayType, title = title, notes = notes)
        updateAndSave { it.copy(journalEntries = it.journalEntries + (date to updated)) }
        showToast("Journal saved.")
    }

    fun toggleAttendance(date: String) {
        val existing = _state.value.journalEntries[date] ?: JournalEntry(date)
        val updated = existing.copy(attendanceMarked = !existing.attendanceMarked)
        updateAndSave { it.copy(journalEntries = it.journalEntries + (date to updated)) }
    }

    fun toggleNamaz(date: String, prayer: String) {
        val existing = _state.value.journalEntries[date] ?: JournalEntry(date)
        val set = existing.namazCompleted.toMutableSet()
        if (!set.add(prayer)) set.remove(prayer)
        val updated = existing.copy(namazCompleted = set.toList())
        updateAndSave { it.copy(journalEntries = it.journalEntries + (date to updated)) }
    }

    fun addHifzRecord(
        practiceType: String,
        progress: String,
        surah: Int,
        fromAyah: Int,
        toAyah: Int,
        juz: Int,
        notes: String,
        date: String
    ) {
        val rec = HifzRecord(
            UUID.randomUUID().toString(),
            practiceType,
            progress,
            surah,
            fromAyah,
            toAyah,
            juz,
            notes,
            date
        )
        updateAndSave { it.copy(hifzRecords = listOf(rec) + it.hifzRecords) }
        showToast("Qur'an practice recorded.")
    }

    fun togglePlugin(
        attendance: Boolean? = null,
        namaz: Boolean? = null,
        hifz: Boolean? = null,
        goals: Boolean? = null
    ) {
        updateAndSave {
            it.copy(
                plugins = it.plugins.copy(
                    attendanceEnabled = attendance ?: it.plugins.attendanceEnabled,
                    namazEnabled = namaz ?: it.plugins.namazEnabled,
                    hifzEnabled = hifz ?: it.plugins.hifzEnabled,
                    goalsEnabled = goals ?: it.plugins.goalsEnabled
                )
            )
        }
    }

    fun addCustomDayType(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        updateAndSave {
            val list = (it.plugins.customDayTypes + clean).distinct()
            it.copy(plugins = it.plugins.copy(customDayTypes = list))
        }
        showToast("Added \"$clean\" option.")
    }

    fun removeCustomDayType(name: String) {
        updateAndSave {
            val list = it.plugins.customDayTypes.filterNot { d -> d == name }
            it.copy(plugins = it.plugins.copy(customDayTypes = list))
        }
        showToast("Removed \"$name\".")
    }

    // Goals (Daily / Weekly / Monthly / Yearly)
    fun addGoal(
        title: String,
        cadence: GoalCadence,
        targetValue: Float,
        unit: String,
        category: String,
        targetDate: String = "",
        targetTime: String = "",
        remindVoice: Boolean = true
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val safeTarget = targetValue.coerceAtLeast(1f)
        val today = LocalDate.now().toString()
        val cleanDate = targetDate.trim()
        val cleanTime = targetTime.trim()
        val goalId = UUID.randomUUID().toString()
        val goal = GoalItem(
            id = goalId,
            title = clean,
            cadence = cadence,
            targetValue = safeTarget,
            currentValue = 0f,
            unit = unit.trim().ifEmpty { "times" },
            category = category.trim().ifEmpty { "General" },
            isCompleted = false,
            createdAt = today,
            lastUpdated = today,
            targetDate = cleanDate,
            targetTime = cleanTime,
            remindVoice = remindVoice
        )
        updateAndSave { it.copy(goals = listOf(goal) + it.goals) }

        if (cleanDate.isNotBlank() || cleanTime.isNotBlank()) {
            try {
                val parsedDate = if (cleanDate.isNotBlank()) LocalDate.parse(cleanDate) else LocalDate.now()
                val parsedTime = if (cleanTime.isNotBlank()) java.time.LocalTime.parse(cleanTime) else java.time.LocalTime.of(9, 0)
                var targetDt = java.time.LocalDateTime.of(parsedDate, parsedTime)
                if (cleanDate.isBlank() && targetDt.isBefore(java.time.LocalDateTime.now())) {
                    targetDt = targetDt.plusDays(1)
                }
                val millis = targetDt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                val s = _state.value
                ReminderReceiver.scheduleReminder(
                    context = getApplication(),
                    requestCode = goalId.hashCode(),
                    triggerAtMillis = millis,
                    title = "${cadence.label} Goal: $clean",
                    voiceText = if (remindVoice || s.profile.alwaysVoiceOutput) "Goal reminder: $clean" else "",
                    email = s.profile.email,
                    smtpUrl = s.profile.smtpServerUrl,
                    remindEmail = false,
                    remindWhatsapp = false,
                    waNumber = s.profile.whatsappNumber
                )
                showToast("${cadence.label} goal \"$clean\" added with reminder on $parsedDate at $parsedTime.")
                return
            } catch (_: Exception) {
            }
        }
        showToast("${cadence.label} goal \"$clean\" added.")
    }

    fun incrementGoal(goalId: String, delta: Float = 1f) {
        var justCompletedTitle: String? = null
        updateAndSave { s ->
            val today = LocalDate.now().toString()
            val updated = s.goals.map { g ->
                if (g.id == goalId) {
                    val nextVal = (g.currentValue + delta).coerceIn(0f, g.targetValue)
                    val doneNow = nextVal >= g.targetValue
                    if (doneNow && !g.isCompleted) {
                        justCompletedTitle = g.title
                    }
                    g.copy(currentValue = nextVal, isCompleted = doneNow, lastUpdated = today)
                } else g
            }
            s.copy(
                goals = updated,
                profile = if (justCompletedTitle != null) s.profile.copy(xp = s.profile.xp + 50) else s.profile
            )
        }
        justCompletedTitle?.let { title ->
            val s = _state.value
            LifeOsNotificationManager.showReminderNotification(
                context = getApplication(),
                title = "Goal Completed! +50 XP",
                body = "You achieved your goal: $title",
                speakVoice = s.profile.alwaysVoiceOutput
            )
            showToast("Goal \"$title\" completed! +50 XP!")
        }
    }

    fun deleteGoal(goalId: String) {
        updateAndSave { s -> s.copy(goals = s.goals.filterNot { it.id == goalId }) }
    }

    // Life Wallet: Saved Cards & Instant Payment Recording
    fun addSavedCard(cardName: String, last4: String, network: String, cardType: String) {
        val cleanName = cardName.trim()
        val cleanLast4 = last4.filter { it.isDigit() }.takeLast(4)
        if (cleanName.isBlank() || cleanLast4.length != 4) {
            showToast("Enter card name and last 4 digits.")
            return
        }
        val card = SavedCardItem(
            id = UUID.randomUUID().toString(),
            cardName = cleanName,
            last4 = cleanLast4,
            network = network,
            cardType = cardType
        )
        updateAndSave { it.copy(savedCards = listOf(card) + it.savedCards) }
        showToast("Card •••• $cleanLast4 saved to Life Wallet.")
    }

    fun deleteSavedCard(cardId: String) {
        updateAndSave { s -> s.copy(savedCards = s.savedCards.filterNot { it.id == cardId }) }
    }

    fun recordLifeWalletPayment(
        amount: Double,
        recipientName: String,
        paymentInstrument: String,
        category: String,
        walletId: String,
        eventTag: String,
        txnRef: String = "",
        recipientUpi: String = "",
        recipientPhone: String = ""
    ) {
        if (amount <= 0.0) return
        val cleanRecipient = recipientName.trim().ifBlank { "Life Wallet Payment" }
        val desc = buildString {
            append(cleanRecipient)
            append(" · $paymentInstrument")
            if (txnRef.isNotBlank()) append(" · $txnRef")
        }
        val targetWalletId = walletId.ifBlank { _state.value.wallets.firstOrNull()?.id.orEmpty() }
        val cleanTag = eventTag.trim().let {
            when {
                it.isEmpty() -> "#lifewallet"
                !it.startsWith("#") -> "#$it"
                else -> it
            }
        }
        val tx = TransactionItem(
            id = UUID.randomUUID().toString(),
            amount = amount,
            type = TransactionType.EXPENSE,
            date = LocalDate.now().toString(),
            category = category.ifBlank { "Other" },
            description = desc,
            walletId = targetWalletId,
            eventTag = cleanTag
        )
        val payeeEntry = if (recipientUpi.isNotBlank() || recipientPhone.isNotBlank()) {
            RecentPayee(
                id = UUID.randomUUID().toString(),
                name = cleanRecipient,
                upiId = recipientUpi.trim(),
                phoneNumber = recipientPhone.trim(),
                defaultCategory = category.ifBlank { "Other" },
                lastAmount = amount
            )
        } else null

        updateAndSave { s ->
            val updatedWallets = s.wallets.map { w ->
                if (w.id == targetWalletId) w.copy(balance = w.balance - amount) else w
            }
            val updatedPayees = if (payeeEntry != null) {
                (listOf(payeeEntry) + s.recentPayees.filterNot {
                    (payeeEntry.upiId.isNotBlank() && it.upiId.equals(payeeEntry.upiId, true)) ||
                        (payeeEntry.phoneNumber.isNotBlank() && it.phoneNumber == payeeEntry.phoneNumber)
                }).take(8)
            } else s.recentPayees
            s.copy(
                transactions = listOf(tx) + s.transactions,
                wallets = updatedWallets,
                recentPayees = updatedPayees,
                profile = s.profile.copy(xp = s.profile.xp + 10)
            )
        }
        val s = _state.value
        LifeOsNotificationManager.showPaymentNotification(
            context = getApplication(),
            title = "Paid ₹${"%.0f".format(amount)} via $paymentInstrument",
            body = "To $cleanRecipient ($category) · Auto-logged in Life OS (+10 XP)",
            speakVoice = s.profile.alwaysVoiceOutput
        )
        showToast("₹${"%.0f".format(amount)} paid & recorded in Life Wallet (+10 XP)!")
    }

    fun updateAffiliateTags(tags: AffiliateTags) {
        updateAndSave { it.copy(affiliateTags = tags) }
        showToast("Affiliate tags saved for Life-Smart Shopping.")
    }

    fun updateCategoryBudget(category: String, limit: Double) {
        if (limit <= 0.0) return
        updateAndSave { s ->
            s.copy(categoryBudgets = s.categoryBudgets + (category to limit))
        }
        showToast("Updated $category budget to ₹${"%.0f".format(limit)}.")
    }

    // Health
    fun logHealth(sleepHours: Float, workoutMinutes: Int, workoutType: String, calories: Int, protein: Int) {
        val today = LocalDate.now().toString()
        val entry = HealthEntry(
            id = UUID.randomUUID().toString(),
            date = today,
            sleepHours = sleepHours,
            workoutMinutes = workoutMinutes,
            workoutType = workoutType,
            calories = calories,
            proteinGrams = protein
        )
        updateAndSave { s ->
            val filtered = s.healthEntries.filterNot { it.date == today }
            s.copy(healthEntries = listOf(entry) + filtered)
        }
        showToast("Health log saved for today.")
    }

    // Focus Studio
    fun selectFocusMode(mode: FocusMode) {
        timerJob?.cancel()
        _focusRunning.value = false
        _focusMode.value = mode
        _focusSecondsLeft.value = mode.minutes * 60
    }

    fun setFocusTask(title: String) {
        _focusTaskTitle.value = title
    }

    fun toggleFocusTimer() {
        if (_focusRunning.value) {
            timerJob?.cancel()
            _focusRunning.value = false
        } else {
            _focusRunning.value = true
            timerJob = viewModelScope.launch {
                while (_focusSecondsLeft.value > 0 && _focusRunning.value) {
                    delay(1000L)
                    _focusSecondsLeft.value -= 1
                }
                if (_focusSecondsLeft.value == 0) {
                    _focusRunning.value = false
                    val completed = FocusSession(
                        id = UUID.randomUUID().toString(),
                        taskTitle = _focusTaskTitle.value,
                        mode = _focusMode.value.label,
                        durationMinutes = _focusMode.value.minutes,
                        completedAt = LocalDate.now().toString()
                    )
                    updateAndSave {
                        it.copy(
                            focusSessions = listOf(completed) + it.focusSessions,
                            profile = it.profile.copy(xp = it.profile.xp + 30)
                        )
                    }
                    showToast("Focus sprint complete! +30 XP awarded.")
                }
            }
        }
    }

    fun resetFocusTimer() {
        timerJob?.cancel()
        _focusRunning.value = false
        _focusSecondsLeft.value = _focusMode.value.minutes * 60
    }

    fun reloadFromDisk() {
        _state.value = repo.loadState()
    }

    fun updateTransaction(
        txId: String,
        amount: Double,
        type: TransactionType,
        date: String,
        category: String,
        description: String,
        eventTag: String
    ) {
        val cleanTag = eventTag.trim().let { if (it.isNotEmpty() && !it.startsWith("#")) "#$it" else it }
        updateAndSave { s ->
            s.copy(
                transactions = s.transactions.map { tx ->
                    if (tx.id == txId) {
                        tx.copy(
                            amount = amount,
                            type = type,
                            date = date,
                            category = category.ifBlank { "Other" },
                            description = description.ifBlank { tx.description },
                            eventTag = cleanTag
                        )
                    } else tx
                }
            )
        }
        showToast("Transaction updated.")
    }

    fun toggleAutoReadNotifications(enabled: Boolean) {
        updateAndSave { it.copy(profile = it.profile.copy(autoReadNotifications = enabled)) }
    }

    fun toggleAlwaysVoiceOutput(enabled: Boolean) {
        updateAndSave { it.copy(profile = it.profile.copy(alwaysVoiceOutput = enabled)) }
    }

    fun sendBorrowLendReminder(item: BorrowLendItem) {
        val s = _state.value
        val upiLine = if (s.profile.includeUpiInEmails && s.profile.upiId.isNotBlank()) {
            "\n\nPay via UPI: ${s.profile.upiId} (${s.profile.payeeName})"
        } else ""
        val roleText = if (item.isLent) "is due from ${item.personName}" else "is owed to ${item.personName}"
        val duePart = if (item.dueDate.isNotBlank()) " (Due: ${item.dueDate})" else ""
        val msg = "Payment reminder: ₹${"%.0f".format(item.amount)} $roleText$duePart.$upiLine"

        // Always fire immediate App Notification + Voice Alert
        LifeOsNotificationManager.showPaymentNotification(
            context = getApplication(),
            title = "Payment Reminder: ₹${"%.0f".format(item.amount)}",
            body = "${item.personName} · ${if (item.isLent) "Collect" else "Pay"}$duePart",
            speakVoice = s.profile.alwaysVoiceOutput
        )

        if (item.email.isNotBlank()) {
            sendSmtpEmail("/api/email/payment", "Life OS Payment Reminder: ₹${"%.0f".format(item.amount)}", msg, item.email)
        }
        if (s.profile.whatsappReminders && s.profile.whatsappNumber.isNotBlank()) {
            sendSmtpEmail("/api/whatsapp/remind", "WhatsApp Reminder", msg, s.profile.whatsappNumber)
        }
        showToast("App & voice payment reminder sent for ${item.personName} (₹${"%.0f".format(item.amount)}).")
    }

    fun testReminderAndVoiceNow() {
        val s = _state.value
        LifeOsNotificationManager.showReminderNotification(
            context = getApplication(),
            title = "Life OS Reminder Test",
            body = "Notifications and voice reminders are active for your tasks, timetable, and payments.",
            speakVoice = true
        )
        showToast("Test notification & voice alert triggered!")
    }

    fun updateSmtpAndWhatsapp(smtpUrl: String, waNumber: String, waEnabled: Boolean) {
        updateAndSave {
            it.copy(
                profile = it.profile.copy(
                    smtpServerUrl = smtpUrl.trim().trimEnd('/'),
                    whatsappNumber = waNumber.trim(),
                    whatsappReminders = waEnabled
                )
            )
        }
        showToast("Email & WhatsApp settings saved.")
    }

    fun sendSmtpEmail(endpointPath: String, subject: String, body: String, toEmail: String = _state.value.profile.email) {
        val baseUrl = _state.value.profile.smtpServerUrl.trim().trimEnd('/')
        if (baseUrl.isBlank() || toEmail.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put("to_email", toEmail)
                    put("subject", subject)
                    put("body", body)
                    put("name", _state.value.profile.name)
                }
                val conn = (URL("$baseUrl$endpointPath").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray()) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) {
                    showToast("Email dispatched via SMTP.")
                }
            } catch (_: Exception) {
            }
        }
    }

    // Assistant & Voice Commands (Free On-Device NLP)
    fun sendAssistantMessage(prompt: String): String {
        val clean = prompt.trim()
        if (clean.isEmpty()) return ""
        val now = java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        val userMsg = ChatMessage(UUID.randomUUID().toString(), true, clean, now)

        val replyText = processAssistantCommand(clean)
        val botMsg = ChatMessage(UUID.randomUUID().toString(), false, replyText, now)

        updateAndSave { it.copy(chatMessages = it.chatMessages + userMsg + botMsg) }
        return replyText
    }

    private fun processAssistantCommand(input: String): String {
        val s = _state.value
        when (val action = VoiceCommandProcessor.parse(input)) {
            is ParsedVoiceAction.AddTransaction -> {
                val walletId = s.wallets.firstOrNull()?.id.orEmpty()
                val today = LocalDate.now().toString()
                addTransaction(
                    amount = action.amount,
                    type = action.type,
                    date = today,
                    category = action.category,
                    description = action.description,
                    walletId = walletId,
                    eventTag = action.eventTag
                )
                val splitMsg = action.splitPeopleCount?.let { count ->
                    val participants = (listOf("Me") + (2..count).map { "Friend $it" }).joinToString(", ")
                    addBillSplit(action.description, action.amount, participants)
                    val each = action.amount / count
                    "\n• Split among $count people: ₹${"%.2f".format(each)} each."
                }.orEmpty()

                return "Added ${action.type.label}: ₹${"%.0f".format(action.amount)} for \"${action.description}\" in ${action.category} category.$splitMsg"
            }

            is ParsedVoiceAction.AddTaskWithReminder -> {
                val timeStr = action.targetTime.format(DateTimeFormatter.ofPattern("HH:mm"))
                val dateStr = action.targetDate.toString()
                val taskId = UUID.randomUUID().toString()
                val newTask = TaskItem(
                    id = taskId,
                    title = action.title,
                    category = action.category,
                    priority = action.priority,
                    isDone = false,
                    inTimetable = true,
                    createdAt = LocalDate.now().toString(),
                    scheduledTime = "$dateStr $timeStr",
                    reminderMinutesBefore = action.remindMinutesBefore,
                    remindEmail = action.remindEmail,
                    remindWhatsapp = action.remindWhatsapp,
                    remindVoiceText = action.voiceMessage
                )
                val block = TimeBlockItem(
                    id = UUID.randomUUID().toString(),
                    date = dateStr,
                    time = timeStr,
                    title = action.title,
                    category = action.category
                )
                updateAndSave { cur ->
                    cur.copy(
                        tasks = listOf(newTask) + cur.tasks,
                        timeBlocks = (cur.timeBlocks + block).sortedBy { it.time }
                    )
                }

                ReminderReceiver.scheduleReminder(
                    context = getApplication(),
                    requestCode = taskId.hashCode(),
                    triggerAtMillis = action.triggerAtMillis,
                    title = action.title,
                    voiceText = action.voiceMessage,
                    email = s.profile.email,
                    smtpUrl = s.profile.smtpServerUrl,
                    remindEmail = action.remindEmail,
                    remindWhatsapp = action.remindWhatsapp,
                    waNumber = s.profile.whatsappNumber
                )

                val channels = buildList {
                    add("Notification")
                    add("Voice (\"${action.voiceMessage}\")")
                    if (action.remindEmail) add("Email")
                    if (action.remindWhatsapp) add("WhatsApp")
                }.joinToString(", ")

                return "Scheduled task \"${action.title}\" for $dateStr at $timeStr.\n• Reminder set ${action.remindMinutesBefore} mins before via $channels."
            }

            is ParsedVoiceAction.Query -> {
                val lower = action.text.lowercase()

                // 1. Complete / mark done a task by voice or chat
                if (lower.startsWith("mark ") || lower.startsWith("complete ") || lower.startsWith("finish ")) {
                    val target = lower
                        .removePrefix("mark ")
                        .removePrefix("complete ")
                        .removePrefix("finish ")
                        .removeSuffix(" done")
                        .removeSuffix(" as done")
                        .trim()
                    val match = s.tasks.firstOrNull { !it.isDone && it.title.lowercase().contains(target) }
                    if (match != null) {
                        toggleTaskDone(match.id)
                        return "Marked \"${match.title}\" as completed! You earned +25 XP."
                    }
                }

                // 2. Money, transactions, summary, balance, wallets, borrow/lend
                val moneyKeywords = listOf(
                    "money", "transaction", "transactions", "summary", "spend", "spent",
                    "budget", "expense", "expenses", "income", "wallet", "balance", "owe", "lent", "borrow"
                )
                if (moneyKeywords.any { lower.contains(it) }) {
                    val totalExp = s.transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
                    val totalInc = s.transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
                    val walletTotal = s.wallets.sumOf { it.balance }
                    val topCat = s.transactions
                        .filter { it.type == TransactionType.EXPENSE }
                        .groupBy { it.category }
                        .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
                        ?.let { (cat, list) -> "$cat (₹${"%.0f".format(list.sumOf { it.amount })})" }
                        ?: "None"
                    val recent = s.transactions.take(3).joinToString("\n") { tx ->
                        val sign = if (tx.type == TransactionType.EXPENSE) "-" else "+"
                        "• ${tx.description}: ${sign}₹${"%.0f".format(tx.amount)} (${tx.category})"
                    }.ifEmpty { "• No transactions yet." }
                    val pendingOwed = s.borrowLends.filter { !it.isPaid && it.isLent }.sumOf { it.amount }
                    return "Money Summary (${s.transactions.size} transactions):\n" +
                        "• Total Expenses: ₹${"%.0f".format(totalExp)}\n" +
                        "• Total Income: ₹${"%.0f".format(totalInc)}\n" +
                        "• Wallet Balance: ₹${"%.0f".format(walletTotal)}\n" +
                        "• Top Category: $topCat\n" +
                        (if (pendingOwed > 0) "• Owed to you: ₹${"%.0f".format(pendingOwed)}\n" else "") +
                        "\nRecent:\n$recent"
                }

                // 3. Schedule / Timetable / Today's plan
                if (lower.contains("schedule") || lower.contains("timetable") || lower.contains("today")) {
                    val today = LocalDate.now().toString()
                    val blocks = s.timeBlocks.filter { it.date == today }
                    val openTasks = s.tasks.filter { !it.isDone }
                    val blockText = if (blocks.isEmpty()) "No time blocks scheduled for today."
                    else blocks.joinToString("\n") { "• ${it.time} — ${it.title}" }
                    return "Today's Plan (${openTasks.size} open tasks):\n$blockText"
                }

                // 4. Tasks & priorities
                if (lower.contains("priorit") || lower.contains("task") || lower.contains("plan") || lower.contains("todo")) {
                    val open = s.tasks.filter { !it.isDone }
                    if (open.isEmpty()) return "You have no open tasks right now! Great job staying ahead."
                    val top = open.take(5).joinToString("\n") { "• ${it.title} (${it.priority.label}, ${it.category})" }
                    return "You have ${open.size} open tasks. Top priorities:\n$top"
                }

                // 5. Health / Sleep / Namaz / Hifz / XP
                if (lower.contains("sleep") || lower.contains("health") || lower.contains("workout")) {
                    val latest = s.healthEntries.firstOrNull()
                        ?: return "No health entries logged yet. Open More → Health to log sleep and workouts."
                    return "Latest Health (${latest.date}):\n• Sleep: ${latest.sleepHours} hrs\n• Workout: ${latest.workoutMinutes} mins (${latest.workoutType})\n• Calories: ${latest.calories} kcal · Protein: ${latest.proteinGrams}g"
                }
                if (lower.contains("namaz") || lower.contains("prayer") || lower.contains("hifz") || lower.contains("quran")) {
                    val today = LocalDate.now().toString()
                    val entry = s.journalEntries[today]
                    val prayed = entry?.namazCompleted?.joinToString(", ")?.ifEmpty { "None logged yet" } ?: "None logged yet"
                    val lastHifz = s.hifzRecords.firstOrNull()
                    val hifzText = lastHifz?.let { "Surah ${it.surahNumber}, Ayah ${it.fromAyah}-${it.toAyah} (${it.practiceType})" } ?: "No records yet"
                    return "Daily Spiritual Tracker:\n• Namaz today: $prayed\n• Latest Hifz: $hifzText"
                }
                if (lower.contains("xp") || lower.contains("score") || lower.contains("progress")) {
                    val done = s.tasks.count { it.isDone }
                    return "You currently have ${s.profile.xp} XP with $done of ${s.tasks.size} tasks completed!"
                }

                return "I'm Ask Buraq — here's what I can do for you:\n" +
                    "• \"Summary of money transactions\"\n" +
                    "• \"What are my priorities?\" or \"Today's schedule\"\n" +
                    "• \"Mark Qasida Hifz done\"\n" +
                    "• \"Add 500₹ for wada paav party to 7 people\"\n" +
                    "• \"Add a task for washing clothes tomorrow at 11:06 pm and remind me 5 mins before\""
            }
        }
    }

    fun simulateTestBankNotification() {
        val sampleRef = (System.currentTimeMillis() % 1000000000L).toString().padStart(10, '6')
        val sampleText = "Debited ₹245.00 to Swiggy via UPI Ref $sampleRef. Avl Bal ₹4,120.50"
        val result = UpiNotificationScanner.scan(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = sampleText
        )
        val nowStr = java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        if (result is UpiScanResult.Accepted) {
            val verified = result.tx
            val walletId = _state.value.wallets.firstOrNull()?.id.orEmpty()
            val desc = "${verified.counterparty.ifBlank { verified.upiApp }} · ${verified.transactionId}"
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
            val audit = UpiAuditEntry(
                id = UUID.randomUUID().toString(),
                timestamp = nowStr,
                appName = verified.upiApp,
                packageName = "com.google.android.apps.nbu.paisa.user",
                status = UpiAuditStatus.ACCEPTED,
                reason = "Verified ${verified.type.label} via ${verified.upiApp}",
                amount = verified.amount,
                rawSnippet = sampleText.take(90)
            )
            updateAndSave { s ->
                val updatedWallets = s.wallets.map { w ->
                    if (w.id == walletId) w.copy(balance = w.balance - verified.amount) else w
                }
                s.copy(
                    transactions = listOf(tx) + s.transactions,
                    wallets = updatedWallets,
                    upiAuditLog = (listOf(audit) + s.upiAuditLog).take(50),
                    upiFingerprints = (listOf(verified.fingerprint) + s.upiFingerprints).take(200)
                )
            }
            LifeOsNotificationManager.showPaymentNotification(
                context = getApplication(),
                title = "UPI Verified: ₹${"%.0f".format(verified.amount)} (${verified.category})",
                body = desc,
                speakVoice = _state.value.profile.alwaysVoiceOutput
            )
            showToast("UPI Verified: ₹${"%.0f".format(verified.amount)} (${verified.category}) added!")
        }
    }
}
