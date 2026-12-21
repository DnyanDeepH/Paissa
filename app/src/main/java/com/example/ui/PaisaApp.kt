package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TransactionType
import com.example.security.AppLockConfig
import com.example.security.AppLockManager
import com.example.ui.components.CollapsingFrostedTopBar
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassUndoToast
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.PaisaBottomNav
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AddAccountDialog
import com.example.ui.screens.AddMoneyToPersonDialog
import com.example.ui.screens.AddNewPersonDialog
import com.example.ui.screens.AddTransactionSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ExportPdfDialog
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.viewmodel.OverviewTypeFilter
import com.example.ui.viewmodel.PaisaTab
import com.example.ui.viewmodel.PaisaViewModel
import com.example.util.FormatCache
import com.example.util.PaisaHapticFeedback

@Composable
fun PaisaApp(
    viewModel: PaisaViewModel,
    appLockManager: AppLockManager? = null,
    lockConfig: AppLockConfig = AppLockConfig(),
    onLockNow: () -> Unit = {},
    onSecurityChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.currentTab != PaisaTab.OVERVIEW) {
        when {
            uiState.currentTab == PaisaTab.PEOPLE && uiState.selectedPersonForRecord != null -> {
                viewModel.closePersonRecord()
            }
            uiState.currentTab == PaisaTab.ACCOUNTS && uiState.showSettingsScreen -> {
                viewModel.closeSettingsScreen()
            }
            else -> {
                viewModel.setTab(PaisaTab.OVERVIEW)
            }
        }
    }

    val accountEntities = remember(uiState.accounts) {
        uiState.accounts.map { it.account }
    }

    val (topBarTitle, topBarSubtitle) = when (uiState.currentTab) {
        PaisaTab.OVERVIEW -> "Paisa" to "Personal Ledger"
        PaisaTab.ANALYTICS -> "Analytics" to "Financial Insights"
        PaisaTab.PEOPLE -> if (uiState.selectedPersonForRecord != null) {
            uiState.selectedPersonForRecord!! to "Person Ledger"
        } else {
            "People" to "Shared Ledger"
        }
        PaisaTab.ACCOUNTS -> if (uiState.showSettingsScreen) {
            "Settings" to "App Preferences"
        } else {
            "Accounts" to "Wallets & Cards"
        }
    }

    // Scroll-aware header collapse & auto-hiding navigation bar tracker:
    // Keeps per-pixel scroll deltas in plain fields (zero Compose state writes per frame)
    // and only toggles two booleans when thresholds are actually crossed.
    val scrollTracker = remember { PaisaScrollTracker() }

    LaunchedEffect(uiState.currentTab, uiState.showSettingsScreen, uiState.selectedPersonForRecord) {
        scrollTracker.reset()
    }

    val context = LocalContext.current
    val view = LocalView.current
    val hardwareHaptic = remember(context, view) {
        PaisaHapticFeedback(
            context = context,
            view = view,
            initiallyEnabled = uiState.settings.hapticFeedbackEnabled
        )
    }
    hardwareHaptic.isEnabled = uiState.settings.hapticFeedbackEnabled

    CompositionLocalProvider(LocalHapticFeedback provides hardwareHaptic) {
    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollTracker),
            topBar = {
                ScrollAwareTopBar(
                    title = topBarTitle,
                    subtitle = topBarSubtitle,
                    isCollapsedProvider = { scrollTracker.isHeaderCollapsed },
                    hideBalances = uiState.hideBalances,
                    onToggleHideBalances = { viewModel.toggleHideBalances() },
                    onExportPdfClick = { viewModel.openExportPdfDialog() }
                )
            },
            bottomBar = {
                PaisaBottomNav(
                    selectedTab = uiState.currentTab,
                    onTabSelected = { viewModel.setTab(it) },
                    onAddActionClick = {
                        if (uiState.currentTab == PaisaTab.PEOPLE) {
                            viewModel.openAddNewPersonDialog()
                        } else {
                            viewModel.openAddTransactionSheet()
                        }
                    },
                    isVisibleProvider = { scrollTracker.isBottomBarVisible }
                )
            }
        ) { innerPadding ->
            CompositionLocalProvider(
                LocalTopBarInsetPadding provides innerPadding.calculateTopPadding()
            ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                AnimatedContent(
                    targetState = uiState.currentTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val enterOffset = { fullWidth: Int ->
                            if (forward) (fullWidth * 0.045f).toInt() else -(fullWidth * 0.045f).toInt()
                        }
                        val exitOffset = { fullWidth: Int ->
                            if (forward) -(fullWidth * 0.03f).toInt() else (fullWidth * 0.03f).toInt()
                        }
                        (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(240, easing = FastOutSlowInEasing), enterOffset) +
                            scaleIn(
                                initialScale = 0.982f,
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            )) togetherWith
                            (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing), exitOffset) +
                                scaleOut(
                                    targetScale = 0.99f,
                                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                                ))
                    },
                    label = "tab_depth_transition",
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        PaisaTab.OVERVIEW -> {
                            OverviewScreen(
                                uiState = uiState,
                                onPreviousMonth = { viewModel.previousMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onResetMonth = { viewModel.resetToCurrentMonth() },
                                onSelectCalendarDate = { y, m, d, byDay ->
                                    viewModel.selectCalendarDate(y, m, d, byDay)
                                },
                                onSearchChange = { viewModel.setSearchQuery(it) },
                                onTypeFilterChange = { viewModel.setTypeFilter(it) },
                                onAccountFilterChange = { viewModel.setAccountFilter(it) },
                                onCategoryFilterChange = { viewModel.setCategoryFilter(it) },
                                onTransactionClick = { viewModel.openAddTransactionSheet(it) },
                                onDeleteTransaction = { viewModel.deleteTransactionWithUndo(it) },
                                onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                onToggleSettled = { viewModel.toggleTransactionSettled(it) },
                                onAddTransactionClick = { viewModel.openAddTransactionSheet() },
                                onNavigateToPeople = { viewModel.setTab(PaisaTab.PEOPLE) },
                                onToggleHideBalances = { viewModel.toggleHideBalances() }
                            )
                        }

                        PaisaTab.ANALYTICS -> {
                            AnalyticsScreen(
                                uiState = uiState,
                                onPreviousMonth = { viewModel.previousMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onResetMonth = { viewModel.resetToCurrentMonth() },
                                onSelectCalendarDate = { y, m, d, byDay ->
                                    viewModel.selectCalendarDate(y, m, d, byDay)
                                },
                                onViewCategoryInOverview = { category, accountId ->
                                    viewModel.setSearchQuery("")
                                    viewModel.setTypeFilter(OverviewTypeFilter.EXPENSE)
                                    viewModel.setAccountFilter(accountId)
                                    viewModel.setCategoryFilter(category)
                                    viewModel.setTab(PaisaTab.OVERVIEW)
                                }
                            )
                        }

                        PaisaTab.PEOPLE -> {
                            PeopleScreen(
                                uiState = uiState,
                                onAddPersonClick = { viewModel.openAddNewPersonDialog() },
                                onSelectPerson = { viewModel.openPersonRecord(it) },
                                onClosePersonRecord = { viewModel.closePersonRecord() },
                                onAddMoneyToPerson = { personName, isYouGot ->
                                    viewModel.openAddMoneyToPerson(personName, isYouGot)
                                },
                                onSettleAllForPerson = { viewModel.settleAllForPerson(it) },
                                onDeletePerson = { viewModel.deletePerson(it) },
                                onToggleSettled = { viewModel.toggleTransactionSettled(it) },
                                onEditTransaction = { tx ->
                                    val targetPerson = tx.personName?.takeIf { it.isNotBlank() }
                                        ?: uiState.selectedPersonForRecord.orEmpty()
                                    viewModel.openAddMoneyToPerson(
                                        personName = targetPerson,
                                        editingTransaction = tx
                                    )
                                },
                                onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                onDeleteTransaction = { viewModel.deleteTransactionWithUndo(it) },
                                onExportPersonPdf = { viewModel.openExportPdfDialog(it) }
                            )
                        }

                PaisaTab.ACCOUNTS -> {
                    AnimatedContent(
                        targetState = uiState.showSettingsScreen,
                        transitionSpec = {
                            if (targetState) {
                                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() }) togetherWith
                                    (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -(it * 0.08f).toInt() })
                            } else {
                                (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -(it * 0.08f).toInt() }) togetherWith
                                    (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                        slideOutHorizontally(tween(230, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() })
                            }
                        },
                        label = "accounts_settings_slide",
                        modifier = Modifier.fillMaxSize()
                    ) { showSettings ->
                        if (showSettings) {
                            SettingsScreen(
                                uiState = uiState,
                                lockConfig = lockConfig,
                                onBack = { viewModel.closeSettingsScreen() },
                                onSetPin = { pin ->
                                    appLockManager?.setPin(pin)
                                    onSecurityChanged()
                                },
                                onToggleAppLock = { enabled ->
                                    appLockManager?.setAppLockEnabled(enabled)
                                    onSecurityChanged()
                                },
                                onToggleBiometric = { enabled ->
                                    appLockManager?.setBiometricEnabled(enabled)
                                    onSecurityChanged()
                                },
                                onLockNow = onLockNow,
                                onSetAutoLockDelay = { viewModel.setAutoLockDelaySeconds(it) },
                                onSetHideBalances = { viewModel.setHideBalances(it) },
                                onSetDefaultAccount = { viewModel.setDefaultAccountId(it) },
                                onSetDailyReminder = { enabled, hour, minute ->
                                    viewModel.setDailyReminder(enabled, hour, minute)
                                },
                                onSetPdfDefaults = { holder, currency, dateFmt ->
                                    viewModel.setPdfDefaults(holder, currency, dateFmt)
                                },
                                onSetHapticFeedback = { enabled ->
                                    hardwareHaptic.isEnabled = enabled
                                    viewModel.setHapticFeedbackEnabled(enabled)
                                    if (enabled) {
                                        hardwareHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onSetHistoryRetentionDays = { viewModel.setHistoryRetentionDays(it) },
                                onSetMonthlyBackupReminder = { viewModel.setMonthlyBackupReminder(it) },
                                onAddRecurringEntry = { title, amount, type, cat, accId, day, note ->
                                    viewModel.addRecurringEntry(title, amount, type, cat, accId, day, note)
                                },
                                onToggleRecurringActive = { viewModel.toggleRecurringEntryActive(it) },
                                onLogRecurringNow = { viewModel.logRecurringEntryNow(it) },
                                onDeleteRecurringEntry = { viewModel.deleteRecurringEntry(it) },
                                onExportBackupJson = { uri, cb -> viewModel.exportBackupJson(uri, cb) },
                                onImportBackupJson = { uri, cb -> viewModel.importBackupJson(uri, cb) },
                                onExportCsv = { uri, cb -> viewModel.exportCsv(uri, cb) },
                                onRestoreDeletedTransaction = { viewModel.restoreDeletedTransaction(it) },
                                onPermanentlyDeleteHistoryItem = { viewModel.permanentlyDeleteHistoryItem(it) },
                                onClearDeletedHistory = { viewModel.clearDeletedHistory() },
                                onClearAllData = { viewModel.clearAllData() }
                            )
                        } else {
                            AccountsScreen(
                                uiState = uiState,
                                lockConfig = lockConfig,
                                onOpenSettingsClick = { viewModel.openSettingsScreen() },
                                onAddAccountClick = { viewModel.openAddAccountDialog() },
                                onEditAccount = { viewModel.openAddAccountDialog(it) },
                                onDeleteAccount = { viewModel.deleteAccount(it) }
                            )
                        }
                    }
                }
            }
        }
            }
            }
        }

        // Floating Liquid Glass "Undo" Toast Pill above Bottom Navigation Bar
        LiquidGlassUndoToast(
            banner = uiState.undoBanner,
            onUndo = { viewModel.undoLastAction() },
            onDismiss = { viewModel.dismissUndoBanner() },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Modals & Sheets
        if (uiState.showAddTransactionSheet) {
            AddTransactionSheet(
                accounts = accountEntities,
                editingTransaction = uiState.editingTransaction,
                currencySymbol = uiState.currencySymbol,
                defaultAccountId = uiState.defaultAccountId,
                expenseCategories = uiState.activeExpenseCategories,
                incomeCategories = uiState.activeIncomeCategories,
                customExpenseCategoryNames = uiState.settings.customExpenseCategories.toSet(),
                customIncomeCategoryNames = uiState.settings.customIncomeCategories.toSet(),
                onAddCategory = { name, type, emoji, colorHex ->
                    viewModel.addCustomCategory(name, type, emoji, colorHex)
                },
                onDeleteCustomCategory = { name, type ->
                    viewModel.deleteCustomCategory(name, type)
                },
                onDismiss = { viewModel.closeAddTransactionSheet() },
                onSave = { id, accountId, toAccountId, amount, type, category, note, timestamp, personName, isSettled ->
                    viewModel.saveTransaction(
                        id = id,
                        accountId = accountId,
                        toAccountId = toAccountId,
                        amount = amount,
                        type = type,
                        category = category,
                        note = note,
                        timestamp = timestamp,
                        personName = personName,
                        isSettled = isSettled
                    )
                }
            )
        }

        if (uiState.personForAddingMoney != null) {
            val editingPersonTx = uiState.editingPersonTransaction
            AddMoneyToPersonDialog(
                personName = uiState.personForAddingMoney!!,
                accounts = accountEntities,
                initialIsYouGot = uiState.isPersonMoneyGotMode,
                editingTransaction = editingPersonTx,
                currencySymbol = uiState.currencySymbol,
                onDismiss = { viewModel.closeAddMoneyToPerson() },
                onConfirm = { amount, accountId, note, isYouGot, timestamp ->
                    viewModel.giveMoneyToPerson(
                        personName = uiState.personForAddingMoney!!,
                        amount = amount,
                        accountId = accountId,
                        note = note,
                        isYouGot = isYouGot,
                        timestamp = timestamp,
                        editingId = editingPersonTx?.id ?: 0L,
                        isSettled = editingPersonTx?.isSettled ?: false
                    )
                }
            )
        }

        if (uiState.showAddNewPersonDialog) {
            AddNewPersonDialog(
                accounts = accountEntities,
                currencySymbol = uiState.currencySymbol,
                onDismiss = { viewModel.closeAddNewPersonDialog() },
                onConfirm = { name, amount, accountId, note, isYouGot, timestamp ->
                    viewModel.giveMoneyToPerson(
                        personName = name,
                        amount = amount,
                        accountId = accountId,
                        note = note,
                        isYouGot = isYouGot,
                        timestamp = timestamp
                    )
                }
            )
        }

        if (uiState.showAddAccountDialog) {
            val editingAcc = uiState.editingAccount
            AddAccountDialog(
                currencySymbol = uiState.currencySymbol,
                editingAccount = editingAcc,
                onDismiss = { viewModel.closeAddAccountDialog() },
                onSave = { name, type, initialBalance, colorHex ->
                    if (editingAcc != null) {
                        viewModel.updateAccount(editingAcc.id, name, type, initialBalance, colorHex)
                    } else {
                        viewModel.createAccount(name, type, initialBalance, colorHex)
                    }
                }
            )
        }

        // Midnight Slate Delete Confirmation Dialog
        if (uiState.transactionPendingDelete != null) {
            val tx = uiState.transactionPendingDelete!!
            val typeDesc = when (tx.type) {
                TransactionType.LENT.name -> "record for ${tx.personName ?: "person"}"
                TransactionType.TRANSFER.name -> "transfer entry"
                TransactionType.INCOME.name -> "income entry"
                else -> "expense entry (${tx.category})"
            }

            Dialog(
                onDismissRequest = { viewModel.cancelDeleteTransaction() },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF131923),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth(0.90f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF3D57).copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFFF8A80),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Delete Entry?",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.cancelDeleteTransaction() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Are you sure you want to delete this $typeDesc of ${uiState.currencySymbol}${FormatCache.formatCurrency(tx.amount)}? This action cannot be undone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFCBD5E1)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FrostedGlassButton(
                                onClick = { viewModel.cancelDeleteTransaction() },
                                accentColor = Color(0xFF64748B),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(46.dp)
                                    .testTag("cancel_delete_button")
                            ) {
                                Text("Cancel", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }

                            FrostedGlassButton(
                                onClick = { viewModel.confirmDeleteTransaction() },
                                accentColor = Color(0xFFFF3D57),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(46.dp)
                                    .testTag("confirm_delete_button")
                            ) {
                                Text("Delete", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.showExportPdfDialog) {
            ExportPdfDialog(
                uiState = uiState,
                onDismiss = { viewModel.closeExportPdfDialog() }
            )
        }
    }
    }
}

private class PaisaScrollTracker : NestedScrollConnection {
    private var scrollOffsetPx: Float = 0f
    private var directionalDeltaPx: Float = 0f

    var isHeaderCollapsed by mutableStateOf(false)
        private set
    var isBottomBarVisible by mutableStateOf(true)
        private set

    fun reset() {
        scrollOffsetPx = 0f
        directionalDeltaPx = 0f
        if (isHeaderCollapsed) isHeaderCollapsed = false
        if (!isBottomBarVisible) isBottomBarVisible = true
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val dy = consumed.y
        if (dy != 0f) {
            scrollOffsetPx = (scrollOffsetPx - dy).coerceAtLeast(0f)
            val nextCollapsed = scrollOffsetPx > 32f
            if (nextCollapsed != isHeaderCollapsed) {
                isHeaderCollapsed = nextCollapsed
            }
            if (scrollOffsetPx <= 24f) {
                if (!isBottomBarVisible) isBottomBarVisible = true
                directionalDeltaPx = 0f
            } else {
                if ((dy < 0f && directionalDeltaPx > 0f) || (dy > 0f && directionalDeltaPx < 0f)) {
                    directionalDeltaPx = 0f
                }
                directionalDeltaPx += dy
                if (directionalDeltaPx < -44f && scrollOffsetPx > 72f) {
                    if (isBottomBarVisible) isBottomBarVisible = false
                    directionalDeltaPx = 0f
                } else if (directionalDeltaPx > 32f) {
                    if (!isBottomBarVisible) isBottomBarVisible = true
                    directionalDeltaPx = 0f
                }
            }
        } else if (available.y > 4f) {
            scrollOffsetPx = 0f
            directionalDeltaPx = 0f
            if (isHeaderCollapsed) isHeaderCollapsed = false
            if (!isBottomBarVisible) isBottomBarVisible = true
        }
        return Offset.Zero
    }
}

@Composable
private fun ScrollAwareTopBar(
    title: String,
    subtitle: String,
    isCollapsedProvider: () -> Boolean,
    hideBalances: Boolean,
    onToggleHideBalances: () -> Unit,
    onExportPdfClick: () -> Unit
) {
    CollapsingFrostedTopBar(
        title = title,
        subtitle = subtitle,
        isCollapsed = isCollapsedProvider(),
        hideBalances = hideBalances,
        onToggleHideBalances = onToggleHideBalances,
        onExportPdfClick = onExportPdfClick
    )
}
