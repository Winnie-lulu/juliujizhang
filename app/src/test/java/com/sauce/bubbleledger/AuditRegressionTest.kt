package com.sauce.bubbleledger

import android.os.Looper
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * 审计里发现的问题的回归测试。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditRegressionTest {

    private lateinit var app: android.app.Application

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
    }

    @After
    fun tearDown() {
        app.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
    }

    private fun pump(vm: LedgerViewModel, timeoutMs: Long = 15_000, until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (until()) return
            Thread.sleep(15)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun boot(): LedgerViewModel {
        val vm = LedgerViewModel(app)
        pump(vm) { !vm.state.value.loading }
        return vm
    }

    // ---- #1 空账本不该出 60 个周期 ----

    @Test
    fun `全新账本历史里只有当前周期`() {
        val vm = boot()
        val history = vm.state.value.history
        println("history size = ${history.size}")
        assertEquals("空账本只该有当期一行，不能是 60 行", 1, history.size)
        assertTrue("那一行必须是进行中", history.first().active)
    }

    // ---- #2 历史金额要按分摊折算 ----

    @Test
    fun `历史页金额与支出页口径一致`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        // 一次交 3 个月共 300 元，从 30 天前开始
        val start = LocalDate.now().minusDays(30)
        val end = start.plusMonths(3)
        repo.insertRecord(
            amountCents = 30000,
            categoryId = cat.id,
            note = "电费",
            createdAt = com.sauce.bubbleledger.data.CycleMath.startMillis(start),
            kind = TxKind.EXPENSE,
            tag = ExpenseTag.FIXED,
            spreadStart = start,
            spreadEnd = end
        )

        vm.reload()
        pump(vm) { vm.state.value.expenseCents > 0 }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()

        val state = vm.state.value
        val historyCurrent = state.history.firstOrNull { it.active }
        assertTrue("必须有当期那行", historyCurrent != null)
        assertEquals(
            "历史页的当期支出必须等于支出页（折算后），不能是原始 300",
            state.expenseCents,
            historyCurrent!!.expenseCents
        )
        assertTrue("折算后必须小于原始金额", historyCurrent.expenseCents < 30000)
    }

    // ---- #6 跳过再恢复不能丢金额 ----

    @Test
    fun `浮动项跳过再恢复 金额要保住`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        repo.insertFixedExpense(
            "生活费", FixedMode.VARIABLE, "Heart", 200000, cat.id, 10, ""
        )
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }

        // 用户改成 3000
        vm.setFixedActual(item, 300000)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents == 300000L }

        var current = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }

        // 跳过
        vm.skipFixed(current.copy(skipped = false), true)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.skipped }
        current = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }

        // 恢复
        vm.skipFixed(current.copy(skipped = true), false)
        pump(vm) { !vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.skipped }

        val restored = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        assertEquals("恢复后金额必须还是 3000，不能被冲成 0 或参考值", 300000L, restored.actualCents)
    }

    // ---- #4 按量缴费登记后要标记本期已处理 ----

    @Test
    fun `登记按量缴费后 固定支出要显示本期分摊额`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        repo.insertFixedExpense("电费", FixedMode.METERED, "Bolt", 0, cat.id, 20, "")
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "电费" } }

        val fixed = repo.fixedExpenses().first { it.name == "电费" }
        val start = LocalDate.now()
        val end = start.plusMonths(3)

        vm.saveMeteredPayment(
            fixed = fixed,
            amountCents = 30000,
            start = start,
            endExclusive = end,
            note = "电费",
            onSaved = {}
        )
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "电费" && it.paid } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "电费" }
        assertTrue("登记后本期必须标成已处理", item.paid)
        assertTrue("必须显示本期分摊到的钱，不能是 0", item.actualCents > 0)
        assertTrue("分摊额必须小于总额", item.actualCents < 30000)
    }

    // ---- #10 删分类不能留下悬空的固定支出 ----

    @Test
    fun `被固定支出引用的分类不会被真删`() {
        val repo = LedgerRepository(app)
        val catId = repo.insertCategory("奶茶", "Food", 0xFFD9A441L, TxKind.EXPENSE, 0L)
        repo.insertFixedExpense("奶茶包月", FixedMode.FIXED, "Coffee", 1500, catId, 5, "")

        val result = repo.deleteCategory(catId)
        assertFalse("有固定支出引用时必须归档而不是删掉", result.deleted)

        val stillThere = repo.allCategories().firstOrNull { it.id == catId }
        assertTrue("分类要还在（只是归档）", stillThere != null)
        assertTrue("必须已归档", stillThere!!.archived)
    }

    // ---- #4 首页不能把按量缴费直接勾成已记 ----

    @Test
    fun `按量缴费不会被普通勾选逻辑记成一笔零元账`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("水费", FixedMode.METERED, "Droplet", 0, cat.id, 20, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "水费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "水费" }
        val before = vm.state.value.expenseRecords.size

        // 就算误触也应该是 0 元不起账；这里断言 toggle 之后账目数不变
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "水费" }.paid }

        val after = vm.state.value.expenseRecords.size
        assertEquals("按量缴费金额为 0 时不该生成账目", before, after)
    }
}
