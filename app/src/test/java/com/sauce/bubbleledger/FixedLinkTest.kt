package com.sauce.bubbleledger

import android.os.Looper
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * 固定支出与账目的关联必须靠 `fixed_id`，不能靠「备注 + 金额 + 日期」猜。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FixedLinkTest {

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
    fun `勾选固定支出会写上 fixed_id 与扣款日`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("手机费", FixedMode.FIXED, "Phone", 3900, cat.id, 5, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "手机费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "手机费" }
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "手机费" }.paid }

        val record = repo.allRecords().firstOrNull { it.note == "手机费" }
        assertNotNull("必须生成账目", record)
        assertEquals("必须写上 fixed_id", item.fixed.id, record!!.fixedId)
        assertEquals("必须写上扣款日", item.chargeDate.toString(), record.fixedPeriod)
    }

    @Test
    fun `改过金额之后取消勾选 仍然能删掉那笔账`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("生活费", FixedMode.VARIABLE, "Heart", 200000, cat.id, 10, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "生活费" } }

        var item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid }
        assertEquals(1, repo.allRecords().count { it.note == "生活费" })

        // 用户改成本月实际 3000（旧实现靠金额匹配，这一步之后就删不掉了）
        item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.setFixedActual(item, 300000)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.actualCents == 300000L }

        // 再取消勾选
        item = vm.state.value.fixedItems.first { it.fixed.name == "生活费" }
        vm.toggleFixedPaid(item)
        pump(vm) { !vm.state.value.fixedItems.first { it.fixed.name == "生活费" }.paid }
        Thread.sleep(200)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "改过金额后取消勾选，那笔账必须被删掉，不能留下孤儿",
            0,
            repo.allRecords().count { it.note == "生活费" }
        )
    }

    @Test
    fun `两条同名同额的固定支出不会互相删错`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("房租", FixedMode.FIXED, "Home", 150000, cat.id, 5, "")
        repo.insertFixedExpense("房租", FixedMode.FIXED, "Home", 150000, cat.id, 5, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.count { it.fixed.name == "房租" } == 2 }

        val items = vm.state.value.fixedItems.filter { it.fixed.name == "房租" }
        // 勾第一条
        vm.toggleFixedPaid(items[0])
        pump(vm) { repo.allRecords().count { it.note == "房租" } == 1 }

        // 勾第二条
        val afterFirst = vm.state.value.fixedItems.filter { it.fixed.name == "房租" }
        val second = afterFirst.firstOrNull { !it.paid }
        assertNotNull("第二条应该还没勾", second)
        vm.toggleFixedPaid(second!!)
        pump(vm) { repo.allRecords().count { it.note == "房租" } == 2 }

        // 取消第一条
        val now = vm.state.value.fixedItems.filter { it.fixed.name == "房租" }
        val firstPaid = now.first { it.paid && it.fixed.id == items[0].fixed.id }
        vm.toggleFixedPaid(firstPaid)
        pump(vm) { repo.allRecords().count { it.note == "房租" } == 1 }

        assertEquals("只能删掉自己那一条", 1, repo.allRecords().count { it.note == "房租" })
    }

    @Test
    fun `同一笔固定支出重复勾选不会生成两条账`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("宽带", FixedMode.FIXED, "Wifi", 6000, cat.id, 8, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "宽带" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "宽带" }
        // 模拟连点：同一个旧快照连发三次
        repeat(3) { vm.toggleFixedPaid(item) }
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "宽带" }.paid }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "连点不能重复记账",
            1,
            repo.allRecords().count { it.note == "宽带" }
        )
    }
}
