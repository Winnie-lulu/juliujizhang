package com.sauce.bubbleledger

import android.os.Looper
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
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
 * 分类的保存 / 编辑链路。
 *
 * UI 层「输入框 + AlertDialog」在 Robolectric 下会因为光标动画永远不 idle，
 * 没法可靠地做端到端点击测试，所以这里测到 ViewModel 为止；
 * 输入法过滤由 [TextInputLimitTest] 单独覆盖，
 * 「保存后界面会不会刷新」由 [CategoryRefreshTest] 覆盖。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CategorySaveTest {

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

    // ---------- 数据层 ----------

    @Test
    fun `仓储层插入分类后能读回`() {
        val repo = LedgerRepository(app)
        val before = repo.expenseCategories().size

        val id = repo.insertCategory("奶茶", "Food", 0xFFD9A441L, TxKind.EXPENSE, 0L)
        assertTrue("必须拿到自增 id", id > 0)

        val after = repo.expenseCategories()
        assertEquals(before + 1, after.size)
        assertTrue("新分类要在列表里", after.any { it.name == "奶茶" })
    }

    // ---------- ViewModel ----------

    @Test
    fun `新建支出分类后状态里要有`() {
        val vm = boot()
        val before = vm.state.value.expenseCategories.size
        var saved = false

        vm.saveCategory(
            id = null, name = "奶茶", icon = "Food", color = 0xFFD9A441L,
            kind = TxKind.EXPENSE, monthlyBudgetCents = 0L
        ) { saved = true }

        pump(vm) { vm.state.value.expenseCategories.any { it.name == "奶茶" } }

        val names = vm.state.value.expenseCategories.map { it.name }
        assertTrue("回调必须触发", saved)
        assertTrue("新分类必须出现在 state 里，实际=$names", names.contains("奶茶"))
        assertEquals(before + 1, names.size)
    }

    @Test
    fun `新建收入分类后状态里要有`() {
        val vm = boot()
        var saved = false

        vm.saveCategory(
            id = null, name = "稿费", icon = "Edit", color = 0xFF7A9159L,
            kind = TxKind.INCOME, monthlyBudgetCents = 0L
        ) { saved = true }

        pump(vm) { vm.state.value.incomeCategories.any { it.name == "稿费" } }
        val names = vm.state.value.incomeCategories.map { it.name }
        assertTrue(saved)
        assertTrue("收入新分类必须出现，实际=$names", names.contains("稿费"))
    }

    @Test
    fun `带月预算的新分类预算要存住`() {
        val vm = boot()

        vm.saveCategory(
            id = null, name = "吃饭", icon = "Food", color = 0xFFD9A441L,
            kind = TxKind.EXPENSE, monthlyBudgetCents = 150000L
        ) {}
        pump(vm) { vm.state.value.expenseCategories.any { it.name == "吃饭" } }

        val cat = vm.state.value.expenseCategories.firstOrNull { it.name == "吃饭" }
        assertEquals(150000L, cat?.monthlyBudgetCents)
    }

    @Test
    fun `编辑已有分类名称能改掉`() {
        val vm = boot()
        val target = vm.state.value.expenseCategories.first()

        vm.saveCategory(
            id = target.id, name = "改过的名字", icon = target.icon,
            color = target.color, kind = TxKind.EXPENSE, monthlyBudgetCents = 0L
        ) {}
        pump(vm) { vm.state.value.expenseCategories.any { it.name == "改过的名字" } }

        val names = vm.state.value.expenseCategories.map { it.name }
        assertTrue("改名必须生效，实际=$names", names.contains("改过的名字"))
        assertTrue("旧名字必须消失", !names.contains(target.name))
    }

    @Test
    fun `选调色板颜色后库里存的是合法 ARGB`() {
        val vm = boot()

        // 模拟用户从调色板选了麦金（修复前这里会存成 64 位打包值 → 全透明）
        vm.saveCategory(
            id = null, name = "奶茶", icon = "Food", color = 0xFFD9A441L,
            kind = TxKind.EXPENSE, monthlyBudgetCents = 0L
        ) {}
        pump(vm) { vm.state.value.expenseCategories.any { it.name == "奶茶" } }

        val cat = vm.state.value.expenseCategories.first { it.name == "奶茶" }
        assertEquals("颜色必须原样存住", 0xFFD9A441L, cat.color)
        assertTrue("alpha 必须是满的", (cat.color ushr 24) == 0xFFL)
    }
}
