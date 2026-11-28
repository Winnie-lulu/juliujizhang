package com.sauce.bubbleledger.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DbHelper(context: Context) {

    private val safe = SafeDbHelper(
        context = context,
        name = DB_NAME,
        version = DB_VERSION,
        onCreate = { db -> createAll(db) },
        onUpgrade = { db, oldV, newV -> migrate(db, oldV, newV) }
    )

    val readable: SQLiteDatabase get() = safe.readable()
    val writable: SQLiteDatabase get() = safe.writable()

    private fun createAll(db: SQLiteDatabase) {
        createCategories(db)
        createRecords(db)
        createBudgets(db)
        createFixed(db)
        createSavings(db)
        seedExpenseCategories(db)
        seedIncomeCategories(db)
    }

    private fun migrate(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // 说明：1.4 曾给 fixed_expenses 加 icon 列但漏升 DB_VERSION，
        // 造成老库缺列、查询报 "no such column: icon"，小组件直接读不出数据。
        // 从这版起 onUpgrade 改成「缺什么补什么」的幂等校验，
        // 无论从哪个版本升上来都能自愈。
        ensureSchema(db)
    }

    /**
     * 全量结构校验：缺表就建、缺列就补。
     * 幂等，可以随便多跑几次。
     */
    private fun ensureSchema(db: SQLiteDatabase) {
        createCategories(db)
        createRecords(db)
        createBudgets(db)
        createFixed(db)
        createSavings(db)

        // categories
        addColumnIfMissing(db, "categories", "kind", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(
            db, "categories", "monthly_budget_cents", "INTEGER NOT NULL DEFAULT 0"
        )
        addColumnIfMissing(db, "categories", "archived", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "categories", "sort", "INTEGER NOT NULL DEFAULT 0")

        // records
        addColumnIfMissing(db, "records", "kind", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "records", "tag", "INTEGER NOT NULL DEFAULT 1")
        addColumnIfMissing(db, "records", "spread_start", "INTEGER")
        addColumnIfMissing(db, "records", "spread_end", "INTEGER")
        addColumnIfMissing(db, "records", "note", "TEXT NOT NULL DEFAULT ''")

        // fixed_expenses —— 这列就是事故点
        addColumnIfMissing(db, "fixed_expenses", "mode", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_expenses", "icon", "TEXT NOT NULL DEFAULT 'Repeat'")
        addColumnIfMissing(db, "fixed_expenses", "note", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "fixed_expenses", "active", "INTEGER NOT NULL DEFAULT 1")

        // fixed_paid：旧结构没有这些列，补齐即可（旧数据本来就无效）
        addColumnIfMissing(db, "fixed_paid", "paid", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "skipped", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "actual_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "spread_note", "TEXT")
        addColumnIfMissing(db, "fixed_paid", "updated_at", "INTEGER NOT NULL DEFAULT 0")

        // 索引（旧库可能没建）
        runCatching { db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_created ON records(created_at)") }
        runCatching { db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_category ON records(category_id)") }

        // 分类种子：老库只有支出分类、没有收入分类时补上
        seedExpenseCategories(db)
        seedIncomeCategories(db)
    }

    private fun addColumnIfMissing(db: SQLiteDatabase, table: String, column: String, type: String) {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            var found = false
            while (c.moveToNext()) {
                if (c.getString(1).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
        if (!exists) {
            db.execSQL("ALTER TABLE $table ADD COLUMN $column $type")
        }
    }

    private fun tableExists(db: SQLiteDatabase, table: String): Boolean =
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(table)
        ).use { it.moveToFirst() }

    // ---------- 建表 ----------

    private fun createCategories(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS categories (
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
    }

    private fun createRecords(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS records (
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
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_created ON records(created_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_category ON records(category_id)")
    }

    private fun createBudgets(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS budgets (
                cycle_key TEXT PRIMARY KEY,
                amount_cents INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createFixed(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS fixed_expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                mode INTEGER NOT NULL DEFAULT 0,
                icon TEXT NOT NULL DEFAULT 'Repeat',
                amount_cents INTEGER NOT NULL,
                category_id INTEGER NOT NULL,
                charge_day INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                active INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createFixedPaid(db)
    }

    private fun createFixedPaid(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS fixed_paid (
                fixed_id INTEGER NOT NULL,
                period_key TEXT NOT NULL,
                paid INTEGER NOT NULL DEFAULT 0,
                skipped INTEGER NOT NULL DEFAULT 0,
                actual_cents INTEGER NOT NULL DEFAULT 0,
                spread_note TEXT,
                updated_at INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY (fixed_id, period_key)
            )
            """.trimIndent()
        )
    }

    private fun createSavings(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS savings_goals (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                target_cents INTEGER NOT NULL,
                sort INTEGER NOT NULL DEFAULT 0,
                active INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS savings_progress (
                goal_id INTEGER NOT NULL,
                cycle_key TEXT NOT NULL,
                saved_cents INTEGER NOT NULL,
                PRIMARY KEY (goal_id, cycle_key)
            )
            """.trimIndent()
        )
    }

    // ---------- 种子数据 ----------

    /** 衣、食、住、行、学习、医疗、娱乐、其他 */
    private fun seedExpenseCategories(db: SQLiteDatabase) {
        val exists = db.rawQuery(
            "SELECT COUNT(*) FROM categories WHERE kind = 0",
            null
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (exists > 0) return

        DEFAULT_EXPENSE_CATEGORIES.forEachIndexed { index, seed ->
            val values = ContentValues().apply {
                put("name", seed.name)
                put("icon", seed.icon)
                put("color", seed.color)
                put("sort", index)
                put("archived", 0)
                put("kind", TxKind.EXPENSE.ordinal)
                put("monthly_budget_cents", 0)
            }
            db.insert("categories", null, values)
        }
    }

    /** 工资、收入探索、其他收入 */
    private fun seedIncomeCategories(db: SQLiteDatabase) {
        val exists = db.rawQuery(
            "SELECT COUNT(*) FROM categories WHERE kind = 1",
            null
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (exists > 0) return

        DEFAULT_INCOME_CATEGORIES.forEachIndexed { index, seed ->
            val values = ContentValues().apply {
                put("name", seed.name)
                put("icon", seed.icon)
                put("color", seed.color)
                put("sort", index)
                put("archived", 0)
                put("kind", TxKind.INCOME.ordinal)
                put("monthly_budget_cents", 0)
            }
            db.insert("categories", null, values)
        }
    }

    data class Seed(val name: String, val icon: String, val color: Long)

    companion object {
        private const val DB_NAME = "bubble_ledger.db"
        private const val DB_VERSION = 4

        val DEFAULT_EXPENSE_CATEGORIES = listOf(
            Seed("衣", "Shirt", 0xFFDFA2A8L),
            Seed("食", "Food", 0xFFEE8E7EL),
            Seed("住", "Home", 0xFFE5B96BL),
            Seed("行", "Transit", 0xFF8AAEC4L),
            Seed("学习", "Study", 0xFF8CAF94L),
            Seed("医疗", "Health", 0xFF6E9E7CL),
            Seed("娱乐", "Fun", 0xFFA995B8L),
            Seed("其他", "Sparkle", 0xFFB5ABA2L)
        )

        val DEFAULT_INCOME_CATEGORIES = listOf(
            Seed("工资", "Wallet", 0xFF8CAF94L),
            Seed("收入探索", "Sparkle", 0xFFA995B8L),
            Seed("其他收入", "Plus", 0xFF8AAEC4L)
        )
    }
}
