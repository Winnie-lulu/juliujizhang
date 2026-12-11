package com.sauce.bubbleledger

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.AppRoot
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.Route
import com.sauce.bubbleledger.ui.theme.BubbleTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenShotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun launch(themeMode: Int = com.sauce.bubbleledger.data.Prefs.THEME_LIGHT): LedgerViewModel {
        val vm = LedgerViewModel(compose.activity.application)
        compose.setContent { BubbleTheme(themeMode = themeMode) { AppRoot(vm) } }
        compose.waitForIdle()
        compose.waitUntil(20_000) { !vm.state.value.loading }
        compose.waitForIdle()
        return vm
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val decor = compose.activity.window.decorView
        val metrics = compose.activity.resources.displayMetrics
        val w = if (decor.width > 0) decor.width else metrics.widthPixels
        val h = if (decor.height > 0) decor.height else metrics.heightPixels
        if (decor.width <= 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, w, h)
            compose.waitForIdle()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bmp))
        val dir = File("build/screenshots").apply { mkdirs() }
        val f = File(dir, "$name.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT -> ${f.absolutePath} (${w}x$h)")
        assertTrue(f.length() > 1000)
    }

    private fun seed() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 800000

        val exp = repo.expenseCategories().associateBy { it.name }
        val inc = repo.incomeCategories().associateBy { it.name }
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 24 * hour

        // 收入
        repo.insertRecord(1200000, inc.getValue("工资").id, "10月工资", now - 20 * day, TxKind.INCOME)
        repo.insertRecord(86000, inc.getValue("收入探索").id, "AI 小说分成", now - 5 * day, TxKind.INCOME)
        repo.insertRecord(32000, inc.getValue("收入探索").id, "公众号流量主", now - 12 * day, TxKind.INCOME)

        // 支出：固定
        repo.insertRecord(3900, exp.getValue("住").id, "手机费", now - 18 * day, TxKind.EXPENSE, com.sauce.bubbleledger.data.ExpenseTag.FIXED)
        repo.insertRecord(2500, exp.getValue("娱乐").id, "视频会员", now - 8 * day, TxKind.EXPENSE, com.sauce.bubbleledger.data.ExpenseTag.FIXED)
        // 支出：非固定
        repo.insertRecord(3280, exp.getValue("食").id, "楼下牛肉面", now - hour, TxKind.EXPENSE)
        repo.insertRecord(1800, exp.getValue("食").id, "早餐豆浆", now - 2 * hour, TxKind.EXPENSE)
        repo.insertRecord(12900, exp.getValue("衣").id, "换季卫衣", now - day, TxKind.EXPENSE)
        repo.insertRecord(600, exp.getValue("行").id, "地铁", now - day, TxKind.EXPENSE)
        repo.insertRecord(4800, exp.getValue("学习").id, "错题本", now - 3 * day, TxKind.EXPENSE)

        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 800000)

        // 固定支出：三种模式
        repo.insertFixedExpense("手机费", com.sauce.bubbleledger.data.FixedMode.FIXED, "Phone", 3900, exp.getValue("住").id, 5, "含宽带")
        repo.insertFixedExpense("视频会员", com.sauce.bubbleledger.data.FixedMode.FIXED, "Play", 2500, exp.getValue("娱乐").id, 18, "年付折后")
        repo.insertFixedExpense("生活费", com.sauce.bubbleledger.data.FixedMode.VARIABLE, "Heart", 100000, exp.getValue("其他").id, 10, "浮动，按月调整")
        repo.insertFixedExpense("补课费", com.sauce.bubbleledger.data.FixedMode.VARIABLE, "Gift", 50000, exp.getValue("其他").id, 25, "")
        repo.insertFixedExpense("电费", com.sauce.bubbleledger.data.FixedMode.METERED, "Bolt", 0, exp.getValue("住").id, 20, "")
        repo.insertFixedExpense("水费", com.sauce.bubbleledger.data.FixedMode.METERED, "Droplet", 0, exp.getValue("住").id, 20, "")

        // 勾一个
        val talk = repo.fixedExpenses().first { it.name == "手机费" }
        val chargeDate = CycleMath.chargeDateIn(cycle, talk.chargeDay)
        repo.putFixedStatus(talk.id, chargeDate.toString(), true, false, 3900, null)

        // 攒钱计划
        repo.insertSavingsGoal("买相机", 500000)
        repo.insertSavingsGoal("旅行基金", 1000000)
    }

    @Test
    fun expenseTab() {
        seed()
        launch()
        capture("20-expense")
    }

    @Test
    fun incomeTab() {
        seed()
        val vm = launch()
        vm.switchTab(Route.Income)
        compose.waitForIdle()
        capture("21-income")
    }

    @Test
    fun historyTab() {
        seed()
        val vm = launch()
        vm.switchTab(Route.History)
        compose.waitForIdle()
        capture("22-history")
    }

    @Test
    fun mineTab() {
        seed()
        val vm = launch()
        vm.switchTab(Route.Mine)
        compose.waitForIdle()
        capture("23-mine")
    }

    @Test
    fun fixedList() {
        seed()
        val vm = launch()
        vm.open(Route.Fixed)
        compose.waitForIdle()
        capture("24-fixed")
    }

    @Test
    fun savingsList() {
        seed()
        val vm = launch()
        vm.open(Route.Savings)
        compose.waitForIdle()
        capture("25-savings")
    }

    @Test
    fun categoriesPage() {
        seed()
        val vm = launch()
        vm.open(Route.Categories)
        compose.waitForIdle()
        capture("26-categories")
    }

    @Test
    fun addExpense() {
        seed()
        val vm = launch()
        vm.open(Route.Add(kind = TxKind.EXPENSE))
        compose.waitForIdle()
        capture("27-add-expense")
    }

    @Test
    fun addIncome() {
        seed()
        val vm = launch()
        vm.open(Route.Add(kind = TxKind.INCOME))
        compose.waitForIdle()
        capture("28-add-income")
    }

    @Test
    fun fixedEdit() {
        seed()
        val vm = launch()
        vm.open(Route.FixedEdit())
        compose.waitForIdle()
        capture("29-fixed-edit")
    }

    @Test
    fun cycleDetail() {
        seed()
        val vm = launch()
        val cycle = CycleMath.cycleFor(LocalDate.now(), vm.state.value.startDay)
        vm.open(Route.CycleDetail(cycle.key))
        compose.waitForIdle()
        Thread.sleep(500)
        compose.waitForIdle()
        capture("30-cycle-detail")
    }

    @Test
    fun settingsPage() {
        seed()
        val vm = launch()
        vm.open(Route.Settings)
        compose.waitForIdle()
        capture("31-settings")
    }

    /** 夜间模式：确认是暖褐纸底，不是纯黑。 */
    @Test
    fun darkExpense() {
        seed()
        launch(com.sauce.bubbleledger.data.Prefs.THEME_DARK)
        capture("40-dark-expense")
    }

    @Test
    fun darkSettings() {
        seed()
        val vm = launch(com.sauce.bubbleledger.data.Prefs.THEME_DARK)
        vm.open(Route.Settings)
        compose.waitForIdle()
        capture("41-dark-settings")
    }
}
