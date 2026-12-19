package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.domain.RecurrenceType
import com.example.domain.TransactionType
import com.example.export.ShareHelper
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData
import com.example.ui.theme.TarazinoThemeExtras

@Composable
fun TransactionDetailScreen(
    data: MainUiData,
    transactionId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    val sem = TarazinoThemeExtras.colors
    val tx = data.transactions.firstOrNull { it.id == transactionId }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TarazinoSubTopBar(
                title = "جزئیات تراکنش",
                onBack = onBack,
                actions = {
                    if (tx != null) {
                        IconButton(onClick = { onEdit(tx.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = sem.expense)
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (tx == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("تراکنش مورد نظر یافت نشد.")
            }
            return@Scaffold
        }

        val cat = tx.categoryId?.let { id -> data.categories.firstOrNull { it.id == id } }
        val acc = data.accountsWithBalances.firstOrNull { it.id == tx.accountId }
        val destAcc = tx.toAccountId?.let { id -> data.accountsWithBalances.firstOrNull { it.id == id } }
        val type = TransactionType.fromName(tx.type)
        val amtColor = when (type) {
            TransactionType.INCOME -> sem.income
            TransactionType.EXPENSE -> sem.expense
            TransactionType.TRANSFER -> MaterialTheme.colorScheme.primary
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TarazinoCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CategoryIconBadge(
                        iconKey = cat?.iconKey ?: "transfer",
                        colorHex = cat?.colorHex ?: 0xFF0B1F3A,
                        sizeDp = 64
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(tx.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = PersianFormat.formatToman(tx.amount),
                        style = MaterialTheme.typography.displaySmall,
                        color = amtColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(type.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TarazinoCard {
                DetailRow("دسته‌بندی", cat?.name ?: if (type == TransactionType.TRANSFER) "انتقال بین حساب" else "—")
                DetailRow("حساب مبدأ", acc?.name ?: "—")
                if (destAcc != null) DetailRow("حساب مقصد", destAcc.name)
                DetailRow("تاریخ شمسی", JalaliCalendar.formatDateTimeWithDay(tx.timestamp))
                DetailRow("ساعت", JalaliCalendar.formatTime(tx.timestamp))
                DetailRow("تکرار", RecurrenceType.fromName(tx.recurrence).label)
                if (tx.tags.isNotBlank()) DetailRow("برچسب‌ها", tx.tags)
                if (tx.description.isNotBlank()) DetailRow("توضیحات", tx.description)
            }

            tx.receiptUri?.let { uri ->
                TarazinoCard {
                    Text("تصویر رسید", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = uri,
                        contentDescription = "تصویر رسید تراکنش",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val summary = buildString {
                            appendLine("🧾 رسید تراکنش ترازینو")
                            appendLine("عنوان: ${tx.title}")
                            appendLine("نوع: ${type.label}")
                            appendLine("مبلغ: ${PersianFormat.formatToman(tx.amount)}")
                            appendLine("تاریخ: ${JalaliCalendar.fromTimestamp(tx.timestamp).formatFull()} - ${JalaliCalendar.formatTime(tx.timestamp)}")
                            if (acc != null) appendLine("حساب: ${acc.name}")
                            if (tx.description.isNotBlank()) appendLine("توضیحات: ${tx.description}")
                        }
                        ShareHelper.shareText(context, summary, "اشتراک‌گذاری تراکنش")
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اشتراک‌گذاری")
                }
                Button(
                    onClick = { onEdit(tx.id) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ویرایش")
                }
            }
        }
    }

    if (showDeleteConfirm && tx != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف تراکنش") },
            text = { Text("آیا از حذف تراکنش «${tx.title}» اطمینان دارید؟") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(tx.id)
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
