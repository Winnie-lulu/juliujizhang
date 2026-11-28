package com.sauce.bubbleledger.data

import java.text.DecimalFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 金额一律用「分」存，避免浮点误差。 */
object Money {

    // DecimalFormat 不是线程安全的：主线程渲染和 IO 线程的 buildState 会同时调用，
    // 共用一个实例在真机上会出现 NumberFormatException / 输出错乱。
    // 用 ThreadLocal 保证每个线程各有一份。
    private val decimalLocal = ThreadLocal.withInitial { DecimalFormat("#,##0.00") }
    private val decimal: DecimalFormat get() = requireNotNull(decimalLocal.get())

    /** ¥1,234.50 */
    fun format(cents: Long): String = "¥" + decimal.format(cents / 100.0)

    /** 1,234.50（不带符号） */
    fun plain(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        return sign + decimal.format(kotlin.math.abs(cents) / 100.0)
    }

    /** 只有整数时不显示小数：¥1,234 / ¥12.50；负数带 − */
    fun pretty(cents: Long): String {
        val sign = if (cents < 0) "−" else ""
        val absolute = kotlin.math.abs(cents)
        val text = decimal.format(absolute / 100.0)
        return sign + "¥" + if (text.endsWith(".00")) text.dropLast(3) else text
    }

    /** "12.3" -> 1230，"0.05" -> 5。非法输入返回 null。 */
    fun parseInput(text: String): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed == ".") return null
        val value = trimmed.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return Math.round(value * 100.0)
    }

    private val monthDay = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val weekDay = DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)
    private val clock = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

    fun dayLabel(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        today.minusDays(2) -> "前天"
        else -> monthDay.format(date)
    }

    fun fullDayLabel(date: LocalDate): String = weekDay.format(date)

    fun timeLabel(millis: Long): String =
        clock.format(java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()))
}
