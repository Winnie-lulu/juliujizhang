package com.sauce.bubbleledger

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.sauce.bubbleledger.data.LedgerRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 回归测试：1.4 版给 fixed_expenses 加了 icon 列但忘了升 DB_VERSION，
 * 导致老用户库里没有这一列，一查就 "no such column: icon"，
 * App 和小部件全部读不出数据。
 *
 * 这里手工造一个「缺 icon 列的 v3 库」，再用当前代码打开，验证能自愈。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SchemaUpgradeTest {

    private lateinit var app: Context

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase(DB_NAME)
        com.sauce.bubbleledger.data.DbHelper.resetForTests()
    }

    @Test
    fun `缺 icon 列的旧库升级后能正常读取`() {
        // 1. 手工造一个「老结构」数据库：没有 icon 列，version=3
        val old = SQLiteDatabase.openOrCreateDatabase(
            app.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() },
            null
        )
        old.execSQL(
            """
            CREATE TABLE fixed_expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                mode INTEGER NOT NULL DEFAULT 0,
                amount_cents INTEGER NOT NULL,
                category_id INTEGER NOT NULL,
                charge_day INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                active INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        old.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                icon TEXT NOT NULL,
                color INTEGER NOT NULL,
                sort INTEGER NOT NULL DEFAULT 0,
                archived INTEGER NOT NULL DEFAULT 0,
                kind INTEGER NOT NULL DEFAULT 0,
                monthly_budget_cents INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        old.execSQL(
            """
            CREATE TABLE records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount_cents INTEGER NOT NULL,
                category_id INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                kind INTEGER NOT NULL DEFAULT 0,
                tag INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        old.execSQL("CREATE TABLE budgets (cycle_key TEXT PRIMARY KEY, amount_cents INTEGER NOT NULL)")
        old.execSQL(
            """
            CREATE TABLE fixed_paid (
                fixed_id INTEGER NOT NULL,
                period_key TEXT NOT NULL,
                paid_at INTEGER NOT NULL,
                PRIMARY KEY (fixed_id, period_key)
            )
            """.trimIndent()
        )
        old.version = 3
        old.close()

        // 2. 用当前代码打开 —— 应触发 onUpgrade 并把缺的列补上
        val repo = LedgerRepository(app)

        // 3. 读取不能抛异常（这条是本次事故的直接症状）
        val fixed = repo.fixedExpenses(includeInactive = true)
        assertTrue("升级后应能读取固定支出（可以为空）", fixed.isEmpty() || fixed.isNotEmpty())

        // 4. 真正写一条，验证 icon 列存在且可读
        val cat = repo.expenseCategories().first()
        repo.insertFixedExpense(
            "网费", com.sauce.bubbleledger.data.FixedMode.FIXED, "Wifi",
            6000, cat.id, 10, ""
        )
        val created = repo.fixedExpenses().first { it.name == "网费" }
        assertEquals("Wifi", created.icon)
        assertEquals(6000L, created.amountCents)
    }

    @Test
    fun `缺固定支出表的旧库也能自愈`() {
        val old = SQLiteDatabase.openOrCreateDatabase(
            app.getDatabasePath(DB_NAME).also { it.parentFile?.mkdirs() },
            null
        )
        old.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                icon TEXT NOT NULL,
                color INTEGER NOT NULL,
                sort INTEGER NOT NULL DEFAULT 0,
                archived INTEGER NOT NULL DEFAULT 0,
                kind INTEGER NOT NULL DEFAULT 0,
                monthly_budget_cents INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        old.execSQL(
            """
            CREATE TABLE records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount_cents INTEGER NOT NULL,
                category_id INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                kind INTEGER NOT NULL DEFAULT 0,
                tag INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        old.version = 3
        old.close()

        val repo = LedgerRepository(app)
        assertTrue(repo.fixedExpenses(includeInactive = true).isEmpty())
        // 分类种子仍应存在
        assertTrue(repo.expenseCategories().isNotEmpty())
    }

    @Test
    fun `重复打开数据库不会重建或丢数据`() {
        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().first()
        repo.insertRecord(1234, cat.id, "测试", System.currentTimeMillis(),
            com.sauce.bubbleledger.data.TxKind.EXPENSE)

        // 新建一个 repo（相当于重启 App）
        val repo2 = LedgerRepository(app)
        assertEquals(1, repo2.allRecords().count { it.note == "测试" })
    }

    companion object {
        private const val DB_NAME = "bubble_ledger.db"
    }
}
