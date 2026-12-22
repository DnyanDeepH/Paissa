package com.example.ui.screens

import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import com.example.reminder.DailyReminderScheduler
import com.example.settings.ManagedCategoryRow
import com.example.settings.PaisaPreferencesManager
import com.example.settings.PaisaSettings
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassCircleIconButton
import com.example.ui.components.paisaLiquidGlassCardSurface
import java.util.Locale

private val DialogCardBg = Color(0xFF131923)
private val DialogInnerBg = Color(0xFF1B2432)
private val DialogBorder = Color.White.copy(alpha = 0.12f)
private val DialogMuted = Color(0xFF94A3B8)
private val DialogSky = Color(0xFF38BDF8)
private val DialogBlue = Color(0xFF0284C7)
private val DialogExpense = Color(0xFFFF3D57)
private val DialogIncome = Color(0xFF00C853)

private val DialogDivider = Color.White.copy(alpha = 0.08f)

/**
 * Intercepts Back inside a floating card Dialog window so an open keyboard closes first
 * before running [onBack] (e.g. stepping back inside the card or dismissing it).
 */
@Composable
internal fun DialogKeyboardFirstBackHandler(
    onBack: () -> Unit
) {
    val dialogView = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(dialogView) {
        val backDispatcher = dialogView.findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val rootInsets = ViewCompat.getRootWindowInsets(dialogView)
                val isKeyboardOpen = rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true ||
                    (rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0) > 0
                if (isKeyboardOpen) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                } else {
                    currentOnBack()
                }
            }
        }
        backDispatcher?.addCallback(callback)
        onDispose {
            callback.remove()
        }
    }
}

@Composable
internal fun SettingsDialogHeader(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    closeButtonTestTag: String? = null
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = DialogMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        LiquidGlassCircleIconButton(
            onClick = onDismiss,
            contentDescription = "Close",
            modifier = if (closeButtonTestTag != null) Modifier.testTag(closeButtonTestTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DefaultAccountDialog(
    accounts: List<AccountEntity>,
    selectedAccountId: Long?,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogKeyboardFirstBackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("default_account_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                SettingsDialogHeader(
                    title = "Default Account",
                    subtitle = "Pre-selected for new entries & widget",
                    onDismiss = onDismiss
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = DialogDivider)
                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { acc ->
                        val isSelected = selectedAccountId == acc.id
                        val accType = AccountType.fromString(acc.type)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) DialogBlue.copy(alpha = 0.20f) else DialogInnerBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) DialogSky else DialogBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelect(acc.id)
                                    onDismiss()
                                }
                                .testTag("default_acc_option_${acc.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(acc.colorHex))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = accType.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DialogMuted
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(DialogBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManageCategoriesDialog(
    settings: PaisaSettings,
    onAddCategory: (name: String, type: TransactionType) -> Boolean,
    onRenameCategory: (originalKey: String, newName: String, isCustom: Boolean, type: TransactionType) -> Unit,
    onToggleHidden: (key: String, type: TransactionType) -> Unit,
    onDeleteCustom: (name: String, type: TransactionType) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var newCategoryName by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }
    var renamingRow by remember { mutableStateOf<ManagedCategoryRow?>(null) }
    var renameText by remember { mutableStateOf("") }

    val managedRows = remember(settings, selectedType) {
        settings.getAllManagedCategories(selectedType)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogKeyboardFirstBackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("manage_categories_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                SettingsDialogHeader(
                    title = "Manage Categories",
                    subtitle = "Add, rename, or hide categories",
                    onDismiss = onDismiss
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = DialogDivider)
                Spacer(modifier = Modifier.height(14.dp))

                // Expense / Income Segmented Switch
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DialogInnerBg,
                    border = BorderStroke(1.dp, DialogBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            TransactionType.EXPENSE to "Expense",
                            TransactionType.INCOME to "Income"
                        ).forEach { (type, label) ->
                            val active = selectedType == type
                            val accent = if (type == TransactionType.INCOME) DialogIncome else DialogExpense
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (active) accent.copy(alpha = 0.24f) else Color.Transparent,
                                border = if (active) BorderStroke(1.dp, accent.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        selectedType = type
                                        addError = null
                                        renamingRow = null
                                    }
                                    .testTag("cat_tab_${type.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color.White else DialogMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Add Custom Category Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = {
                            if (it.length <= 28) {
                                newCategoryName = it
                                addError = null
                            }
                        },
                        placeholder = { Text("New category name...", color = Color(0xFF64748B), fontSize = 13.sp) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DialogSky,
                            unfocusedBorderColor = DialogBorder,
                            focusedContainerColor = DialogInnerBg,
                            unfocusedContainerColor = DialogInnerBg,
                            cursorColor = DialogSky
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_category_input")
                    )

                    FrostedGlassButton(
                        onClick = {
                            val ok = onAddCategory(newCategoryName, selectedType)
                            if (ok) {
                                newCategoryName = ""
                                addError = null
                            } else {
                                addError = "Category already exists or is empty"
                            }
                        },
                        enabled = newCategoryName.isNotBlank(),
                        accentColor = DialogBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_category_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Category",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (addError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = addError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF8A80)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = DialogBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Category List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(managedRows, key = { "${selectedType.name}_${it.key}" }) { row ->
                        val isRenamingThis = renamingRow?.key == row.key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DialogInnerBg.copy(alpha = if (row.isHidden) 0.55f else 1f),
                            border = BorderStroke(1.dp, if (isRenamingThis) DialogSky else DialogBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isRenamingThis) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedTextField(
                                        value = renameText,
                                        onValueChange = { if (it.length <= 28) renameText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = DialogSky,
                                            unfocusedBorderColor = DialogBorder,
                                            focusedContainerColor = DialogCardBg,
                                            unfocusedContainerColor = DialogCardBg
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (renameText.isNotBlank()) {
                                                onRenameCategory(row.key, renameText, row.isCustom, selectedType)
                                            }
                                            renamingRow = null
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Save name", tint = Color(0xFF69F0AE))
                                    }
                                    IconButton(
                                        onClick = { renamingRow = null },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel rename", tint = DialogMuted)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(row.categoryItem.color.copy(alpha = if (row.isHidden) 0.12f else 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = row.categoryItem.icon,
                                            contentDescription = null,
                                            tint = if (row.isHidden) DialogMuted else row.categoryItem.color,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (row.isHidden) DialogMuted else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (row.isCustom || row.isHidden) {
                                            Text(
                                                text = buildString {
                                                    if (row.isCustom) append("Custom")
                                                    if (row.isCustom && row.isHidden) append(" • ")
                                                    if (row.isHidden) append("Hidden")
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (row.isHidden) Color(0xFFFFAB40) else DialogSky
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            renamingRow = row
                                            renameText = row.displayName
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Rename ${row.displayName}",
                                            tint = DialogMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleHidden(row.key, selectedType) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (row.isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (row.isHidden) "Show ${row.displayName}" else "Hide ${row.displayName}",
                                            tint = if (row.isHidden) Color(0xFFFFAB40) else DialogSky,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }

                                    if (row.isCustom) {
                                        IconButton(
                                            onClick = { onDeleteCustom(row.key, selectedType) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete ${row.displayName}",
                                                tint = Color(0xFFFF8A80),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfDefaultsDialog(
    settings: PaisaSettings,
    onSave: (holderName: String, currencySymbol: String, dateFormat: String) -> Unit,
    onDismiss: () -> Unit
) {
    var holderName by remember { mutableStateOf(settings.pdfAccountHolderName) }
    var selectedCurrency by remember { mutableStateOf(settings.currencySymbol) }
    var selectedDateFormat by remember { mutableStateOf(settings.pdfDateFormat) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogKeyboardFirstBackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("pdf_defaults_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SettingsDialogHeader(
                    title = "PDF Statement Defaults",
                    subtitle = "Pre-fill holder name, currency & dates",
                    onDismiss = onDismiss
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = DialogDivider)
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Account Holder Name",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { if (it.length <= 45) holderName = it },
                    placeholder = { Text("e.g. Deep", color = Color(0xFF64748B)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DialogSky,
                        unfocusedBorderColor = DialogBorder,
                        focusedContainerColor = DialogInnerBg,
                        unfocusedContainerColor = DialogInnerBg,
                        cursorColor = DialogSky
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_holder_name_input")
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Currency Symbol",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaisaPreferencesManager.SUPPORTED_CURRENCIES.forEach { (symbol, _) ->
                        val active = selectedCurrency == symbol
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) DialogBlue.copy(alpha = 0.24f) else DialogInnerBg,
                            border = BorderStroke(1.dp, if (active) DialogSky else DialogBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCurrency = symbol }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = symbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else DialogMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Statement Date Format",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaisaPreferencesManager.SUPPORTED_DATE_FORMATS.forEach { (pattern, sample) ->
                        val active = selectedDateFormat == pattern
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) DialogBlue.copy(alpha = 0.20f) else DialogInnerBg,
                            border = BorderStroke(1.dp, if (active) DialogSky else DialogBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedDateFormat = pattern }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = pattern,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DialogMuted
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = DialogSky,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                FrostedGlassButton(
                    onClick = {
                        onSave(holderName, selectedCurrency, selectedDateFormat)
                        onDismiss()
                    },
                    accentColor = DialogBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_pdf_defaults_btn")
                ) {
                    Text("Save Defaults", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onSave: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }

    val presets = remember {
        listOf(
            Pair(8, 0) to "8:00 AM",
            Pair(20, 0) to "8:00 PM",
            Pair(21, 0) to "9:00 PM",
            Pair(22, 0) to "10:00 PM"
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogKeyboardFirstBackHandler(onBack = onDismiss)

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("reminder_time_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                SettingsDialogHeader(
                    title = "Reminder Time",
                    subtitle = "Choose when Paisa nudges you daily",
                    onDismiss = onDismiss
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = DialogDivider)
                Spacer(modifier = Modifier.height(14.dp))

                // Current Selected Time Display
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DialogInnerBg,
                    border = BorderStroke(1.dp, DialogSky.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = DailyReminderScheduler.formatReminderTime(hour, minute),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimeStepperControl(
                                label = "Hour",
                                valueText = String.format(Locale.US, "%02d", if (hour % 12 == 0) 12 else hour % 12),
                                onDecrement = { hour = (hour + 23) % 24 },
                                onIncrement = { hour = (hour + 1) % 24 }
                            )
                            TimeStepperControl(
                                label = "Min",
                                valueText = String.format(Locale.US, "%02d", minute),
                                onDecrement = { minute = (minute + 55) % 60 },
                                onIncrement = { minute = (minute + 5) % 60 }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { (hm, label) ->
                        val active = hour == hm.first && minute == hm.second
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) DialogBlue.copy(alpha = 0.24f) else DialogInnerBg,
                            border = BorderStroke(1.dp, if (active) DialogSky else DialogBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    hour = hm.first
                                    minute = hm.second
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else DialogMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                FrostedGlassButton(
                    onClick = {
                        onSave(hour, minute)
                        onDismiss()
                    },
                    accentColor = DialogBlue,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("save_reminder_time_btn")
                ) {
                    Text("Set Reminder Time", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TimeStepperControl(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DialogMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = DialogCardBg,
                border = BorderStroke(1.dp, DialogBorder),
                modifier = Modifier.size(32.dp)
            ) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Surface(
                shape = CircleShape,
                color = DialogCardBg,
                border = BorderStroke(1.dp, DialogBorder),
                modifier = Modifier.size(32.dp)
            ) {
                IconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
