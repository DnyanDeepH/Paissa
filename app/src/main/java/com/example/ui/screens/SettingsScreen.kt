package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.local.entity.DeletedTransactionEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.model.TransactionType
import com.example.reminder.DailyReminderScheduler
import com.example.security.AppLockConfig
import com.example.settings.PaisaPreferencesManager
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.IosSpringSwitch
import com.example.ui.components.LiquidGlassSegmentItem
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.viewmodel.PaisaUiState
import com.example.util.BackupRestoreSummary
import com.example.util.DataPortabilityManager
import com.example.widget.PaisaWidgetProvider

@Composable
fun SettingsScreen(
    uiState: PaisaUiState,
    lockConfig: AppLockConfig,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onSetAutoLockDelay: (Int) -> Unit,
    onSetHideBalances: (Boolean) -> Unit,
    onSetDefaultAccount: (Long) -> Unit,
    onSetDailyReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSetPdfDefaults: (holderName: String, currencySymbol: String, dateFormat: String) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit = {},
    onSetHistoryRetentionDays: (Int) -> Unit = {},
    onSetMonthlyBackupReminder: (Boolean) -> Unit = {},
    onAddCategory: (name: String, type: TransactionType) -> Boolean,
    onRenameCategory: (originalKey: String, newName: String, isCustom: Boolean, type: TransactionType) -> Unit,
    onToggleCategoryHidden: (key: String, type: TransactionType) -> Unit,
    onDeleteCustomCategory: (name: String, type: TransactionType) -> Unit,
    onAddRecurringEntry: (String, Double, TransactionType, String, Long, Int, String) -> Unit,
    onToggleRecurringActive: (RecurringEntryEntity) -> Unit,
    onLogRecurringNow: (RecurringEntryEntity) -> Unit,
    onDeleteRecurringEntry: (RecurringEntryEntity) -> Unit,
    onExportBackupJson: (Uri, (Result<BackupRestoreSummary>) -> Unit) -> Unit,
    onImportBackupJson: (Uri, (Result<BackupRestoreSummary>) -> Unit) -> Unit,
    onExportCsv: (Uri, (Result<Int>) -> Unit) -> Unit,
    onRestoreDeletedTransaction: (DeletedTransactionEntity) -> Unit = {},
    onPermanentlyDeleteHistoryItem: (Long) -> Unit = {},
    onClearDeletedHistory: () -> Unit = {},
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val settings = uiState.settings
    val accountsRaw = remember(uiState.accounts) { uiState.accounts.map { it.account } }
    val defaultAccountName = remember(accountsRaw, uiState.defaultAccountId) {
        accountsRaw.firstOrNull { it.id == uiState.defaultAccountId }?.name
            ?: accountsRaw.firstOrNull()?.name
            ?: "Not set"
    }

    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showDefaultAccountDialog by remember { mutableStateOf(false) }
    var showCategoriesDialog by remember { mutableStateOf(false) }
    var showPdfDefaultsDialog by remember { mutableStateOf(false) }
    var showReminderTimeDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    // SAF Launchers (Zero Storage Permissions — Play Policy Compliant)
    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackupJson(uri) { result ->
                result.onSuccess { summary ->
                    Toast.makeText(
                        context,
                        "Backup saved (${summary.accountCount} accounts, ${summary.transactionCount} entries)",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(context, "Backup failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackupJson(uri) { result ->
                result.onSuccess { summary ->
                    Toast.makeText(
                        context,
                        "Restored ${summary.accountCount} accounts & ${summary.transactionCount} entries",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(context, "Restore failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsv(uri) { result ->
                result.onSuccess { count ->
                    Toast.makeText(context, "CSV exported ($count entries)", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, "CSV export failed: ${err.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Android 13+ Notification Permission Launcher for Daily Expense Reminder
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetDailyReminder(true, settings.dailyReminderHour, settings.dailyReminderMinute)
            Toast.makeText(
                context,
                "Daily reminder set for ${DailyReminderScheduler.formatReminderTime(settings.dailyReminderHour, settings.dailyReminderMinute)}",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "Notification permission is required for daily reminders",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Android 13+ Notification Permission Launcher for Monthly Backup Reminder
    val backupReminderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetMonthlyBackupReminder(true)
            Toast.makeText(
                context,
                "Monthly backup reminder enabled",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                context,
                "Notification permission is required for monthly backup reminders",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Midnight Slate Palette Tokens
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val dividerColor = Color.White.copy(alpha = 0.07f)
    val mutedText = Color(0xFF94A3B8)
    val incomeGreen = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val dangerAccent = Color(0xFFFF3D57)
    val dangerHighlight = Color(0xFFFF8A80)
    val actionBlue = Color(0xFF0284C7)
    val skyAccent = Color(0xFF38BDF8)
    val amberAccent = Color(0xFFF59E0B)
    val purpleAccent = Color(0xFFA855F7)
    val slateAccent = Color(0xFF64748B)

    val topBarInset = LocalTopBarInsetPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 12.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Settings Header with Back Button
        item(key = "settings_header", contentType = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("settings_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Accounts",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Preferences, automation, backups & security",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
            }
        }

        // ============================================================
        // SECTION 1: LEDGER & PREFERENCES
        // ============================================================
        item(key = "label_ledger", contentType = "section_label") { SettingsSectionLabel("LEDGER & PREFERENCES") }
        item(key = "card_ledger", contentType = "group_card") {
            SettingsGroupCard(cardBg = cardBg, borderColor = subtleBorder) {
                SettingsActionRow(
                    icon = Icons.Default.AccountBalanceWallet,
                    iconTint = skyAccent,
                    title = "Default Account",
                    subtitle = "$defaultAccountName • Pre-selected for entries & widget",
                    onClick = { showDefaultAccountDialog = true },
                    testTag = "setting_default_account"
                )
                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Default.Category,
                    iconTint = purpleAccent,
                    title = "Manage Categories",
                    subtitle = "${uiState.activeExpenseCategories.size} expense • ${uiState.activeIncomeCategories.size} income active",
                    onClick = { showCategoriesDialog = true },
                    testTag = "setting_manage_categories"
                )
                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                val activeRecurringCount = uiState.recurringEntries.count { it.isActive }
                SettingsActionRow(
                    icon = Icons.Default.Autorenew,
                    iconTint = incomeHighlight,
                    title = "Recurring Entries",
                    subtitle = if (uiState.recurringEntries.isEmpty()) {
                        "Auto-log monthly rent, salary & bills"
                    } else {
                        "$activeRecurringCount active of ${uiState.recurringEntries.size} monthly items"
                    },
                    onClick = { showRecurringDialog = true },
                    testTag = "setting_recurring_entries"
                )
                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                // Haptic Feedback Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.Vibration, tint = skyAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Haptic Feedback",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (settings.hapticFeedbackEnabled) {
                                "Tactile vibrations on switches, swipes & nav pills"
                            } else {
                                "Tactile vibrations are turned off"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.hapticFeedbackEnabled) mutedText else Color(0xFF64748B)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosSpringSwitch(
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onSetHapticFeedback,
                        modifier = Modifier.testTag("haptic_feedback_switch")
                    )
                }
            }
        }

        // ============================================================
        // SECTION 2: REMINDERS & WIDGET
        // ============================================================
        item(key = "label_reminders", contentType = "section_label") { SettingsSectionLabel("REMINDERS & WIDGET") }
        item(key = "card_reminders", contentType = "group_card") {
            SettingsGroupCard(cardBg = cardBg, borderColor = subtleBorder) {
                // Daily Expense Reminder Switch Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.NotificationsActive, tint = amberAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Expense Reminder",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = if (settings.dailyReminderEnabled) {
                                "Scheduled daily at ${DailyReminderScheduler.formatReminderTime(settings.dailyReminderHour, settings.dailyReminderMinute)}"
                            } else {
                                "Get a gentle nudge to log daily entries"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.dailyReminderEnabled) skyAccent else mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosSpringSwitch(
                        checked = settings.dailyReminderEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                onSetDailyReminder(false, settings.dailyReminderHour, settings.dailyReminderMinute)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetDailyReminder(true, settings.dailyReminderHour, settings.dailyReminderMinute)
                                Toast.makeText(
                                    context,
                                    "Daily reminder set for ${DailyReminderScheduler.formatReminderTime(settings.dailyReminderHour, settings.dailyReminderMinute)}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.testTag("daily_reminder_switch")
                    )
                }

                // Reminder Time Row when enabled
                if (settings.dailyReminderEnabled) {
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { showReminderTimeDialog = true }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("reminder_time_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(icon = Icons.Default.Schedule, tint = skyAccent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reminder Time",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Tap to adjust daily notification time",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = actionBlue.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, skyAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = DailyReminderScheduler.formatReminderTime(settings.dailyReminderHour, settings.dailyReminderMinute),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Home Screen Quick-Add Widget Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 66.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("home_widget_card"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.Widgets, tint = skyAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Home Screen Quick-Add Widget",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Log expenses, income & money gave from Home",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FrostedGlassButton(
                        onClick = {
                            val pinned = PaisaWidgetProvider.requestPinWidget(context)
                            if (pinned) {
                                Toast.makeText(context, "Confirm on Home Screen to add Paisa Widget", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Long-press Home Screen → Widgets → Paisa", Toast.LENGTH_LONG).show()
                            }
                        },
                        accentColor = actionBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("pin_home_widget_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ============================================================
        // SECTION 3: EXPORTS & BACKUP
        // ============================================================
        item(key = "label_exports", contentType = "section_label") { SettingsSectionLabel("EXPORTS & BACKUP") }
        item(key = "card_exports", contentType = "group_card") {
            SettingsGroupCard(cardBg = cardBg, borderColor = subtleBorder) {
                val pdfSummary = buildString {
                    if (settings.pdfAccountHolderName.isNotBlank()) {
                        append(settings.pdfAccountHolderName)
                        append(" • ")
                    }
                    append(settings.currencySymbol)
                    append(" • ")
                    append(settings.pdfDateFormat)
                }
                SettingsActionRow(
                    icon = Icons.Default.PictureAsPdf,
                    iconTint = dangerHighlight,
                    title = "PDF Statement Defaults",
                    subtitle = pdfSummary,
                    onClick = { showPdfDefaultsDialog = true },
                    testTag = "setting_pdf_defaults"
                )
                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                SettingsActionRow(
                    icon = Icons.Default.TableChart,
                    iconTint = incomeHighlight,
                    title = "Export to CSV / Excel",
                    subtitle = "Save ${uiState.allTransactions.size} ledger entries as spreadsheet (.csv)",
                    onClick = { exportCsvLauncher.launch(DataPortabilityManager.suggestedCsvFileName()) },
                    testTag = "setting_export_csv"
                )
                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Backup & Restore JSON Block
                val lastBackupLabel = remember(settings.lastBackupTimestampMillis) {
                    DailyReminderScheduler.formatLastBackupLabel(settings.lastBackupTimestampMillis)
                }
                val isBackupOverdue = remember(settings.lastBackupTimestampMillis) {
                    DailyReminderScheduler.isBackupOverdue(settings.lastBackupTimestampMillis)
                }
                val backupStatusDotColor = when {
                    isBackupOverdue -> amberAccent
                    settings.lastBackupTimestampMillis > 0L -> incomeHighlight
                    else -> slateAccent
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingsIconBadge(icon = Icons.Default.Backup, tint = skyAccent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Backup & Restore (JSON)",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Save full offline backup or restore on a new phone",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Last Backed Up Status Strip
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = innerBg.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (isBackupOverdue) amberAccent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("last_backup_status_strip")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(backupStatusDotColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = lastBackupLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isBackupOverdue) amberAccent else Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isBackupOverdue) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = amberAccent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "Backup due",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = amberAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FrostedGlassButton(
                            onClick = { backupJsonLauncher.launch(DataPortabilityManager.suggestedJsonFileName()) },
                            accentColor = actionBlue,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("backup_json_btn")
                        ) {
                            Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup JSON", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        FrostedGlassButton(
                            onClick = { restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            accentColor = Color(0xFF334155),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("restore_json_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = skyAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore JSON", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Scheduled Monthly Auto-Backup Reminder Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Default.Schedule,
                        tint = if (settings.monthlyBackupReminderEnabled) incomeHighlight else amberAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Monthly Backup Reminder",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = when {
                                settings.monthlyBackupReminderEnabled && isBackupOverdue ->
                                    "Overdue — tap Backup JSON above to stay safe"
                                settings.monthlyBackupReminderEnabled ->
                                    "Monthly nudge active to export a fresh JSON backup"
                                else ->
                                    "Get a gentle monthly nudge to export a JSON backup"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                settings.monthlyBackupReminderEnabled && isBackupOverdue -> amberAccent
                                settings.monthlyBackupReminderEnabled -> skyAccent
                                else -> mutedText
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosSpringSwitch(
                        checked = settings.monthlyBackupReminderEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                onSetMonthlyBackupReminder(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                backupReminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetMonthlyBackupReminder(true)
                                Toast.makeText(
                                    context,
                                    "Monthly backup reminder enabled",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.testTag("monthly_backup_reminder_switch")
                    )
                }
            }
        }

        // ============================================================
        // SECTION 4: PRIVACY & SECURITY
        // ============================================================
        item(key = "label_privacy", contentType = "section_label") { SettingsSectionLabel("PRIVACY & SECURITY") }
        item(key = "card_privacy", contentType = "group_card") {
            SettingsGroupCard(
                cardBg = cardBg,
                borderColor = if (lockConfig.isLockEnabled) skyAccent.copy(alpha = 0.28f) else subtleBorder,
                modifier = Modifier.testTag("app_security_card")
            ) {
                // Fingerprint / Device PIN Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(
                        icon = Icons.Default.Fingerprint,
                        tint = if (lockConfig.isDeviceAuthAvailable) skyAccent else mutedText
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Fingerprint / Device PIN",
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (lockConfig.isDeviceAuthAvailable) Color.White else mutedText
                        )
                        Text(
                            text = when {
                                lockConfig.isBiometricEnabled -> "Protected with system biometric or screen lock"
                                lockConfig.isDeviceAuthAvailable -> "Require fingerprint or device PIN on launch"
                                else -> "Set up a fingerprint or screen lock in phone Settings"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lockConfig.isBiometricEnabled) skyAccent else mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosSpringSwitch(
                        checked = lockConfig.isBiometricEnabled,
                        enabled = lockConfig.isDeviceAuthAvailable,
                        onCheckedChange = { onToggleBiometric(it) },
                        modifier = Modifier.testTag("biometric_lock_switch")
                    )
                }

                if (lockConfig.isLockEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp)
                    ) {
                        FrostedGlassButton(
                            onClick = onLockNow,
                            accentColor = actionBlue,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("lock_now_btn")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock Now", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Auto-Lock Timing Segmented Chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Auto-Lock Timing",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Re-lock Paisa after leaving the app",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val autoLockItems = remember {
                        PaisaPreferencesManager.AUTO_LOCK_OPTIONS.map { (seconds, label) ->
                            LiquidGlassSegmentItem(
                                label = label,
                                tintColor = Color(0xFF38BDF8),
                                testTag = "autolock_opt_$seconds"
                            )
                        }
                    }
                    val selectedAutoLockIdx = remember(settings.autoLockDelaySeconds) {
                        PaisaPreferencesManager.AUTO_LOCK_OPTIONS
                            .indexOfFirst { it.first == settings.autoLockDelaySeconds }
                            .coerceAtLeast(0)
                    }
                    LiquidGlassSegmentedControl(
                        items = autoLockItems,
                        selectedIndex = selectedAutoLockIdx,
                        onSelect = { idx ->
                            val seconds = PaisaPreferencesManager.AUTO_LOCK_OPTIONS[idx].first
                            onSetAutoLockDelay(seconds)
                        },
                        height = 40.dp,
                        cornerRadius = 13.dp
                    )
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Hide Balances Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 62.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.VisibilityOff, tint = amberAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hide Balances",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Mask amounts on Dashboard, Accounts & Widget",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IosSpringSwitch(
                        checked = settings.hideBalances,
                        onCheckedChange = onSetHideBalances,
                        modifier = Modifier.testTag("hide_balances_switch")
                    )
                }
            }
        }

        // ============================================================
        // SECTION 5: DATA MANAGEMENT & STORAGE
        // ============================================================
        item(key = "label_data", contentType = "section_label") { SettingsSectionLabel("DATA MANAGEMENT") }
        item(key = "card_data", contentType = "group_card") {
            SettingsGroupCard(
                cardBg = cardBg,
                borderColor = subtleBorder,
                modifier = Modifier.testTag("data_management_card")
            ) {
                val deletedCount = uiState.deletedTransactions.size
                SettingsActionRow(
                    icon = Icons.Default.History,
                    iconTint = amberAccent,
                    title = "History",
                    subtitle = if (deletedCount == 0) {
                        "Deleted entries appear here for easy recovery"
                    } else {
                        "$deletedCount deleted ${if (deletedCount == 1) "entry" else "entries"} • Tap to review or restore"
                    },
                    onClick = { showHistoryDialog = true },
                    testTag = "setting_deleted_history"
                )

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                // Auto-Clean History Retention Segmented Control
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Auto-Clean History",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = if (settings.historyRetentionDays <= 0) {
                            "Keep deleted entries forever until manually erased"
                        } else {
                            "Automatically remove deleted items older than ${settings.historyRetentionDays} days"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val retentionItems = remember {
                        PaisaPreferencesManager.HISTORY_RETENTION_OPTIONS.map { (days, label) ->
                            LiquidGlassSegmentItem(
                                label = label,
                                tintColor = Color(0xFFF59E0B),
                                testTag = "history_retention_$days"
                            )
                        }
                    }
                    val selectedRetentionIdx = remember(settings.historyRetentionDays) {
                        PaisaPreferencesManager.HISTORY_RETENTION_OPTIONS
                            .indexOfFirst { it.first == settings.historyRetentionDays }
                            .coerceAtLeast(0)
                    }
                    LiquidGlassSegmentedControl(
                        items = retentionItems,
                        selectedIndex = selectedRetentionIdx,
                        onSelect = { idx ->
                            val days = PaisaPreferencesManager.HISTORY_RETENTION_OPTIONS[idx].first
                            onSetHistoryRetentionDays(days)
                        },
                        height = 40.dp,
                        cornerRadius = 13.dp
                    )
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(icon = Icons.Default.Lock, tint = incomeHighlight)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% Offline & Private",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "All records stay strictly on your device with zero tracking.",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                }

                HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Reset All Data",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Permanently erase all entries, recurring schedules & custom accounts.",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    FrostedGlassButton(
                        onClick = { showClearConfirmDialog = true },
                        accentColor = dangerAccent,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("manage_clear_data_btn")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset All Data", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // ---- Modal Dialogs ----

    if (showDefaultAccountDialog) {
        DefaultAccountDialog(
            accounts = accountsRaw,
            selectedAccountId = uiState.defaultAccountId,
            onSelect = { accId ->
                onSetDefaultAccount(accId)
                val name = accountsRaw.firstOrNull { it.id == accId }?.name ?: "Account"
                Toast.makeText(context, "$name set as default account", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showDefaultAccountDialog = false }
        )
    }

    if (showCategoriesDialog) {
        ManageCategoriesDialog(
            settings = settings,
            onAddCategory = onAddCategory,
            onRenameCategory = onRenameCategory,
            onToggleHidden = onToggleCategoryHidden,
            onDeleteCustom = onDeleteCustomCategory,
            onDismiss = { showCategoriesDialog = false }
        )
    }

    if (showPdfDefaultsDialog) {
        PdfDefaultsDialog(
            settings = settings,
            onSave = { holder, currency, dateFmt ->
                onSetPdfDefaults(holder, currency, dateFmt)
                Toast.makeText(context, "PDF statement defaults saved", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPdfDefaultsDialog = false }
        )
    }

    if (showReminderTimeDialog) {
        ReminderTimeDialog(
            initialHour = settings.dailyReminderHour,
            initialMinute = settings.dailyReminderMinute,
            onSave = { h, m ->
                onSetDailyReminder(true, h, m)
                Toast.makeText(
                    context,
                    "Reminder updated to ${DailyReminderScheduler.formatReminderTime(h, m)}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showReminderTimeDialog = false }
        )
    }

    if (showRecurringDialog) {
        RecurringEntriesDialog(
            entries = uiState.recurringEntries,
            accounts = accountsRaw,
            defaultAccountId = uiState.defaultAccountId,
            currencySymbol = uiState.currencySymbol,
            expenseCategories = uiState.activeExpenseCategories,
            incomeCategories = uiState.activeIncomeCategories,
            onAddRecurring = { title, amount, type, cat, accId, day, note ->
                onAddRecurringEntry(title, amount, type, cat, accId, day, note)
                Toast.makeText(context, "Recurring entry \"$title\" saved", Toast.LENGTH_SHORT).show()
            },
            onToggleActive = onToggleRecurringActive,
            onLogNow = { entry ->
                onLogRecurringNow(entry)
                Toast.makeText(context, "Logged \"${entry.title}\" to ledger", Toast.LENGTH_SHORT).show()
            },
            onDelete = { entry ->
                onDeleteRecurringEntry(entry)
                Toast.makeText(context, "Removed \"${entry.title}\"", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showRecurringDialog = false }
        )
    }

    if (showHistoryDialog) {
        DeletedHistoryDialog(
            items = uiState.deletedTransactions,
            currencySymbol = uiState.currencySymbol,
            hideBalances = uiState.hideBalances,
            onRestore = { item ->
                onRestoreDeletedTransaction(item)
                val label = item.personName?.takeIf { it.isNotBlank() } ?: item.category
                Toast.makeText(context, "Restored \"$label\" to ledger", Toast.LENGTH_SHORT).show()
            },
            onDeletePermanently = { historyId ->
                onPermanentlyDeleteHistoryItem(historyId)
            },
            onClearAll = {
                onClearDeletedHistory()
                Toast.makeText(context, "Deleted history cleared", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showHistoryDialog = false }
        )
    }

    if (showClearConfirmDialog) {
        Dialog(
            onDismissRequest = { showClearConfirmDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cardBg,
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
                                .background(dangerAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = dangerHighlight, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Reset All Data?",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showClearConfirmDialog = false }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = mutedText, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = subtleBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "This will permanently delete all transactions, person records, recurring entries, and custom accounts, resetting Paisa to a fresh clean slate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FrostedGlassButton(
                            onClick = { showClearConfirmDialog = false },
                            accentColor = slateAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(46.dp)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        FrostedGlassButton(
                            onClick = {
                                onClearAllData()
                                showClearConfirmDialog = false
                            },
                            accentColor = dangerAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(46.dp)
                                .testTag("confirm_clear_data_btn")
                        ) {
                            Text("Clear All", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.9.sp
        ),
        fontWeight = FontWeight.Bold,
        color = Color(0xFF64748B),
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    cardBg: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon = icon, tint = iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = Color(0xFF64748B),
            modifier = Modifier.size(20.dp)
        )
    }
}
