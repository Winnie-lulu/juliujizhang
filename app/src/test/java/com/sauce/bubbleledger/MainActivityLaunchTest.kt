package com.sauce.bubbleledger

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 真正启动 MainActivity，抓「一打开就闪退」。
 * 之前只测 ViewModel 和 Screen，没测过带 Theme 的完整 Activity 启动路径。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityLaunchTest {

    @Test
    fun `冷启动不崩溃`() {
        RuntimeEnvironment.getApplication().deleteDatabase("bubble_ledger.db")
        val intent = Intent(
            ApplicationProvider.getApplicationContext(),
            MainActivity::class.java
        )
        val controller = Robolectric.buildActivity(MainActivity::class.java, intent)
        val activity = controller.setup().get()
        assertNotNull("Activity 必须能创建", activity)
        assertTrue("Activity 不能已销毁", !activity.isFinishing)
    }

    @Test
    fun `带小组件跳转参数启动不崩溃`() {
        RuntimeEnvironment.getApplication().deleteDatabase("bubble_ledger.db")
        val intent = Intent(
            ApplicationProvider.getApplicationContext(),
            MainActivity::class.java
        ).putExtra(MainActivity.EXTRA_OPEN_ADD, true)
        val activity = Robolectric.buildActivity(MainActivity::class.java, intent)
            .setup().get()
        assertNotNull(activity)
    }

    @Test
    fun `已有数据库（模拟覆盖升级）启动不崩溃`() {
        val app = RuntimeEnvironment.getApplication()
        app.deleteDatabase("bubble_ledger.db")
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
        // 先建库写点数据，模拟用户已有账本
        val repo = com.sauce.bubbleledger.data.LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertRecord(1000, cat.id, "旧账", System.currentTimeMillis(),
            com.sauce.bubbleledger.data.TxKind.EXPENSE)
        repo.insertFixedExpense(
            "话费", com.sauce.bubbleledger.data.FixedMode.FIXED, "Phone",
            3900, cat.id, 5, ""
        )

        val intent = Intent(
            ApplicationProvider.getApplicationContext(),
            MainActivity::class.java
        )
        val activity = Robolectric.buildActivity(MainActivity::class.java, intent)
            .setup().get()
        assertNotNull(activity)
    }
}
