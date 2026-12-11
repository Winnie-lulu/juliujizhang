package com.sauce.bubbleledger

import android.os.Looper
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.TxKind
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
 * 连续快速操作时，旧的 reload 不能覆盖新的结果。
 *
 * 真机症状：保存一笔后立刻再记一笔，或者保存后马上切页面，
 * 列表里看不到刚存的东西。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReloadRaceTest {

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

    @Test
    fun `连续保存多笔 最后一次的结果不能被旧数据覆盖`() {
        val vm = LedgerViewModel(app)
        pump(vm) { !vm.state.value.loading }
        val cat = vm.state.value.expenseCategories.first()

        // 模拟用户手速很快：连点保存 6 次
        repeat(6) { i ->
            vm.saveRecord(
                id = null,
                amountCents = (i + 1) * 100L,
                categoryId = cat.id,
                note = "第${i + 1}笔",
                createdAt = System.currentTimeMillis() + i,
                kind = TxKind.EXPENSE,
                tag = com.sauce.bubbleledger.data.ExpenseTag.VARIABLE,
                spreadStart = null,
                spreadEnd = null,
                onSaved = {}
            )
        }
        pump(vm, 20_000) { vm.state.value.expenseRecords.size == 6 }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(
            "6 笔都必须留在 state 里，不能被旧 reload 盖掉",
            6,
            vm.state.value.expenseRecords.size
        )
    }

    @Test
    fun `保存分类后立即保存记录 两者都在`() {
        val vm = LedgerViewModel(app)
        pump(vm) { !vm.state.value.loading }

        vm.saveCategory(
            id = null, name = "奶茶", icon = "Food", color = 0xFFD9A441L,
            kind = TxKind.EXPENSE, monthlyBudgetCents = 0L
        ) {}
        pump(vm) { vm.state.value.expenseCategories.any { it.name == "奶茶" } }

        val cat = vm.state.value.expenseCategories.first { it.name == "奶茶" }
        vm.saveRecord(
            id = null, amountCents = 1800, categoryId = cat.id, note = "奶茶钱",
            createdAt = System.currentTimeMillis(), kind = TxKind.EXPENSE,
            tag = com.sauce.bubbleledger.data.ExpenseTag.VARIABLE,
            spreadStart = null, spreadEnd = null, onSaved = {}
        )
        pump(vm) { vm.state.value.expenseRecords.any { it.note == "奶茶钱" } }
        Thread.sleep(300)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(
            "分类不能被后一次 reload 冲掉",
            vm.state.value.expenseCategories.any { it.name == "奶茶" }
        )
        assertTrue(
            "记录也不能丢",
            vm.state.value.expenseRecords.any { it.note == "奶茶钱" }
        )
    }
}
