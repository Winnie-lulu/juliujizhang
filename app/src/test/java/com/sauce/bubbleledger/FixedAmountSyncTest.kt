package com.sauce.bubbleledger

import android.os.Looper
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.ui.LedgerViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 「固定支出把金额改了，本月待扣不动」。
 *
 * 根因：`fixed_paid` 里存着本月的实际金额，`buildFixedItems` 对浮动项
 * 优先用这个值。用户改参考金额时只更新了 `fixed_expenses.amount_cents`，
 * 本月的旧记录仍然压着，所以待扣不变。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FixedAmountSyncTest {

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

    @Test
    fun `改参考金额后 本月待扣要跟着变`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        // 先建一个浮动项，参考金额 2000
        repo.insertFixedExpense("生活费", FixedMode.VARIABLE, "Heart", 200000, cat.id, 10, "")
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        assertEquals(200000L, item.actualCents)

        // 用户先把本月实际改成 3000（这一步会写 fixed_paid）
        vm.setFixedActual(item, 300000)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents == 300000L }
        assertEquals(300000L, vm.state.value.pendingFixedCents)

        // 再去编辑页把参考金额改成 5000
        val fixed = repo.fixedExpenses().first { it.name == "生活费" }
        vm.saveFixed(
            id = fixed.id,
            name = fixed.name,
            mode = FixedMode.VARIABLE,
            iconKey = fixed.icon,
            amountCents = 500000,
            categoryId = fixed.categoryId,
            chargeDay = fixed.chargeDay,
            note = fixed.note,
            active = true,
            onSaved = {}
        )
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents == 500000L }

        val after = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        assertEquals("待扣要变成新的 5000", 500000L, after.actualCents)
        assertEquals("顶部「扣掉待扣后能花」要跟着变", 500000L, vm.state.value.pendingFixedCents)
    }

    @Test
    fun `已勾已扣时 改参考金额 那笔账也要跟着改`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        repo.insertFixedExpense("生活费", FixedMode.VARIABLE, "Heart", 200000, cat.id, 10, "")
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }

        // 勾上「已扣」，会生成一笔 2000 的账
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid }
        assertEquals(1, repo.allRecords().count { it.note == "生活费" })
        assertEquals(200000L, repo.allRecords().first { it.note == "生活费" }.amountCents)

        // 改参考金额到 5000
        val fixed = repo.fixedExpenses().first { it.name == "生活费" }
        vm.saveFixed(
            id = fixed.id, name = fixed.name, mode = FixedMode.VARIABLE,
            iconKey = fixed.icon, amountCents = 500000, categoryId = fixed.categoryId,
            chargeDay = fixed.chargeDay, note = fixed.note, active = true, onSaved = {}
        )
        pump(vm) {
            repo.allRecords().firstOrNull { it.note == "生活费" }?.amountCents == 500000L
        }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("已记的那笔要改成新金额", 500000L, repo.allRecords().first { it.note == "生活费" }.amountCents)
        assertEquals("不能多记一笔", 1, repo.allRecords().count { it.note == "生活费" })
        assertTrue("仍然保持已扣", vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid)
    }

    @Test
    fun `本月已跳过时 改参考金额不影响待扣`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        repo.insertFixedExpense("生活费", FixedMode.VARIABLE, "Heart", 200000, cat.id, 10, "")
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.skipFixed(item.copy(skipped = false), true)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.skipped }

        val fixed = repo.fixedExpenses().first { it.name == "生活费" }
        vm.saveFixed(
            id = fixed.id, name = fixed.name, mode = FixedMode.VARIABLE,
            iconKey = fixed.icon, amountCents = 500000, categoryId = fixed.categoryId,
            chargeDay = fixed.chargeDay, note = fixed.note, active = true, onSaved = {}
        )
        pump(vm) { !vm.state.value.loading }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()

        val after = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        assertTrue("跳过状态要保持", after.skipped)
        assertEquals("跳过的项不计入待扣", 0L, after.actualCents)
    }

    @Test
    fun `固定改浮动后 金额立即生效`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        repo.insertFixedExpense("生活费", FixedMode.FIXED, "Heart", 200000, cat.id, 10, "")
        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        // 先标记已扣（FIXED 会写 fixed_paid）
        val item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid }

        // 取消勾选，回到未处理
        val paidItem = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.toggleFixedPaid(paidItem)
        pump(vm) { !vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid }

        // 改成浮动 + 新金额
        val fixed = repo.fixedExpenses().first { it.name == "生活费" }
        vm.saveFixed(
            id = fixed.id, name = fixed.name, mode = FixedMode.VARIABLE,
            iconKey = fixed.icon, amountCents = 450000, categoryId = fixed.categoryId,
            chargeDay = fixed.chargeDay, note = fixed.note, active = true, onSaved = {}
        )
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents == 450000L }

        assertEquals(450000L, vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents)
    }
}
