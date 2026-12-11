package com.sauce.bubbleledger

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.AppRoot
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.Route
import com.sauce.bubbleledger.ui.theme.BubbleTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 验证「保存之后界面会不会跟着变」。
 *
 * 关键：不能靠 `loading` 判断是否保存完 —— 保存前 loading 早就是 false 了。
 * 必须轮询真正的条件（state 里出现新分类 / 屏幕上出现新文字）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CategoryRefreshTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun resetDb() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
        LedgerRepository(app)
    }

    /** 反复 idle 主线程 + 睡一会儿，最多等 [timeoutMs]。 */
    private fun pump(timeoutMs: Long = 8_000, until: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (until()) return
            Thread.sleep(25)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun launch(view: Route): LedgerViewModel {
        val vm = LedgerViewModel(compose.activity.application)
        compose.setContent { BubbleTheme { AppRoot(vm) } }
        compose.waitForIdle()
        pump { !vm.state.value.loading }
        pump { vm.state.value.expenseCategories.isNotEmpty() }
        vm.open(view)
        compose.waitForIdle()
        return vm
    }

    private fun hasText(text: String): Boolean =
        compose.onAllNodesWithText(text, useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()

    @Test
    fun `在分类页保存一个新分类 数据与界面都要更新`() {
        resetDb()
        val vm = launch(Route.Categories)
        compose.waitForIdle()

        assertTrue("保存前不该有「奶茶」", !hasText("奶茶"))

        vm.saveCategory(
            id = null,
            name = "奶茶",
            icon = "Food",
            color = 0xFFD9A441L,
            kind = TxKind.EXPENSE,
            monthlyBudgetCents = 0L
        ) {}
        pump { vm.state.value.expenseCategories.any { it.name == "奶茶" } }

        val names = vm.state.value.expenseCategories.map { it.name }
        assertTrue("state 里必须出现「奶茶」，实际=$names", names.contains("奶茶"))

        pump { hasText("奶茶") }
        assertTrue("分类页必须渲染出「奶茶」", hasText("奶茶"))
    }

    @Test
    fun `新建分类后用它记一笔 数据与界面都要更新`() {
        resetDb()
        val vm = launch(Route.Expense)
        compose.waitForIdle()

        vm.saveCategory(
            id = null, name = "奶茶", icon = "Food", color = 0xFFD9A441L,
            kind = TxKind.EXPENSE, monthlyBudgetCents = 0L
        ) {}
        pump { vm.state.value.expenseCategories.any { it.name == "奶茶" } }

        val cat = vm.state.value.expenseCategories.firstOrNull { it.name == "奶茶" }
        assertTrue("新分类必须能读到", cat != null)

        vm.saveRecord(
            id = null,
            amountCents = 1800,
            categoryId = cat!!.id,
            note = "珍珠奶茶",
            createdAt = System.currentTimeMillis(),
            kind = TxKind.EXPENSE,
            tag = com.sauce.bubbleledger.data.ExpenseTag.VARIABLE,
            spreadStart = null,
            spreadEnd = null,
            onSaved = {}
        )
        pump { vm.state.value.expenseRecords.any { it.note == "珍珠奶茶" } }

        assertEquals(
            "账单要记上",
            1,
            vm.state.value.expenseRecords.count { it.note == "珍珠奶茶" }
        )

        pump { hasText("珍珠奶茶") }
        assertTrue("支出页要渲染出这笔账", hasText("珍珠奶茶"))
    }

    @Test
    fun `选调色板颜色后 颜色值必须还是合法 ARGB`() {
        resetDb()
        val vm = launch(Route.Categories)

        // 直接跑一遍纯度校验：所有默认分类的颜色都要能被 Compose 正确解析
        // （Color(Long) 只认低 32 位 ARGB；如果是 ULong 打包值，会变成透明）
        val cats = vm.state.value.expenseCategories
        cats.forEach { cat ->
            val argb = cat.color and 0xFFFFFFFFL
            assertTrue(
                "分类「${cat.name}」的颜色 0x${cat.color.toString(16)} 不是合法 ARGB",
                argb in 1..0xFFFFFFFFL && (argb ushr 24) != 0L
            )
        }
    }
}
