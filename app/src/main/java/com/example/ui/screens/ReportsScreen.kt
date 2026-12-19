package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormat
import com.example.domain.ReportPeriod
import com.example.domain.ReportSnapshot
import com.example.export.ShareHelper
import com.example.ui.components.CashflowLineChart
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.TarazinoCard
import com.example.ui.components.renderReportChartBitmap
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras
import kotlin.math.abs

@Composable
fun ReportsScreen(
    data: MainUiData,
    computeReport: (ReportPeriod, com.example.core.JalaliDate) -> ReportSnapshot,
    onOpenExport: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenDebts: () -> Unit
) {
    val context = LocalContext.current
    val sem = TarazinoThemeExtras.colors
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    val snapshot = remember(selectedPeriod, data.transactions, data.categories, data.debts) {
        computeReport(selectedPeriod, data.today)
    }

    val expDelta = snapshot.totalExpense - snapshot.previousExpense
    val incDelta = snapshot.totalIncome - snapshot.previousIncome

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("گزارش‌های مالی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = {
                        val text = buildString {
                            appendLine("📊 ${snapshot.periodLabel} - ترازینو")
                            appendLine("درآمد: ${PersianFormat.formatToman(snapshot.totalIncome)}")
                            appendLine("هزینه: ${PersianFormat.formatToman(snapshot.totalExpense)}")
                            appendLine("سود/زیان خالص: ${PersianFormat.formatToman(snapshot.netProfit)}")
                            appendLine("مانده بدهی: ${PersianFormat.formatToman(snapshot.totalDebtRemaining)}")
                            appendLine("مانده طلب: ${PersianFormat.formatToman(snapshot.totalCreditRemaining)}")
                        }
                        ShareHelper.shareText(context, text)
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری متنی")
                    }
                    IconButton(onClick = onOpenExport) {
                        Icon(Icons.Filled.Download, contentDescription = "خروجی Excel و PDF")
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ReportPeriod.entries.forEachIndexed { idx, p ->
                    SegmentedButton(
                        selected = selectedPeriod == p,
                        onClick = { selectedPeriod = p },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = ReportPeriod.entries.size)
                    ) {
                        Text(p.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Profit & Loss Card
        item {
            TarazinoCard {
                Text(snapshot.periodLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مجموع درآمد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(PersianFormat.formatToman(snapshot.totalIncome), style = MaterialTheme.typography.titleSmall, color = sem.income, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مجموع هزینه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(PersianFormat.formatToman(snapshot.totalExpense), style = MaterialTheme.typography.titleSmall, color = sem.expense, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("گزارش سود و زیان خالص", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        PersianFormat.formatToman(snapshot.netProfit),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (snapshot.netProfit >= 0L) sem.income else sem.expense,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Period Comparison
        item {
            TarazinoCard {
                Text("مقایسه با دوره قبل", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                ComparisonRow(
                    label = "تغییر درآمد",
                    delta = incDelta,
                    positiveIsGood = true
                )
                Spacer(Modifier.height(6.dp))
                ComparisonRow(
                    label = "تغییر هزینه",
                    delta = expDelta,
                    positiveIsGood = false
                )
            }
        }

        // Income/Expense Bar Chart
        item {
            TarazinoCard {
                SectionHeader(title = "نمودار درآمد و هزینه")
                Spacer(Modifier.height(8.dp))
                IncomeExpenseBarChart(points = snapshot.dailySeries)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val bmp = renderReportChartBitmap(
                            context = context,
                            title = snapshot.periodLabel,
                            points = snapshot.dailySeries,
                            totalIncome = snapshot.totalIncome,
                            totalExpense = snapshot.totalExpense
                        )
                        ShareHelper.saveBitmapAndShare(context, bmp, "tarazino_chart_${System.currentTimeMillis()}")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک‌گذاری تصویر نمودار")
                }
            }
        }

        if (snapshot.dailySeries.size >= 2) {
            item {
                TarazinoCard {
                    SectionHeader(title = "روند گردش مالی")
                    Spacer(Modifier.height(8.dp))
                    CashflowLineChart(points = snapshot.dailySeries)
                }
            }
        }

        // Expense Breakdown Donut
        item {
            TarazinoCard {
                SectionHeader(title = "تفکیک دسته‌بندی هزینه‌ها")
                Spacer(Modifier.height(10.dp))
                ExpenseDonutChart(items = snapshot.categoryBreakdowns)
            }
        }

        // Shortcuts to Export / Budget / Debts
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenBudget, modifier = Modifier.weight(1f)) {
                    Text("گزارش بودجه")
                }
                OutlinedButton(onClick = onOpenDebts, modifier = Modifier.weight(1f)) {
                    Text("بدهی و طلب")
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenExport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("تهیه خروجی Excel و PDF")
            }
        }
    }
}

@Composable
private fun ComparisonRow(label: String, delta: Long, positiveIsGood: Boolean) {
    val sem = TarazinoThemeExtras.colors
    val isGood = if (positiveIsGood) delta >= 0L else delta <= 0L
    val sign = if (delta > 0L) "افزایش" else if (delta < 0L) "کاهش" else "بدون تغییر"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (delta == 0L) sign else "$sign ${PersianFormat.formatToman(abs(delta))}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (isGood) sem.income else sem.expense
        )
    }
}
