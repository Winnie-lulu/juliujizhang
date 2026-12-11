package com.sauce.bubbleledger

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Schema
import com.sauce.bubbleledger.ui.LedgerViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

/**
 * vivo 真机上出现的 `no such column: c.icon`。
 *
 * 成因：用户的库是很早的原型版本建的，`categories` 表连 icon 列都没有；
 * 而 `user_version` 早就被抬到当前版本，`onUpgrade` 永远不会再触发，
 * 于是缺列一直补不上，一查就报错，整个账本打不开。
 *
 * 修法：启动时无条件跑一次全量结构校验。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MissingColumnHealTest {

    private lateinit var app: android.app.Application

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication()
        app.deleteDatabase(Schema.DB_NAME)
        DbHelper.resetForTests()
    }

    @After
    fun tearDown() {
        app.deleteDatabase(Schema.DB_NAME)
        DbHelper.resetForTests()
    }

    /** 造一个「缺 icon 列、但版本号已经是 7」的坏库。 */
    private fun makeBrokenDb() {
        val path = app.getDatabasePath(Schema.DB_NAME).also { it.parentFile?.mkdirs() }
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)

        db.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                color INTEGER NOT NULL DEFAULT 4294901760,
                sort INTEGER NOT NULL DEFAULT 0,
                archived INTEGER NOT NULL DEFAULT 0,
                kind INTEGER NOT NULL DEFAULT 0,
                monthly_budget_cents INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                amount_cents INTEGER NOT NULL,
                category_id INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                kind INTEGER NOT NULL DEFAULT 0,
                tag INTEGER NOT NULL DEFAULT 1,
                spread_start INTEGER,
                spread_end INTEGER
            )
            """.trimIndent()
        )
        db.execSQL("CREATE TABLE budgets (cycle_key TEXT PRIMARY KEY, amount_cents INTEGER NOT NULL)")

        val values = ContentValues().apply {
            put("name", "食")
            put("color", 0xFFD9A441L)
            put("sort", 0)
            put("archived", 0)
            put("kind", 0)
            put("monthly_budget_cents", 0)
        }
        db.insertOrThrow("categories", null, values)

        val rec = ContentValues().apply {
            put("amount_cents", 1200)
            put("category_id", 1)
            put("note", "旧账")
            put("created_at", System.currentTimeMillis())
            put("kind", 0)
            put("tag", 1)
        }
        db.insertOrThrow("records", null, rec)

        // 关键：版本号已经是最新，onUpgrade 不会再跑
        db.version = Schema.DB_VERSION
        db.close()
    }

    @Test
    fun `版本号已是最新但缺列时 启动校验能补上`() {
        makeBrokenDb()

        // 先确认这个库确实是坏的
        val raw = SQLiteDatabase.openOrCreateDatabase(app.getDatabasePath(Schema.DB_NAME), null)
        val hasIcon = raw.rawQuery("PRAGMA table_info(categories)", null).use { c ->
            var found = false
            while (c.moveToNext()) if (c.getString(1) == "icon") found = true
            found
        }
        raw.close()
        assertTrue("前置条件：造出来的库不该有 icon 列", !hasIcon)

        // 跑启动校验
        DbHelper.ensureSchema(app)

        // 补完之后能正常查出来
        val repo = LedgerRepository(app)
        val cats = repo.expenseCategories()
        assertEquals("旧分类要保住", 1, cats.size)
        assertEquals("食", cats.first().name)
        assertNotNull("icon 列要有值", cats.first().icon)

        val records = repo.allRecords()
        assertEquals("旧账也要保住", 1, records.size)
    }

    @Test
    fun `坏库不会让 ViewModel 读不出数据`() {
        makeBrokenDb()

        val vm = LedgerViewModel(app)
        val deadline = System.currentTimeMillis() + 15_000
        while (vm.state.value.loading && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
            shadowOf(Looper.getMainLooper()).idle()
        }
        shadowOf(Looper.getMainLooper()).idle()

        val state = vm.state.value
        assertEquals("不该落到错误兜底", null, state.loadError)
        assertTrue("分类要读出来", state.expenseCategories.isNotEmpty())
        assertEquals("旧账要读出来", 1, state.expenseRecords.size)
    }

    @Test
    fun `补列是幂等的 跑多次不出错`() {
        makeBrokenDb()
        repeat(3) { DbHelper.ensureSchema(app) }
        val repo = LedgerRepository(app)
        assertEquals(1, repo.expenseCategories().size)
    }
}
