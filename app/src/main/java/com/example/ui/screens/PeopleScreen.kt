package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.FrostedGlassIconButton
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LiquidGlassSegmentItem
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.PrivacyRevealText
import com.example.ui.components.SwipeableTransactionContainer
import com.example.ui.components.rememberAnimatedDouble
import com.example.ui.viewmodel.PaisaUiState
import com.example.ui.viewmodel.PersonWithDebts
import com.example.util.FormatCache
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val PeopleItemFadeInSpec = tween<Float>(durationMillis = 220)
private val PeopleItemFadeOutSpec = tween<Float>(durationMillis = 180)
private val PeopleItemPlacementSpec = spring<IntOffset>(dampingRatio = 0.78f, stiffness = 380f)
private val PersonCardShape = RoundedCornerShape(18.dp)
private val PersonAvatarShape = RoundedCornerShape(13.dp)
private val PersonBadgeShape = RoundedCornerShape(6.dp)
private val PersonRecordCardShape = RoundedCornerShape(16.dp)
private val PersonRecordIconShape = RoundedCornerShape(11.dp)
private val PersonCardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
private val PersonDividerColor = Color.White.copy(alpha = 0.06f)
private val PersonSummaryTextColor = Color(0xFFCBD5E1)

private enum class PeopleFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    SETTLED("Settled")
}

@Composable
fun PeopleScreen(
    uiState: PaisaUiState,
    onAddPersonClick: () -> Unit,
    onSelectPerson: (String) -> Unit,
    onClosePersonRecord: () -> Unit,
    onAddMoneyToPerson: (personName: String, isYouGot: Boolean) -> Unit,
    onSettleAllForPerson: (String) -> Unit,
    onDeletePerson: (String) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onExportPersonPdf: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    val avatarColors = remember {
        listOf(
            Color(0xFF34D399),
            Color(0xFF38BDF8),
            Color(0xFFC084FC),
            Color(0xFFFF8A3D),
            Color(0xFFF472B6),
            Color(0xFF4ADE80)
        )
    }

    // Midnight Slate Palette Tokens
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val gaveAccent = Color(0xFFFF6D00)
    val gaveHighlight = Color(0xFFFFAB40)
    val gotAccent = Color(0xFF00C853)
    val gotHighlight = Color(0xFF69F0AE)
    val skyAccent = Color(0xFF38BDF8)
    val dangerAccent = Color(0xFFFF3D57)
    val dangerHighlight = Color(0xFFFF8A80)
    val slateAccent = Color(0xFF64748B)

    var personPendingDelete by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf(PeopleFilter.ALL) }

    val selectedPersonName = uiState.selectedPersonForRecord
    val selectedPerson = remember(selectedPersonName, uiState.peopleList) {
        if (selectedPersonName == null) null
        else uiState.peopleList.firstOrNull {
            it.personName.equals(selectedPersonName, ignoreCase = true)
        }
    }

    LaunchedEffect(selectedPersonName, selectedPerson) {
        if (selectedPersonName != null && selectedPerson == null) {
            onClosePersonRecord()
        }
    }

    // Midnight Slate Delete Person Confirmation Dialog
    if (personPendingDelete != null) {
        val targetName = personPendingDelete!!
        Dialog(
            onDismissRequest = { personPendingDelete = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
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
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = dangerHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Delete $targetName?",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { personPendingDelete = null },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = subtleBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "This will permanently remove $targetName and all linked transaction records. This action cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FrostedGlassButton(
                            onClick = { personPendingDelete = null },
                            accentColor = slateAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.9f)
                                .height(46.dp)
                                .testTag("cancel_delete_person_btn")
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        FrostedGlassButton(
                            onClick = {
                                onDeletePerson(targetName)
                                personPendingDelete = null
                            },
                            accentColor = dangerAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(46.dp)
                                .testTag("confirm_delete_person_btn")
                        ) {
                            Text("Delete Person", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    val accountEntities = remember(uiState.accounts) {
        uiState.accounts.map { it.account }
    }

    // Real ledger aggregates computed strictly from uiState.peopleList
    val totalYouWillGet = remember(uiState.peopleList) {
        uiState.peopleList
            .filter { !it.isFullySettled && it.netBalance > 0.0 }
            .sumOf { it.totalPending }
    }
    val totalYouWillGive = remember(uiState.peopleList) {
        uiState.peopleList
            .filter { !it.isFullySettled && it.netBalance < 0.0 }
            .sumOf { it.totalPending }
    }
    val totalGaveAll = remember(uiState.peopleList) {
        uiState.peopleList.sumOf { it.totalLent }
    }
    val totalGotAll = remember(uiState.peopleList) {
        uiState.peopleList.sumOf { it.totalGot }
    }

    val filteredPeople = remember(uiState.peopleList, activeFilter) {
        when (activeFilter) {
            PeopleFilter.ALL -> uiState.peopleList
            PeopleFilter.PENDING -> uiState.peopleList.filter { !it.isFullySettled }
            PeopleFilter.SETTLED -> uiState.peopleList.filter { it.isFullySettled }
        }
    }

    val topBarInset = LocalTopBarInsetPadding.current

    AnimatedContent(
        targetState = selectedPerson,
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() }) togetherWith
                    (fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -(it * 0.08f).toInt() })
            } else if (targetState == null && initialState != null) {
                (fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -(it * 0.08f).toInt() }) togetherWith
                    (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                        slideOutHorizontally(tween(230, easing = FastOutSlowInEasing)) { (it * 0.18f).toInt() })
            } else {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            }
        },
        contentKey = { it?.personName ?: "__people_list__" },
        label = "people_detail_slide",
        modifier = modifier.fillMaxSize()
    ) { detailPerson ->
        if (detailPerson != null) {
            PersonRecordDetailPage(
                person = detailPerson,
                accounts = accountEntities,
                currencySymbol = uiState.currencySymbol,
                hideBalances = uiState.hideBalances,
                currencyFormatter = currencyFormatter,
                avatarColors = avatarColors,
                onBack = onClosePersonRecord,
                onYouGaveClick = { onAddMoneyToPerson(detailPerson.personName, false) },
                onYouGotClick = { onAddMoneyToPerson(detailPerson.personName, true) },
                onSettleAll = { onSettleAllForPerson(detailPerson.personName) },
                onExportPdf = { onExportPersonPdf(detailPerson.personName) },
                onRequestDeletePerson = { personPendingDelete = detailPerson.personName },
                onEditTransaction = onEditTransaction,
                onDuplicateTransaction = onDuplicateTransaction,
                onDeleteTransaction = onDeleteTransaction,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("people_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 12.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Executive People Ledger Summary Card
        item(key = "people_summary_card", contentType = "summary_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("people_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Money Given to Others",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            PrivacyRevealText(
                                visibleText = "${uiState.currencySymbol} ${currencyFormatter.format(rememberAnimatedDouble(uiState.totalLentPending))}",
                                hiddenText = "${uiState.currencySymbol} •••••",
                                isHidden = uiState.hideBalances,
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val hasPending = totalYouWillGet > 0.0 || totalYouWillGive > 0.0
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (hasPending) gaveAccent.copy(alpha = 0.16f) else gotAccent.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = if (hasPending) "Active Ledger" else "All Settled",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasPending) gaveHighlight else gotHighlight,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 2-Column Receivable / Payable Breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LedgerStatTile(
                            label = "You'll Get",
                            value = "${uiState.currencySymbol}${currencyFormatter.format(totalYouWillGet)}",
                            hiddenValue = "${uiState.currencySymbol}••••",
                            isHidden = uiState.hideBalances,
                            dotColor = gaveAccent,
                            valueColor = if (totalYouWillGet > 0.0) gaveHighlight else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        LedgerStatTile(
                            label = "You'll Give",
                            value = "${uiState.currencySymbol}${currencyFormatter.format(totalYouWillGive)}",
                            hiddenValue = "${uiState.currencySymbol}••••",
                            isHidden = uiState.hideBalances,
                            dotColor = skyAccent,
                            valueColor = if (totalYouWillGive > 0.0) skyAccent else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Dual Ratio Bar (Gave vs Got volume)
                    val totalLedgerVolume = totalGaveAll + totalGotAll
                    if (totalLedgerVolume > 0.0) {
                        Spacer(modifier = Modifier.height(14.dp))
                        val gaveShare = (totalGaveAll / totalLedgerVolume).toFloat().coerceIn(0f, 1f)
                        val gotShare = (totalGotAll / totalLedgerVolume).toFloat().coerceIn(0f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(innerBg)
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (gaveShare > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(gaveShare.coerceAtLeast(0.02f))
                                            .fillMaxHeight()
                                            .background(gaveAccent)
                                    )
                                }
                                if (gaveShare > 0f && gotShare > 0f) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                                if (gotShare > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(gotShare.coerceAtLeast(0.02f))
                                            .fillMaxHeight()
                                            .background(gotAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. People Section Header
        item(key = "people_section_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "People & Balances",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, subtleBorder)
                ) {
                    Text(
                        text = "${uiState.peopleList.size} ${if (uiState.peopleList.size == 1) "person" else "persons"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 3. Sliding Apple-Style Liquid Glass Filter Track (All | Pending | Settled)
        if (uiState.peopleList.isNotEmpty()) {
            item(key = "people_filter_bar", contentType = "filter_bar") {
                val filterHaptic = LocalHapticFeedback.current
                val filterItems = remember {
                    listOf(
                        LiquidGlassSegmentItem(
                            label = PeopleFilter.ALL.label,
                            tintColor = Color(0xFF38BDF8),
                            testTag = "people_filter_all"
                        ),
                        LiquidGlassSegmentItem(
                            label = PeopleFilter.PENDING.label,
                            tintColor = Color(0xFFFF6D00),
                            testTag = "people_filter_pending"
                        ),
                        LiquidGlassSegmentItem(
                            label = PeopleFilter.SETTLED.label,
                            tintColor = Color(0xFF00C853),
                            testTag = "people_filter_settled"
                        )
                    )
                }
                LiquidGlassSegmentedControl(
                    items = filterItems,
                    selectedIndex = PeopleFilter.entries.indexOf(activeFilter).coerceAtLeast(0),
                    onSelect = { idx ->
                        val next = PeopleFilter.entries.getOrNull(idx) ?: PeopleFilter.ALL
                        if (next != activeFilter) {
                            filterHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeFilter = next
                        }
                    },
                    height = 42.dp,
                    cornerRadius = 15.dp
                )
            }
        }

        // 4. Empty State or Person Cards
        if (uiState.peopleList.isEmpty()) {
            item(key = "people_empty_state", contentType = "empty_state") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(innerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(gaveAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.People,
                                    contentDescription = null,
                                    tint = gaveHighlight,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "No person records yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Track money given to or received from friends, colleagues, and family in one organized ledger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        FrostedGlassButton(
                            onClick = onAddPersonClick,
                            accentColor = gaveAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("empty_add_person_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Add First Person",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else if (filteredPeople.isEmpty()) {
            item(key = "people_filter_empty", contentType = "empty_filter") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No ${activeFilter.label.lowercase()} records found",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText
                        )
                    }
                }
            }
        } else {
            items(
                items = filteredPeople,
                key = { it.personName },
                contentType = { "person_card" }
            ) { person ->
                val initialChar = person.personName.firstOrNull()?.uppercase() ?: "?"
                val avatarColor = remember(person.personName) {
                    val idx = abs(person.personName.hashCode()) % avatarColors.size
                    avatarColors[idx]
                }

                val isYouWillGet = person.netBalance >= 0.0
                val statusAccent = when {
                    person.isFullySettled -> gotAccent
                    isYouWillGet -> gaveAccent
                    else -> skyAccent
                }
                val statusTextColor = when {
                    person.isFullySettled -> gotHighlight
                    isYouWillGet -> gaveHighlight
                    else -> skyAccent
                }
                val statusBadgeLabel = when {
                    person.isFullySettled -> "Settled"
                    isYouWillGet -> "You'll Get"
                    else -> "You'll Give"
                }

                val formattedPending = remember(person.isFullySettled, person.totalPending, uiState.currencySymbol) {
                    if (person.isFullySettled) {
                        "${uiState.currencySymbol}0"
                    } else {
                        "${uiState.currencySymbol}${FormatCache.formatCurrency(person.totalPending)}"
                    }
                }
                val formattedGave = remember(person.totalLent, uiState.currencySymbol, uiState.hideBalances) {
                    if (uiState.hideBalances) {
                        "Gave ${uiState.currencySymbol}••••"
                    } else {
                        "Gave ${uiState.currencySymbol}${FormatCache.formatCurrency(person.totalLent)}"
                    }
                }
                val formattedGot = remember(person.totalGot, uiState.currencySymbol, uiState.hideBalances) {
                    if (uiState.hideBalances) {
                        "Got ${uiState.currencySymbol}••••"
                    } else {
                        "Got ${uiState.currencySymbol}${FormatCache.formatCurrency(person.totalGot)}"
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = PeopleItemFadeInSpec,
                            fadeOutSpec = PeopleItemFadeOutSpec,
                            placementSpec = PeopleItemPlacementSpec
                        )
                        .clip(PersonCardShape)
                        .background(cardBg, PersonCardShape)
                        .border(PersonCardBorder, PersonCardShape)
                        .clickable { onSelectPerson(person.personName) }
                        .padding(14.dp)
                        .testTag("person_card_${person.personName.replace(" ", "_").lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar Badge
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(PersonAvatarShape)
                                .background(avatarColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initialChar,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = avatarColor
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Name & Entry Count
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = person.personName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${person.transactions.size} ${if (person.transactions.size == 1) "entry" else "entries"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Right-aligned Balance + Status Pill
                        Column(horizontalAlignment = Alignment.End) {
                            PrivacyRevealText(
                                visibleText = formattedPending,
                                hiddenText = "${uiState.currencySymbol}••••",
                                isHidden = uiState.hideBalances,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (person.isFullySettled) gotHighlight else Color.White
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(PersonBadgeShape)
                                    .background(statusAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = statusBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = statusTextColor
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open ${person.personName} records",
                            tint = mutedText.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(PersonDividerColor)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Clean Bottom Summary Strip (Gave | Got + Delete)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(gaveAccent)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = formattedGave,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PersonSummaryTextColor,
                                    maxLines = 1
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(gotAccent)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = formattedGot,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PersonSummaryTextColor,
                                    maxLines = 1
                                )
                            }
                        }

                        IconButton(
                            onClick = { personPendingDelete = person.personName },
                            modifier = Modifier
                                .size(30.dp)
                                .testTag("delete_person_list_btn_${person.personName.replace(" ", "_").lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete ${person.personName}",
                                tint = dangerHighlight.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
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

@Composable
private fun LedgerStatTile(
    label: String,
    value: String,
    dotColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    isHidden: Boolean = false,
    hiddenValue: String = "••••"
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1B2432),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            PrivacyRevealText(
                visibleText = value,
                hiddenText = hiddenValue,
                isHidden = isHidden,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PersonRecordDetailPage(
    person: PersonWithDebts,
    accounts: List<AccountEntity>,
    currencySymbol: String,
    hideBalances: Boolean,
    currencyFormatter: NumberFormat,
    avatarColors: List<Color>,
    onBack: () -> Unit,
    onYouGaveClick: () -> Unit,
    onYouGotClick: () -> Unit,
    onSettleAll: () -> Unit,
    onExportPdf: () -> Unit,
    onRequestDeletePerson: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)

    val gaveAccent = Color(0xFFFF6D00)
    val gaveHighlight = Color(0xFFFFAB40)
    val gotAccent = Color(0xFF00C853)
    val gotHighlight = Color(0xFF69F0AE)
    val skyAccent = Color(0xFF38BDF8)
    val dangerAccent = Color(0xFFFF3D57)

    val avatarColor = remember(person.personName) {
        val idx = abs(person.personName.hashCode()) % avatarColors.size
        avatarColors[idx]
    }
    val initialChar = person.personName.firstOrNull()?.uppercase() ?: "?"
    val accountNameMap = remember(accounts) {
        accounts.associate { it.id to it.name }
    }

    val topBarInset = LocalTopBarInsetPadding.current
    var expandedActionTxId by remember(person.personName) { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("person_record_page"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 12.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Person Profile Header Bar
        item(key = "person_profile_header", contentType = "profile_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(avatarColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initialChar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = avatarColor
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.personName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${person.transactions.size} ${if (person.transactions.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }

                if (!person.isFullySettled) {
                    LiquidGlassActionPill(
                        onClick = onSettleAll,
                        tintColor = gotAccent,
                        contentColor = Color.White,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("settle_all_${person.personName.replace(" ", "_").lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Settle",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Export PDF Button
                FrostedGlassIconButton(
                    onClick = onExportPdf,
                    accentColor = gaveAccent,
                    contentColor = Color.White,
                    size = 40.dp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("export_person_pdf_${person.personName.replace(" ", "_").lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Export PDF Statement for ${person.personName}",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Delete Person Button
                FrostedGlassIconButton(
                    onClick = onRequestDeletePerson,
                    accentColor = dangerAccent,
                    contentColor = Color.White,
                    size = 40.dp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("delete_person_profile_btn_${person.personName.replace(" ", "_").lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete ${person.personName}",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Midnight Slate Net Summary Card
        item(key = "person_net_summary", contentType = "net_summary") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("person_record_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    person.isFullySettled -> "Net Balance"
                                    person.netBalance >= 0 -> "You'll Get from ${person.personName}"
                                    else -> "You'll Give to ${person.personName}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (person.isFullySettled) {
                                Text(
                                    text = "All Settled",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = gotHighlight
                                )
                            } else {
                                PrivacyRevealText(
                                    visibleText = "$currencySymbol ${currencyFormatter.format(person.totalPending)}",
                                    hiddenText = "$currencySymbol •••••",
                                    isHidden = hideBalances,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (person.netBalance >= 0) gaveHighlight else skyAccent
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                person.isFullySettled -> gotAccent.copy(alpha = 0.16f)
                                person.netBalance >= 0 -> gaveAccent.copy(alpha = 0.16f)
                                else -> skyAccent.copy(alpha = 0.16f)
                            }
                        ) {
                            Text(
                                text = when {
                                    person.isFullySettled -> "Settled"
                                    person.netBalance >= 0 -> "Receivable"
                                    else -> "Payable"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    person.isFullySettled -> gotHighlight
                                    person.netBalance >= 0 -> gaveHighlight
                                    else -> skyAccent
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LedgerStatTile(
                            label = "Total You Gave",
                            value = "$currencySymbol${currencyFormatter.format(person.totalLent)}",
                            hiddenValue = "$currencySymbol••••",
                            isHidden = hideBalances,
                            dotColor = gaveAccent,
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        LedgerStatTile(
                            label = "Total You Got",
                            value = "$currencySymbol${currencyFormatter.format(person.totalGot)}",
                            hiddenValue = "$currencySymbol••••",
                            isHidden = hideBalances,
                            dotColor = gotAccent,
                            valueColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Prominent "You Gave" & "You Got" Liquid Glass Action Pills
        item(key = "person_action_pills", contentType = "action_pills") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassActionPill(
                    onClick = onYouGaveClick,
                    tintColor = gaveAccent,
                    contentColor = Color.White,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("you_gave_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "You Gave $currencySymbol",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                LiquidGlassActionPill(
                    onClick = onYouGotClick,
                    tintColor = gotAccent,
                    contentColor = Color.White,
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("you_got_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "You Got $currencySymbol",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. Ledger History Header
        item(key = "person_history_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transaction History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, subtleBorder)
                ) {
                    Text(
                        text = "${person.transactions.size} ${if (person.transactions.size == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 5. Records List
        items(
            items = person.transactions,
            key = { it.id },
            contentType = { "person_record_card" }
        ) { tx ->
            val isGotEntry = tx.category.equals("Got from Person", ignoreCase = true)
            val entryAccent = if (isGotEntry) gotAccent else gaveAccent
            val entryHighlight = if (isGotEntry) gotHighlight else gaveHighlight
            val entryLabel = if (isGotEntry) "YOU GOT" else "YOU GAVE"

            val dateStr = remember(tx.timestamp) {
                FormatCache.formatTxTimeFull(tx.timestamp)
            }
            val accountName = accountNameMap[tx.accountId] ?: "Account"

            val formattedAmount = remember(tx.amount, isGotEntry, currencySymbol) {
                "${if (isGotEntry) "+" else "-"}$currencySymbol${FormatCache.formatCurrency(tx.amount)}"
            }

            SwipeableTransactionContainer(
                isQuickActionsOpen = expandedActionTxId == tx.id,
                onToggleQuickActions = { open ->
                    expandedActionTxId = if (open) tx.id else null
                },
                onSwipeDelete = {
                    if (expandedActionTxId == tx.id) expandedActionTxId = null
                    onDeleteTransaction(tx)
                },
                onEditClick = { onEditTransaction(tx) },
                onDuplicateClick = { onDuplicateTransaction(tx) },
                modifier = Modifier.animateItem(
                    fadeInSpec = PeopleItemFadeInSpec,
                    fadeOutSpec = PeopleItemFadeOutSpec,
                    placementSpec = PeopleItemPlacementSpec
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PersonRecordCardShape)
                        .background(cardBg, PersonRecordCardShape)
                        .border(PersonCardBorder, PersonRecordCardShape)
                        .clickable {
                            expandedActionTxId = null
                            onEditTransaction(tx)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("person_record_item_${tx.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(PersonRecordIconShape)
                            .background(entryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGotEntry) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            contentDescription = entryLabel,
                            tint = entryHighlight,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .clip(PersonBadgeShape)
                                .background(entryAccent.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = entryLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                color = entryHighlight
                            )
                        }

                        if (tx.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tx.note,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$accountName • $dateStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    PrivacyRevealText(
                        visibleText = formattedAmount,
                        hiddenText = "${if (isGotEntry) "+" else "-"}$currencySymbol••••",
                        isHidden = hideBalances,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = entryHighlight
                    )
                }
            }
        }
    }
}
