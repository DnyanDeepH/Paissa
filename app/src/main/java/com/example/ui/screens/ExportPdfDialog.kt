package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.TransactionEntity
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import com.example.ui.viewmodel.PaisaUiState
import com.example.ui.viewmodel.PersonWithDebts
import com.example.util.PdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ExportScope {
    ALL_TIME,
    CURRENT_MONTH,
    CUSTOM_RANGE
}

enum class ExportTargetType {
    ALL_RECORDS,
    INDIVIDUAL_PERSON
}

@Composable
fun ExportPdfDialog(
    uiState: PaisaUiState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    // Initialize with person if passed from person card
    var targetType by remember {
        mutableStateOf(
            if (uiState.personForExportPdf != null && uiState.peopleList.any { it.personName == uiState.personForExportPdf }) {
                ExportTargetType.INDIVIDUAL_PERSON
            } else {
                ExportTargetType.ALL_RECORDS
            }
        )
    }

    var selectedPersonName by remember {
        mutableStateOf(
            uiState.personForExportPdf
                ?: uiState.peopleList.firstOrNull()?.personName
                ?: ""
        )
    }

    var selectedScope by remember { mutableStateOf(ExportScope.CURRENT_MONTH) }
    var includeDebts by remember { mutableStateOf(true) }
    var includeTransactions by remember { mutableStateOf(true) }
    var savedResult by remember { mutableStateOf<PdfExporter.FileExportResult?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Custom Date Range State (defaults to current month bounds)
    val initialStartCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val initialEndCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
    }

    var customStartDate by remember { mutableStateOf(initialStartCal.timeInMillis) }
    var customEndDate by remember { mutableStateOf(initialEndCal.timeInMillis) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    val displayDateFormat = remember(uiState.pdfDateFormat) {
        try {
            SimpleDateFormat(uiState.pdfDateFormat.ifBlank { "dd MMM yyyy" }, Locale.getDefault())
        } catch (_: Exception) {
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        }
    }

    // Short month label (e.g., "Nov 2026") so date chips never wrap mid-word
    val shortMonthChipLabel = remember(uiState.selectedDateMillis, uiState.selectedMonthDisplayName) {
        val shortFmt = SimpleDateFormat("MMM yyyy", Locale.getDefault())
        shortFmt.format(Date(uiState.selectedDateMillis))
    }

    // Selected person entity
    val activePerson: PersonWithDebts? = remember(selectedPersonName, uiState.peopleList) {
        uiState.peopleList.firstOrNull { it.personName.equals(selectedPersonName, ignoreCase = true) }
    }

    // Compute transactions based on scope and custom dates
    val targetTransactions: List<TransactionEntity> = remember(
        selectedScope,
        customStartDate,
        customEndDate,
        uiState.allTransactions,
        uiState.currentMonthTransactions
    ) {
        when (selectedScope) {
            ExportScope.ALL_TIME -> uiState.allTransactions.sortedByDescending { it.timestamp }
            ExportScope.CURRENT_MONTH -> uiState.currentMonthTransactions.sortedByDescending { it.timestamp }
            ExportScope.CUSTOM_RANGE -> uiState.allTransactions.filter {
                it.timestamp in customStartDate..customEndDate
            }.sortedByDescending { it.timestamp }
        }
    }

    // Filtered transactions for active individual person
    val activePersonTransactions: List<TransactionEntity> = remember(activePerson, targetTransactions) {
        if (activePerson == null) emptyList()
        else targetTransactions.filter {
            it.personName?.equals(activePerson.personName, ignoreCase = true) == true
        }
    }

    val dateRangeText = remember(selectedScope, targetTransactions, customStartDate, customEndDate, uiState.selectedMonthDisplayName) {
        when (selectedScope) {
            ExportScope.ALL_TIME -> {
                val minDate = targetTransactions.minOfOrNull { it.timestamp }
                val maxDate = targetTransactions.maxOfOrNull { it.timestamp }
                if (minDate != null && maxDate != null) {
                    "${displayDateFormat.format(Date(minDate))} — ${displayDateFormat.format(Date(maxDate))}"
                } else {
                    "All Available Dates (Up to ${displayDateFormat.format(Date())})"
                }
            }
            ExportScope.CURRENT_MONTH -> {
                "${uiState.selectedMonthDisplayName.ifBlank { "This Month" }} (Up to ${displayDateFormat.format(Date())})"
            }
            ExportScope.CUSTOM_RANGE -> {
                "${displayDateFormat.format(Date(customStartDate))} — ${displayDateFormat.format(Date(customEndDate))}"
            }
        }
    }

    val reportPeriodTitle = remember(selectedScope, targetType, selectedPersonName, uiState.selectedMonthDisplayName) {
        val baseScopeName = when (selectedScope) {
            ExportScope.ALL_TIME -> "All Time"
            ExportScope.CURRENT_MONTH -> uiState.selectedMonthDisplayName.ifBlank { "Monthly" }
            ExportScope.CUSTOM_RANGE -> "Custom Range"
        }
        if (targetType == ExportTargetType.INDIVIDUAL_PERSON && selectedPersonName.isNotBlank()) {
            "$selectedPersonName $baseScopeName Statement"
        } else {
            "$baseScopeName Financial Statement"
        }
    }

    // Dark-mode Floating Calendar pickers for Custom Start & End Dates
    if (pickingStartDate) {
        FloatingCalendarDialog(
            initialTimeMillis = customStartDate,
            isSpecificDaySelected = true,
            showFullMonthOption = false,
            onDismiss = { pickingStartDate = false },
            onDateSelected = { year, monthZeroBased, dayOfMonth, _ ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthZeroBased)
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                customStartDate = newCal.timeInMillis
                if (customStartDate > customEndDate) {
                    customEndDate = Calendar.getInstance().apply {
                        timeInMillis = customStartDate
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis
                }
                pickingStartDate = false
            }
        )
    }

    if (pickingEndDate) {
        FloatingCalendarDialog(
            initialTimeMillis = customEndDate,
            isSpecificDaySelected = true,
            showFullMonthOption = false,
            onDismiss = { pickingEndDate = false },
            onDateSelected = { year, monthZeroBased, dayOfMonth, _ ->
                val newCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthZeroBased)
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                customEndDate = newCal.timeInMillis
                if (customEndDate < customStartDate) {
                    customStartDate = Calendar.getInstance().apply {
                        timeInMillis = customEndDate
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                }
                pickingEndDate = false
            }
        )
    }

    // Midnight Slate Dark Mode Accent Palette
    val dialogBg = Color(0xFF131923)
    val cardBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.12f)
    val personAccent = Color(0xFFFF6D00)
    val personHighlight = Color(0xFFFFAB40)
    val successAccent = Color(0xFF00C853)
    val successHighlight = Color(0xFF69F0AE)
    val slateAccent = Color(0xFF64748B)
    val isPersonMode = targetType == ExportTargetType.INDIVIDUAL_PERSON

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Header Row with Icon, Title, Subtitle, and Close (X) Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    savedResult != null -> successAccent.copy(alpha = 0.18f)
                                    isPersonMode -> personAccent.copy(alpha = 0.18f)
                                    else -> MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                savedResult != null -> Icons.Default.CheckCircle
                                isPersonMode -> Icons.Default.Person
                                else -> Icons.Default.PictureAsPdf
                            },
                            contentDescription = "Export PDF",
                            tint = when {
                                savedResult != null -> successHighlight
                                isPersonMode -> personHighlight
                                else -> Color.White
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                savedResult != null -> "Saved to Device"
                                isPersonMode -> "Person Statement"
                                else -> "Export PDF Statement"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                savedResult != null -> "Ready in Downloads / Paisa"
                                isPersonMode -> "Individual debt & ledger history"
                                else -> "Offline financial summary & records"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag(if (savedResult != null) "done_saved_pdf_button" else "cancel_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = subtleBorder)
                Spacer(modifier = Modifier.height(14.dp))

                if (savedResult != null) {
                    val res = savedResult!!
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFFF3D57).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PictureAsPdf,
                                            contentDescription = null,
                                            tint = Color(0xFFFF8A80),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = res.fileName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Downloads / Paisa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = successAccent.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = successHighlight,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Saved permanently to device storage",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = successHighlight,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Open the statement with your PDF viewer, share it directly, or access it anytime in Files → Downloads → Paisa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FrostedGlassButton(
                                onClick = { PdfExporter.sharePdf(context, res) },
                                accentColor = slateAccent,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("share_saved_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", maxLines = 1)
                            }

                            FrostedGlassButton(
                                onClick = { PdfExporter.viewPdf(context, res) },
                                accentColor = successAccent,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("open_saved_pdf_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open PDF", maxLines = 1)
                            }
                        }
                    }
                } else {
                    // Scrollable Main Configuration Content
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Section 1: Export Type (Single-line segmented pills)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Export Type",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExportOptionPill(
                                    label = "All Records",
                                    selected = !isPersonMode,
                                    selectedBg = Color(0xFF334155),
                                    selectedBorder = Color(0xFF94A3B8),
                                    leadingIcon = if (!isPersonMode) Icons.Default.Check else null,
                                    onClick = { targetType = ExportTargetType.ALL_RECORDS },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_type_all_records")
                                )

                                ExportOptionPill(
                                    label = "By Person",
                                    selected = isPersonMode,
                                    selectedBg = personAccent.copy(alpha = 0.28f),
                                    selectedBorder = personHighlight,
                                    leadingIcon = Icons.Default.Person,
                                    onClick = {
                                        targetType = ExportTargetType.INDIVIDUAL_PERSON
                                        if (selectedPersonName.isBlank() && uiState.peopleList.isNotEmpty()) {
                                            selectedPersonName = uiState.peopleList.first().personName
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_type_individual_person")
                                )
                            }
                        }

                        // Individual Person Selector + Dark-Mode Summary Card
                        if (isPersonMode) {
                            if (uiState.peopleList.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFF3D57).copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color(0xFFFF8A80).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No persons recorded yet. Add a person in the People tab first.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFFFCDD2),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Select Person",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.peopleList.forEach { p ->
                                            val isSelected = p.personName.equals(selectedPersonName, ignoreCase = true)
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isSelected) personAccent.copy(alpha = 0.28f) else cardBg,
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.3.dp else 1.dp,
                                                    color = if (isSelected) personHighlight else subtleBorder
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { selectedPersonName = p.personName }
                                                    .testTag("select_person_${p.personName.replace(" ", "_")}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        text = "${p.personName} (${uiState.currencySymbol}${currencyFormatter.format(p.totalPending)})",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Dark-Mode Selected Person Summary Card
                                    activePerson?.let { person ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFF1F1A17),
                                            border = BorderStroke(1.dp, personAccent.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = person.personName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = personHighlight,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (person.isFullySettled) {
                                                            successAccent.copy(alpha = 0.18f)
                                                        } else {
                                                            personAccent.copy(alpha = 0.22f)
                                                        }
                                                    ) {
                                                        Text(
                                                            text = if (person.isFullySettled) "All Settled" else "Pending Due",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (person.isFullySettled) successHighlight else personHighlight,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "Total Given: ${uiState.currencySymbol}${currencyFormatter.format(person.totalLent)}  •  Pending: ${uiState.currencySymbol}${currencyFormatter.format(person.totalPending)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFF1F5F9)
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${person.transactions.size} ledger entries in Paisa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 2: Date Selection (3 Clean Single-Line Pills - Zero Mid-Word Wrap)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Date Selection",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ExportOptionPill(
                                    label = "All Time",
                                    selected = selectedScope == ExportScope.ALL_TIME,
                                    selectedBg = Color(0xFF334155),
                                    selectedBorder = Color(0xFF94A3B8),
                                    leadingIcon = null,
                                    onClick = { selectedScope = ExportScope.ALL_TIME },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_scope_all_time")
                                )

                                ExportOptionPill(
                                    label = shortMonthChipLabel,
                                    selected = selectedScope == ExportScope.CURRENT_MONTH,
                                    selectedBg = Color(0xFF334155),
                                    selectedBorder = Color(0xFF94A3B8),
                                    leadingIcon = null,
                                    onClick = { selectedScope = ExportScope.CURRENT_MONTH },
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .testTag("export_scope_current_month")
                                )

                                ExportOptionPill(
                                    label = "Custom",
                                    selected = selectedScope == ExportScope.CUSTOM_RANGE,
                                    selectedBg = Color(0xFF334155),
                                    selectedBorder = Color(0xFF94A3B8),
                                    leadingIcon = null,
                                    onClick = { selectedScope = ExportScope.CUSTOM_RANGE },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("export_scope_custom_range")
                                )
                            }
                        }

                        // Custom Date Range Pickers
                        if (selectedScope == ExportScope.CUSTOM_RANGE) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.EditCalendar,
                                            contentDescription = null,
                                            tint = Color(0xFFCBD5E1),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Select Custom Date Range",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = dialogBg,
                                            border = BorderStroke(1.dp, subtleBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { pickingStartDate = true }
                                                .testTag("custom_date_start_picker")
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "FROM DATE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = displayDateFormat.format(Date(customStartDate)),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = dialogBg,
                                            border = BorderStroke(1.dp, subtleBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { pickingEndDate = true }
                                                .testTag("custom_date_end_picker")
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "TO DATE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = displayDateFormat.format(Date(customEndDate)),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Report Content Sections (All Records mode)
                        if (!isPersonMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Report Sections",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFCBD5E1)
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, subtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { includeDebts = !includeDebts }
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                        ) {
                                            Checkbox(
                                                checked = includeDebts,
                                                onCheckedChange = { includeDebts = it },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = Color(0xFF475569),
                                                    checkmarkColor = Color.White,
                                                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                modifier = Modifier.testTag("checkbox_include_debts")
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column {
                                                Text(
                                                    text = "Person-Wise Debt Summaries",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${uiState.peopleList.size} persons • Pending: ${uiState.currencySymbol}${currencyFormatter.format(uiState.totalLentPending)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.06f),
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { includeTransactions = !includeTransactions }
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                        ) {
                                            Checkbox(
                                                checked = includeTransactions,
                                                onCheckedChange = { includeTransactions = it },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = Color(0xFF475569),
                                                    checkmarkColor = Color.White,
                                                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                modifier = Modifier.testTag("checkbox_include_transactions")
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column {
                                                Text(
                                                    text = "Transaction History with Dates",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "${targetTransactions.size} records matching selected dates",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Period & Storage Summary Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, subtleBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        tint = Color(0xFFCBD5E1),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = dateRangeText,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isPersonMode) {
                                                "${activePerson?.personName ?: "Person"} statement • ${activePersonTransactions.size} entries"
                                            } else {
                                                "Full statement • ${targetTransactions.size} transactions"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Saves offline to Downloads / Paisa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottom Action Buttons (Share & Save PDF side-by-side with Frosted Glass)
                    val isActionEnabled = !isExporting && if (isPersonMode) {
                        activePerson != null
                    } else {
                        includeDebts || includeTransactions
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FrostedGlassButton(
                            onClick = {
                                if (isExporting) return@FrostedGlassButton
                                isExporting = true
                                val accountsSnapshot = uiState.accounts.map { it.account }
                                coroutineScope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            if (isPersonMode && activePerson != null) {
                                                PdfExporter.exportPersonReport(
                                                    context = context,
                                                    person = activePerson,
                                                    accounts = accountsSnapshot,
                                                    dateRangeSubtitle = dateRangeText,
                                                    currencySymbol = uiState.currencySymbol,
                                                    filteredTransactions = activePersonTransactions,
                                                    action = PdfExporter.ExportAction.SHARE,
                                                    dateFormatPattern = uiState.pdfDateFormat
                                                )
                                            } else {
                                                PdfExporter.exportReport(
                                                    context = context,
                                                    reportPeriodTitle = reportPeriodTitle,
                                                    dateRangeSubtitle = dateRangeText,
                                                    transactions = targetTransactions,
                                                    peopleList = uiState.peopleList,
                                                    accounts = accountsSnapshot,
                                                    totalNetWorth = uiState.totalNetWorth,
                                                    currencySymbol = uiState.currencySymbol,
                                                    includeDebts = includeDebts,
                                                    includeTransactions = includeTransactions,
                                                    action = PdfExporter.ExportAction.SHARE,
                                                    accountHolderName = uiState.pdfAccountHolderName,
                                                    dateFormatPattern = uiState.pdfDateFormat
                                                )
                                            }
                                        }
                                        onDismiss()
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = isActionEnabled,
                            accentColor = slateAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("share_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isExporting) "Working..." else "Share", maxLines = 1)
                        }

                        FrostedGlassButton(
                            onClick = {
                                if (isExporting) return@FrostedGlassButton
                                isExporting = true
                                val accountsSnapshot = uiState.accounts.map { it.account }
                                coroutineScope.launch {
                                    try {
                                        val result = withContext(Dispatchers.IO) {
                                            if (isPersonMode && activePerson != null) {
                                                PdfExporter.exportPersonReport(
                                                    context = context,
                                                    person = activePerson,
                                                    accounts = accountsSnapshot,
                                                    dateRangeSubtitle = dateRangeText,
                                                    currencySymbol = uiState.currencySymbol,
                                                    filteredTransactions = activePersonTransactions,
                                                    action = PdfExporter.ExportAction.SAVE_TO_DEVICE,
                                                    dateFormatPattern = uiState.pdfDateFormat
                                                )
                                            } else {
                                                PdfExporter.exportReport(
                                                    context = context,
                                                    reportPeriodTitle = reportPeriodTitle,
                                                    dateRangeSubtitle = dateRangeText,
                                                    transactions = targetTransactions,
                                                    peopleList = uiState.peopleList,
                                                    accounts = accountsSnapshot,
                                                    totalNetWorth = uiState.totalNetWorth,
                                                    currencySymbol = uiState.currencySymbol,
                                                    includeDebts = includeDebts,
                                                    includeTransactions = includeTransactions,
                                                    action = PdfExporter.ExportAction.SAVE_TO_DEVICE,
                                                    accountHolderName = uiState.pdfAccountHolderName,
                                                    dateFormatPattern = uiState.pdfDateFormat
                                                )
                                            }
                                        }
                                        if (result != null) {
                                            savedResult = result
                                        }
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = isActionEnabled,
                            accentColor = if (isPersonMode) personAccent else Color(0xFF0284C7),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(46.dp)
                                .testTag("confirm_export_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isExporting) "Saving..." else "Save PDF", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportOptionPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedBorder: Color,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedBg else Color(0xFF1B2432),
        border = BorderStroke(
            width = if (selected) 1.3.dp else 1.dp,
            color = if (selected) selectedBorder else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) Color.White else Color(0xFF94A3B8),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color(0xFFCBD5E1),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
