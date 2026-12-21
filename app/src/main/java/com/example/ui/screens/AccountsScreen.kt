package com.example.ui.screens

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Wallet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AccountEntity
import com.example.data.model.AccountType
import com.example.security.AppLockConfig
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassActionPill
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.formatRollingAmount
import com.example.ui.components.rememberAnimatedDouble
import com.example.ui.viewmodel.AccountWithBalance
import com.example.ui.viewmodel.PaisaUiState
import com.example.util.FormatCache
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val AccountItemFadeInSpec = tween<Float>(durationMillis = 220)
private val AccountItemFadeOutSpec = tween<Float>(durationMillis = 180)
private val AccountItemPlacementSpec = spring<IntOffset>(dampingRatio = 0.78f, stiffness = 380f)
private val AccountCardShape = RoundedCornerShape(18.dp)
private val AccountAccentBarShape = RoundedCornerShape(2.dp)
private val AccountIconShape = RoundedCornerShape(12.dp)
private val AccountBadgeShape = RoundedCornerShape(6.dp)
private val AccountCardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))

@Composable
fun AccountsScreen(
    uiState: PaisaUiState,
    lockConfig: AppLockConfig = AppLockConfig(),
    onOpenSettingsClick: () -> Unit = {},
    onAddAccountClick: () -> Unit,
    onEditAccount: (AccountEntity) -> Unit = {},
    onDeleteAccount: (AccountEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    // Midnight Slate Palette Tokens
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val incomeGreen = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val dangerAccent = Color(0xFFFF3D57)
    val dangerHighlight = Color(0xFFFF8A80)
    val actionBlue = Color(0xFF0284C7)
    val skyAccent = Color(0xFF38BDF8)

    // Real portfolio aggregates computed from uiState.accounts
    val totalAssets = remember(uiState.accounts) {
        uiState.accounts.filter { it.calculatedBalance > 0.0 }.sumOf { it.calculatedBalance }
    }
    val totalLiabilities = remember(uiState.accounts) {
        abs(uiState.accounts.filter { it.calculatedBalance < 0.0 }.sumOf { it.calculatedBalance })
    }
    val positiveAccounts = remember(uiState.accounts) {
        uiState.accounts.filter { it.calculatedBalance > 0.0 }
    }

    var accountPendingDelete by remember { mutableStateOf<AccountWithBalance?>(null) }

    val topBarInset = LocalTopBarInsetPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("accounts_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 12.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Executive Net Worth Summary Card
        item(key = "accounts_net_worth_card", contentType = "net_worth_card") {
            val animNetWorth = rememberAnimatedDouble(uiState.totalNetWorth)
            val animTotalAssets = rememberAnimatedDouble(totalAssets)
            val animTotalLiabilities = rememberAnimatedDouble(totalLiabilities)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accounts_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Net Worth Across Accounts",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.hideBalances) {
                                    "${uiState.currencySymbol} •••••"
                                } else {
                                    "${uiState.currencySymbol} ${formatRollingAmount(animNetWorth, uiState.totalNetWorth, currencyFormatter)}"
                                },
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 32.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = innerBg,
                            border = BorderStroke(1.dp, subtleBorder)
                        ) {
                            Text(
                                text = "${uiState.accounts.size} active",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFCBD5E1),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Assets vs Liabilities Breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AccountMetricTile(
                            label = "Assets",
                            value = if (uiState.hideBalances) {
                                "${uiState.currencySymbol} ••••"
                            } else {
                                "${uiState.currencySymbol}${formatRollingAmount(animTotalAssets, totalAssets, currencyFormatter)}"
                            },
                            dotColor = incomeGreen,
                            valueColor = if (totalAssets > 0.0) incomeHighlight else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        AccountMetricTile(
                            label = "Liabilities",
                            value = if (uiState.hideBalances) {
                                "${uiState.currencySymbol} ••••"
                            } else {
                                "${uiState.currencySymbol}${formatRollingAmount(animTotalLiabilities, totalLiabilities, currencyFormatter)}"
                            },
                            dotColor = dangerAccent,
                            valueColor = if (totalLiabilities > 0.0) dangerHighlight else Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Multi-Account Allocation Bar (when positive balances exist)
                    if (totalAssets > 0.0 && positiveAccounts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(innerBg)
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                positiveAccounts.forEachIndexed { idx, acc ->
                                    val share = (acc.calculatedBalance / totalAssets).toFloat().coerceAtLeast(0.03f)
                                    Box(
                                        modifier = Modifier
                                            .weight(share)
                                            .fillMaxHeight()
                                            .background(Color(acc.account.colorHex))
                                    )
                                    if (idx < positiveAccounts.lastIndex) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Accounts Header & Frosted Glass Add Account Button
        item(key = "accounts_section_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Accounts & Wallets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                LiquidGlassActionPill(
                    onClick = onAddAccountClick,
                    tintColor = actionBlue,
                    contentColor = Color.White,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("add_account_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Add Account",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Account Items List
        items(
            items = uiState.accounts,
            key = { it.account.id },
            contentType = { "account_card" }
        ) { accWithBal ->
            val acc = accWithBal.account
            val accType = AccountType.fromString(acc.type)
            val accColor = Color(acc.colorHex)
            val icon = when (accType) {
                AccountType.BANK -> Icons.Default.AccountBalance
                AccountType.CASH -> Icons.Default.LocalAtm
                AccountType.CREDIT_CARD -> Icons.Default.CreditCard
                AccountType.WALLET -> Icons.Default.Wallet
                AccountType.INVESTMENT -> Icons.Default.ShowChart
            }

            val formattedBalance = remember(uiState.hideBalances, accWithBal.calculatedBalance, uiState.currencySymbol) {
                if (uiState.hideBalances) {
                    "${uiState.currencySymbol} ••••"
                } else {
                    "${uiState.currencySymbol}${FormatCache.formatCurrency(accWithBal.calculatedBalance)}"
                }
            }
            val formattedInitial = remember(uiState.hideBalances, acc.initialBalance, uiState.currencySymbol) {
                if (uiState.hideBalances) {
                    "Initial ${uiState.currencySymbol} ••••"
                } else {
                    "Initial ${uiState.currencySymbol}${FormatCache.formatCurrency(acc.initialBalance)}"
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = AccountItemFadeInSpec,
                        fadeOutSpec = AccountItemFadeOutSpec,
                        placementSpec = AccountItemPlacementSpec
                    )
                    .clip(AccountCardShape)
                    .background(cardBg, AccountCardShape)
                    .border(AccountCardBorder, AccountCardShape)
                    .clickable { onEditAccount(acc) }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("account_item_${acc.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(36.dp)
                            .clip(AccountAccentBarShape)
                            .background(accColor)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(AccountIconShape)
                            .background(accColor.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = acc.name,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(AccountBadgeShape)
                                    .background(innerBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = accType.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = mutedText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (uiState.defaultAccountId == acc.id) {
                                Box(
                                    modifier = Modifier
                                        .clip(AccountBadgeShape)
                                        .background(actionBlue.copy(alpha = 0.22f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Default",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = skyAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = formattedBalance,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (accWithBal.calculatedBalance >= 0) Color.White else dangerHighlight
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formattedInitial,
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }

                    if (uiState.accounts.size > 1) {
                        IconButton(
                            onClick = { accountPendingDelete = accWithBal },
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .size(36.dp)
                                .testTag("delete_acc_btn_${acc.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete Account",
                                tint = mutedText.copy(alpha = 0.75f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. App Settings Entry Card at the bottom of Accounts Page
        item(key = "accounts_settings_entry", contentType = "settings_entry") {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSettingsClick)
                    .testTag("open_settings_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(actionBlue.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "App Settings",
                            tint = skyAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (lockConfig.isLockEnabled) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = incomeGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Protected",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = incomeHighlight,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "App Lock, Quick-Add Widget, Data Management",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = innerBg,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Settings",
                                tint = mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    accountPendingDelete?.let { pending ->
        val accToDelete = pending.account
        val accType = AccountType.fromString(accToDelete.type)
        val accColor = Color(accToDelete.colorHex)
        val accIcon = when (accType) {
            AccountType.BANK -> Icons.Default.AccountBalance
            AccountType.CASH -> Icons.Default.LocalAtm
            AccountType.CREDIT_CARD -> Icons.Default.CreditCard
            AccountType.WALLET -> Icons.Default.Wallet
            AccountType.INVESTMENT -> Icons.Default.ShowChart
        }

        Dialog(
            onDismissRequest = { accountPendingDelete = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = cardBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .testTag("delete_account_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    // Header Row matching AddAccountDialog & SettingsDialogs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(dangerAccent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = dangerHighlight,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete Account",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "This action cannot be undone",
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { accountPendingDelete = null },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = mutedText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = subtleBorder)
                    Spacer(modifier = Modifier.height(16.dp))

                    // Account Preview Tile
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = innerBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(accColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accColor.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = accIcon,
                                        contentDescription = accToDelete.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = accToDelete.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = accType.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = if (uiState.hideBalances) {
                                    "${uiState.currencySymbol} ••••"
                                } else {
                                    "${uiState.currencySymbol}${currencyFormatter.format(pending.calculatedBalance)}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (pending.calculatedBalance >= 0) Color.White else dangerHighlight
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Deleting \"${accToDelete.name}\" will permanently remove it and subtract its balance from your Net Worth.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = mutedText
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Side-by-Side Frosted Glass Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FrostedGlassButton(
                            onClick = { accountPendingDelete = null },
                            accentColor = Color(0xFF64748B),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("cancel_delete_account_btn")
                        ) {
                            Text(
                                text = "Cancel",
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        FrostedGlassButton(
                            onClick = {
                                onDeleteAccount(accToDelete)
                                accountPendingDelete = null
                            },
                            accentColor = dangerAccent,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("confirm_delete_account_btn")
                        ) {
                            Text(
                                text = "Delete",
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMetricTile(
    label: String,
    value: String,
    dotColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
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
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
