package com.hisab.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object BengaliFormat {
    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val BENGALI_MONTHS = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun toBengaliDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun fromBengaliDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(input: String): Double? {
        val normalized = fromBengaliDigits(input).replace(",", "").trim()
        return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    }

    fun formatInt(value: Int): String = toBengaliDigits(value.toString())

    fun formatNumber(amount: Double): String {
        val absVal = abs(amount)
        val symbols = DecimalFormatSymbols(Locale.US)
        val formatted = if (abs(absVal - absVal.toLong()) < 0.005) {
            DecimalFormat("#,##0", symbols).format(absVal.toLong())
        } else {
            DecimalFormat("#,##0.##", symbols).format(absVal)
        }
        val sign = if (amount < -0.005) "-" else ""
        return sign + toBengaliDigits(formatted)
    }

    fun formatTaka(amount: Double): String {
        val sign = if (amount < -0.005) "-" else ""
        return "${sign}৳${formatNumber(abs(amount))}"
    }

    fun formatDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = formatInt(cal.get(Calendar.DAY_OF_MONTH))
        val month = BENGALI_MONTHS[cal.get(Calendar.MONTH)]
        val year = formatInt(cal.get(Calendar.YEAR))
        return "$day $month $year"
    }

    fun formatShortDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = formatInt(cal.get(Calendar.DAY_OF_MONTH))
        val month = BENGALI_MONTHS[cal.get(Calendar.MONTH)]
        return "$day $month"
    }

    fun formatMonthYear(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val month = BENGALI_MONTHS[cal.get(Calendar.MONTH)]
        val year = formatInt(cal.get(Calendar.YEAR))
        return "$month $year"
    }

    fun monthKey(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun dayRange(millis: Long): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return start to cal.timeInMillis
    }

    fun defaultPohelaBoishakhMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val target = Calendar.getInstance().apply {
            set(Calendar.YEAR, now.get(Calendar.YEAR))
            set(Calendar.MONTH, Calendar.APRIL)
            set(Calendar.DAY_OF_MONTH, 14)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis < nowMillis - 24L * 60L * 60L * 1000L) {
            target.add(Calendar.YEAR, 1)
        }
        return target.timeInMillis
    }
}
