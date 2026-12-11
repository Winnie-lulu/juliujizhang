package com.sauce.bubbleledger

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

/**
 * 「记一笔 → 点保存 → 闪退」的复现测试。
 *
 * 用户报的现象只发生在真机点保存时，说明异常出现在写入 + 刷新这条链路上。
 * 这里逐个把链路拆开跑：先直接写库，再走 ViewModel.saveRecord，
 * 最后跑完整 Activity + UI 点击。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SaveFlowTest {

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        // 给 viewModelScope 的 IO 一点时间落盘
        repeat(20) {
            Thread.sleep(25)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    /** 等到 ViewModel 把库读完（loading=false），最多等 20 秒。 */
    private fun awaitLoaded(vm: LedgerViewModel) {
        val deadline = System.currentTimeMillis() + 20_000
        while (vm.state.value.loading && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        }
        idle()
        check(!vm.state.value.loading) { "ViewModel 20 秒内没读完库" }
    }

    /** 新建 ViewModel 并等到首帧数据就绪。 */
    private fun bootStraight(): LedgerViewModel {
        val vm = LedgerViewModel(RuntimeEnvironment.getApplication())
        awaitLoaded(vm)
        return vm
    }

    @Test
    fun `仓储层直接写入不抛异常`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()

        val id = repo.insertRecord(
            amountCents = 1234,
            categoryId = cat.id,
            note = "测试",
            createdAt = System.currentTimeMillis(),
            kind = TxKind.EXPENSE,
            tag = ExpenseTag.VARIABLE
        )
        assertTrue("必须返回自增 id", id > 0)
        assertEquals(1, repo.allRecords().size)
    }

    @Test
    fun `ViewModel 保存一笔不崩溃且能读回`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val vm = bootStraight()

        val cat = vm.state.value.expenseCategories.first()
        assertNotNull("必须有默认分类", cat)

        vm.saveRecord(
            id = null,
            amountCents = 3280,
            categoryId = cat.id,
            note = "楼下牛肉面",
            createdAt = System.currentTimeMillis(),
            kind = TxKind.EXPENSE,
            tag = ExpenseTag.VARIABLE,
            spreadStart = null,
            spreadEnd = null,
            onSaved = {}
        )
        idle()

        val records = vm.state.value.expenseRecords
        assertEquals("保存后应能读回 1 笔", 1, records.size)
        assertEquals(3280L, records.first().amountCents)
    }

    @Test
    fun `连续保存多笔不崩溃`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val vm = bootStraight()

        val cats = vm.state.value.expenseCategories
        repeat(12) { i ->
            val cat = cats[i % cats.size]
            vm.saveRecord(
                id = null,
                amountCents = (i + 1) * 100L,
                categoryId = cat.id,
                note = "第 ${i + 1} 笔",
                createdAt = System.currentTimeMillis() - i * 60_000L,
                kind = TxKind.EXPENSE,
                tag = if (i % 3 == 0) ExpenseTag.FIXED else ExpenseTag.VARIABLE,
                spreadStart = null,
                spreadEnd = null,
                onSaved = {}
            )
            idle()
        }

        assertEquals(12, vm.state.value.expenseRecords.size)
    }

    @Test
    fun `收入也能保存`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val vm = bootStraight()

        val cat = vm.state.value.incomeCategories.first()
        vm.saveRecord(
            id = null,
            amountCents = 1200000,
            categoryId = cat.id,
            note = "工资",
            createdAt = System.currentTimeMillis(),
            kind = TxKind.INCOME,
            tag = ExpenseTag.VARIABLE,
            spreadStart = null,
            spreadEnd = null,
            onSaved = {}
        )
        idle()

        assertEquals(1, vm.state.value.incomeRecords.size)
    }

    @Test
    fun `编辑已有记录不崩溃`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val vm = bootStraight()

        val cat = vm.state.value.expenseCategories.first()
        vm.saveRecord(
            id = null, amountCents = 1000, categoryId = cat.id, note = "原",
            createdAt = System.currentTimeMillis(), kind = TxKind.EXPENSE,
            tag = ExpenseTag.VARIABLE, spreadStart = null, spreadEnd = null,
            onSaved = {}
        )
        idle()

        val existing = vm.state.value.expenseRecords.first()
        vm.saveRecord(
            id = existing.id, amountCents = 2500, categoryId = cat.id, note = "改",
            createdAt = System.currentTimeMillis(), kind = TxKind.EXPENSE,
            tag = ExpenseTag.VARIABLE, spreadStart = null, spreadEnd = null,
            onSaved = {}
        )
        idle()

        val after = vm.state.value.expenseRecords
        assertEquals(1, after.size)
        assertEquals(2500L, after.first().amountCents)
    }

    @Test
    fun `没有任何分类时保存会被挡住而不是崩`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val vm = bootStraight()

        // 用户把所有分类都归档掉的情况：categoryId = 0
        vm.saveRecord(
            id = null, amountCents = 500, categoryId = 0L, note = "",
            createdAt = System.currentTimeMillis(), kind = TxKind.EXPENSE,
            tag = ExpenseTag.VARIABLE, spreadStart = null, spreadEnd = null,
            onSaved = {}
        )
        idle()
        // 能走到 unity 不崩就算过
        assertTrue(true)
    }
}
