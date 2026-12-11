package com.sauce.bubbleledger.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 所有和「周期」有关的日期数学都放这里，避免 UI 里到处算错。 */
object CycleMath {

    /** 起始日限制在 1..28，保证每个月都存在这一天。 */
    fun safeStartDay(day: Int): Int = day.coerceIn(1, 28)

    /** 固定扣款日同样限制在 1..28。 */
    fun safeChargeDay(day: Int): Int = day.coerceIn(1, 28)

    /** 给定任意一天，算出它落在哪个记账周期。 */
    fun cycleFor(date: LocalDate, startDay: Int): Cycle {
        val d = safeStartDay(startDay)
        val start = if (date.dayOfMonth >= d) {
            date.withDayOfMonth(d)
        } else {
            date.minusMonths(1).withDayOfMonth(d)
        }
        return Cycle(start = start, endExclusive = start.plusMonths(1), startDay = d)
    }

    fun cycleFromKey(key: String, startDay: Int): Cycle? =
        runCatching { LocalDate.parse(key) }.getOrNull()
            ?.let { Cycle(it, it.plusMonths(1), safeStartDay(startDay)) }

    fun startMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun localDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

    /** 距离下个周期还有几天。 */
    fun daysLeft(cycle: Cycle, today: LocalDate): Int =
        ChronoUnit.DAYS.between(today, cycle.endExclusive).coerceAtLeast(0).toInt()

    /** 周期已经过去多少（0..1）。 */
    fun elapsedFraction(cycle: Cycle, today: LocalDate): Float {
        val total = ChronoUnit.DAYS.between(cycle.start, cycle.endExclusive).toDouble()
        if (total <= 0) return 0f
        val used = ChronoUnit.DAYS.between(cycle.start, today).toDouble() + 1.0
        return (used / total).coerceIn(0.0, 1.0).toFloat()
    }

    fun previous(cycle: Cycle): Cycle = cycleFor(cycle.start.minusDays(1), cycle.startDay)

    /** 下一个周期。 */
    fun next(cycle: Cycle): Cycle = cycleFor(cycle.endExclusive, cycle.startDay)

    /**
     * 固定支出在某个记账周期内的扣款日：
     * 先取「周期开始那个月」的该日；如果落在周期开始之前，就挪到下个月。
     */
    fun chargeDateIn(cycle: Cycle, chargeDay: Int): LocalDate {
        val day = safeChargeDay(chargeDay)
        val inStartMonth = cycle.start.withDayOfMonth(day)
        return if (inStartMonth.isBefore(cycle.start)) {
            cycle.start.plusMonths(1).withDayOfMonth(day)
        } else {
            inStartMonth
        }
    }

    /** 固定支出的期键：用扣款日期，跨月不串。 */
    fun periodKeyFor(cycle: Cycle, chargeDay: Int): String =
        chargeDateIn(cycle, chargeDay).toString()

    /**
     * 按量缴费（水电）的分摊金额：把 totalCents 按天数摊到 [start, end)，
     * 返回落在 cycle 内的那部分。
     */
    fun spreadAmountIn(
        totalCents: Long,
        start: LocalDate,
        end: LocalDate,
        cycle: Cycle
    ): Long {
        val totalDays = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1)
        val overlapStart = maxOf(start, cycle.start)
        val overlapEnd = minOf(end, cycle.endExclusive)
        val overlapDays = ChronoUnit.DAYS.between(overlapStart, overlapEnd)
        if (overlapDays <= 0) return 0L
        return totalCents * overlapDays / totalDays
    }

    /**
     * 生活费/饭钱这类按天均摊的参考值：一个周期的总预算摊到每天，
     * 再乘已过天数，用来判断「吃得超没超」。
     */
    fun proRatedBudget(cycle: Cycle, today: LocalDate, budgetCents: Long): Long {
        val total = cycle.totalDays.coerceAtLeast(1)
        val elapsed = (ChronoUnit.DAYS.between(cycle.start, today).toInt() + 1)
            .coerceIn(0, total)
        return budgetCents * elapsed / total
    }

    /** 覆盖月数的文案，如「覆盖 11.15 - 2.14」。 */
    fun spreadLabel(start: LocalDate, end: LocalDate): String {
        val last = end.minusDays(1)
        return "覆盖 ${start.monthValue}.${start.dayOfMonth} - ${last.monthValue}.${last.dayOfMonth}"
    }
}
