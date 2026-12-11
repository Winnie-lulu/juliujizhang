package com.sauce.bubbleledger

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.WidgetData
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 小组件读取链路：这是用户反复报「账本读取超时」的地方。
 * 逐个场景压一遍，找出到底哪里会抛。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetDataTest {

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
    }

    @Test
    fun `空库读取不抛异常`() {
        val snap = WidgetData.load(app)
        assertNotNull(snap)
        println("empty: $snap")
    }

    @Test
    fun `有账目和预算时数值正确`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 500000
        val cat = repo.expenseCategories().first()
        repo.insertRecord(3250, cat.id, "午饭", System.currentTimeMillis(), TxKind.EXPENSE)

        val snap = WidgetData.load(app)
        assertEqualsLong(3250, snap.spentCents)
        assertEqualsLong(3250, snap.todaySpentCents)
        assertEqualsLong(500000, snap.budgetCents)
        assertTrue("应预扣后为正", snap.remainingCents > 0)
    }

    @Test
    fun `有固定支出时预扣生效`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 500000
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense(
            "手机费", com.sauce.bubbleledger.data.FixedMode.FIXED, "Phone",
            3900, cat.id, 5, ""
        )
        val snap = WidgetData.load(app)
        assertEqualsLong(3900, snap.pendingFixedCents)
        assertEquals(1, snap.pendingFixedCount)
    }

    @Test
    fun `有收入时也统计`() {
        val repo = LedgerRepository(app)
        val inc = repo.incomeCategories().first()
        repo.insertRecord(800000, inc.id, "工资", System.currentTimeMillis(), TxKind.INCOME)
        val snap = WidgetData.load(app)
        assertEqualsLong(800000, snap.incomeCents)
    }

    @Test
    fun `跨期分摊记录读取正常`() {
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        val start = java.time.LocalDate.now().minusMonths(1)
        val end = start.plusMonths(3)
        repo.insertRecord(
            30000, cat.id, "电费", System.currentTimeMillis(),
            TxKind.EXPENSE, com.sauce.bubbleledger.data.ExpenseTag.FIXED, start, end
        )
        val snap = WidgetData.load(app)
        println("spread: spent=${snap.spentCents}")
        assertTrue("分摊记录应有本期金额", snap.spentCents > 0)
    }

    private fun assertEqualsLong(expected: Long, actual: Long) {
        org.junit.Assert.assertEquals(expected, actual)
    }
}
