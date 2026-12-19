package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.local.TransactionEntity
import com.example.domain.RecurrenceType
import com.example.domain.TransactionType
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.SimpleTimePickerDialog
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.components.categoryIconFor
import com.example.ui.state.MainUiData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormScreen(
    data: MainUiData,
    initialType: TransactionType,
    editingTransactionId: Long?,
    onBack: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onCopyReceipt: suspend (android.content.Context, Uri) -> String?,
    onOpenAccounts: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val existing = remember(editingTransactionId, data.transactions) {
        editingTransactionId?.let { id -> data.transactions.firstOrNull { it.id == id } }
    }

    var txType by remember { mutableStateOf(existing?.let { TransactionType.fromName(it.type) } ?: initialType) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var amountRaw by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
    var selectedCategoryId by remember { mutableStateOf(existing?.categoryId) }
    var selectedAccountId by remember { mutableLongStateOf(existing?.accountId ?: data.accounts.firstOrNull()?.id ?: 0L) }
    var selectedToAccountId by remember { mutableStateOf(existing?.toAccountId ?: data.accounts.getOrNull(1)?.id) }

    val initialTimestamp = existing?.timestamp ?: System.currentTimeMillis()
    var selectedDate by remember { mutableStateOf(JalaliCalendar.fromTimestamp(initialTimestamp)) }
    val initHm = remember(initialTimestamp) { JalaliCalendar.extractHourMinute(initialTimestamp) }
    var selectedHour by remember { mutableIntStateOf(initHm.first) }
    var selectedMinute by remember { mutableIntStateOf(initHm.second) }

    var description by remember { mutableStateOf(existing?.description ?: "") }
    var tags by remember { mutableStateOf(existing?.tags ?: "") }
    var recurrence by remember { mutableStateOf(existing?.let { RecurrenceType.fromName(it.recurrence) } ?: RecurrenceType.NONE) }
    var receiptUri by remember { mutableStateOf(existing?.receiptUri) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filteredCategories = remember(txType, data.categories) {
        data.categories.filter { it.type == "BOTH" || it.type == txType.name }
    }

    LaunchedEffect(data.accounts) {
        if (selectedAccountId == 0L && data.accounts.isNotEmpty()) {
            selectedAccountId = data.accounts.first().id
        }
        if (selectedToAccountId == null && data.accounts.size > 1) {
            selectedToAccountId = data.accounts.firstOrNull { it.id != selectedAccountId }?.id
        }
    }

    LaunchedEffect(filteredCategories) {
        if (txType != TransactionType.TRANSFER &&
            (selectedCategoryId == null || filteredCategories.none { it.id == selectedCategoryId })
        ) {
            selectedCategoryId = filteredCategories.firstOrNull()?.id
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                receiptUri = onCopyReceipt(context, uri)
            }
        }
    }

    val parsedAmount = PersianFormat.parseLongInput(amountRaw)

    Scaffold(
        topBar = {
            TarazinoSubTopBar(
                title = when {
                    existing != null -> "ویرایش تراکنش"
                    txType == TransactionType.INCOME -> "ثبت درآمد"
                    txType == TransactionType.EXPENSE -> "ثبت هزینه"
                    else -> "انتقال وجه"
                },
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (data.accounts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "ابتدا یک حساب بانکی یا کیف پول بسازید",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onOpenAccounts) {
                            Text("رفتن به مدیریت حساب‌ها")
                        }
                    }
                }
            }

            // Transaction Type Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.TRANSFER)
                options.forEachIndexed { idx, t ->
                    SegmentedButton(
                        selected = txType == t,
                        onClick = { txType = t },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size)
                    ) {
                        Text(t.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Amount Input
            OutlinedTextField(
                value = amountRaw,
                onValueChange = { amountRaw = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                label = { Text("مبلغ (تومان)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                supportingText = {
                    if (parsedAmount != null && parsedAmount > 0L) {
                        Text(PersianFormat.formatToman(parsedAmount))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Title Input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (txType == TransactionType.TRANSFER) "عنوان انتقال (مثلاً انتقال به پس‌انداز)" else "عنوان تراکنش") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                shape = MaterialTheme.shapes.medium
            )

            // Source Account Picker
            var accExpanded by remember { mutableStateOf(false) }
            val currentAcc = data.accountsWithBalances.firstOrNull { it.id == selectedAccountId }
            ExposedDropdownMenuBox(
                expanded = accExpanded,
                onExpandedChange = { accExpanded = it }
            ) {
                OutlinedTextField(
                    value = currentAcc?.let { "${it.name} (${PersianFormat.formatToman(it.currentBalance)})" } ?: "انتخاب حساب",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (txType == TransactionType.TRANSFER) "از حساب (مبدأ)" else "حساب مرتبط") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                    data.accountsWithBalances.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("${acc.name} — ${PersianFormat.formatToman(acc.currentBalance)}") },
                            onClick = {
                                selectedAccountId = acc.id
                                if (selectedToAccountId == acc.id) {
                                    selectedToAccountId = data.accounts.firstOrNull { it.id != acc.id }?.id
                                }
                                accExpanded = false
                            }
                        )
                    }
                }
            }

            // Destination Account Picker for Transfer
            if (txType == TransactionType.TRANSFER) {
                var toExpanded by remember { mutableStateOf(false) }
                val destAcc = data.accountsWithBalances.firstOrNull { it.id == selectedToAccountId }
                ExposedDropdownMenuBox(
                    expanded = toExpanded,
                    onExpandedChange = { toExpanded = it }
                ) {
                    OutlinedTextField(
                        value = destAcc?.let { "${it.name} (${PersianFormat.formatToman(it.currentBalance)})" } ?: "انتخاب حساب مقصد",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("به حساب (مقصد)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = MaterialTheme.shapes.medium
                    )
                    ExposedDropdownMenu(expanded = toExpanded, onDismissRequest = { toExpanded = false }) {
                        data.accountsWithBalances.filter { it.id != selectedAccountId }.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.name} — ${PersianFormat.formatToman(acc.currentBalance)}") },
                                onClick = {
                                    selectedToAccountId = acc.id
                                    toExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Category chips for Income/Expense
            if (txType != TransactionType.TRANSFER) {
                Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredCategories.forEach { cat ->
                        val selected = selectedCategoryId == cat.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            leadingIcon = {
                                Icon(
                                    imageVector = categoryIconFor(cat.iconKey),
                                    contentDescription = null,
                                    tint = Color(cat.colorHex),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Jalali Date & Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(selectedDate.formatNumeric())
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .weight(0.75f)
                        .height(50.dp),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(PersianFormat.toPersianDigits("${selectedHour.toString().padStart(2, '0')}:${selectedMinute.toString().padStart(2, '0')}"))
                }
            }

            // Recurrence
            Text("تکرار تراکنش", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecurrenceType.entries.forEach { rec ->
                    FilterChip(
                        selected = recurrence == rec,
                        onClick = { recurrence = rec },
                        label = { Text(rec.label) }
                    )
                }
            }

            // Tags & Description
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("برچسب‌ها (با ویرگول جدا کنید)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("توضیحات") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            // Receipt Image via Zero-Permission Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (receiptUri == null) "افزودن تصویر رسید" else "تغییر تصویر رسید")
                }
                if (receiptUri != null) {
                    IconButton(onClick = { receiptUri = null }) {
                        Icon(Icons.Filled.Close, contentDescription = "حذف تصویر رسید")
                    }
                }
            }
            receiptUri?.let { uriStr ->
                AsyncImage(
                    model = uriStr,
                    contentDescription = "تصویر رسید",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }

            errorMsg?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amount = parsedAmount ?: 0L
                    when {
                        data.accounts.isEmpty() -> errorMsg = "ابتدا یک حساب ایجاد کنید."
                        amount <= 0L -> errorMsg = "لطفاً مبلغ معتبر وارد کنید."
                        txType == TransactionType.TRANSFER && (selectedToAccountId == null || selectedToAccountId == selectedAccountId) ->
                            errorMsg = "لطفاً حساب مقصد متفاوتی انتخاب کنید."
                        else -> {
                            errorMsg = null
                            val finalTitle = title.trim().ifEmpty {
                                if (txType == TransactionType.TRANSFER) "انتقال وجه"
                                else filteredCategories.firstOrNull { it.id == selectedCategoryId }?.name ?: txType.label
                            }
                            val ts = JalaliCalendar.toMillis(selectedDate, selectedHour, selectedMinute)
                            onSave(
                                TransactionEntity(
                                    id = existing?.id ?: 0L,
                                    title = finalTitle,
                                    amount = amount,
                                    type = txType.name,
                                    categoryId = if (txType == TransactionType.TRANSFER) null else selectedCategoryId,
                                    accountId = selectedAccountId,
                                    toAccountId = if (txType == TransactionType.TRANSFER) selectedToAccountId else null,
                                    timestamp = ts,
                                    jalaliYear = selectedDate.year,
                                    jalaliMonth = selectedDate.month,
                                    jalaliDay = selectedDate.day,
                                    description = description.trim(),
                                    receiptUri = receiptUri,
                                    tags = tags.trim(),
                                    recurrence = recurrence.name,
                                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("tx_save_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("ذخیره تراکنش", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                selectedDate = it
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        SimpleTimePickerDialog(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { h, m ->
                selectedHour = h
                selectedMinute = m
                showTimePicker = false
            }
        )
    }
}
