package com.example.export

import android.content.Context
import com.example.core.JalaliCalendar
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AccountWithBalance
import com.example.domain.BudgetStatus
import com.example.domain.DebtDirection
import com.example.domain.RecurrenceType
import com.example.domain.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.xlsx) generator with zero heavy dependencies.
 * Generates genuine Excel workbooks with RTL worksheets, styled Persian headers,
 * numeric currency formatting, and AutoFilter enabled.
 */
object XlsxExporter {

    suspend fun exportWorkbook(
        context: Context,
        fileName: String,
        accounts: List<AccountWithBalance>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetStatus>,
        debts: List<DebtEntity>
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$fileName.xlsx")

        val catMap = categories.associateBy { it.id }
        val accMap = accounts.associateBy { it.id }

        val txRows = mutableListOf<List<XlsxCell>>()
        txRows.add(
            listOf("ردیف", "عنوان", "نوع", "مبلغ (تومان)", "دسته‌بندی", "حساب", "حساب مقصد", "تاریخ شمسی", "ساعت", "تکرار", "برچسب", "توضیحات")
                .map { XlsxCell.text(it, style = 1) }
        )
        transactions.forEachIndexed { idx, tx ->
            val jDate = JalaliCalendar.fromTimestamp(tx.timestamp).formatNumeric()
            val time = JalaliCalendar.formatTime(tx.timestamp)
            txRows.add(
                listOf(
                    XlsxCell.number((idx + 1).toLong(), style = 2),
                    XlsxCell.text(tx.title),
                    XlsxCell.text(TransactionType.fromName(tx.type).label),
                    XlsxCell.number(tx.amount, style = 3),
                    XlsxCell.text(tx.categoryId?.let { catMap[it]?.name } ?: "—"),
                    XlsxCell.text(accMap[tx.accountId]?.name ?: "—"),
                    XlsxCell.text(tx.toAccountId?.let { accMap[it]?.name } ?: "—"),
                    XlsxCell.text(jDate),
                    XlsxCell.text(time),
                    XlsxCell.text(RecurrenceType.fromName(tx.recurrence).label),
                    XlsxCell.text(tx.tags),
                    XlsxCell.text(tx.description)
                )
            )
        }

        val accRows = mutableListOf<List<XlsxCell>>()
        accRows.add(
            listOf("نام حساب", "نوع حساب", "موجودی اولیه", "کل ورودی", "کل خروجی", "موجودی فعلی (تومان)", "تعداد تراکنش", "توضیحات")
                .map { XlsxCell.text(it, style = 1) }
        )
        accounts.forEach { acc ->
            accRows.add(
                listOf(
                    XlsxCell.text(acc.name),
                    XlsxCell.text(acc.type.label),
                    XlsxCell.number(acc.initialBalance, style = 3),
                    XlsxCell.number(acc.totalIn, style = 3),
                    XlsxCell.number(acc.totalOut, style = 3),
                    XlsxCell.number(acc.currentBalance, style = 3),
                    XlsxCell.number(acc.transactionCount.toLong(), style = 2),
                    XlsxCell.text(acc.note)
                )
            )
        }

        val summaryRows = mutableListOf<List<XlsxCell>>()
        summaryRows.add(listOf("شرح شاخص", "مقدار (تومان)").map { XlsxCell.text(it, style = 1) })
        val totalIncome = transactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val totalBalance = accounts.sumOf { it.currentBalance }
        summaryRows.add(listOf(XlsxCell.text("موجودی کل حساب‌ها"), XlsxCell.number(totalBalance, style = 3)))
        summaryRows.add(listOf(XlsxCell.text("مجموع درآمد بازه"), XlsxCell.number(totalIncome, style = 3)))
        summaryRows.add(listOf(XlsxCell.text("مجموع هزینه بازه"), XlsxCell.number(totalExpense, style = 3)))
        summaryRows.add(listOf(XlsxCell.text("تراز خالص (درآمد - هزینه)"), XlsxCell.number(totalIncome - totalExpense, style = 3)))

        val budgetRows = mutableListOf<List<XlsxCell>>()
        budgetRows.add(listOf("بخش بودجه", "سقف بودجه (تومان)", "مبلغ مصرف‌شده", "مانده", "درصد مصرف").map { XlsxCell.text(it, style = 1) })
        budgets.forEach { b ->
            budgetRows.add(
                listOf(
                    XlsxCell.text(b.categoryName),
                    XlsxCell.number(b.limitAmount, style = 3),
                    XlsxCell.number(b.spentAmount, style = 3),
                    XlsxCell.number(b.limitAmount - b.spentAmount, style = 3),
                    XlsxCell.text("${(b.ratio * 100).toInt()}%")
                )
            )
        }

        val debtRows = mutableListOf<List<XlsxCell>>()
        debtRows.add(listOf("نام شخص", "نوع", "مبلغ کل", "پرداخت‌شده", "مانده (تومان)", "تاریخ سررسید", "وضعیت", "توضیحات").map { XlsxCell.text(it, style = 1) })
        debts.forEach { d ->
            debtRows.add(
                listOf(
                    XlsxCell.text(d.personName),
                    XlsxCell.text(DebtDirection.fromName(d.direction).label),
                    XlsxCell.number(d.totalAmount, style = 3),
                    XlsxCell.number(d.paidAmount, style = 3),
                    XlsxCell.number((d.totalAmount - d.paidAmount).coerceAtLeast(0L), style = 3),
                    XlsxCell.text(d.dueJalaliText),
                    XlsxCell.text(if (d.isSettled) "تسویه شده" else "در انتظار"),
                    XlsxCell.text(d.description)
                )
            )
        }

        val sheets = listOf(
            SheetData("تراکنش‌ها", txRows, autoFilterCols = 12),
            SheetData("حساب‌ها", accRows, autoFilterCols = 8),
            SheetData("درآمد و هزینه", summaryRows, autoFilterCols = 2),
            SheetData("بودجه", budgetRows, autoFilterCols = 5),
            SheetData("بدهی و طلب", debtRows, autoFilterCols = 8)
        )

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml(sheets.size))
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml(sheets.map { it.name }))
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size))
            writeEntry(zip, "xl/styles.xml", stylesXml())
            sheets.forEachIndexed { idx, sheet ->
                writeEntry(zip, "xl/worksheets/sheet${idx + 1}.xml", sheetXml(sheet))
            }
        }
        file
    }

    private data class XlsxCell(val raw: String, val isNumber: Boolean, val style: Int = 0) {
        companion object {
            fun text(v: String, style: Int = 0) = XlsxCell(v, false, style)
            fun number(v: Long, style: Int = 2) = XlsxCell(v.toString(), true, style)
        }
    }

    private data class SheetData(val name: String, val rows: List<List<XlsxCell>>, val autoFilterCols: Int)

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
        .filter { it.code >= 0x20 || it == '\n' || it == '\r' || it == '\t' }

    private fun colName(indexZeroBased: Int): String {
        var idx = indexZeroBased
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun contentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun rootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun workbookXml(names: List<String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        names.forEachIndexed { idx, name ->
            append("""<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun workbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0"/></numFmts>
  <fonts count="2">
    <font><sz val="11"/><name val="Tahoma"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Tahoma"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0B1F3A"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" applyFont="1" applyFill="1" applyAlignment="1"><alignment horizontal="center" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="0" applyNumberFormat="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun sheetXml(sheet: SheetData): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews>""")
        append("<cols>")
        for (c in 1..sheet.autoFilterCols) {
            val w = if (c == 1) 12 else if (c == 2) 26 else 18
            append("""<col min="$c" max="$c" width="$w" customWidth="1"/>""")
        }
        append("</cols>")
        append("<sheetData>")
        sheet.rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            val ht = if (rIdx == 0) """ ht="26" customHeight="1"""" else """ ht="20" customHeight="1""""
            append("""<row r="$rNum"$ht>""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colName(cIdx)}$rNum"
                if (cell.isNumber) {
                    append("""<c r="$ref" s="${cell.style}"><v>${cell.raw}</v></c>""")
                } else {
                    append("""<c r="$ref" t="inlineStr" s="${cell.style}"><is><t>${escapeXml(cell.raw)}</t></is></c>""")
                }
            }
            append("</row>")
        }
        append("</sheetData>")
        if (sheet.rows.isNotEmpty() && sheet.autoFilterCols > 0) {
            val lastCol = colName(sheet.autoFilterCols - 1)
            append("""<autoFilter ref="A1:$lastCol${sheet.rows.size}"/>""")
        }
        append("</worksheet>")
    }
}
