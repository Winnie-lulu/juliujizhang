package com.sauce.bubbleledger

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.AppRoot
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.Route
import com.sauce.bubbleledger.ui.theme.BubbleTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 走完整 UI 路径复现「点保存闪退」：
 * 键盘输入金额 → 选分类 → 点「保存」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SaveClickTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun seedEmpty() {
        val app = compose.activity.application
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        LedgerRepository(app) // 触发建库
    }

    private fun launchToAdd(): LedgerViewModel {
        val vm = LedgerViewModel(compose.activity.application)
        compose.setContent { BubbleTheme { AppRoot(vm) } }
        compose.waitForIdle()
        compose.waitUntil(20_000) { !vm.state.value.loading }
        compose.waitForIdle()
        vm.open(Route.Add(kind = TxKind.EXPENSE))
        compose.waitForIdle()
        return vm
    }

    @Test
    fun `输入金额后点保存不崩溃`() {
        seedEmpty()
        val vm = launchToAdd()

        // 键盘输入 12.34
        listOf("1", "2", ".", "3", "4").forEach { key ->
            compose.onNodeWithText(key, useUnmergedTree = true).performClick()
            compose.waitForIdle()
        }

        compose.onNodeWithText("保存", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        compose.waitUntil(20_000) { !vm.state.value.loading }
        compose.waitForIdle()

        // 保存后应该退回支出页
        val records = vm.state.value.expenseRecords
        println("RECORDS AFTER SAVE = ${records.map { it.amountCents }}")
    }

    @Test
    fun `什么都不输入点保存也不崩`() {
        seedEmpty()
        val vm = launchToAdd()
        compose.onAllNodesWithText("保存", useUnmergedTree = true)[0].performClick()
        compose.waitForIdle()
        compose.waitUntil(20_000) { !vm.state.value.loading }
        compose.waitForIdle()
        println("STATE = ${vm.state.value.loadError}")
    }
}
