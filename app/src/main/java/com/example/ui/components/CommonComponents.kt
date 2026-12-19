package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormat
import com.example.domain.AccountType
import com.example.domain.InsightSeverity
import com.example.ui.theme.TarazinoThemeExtras

fun categoryIconFor(key: String): ImageVector = when (key) {
    "restaurant" -> Icons.Filled.Restaurant
    "home" -> Icons.Filled.Home
    "directions_car" -> Icons.Filled.DirectionsCar
    "medical_services" -> Icons.Filled.MedicalServices
    "shopping_bag" -> Icons.Filled.ShoppingBag
    "payments" -> Icons.Filled.Payments
    "storefront" -> Icons.Filled.Storefront
    "trending_up" -> Icons.AutoMirrored.Filled.TrendingUp
    "school" -> Icons.Filled.School
    "sports_esports" -> Icons.Filled.SportsEsports
    "receipt_long" -> Icons.Filled.ReceiptLong
    "account_balance_wallet" -> Icons.Filled.AccountBalanceWallet
    "transfer" -> Icons.Filled.SwapHoriz
    else -> Icons.Filled.Category
}

fun accountIconFor(type: AccountType): ImageVector = when (type) {
    AccountType.BANK -> Icons.Filled.AccountBalance
    AccountType.CASH -> Icons.Filled.Wallet
    AccountType.CARD -> Icons.Filled.CreditCard
    AccountType.SAVINGS -> Icons.Filled.Savings
    AccountType.FX -> Icons.Filled.AttachMoney
    AccountType.INVESTMENT -> Icons.AutoMirrored.Filled.TrendingUp
}

val categoryIconChoices = listOf(
    "restaurant" to "خوراک",
    "home" to "مسکن",
    "directions_car" to "حمل‌ونقل",
    "medical_services" to "درمان",
    "shopping_bag" to "خرید",
    "payments" to "حقوق",
    "storefront" to "فروش",
    "trending_up" to "سرمایه‌گذاری",
    "school" to "آموزش",
    "sports_esports" to "تفریح",
    "receipt_long" to "قبوض",
    "category" to "سایر"
)

val presetColorPalette = listOf(
    0xFF0B1F3A, 0xFF10B981, 0xFF059669, 0xFF0891B2,
    0xFF2563EB, 0xFF4F46E5, 0xFF9333EA, 0xFFEC4899,
    0xFFE11D48, 0xFFEA580C, 0xFFD97706, 0xFF475569
)

@Composable
fun TarazinoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val border = BorderStroke(1.dp, TarazinoThemeExtras.colors.cardBorder.copy(alpha = 0.7f))
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun HeroGradientBox(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = TarazinoThemeExtras.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.heroStart, colors.heroEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(content = content)
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    colorHex: Long,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val tint = Color(colorHex)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = categoryIconFor(iconKey),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.5f).dp)
        )
    }
}

@Composable
fun AccountIconBadge(
    type: AccountType,
    colorHex: Long,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val tint = Color(colorHex)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = accountIconFor(type),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.5f).dp)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    severity: InsightSeverity,
    modifier: Modifier = Modifier
) {
    val sem = TarazinoThemeExtras.colors
    val (bg, fg) = when (severity) {
        InsightSeverity.POSITIVE -> sem.incomeContainer to sem.income
        InsightSeverity.WARNING -> sem.warningContainer to sem.warning
        InsightSeverity.CRITICAL -> sem.expenseContainer to sem.expense
        InsightSeverity.INFO -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.testTag("empty_state_action")
            ) {
                Text(actionLabel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarazinoSubTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت"
                )
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun FormattedTomanText(
    amount: Long,
    showAmounts: Boolean = true,
    showUnit: Boolean = true,
    prefix: String = "",
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
    maxLines: Int = 1
) {
    val text = if (showAmounts) {
        prefix + PersianFormat.formatToman(amount, showUnit = showUnit)
    } else {
        "••••••"
    }
    Text(
        text = text,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun DemoModeBanner(
    onSwitchClean: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = TarazinoThemeExtras.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = sem.warningContainer,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "حالت نمایشی (Demo) فعال است",
                style = MaterialTheme.typography.labelMedium,
                color = sem.warning,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "شروع با داده واقعی",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchClean)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
