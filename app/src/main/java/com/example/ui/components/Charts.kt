package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.PersianFormat
import com.example.domain.BudgetAlertLevel
import com.example.domain.CategoryBreakdown
import com.example.domain.MonthlyCashflowPoint
import com.example.ui.theme.TarazinoThemeExtras

@Composable
fun IncomeExpenseBarChart(
    points: List<MonthlyCashflowPoint>,
    modifier: Modifier = Modifier,
    heightDp: Int = 190
) {
    val sem = TarazinoThemeExtras.colors
    val outline = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedIdx by remember { mutableIntStateOf(-1) }

    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedIdx in points.indices) {
            val pt = points[selectedIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(pt.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    "درآمد: ${PersianFormat.formatCompactToman(pt.income)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.income
                )
                Text(
                    "هزینه: ${PersianFormat.formatCompactToman(pt.expense)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = sem.expense
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty()) {
                            val groupW = size.width.toFloat() / points.size
                            val idx = (offset.x / groupW).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = if (selectedIdx == idx) -1 else idx
                        }
                    }
                }
        ) {
            if (points.isEmpty()) return@Canvas
            val bottomLabelH = 26.dp.toPx()
            val chartH = size.height - bottomLabelH - 8.dp.toPx()

            // Grid lines
            for (g in 0..3) {
                val y = 4.dp.toPx() + (chartH / 3f) * g
                drawLine(
                    color = outline.copy(alpha = 0.7f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val groupW = size.width / points.size
            val barW = (groupW * 0.28f).coerceIn(6.dp.toPx(), 20.dp.toPx())
            val gap = 4.dp.toPx()

            val paint = Paint().apply {
                isAntiAlias = true
                textSize = 10.dp.toPx()
                color = android.graphics.Color.argb(
                    (labelColor.alpha * 255).toInt(),
                    (labelColor.red * 255).toInt(),
                    (labelColor.green * 255).toInt(),
                    (labelColor.blue * 255).toInt()
                )
                textAlign = Paint.Align.CENTER
            }

            points.forEachIndexed { idx, pt ->
                val centerX = groupW * idx + groupW / 2f
                val isSelected = idx == selectedIdx
                if (isSelected) {
                    drawRoundRect(
                        color = sem.income.copy(alpha = 0.08f),
                        topLeft = Offset(groupW * idx + 4.dp.toPx(), 0f),
                        size = Size(groupW - 8.dp.toPx(), size.height - bottomLabelH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }

                val incH = (pt.income.toFloat() / maxVal.toFloat()) * chartH
                val expH = (pt.expense.toFloat() / maxVal.toFloat()) * chartH
                val baseY = chartH + 4.dp.toPx()

                // Income bar
                if (pt.income > 0L) {
                    drawRoundRect(
                        color = sem.income,
                        topLeft = Offset(centerX + gap / 2f, baseY - incH.coerceAtLeast(3.dp.toPx())),
                        size = Size(barW, incH.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
                // Expense bar
                if (pt.expense > 0L) {
                    drawRoundRect(
                        color = sem.expense,
                        topLeft = Offset(centerX - barW - gap / 2f, baseY - expH.coerceAtLeast(3.dp.toPx())),
                        size = Size(barW, expH.coerceAtLeast(3.dp.toPx())),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }

                drawContext.canvas.nativeCanvas.drawText(
                    pt.label,
                    centerX,
                    size.height - 6.dp.toPx(),
                    paint
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = sem.income, label = "درآمد")
            Spacer(Modifier.width(18.dp))
            LegendDot(color = sem.expense, label = "هزینه")
        }
    }
}

@Composable
fun CashflowLineChart(
    points: List<MonthlyCashflowPoint>,
    modifier: Modifier = Modifier,
    heightDp: Int = 150
) {
    val sem = TarazinoThemeExtras.colors
    val outline = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val netValues = remember(points) { points.map { it.income - it.expense } }
    val minVal = remember(netValues) { minOf(0L, netValues.minOrNull() ?: 0L) }
    val maxVal = remember(netValues) { maxOf(1L, netValues.maxOrNull() ?: 1L) }
    val span = (maxVal - minVal).coerceAtLeast(1L).toFloat()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
    ) {
        if (points.size < 2) return@Canvas
        val bottomH = 22.dp.toPx()
        val topPad = 12.dp.toPx()
        val usableH = size.height - bottomH - topPad
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        // Zero baseline
        val zeroY = topPad + usableH * (1f - ((0L - minVal).toFloat() / span))
        drawLine(
            color = outline,
            start = Offset(0f, zeroY),
            end = Offset(size.width, zeroY),
            strokeWidth = 1.dp.toPx()
        )

        val linePath = Path()
        val fillPath = Path()
        val coords = points.mapIndexed { idx, _ ->
            val x = idx * stepX
            val y = topPad + usableH * (1f - ((netValues[idx] - minVal).toFloat() / span))
            Offset(x, y)
        }

        linePath.moveTo(coords.first().x, coords.first().y)
        fillPath.moveTo(coords.first().x, zeroY)
        fillPath.lineTo(coords.first().x, coords.first().y)

        for (i in 1 until coords.size) {
            val prev = coords[i - 1]
            val cur = coords[i]
            val midX = (prev.x + cur.x) / 2f
            linePath.cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            fillPath.cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
        }
        fillPath.lineTo(coords.last().x, zeroY)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(sem.income.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = sem.income,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        val paint = Paint().apply {
            isAntiAlias = true
            textSize = 9.5.dp.toPx()
            color = android.graphics.Color.argb(
                (labelColor.alpha * 255).toInt(),
                (labelColor.red * 255).toInt(),
                (labelColor.green * 255).toInt(),
                (labelColor.blue * 255).toInt()
            )
            textAlign = Paint.Align.CENTER
        }

        coords.forEachIndexed { idx, pt ->
            drawCircle(
                color = if (netValues[idx] >= 0L) sem.income else sem.expense,
                radius = 4.dp.toPx(),
                center = pt
            )
            val tx = pt.x.coerceIn(18.dp.toPx(), size.width - 18.dp.toPx())
            drawContext.canvas.nativeCanvas.drawText(
                points[idx].label,
                tx,
                size.height - 4.dp.toPx(),
                paint
            )
        }
    }
}

@Composable
fun ExpenseDonutChart(
    items: List<CategoryBreakdown>,
    modifier: Modifier = Modifier,
    diameterDp: Int = 148
) {
    val total = remember(items) { items.sumOf { it.amount } }
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(diameterDp.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(diameterDp.dp)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                if (items.isEmpty() || total <= 0L) {
                    drawArc(
                        color = surfaceColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    var start = -90f
                    items.forEach { cat ->
                        val sweep = (cat.percentage / 100f) * 360f
                        drawArc(
                            color = Color(cat.colorHex),
                            startAngle = start,
                            sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "مجموع هزینه",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    PersianFormat.formatCompactToman(total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.take(5).forEach { cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(cat.colorHex))
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            cat.categoryName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        PersianFormat.formatPercent(cat.percentage.toDouble()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetProgressBar(
    ratio: Float,
    state: BudgetAlertLevel,
    modifier: Modifier = Modifier
) {
    val sem = TarazinoThemeExtras.colors
    val color = when (state) {
        BudgetAlertLevel.EXCEEDED -> sem.expense
        BudgetAlertLevel.NEAR_LIMIT -> sem.warning
        BudgetAlertLevel.NORMAL -> sem.income
    }
    LinearProgressIndicator(
        progress = { ratio.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(CircleShape),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Renders a shareable PNG bitmap of the Income/Expense summary chart with Persian text.
 */
fun renderReportChartBitmap(
    context: android.content.Context,
    title: String,
    points: List<MonthlyCashflowPoint>,
    totalIncome: Long,
    totalExpense: Long
): Bitmap {
    val w = 1080
    val h = 720
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val tf = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT

    c.drawColor(android.graphics.Color.parseColor("#0B1F3A"))
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#132A4A") }
    c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 32f, 32f, cardPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        typeface = Typeface.create(tf, Typeface.BOLD)
        textSize = 40f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText("ترازینو | $title", w - 80f, 118f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#A7F3D0")
        typeface = tf
        textSize = 26f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText(
        "درآمد: ${PersianFormat.formatToman(totalIncome)}   •   هزینه: ${PersianFormat.formatToman(totalExpense)}",
        w - 80f,
        166f,
        subPaint
    )

    val chartTop = 220f
    val chartBottom = 590f
    val chartH = chartBottom - chartTop
    val safePoints = if (points.isEmpty()) listOf(MonthlyCashflowPoint("دوره", 1405, 1, totalIncome, totalExpense)) else points
    val maxVal = safePoints.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
    val groupW = (w - 160f) / safePoints.size
    val barW = (groupW * 0.28f).coerceIn(14f, 46f)
    val incPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#10B981") }
    val expPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#FB7185") }
    val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#CBD5E1")
        typeface = tf
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    safePoints.forEachIndexed { idx, pt ->
        val cx = 80f + groupW * idx + groupW / 2f
        val ih = (pt.income.toFloat() / maxVal) * chartH
        val eh = (pt.expense.toFloat() / maxVal) * chartH
        c.drawRoundRect(RectF(cx + 6f, chartBottom - ih, cx + 6f + barW, chartBottom), 8f, 8f, incPaint)
        c.drawRoundRect(RectF(cx - 6f - barW, chartBottom - eh, cx - 6f, chartBottom), 8f, 8f, expPaint)
        c.drawText(pt.label, cx, chartBottom + 36f, lblPaint)
    }

    return bmp
}
