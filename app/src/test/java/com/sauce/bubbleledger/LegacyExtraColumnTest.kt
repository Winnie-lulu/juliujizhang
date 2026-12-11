package com.sauce.bubbleledger

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Schema
import com.sauce.bubbleledger.data.TxKind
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
 * vivo 真机上新建分类失败的真实原因：
 *
 * ```
 * NOT NULL constraint failed: categories.emoji
 * ```
 *
 * 早期原型的 `categories` 表有一列 `emoji TEXT NOT NULL` 且没有默认值。
 * 现在的代码不知道这一列，插入时不给值，SQLite 直接拒绝。
 *
 * 「补列」解决不了「多出来的列」，所以插入前要扫一遍表结构，
 * 把「非空、无默认值、又没给值」的列补上占位值。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LegacyExtraColumnTest {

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

    /** 造一个带 emoji NOT NULL 的旧分类表。 */
    private fun makeLegacyDb() {
        val path = app.getDatabasePath(Schema.DB_NAME).also { it.parentFile?.mkdirs() }
        val db = SQLiteDatabase.openOrCreateDatabase(path, null)
        db.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                emoji TEXT NOT NULL,
                color INTEGER NOT NULL DEFAULT 4294901760,
                sort INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        val v = ContentValues().apply {
            put("name", "吃饭")
            put("emoji", "🍚")
            put("color", 0xFFD9A441L)
            put("sort", 0)
        }
        db.insertOrThrow("categories", null, v)
        db.version = Schema.DB_VERSION
        db.close()
    }

    @Test
    fun `旧库多出 emoji NOT NULL 列时 新建分类仍然能成功`() {
        makeLegacyDb()
        DbHelper.ensureSchema(app)

        val repo = LedgerRepository(app)
        val id = repo.insertCategory("奶茶", "Food", 0xFFD9A441L, TxKind.EXPENSE, 0L)
        assertTrue("必须能插入成功，实际 id=$id", id > 0)

        val names = repo.allCategories().map { it.name }
        assertTrue("旧分类要保留，实际=$names", names.contains("吃饭"))
        assertTrue("新分类要出现，实际=$names", names.contains("奶茶"))
    }

    @Test
    fun `旧库多出 NOT NULL 列时 记账也能成功`() {
        makeLegacyDb()
        DbHelper.ensureSchema(app)

        val repo = LedgerRepository(app)
        val catId = repo.allCategories().first().id
        val id = repo.insertRecord(
            amountCents = 1200,
            categoryId = catId,
            note = "测试",
            createdAt = System.currentTimeMillis(),
            kind = TxKind.EXPENSE
        )
        assertTrue("记账必须成功，实际 id=$id", id > 0)
        assertEquals(1, repo.allRecords().size)
    }

    @Test
    fun `补占位值不会覆盖已有数据`() {
        makeLegacyDb()
        DbHelper.ensureSchema(app)

        val repo = LedgerRepository(app)
        val old = repo.allCategories().first { it.name == "吃饭" }
        assertEquals("旧行的颜色不能被改", 0xFFD9A441L, old.color)
    }
}
