package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.domain.BudgetAlertLevel
import com.example.domain.InsightSeverity
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    data: MainUiData,
    selectedMonth: JalaliDate,
    onBack: () -> Unit,
    onChangeMonth: (Int) -> Unit,
    onSaveBudget: (categoryId: Long?, limitAmount: Long) -> Unit,
    onDeleteBudget: (Long) -> Unit
) {
    val sem = TarazinoThemeExtras.colors
    var showSheet by remember { mutableStateOf(false) }

    val overBudgets = data.budgetStatuses.filter { it.state == BudgetAlertLevel.EXCEEDED }
    val nearBudgets = data.budgetStatuses.filter { it.state == BudgetAlertLevel.NEAR_LIMIT }

    Scaffold(
        topBar = { TarazinoSubTopBar(title = "بودجه‌بندی ماهانه", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSheet = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "تعیین بودجه")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month switcher
            item {
                TarazinoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { onChangeMonth(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
                        }
                        Text(
                            selectedMonth.formatMonthYear(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onChangeMonth(1) }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
                        }
                    }
                }
            }

            if (overBudgets.isNotEmpty() || nearBudgets.isNotEmpty()) {
                item {
                    TarazinoCard(containerColor = sem.warningContainer) {
                        Text(
                            "پیشنهاد مدیریت هزینه",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = sem.warning
                        )
                        Spacer(Modifier.height(4.dp))
                        val names = (overBudgets + nearBudgets).joinToString("، ") { it.categoryName }
                        Text(
                            "در بخش‌های «$names» نزدیک یا فراتر از سقف بودجه هستید. کاهش ۱۰ درصدی خریدهای غیرضروری تا پایان ماه به تراز بودجه کمک می‌کند.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (data.budgetStatuses.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.PieChart,
                        title = "بودجه‌ای برای این ماه ثبت نشده",
                        subtitle = "بودجه کل ماه یا سقف هزینه هر دسته‌بندی را مشخص کنید تا هشدارهای هوشمند دریافت نمایید.",
                        actionLabel = "تعیین اولین بودجه",
                        onAction = { showSheet = true }
                    )
                }
            } else {
                items(data.budgetStatuses, key = { it.budgetId }) { b ->
                    val severity = when (b.state) {
                        BudgetAlertLevel.EXCEEDED -> InsightSeverity.CRITICAL
                        BudgetAlertLevel.NEAR_LIMIT -> InsightSeverity.WARNING
                        BudgetAlertLevel.NORMAL -> InsightSeverity.POSITIVE
                    }
                    val statusLabel = when (b.state) {
                        BudgetAlertLevel.EXCEEDED -> "عبور از بودجه"
                        BudgetAlertLevel.NEAR_LIMIT -> "نزدیک به سقف"
                        BudgetAlertLevel.NORMAL -> "در محدوده امن"
                    }
                    TarazinoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CategoryIconBadge(iconKey = b.iconKey, colorHex = b.colorHex, sizeDp = 42)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.categoryName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill(label = statusLabel, severity = severity)
                            }
                            IconButton(onClick = { onDeleteBudget(b.budgetId) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف بودجه", tint = sem.expense)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BudgetProgressBar(ratio = b.ratio, state = b.state)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "مصرف: ${PersianFormat.formatToman(b.spentAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "سقف: ${PersianFormat.formatToman(b.limitAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        val remaining = b.limitAmount - b.spentAmount
                        Text(
                            text = if (remaining >= 0L) {
                                "مانده قابل هزینه: ${PersianFormat.formatToman(remaining)} (${PersianFormat.formatPercent((b.ratio * 100).toDouble())} مصرف)"
                            } else {
                                "مازاد هزینه: ${PersianFormat.formatToman(-remaining)} (${PersianFormat.formatPercent((b.ratio * 100).toDouble())})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remaining >= 0L) sem.income else sem.expense
                        )
                    }
                }
            }
        }
    }

    if (showSheet) {
        var selectedCatId by remember { mutableStateOf<Long?>(null) }
        var limitRaw by remember { mutableStateOf("") }
        val expenseCats = remember(data.categories) {
            data.categories.filter { it.type != "INCOME" }
        }
        ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("تعیین سقف بودجه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("انتخاب بخش", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCatId == null,
                        onClick = { selectedCatId = null },
                        label = { Text("بودجه کل ماه") }
                    )
                    expenseCats.forEach { c ->
                        FilterChip(
                            selected = selectedCatId == c.id,
                            onClick = { selectedCatId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = limitRaw,
                    onValueChange = { limitRaw = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                    label = { Text("سقف مبلغ ماهانه (تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    supportingText = {
                        PersianFormat.parseLongInput(limitRaw)?.takeIf { it > 0L }?.let {
                            Text(PersianFormat.formatToman(it))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = PersianFormat.parseLongInput(limitRaw) ?: 0L
                        if (amt > 0L) {
                            onSaveBudget(selectedCatId, amt)
                            showSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("ذخیره بودجه")
                }
            }
        }
    }
}
