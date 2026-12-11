package com.sauce.bubbleledger

import com.sauce.bubbleledger.data.Category
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/** v3 数据层：收入分类、标签、三种固定模式、按量分摊、攒钱计划。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoryV3Test {

    private lateinit var repo: LedgerRepository

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        repo = LedgerRepository(app)
    }

    private fun expenseCatId(): Long = repo.expenseCategories().first().id
    private fun incomeCatId(): Long = repo.incomeCategories().first().id

    // ---------- 分类 ----------

    @Test
    fun `默认支出分类是衣食住行学习医疗娱乐其他`() {
        val names = repo.expenseCategories().map { it.name }
        assertEquals(
            listOf("衣", "食", "住", "行", "学习", "医疗", "娱乐", "其他"),
            names
        )
        assertEquals(8, names.size)
    }

    @Test
    fun `默认收入分类是工资收入探索其他收入`() {
        val names = repo.incomeCategories().map { it.name }
        assertEquals(listOf("工资", "收入探索", "其他收入"), names)
    }

    @Test
    fun `收入与支出分类互不干扰`() {
        val exp = repo.expenseCategories()
        val inc = repo.incomeCategories()
        assertTrue(exp.all { it.kind == TxKind.EXPENSE })
        assertTrue(inc.all { it.kind == TxKind.INCOME })
        assertTrue(exp.map { it.id }.intersect(inc.map { it.id }.toSet()).isEmpty())
    }

    @Test
    fun `分类可设月预算`() {
        val id = repo.insertCategory("奶茶", "Food", 0xFFEE8E7E, TxKind.EXPENSE, 30000L)
        val cat = repo.expenseCategories().first { it.id == id }
        assertEquals(30000L, cat.monthlyBudgetCents)

        repo.updateCategory(id, "奶茶", "Food", 0xFFEE8E7E, 45000L)
        assertEquals(45000L, repo.expenseCategories().first { it.id == id }.monthlyBudgetCents)
    }

    @Test
    fun `月预算为0表示不设`() {
        val id = repo.insertCategory("零食", "Food", 0xFFEE8E7E, TxKind.EXPENSE, 0L)
        assertEquals(0L, repo.expenseCategories().first { it.id == id }.monthlyBudgetCents)
    }

    @Test
    fun `新建收入分类`() {
        val id = repo.insertCategory("AI 小说", "Sparkle", 0xFFA995B8, TxKind.INCOME)
        val cat = repo.incomeCategories().first { it.id == id }
        assertEquals("AI 小说", cat.name)
        assertEquals(TxKind.INCOME, cat.kind)
    }

    // ---------- 账目方向与标签 ----------

    @Test
    fun `收入与支出都能记且带标签`() {
        val now = System.currentTimeMillis()
        val expId = repo.insertRecord(
            5000, expenseCatId(), "午饭", now, TxKind.EXPENSE, ExpenseTag.VARIABLE
        )
        val incId = repo.insertRecord(
            800000, incomeCatId(), "月薪", now, TxKind.INCOME
        )

        val exp = repo.recordById(expId)!!
        assertEquals(TxKind.EXPENSE, exp.kind)
        assertEquals(ExpenseTag.VARIABLE, exp.tag)

        val inc = repo.recordById(incId)!!
        assertEquals(TxKind.INCOME, inc.kind)
    }

    @Test
    fun `固定与非固定支出可区分`() {
        val now = System.currentTimeMillis()
        repo.insertRecord(3900, expenseCatId(), "话费", now, TxKind.EXPENSE, ExpenseTag.FIXED)
        repo.insertRecord(2500, expenseCatId(), "奶茶", now, TxKind.EXPENSE, ExpenseTag.VARIABLE)

        val all = repo.allRecords().filter { it.kind == TxKind.EXPENSE }
        assertEquals(1, all.count { it.tag == ExpenseTag.FIXED })
        assertEquals(1, all.count { it.tag == ExpenseTag.VARIABLE })
    }

    @Test
    fun `按量缴费记录带分摊区间`() {
        val start = LocalDate.of(2026, 11, 1)
        val end = LocalDate.of(2027, 2, 1)
        val id = repo.insertRecord(
            amountCents = 30000,
            categoryId = expenseCatId(),
            note = "电费",
            createdAt = CycleMath.startMillis(start),
            kind = TxKind.EXPENSE,
            tag = ExpenseTag.FIXED,
            spreadStart = start,
            spreadEnd = end
        )
        val r = repo.recordById(id)!!
        assertTrue(r.isSpread)
        assertEquals(start, r.spreadStart)
        assertEquals(end, r.spreadEnd)
    }

    @Test
    fun `改回普通记录会清掉分摊区间`() {
        val start = LocalDate.of(2026, 11, 1)
        val end = LocalDate.of(2027, 2, 1)
        val id = repo.insertRecord(
            30000, expenseCatId(), "", System.currentTimeMillis(),
            TxKind.EXPENSE, ExpenseTag.FIXED, start, end
        )
        repo.updateRecord(
            id, 30000, expenseCatId(), "", System.currentTimeMillis(),
            TxKind.EXPENSE, ExpenseTag.FIXED, null, null
        )
        assertFalse(repo.recordById(id)!!.isSpread)
    }

    @Test
    fun `按周期读取会包含跨期分摊记录`() {
        val start = LocalDate.of(2026, 11, 1)
        val end = LocalDate.of(2027, 2, 1)
        repo.insertRecord(
            30000, expenseCatId(), "电费", CycleMath.startMillis(start),
            TxKind.EXPENSE, ExpenseTag.FIXED, start, end
        )

        val cycle = CycleMath.cycleFor(LocalDate.of(2026, 11, 28), 10)
        val touching = repo.recordsTouching(cycle)
        assertTrue("跨期分摊记录应出现在该周期", touching.any { it.isSpread })
    }

    // ---------- 固定支出三种模式 ----------

    @Test
    fun `新增固定金额模式`() {
        val id = repo.insertFixedExpense(
            "话费", FixedMode.FIXED, "Phone", 3900, expenseCatId(), 5, "含宽带"
        )
        val f = repo.fixedExpenses().first { it.id == id }
        assertEquals(FixedMode.FIXED, f.mode)
        assertEquals(3900L, f.amountCents)
        assertEquals("Phone", f.icon)
    }

    @Test
    fun `新增浮动金额模式`() {
        val id = repo.insertFixedExpense(
            "赡养费", FixedMode.VARIABLE, "Heart", 100000, expenseCatId(), 10, ""
        )
        val f = repo.fixedExpenses().first { it.id == id }
        assertEquals(FixedMode.VARIABLE, f.mode)
        // 参考金额
        assertEquals(100000L, f.amountCents)
    }

    @Test
    fun `新增按量缴费模式金额为0`() {
        val id = repo.insertFixedExpense(
            "电费", FixedMode.METERED, "Bolt", 0L, expenseCatId(), 15, ""
        )
        val f = repo.fixedExpenses().first { it.id == id }
        assertEquals(FixedMode.METERED, f.mode)
        assertEquals(0L, f.amountCents)
    }

    @Test
    fun `浮动项可设本月实际值`() {
        val id = repo.insertFixedExpense(
            "学生奖励", FixedMode.VARIABLE, "Gift", 50000, expenseCatId(), 8, ""
        )
        val key = "2026-12-08"
        repo.putFixedStatus(id, key, paid = true, skipped = false, actualCents = 80000, spreadNote = null)

        val st = repo.fixedStatus(id, key)
        assertNotNull(st)
        assertEquals(80000L, st!!.actualCents)
        assertTrue(st.paid)
    }

    @Test
    fun `本月不发生可以跳过`() {
        val id = repo.insertFixedExpense(
            "学生奖励", FixedMode.VARIABLE, "Gift", 50000, expenseCatId(), 8, ""
        )
        val key = "2026-12-08"
        repo.putFixedStatus(id, key, paid = false, skipped = true, actualCents = 50000, spreadNote = null)

        val st = repo.fixedStatus(id, key)!!
        assertTrue(st.skipped)
        assertFalse(st.paid)
    }

    @Test
    fun `跳过状态按月隔离`() {
        val id = repo.insertFixedExpense(
            "学生奖励", FixedMode.VARIABLE, "Gift", 50000, expenseCatId(), 8, ""
        )
        repo.putFixedStatus(id, "2026-12-08", false, true, 50000, null)

        assertTrue(repo.fixedStatus(id, "2026-12-08")!!.skipped)
        assertNull("1 月不应受影响", repo.fixedStatus(id, "2027-01-08"))
    }

    @Test
    fun `按量缴费记录分摊说明`() {
        val id = repo.insertFixedExpense(
            "水费", FixedMode.METERED, "Droplet", 0L, expenseCatId(), 20, ""
        )
        repo.putFixedStatus(
            id, "2026-11-20", paid = true, skipped = false,
            actualCents = 8000, spreadNote = "覆盖 11.15 - 2.14"
        )
        val st = repo.fixedStatus(id, "2026-11-20")!!
        assertEquals(8000L, st.actualCents)
        assertEquals("覆盖 11.15 - 2.14", st.spreadNote)
    }

    @Test
    fun `删除固定支出会清掉所有状态`() {
        val id = repo.insertFixedExpense(
            "话费", FixedMode.FIXED, "Phone", 3900, expenseCatId(), 5, ""
        )
        repo.putFixedStatus(id, "2026-12-05", true, false, 3900, null)
        repo.deleteFixedExpense(id)

        assertTrue(repo.fixedExpenses(includeInactive = true).none { it.id == id })
        assertNull(repo.fixedStatus(id, "2026-12-05"))
    }

    @Test
    fun `停用不影响历史状态`() {
        val id = repo.insertFixedExpense(
            "旧会员", FixedMode.FIXED, "Play", 2500, expenseCatId(), 18, ""
        )
        repo.putFixedStatus(id, "2026-12-18", true, false, 2500, null)
        repo.updateFixedExpense(id, "旧会员", FixedMode.FIXED, "Play", 2500, expenseCatId(), 18, "", false)

        assertTrue(repo.fixedExpenses().none { it.id == id })
        assertNotNull(repo.fixedStatus(id, "2026-12-18"))
    }

    // ---------- 攒钱计划 ----------

    @Test
    fun `多个攒钱计划`() {
        val a = repo.insertSavingsGoal("买相机", 500000)
        val b = repo.insertSavingsGoal("旅行基金", 1000000)
        val goals = repo.savingsGoals()
        assertEquals(2, goals.size)
        assertTrue(goals.any { it.id == a && it.targetCents == 500000L })
        assertTrue(goals.any { it.id == b && it.targetCents == 1000000L })
    }

    @Test
    fun `攒钱进度按周期隔离`() {
        val id = repo.insertSavingsGoal("买相机", 500000)
        repo.setSavingsProgress(id, "2026-11-10", 50000)

        assertEquals(50000L, repo.savingsProgress("2026-11-10")[id])
        assertNull(repo.savingsProgress("2026-12-10")[id])
    }

    @Test
    fun `存0等于清空该周期进度`() {
        val id = repo.insertSavingsGoal("买相机", 500000)
        repo.setSavingsProgress(id, "2026-11-10", 50000)
        repo.setSavingsProgress(id, "2026-11-10", 0)
        assertNull(repo.savingsProgress("2026-11-10")[id])
    }

    @Test
    fun `删除攒钱计划会清掉进度`() {
        val id = repo.insertSavingsGoal("买相机", 500000)
        repo.setSavingsProgress(id, "2026-11-10", 50000)
        repo.deleteSavingsGoal(id)

        assertTrue(repo.savingsGoals().none { it.id == id })
        assertNull(repo.savingsProgress("2026-11-10")[id])
    }

    @Test
    fun `改攒钱计划目标`() {
        val id = repo.insertSavingsGoal("买相机", 500000)
        repo.updateSavingsGoal(id, "买镜头", 800000, true)
        val g = repo.savingsGoals().first { it.id == id }
        assertEquals("买镜头", g.name)
        assertEquals(800000L, g.targetCents)
    }

    // ---------- 分类归档仍然有效 ----------

    @Test
    fun `有账目的分类删除后归档`() {
        val id = repo.insertCategory("临时", "Sparkle", 0xFFB5ABA2, TxKind.EXPENSE)
        repo.insertRecord(1000, id, "", System.currentTimeMillis(), TxKind.EXPENSE)
        val result = repo.deleteCategory(id)
        assertTrue(result.archived)
        assertTrue(repo.expenseCategories().none { it.id == id })
        assertTrue(repo.allCategories().any { it.id == id && it.archived })
    }
}
