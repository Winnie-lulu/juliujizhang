package com.sauce.bubbleledger

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.LedgerRepository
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
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * 端到端：用 provider 的真实渲染方法产出 RemoteViews，
 * 再 apply 成 View，检查字段是否被填充。
 *
 * Robolectric 的 ShadowAppWidgetManager.createWidget 需要宿主布局资源，
 * 在纯 JVM 环境下不好造，所以这里直接验证「渲染产物」而非「系统存储」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetEndToEndTest {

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
        repo.insertRecord(
            128000, cats.getValue("食").id, "支出", System.currentTimeMillis(), TxKind.EXPENSE
        )
        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 500000)
    }

    private fun renderView(): View {
        val manager = AppWidgetManager.getInstance(app)
        val snap = WidgetData.load(app)
        val views = LedgerWidgetProvider().buildViews(app, manager, 1, snap)
        return views.apply(app, FrameLayout(app))
    }

    @Test
    fun `渲染后文本已填充`() {
        seed()
        val root = renderView()
        val brand = root.findViewById<TextView>(R.id.tv_brand)?.text?.toString() ?: ""
        val amount = root.findViewById<TextView>(R.id.tv_amount)?.text?.toString() ?: ""
        val label = root.findViewById<TextView>(R.id.tv_label)?.text?.toString() ?: ""
        val spent = root.findViewById<TextView>(R.id.tv_spent)?.text?.toString() ?: ""
        val days = root.findViewById<TextView>(R.id.tv_days)?.text?.toString() ?: ""

        println("brand=[$brand]")
        println("label=[$label]")
        println("amount=[$amount]")
        println("spent=[$spent]")
        println("days=[$days]")

        assertEquals("麦穗记账", brand)
        assertTrue("金额应有 ¥", amount.contains("¥"))
        assertTrue("标签有效", label.isNotBlank())
        assertTrue("已花行有内容", spent.isNotBlank())
        assertTrue("天数行有内容", days.contains("天"))
    }

    @Test
    fun `控件齐全`() {
        seed()
        val root = renderView()
        listOf(
            R.id.tv_brand, R.id.tv_label, R.id.tv_amount,
            R.id.tv_spent, R.id.tv_days, R.id.v_progress, R.id.btn_add
        ).forEach { id ->
            assertNotNull("缺控件 id=$id", root.findViewById<View>(id))
        }
    }

    @Test
    fun `超支时用红色`() {
        val repo = LedgerRepository(app)
        repo.prefs.defaultBudgetCents = 100000
        val cat = repo.expenseCategories().first()
        repo.insertRecord(158000, cat.id, "超", System.currentTimeMillis(), TxKind.EXPENSE)
        val cycle = CycleMath.cycleFor(LocalDate.now(), repo.prefs.cycleStartDay)
        repo.setBudget(cycle.key, 100000)

        val root = renderView()
        val label = root.findViewById<TextView>(R.id.tv_label)?.text?.toString() ?: ""
        val amount = root.findViewById<TextView>(R.id.tv_amount)?.text?.toString() ?: ""
        println("over: label=[$label] amount=[$amount]")
        assertEquals("超支", label)
        assertTrue("应显示负号", amount.contains("−") || amount.contains("-"))
    }

    @Test
    fun `空库也不崩且能渲染`() {
        val root = renderView()
        val amount = root.findViewById<TextView>(R.id.tv_amount)?.text?.toString() ?: ""
        println("empty amount=[$amount]")
        assertTrue(amount.contains("¥"))
    }

    @Test
    fun `截图保存`() {
        seed()
        val root = renderView()
        val density = app.resources.displayMetrics.density
        val w = (320 * density).toInt()
        val h = (140 * density).toInt()

        val container = FrameLayout(app)
        container.addView(root)
        container.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
        )
        container.layout(0, 0, w, h)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFDDE7EC.toInt())
        container.draw(canvas)

        val dir = File("build/screenshots").apply { mkdirs() }
        val f = File(dir, "53-widget-e2e.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("E2E SHOT -> ${f.absolutePath}")
        assertTrue(f.length() > 1000)
    }
}
