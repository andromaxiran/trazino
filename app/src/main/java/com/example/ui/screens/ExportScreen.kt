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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.export.ShareHelper
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ExportScreen(
    data: MainUiData,
    onBack: () -> Unit,
    onGenerateXlsx: suspend (android.content.Context, Long, Long) -> File,
    onGeneratePdf: suspend (android.content.Context, Long, Long, String) -> File,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var startDate by remember { mutableStateOf(JalaliDate(data.today.year, data.today.month, 1)) }
    var endDate by remember { mutableStateOf(data.today) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val saveXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        val file = pendingSaveFile
        if (uri != null && file != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    onMessage("فایل اکسل ذخیره شد.")
                }.onFailure { onMessage("خطا در ذخیره فایل اکسل") }
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pendingSaveFile
        if (uri != null && file != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    onMessage("فایل PDF ذخیره شد.")
                }.onFailure { onMessage("خطا در ذخیره فایل PDF") }
            }
        }
    }

    val startMs = JalaliCalendar.toStartOfDayMillis(startDate)
    val endMs = JalaliCalendar.toEndOfDayMillis(endDate)
    val rangeLabel = "${startDate.formatNumeric()} تا ${endDate.formatNumeric()}"
    val txCount = data.transactions.count { it.timestamp in startMs..endMs }

    Scaffold(
        topBar = { TarazinoSubTopBar(title = "خروجی Excel و PDF", onBack = onBack) }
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
                Text("انتخاب بازه زمانی گزارش", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("از: ${startDate.formatNumeric()}")
                    }
                    OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تا: ${endDate.formatNumeric()}")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "تعداد تراکنش‌های این بازه: ${PersianFormat.toPersianDigits(txCount)} مورد",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("در حال تولید فایل گزارش...")
                }
            }

            // Excel XLSX Card
            TarazinoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("خروجی اکسل (XLSX)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("۵ شیت راست‌به‌چپ: تراکنش‌ها، حساب‌ها، درآمد و هزینه، بودجه و بدهی‌ها با قابلیت فیلتر", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching {
                                    val f = onGenerateXlsx(context, startMs, endMs)
                                    ShareHelper.shareFile(
                                        context, f,
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "اشتراک‌گذاری گزارش اکسل"
                                    )
                                }.onFailure { onMessage("خطا در تولید اکسل: ${it.message}") }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اشتراک‌گذاری")
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching {
                                    val f = onGenerateXlsx(context, startMs, endMs)
                                    pendingSaveFile = f
                                    saveXlsxLauncher.launch("tarazino_report.xlsx")
                                }.onFailure { onMessage("خطا در تولید اکسل") }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره در دستگاه")
                    }
                }
            }

            // PDF Card
            TarazinoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("خروجی PDF فارسی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("سربرگ اختصاصی با نام کاربر، فونت وزیرمتن، نمودارهای مالی و جدول تراکنش‌های شمسی", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching {
                                    val f = onGeneratePdf(context, startMs, endMs, rangeLabel)
                                    ShareHelper.shareFile(context, f, "application/pdf", "اشتراک‌گذاری گزارش PDF")
                                }.onFailure { onMessage("خطا در تولید PDF: ${it.message}") }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اشتراک‌گذاری")
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching {
                                    val f = onGeneratePdf(context, startMs, endMs, rangeLabel)
                                    pendingSaveFile = f
                                    savePdfLauncher.launch("tarazino_report.pdf")
                                }.onFailure { onMessage("خطا در تولید PDF") }
                                busy = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره در دستگاه")
                    }
                }
            }

            // Text summary sharing
            TarazinoCard {
                Text("اشتراک‌گذاری خلاصه متنی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "مناسب برای ارسال سریع در واتساپ، تلگرام و ایمیل",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val filtered = data.transactions.filter { it.timestamp in startMs..endMs }
                        val inc = filtered.filter { it.type == "INCOME" }.sumOf { it.amount }
                        val exp = filtered.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                        val summary = buildString {
                            appendLine("📘 خلاصه مالی ترازینو ($rangeLabel)")
                            if (data.prefs.userName.isNotBlank()) appendLine("کاربر: ${data.prefs.userName}")
                            appendLine("موجودی کل حساب‌ها: ${PersianFormat.formatToman(data.dashboard.totalBalance)}")
                            appendLine("مجموع درآمد: ${PersianFormat.formatToman(inc)}")
                            appendLine("مجموع هزینه: ${PersianFormat.formatToman(exp)}")
                            appendLine("تراز خالص: ${PersianFormat.formatToman(inc - exp)}")
                            appendLine("مانده بدهی: ${PersianFormat.formatToman(data.dashboard.totalDebtRemaining)}")
                            appendLine("مانده طلب: ${PersianFormat.formatToman(data.dashboard.totalCreditRemaining)}")
                        }
                        ShareHelper.shareText(context, summary)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ارسال خلاصه مالی")
                }
            }
        }
    }

    if (pickStart) {
        JalaliDatePickerDialog(
            initialDate = startDate,
            onDismiss = { pickStart = false },
            onDateSelected = {
                startDate = it
                if (endDate < startDate) endDate = startDate
                pickStart = false
            }
        )
    }

    if (pickEnd) {
        JalaliDatePickerDialog(
            initialDate = endDate,
            onDismiss = { pickEnd = false },
            onDateSelected = {
                endDate = it
                if (startDate > endDate) startDate = endDate
                pickEnd = false
            }
        )
    }
}
