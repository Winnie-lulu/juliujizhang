package com.sauce.bubbleledger

import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleMathTest {

    @Test
    fun `10号之前属于上个月周期`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 9), 10)
        assertEquals(LocalDate.of(2026, 10, 10), cycle.start)
        assertEquals(LocalDate.of(2026, 11, 10), cycle.endExclusive)
        assertEquals("10月10日 - 11月9日", cycle.label)
    }

    @Test
    fun `10号当天进入新周期`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 10), 10)
        assertEquals(LocalDate.of(2026, 11, 10), cycle.start)
        assertEquals(LocalDate.of(2026, 12, 10), cycle.endExclusive)
    }

    @Test
    fun `跨年也能正确算`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2027, 1, 3), 10)
        assertEquals(LocalDate.of(2026, 12, 10), cycle.start)
        assertEquals(LocalDate.of(2027, 1, 10), cycle.endExclusive)
        assertEquals("12月10日 - 1月9日", cycle.label)
    }

    @Test
    fun `距离下周期天数`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 28), 10)
        assertEquals(12, CycleMath.daysLeft(cycle, LocalDate.of(2026, 11, 28)))
        assertEquals(1, CycleMath.daysLeft(cycle, LocalDate.of(2026, 12, 9)))
        assertEquals(0, CycleMath.daysLeft(cycle, LocalDate.of(2026, 12, 10)))
    }

    @Test
    fun `上一个周期`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 28), 10)
        val previous = CycleMath.previous(cycle)
        assertEquals(LocalDate.of(2026, 10, 10), previous.start)
        assertEquals(LocalDate.of(2026, 11, 10), previous.endExclusive)
    }

    @Test
    fun `起始日超过28会被夹住`() {
        assertEquals(28, CycleMath.safeStartDay(31))
        assertEquals(1, CycleMath.safeStartDay(0))
        assertEquals(28, CycleMath.cycleFor(LocalDate.of(2026, 2, 28), 31).start.dayOfMonth)
    }

    @Test
    fun `周期进度在0到1之间`() {
        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 20), 10)
        val fraction = CycleMath.elapsedFraction(cycle, LocalDate.of(2026, 11, 20))
        assertEquals(true, fraction in 0f..1f)
    }
}

class MoneyTest {

    @Test
    fun `解析两位小数`() {
        assertEquals(1234L, Money.parseInput("12.34"))
        assertEquals(1230L, Money.parseInput("12.3"))
        assertEquals(1200L, Money.parseInput("12"))
        assertEquals(5L, Money.parseInput("0.05"))
    }

    @Test
    fun `非法输入返回null`() {
        assertNull(Money.parseInput(""))
        assertNull(Money.parseInput("."))
        assertNull(Money.parseInput("0"))
        assertNull(Money.parseInput("-5"))
        assertNull(Money.parseInput("abc"))
    }

    @Test
    fun `格式化金额`() {
        assertEquals("¥1,234.50", Money.format(123450))
        assertEquals("¥1,234", Money.pretty(123400))
        assertEquals("¥12.50", Money.pretty(1250))
        assertEquals("−¥58", Money.pretty(-5800))
        assertEquals("-1,234.50", Money.plain(-123450))
    }
}
