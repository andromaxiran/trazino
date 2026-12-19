package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormat
import com.example.export.ShareHelper
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun BackupRestoreScreen(
    data: MainUiData,
    onBack: () -> Unit,
    onCreateBackupJson: suspend () -> String,
    onRestoreBackupJson: (String, (Result<String>) -> Unit) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf<String?>(null) }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onCreateBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    statusText = "نسخه پشتیبان با موفقیت در فایل انتخابی ذخیره شد."
                    onMessage(statusText!!)
                }.onFailure {
                    statusText = "خطا در ذخیره نسخه پشتیبان"
                    onMessage(statusText!!)
                }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalStateException("خواندن فایل ممکن نیست")
                    onRestoreBackupJson(json) { res ->
                        statusText = res.getOrElse { it.message ?: "خطا در بازیابی" }
                    }
                }.onFailure {
                    statusText = "خطا در خواندن فایل پشتیبان"
                    onMessage(statusText!!)
                }
            }
        }
    }

    Scaffold(
        topBar = { TarazinoSubTopBar(title = "پشتیبان‌گیری و بازیابی", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TarazinoCard {
                Text("خلاصه اطلاعات فعلی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "حساب‌ها: ${PersianFormat.toPersianDigits(data.accounts.size)}   •   تراکنش‌ها: ${PersianFormat.toPersianDigits(data.transactions.size)}   •   بدهی/طلب: ${PersianFormat.toPersianDigits(data.debts.size)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TarazinoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("تهیه نسخه پشتیبان محلی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("خروجی JSON شامل حساب‌ها، تراکنش‌ها، دسته‌بندی‌ها، بودجه‌ها و بدهی‌ها", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { saveBackupLauncher.launch("tarazino_backup_${System.currentTimeMillis()}.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره فایل")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onCreateBackupJson()
                                val dir = File(context.filesDir, "backups").apply { mkdirs() }
                                val f = File(dir, "tarazino_backup_${System.currentTimeMillis()}.json")
                                f.writeText(json, Charsets.UTF_8)
                                ShareHelper.shareFile(context, f, "application/json", "اشتراک‌گذاری نسخه پشتیبان")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اشتراک‌گذاری")
                    }
                }
            }

            TarazinoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("بازیابی از نسخه پشتیبان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("انتخاب فایل JSON تهیه‌شده در ترازینو. اطلاعات فعلی با فایل انتخابی جایگزین می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("انتخاب فایل پشتیبان و بازیابی")
                }
            }

            statusText?.let {
                TarazinoCard {
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
