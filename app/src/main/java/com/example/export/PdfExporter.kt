package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.JalaliCalendar
import com.example.core.PersianFormat
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.CategoryBreakdown
import com.example.domain.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates polished Persian RTL PDF financial reports using Android's native
 * PdfDocument + HarfBuzz shaping with the bundled Vazirmatn font and real vector charts.
 */
object PdfExporter {

    private const val PAGE_W = 595 // A4 width in pt
    private const val PAGE_H = 842 // A4 height in pt
    private const val MARGIN = 32f

    suspend fun exportFinancialReport(
        context: Context,
        fileName: String,
        userName: String,
        reportTitle: String,
        rangeLabel: String,
        totalBalance: Long,
        totalIncome: Long,
        totalExpense: Long,
        debtRemaining: Long,
        creditRemaining: Long,
        categories: List<CategoryEntity>,
        categoryBreakdowns: List<CategoryBreakdown>,
        transactions: List<TransactionEntity>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.pdf")

        val typeface: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val doc = PdfDocument()

        val navy = Color.parseColor("#0B1F3A")
        val emerald = Color.parseColor("#10B981")
        val rose = Color.parseColor("#EF4444")
        val slate = Color.parseColor("#475569")
        val lightBg = Color.parseColor("#F1F5F9")
        val borderCol = Color.parseColor("#CBD5E1")

        fun textPaint(size: Float, color: Int, bold: Boolean = false): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
            this.textSize = size
            this.color = color
        }

        fun drawRtlText(canvas: Canvas, text: String, rightX: Float, y: Float, maxWidth: Float, paint: TextPaint) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.toInt().coerceAtLeast(20))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(rightX - maxWidth, y)
            // Align right explicitly for Persian text
            val w = paint.measureText(text)
            if (layout.lineCount == 1) {
                canvas.restore()
                canvas.drawText(text, (rightX - w).coerceAtLeast(rightX - maxWidth), y - paint.ascent(), paint)
            } else {
                layout.draw(canvas)
                canvas.restore()
            }
        }

        // --- Page 1: Cover Header + KPI Cards + Charts ---
        val page1Info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create()
        val page1 = doc.startPage(page1Info)
        val c = page1.canvas
        c.drawColor(Color.WHITE)

        // Header banner
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navy }
        c.drawRoundRect(RectF(MARGIN, MARGIN, PAGE_W - MARGIN, MARGIN + 92f), 14f, 14f, headerPaint)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
        c.drawRoundRect(RectF(PAGE_W - MARGIN - 8f, MARGIN + 16f, PAGE_W - MARGIN, MARGIN + 76f), 4f, 4f, accentPaint)

        drawRtlText(c, "ترازینو | $reportTitle", PAGE_W - MARGIN - 22f, MARGIN + 20f, 340f, textPaint(16f, Color.WHITE, true))
        val ownerText = if (userName.isNotBlank()) "تهیه شده برای: $userName" else "گزارش شخصی و کسب‌وکار"
        drawRtlText(c, ownerText, PAGE_W - MARGIN - 22f, MARGIN + 46f, 340f, textPaint(11f, Color.parseColor("#CBD5E1")))
        drawRtlText(c, "بازه: $rangeLabel  •  تاریخ صدور: ${JalaliCalendar.today().formatFull()}", PAGE_W - MARGIN - 22f, MARGIN + 66f, 440f, textPaint(9.5f, Color.parseColor("#A7F3D0")))

        var y = MARGIN + 112f

        // 4 KPI Cards (2x2 grid)
        val cardW = (PAGE_W - MARGIN * 2 - 12f) / 2f
        val cardH = 62f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lightBg }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderCol
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        data class Kpi(val label: String, val value: String, val color: Int)
        val kpis = listOf(
            Kpi("موجودی کل حساب‌ها", PersianFormat.formatToman(totalBalance), navy),
            Kpi("درآمد بازه انتخابی", PersianFormat.formatToman(totalIncome), emerald),
            Kpi("هزینه بازه انتخابی", PersianFormat.formatToman(totalExpense), rose),
            Kpi("تراز خالص (سود / زیان)", PersianFormat.formatToman(totalIncome - totalExpense), if (totalIncome >= totalExpense) emerald else rose)
        )
        kpis.forEachIndexed { i, kpi ->
            val col = i % 2
            val row = i / 2
            val left = if (col == 0) PAGE_W - MARGIN - cardW else MARGIN
            val top = y + row * (cardH + 10f)
            val rect = RectF(left, top, left + cardW, top + cardH)
            c.drawRoundRect(rect, 10f, 10f, fillPaint)
            c.drawRoundRect(rect, 10f, 10f, strokePaint)
            drawRtlText(c, kpi.label, rect.right - 14f, rect.top + 12f, cardW - 28f, textPaint(9.5f, slate))
            drawRtlText(c, kpi.value, rect.right - 14f, rect.top + 32f, cardW - 28f, textPaint(13f, kpi.color, true))
        }
        y += cardH * 2 + 28f

        // Debt / Credit strip
        val stripRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 40f)
        c.drawRoundRect(stripRect, 8f, 8f, fillPaint)
        drawRtlText(
            c,
            "مانده بدهی: ${PersianFormat.formatToman(debtRemaining)}     |     مانده طلب: ${PersianFormat.formatToman(creditRemaining)}",
            PAGE_W - MARGIN - 16f,
            y + 14f,
            PAGE_W - MARGIN * 2 - 32f,
            textPaint(10f, navy, true)
        )
        y += 58f

        // Bar comparison chart: Income vs Expense
        drawRtlText(c, "مقایسه درآمد و هزینه", PAGE_W - MARGIN, y, 250f, textPaint(12f, navy, true))
        y += 24f
        val chartH = 120f
        val chartRect = RectF(MARGIN, y, PAGE_W - MARGIN, y + chartH)
        c.drawRoundRect(chartRect, 10f, 10f, strokePaint)
        val maxVal = maxOf(totalIncome, totalExpense, 1L).toFloat()
        val barW = 70f
        val baseY = chartRect.bottom - 24f
        val usableH = chartH - 42f

        val incH = (totalIncome / maxVal) * usableH
        val expH = (totalExpense / maxVal) * usableH
        val incPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = emerald }
        val expPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rose }

        val incLeft = chartRect.centerX() + 26f
        c.drawRoundRect(RectF(incLeft, baseY - incH, incLeft + barW, baseY), 6f, 6f, incPaint)
        val expLeft = chartRect.centerX() - 26f - barW
        c.drawRoundRect(RectF(expLeft, baseY - expH, expLeft + barW, baseY), 6f, 6f, expPaint)

        val labelPaint = textPaint(9.5f, slate, true)
        c.drawText("درآمد", incLeft + (barW - labelPaint.measureText("درآمد")) / 2f, chartRect.bottom - 8f, labelPaint)
        c.drawText("هزینه", expLeft + (barW - labelPaint.measureText("هزینه")) / 2f, chartRect.bottom - 8f, labelPaint)

        val valPaint = textPaint(9f, navy)
        val incStr = PersianFormat.formatCompactToman(totalIncome)
        val expStr = PersianFormat.formatCompactToman(totalExpense)
        c.drawText(incStr, incLeft + (barW - valPaint.measureText(incStr)) / 2f, baseY - incH - 5f, valPaint)
        c.drawText(expStr, expLeft + (barW - valPaint.measureText(expStr)) / 2f, baseY - expH - 5f, valPaint)

        y += chartH + 22f

        // Expense Breakdown Horizontal Bars + Donut
        drawRtlText(c, "تفکیک هزینه‌ها بر اساس دسته‌بندی", PAGE_W - MARGIN, y, 280f, textPaint(12f, navy, true))
        y += 22f
        if (categoryBreakdowns.isEmpty()) {
            drawRtlText(c, "در این بازه هزینه‌ای ثبت نشده است.", PAGE_W - MARGIN, y + 10f, 300f, textPaint(10f, slate))
            y += 40f
        } else {
            val donutSize = 110f
            val donutRect = RectF(MARGIN + 10f, y, MARGIN + 10f + donutSize, y + donutSize)
            var startAngle = -90f
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 24f
            }
            val topCats = categoryBreakdowns.take(6)
            topCats.forEach { cat ->
                arcPaint.color = cat.colorHex.toInt()
                val sweep = (cat.percentage / 100f) * 360f
                c.drawArc(
                    RectF(donutRect.left + 12f, donutRect.top + 12f, donutRect.right - 12f, donutRect.bottom - 12f),
                    startAngle,
                    sweep,
                    false,
                    arcPaint
                )
                startAngle += sweep
            }

            var rowY = y + 4f
            topCats.forEach { cat ->
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cat.colorHex.toInt() }
                c.drawCircle(PAGE_W - MARGIN - 6f, rowY + 6f, 4.5f, dotPaint)
                drawRtlText(c, cat.categoryName, PAGE_W - MARGIN - 18f, rowY, 140f, textPaint(10f, navy, true))
                drawRtlText(
                    c,
                    "${PersianFormat.formatToman(cat.amount)} (${PersianFormat.formatPercent(cat.percentage.toDouble())})",
                    PAGE_W - MARGIN - 155f,
                    rowY,
                    180f,
                    textPaint(9.5f, slate)
                )
                rowY += 20f
            }
            y += maxOf(donutSize + 12f, topCats.size * 20f + 16f)
        }

        // Footer page 1
        drawRtlText(c, "تولیدشده توسط اپلیکیشن حسابداری هوشمند ترازینو  •  صفحه ۱", PAGE_W - MARGIN, PAGE_H - 22f, 480f, textPaint(8.5f, slate))
        doc.finishPage(page1)

        // --- Page 2+: Transactions Table ---
        val catMap = categories.associateBy { it.id }
        val maxRowsPerPage = 24
        val chunks = if (transactions.isEmpty()) listOf(emptyList()) else transactions.chunked(maxRowsPerPage)
        chunks.forEachIndexed { pIdx, chunk ->
            val pNum = pIdx + 2
            val pInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pNum).create()
            val page = doc.startPage(pInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            drawRtlText(canvas, "فهرست تراکنش‌ها ($rangeLabel)", PAGE_W - MARGIN, MARGIN, 400f, textPaint(13f, navy, true))
            var ty = MARGIN + 26f

            // Table header
            canvas.drawRoundRect(RectF(MARGIN, ty, PAGE_W - MARGIN, ty + 26f), 6f, 6f, headerPaint)
            val hp = textPaint(9.5f, Color.WHITE, true)
            drawRtlText(canvas, "عنوان", PAGE_W - MARGIN - 10f, ty + 8f, 160f, hp)
            drawRtlText(canvas, "دسته‌بندی", PAGE_W - MARGIN - 175f, ty + 8f, 85f, hp)
            drawRtlText(canvas, "نوع", PAGE_W - MARGIN - 265f, ty + 8f, 60f, hp)
            drawRtlText(canvas, "تاریخ", PAGE_W - MARGIN - 335f, ty + 8f, 80f, hp)
            drawRtlText(canvas, "مبلغ (تومان)", PAGE_W - MARGIN - 420f, ty + 8f, 100f, hp)
            ty += 28f

            if (chunk.isEmpty()) {
                drawRtlText(canvas, "تراکنشی در این بازه ثبت نشده است.", PAGE_W - MARGIN - 10f, ty + 14f, 300f, textPaint(10f, slate))
            } else {
                chunk.forEachIndexed { rIdx, tx ->
                    if (rIdx % 2 == 1) {
                        canvas.drawRect(RectF(MARGIN, ty, PAGE_W - MARGIN, ty + 24f), fillPaint)
                    }
                    val typeEnum = TransactionType.fromName(tx.type)
                    val amtColor = when (typeEnum) {
                        TransactionType.INCOME -> emerald
                        TransactionType.EXPENSE -> rose
                        TransactionType.TRANSFER -> navy
                    }
                    val rp = textPaint(9f, navy)
                    drawRtlText(canvas, tx.title.take(22), PAGE_W - MARGIN - 10f, ty + 7f, 160f, rp)
                    drawRtlText(canvas, (tx.categoryId?.let { catMap[it]?.name } ?: "انتقال").take(14), PAGE_W - MARGIN - 175f, ty + 7f, 85f, textPaint(8.5f, slate))
                    drawRtlText(canvas, typeEnum.label, PAGE_W - MARGIN - 265f, ty + 7f, 60f, textPaint(8.5f, amtColor, true))
                    drawRtlText(canvas, JalaliCalendar.fromTimestamp(tx.timestamp).formatNumeric(), PAGE_W - MARGIN - 335f, ty + 7f, 80f, textPaint(8.5f, slate))
                    drawRtlText(canvas, PersianFormat.formatGrouped(tx.amount), PAGE_W - MARGIN - 420f, ty + 7f, 100f, textPaint(9f, amtColor, true))
                    ty += 24f
                }
            }

            drawRtlText(
                canvas,
                "تولیدشده توسط اپلیکیشن حسابداری هوشمند ترازینو  •  صفحه ${PersianFormat.toPersianDigits(pNum)}",
                PAGE_W - MARGIN,
                PAGE_H - 22f,
                480f,
                textPaint(8.5f, slate)
            )
            doc.finishPage(page)
        }

        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        file
    }
}
