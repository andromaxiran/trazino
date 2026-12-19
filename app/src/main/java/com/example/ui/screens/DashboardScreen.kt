package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.local.TransactionEntity
import com.example.domain.TransactionType
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.CashflowLineChart
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FormattedTomanText
import com.example.ui.components.HeroGradientBox
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TarazinoCard
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras

@Composable
fun DashboardScreen(
    data: MainUiData,
    onTogglePrivacy: () -> Unit,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onTransfer: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTransactionDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExport: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onSwitchToClean: () -> Unit
) {
    val sem = TarazinoThemeExtras.colors
    val dash = data.dashboard
    val widgets = data.prefs.widgets
    val showAmounts = data.prefs.showPrivacyAmounts
    val catMap = data.categories.associateBy { it.id }
    val accMap = data.accountsWithBalances.associateBy { it.id }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val greeting = if (data.prefs.userName.isNotBlank()) "سلام، ${data.prefs.userName}" else "داشبورد ترازینو"
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = data.today.formatFull(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.testTag("toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (showAmounts) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = "نمایش یا مخفی کردن مبالغ"
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "تنظیمات"
                        )
                    }
                }
            }
        }

        if (data.prefs.isDemoMode) {
            item {
                DemoModeBanner(onSwitchClean = onSwitchToClean)
            }
        }

        // Hero Balance Card
        item {
            HeroGradientBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "موجودی کل حساب‌ها",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    StatusPill(
                        label = dash.statusLabel,
                        severity = dash.statusSeverity
                    )
                }
                Spacer(Modifier.height(10.dp))
                FormattedTomanText(
                    amount = dash.totalBalance,
                    showAmounts = showAmounts,
                    color = Color.White,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroSubMetric(
                        label = "درآمد ماه",
                        amount = dash.monthlyIncome,
                        icon = Icons.Filled.ArrowDownward,
                        tint = sem.heroAccent,
                        showAmounts = showAmounts,
                        modifier = Modifier.weight(1f)
                    )
                    HeroSubMetric(
                        label = "هزینه ماه",
                        amount = dash.monthlyExpense,
                        icon = Icons.Filled.ArrowUpward,
                        tint = Color(0xFFFB7185),
                        showAmounts = showAmounts,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Savings + Budget Snapshot row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarazinoCard(modifier = Modifier.weight(1f)) {
                    Text(
                        "پس‌انداز این ماه",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FormattedTomanText(
                        amount = dash.monthlySavings,
                        showAmounts = showAmounts,
                        color = if (dash.monthlySavings >= 0L) sem.income else sem.expense,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (dash.monthlyIncome > 0L) "نرخ پس‌انداز: ${PersianFormat.formatPercent(dash.savingsRatePercent)}" else "بدون درآمد ثبت‌شده",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TarazinoCard(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenBudget
                ) {
                    Text(
                        "بودجه ماه جاری",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    if (dash.monthlyBudgetLimit > 0L) {
                        val ratio = (dash.monthlyExpense.toFloat() / dash.monthlyBudgetLimit.toFloat())
                        FormattedTomanText(
                            amount = dash.monthlyBudgetLimit,
                            showAmounts = showAmounts,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(6.dp))
                        val lvl = when {
                            ratio >= 1f -> com.example.domain.BudgetAlertLevel.EXCEEDED
                            ratio >= 0.8f -> com.example.domain.BudgetAlertLevel.NEAR_LIMIT
                            else -> com.example.domain.BudgetAlertLevel.NORMAL
                        }
                        BudgetProgressBar(ratio = ratio, state = lvl)
                    } else {
                        Text(
                            "تنظیم نشده",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "برای تعیین سقف کلیک کنید",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Quick Actions
        if (widgets.showQuickActions) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickActionTile("ثبت درآمد", Icons.Filled.AddCircle, sem.income, onAddIncome, "quick_income", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    QuickActionTile("ثبت هزینه", Icons.Filled.RemoveCircle, sem.expense, onAddExpense, "quick_expense", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    QuickActionTile("انتقال وجه", Icons.Filled.SwapHoriz, MaterialTheme.colorScheme.primary, onTransfer, "quick_transfer", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    QuickActionTile("بدهی و طلب", Icons.Filled.Handshake, sem.warning, onOpenDebts, "quick_debts", Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    QuickActionTile("بودجه", Icons.Filled.PieChart, Color(0xFF4F46E5), onOpenBudget, "quick_budget", Modifier.weight(1f))
                }
            }
        }

        // Debts summary card
        if (widgets.showDebts && (dash.totalDebtRemaining > 0L || dash.totalCreditRemaining > 0L)) {
            item {
                TarazinoCard(onClick = onOpenDebts) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مانده بدهی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FormattedTomanText(
                                amount = dash.totalDebtRemaining,
                                showAmounts = showAmounts,
                                color = sem.expense,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp)
                        ) {
                            Text("مانده طلب", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FormattedTomanText(
                                amount = dash.totalCreditRemaining,
                                showAmounts = showAmounts,
                                color = sem.income,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        // Financial alerts
        if (widgets.showAlerts && dash.alerts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = "هشدارهای مالی")
                    dash.alerts.forEach { alert ->
                        val bg = when (alert.severity) {
                            com.example.domain.InsightSeverity.CRITICAL -> sem.expenseContainer
                            else -> sem.warningContainer
                        }
                        val fg = when (alert.severity) {
                            com.example.domain.InsightSeverity.CRITICAL -> sem.expense
                            else -> sem.warning
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { alert.targetRoute?.let(onNavigateRoute) },
                            color = bg,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alert.title, style = MaterialTheme.typography.labelLarge, color = fg, fontWeight = FontWeight.Bold)
                                    Text(alert.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Charts
        if (widgets.showCharts && data.transactions.isNotEmpty()) {
            item {
                TarazinoCard {
                    SectionHeader(title = "نمودار درآمد و هزینه", actionLabel = "خروجی", onAction = onOpenExport)
                    Spacer(Modifier.height(10.dp))
                    IncomeExpenseBarChart(points = dash.cashflowSeries)
                }
            }
            item {
                TarazinoCard {
                    SectionHeader(title = "روند گردش مالی (خالص ماهانه)")
                    Spacer(Modifier.height(10.dp))
                    CashflowLineChart(points = dash.cashflowSeries)
                }
            }
        }

        // Recent Transactions
        if (widgets.showRecentTransactions) {
            item {
                SectionHeader(
                    title = "آخرین تراکنش‌ها",
                    actionLabel = "مشاهده همه",
                    onAction = onOpenTransactions
                )
            }
            if (data.transactions.isEmpty()) {
                item {
                    TarazinoCard {
                        EmptyStateView(
                            icon = Icons.Filled.SwapHoriz,
                            title = "هنوز تراکنشی ثبت نشده است",
                            subtitle = "با دکمه‌های ثبت سریع، اولین درآمد یا هزینه خود را وارد کنید.",
                            actionLabel = "ثبت هزینه جدید",
                            onAction = onAddExpense
                        )
                    }
                }
            } else {
                items(data.transactions.take(6), key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        categoryName = tx.categoryId?.let { catMap[it]?.name } ?: "انتقال بین حساب",
                        categoryIconKey = tx.categoryId?.let { catMap[it]?.iconKey } ?: "transfer",
                        categoryColorHex = tx.categoryId?.let { catMap[it]?.colorHex } ?: 0xFF0B1F3A,
                        accountName = accMap[tx.accountId]?.name ?: "",
                        showAmounts = showAmounts,
                        onClick = { onOpenTransactionDetail(tx.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSubMetric(
    label: String,
    amount: Long,
    icon: ImageVector,
    tint: Color,
    showAmounts: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                FormattedTomanText(
                    amount = amount,
                    showAmounts = showAmounts,
                    showUnit = false,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: TransactionEntity,
    categoryName: String,
    categoryIconKey: String,
    categoryColorHex: Long,
    accountName: String,
    showAmounts: Boolean,
    onClick: () -> Unit
) {
    val sem = TarazinoThemeExtras.colors
    val type = TransactionType.fromName(tx.type)
    val amtColor = when (type) {
        TransactionType.INCOME -> sem.income
        TransactionType.EXPENSE -> sem.expense
        TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
    }
    val prefix = when (type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "−"
        TransactionType.TRANSFER -> ""
    }
    TarazinoCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(iconKey = categoryIconKey, colorHex = categoryColorHex, sizeDp = 44)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$categoryName • ${if (accountName.isNotEmpty()) "$accountName • " else ""}${JalaliCalendar.fromTimestamp(tx.timestamp).formatShort()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            FormattedTomanText(
                amount = tx.amount,
                showAmounts = showAmounts,
                showUnit = false,
                prefix = prefix,
                color = amtColor,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
