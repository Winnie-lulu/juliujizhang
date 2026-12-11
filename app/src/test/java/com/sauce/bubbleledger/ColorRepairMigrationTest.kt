package com.sauce.bubbleledger

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.sauce.bubbleledger.data.CustomMigrationProbe
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Schema
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * 老库里「颜色存成 64 位打包值」的坏数据，升级后必须自己修好。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ColorRepairMigrationTest {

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

    @Test
    fun `打包值颜色升级后被还原成合法 ARGB`() {
        // 造一个 v4 的旧库，塞一条坏颜色
        val path = app.getDatabasePath(Schema.DB_NAME).also { it.parentFile?.mkdirs() }
        val old = SQLiteDatabase.openOrCreateDatabase(path, null)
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
            "CREATE TABLE records (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "amount_cents INTEGER NOT NULL, category_id INTEGER NOT NULL, " +
                "note TEXT NOT NULL DEFAULT '', created_at INTEGER NOT NULL, " +
                "kind INTEGER NOT NULL DEFAULT 0, tag INTEGER NOT NULL DEFAULT 1, " +
                "spread_start INTEGER, spread_end INTEGER)"
        )

        // Color(0xFFD9A441).value.toLong() 这种打包值
        val packed = androidx.compose.ui.graphics.Color(0xFFD9A441).value.toLong()
        val values = ContentValues().apply {
            put("name", "奶茶")
            put("icon", "Food")
            put("color", packed)
            put("sort", 1)
            put("archived", 0)
            put("kind", 0)
            put("monthly_budget_cents", 0)
        }
        old.insertOrThrow("categories", null, values)
        old.version = 4
        old.close()

        // 触发升级
        CustomMigrationProbe.migrateToCurrent(app)

        val repo = LedgerRepository(app)
        val cat = repo.expenseCategories().firstOrNull { it.name == "奶茶" }
        assertTrue("分类必须在", cat != null)

        val argb = cat!!.color
        println("repaired color = 0x${argb.toString(16)}")
        assertTrue("颜色必须是 32 位 ARGB，实际=0x${argb.toString(16)}", argb in 1..0xFFFFFFFFL)
        assertEquals("alpha 必须补回来", 0xFFL, argb ushr 24)
        assertEquals(0xFFD9A441L, argb)
    }

    @Test
    fun `正常 ARGB 颜色不会被误改`() {
        val repo = LedgerRepository(app)
        val before = repo.expenseCategories().map { it.id to it.color }
        assertTrue(before.isNotEmpty())

        // 再跑一次迁移（幂等）
        CustomMigrationProbe.migrateToCurrent(app)

        val after = LedgerRepository(app).expenseCategories().map { it.id to it.color }
        assertEquals("合法颜色不该被改动", before, after)
    }
}
