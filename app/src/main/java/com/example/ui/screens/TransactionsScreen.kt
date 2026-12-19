package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.domain.TransactionType
import com.example.ui.components.EmptyStateView
import com.example.ui.state.MainUiData

@Composable
fun TransactionsScreen(
    data: MainUiData,
    onAddTransaction: (TransactionType) -> Unit,
    onOpenDetail: (Long) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TransactionType?>(null) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var onlyCurrentMonth by remember { mutableStateOf(false) }

    val catMap = remember(data.categories) { data.categories.associateBy { it.id } }
    val accMap = remember(data.accountsWithBalances) { data.accountsWithBalances.associateBy { it.id } }

    val filtered = remember(data.transactions, searchQuery, selectedType, selectedCategoryId, onlyCurrentMonth) {
        data.transactions.filter { tx ->
            val matchType = selectedType == null || tx.type == selectedType!!.name
            val matchCat = selectedCategoryId == null || tx.categoryId == selectedCategoryId
            val matchMonth = !onlyCurrentMonth || (tx.jalaliYear == data.today.year && tx.jalaliMonth == data.today.month)
            val matchQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.description.contains(searchQuery, ignoreCase = true) ||
                tx.tags.contains(searchQuery, ignoreCase = true)
            matchType && matchCat && matchMonth && matchQuery
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { JalaliCalendar.fromTimestamp(it.timestamp).formatFull() }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddTransaction(TransactionType.EXPENSE) },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_transaction_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "ثبت تراکنش جدید")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "تراکنش‌ها (${PersianFormat.toPersianDigits(filtered.size)})",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جست‌وجو در عنوان، توضیحات یا برچسب...") },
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
                    FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("همه انواع") })
                    TransactionType.entries.forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.label) })
                    }
                    FilterChip(selected = onlyCurrentMonth, onClick = { onlyCurrentMonth = !onlyCurrentMonth }, label = { Text("فقط ماه جاری") })
                }
            }

            if (data.categories.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(selected = selectedCategoryId == null, onClick = { selectedCategoryId = null }, label = { Text("همه دسته‌ها") })
                        data.categories.forEach { cat ->
                            FilterChip(selected = selectedCategoryId == cat.id, onClick = { selectedCategoryId = cat.id }, label = { Text(cat.name) })
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Filled.ReceiptLong,
                        title = "تراکنشی پیدا نشد",
                        subtitle = "فیلترها را تغییر دهید یا تراکنش جدیدی ثبت کنید.",
                        actionLabel = "ثبت تراکنش",
                        onAction = { onAddTransaction(TransactionType.EXPENSE) }
                    )
                }
            } else {
                grouped.forEach { (dateLabel, itemsForDate) ->
                    item(key = "hdr_$dateLabel") {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(itemsForDate, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            categoryName = tx.categoryId?.let { catMap[it]?.name } ?: "انتقال وجه",
                            categoryIconKey = tx.categoryId?.let { catMap[it]?.iconKey } ?: "transfer",
                            categoryColorHex = tx.categoryId?.let { catMap[it]?.colorHex } ?: 0xFF0B1F3A,
                            accountName = accMap[tx.accountId]?.name ?: "",
                            showAmounts = data.prefs.showPrivacyAmounts,
                            onClick = { onOpenDetail(tx.id) }
                        )
                    }
                }
            }
        }
    }
}
