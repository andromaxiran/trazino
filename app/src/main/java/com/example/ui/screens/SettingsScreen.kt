package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.SecurityHelper
import com.example.domain.DashboardWidgets
import com.example.domain.ThemeMode
import com.example.ui.components.TarazinoCard
import com.example.ui.components.TarazinoSubTopBar
import com.example.ui.state.MainUiData

@Composable
fun SettingsScreen(
    data: MainUiData,
    onBack: () -> Unit,
    onSetUserName: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onSetBiometric: (Boolean) -> Unit,
    onUpdateWidgets: (DashboardWidgets) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenBackup: () -> Unit,
    onLoadDemo: () -> Unit,
    onWipeAll: () -> Unit
) {
    val context = LocalContext.current
    val bioAvailable = remember { SecurityHelper.isBiometricAvailable(context) }

    var nameInput by remember(data.prefs.userName) { mutableStateOf(data.prefs.userName) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TarazinoSubTopBar(title = "تنظیمات و امنیت", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile
            TarazinoCard {
                Text("پروفایل کاربر", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("نام در داشبورد و گزارش PDF") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onSetUserName(nameInput) }) {
                        Text("ثبت")
                    }
                }
            }

            // Theme Mode
            TarazinoCard {
                Text("ظاهر برنامه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = data.prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size)
                        ) {
                            Text(mode.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Security
            TarazinoCard {
                Text("امنیت و حریم خصوصی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("قفل برنامه با رمز ۴ رقمی (PIN)", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = data.prefs.isPinEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showPinDialog = true else onClearPin()
                        }
                    )
                }
                if (data.prefs.isPinEnabled && bioAvailable) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text("ورود با اثر انگشت / بیومتریک", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = data.prefs.biometricEnabled,
                            onCheckedChange = onSetBiometric
                        )
                    }
                }
            }

            // Dashboard Customization
            TarazinoCard {
                Text("شخصی‌سازی داشبورد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val w = data.prefs.widgets
                WidgetToggleRow("نمایش نمودارها", w.showCharts) { onUpdateWidgets(w.copy(showCharts = it)) }
                WidgetToggleRow("نمایش هشدارهای مالی", w.showAlerts) { onUpdateWidgets(w.copy(showAlerts = it)) }
                WidgetToggleRow("نمایش خلاصه بدهی و طلب", w.showDebts) { onUpdateWidgets(w.copy(showDebts = it)) }
                WidgetToggleRow("نمایش دکمه‌های ثبت سریع", w.showQuickActions) { onUpdateWidgets(w.copy(showQuickActions = it)) }
                WidgetToggleRow("نمایش آخرین تراکنش‌ها", w.showRecentTransactions) { onUpdateWidgets(w.copy(showRecentTransactions = it)) }
            }

            // Modules Links
            TarazinoCard {
                Text("ابزارهای مدیریتی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                SettingsNavRow("مدیریت دسته‌بندی‌ها", Icons.Filled.Category, onOpenCategories)
                SettingsNavRow("بودجه‌بندی ماهانه", Icons.Filled.PieChart, onOpenBudget)
                SettingsNavRow("مدیریت بدهی و طلب", Icons.Filled.Handshake, onOpenDebts)
                SettingsNavRow("خروجی Excel و PDF", Icons.Filled.Download, onOpenExport)
                SettingsNavRow("پشتیبان‌گیری و بازیابی", Icons.Filled.Backup, onOpenBackup)
            }

            // Demo & Wipe
            TarazinoCard {
                Text("مدیریت داده‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                SettingsNavRow("بارگذاری داده‌های نمونه (حالت Demo)", Icons.Filled.PlayArrow, onLoadDemo)
                SettingsNavRow("حذف امن تمام اطلاعات", Icons.Filled.DeleteForever) { showWipeDialog = true }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "ترازینو نسخه ۱.۰ — تمام اطلاعات به‌صورت محلی روی دستگاه ذخیره می‌شوند و بدون رضایت شما به هیچ سروری ارسال نمی‌گردند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("تنظیم رمز ۴ رقمی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4) pin1 = it.filter(Char::isDigit) },
                        label = { Text("رمز ۴ رقمی جدید") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4) pin2 = it.filter(Char::isDigit) },
                        label = { Text("تکرار رمز عبور") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        pin1.length != 4 -> err = "رمز باید دقیقاً ۴ رقم باشد."
                        pin1 != pin2 -> err = "رمزها یکسان نیستند."
                        else -> {
                            onSetPin(pin1)
                            showPinDialog = false
                        }
                    }
                }) { Text("فعال‌سازی") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("انصراف") }
            }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("حذف امن تمام اطلاعات") },
            text = { Text("تمام حساب‌ها، تراکنش‌ها، بودجه‌ها، بدهی‌ها و تاریخچه مشاور پاک خواهد شد. آیا مطمئن هستید؟") },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    onWipeAll()
                }) {
                    Text("حذف کامل", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun WidgetToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsNavRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
    }
}
