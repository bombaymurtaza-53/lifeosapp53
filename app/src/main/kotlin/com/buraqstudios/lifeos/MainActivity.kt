package com.buraqstudios.lifeos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.buraqstudios.lifeos.ui.components.*
import com.buraqstudios.lifeos.ui.screens.*
import com.buraqstudios.lifeos.ui.theme.LifeOsBackground
import com.buraqstudios.lifeos.ui.theme.LifeOsTheme
import com.buraqstudios.lifeos.viewmodel.LifeOsViewModel

class MainActivity : ComponentActivity() {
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

            var showSplash by remember { mutableStateOf(true) }
            var currentTab by remember { mutableStateOf(BottomTab.HOME) }
            var moreSubScreen by remember { mutableStateOf(MoreSubScreen.MENU) }
            var showSearchDialog by remember { mutableStateOf(false) }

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
                blackHat = state.profile.blackHatMode
            ) {
                when {
                    showSplash -> SplashScreen(onFinished = { showSplash = false })
                    !state.isLoggedIn -> AuthScreen(
                        currentPalette = state.profile.palette,
                        onSelectPalette = vm::setPalette,
                        onLogin = vm::login
                    )
                    else -> {
                        val pageTitle = if (currentTab == BottomTab.MORE) moreSubScreen.title else currentTab.label
                        val showBack = currentTab == BottomTab.MORE && moreSubScreen != MoreSubScreen.MENU

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                LifeOsTopBar(
                                    pageTitle = pageTitle,
                                    userInitial = state.profile.name.take(1).uppercase().ifEmpty { "M" },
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
                                            onOpenAssistant = { currentTab = BottomTab.ASSISTANT }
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
                                            onScheduleTask = { task -> vm.scheduleTaskToTimetable(task) },
                                            onResetTasks = vm::resetTasks
                                        )

                                        BottomTab.BUDGET -> BudgetScreen(
                                            state = state,
                                            onOpenAssistant = { currentTab = BottomTab.ASSISTANT },
                                            onAddTransaction = vm::addTransaction,
                                            onDeleteTransaction = vm::deleteTransaction,
                                            onAddWallet = vm::addWallet,
                                            onAddBorrowLend = vm::addBorrowLend,
                                            onToggleBorrowLendPaid = vm::toggleBorrowLendPaid,
                                            onDeleteBorrowLend = vm::deleteBorrowLend,
                                            onAddBillSplit = vm::addBillSplit,
                                            onResetBudget = vm::resetBudget
                                        )

                                        BottomTab.ASSISTANT -> AssistantScreen(
                                            state = state,
                                            onSendMessage = vm::sendAssistantMessage
                                        )

                                        BottomTab.MORE -> when (moreSubScreen) {
                                            MoreSubScreen.MENU -> MoreHubScreen(onSelectSubScreen = { moreSubScreen = it })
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
                                                onOpenJournal = { moreSubScreen = MoreSubScreen.JOURNAL }
                                            )
                                            MoreSubScreen.TIMETABLE -> TimetableScreen(
                                                state = state,
                                                onAddBlock = vm::addTimeBlock,
                                                onToggleBlock = vm::toggleTimeBlockDone,
                                                onDeleteBlock = vm::deleteTimeBlock,
                                                onCopyDay = vm::copyTimetableDay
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
                                                onSignOut = vm::signOut
                                            )
                                        }
                                    }
                                }
                            }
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
