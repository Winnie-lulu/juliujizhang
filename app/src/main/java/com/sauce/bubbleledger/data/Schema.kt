package com.sauce.bubbleledger.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase

/**
 * 建表 / 迁移 / 种子数据。
 *
 * 抽成独立的 object 而不是 [DbHelper] 的成员，是为了让全程唯一的
 * [DbHelper.shared] 能在静态初始化时把回调传进去，不用先造一个带 Context 的实例。
 *
 * 所有方法都是幂等的：`CREATE TABLE IF NOT EXISTS` / `addColumnIfMissing`，
 * 随便跑多少次都安全。
 */
internal object Schema {

    const val DB_NAME = "bubble_ledger.db"

    /**
     * 库版本。
     *
     * 5 = 修「分类颜色存成 64 位打包值 → 读出来全透明」的坏数据。
     * 6 = 给 records 加 fixed_id / fixed_period，让固定支出能精确对上自己生成的账。
     * 升级只是补列 + 修数据，幂等无损。
     */
    const val DB_VERSION = 7

    fun createAll(db: SQLiteDatabase) {
        createCategories(db)
        createRecords(db)
        createBudgets(db)
        createFixed(db)
        createSavings(db)
        seedExpenseCategories(db)
        seedIncomeCategories(db)
    }

    /**
     * 全量结构校验：缺表就建、缺列就补。
     * 幂等，可以随便多跑几次。
     */
    fun ensure(db: SQLiteDatabase) {
        createCategories(db)
        createRecords(db)
        createBudgets(db)
        createFixed(db)
        createSavings(db)

        // categories —— **每一列**都要校验。
        // 之前漏了 icon / name / color，结果旧库（早期原型建的）缺 icon 时，
        // 查询直接报 "no such column: c.icon"，整个账本打不开。
        addColumnIfMissing(db, "categories", "name", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "categories", "icon", "TEXT NOT NULL DEFAULT 'Sparkle'")
        addColumnIfMissing(db, "categories", "color", "INTEGER NOT NULL DEFAULT 4294901760")
        addColumnIfMissing(db, "categories", "sort", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "categories", "archived", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "categories", "kind", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(
            db, "categories", "monthly_budget_cents", "INTEGER NOT NULL DEFAULT 0"
        )

        // records
        addColumnIfMissing(db, "records", "amount_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "records", "category_id", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "records", "created_at", "INTEGER NOT NULL DEFAULT 0")
        // 保存时刻，只用于「最近」排序（见 RecordItem.savedAt）
        addColumnIfMissing(db, "records", "saved_at", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "records", "kind", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "records", "tag", "INTEGER NOT NULL DEFAULT 1")
        addColumnIfMissing(db, "records", "spread_start", "INTEGER")
        addColumnIfMissing(db, "records", "spread_end", "INTEGER")
        addColumnIfMissing(db, "records", "note", "TEXT NOT NULL DEFAULT ''")
        // 固定支出与账目的显式关联（旧库补列；老账目留空，靠回退匹配）
        addColumnIfMissing(db, "records", "fixed_id", "INTEGER")
        addColumnIfMissing(db, "records", "fixed_period", "TEXT")

        // fixed_expenses
        addColumnIfMissing(db, "fixed_expenses", "name", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "fixed_expenses", "mode", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_expenses", "icon", "TEXT NOT NULL DEFAULT 'Repeat'")
        addColumnIfMissing(db, "fixed_expenses", "amount_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_expenses", "category_id", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_expenses", "charge_day", "INTEGER NOT NULL DEFAULT 1")
        addColumnIfMissing(db, "fixed_expenses", "note", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "fixed_expenses", "active", "INTEGER NOT NULL DEFAULT 1")
        addColumnIfMissing(db, "fixed_expenses", "created_at", "INTEGER NOT NULL DEFAULT 0")

        // fixed_paid：旧结构没有这些列，补齐即可（旧数据本来就无效）
        addColumnIfMissing(db, "fixed_paid", "paid", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "skipped", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "actual_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "fixed_paid", "spread_note", "TEXT")
        addColumnIfMissing(db, "fixed_paid", "updated_at", "INTEGER NOT NULL DEFAULT 0")

        // budgets / savings
        addColumnIfMissing(db, "budgets", "amount_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "savings_goals", "name", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "savings_goals", "target_cents", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "savings_goals", "sort", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "savings_goals", "active", "INTEGER NOT NULL DEFAULT 1")
        // 0 = 攒够目标，1 = 每月存（旧计划默认按目标金额）
        addColumnIfMissing(db, "savings_goals", "mode", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "savings_progress", "saved_cents", "INTEGER NOT NULL DEFAULT 0")

        // 老账目补「保存时刻」：
        //   · 普通账目：没有别的线索，就按记账日期当作保存日期；
        //   · 日期在未来的（固定支出提前写进未来扣款日）：压到昨天，
        //     否则它们会永远排在今天刚记的账前面——这正是用户抱怨的那个顺序问题。
        runCatching {
            val now = System.currentTimeMillis()
            db.execSQL(
                """
                UPDATE records SET saved_at = CASE
                    WHEN created_at > ? THEN ? - 86400000
                    ELSE created_at END
                WHERE saved_at = 0 AND created_at > 0
                """.trimIndent(),
                arrayOf<Any>(now, now)
            )
        }

        // 索引（旧库可能没建）
        runCatching {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_created ON records(created_at)")
        }
        runCatching {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_saved ON records(saved_at)")
        }
        runCatching {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_category ON records(category_id)")
        }
        // 一条固定支出在一个扣款日只允许存在一笔账。
        // 连点「标记已扣」时三个协程会同时查到「还没有」然后各插一条，
        // 光靠先查后插挡不住；唯一索引是数据库层的最终防线。
        runCatching {
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_records_fixed " +
                    "ON records(fixed_id, fixed_period) WHERE fixed_id IS NOT NULL"
            )
        }

        // 分类种子：老库只有支出分类、没有收入分类时补上
        seedExpenseCategories(db)
        seedIncomeCategories(db)

        // 旧默认色偏冷（藕紫、雾蓝），换成麦穗暖色系
        recolorLegacyDefaults(db)

        // 修「颜色存成 64 位打包值」的坏数据（见 repairPackedColors）
        repairPackedColors(db)
    }

    /**
     * 修复历史上存坏的分类颜色。
     *
     * 5.2 之前，选色时写的是 `Color.value.toLong()` —— 那是 64 位打包值，
     * 低 32 位是色彩空间 id（sRGB 为 0）。而 `Color(Long)` 只把低 32 位当 ARGB，
     * 于是读出来 **全透明**：分类确实建好了，但图标和色块完全看不见，
     * 看着就像「没保存上」。
     *
     * 判据：合法 ARGB 一定在 1..0xFFFFFFFF 之间（且 alpha 不为 0）。
     * 超过这个范围的都是打包值，右移 32 位就能还原成 ARGB。
     */
    private fun repairPackedColors(db: SQLiteDatabase) {
        runCatching {
            val fixes = mutableListOf<Pair<Long, Long>>()
            db.rawQuery("SELECT id, color FROM categories", null).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val raw = c.getLong(1)
                    val argb = (raw shr 32) and 0xFFFFFFFFL
                    // 打包值可能是负数（Color.value 最高位为 1），所以两头都要判
                    val outOfArgbRange = raw < 0L || raw > 0xFFFFFFFFL
                    val looksPacked = outOfArgbRange && argb != 0L && (argb ushr 24) != 0L
                    if (looksPacked) fixes += id to argb
                }
            }
            fixes.forEach { (id, argb) ->
                db.execSQL("UPDATE categories SET color = ? WHERE id = ?", arrayOf(argb, id))
            }
        }
    }

    /**
     * 把仍是**旧默认色**的分类改成暖色。
     *
     * 早先的默认色里混了藕紫 #A995B8、雾蓝 #8AAEC4，放在麦穗纸上很跳。
     * 这里只改「名字 + 颜色都还对得上默认值」的行——用户自己挑过的颜色一律不动。
     * 幂等：改过之后颜色不再等于旧值，下次跑就是空转。
     */
    private fun recolorLegacyDefaults(db: SQLiteDatabase) {
        val moves = listOf(
            Triple("衣", 0xFFDFA2A8L, 0xFFCF8A72L),
            Triple("食", 0xFFEE8E7EL, 0xFFD9A441L),
            Triple("住", 0xFFE5B96BL, 0xFFA9764BL),
            Triple("行", 0xFF8AAEC4L, 0xFF7E8F73L),
            Triple("学习", 0xFF8CAF94L, 0xFF6B8574L),
            Triple("医疗", 0xFF6E9E7CL, 0xFFC2654AL),
            Triple("娱乐", 0xFFA995B8L, 0xFFB08583L),
            Triple("其他", 0xFFB5ABA2L, 0xFFA3957FL),
            Triple("工资", 0xFF8CAF94L, 0xFF7A9159L),
            Triple("收入探索", 0xFFA995B8L, 0xFFD9A441L),
            Triple("其他收入", 0xFF8AAEC4L, 0xFFA9764BL)
        )
        moves.forEach { (name, oldColor, newColor) ->
            runCatching {
                db.execSQL(
                    "UPDATE categories SET color = ? WHERE name = ? AND color = ?",
                    arrayOf(newColor, name, oldColor)
                )
            }
        }
    }

    private fun addColumnIfMissing(
        db: SQLiteDatabase,
        table: String,
        column: String,
        type: String
    ) {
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
                saved_at INTEGER NOT NULL DEFAULT 0,
                kind INTEGER NOT NULL DEFAULT 0,
                tag INTEGER NOT NULL DEFAULT 1,
                spread_start INTEGER,
                spread_end INTEGER,
                fixed_id INTEGER,
                fixed_period TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_created ON records(created_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_records_category ON records(category_id)")
        // 一条固定支出在一个扣款日只允许一笔账（连点防重）
        runCatching {
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS idx_records_fixed " +
                    "ON records(fixed_id, fixed_period) WHERE fixed_id IS NOT NULL"
            )
        }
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
                active INTEGER NOT NULL DEFAULT 1,
                mode INTEGER NOT NULL DEFAULT 0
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

    val DEFAULT_EXPENSE_CATEGORIES = listOf(
        Seed("衣", "Shirt", 0xFFCF8A72L),
        Seed("食", "Food", 0xFFD9A441L),
        Seed("住", "Home", 0xFFA9764BL),
        Seed("行", "Transit", 0xFF7E8F73L),
        Seed("学习", "Study", 0xFF6B8574L),
        Seed("医疗", "Health", 0xFFC2654AL),
        Seed("娱乐", "Fun", 0xFFB08583L),
        Seed("其他", "Sparkle", 0xFFA3957FL)
    )

    val DEFAULT_INCOME_CATEGORIES = listOf(
        Seed("工资", "Wallet", 0xFF7A9159L),
        Seed("收入探索", "Sparkle", 0xFFD9A441L),
        Seed("其他收入", "Plus", 0xFFA9764BL)
    )
}
