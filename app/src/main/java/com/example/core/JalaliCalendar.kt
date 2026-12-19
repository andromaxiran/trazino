package com.example.core

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(val year: Int, val month: Int, val day: Int) : Comparable<JalaliDate> {
    override fun compareTo(other: JalaliDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun formatNumeric(): String =
        "${PersianFormat.toPersianDigits(year)}/${PersianFormat.toPersianDigits(month.toString().padStart(2, '0'))}/${PersianFormat.toPersianDigits(day.toString().padStart(2, '0'))}"

    fun formatFull(): String =
        "${PersianFormat.toPersianDigits(day)} ${JalaliCalendar.monthName(month)} ${PersianFormat.toPersianDigits(year)}"

    fun formatMonthYear(): String =
        "${JalaliCalendar.monthName(month)} ${PersianFormat.toPersianDigits(year)}"

    fun formatShort(): String =
        "${PersianFormat.toPersianDigits(day)} ${JalaliCalendar.monthName(month)}"

    fun monthKey(): Int = year * 100 + month

    fun previousMonth(): JalaliDate =
        if (month == 1) JalaliDate(year - 1, 12, 1) else JalaliDate(year, month - 1, 1)

    fun nextMonth(): JalaliDate =
        if (month == 12) JalaliDate(year + 1, 1, 1) else JalaliDate(year, month + 1, 1)
}

object JalaliCalendar {
    private val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    private val weekDayNames = arrayOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    fun monthName(month: Int): String = monthNames.getOrElse(month - 1) { "" }

    fun weekDayNameFromCalendar(calDayOfWeek: Int): String = when (calDayOfWeek) {
        Calendar.SATURDAY -> weekDayNames[0]
        Calendar.SUNDAY -> weekDayNames[1]
        Calendar.MONDAY -> weekDayNames[2]
        Calendar.TUESDAY -> weekDayNames[3]
        Calendar.WEDNESDAY -> weekDayNames[4]
        Calendar.THURSDAY -> weekDayNames[5]
        Calendar.FRIDAY -> weekDayNames[6]
        else -> ""
    }

    fun isLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInMonth(year: Int, month: Int): Int = when {
        month in 1..6 -> 31
        month in 7..11 -> 30
        month == 12 -> if (isLeapYear(year)) 30 else 29
        else -> 30
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        var jy2 = jy + 1595
        var days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun fromTimestamp(epochMillis: Long): JalaliDate {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toStartOfDayMillis(date: JalaliDate): Long {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun toEndOfDayMillis(date: JalaliDate): Long {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, 23, 59, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun toMillis(date: JalaliDate, hour: Int = 12, minute: Int = 0): Long {
        val (gy, gm, gd) = jalaliToGregorian(date.year, date.month, date.day)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd, hour.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatTime(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        val h = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val m = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return PersianFormat.toPersianDigits("$h:$m")
    }

    fun extractHourMinute(epochMillis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun today(): JalaliDate = fromTimestamp(System.currentTimeMillis())

    fun monthRangeMillis(year: Int, month: Int): Pair<Long, Long> {
        val start = toStartOfDayMillis(JalaliDate(year, month, 1))
        val end = toEndOfDayMillis(JalaliDate(year, month, daysInMonth(year, month)))
        return start to end
    }

    fun yearRangeMillis(year: Int): Pair<Long, Long> {
        val start = toStartOfDayMillis(JalaliDate(year, 1, 1))
        val end = toEndOfDayMillis(JalaliDate(year, 12, daysInMonth(year, 12)))
        return start to end
    }

    fun firstDayOfMonthOffsetSaturday(year: Int, month: Int): Int {
        val (gy, gm, gd) = jalaliToGregorian(year, month, 1)
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(gy, gm - 1, gd)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun formatDateTimeWithDay(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.timeInMillis = epochMillis
        val date = fromTimestamp(epochMillis)
        val dayName = weekDayNameFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
        return "$dayName، ${date.formatFull()}"
    }
}

object PersianFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                in '0'..'9' -> sb.append(persianDigits[c - '0'])
                in arabicDigits -> sb.append(persianDigits[arabicDigits.indexOf(c)])
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Number): String = toPersianDigits(number.toString())

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) {
            val pIdx = persianDigits.indexOf(c)
            val aIdx = arabicDigits.indexOf(c)
            when {
                pIdx >= 0 -> sb.append(('0' + pIdx))
                aIdx >= 0 -> sb.append(('0' + aIdx))
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun formatGrouped(amount: Long): String {
        val isNeg = amount < 0
        val absStr = if (amount == Long.MIN_VALUE) "9223372036854775808" else kotlin.math.abs(amount).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in absStr.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append('٬')
            sb.append(persianDigits[absStr[i] - '0'])
            count++
        }
        if (isNeg) sb.append('-')
        return sb.reverse().toString()
    }

    fun formatGroupedAscii(amount: Long): String {
        val isNeg = amount < 0
        val absStr = if (amount == Long.MIN_VALUE) "9223372036854775808" else kotlin.math.abs(amount).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in absStr.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(absStr[i])
            count++
        }
        if (isNeg) sb.append('-')
        return sb.reverse().toString()
    }

    fun formatToman(amount: Long, showUnit: Boolean = true): String {
        val formatted = formatGrouped(amount)
        return if (showUnit) "$formatted تومان" else formatted
    }

    fun formatCompactToman(amount: Long): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> {
                val valBillion = abs / 100_000_000L
                val intPart = valBillion / 10
                val decPart = valBillion % 10
                val text = if (decPart == 0L) "$intPart" else "$intPart٫$decPart"
                toPersianDigits("$sign$text میلیارد")
            }
            abs >= 1_000_000L -> {
                val valMillion = abs / 100_000L
                val intPart = valMillion / 10
                val decPart = valMillion % 10
                val text = if (decPart == 0L) "$intPart" else "$intPart٫$decPart"
                toPersianDigits("$sign$text میلیون")
            }
            abs >= 1_000L -> {
                val k = abs / 1_000L
                toPersianDigits("$sign$k هزار")
            }
            else -> toPersianDigits("$sign$abs")
        }
    }

    fun parseLongInput(raw: String): Long? {
        val english = toEnglishDigits(raw)
            .replace(",", "")
            .replace("٬", "")
            .replace(" ", "")
            .trim()
        if (english.isEmpty()) return null
        return english.toLongOrNull()
    }

    fun formatPercent(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        val str = if (rounded == rounded.toLong().toDouble()) {
            "${rounded.toLong()}٪"
        } else {
            "${rounded.toString().replace('.', '٫')}٪"
        }
        return toPersianDigits(str)
    }
}
