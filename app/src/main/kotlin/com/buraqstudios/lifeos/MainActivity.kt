package com.buraqstudios.lifeos

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buraqstudios.lifeos.service.TransactionNotificationListener
import com.buraqstudios.lifeos.ui.components.*
import com.buraqstudios.lifeos.ui.screens.*
import com.buraqstudios.lifeos.ui.theme.LifeOsBackground
import com.buraqstudios.lifeos.ui.theme.LifeOsTheme
import com.buraqstudios.lifeos.viewmodel.LifeOsViewModel
import java.util.Locale

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: LifeOsViewModel = viewModel()
            val state by vm.state.collectAsState()
            val toastMsg by vm.toastMessage.collectAsState()
            val focusMode by vm.focusMode.collectAsState()
            val focusSeconds by vm.focusSecondsLeft.collectAsState()
            val focusRunning by vm.focusRunning.collectAsState()
            val focusTask by vm.focusTaskTitle.collectAsState()
            val availableUpdate by vm.availableUpdate.collectAsState()
            val isDownloadingUpdate by vm.isDownloadingUpdate.collectAsState()
            val updateProgress by vm.updateProgress.collectAsState()

            var showSplash by remember { mutableStateOf(true) }
            var currentTab by remember { mutableStateOf(BottomTab.HOME) }
            var moreSubScreen by remember { mutableStateOf(MoreSubScreen.MENU) }
            var showSearchDialog by remember { mutableStateOf(false) }
            var isAppLocked by remember(state.isLoggedIn, state.profile.passkeyEnabled) {
                mutableStateOf(state.isLoggedIn && state.profile.passkeyEnabled)
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, state.isLoggedIn, state.profile.passkeyEnabled, state.profile.lockOnBackground) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP &&
                        state.isLoggedIn &&
                        state.profile.passkeyEnabled &&
                        state.profile.lockOnBackground
                    ) {
                        isAppLocked = true
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val ttsRef = remember { arrayOfNulls<TextToSpeech>(1) }
            DisposableEffect(Unit) {
                ttsRef[0] = TextToSpeech(applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsRef[0]?.language = Locale.getDefault()
                        ttsRef[0]?.setSpeechRate(0.86f)
                        ttsRef[0]?.setPitch(1.0f)
                    }
                }
                val rx = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        vm.reloadFromDisk()
                    }
                }
                ContextCompat.registerReceiver(
                    this@MainActivity,
                    rx,
                    IntentFilter(TransactionNotificationListener.ACTION_AUTO_TX_ADDED),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                onDispose {
                    unregisterReceiver(rx)
                    ttsRef[0]?.shutdown()
                }
            }

            val voiceLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val spoken = result.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        val reply = vm.sendAssistantMessage(spoken)
                        if (reply.isNotBlank()) {
                            val cleanSpeech = reply
                                .replace("•", ". ")
                                .replace("\n", ". ")
                                .replace("₹", " rupees ")
                                .take(240)
                            ttsRef[0]?.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, "lifeos_reply")
                        }
                    }
                }
            }

            val launchVoiceCommand: () -> Unit = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a Life OS command...")
                }
                try {
                    voiceLauncher.launch(intent)
                } catch (_: Exception) {
                    vm.showToast("Speech recognizer unavailable on this device.")
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { _ -> }

            LaunchedEffect(Unit) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N &&
                    TransactionNotificationListener.isNotificationAccessEnabled(this@MainActivity)
                ) {
                    try {
                        android.service.notification.NotificationListenerService.requestRebind(
                            android.content.ComponentName(this@MainActivity, TransactionNotificationListener::class.java)
                        )
                    } catch (_: Exception) {}
                }
            }

            val openNotificationAccess: () -> Unit = {
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } catch (_: Exception) {
                    vm.showToast("Open Settings > Notification Access to enable Life OS.")
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(toastMsg) {
                toastMsg?.let {
                    snackbarHostState.showSnackbar(it)
                    vm.clearToast()
                }
            }

            LifeOsTheme(
                palette = state.profile.palette,
                isDark = state.profile.isDarkMode,
                blackHat = state.profile.blackHatMode,
                hapticsEnabled = state.profile.hapticsEnabled
            ) {
                when {
                    showSplash -> SplashScreen(
                        palette = state.profile.palette,
                        blackHat = state.profile.blackHatMode,
                        onFinished = { showSplash = false }
                    )
                    !state.isLoggedIn -> AuthScreen(
                        currentPalette = state.profile.palette,
                        onSelectPalette = vm::setPalette,
                        onLoginWithEmail = vm::loginWithEmail,
                        onCreateAccount = vm::createAccount,
                        onGoogleAuth = vm::loginWithGoogle,
                        onRequestOtp = vm::requestPasswordResetOtp,
                        onVerifyOtpAndReset = vm::verifyOtpAndResetPassword
                    )
                    isAppLocked -> PasskeyLockScreen(
                        userName = state.profile.name,
                        biometricEnabled = state.profile.biometricEnabled,
                        hasPinConfigured = state.profile.passkeyPinHash.isNotBlank(),
                        onVerifyPin = vm::verifyPasskeyPin,
                        onUnlocked = { isAppLocked = false }
                    )
                    else -> {
                        val pageTitle = if (currentTab == BottomTab.MORE) moreSubScreen.title else currentTab.label
                        val showBack = currentTab == BottomTab.MORE && moreSubScreen != MoreSubScreen.MENU

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                LifeOsTopBar(
                                    pageTitle = pageTitle,
                                    userInitial = state.profile.name.take(1).uppercase().ifEmpty { "U" },
                                    palette = state.profile.palette,
                                    blackHat = state.profile.blackHatMode,
                                    isDark = state.profile.isDarkMode,
                                    showBack = showBack,
                                    onBack = { moreSubScreen = MoreSubScreen.MENU },
                                    onAssistantClick = { currentTab = BottomTab.ASSISTANT },
                                    onSearchClick = { showSearchDialog = true },
                                    onToggleDark = vm::toggleDarkMode,
                                    onProfileClick = {
                                        currentTab = BottomTab.MORE
                                        moreSubScreen = MoreSubScreen.PROFILE
                                    }
                                )
                            },
                            bottomBar = {
                                LifeOsBottomBar(
                                    currentTab = currentTab,
                                    onSelectTab = { tab ->
                                        currentTab = tab
                                        if (tab == BottomTab.MORE) {
                                            moreSubScreen = MoreSubScreen.MENU
                                        }
                                    }
                                )
                            }
                        ) { innerPadding ->
                            LifeOsBackground {
                                Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                                    when (currentTab) {
                                        BottomTab.HOME -> HomeScreen(
                                            state = state,
                                            onOpenTasks = { currentTab = BottomTab.TASKS },
                                            onOpenTimetable = {
                                                currentTab = BottomTab.MORE
                                                moreSubScreen = MoreSubScreen.TIMETABLE
                                            },
                                            onOpenJournal = {
                                                currentTab = BottomTab.MORE
                                                moreSubScreen = MoreSubScreen.JOURNAL
                                            },
                                            onOpenBudget = { currentTab = BottomTab.BUDGET },
                                            onOpenAssistant = { currentTab = BottomTab.ASSISTANT },
                                            onOpenGoals = {
                                                currentTab = BottomTab.MORE
                                                moreSubScreen = MoreSubScreen.PLUGINS
                                            },
                                            onOpenShopping = {
                                                currentTab = BottomTab.MORE
                                                moreSubScreen = MoreSubScreen.SHOPPING
                                            }
                                        )

                                        BottomTab.TASKS -> TasksScreen(
                                            state = state,
                                            onAddTask = vm::addTask,
                                            onToggleTask = vm::toggleTaskDone,
                                            onDeleteTask = vm::deleteTask,
                                            onFocusTask = { task ->
                                                vm.setFocusTask(task.title)
                                                currentTab = BottomTab.MORE
                                                moreSubScreen = MoreSubScreen.FOCUS
                                            },
                                            onScheduleTask = { task, timeStr, dateStr ->
                                                vm.scheduleTaskToTimetable(task, time = timeStr, date = dateStr)
                                            },
                                            onResetTasks = vm::resetTasks
                                        )

                                        BottomTab.BUDGET -> BudgetScreen(
                                            state = state,
                                            onOpenAssistant = { currentTab = BottomTab.ASSISTANT },
                                            onAddTransaction = vm::addTransaction,
                                            onUpdateTransaction = vm::updateTransaction,
                                            onDeleteTransaction = vm::deleteTransaction,
                                            onAddWallet = vm::addWallet,
                                            onAddBorrowLend = vm::addBorrowLend,
                                            onToggleBorrowLendPaid = vm::toggleBorrowLendPaid,
                                            onDeleteBorrowLend = vm::deleteBorrowLend,
                                            onAddBillSplit = vm::addBillSplit,
                                            onResetBudget = vm::resetBudget,
                                            onOpenNotificationAccess = openNotificationAccess,
                                            onTestAutoRead = vm::simulateTestBankNotification,
                                            onSendBorrowReminder = vm::sendBorrowLendReminder,
                                            onAddSavedCard = vm::addSavedCard,
                                            onDeleteSavedCard = vm::deleteSavedCard,
                                            onRecordLifeWalletPayment = vm::recordLifeWalletPayment,
                                            onUpdateCategoryBudget = vm::updateCategoryBudget
                                        )

                                        BottomTab.ASSISTANT -> AssistantScreen(
                                            state = state,
                                            onSendMessage = { vm.sendAssistantMessage(it) },
                                            onStartVoiceCommand = launchVoiceCommand
                                        )

                                        BottomTab.MORE -> when (moreSubScreen) {
                                            MoreSubScreen.MENU -> MoreHubScreen(onSelectSubScreen = { moreSubScreen = it })
                                            MoreSubScreen.SHOPPING -> SmartShoppingScreen(
                                                state = state,
                                                onUpdateAffiliateTags = vm::updateAffiliateTags,
                                                onLogPurchaseIntent = { amt, desc, cat ->
                                                    vm.addTransaction(
                                                        amt,
                                                        com.buraqstudios.lifeos.model.TransactionType.EXPENSE,
                                                        java.time.LocalDate.now().toString(),
                                                        cat,
                                                        desc,
                                                        state.wallets.firstOrNull()?.id.orEmpty(),
                                                        "#smartshop"
                                                    )
                                                }
                                            )
                                            MoreSubScreen.JOURNAL -> JournalScreen(
                                                state = state,
                                                onSaveJournal = vm::saveJournalEntry,
                                                onToggleAttendance = vm::toggleAttendance,
                                                onToggleNamaz = vm::toggleNamaz,
                                                onAddHifz = vm::addHifzRecord,
                                                onOpenPlugins = { moreSubScreen = MoreSubScreen.PLUGINS }
                                            )
                                            MoreSubScreen.PLUGINS -> PluginsScreen(
                                                state = state,
                                                onTogglePlugin = vm::togglePlugin,
                                                onAddCustomDayType = vm::addCustomDayType,
                                                onRemoveCustomDayType = vm::removeCustomDayType,
                                                onAddGoal = vm::addGoal,
                                                onIncrementGoal = vm::incrementGoal,
                                                onDeleteGoal = vm::deleteGoal,
                                                onOpenJournal = { moreSubScreen = MoreSubScreen.JOURNAL }
                                            )
                                            MoreSubScreen.TIMETABLE -> TimetableScreen(
                                                state = state,
                                                onAddBlock = vm::addTimeBlock,
                                                onToggleBlock = vm::toggleTimeBlockDone,
                                                onDeleteBlock = vm::deleteTimeBlock,
                                                onCopyDay = vm::copyTimetableDay,
                                                onTestReminderVoice = vm::testReminderAndVoiceNow
                                            )
                                            MoreSubScreen.HEALTH -> HealthScreen(
                                                state = state,
                                                onLogHealth = vm::logHealth
                                            )
                                            MoreSubScreen.REPORTS -> ReportsScreen(state = state)
                                            MoreSubScreen.FOCUS -> FocusStudioScreen(
                                                state = state,
                                                mode = focusMode,
                                                secondsLeft = focusSeconds,
                                                isRunning = focusRunning,
                                                taskTitle = focusTask,
                                                onSelectMode = vm::selectFocusMode,
                                                onToggleRun = vm::toggleFocusTimer,
                                                onReset = vm::resetFocusTimer
                                            )
                                            MoreSubScreen.PROFILE -> ProfileSettingsScreen(
                                                state = state,
                                                onSetBlackHat = vm::setBlackHatMode,
                                                onSelectPalette = vm::setPalette,
                                                onToggleDarkMode = vm::toggleDarkMode,
                                                onToggleReminders = vm::toggleReminders,
                                                onSaveUpi = vm::updateUpiDetails,
                                                onSaveSmtpAndWhatsapp = vm::updateSmtpAndWhatsapp,
                                                onToggleAutoRead = vm::toggleAutoReadNotifications,
                                                onToggleAlwaysVoice = vm::toggleAlwaysVoiceOutput,
                                                onOpenNotificationAccess = openNotificationAccess,
                                                onSendTestEmail = {
                                                    vm.sendSmtpEmail(
                                                        "/api/email/welcome",
                                                        "Welcome to Life OS",
                                                        "Your Life OS SMTP mail integration is active!"
                                                    )
                                                },
                                                onCheckForUpdates = { vm.checkForUpdates(manual = true) },
                                                onSignOut = vm::signOut,
                                                onSetPasskeyPin = vm::setPasskeyPin,
                                                onDisablePasskeyLock = vm::disablePasskeyLock,
                                                onToggleBiometricUnlock = vm::toggleBiometricUnlock,
                                                onToggleHaptics = vm::toggleHaptics,
                                                onTestReminderVoice = vm::testReminderAndVoiceNow
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        availableUpdate?.let { info ->
                            InAppUpdateDialog(
                                versionName = info.versionName,
                                releaseNotes = info.releaseNotes,
                                isDownloading = isDownloadingUpdate,
                                progress = updateProgress,
                                onDownloadAndInstall = vm::downloadAndInstallUpdate,
                                onDismiss = vm::dismissUpdate
                            )
                        }

                        if (showSearchDialog) {
                            var query by remember { mutableStateOf("") }
                            val taskHits = state.tasks.filter { query.isNotBlank() && it.title.contains(query, true) }
                            val txHits = state.transactions.filter { query.isNotBlank() && it.description.contains(query, true) }
                            AlertDialog(
                                onDismissRequest = { showSearchDialog = false },
                                title = { Text("Quick Search") },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = query,
                                            onValueChange = { query = it },
                                            label = { Text("Search tasks or transactions") },
                                            singleLine = true
                                        )
                                        taskHits.take(4).forEach {
                                            Text("Task: ${it.title}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        txHits.take(4).forEach {
                                            Text("Tx: ${it.description} (₹${"%.0f".format(it.amount)})", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showSearchDialog = false }) { Text("Close") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
