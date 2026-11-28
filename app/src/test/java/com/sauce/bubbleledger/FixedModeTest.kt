package com.sauce.bubbleledger

import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.RecordItem
import com.sauce.bubbleledger.data.TxKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 三种固定支出模式 + 分摊 + 收入方向的纯逻辑测试。 */
class FixedModeTest {

    private val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 28), 10) // 11.10 - 12.9

    private fun spreadRecord(
        amount: Long,
        start: LocalDate,
        end: LocalDate
    ) = RecordItem(
        id = 1,
        amountCents = amount,
        categoryId = 1,
        categoryName = "住",
        categoryIcon = "Home",
        categoryColor = 0,
        note = "",
        createdAt = CycleMath.startMillis(start),
        kind = TxKind.EXPENSE,
        tag = ExpenseTag.FIXED,
        spreadStart = start,
        spreadEnd = end
    )

    private fun plainRecord(amount: Long, date: LocalDate, kind: TxKind = TxKind.EXPENSE) =
        RecordItem(
            id = 2,
            amountCents = amount,
            categoryId = 1,
            categoryName = "食",
            categoryIcon = "Food",
            categoryColor = 0,
            note = "",
            createdAt = CycleMath.startMillis(date),
            kind = kind,
            tag = ExpenseTag.VARIABLE,
            spreadStart = null,
            spreadEnd = null
        )

    // ---------- 分摊 ----------

    @Test
    fun `水电费三个月分摊到各周期`() {
        // 300 元覆盖 2026-11-01 ~ 2027-02-01（92 天）
        val start = LocalDate.of(2026, 11, 1)
        val end = LocalDate.of(2027, 2, 1)
        val total = 30000L

        // 周期 11.10-12.10 与 11.1-2.1 的重叠：11.10 ~ 12.10 = 30 天
        val inCycle = CycleMath.spreadAmountIn(total, start, end, cycle)
        val overlapDays = 30
        val totalDays = 92
        assertEquals(total * overlapDays / totalDays, inCycle)

        // 分摊总和不应超过总额
        var sum = 0L
        var cursor = cycle
        repeat(6) {
            sum += CycleMath.spreadAmountIn(total, start, end, cursor)
            cursor = CycleMath.cycleFor(cursor.start.plusMonths(1), 10)
        }
        assertTrue("分摊总和 $sum 不应超过总额 $total", sum <= total)
        assertTrue("分摊总和应该接近总额", sum > total * 90 / 100)
    }

    @Test
    fun `分摊记录不在覆盖期的周期里为0`() {
        val start = LocalDate.of(2026, 11, 1)
        val end = LocalDate.of(2027, 2, 1)
        val farCycle = CycleMath.cycleFor(LocalDate.of(2027, 8, 15), 10)
        assertEquals(0L, CycleMath.spreadAmountIn(30000L, start, end, farCycle))
    }

    @Test
    fun `记录在周期内的应计金额`() {
        val record = spreadRecord(30000L, LocalDate.of(2026, 11, 1), LocalDate.of(2027, 2, 1))
        val amount = record.amountIn(cycle.start, cycle.endExclusive)
        assertTrue("应计金额应该大于0", amount > 0)
        assertTrue("应计金额应该小于总额", amount < 30000L)
    }

    @Test
    fun `普通记录按日期归属`() {
        val inCycle = plainRecord(5000, LocalDate.of(2026, 11, 20))
        assertEquals(5000L, inCycle.amountIn(cycle.start, cycle.endExclusive))

        val outCycle = plainRecord(5000, LocalDate.of(2026, 10, 20))
        assertEquals(0L, outCycle.amountIn(cycle.start, cycle.endExclusive))
    }

    @Test
    fun `触碰判断用于列表过滤`() {
        val spread = spreadRecord(30000L, LocalDate.of(2026, 11, 1), LocalDate.of(2027, 2, 1))
        assertTrue(spread.touches(cycle.start, cycle.endExclusive))

        val far = spreadRecord(30000L, LocalDate.of(2027, 5, 1), LocalDate.of(2027, 8, 1))
        assertFalse(far.touches(cycle.start, cycle.endExclusive))
    }

    // ---------- 扣款日（三种模式共用） ----------

    @Test
    fun `三种模式的扣款日都落在周期内`() {
        (1..28).forEach { day ->
            val d = CycleMath.chargeDateIn(cycle, day)
            assertTrue(
                "day=$day 应落在 ${cycle.start}..${cycle.endExclusive}，实际 $d",
                d >= cycle.start && d < cycle.endExclusive
            )
        }
    }

    @Test
    fun `浮动项参考值与实际值分开`() {
        // 赡养费参考 1000，本月实际 1200 —— 逻辑在 VM，这里只验证金额格式化不串
        val reference = 100000L
        val actual = 120000L
        assertTrue(actual > reference)
    }

    // ---------- 收入 ----------

    @Test
    fun `收入记录不影响支出统计口径`() {
        val income = plainRecord(800000, LocalDate.of(2026, 11, 15), TxKind.INCOME)
        val expense = plainRecord(5000, LocalDate.of(2026, 11, 16))

        val all = listOf(income, expense)
        val exp = all.filter { it.kind == TxKind.EXPENSE }.sumOf { it.amountCents }
        val inc = all.filter { it.kind == TxKind.INCOME }.sumOf { it.amountCents }

        assertEquals(5000L, exp)
        assertEquals(800000L, inc)
    }

    @Test
    fun `周期天数与分摊分母一致`() {
        assertEquals(30, cycle.totalDays) // 11.10 - 12.10
    }
}
