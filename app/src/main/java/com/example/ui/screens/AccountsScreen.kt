package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.local.AccountEntity
import com.example.domain.AccountType
import com.example.domain.AccountWithBalance
import com.example.domain.TransactionType
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FormattedTomanText
import com.example.ui.components.HeroGradientBox
import com.example.ui.components.TarazinoCard
import com.example.ui.components.presetColorPalette
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    data: MainUiData,
    onSaveAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onOpenTransfer: () -> Unit,
    onOpenTransactionDetail: (Long) -> Unit
) {
    val sem = TarazinoThemeExtras.colors
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<AccountType?>(null) }
    var editingAccount by remember { mutableStateOf<AccountWithBalance?>(null) }
    var showFormSheet by remember { mutableStateOf(false) }
    var ledgerAccount by remember { mutableStateOf<AccountWithBalance?>(null) }
    var pendingDeleteAccount by remember { mutableStateOf<AccountWithBalance?>(null) }

    val filtered = remember(data.accountsWithBalances, searchQuery, selectedType) {
        data.accountsWithBalances.filter { acc ->
            val matchType = selectedType == null || acc.type == selectedType
            val matchQuery = searchQuery.isBlank() || acc.name.contains(searchQuery, ignoreCase = true) || acc.note.contains(searchQuery, ignoreCase = true)
            matchType && matchQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAccount = null
                    showFormSheet = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_account_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "افزودن حساب")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "مدیریت حساب‌ها",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = onOpenTransfer) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("انتقال وجه")
                    }
                }
            }

            item {
                HeroGradientBox {
                    Text("جمع موجودی حساب‌ها", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(6.dp))
                    FormattedTomanText(
                        amount = data.dashboard.totalBalance,
                        showAmounts = data.prefs.showPrivacyAmounts,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${PersianFormat.toPersianDigits(data.accountsWithBalances.size)} حساب فعال",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جست‌وجوی نام یا توضیحات حساب...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("همه") }
                    )
                    AccountType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.AccountBalance,
                        title = "حسابی یافت نشد",
                        subtitle = "حساب بانکی، کارت یا کیف پول نقدی خود را برای شروع محاسبه موجودی لحظه‌ای اضافه کنید.",
                        actionLabel = "افزودن حساب جدید",
                        onAction = {
                            editingAccount = null
                            showFormSheet = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { acc ->
                    TarazinoCard(onClick = { ledgerAccount = acc }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AccountIconBadge(type = acc.type, colorHex = acc.colorHex, sizeDp = 48)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    buildString {
                                        append(acc.type.label)
                                        if (acc.cardLastFour.isNotBlank()) append(" • ****${PersianFormat.toPersianDigits(acc.cardLastFour)}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingAccount = acc
                                    showFormSheet = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش حساب", modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { pendingDeleteAccount = acc }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف حساب", tint = sem.expense, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("موجودی لحظه‌ای", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FormattedTomanText(
                                    amount = acc.currentBalance,
                                    showAmounts = data.prefs.showPrivacyAmounts,
                                    color = if (acc.currentBalance >= 0L) MaterialTheme.colorScheme.onSurface else sem.expense,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                "گردش حساب (${PersianFormat.toPersianDigits(acc.transactionCount)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFormSheet) {
        AccountFormSheet(
            editing = editingAccount,
            onDismiss = { showFormSheet = false },
            onSave = { entity ->
                onSaveAccount(entity)
                showFormSheet = false
            }
        )
    }

    ledgerAccount?.let { acc ->
        val accTx = data.transactions.filter { it.accountId == acc.id || it.toAccountId == acc.id }
        ModalBottomSheet(onDismissRequest = { ledgerAccount = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("گردش حساب: ${acc.name}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("موجودی اولیه: ${PersianFormat.formatToman(acc.initialBalance)}", style = MaterialTheme.typography.bodySmall)
                    Text("کل ورودی: ${PersianFormat.formatToman(acc.totalIn)}", style = MaterialTheme.typography.bodySmall, color = sem.income)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("موجودی فعلی: ${PersianFormat.formatToman(acc.currentBalance)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("کل خروجی: ${PersianFormat.formatToman(acc.totalOut)}", style = MaterialTheme.typography.bodySmall, color = sem.expense)
                }
                if (accTx.isEmpty()) {
                    Text("تراکنشی برای این حساب ثبت نشده است.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    accTx.take(15).forEach { tx ->
                        val type = TransactionType.fromName(tx.type)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    ledgerAccount = null
                                    onOpenTransactionDetail(tx.id)
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(JalaliCalendar.fromTimestamp(tx.timestamp).formatNumeric(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                PersianFormat.formatToman(tx.amount),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (type == TransactionType.INCOME || tx.toAccountId == acc.id) sem.income else sem.expense,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAccount = null },
            title = { Text("حذف حساب") },
            text = { Text("آیا از حذف حساب «${acc.name}» و تراکنش‌های مرتبط با آن اطمینان دارید؟") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAccount(acc.id)
                    pendingDeleteAccount = null
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAccount = null }) { Text("انصراف") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountFormSheet(
    editing: AccountWithBalance?,
    onDismiss: () -> Unit,
    onSave: (AccountEntity) -> Unit
) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: AccountType.BANK) }
    var initialBalanceRaw by remember { mutableStateOf(editing?.initialBalance?.toString() ?: "0") }
    var cardLastFour by remember { mutableStateOf(editing?.cardLastFour ?: "") }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var colorHex by remember { mutableLongStateOf(editing?.colorHex ?: presetColorPalette.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (editing == null) "افزودن حساب جدید" else "ویرایش حساب",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("نام حساب (مثلاً کارت ملت)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_name_input")
            )
            Text("نوع حساب", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) }
                    )
                }
            }
            OutlinedTextField(
                value = initialBalanceRaw,
                onValueChange = { initialBalanceRaw = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' || ch == '-' } },
                label = { Text("موجودی اولیه (تومان)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = cardLastFour,
                onValueChange = { if (it.length <= 4) cardLastFour = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                label = { Text("۴ رقم آخر کارت (اختیاری)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات (اختیاری)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text("رنگ حساب", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presetColorPalette.forEach { hex ->
                    val isSel = colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .then(if (isSel) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable { colorHex = hex }
                    )
                }
            }
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        errorMsg = "لطفاً نام حساب را وارد کنید."
                    } else {
                        val initBal = PersianFormat.parseLongInput(initialBalanceRaw) ?: 0L
                        onSave(
                            AccountEntity(
                                id = editing?.id ?: 0L,
                                name = name.trim(),
                                type = type.name,
                                initialBalance = initBal,
                                cardLastFour = PersianFormat.toEnglishDigits(cardLastFour),
                                colorHex = colorHex,
                                note = note.trim()
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_account_button")
            ) {
                Text("ذخیره حساب")
            }
        }
    }
}
