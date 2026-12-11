package com.sauce.bubbleledger

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.LedgerWidgetProvider
import com.sauce.bubbleledger.widget.WidgetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * 小组件**真正渲染**验证。
 *
 * 两个重点：
 *  1. 把 `buildViews` 产出的 RemoteViews 真的 apply 出来，读控件上的文字，
 *     而不是只看数据模型；
 *  2. 用 **sdk = 30**（和用户手机 Android 11 一致）跑，
 *     这样才能抓出「用了高版本 API」这类只在老系统上炸的问题。
 *
 * 背景：进度条原先把 `RemoteViews.setViewLayoutWidth` 当万能方案，
 * 但它是 API 31 才有的方法。Android 11 上会抛 NoSuchMethodError，
 * 被 paint() 的兜底 catch 吃掉 → 小组件永远显示「点一下打开账本」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRealRenderTest {

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
    }

    private fun seed() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 500000
        val cats = repo.expenseCategories().associateBy { it.name }
        repo.insertRecord(12800, cats.getValue("食").id, "晚饭", System.currentTimeMillis(), TxKind.EXPENSE)
        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 500000)
    }

    private fun render(): View {
        val provider = LedgerWidgetProvider()
        val manager = AppWidgetManager.getInstance(app)
        val snap = WidgetData.load(app)
        val views = provider.buildViews(app, manager, 1, snap)
        return views.apply(app, FrameLayout(app))
    }

    private fun text(root: View, id: Int): String =
        (root.findViewById<TextView>(id)?.text ?: "").toString()

    @Test
    fun `Android 11 上 buildViews 不抛异常 主数字有真实金额`() {
        seed()
        val root = render()

        val amount = text(root, R.id.tv_amount)
        println("tv_amount = $amount")
        assertTrue("主数字不能是空的，实际='$amount'", amount.isNotBlank())
        assertTrue("主数字必须是金额，实际='$amount'", amount.contains("¥"))

        val label = text(root, R.id.tv_label)
        assertTrue("标签不能为空", label.isNotBlank())
        println("tv_label = $label")
        println("tv_spent = ${text(root, R.id.tv_spent)}")
        println("tv_days  = ${text(root, R.id.tv_days)}")
    }

    @Test
    fun `进度条用 level 表达 且在 Android 11 上可见`() {
        seed()
        val root = render()

        val bar = root.findViewById<ImageView>(R.id.v_progress)
        assertNotNull("进度条控件必须在", bar)
        assertEquals("有支出时进度条必须可见", View.VISIBLE, bar.visibility)
        assertTrue(
            "进度必须用 ClipDrawable 的 level 表达（1..10000），实际=${bar.drawable?.level}",
            (bar.drawable?.level ?: 0) in 1..10_000
        )
    }

    @Test
    fun `超支时进度条换成赭红而不崩溃`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 1000
        val cat = repo.expenseCategories().first()
        repo.insertRecord(90000, cat.id, "大额", System.currentTimeMillis(), TxKind.EXPENSE)
        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 1000)

        val root = render()
        val amount = text(root, R.id.tv_amount)
        println("over-budget amount = $amount")
        assertTrue("超支也要有金额显示", amount.contains("¥"))

        val bar = root.findViewById<ImageView>(R.id.v_progress)
        assertNotNull(bar)
        // 超支时 progress 被 coerce 到 1.0，level 应是 10000
        assertEquals(10_000, bar.drawable?.level)
    }

    @Test
    fun `没有预算时显示已花 而不是空`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 0
        val cat = repo.expenseCategories().first()
        repo.insertRecord(5000, cat.id, "午饭", System.currentTimeMillis(), TxKind.EXPENSE)

        val root = render()
        val amount = text(root, R.id.tv_amount)
        assertTrue("没预算时主数字应是已花金额，实际='$amount'", amount.contains("¥"))
        assertEquals(Money.pretty(5000), text(root, R.id.tv_amount))
        assertEquals("点开设个预算吧", text(root, R.id.tv_spent))
    }

    @Test
    fun `空账本也能渲染出可看的内容`() {
        LedgerRepository(app) // 建库
        val root = render()
        val amount = text(root, R.id.tv_amount)
        assertTrue("空账本也要有金额，实际='$amount'", amount.contains("¥"))
        assertTrue("标签不能为空", text(root, R.id.tv_label).isNotBlank())
    }
}
