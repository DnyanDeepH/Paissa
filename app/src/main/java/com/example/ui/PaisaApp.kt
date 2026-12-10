package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.TransactionType
import com.example.security.AppLockConfig
import com.example.security.AppLockManager
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.FrostedGlassFab
import com.example.ui.components.LiquidGlassActionPill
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
import com.example.ui.viewmodel.PaisaTab
import com.example.ui.viewmodel.PaisaViewModel
import java.text.NumberFormat
import java.util.Locale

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

    val currencyFormatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    val topBarSubtitle = when (uiState.currentTab) {
        PaisaTab.OVERVIEW -> "Personal Ledger"
        PaisaTab.ANALYTICS -> "Financial Analytics"
        PaisaTab.PEOPLE -> uiState.selectedPersonForRecord ?: "People Ledger"
        PaisaTab.ACCOUNTS -> if (uiState.showSettingsScreen) "App Settings" else "Accounts & Wallets"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E141F))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Brand Emblem + App Title & Contextual Subtitle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111A2B))
                                .border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF38BDF8).copy(alpha = 0.55f),
                                            Color.White.copy(alpha = 0.14f)
                                        )
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.paisa_app_icon_1795088252077),
                                contentDescription = "Paisa",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(1.38f)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Paisa",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    letterSpacing = (-0.3).sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = topBarSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Sleek Apple-style Liquid Glass PDF Export Action Pill
                    LiquidGlassActionPill(
                        onClick = { viewModel.openExportPdfDialog() },
                        cornerRadius = 19.dp,
                        contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("top_bar_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export Statement (PDF)",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = Color.White.copy(alpha = 0.08f)
                )
            }
        },
        bottomBar = {
            PaisaBottomNav(
                selectedTab = uiState.currentTab,
                onTabSelected = { viewModel.setTab(it) }
            )
        },
        floatingActionButton = {
            if (uiState.currentTab == PaisaTab.ACCOUNTS && uiState.showSettingsScreen) {
                // Keep Settings uncluttered without floating overlay button
            } else if (uiState.currentTab == PaisaTab.PEOPLE) {
                FrostedGlassFab(
                    onClick = { viewModel.openAddNewPersonDialog() },
                    modifier = Modifier.testTag("add_person_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Add Person",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                FrostedGlassFab(
                    onClick = { viewModel.openAddTransactionSheet() },
                    modifier = Modifier.testTag("add_transaction_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Transaction",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = uiState.currentTab,
            transitionSpec = {
                (fadeIn(tween(210, easing = FastOutSlowInEasing)) +
                    scaleIn(
                        initialScale = 0.972f,
                        animationSpec = tween(230, easing = FastOutSlowInEasing)
                    )) togetherWith
                    (fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                        scaleOut(
                            targetScale = 0.988f,
                            animationSpec = tween(140, easing = FastOutSlowInEasing)
                        ))
            },
            label = "tab_depth_transition",
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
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
                        onAccountFilterChange = { viewModel.setAccountFilter(it) },
                        onTransactionClick = { viewModel.openAddTransactionSheet(it) },
                        onDeleteTransaction = { viewModel.requestDeleteTransaction(it) },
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
                        onDeleteTransaction = { viewModel.requestDeleteTransaction(it) },
                        onExportPersonPdf = { viewModel.openExportPdfDialog(it) }
                    )
                }

                PaisaTab.ACCOUNTS -> {
                    if (uiState.showSettingsScreen) {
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
                            onAddCategory = { name, type -> viewModel.addCustomCategory(name, type) },
                            onRenameCategory = { key, newName, isCustom, type ->
                                viewModel.renameCategory(key, newName, isCustom, type)
                            },
                            onToggleCategoryHidden = { key, type ->
                                viewModel.toggleCategoryHidden(key, type)
                            },
                            onDeleteCustomCategory = { name, type ->
                                viewModel.deleteCustomCategory(name, type)
                            },
                            onAddRecurringEntry = { title, amount, type, cat, accId, day, note ->
                                viewModel.addRecurringEntry(title, amount, type, cat, accId, day, note)
                            },
                            onToggleRecurringActive = { viewModel.toggleRecurringEntryActive(it) },
                            onLogRecurringNow = { viewModel.logRecurringEntryNow(it) },
                            onDeleteRecurringEntry = { viewModel.deleteRecurringEntry(it) },
                            onExportBackupJson = { uri, cb -> viewModel.exportBackupJson(uri, cb) },
                            onImportBackupJson = { uri, cb -> viewModel.importBackupJson(uri, cb) },
                            onExportCsv = { uri, cb -> viewModel.exportCsv(uri, cb) },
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

        // Modals & Sheets
        if (uiState.showAddTransactionSheet) {
            AddTransactionSheet(
                accounts = uiState.accounts.map { it.account },
                editingTransaction = uiState.editingTransaction,
                currencySymbol = uiState.currencySymbol,
                defaultAccountId = uiState.defaultAccountId,
                expenseCategories = uiState.activeExpenseCategories,
                incomeCategories = uiState.activeIncomeCategories,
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
            AddMoneyToPersonDialog(
                personName = uiState.personForAddingMoney!!,
                accounts = uiState.accounts.map { it.account },
                initialIsYouGot = uiState.isPersonMoneyGotMode,
                currencySymbol = uiState.currencySymbol,
                onDismiss = { viewModel.closeAddMoneyToPerson() },
                onConfirm = { amount, accountId, note, isYouGot ->
                    viewModel.giveMoneyToPerson(
                        personName = uiState.personForAddingMoney!!,
                        amount = amount,
                        accountId = accountId,
                        note = note,
                        isYouGot = isYouGot
                    )
                }
            )
        }

        if (uiState.showAddNewPersonDialog) {
            AddNewPersonDialog(
                accounts = uiState.accounts.map { it.account },
                currencySymbol = uiState.currencySymbol,
                onDismiss = { viewModel.closeAddNewPersonDialog() },
                onConfirm = { name, amount, accountId, note, isYouGot ->
                    viewModel.giveMoneyToPerson(
                        personName = name,
                        amount = amount,
                        accountId = accountId,
                        note = note,
                        isYouGot = isYouGot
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
                properties = DialogProperties(usePlatformDefaultWidth = false)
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
                            text = "Are you sure you want to delete this $typeDesc of ${uiState.currencySymbol}${currencyFormatter.format(tx.amount)}? This action cannot be undone.",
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
