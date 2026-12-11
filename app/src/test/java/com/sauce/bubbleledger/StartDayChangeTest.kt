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
 * 改「每月几号开始周期」之后，本周期设过的预算 / 攒钱进度 / 固定支出勾选状态
 * 不能凭空消失。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StartDayChangeTest {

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
    fun `改起始日后 本周期手设的预算还在`() {
        val vm = boot()
        // 先设一个和默认值不同的预算
        vm.setCurrentCycleBudget(555500L)
        pump(vm) { vm.state.value.budgetCents == 555500L }
        assertEquals(555500L, vm.state.value.budgetCents)

        val oldStartDay = vm.state.value.startDay
        val newStartDay = if (oldStartDay == 1) 15 else 1

        vm.setCycleStartDay(newStartDay)
        pump(vm) { vm.state.value.startDay == newStartDay }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "换起始日之后，本周期设过的预算不能丢",
            555500L,
            vm.state.value.budgetCents
        )
    }

    @Test
    fun `改起始日后 已勾的固定支出仍是已勾`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("手机费", FixedMode.FIXED, "Phone", 3900, cat.id, 5, "")

        vm.reload()
        pump(vm) { vm.state.value.fixedItems.any { it.fixed.name == "手机费" } }

        val item = vm.state.value.fixedItems.first { it.fixed.name == "手机费" }
        vm.toggleFixedPaid(item)
        pump(vm) { vm.state.value.fixedItems.first { it.fixed.name == "手机费" }.paid }

        val oldStartDay = vm.state.value.startDay
        val newStartDay = if (oldStartDay == 1) 15 else 1
        vm.setCycleStartDay(newStartDay)
        pump(vm) { vm.state.value.startDay == newStartDay }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        val after = vm.state.value.fixedItems.firstOrNull { it.fixed.name == "手机费" }
        assertTrue("换起始日后固定支出还得在", after != null)
        assertTrue(
            "已经勾过的固定支出不能变回未勾（否则用户再勾一次就重复记账）",
            after!!.paid
        )
        assertEquals(
            "账目也不能多出来",
            1,
            repo.allRecords().count { it.note == "手机费" }
        )
    }

    @Test
    fun `改起始日后 本周期攒钱进度还在`() {
        val vm = boot()
        val repo = LedgerRepository(app)
        repo.insertSavingsGoal("买相机", 500000)

        vm.reload()
        pump(vm) { vm.state.value.savings.isNotEmpty() }

        val goal = vm.state.value.savings.first()
        vm.setSavingsSaved(goal.goal.id, 123400L)
        pump(vm) { vm.state.value.savings.first().savedCents == 123400L }

        val oldStartDay = vm.state.value.startDay
        val newStartDay = if (oldStartDay == 1) 15 else 1
        vm.setCycleStartDay(newStartDay)
        pump(vm) { vm.state.value.startDay == newStartDay }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "换起始日之后，本周期攒的钱不能归零",
            123400L,
            vm.state.value.savings.first().savedCents
        )
    }
}
