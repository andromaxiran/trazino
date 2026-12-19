package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.data.local.DebtEntity
import com.example.domain.BudgetAlertLevel
import com.example.domain.DebtDirection
import com.example.domain.InsightSeverity
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    data: MainUiData,
    onBack: () -> Unit,
    onSaveDebt: (DebtEntity) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onRecordPayment: (DebtEntity, Long, String) -> Unit
) {
    val sem = TarazinoThemeExtras.colors
    var selectedDir by remember { mutableStateOf(DebtDirection.DEBT) }
    var showAddSheet by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<DebtEntity?>(null) }

    val filtered = remember(data.debts, selectedDir) {
        data.debts.filter { it.direction == selectedDir.name }
    }

    Scaffold(
        topBar = { TarazinoSubTopBar(title = "مدیریت بدهی و طلب", onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "ثبت بدهی یا طلب")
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
            item {
                TarazinoCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مانده بدهی‌ها", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PersianFormat.formatToman(data.dashboard.totalDebtRemaining),
                                style = MaterialTheme.typography.titleMedium,
                                color = sem.expense,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("مانده طلب‌ها", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                PersianFormat.formatToman(data.dashboard.totalCreditRemaining),
                                style = MaterialTheme.typography.titleMedium,
                                color = sem.income,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DebtDirection.entries.forEachIndexed { idx, dir ->
                        SegmentedButton(
                            selected = selectedDir == dir,
                            onClick = { selectedDir = dir },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) {
                            Text(dir.label)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.Handshake,
                        title = "رکوردی ثبت نشده است",
                        subtitle = "بدهی‌ها یا طلب‌های خود را با تاریخ سررسید ثبت کنید و پرداخت‌های جزئی را مدیریت نمایید.",
                        actionLabel = "افزودن مورد جدید",
                        onAction = { showAddSheet = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { debt ->
                    val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
                    val ratio = if (debt.totalAmount > 0L) (debt.paidAmount.toFloat() / debt.totalAmount.toFloat()) else 0f
                    val isOverdue = !debt.isSettled && debt.dueTimestamp != null && debt.dueTimestamp < System.currentTimeMillis()
                    val statusPill = when {
                        debt.isSettled -> "تسویه شده" to InsightSeverity.POSITIVE
                        isOverdue -> "سررسید گذشته" to InsightSeverity.CRITICAL
                        else -> "در انتظار تسویه" to InsightSeverity.WARNING
                    }
                    TarazinoCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(debt.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                StatusPill(label = statusPill.first, severity = statusPill.second)
                            }
                            IconButton(onClick = { onDeleteDebt(debt) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = sem.expense)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        BudgetProgressBar(
                            ratio = ratio,
                            state = if (debt.isSettled) BudgetAlertLevel.NORMAL else if (isOverdue) BudgetAlertLevel.EXCEEDED else BudgetAlertLevel.NEAR_LIMIT
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("کل: ${PersianFormat.formatToman(debt.totalAmount)}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "مانده: ${PersianFormat.formatToman(remaining)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (debt.isSettled) sem.income else sem.expense,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (debt.dueJalaliText.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("سررسید: ${debt.dueJalaliText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (debt.description.isNotBlank()) {
                            Text(debt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!debt.isSettled) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { paymentTarget = debt },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ثبت پرداخت جزئی / تسویه")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var person by remember { mutableStateOf("") }
        var amountRaw by remember { mutableStateOf("") }
        var dir by remember { mutableStateOf(selectedDir) }
        var desc by remember { mutableStateOf("") }
        var dueDate by remember { mutableStateOf<JalaliDate?>(data.today) }
        var showDatePicker by remember { mutableStateOf(false) }

        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ثبت بدهی یا طلب جدید", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DebtDirection.entries.forEachIndexed { idx, d ->
                        SegmentedButton(
                            selected = dir == d,
                            onClick = { dir = d },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                        ) { Text(d.label) }
                    }
                }
                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = { Text("نام شخص یا شرکت") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountRaw,
                    onValueChange = { amountRaw = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                    label = { Text("مبلغ کل (تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("تاریخ سررسید: ${dueDate?.formatFull() ?: "انتخاب نشده"}")
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("توضیحات") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = PersianFormat.parseLongInput(amountRaw) ?: 0L
                        if (person.trim().isNotEmpty() && amt > 0L) {
                            onSaveDebt(
                                DebtEntity(
                                    personName = person.trim(),
                                    direction = dir.name,
                                    totalAmount = amt,
                                    paidAmount = 0L,
                                    dueTimestamp = dueDate?.let { JalaliCalendar.toEndOfDayMillis(it) },
                                    dueJalaliText = dueDate?.formatFull() ?: "",
                                    description = desc.trim()
                                )
                            )
                            showAddSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("ذخیره")
                }
            }
        }
        if (showDatePicker) {
            JalaliDatePickerDialog(
                initialDate = dueDate ?: data.today,
                onDismiss = { showDatePicker = false },
                onDateSelected = {
                    dueDate = it
                    showDatePicker = false
                }
            )
        }
    }

    paymentTarget?.let { debt ->
        val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
        var payRaw by remember { mutableStateOf(remaining.toString()) }
        var note by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { paymentTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ثبت پرداخت برای ${debt.personName}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("مانده فعلی: ${PersianFormat.formatToman(remaining)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = payRaw,
                    onValueChange = { payRaw = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                    label = { Text("مبلغ پرداخت (تومان)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت پرداخت (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = PersianFormat.parseLongInput(payRaw) ?: 0L
                        if (amt > 0L) {
                            onRecordPayment(debt, amt, note)
                            paymentTarget = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("تایید پرداخت")
                }
            }
        }
    }
}
