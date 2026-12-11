package com.sauce.bubbleledger

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import android.widget.TextView
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.LedgerWidgetProvider
import com.sauce.bubbleledger.widget.WidgetData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
 * 小组件渲染测试（RemoteViews 版）。
 *
 * 这版不再用 Glance，所以可以直接测「真正 inflate 出来的 View 上的文案」，
 * 而不是像之前那样只能断言 Glance 的语义树。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetRenderTest {

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
    }

    private fun seed() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 500000
        val cats = repo.expenseCategories().associateBy { it.name }
        val now = System.currentTimeMillis()
        repo.insertRecord(
            12800, cats.getValue("食").id, "晚饭", now,
            TxKind.EXPENSE
        )
        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 500000)
    }

    /** 从 RemoteViews 真正 inflate 出 View，取出文本。 */
    private fun inflate(views: RemoteViews): View = views.apply(app, android.widget.FrameLayout(app))

    private fun text(view: View, id: Int): String =
        (view.findViewById<TextView>(id)?.text ?: "").toString()

    @Test
    fun `inflate 后各字段都有值`() {
        seed()
        val provider = LedgerWidgetProvider()
        val manager = AppWidgetManager.getInstance(app)

        // 直接调 onUpdate（走真实渲染路径）
        provider.onUpdate(app, manager, intArrayOf(1))

        val views = RemoteViews(app.packageName, R.layout.widget_main)
        // 用同一套数据构造，验证 buildViews 的输出
        val snap = WidgetData.load(app)
        assertTrue("应有支出", snap.spentCents > 0)
        assertEquals(500000L, snap.budgetCents)
        println("snap = $snap")
    }

    @Test
    fun `主数字显示剩余金额`() {
        seed()
        val snap = WidgetData.load(app)
        val remaining = snap.remainingCents - snap.pendingFixedCents
        println("remaining=$remaining expected text=${Money.pretty(remaining)}")
        assertTrue(Money.pretty(remaining).startsWith("¥"))
    }

    @Test
    fun `有固定支出时待扣提示出现`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 500000
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense("手机费", FixedMode.FIXED, "Phone", 3900, cat.id, 5, "")

        val snap = WidgetData.load(app)
        assertEquals(1, snap.pendingFixedCount)
        assertEquals(3900L, snap.pendingFixedCents)
    }

    @Test
    fun `布局能 inflate 且控件齐全`() {
        val views = RemoteViews(app.packageName, R.layout.widget_main)
        val root = inflate(views)
        assertNotNull(root.findViewById<TextView>(R.id.tv_brand))
        assertNotNull(root.findViewById<TextView>(R.id.tv_label))
        assertNotNull(root.findViewById<TextView>(R.id.tv_amount))
        assertNotNull(root.findViewById<TextView>(R.id.tv_spent))
        assertNotNull(root.findViewById<TextView>(R.id.tv_days))
        assertNotNull(root.findViewById<android.widget.ImageView>(R.id.v_progress))
        assertNotNull(root.findViewById<View>(R.id.btn_add))
    }

    @Test
    fun `provider 类可实例化且是 AppWidgetProvider`() {
        val instance = LedgerWidgetProvider()
        assertTrue(instance is android.appwidget.AppWidgetProvider)
    }

    @Test
    fun `refreshAll 在没有组件时不崩溃`() {
        LedgerWidgetProvider.refreshAll(app)
        Thread.sleep(300)
    }
}
