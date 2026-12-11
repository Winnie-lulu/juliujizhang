package com.sauce.bubbleledger

import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.WidgetData
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * 覆盖真机上闪退的那条路径：**用户点保存的同时，小组件在后台线程刷新**。
 *
 * 修复前，每次 `LedgerRepository(...)` 都新建一个 SQLiteOpenHelper，
 * 两条链路各持一个连接去抢同一个库的写锁。真机上写锁超时抛
 * SQLiteDatabaseLockedException，异常从协程冒到主线程 —— 点保存就闪退。
 *
 * 修复后 helper 全进程唯一，这个测试就是它的回归守卫。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConcurrentAccessTest {

    private lateinit var context: android.content.Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
    }

    @After
    fun tearDown() {
        context.deleteDatabase("bubble_ledger.db")
        DbHelper.resetForTests()
    }

    @Test
    fun `多处同时拿库是同一个连接`() {
        val a = DbHelper(context).writable
        val b = DbHelper(context).writable
        assertTrue("必须复用同一份 SQLiteDatabase", a === b)
    }

    @Test
    fun `保存的同时小组件反复刷新不抛异常`() {
        val setup = LedgerRepository(context)
        val expenseCats = setup.expenseCategories()
        assertTrue(expenseCats.isNotEmpty())

        val errors = java.util.Collections.synchronizedList(mutableListOf<Throwable>())
        val saved = AtomicInteger(0)
        val latch = CountDownLatch(2)

        // 线程 A：模拟用户连续点保存
        Thread {
            try {
                repeat(40) { i ->
                    val repo = LedgerRepository(context)
                    repo.insertRecord(
                        amountCents = (i + 1) * 10L,
                        categoryId = expenseCats[i % expenseCats.size].id,
                        note = "并发第 $i 笔",
                        createdAt = System.currentTimeMillis() - i * 1000L,
                        kind = TxKind.EXPENSE
                    )
                    saved.incrementAndGet()
                }
            } catch (t: Throwable) {
                errors += t
            } finally {
                latch.countDown()
            }
        }.start()

        // 线程 B：模拟小组件后台刷新（每次新建 Repository 读库）
        Thread {
            try {
                repeat(40) {
                    WidgetData.load(context)
                }
            } catch (t: Throwable) {
                errors += t
            } finally {
                latch.countDown()
            }
        }.start()

        assertTrue("并发读写必须在 60 秒内完成", latch.await(60, TimeUnit.SECONDS))

        if (errors.isNotEmpty()) {
            val first = errors.first()
            throw AssertionError(
                "并发访问抛了 ${errors.size} 个异常，第一个是：${first::class.java.name}: ${first.message}",
                first
            )
        }

        assertEquals(40, saved.get())
        assertEquals(40, LedgerRepository(context).allRecords().size)
    }

    @Test
    fun `反复新建 Repository 不会重复建表或重复插种子`() {
        repeat(20) { LedgerRepository(context) }
        val repo = LedgerRepository(context)
        // 默认 8 个支出 + 3 个收入，重复建库会翻倍
        assertEquals(8, repo.expenseCategories().size)
        assertEquals(3, repo.incomeCategories().size)
    }
}
