package com.sauce.bubbleledger.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate

data class CategoryDeleteResult(
    val deleted: Boolean,
    val archived: Boolean,
    val recordCount: Int
)

/** 所有 SQL 都收在这里，UI 只和模型打交道。 */
class LedgerRepository(context: Context) {

    private val helper = DbHelper(context.applicationContext)
    val prefs = Prefs(context.applicationContext)

    // ---------- 分类 ----------

    fun categories(kind: TxKind? = null, includeArchived: Boolean = false): List<Category> {
        val sql = buildString {
            append(
                "SELECT id, name, icon, color, sort, archived, kind, monthly_budget_cents " +
                    "FROM categories WHERE 1=1"
            )
            if (!includeArchived) append(" AND archived = 0")
            if (kind != null) append(" AND kind = ${kind.ordinal}")
            append(" ORDER BY sort ASC, id ASC")
        }
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toCategory()) }
        }
    }

    fun expenseCategories(): List<Category> = categories(TxKind.EXPENSE)
    fun incomeCategories(): List<Category> = categories(TxKind.INCOME)
    fun allCategories(): List<Category> = categories(null, includeArchived = true)

    fun insertCategory(
        name: String,
        icon: String,
        color: Long,
        kind: TxKind,
        monthlyBudgetCents: Long = 0L
    ): Long {
        val db = helper.writable
        val nextSort = db.rawQuery(
            "SELECT IFNULL(MAX(sort), 0) + 1 FROM categories WHERE kind = ${kind.ordinal}",
            null
        ).use { if (it.moveToFirst()) it.getInt(0) else 1 }
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("color", color)
            put("sort", nextSort)
            put("archived", 0)
            put("kind", kind.ordinal)
            put("monthly_budget_cents", monthlyBudgetCents.coerceAtLeast(0L))
        }
        fillRequiredColumns(db, "categories", values)
        return db.insertOrThrow("categories", null, values)
    }

    /**
     * 给「老库里多出来的 NOT NULL 列」补一个占位值。
     *
     * vivo 上那个库是早期原型建的，`categories` 表里有一列 `emoji TEXT NOT NULL`
     * 且没有默认值。我们插入时不知道这一列，SQLite 直接拒绝：
     * `NOT NULL constraint failed: categories.emoji`。
     *
     * 补列（ALTER TABLE ADD COLUMN）解决不了这种「多出来的列」，
     * 所以插入前扫一遍表结构，凡是「非空、无默认值、又没给值」的列，
     * 按类型塞一个空值进去。这样任何年代的旧库都能写。
     */
    private fun fillRequiredColumns(
        db: SQLiteDatabase,
        table: String,
        values: ContentValues
    ) {
        runCatching {
            data class Col(val name: String, val type: String, val required: Boolean)

            val cols = db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val name = c.getString(1) ?: continue
                        val type = c.getString(2) ?: ""
                        val notNull = c.getInt(3) == 1
                        val hasDefault = !c.isNull(4)
                        val isPk = c.getInt(5) != 0
                        add(Col(name, type, notNull && !hasDefault && !isPk))
                    }
                }
            }

            cols.forEach { col ->
                if (!col.required) return@forEach
                if (values.containsKey(col.name)) return@forEach
                val t = col.type.uppercase()
                when {
                    t.contains("INT") -> values.put(col.name, 0L)
                    t.contains("REAL") || t.contains("FLOA") || t.contains("DOUB") ->
                        values.put(col.name, 0.0)
                    t.contains("BLOB") -> values.put(col.name, ByteArray(0))
                    else -> values.put(col.name, "")
                }
            }
        }
    }

    fun updateCategory(
        id: Long,
        name: String,
        icon: String,
        color: Long,
        monthlyBudgetCents: Long
    ) {
        val values = ContentValues().apply {
            put("name", name)
            put("icon", icon)
            put("color", color)
            put("monthly_budget_cents", monthlyBudgetCents.coerceAtLeast(0L))
        }
        helper.writable.update("categories", values, "id = ?", arrayOf(id.toString()))
    }

    /**
     * 没有账目 -> 真删。
     * 有账目 -> 只归档（从选择列表隐藏），历史账单仍然能显示名字和图标。
     */
    fun deleteCategory(id: Long): CategoryDeleteResult {
        val db = helper.writable
        val count = db.rawQuery(
            "SELECT COUNT(*) FROM records WHERE category_id = ?",
            arrayOf(id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        // 还有固定支出挂着这个分类时，一律改成归档而不是真删，
        // 否则那些固定支出会指向一个不存在的分类：
        // 之后勾选它们，账目显示「已删除」并配一个默认色，
        // 统计里还会多出一个无名分类。
        val fixedRefs = db.rawQuery(
            "SELECT COUNT(*) FROM fixed_expenses WHERE category_id = ?",
            arrayOf(id.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        return if (count == 0 && fixedRefs == 0) {
            db.delete("categories", "id = ?", arrayOf(id.toString()))
            CategoryDeleteResult(deleted = true, archived = false, recordCount = 0)
        } else {
            val values = ContentValues().apply { put("archived", 1) }
            db.update("categories", values, "id = ?", arrayOf(id.toString()))
            CategoryDeleteResult(deleted = false, archived = true, recordCount = count)
        }
    }

    fun categoryUsage(): Map<Long, CategoryUsage> {
        val sql = "SELECT category_id, COUNT(*), SUM(amount_cents) FROM records GROUP BY category_id"
        return helper.readable.rawQuery(sql, null).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    put(c.getLong(0), CategoryUsage(count = c.getInt(1), totalCents = c.getLong(2)))
                }
            }
        }
    }

    // ---------- 账目 ----------

    private fun recordQuery(where: String): String = BASE_RECORD_SELECT + " WHERE $where"

    /** 触碰该周期的所有记录（含跨期分摊的水电）。 */
    fun recordsTouching(cycle: Cycle): List<RecordItem> {
        val startMillis = CycleMath.startMillis(cycle.start.minusMonths(3))
        val endMillis = CycleMath.startMillis(cycle.endExclusive.plusMonths(1))
        val sql = recordQuery(
            "(r.created_at >= $startMillis AND r.created_at < $endMillis) OR r.spread_end IS NOT NULL"
        ) + " ORDER BY r.created_at DESC, r.id DESC"
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val item = c.toRecord()
                    if (item.touches(cycle.start, cycle.endExclusive)) add(item)
                }
            }
        }
    }

    fun recordsBetween(startMs: Long, endMs: Long): List<RecordItem> {
        val sql = recordQuery("r.created_at >= $startMs AND r.created_at < $endMs") +
            " ORDER BY r.created_at DESC, r.id DESC"
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toRecord()) }
        }
    }

    fun allRecords(): List<RecordItem> {
        val sql = BASE_RECORD_SELECT + " ORDER BY r.created_at DESC, r.id DESC"
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toRecord()) }
        }
    }

    fun recordById(id: Long): RecordItem? {
        val sql = recordQuery("r.id = $id")
        return helper.readable.rawQuery(sql, null).use { c ->
            if (c.moveToFirst()) c.toRecord() else null
        }
    }

    fun insertRecord(
        amountCents: Long,
        categoryId: Long,
        note: String,
        createdAt: Long,
        kind: TxKind,
        tag: ExpenseTag = ExpenseTag.VARIABLE,
        spreadStart: LocalDate? = null,
        spreadEnd: LocalDate? = null,
        fixedId: Long? = null,
        fixedPeriod: String? = null,
        /** 保存时刻，默认就是现在。固定支出生成的账可以传更早的时间，让它别霸占「最近」。 */
        savedAt: Long = System.currentTimeMillis()
    ): Long {
        val values = ContentValues().apply {
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("created_at", createdAt)
            put("saved_at", savedAt)
            put("kind", kind.ordinal)
            put("tag", tag.ordinal)
            if (spreadStart != null) put("spread_start", CycleMath.startMillis(spreadStart))
            if (spreadEnd != null) put("spread_end", CycleMath.startMillis(spreadEnd))
            if (fixedId != null) put("fixed_id", fixedId)
            if (fixedPeriod != null) put("fixed_period", fixedPeriod)
        }
        val db = helper.writable
        // 老库可能多出 NOT NULL 列，插入前补占位值
        fillRequiredColumns(db, "records", values)

        // 固定支出生成的账有唯一索引 (fixed_id, fixed_period)：
        // 连点「标记已扣」时后到的那几条直接忽略，不再抛异常、也不会重复记账。
        return if (fixedId != null && fixedPeriod != null) {
            db.insertWithOnConflict(
                "records", null, values, SQLiteDatabase.CONFLICT_IGNORE
            )
        } else {
            db.insertOrThrow("records", null, values)
        }
    }

    /** 找出某条固定支出在某个扣款日生成的那笔账。 */
    fun recordForFixed(fixedId: Long, periodKey: String): RecordItem? {
        val sql = recordQuery("r.fixed_id = $fixedId AND r.fixed_period = '$periodKey'") +
            " LIMIT 1"
        return helper.readable.rawQuery(sql, null).use {
            if (it.moveToFirst()) it.toRecord() else null
        }
    }

    fun updateRecord(
        id: Long,
        amountCents: Long,
        categoryId: Long,
        note: String,
        createdAt: Long,
        kind: TxKind,
        tag: ExpenseTag,
        spreadStart: LocalDate?,
        spreadEnd: LocalDate?
    ) {
        val values = ContentValues().apply {
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("created_at", createdAt)
            put("kind", kind.ordinal)
            put("tag", tag.ordinal)
            if (spreadStart != null && spreadEnd != null) {
                put("spread_start", CycleMath.startMillis(spreadStart))
                put("spread_end", CycleMath.startMillis(spreadEnd))
            } else {
                putNull("spread_start")
                putNull("spread_end")
            }
        }
        helper.writable.update("records", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteRecord(id: Long) {
        helper.writable.delete("records", "id = ?", arrayOf(id.toString()))
    }

    // ---------- 预算 ----------

    fun budgetOrNull(cycleKey: String): Long? =
        helper.readable.rawQuery(
            "SELECT amount_cents FROM budgets WHERE cycle_key = ?",
            arrayOf(cycleKey)
        ).use { if (it.moveToFirst()) it.getLong(0) else null }

    /**
     * 换「周期起始日」时，把按周期键存的数据搬到新键上。
     *
     * 受影响的三张表：
     *  - `budgets.cycle_key`：手动设的周期预算
     *  - `savings_progress.cycle_key`：本周期攒了多少
     *  - `fixed_paid.period_key`：固定支出的勾选状态（键是扣款日）
     *
     * 只搬「当前周期」这一份，历史周期保持原样（历史本来就按旧口径记的）。
     */
    fun remapCycleKeys(
        oldKey: String,
        newKey: String,
        oldStart: LocalDate,
        newStart: LocalDate,
        oldStartDay: Int,
        newStartDay: Int
    ) {
        val db = helper.writable
        val oldEnd = CycleMath.cycleFor(oldStart, oldStartDay).endExclusive

        db.beginTransaction()
        try {
            // 预算 / 攒钱进度：键就是周期开始日，直接换（新键已有值则不覆盖）
            db.execSQL(
                "UPDATE OR IGNORE budgets SET cycle_key = ? WHERE cycle_key = ?",
                arrayOf(newKey, oldKey)
            )
            db.execSQL(
                "UPDATE OR IGNORE savings_progress SET cycle_key = ? WHERE cycle_key = ?",
                arrayOf(newKey, oldKey)
            )

            // 固定支出：键是「扣款日」，要按新起始日重算。
            // 先捞出落在旧周期区间内的那些，再逐条搬到新扣款日。
            data class Row(val fixedId: Long, val periodKey: String)

            val rows = mutableListOf<Row>()
            db.rawQuery("SELECT fixed_id, period_key FROM fixed_paid", null).use { c ->
                while (c.moveToNext()) {
                    rows += Row(c.getLong(0), c.getString(1))
                }
            }

            val newCycle = CycleMath.cycleFor(newStart, newStartDay)
            rows.forEach { row ->
                val date = runCatching { LocalDate.parse(row.periodKey) }.getOrNull()
                    ?: return@forEach
                // 只搬旧周期覆盖的扣款日，历史不动
                if (date.isBefore(oldStart) || !date.isBefore(oldEnd)) return@forEach

                val chargeDay = db.rawQuery(
                    "SELECT charge_day FROM fixed_expenses WHERE id = ?",
                    arrayOf(row.fixedId.toString())
                ).use { if (it.moveToFirst()) it.getInt(0) else return@forEach }

                val newPeriod = CycleMath.chargeDateIn(newCycle, chargeDay).toString()
                if (newPeriod == row.periodKey) return@forEach

                db.execSQL(
                    "UPDATE OR IGNORE fixed_paid SET period_key = ? " +
                        "WHERE fixed_id = ? AND period_key = ?",
                    arrayOf(newPeriod, row.fixedId, row.periodKey)
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setBudget(cycleKey: String, amountCents: Long) {
        if (amountCents <= 0) {
            helper.writable.delete("budgets", "cycle_key = ?", arrayOf(cycleKey))
            return
        }
        val values = ContentValues().apply {
            put("cycle_key", cycleKey)
            put("amount_cents", amountCents)
        }
        val db = helper.writable
        fillRequiredColumns(db, "budgets", values)
        db.insertWithOnConflict(
            "budgets", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun allBudgets(): Map<String, Long> =
        helper.readable.rawQuery("SELECT cycle_key, amount_cents FROM budgets", null)
            .use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getLong(1)) } }

    // ---------- 固定支出 ----------

    fun fixedExpenses(includeInactive: Boolean = false): List<FixedExpense> {
        val sql = buildString {
            append(
                "SELECT id, name, mode, icon, amount_cents, category_id, charge_day, note, active " +
                    "FROM fixed_expenses"
            )
            if (!includeInactive) append(" WHERE active = 1")
            append(" ORDER BY charge_day ASC, id ASC")
        }
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toFixed()) }
        }
    }

    fun insertFixedExpense(
        name: String,
        mode: FixedMode,
        icon: String,
        amountCents: Long,
        categoryId: Long,
        chargeDay: Int,
        note: String
    ): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("mode", mode.ordinal)
            put("icon", icon)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("charge_day", CycleMath.safeChargeDay(chargeDay))
            put("note", note)
            put("active", 1)
            put("created_at", System.currentTimeMillis())
        }
        val db = helper.writable
        fillRequiredColumns(db, "fixed_expenses", values)
        return db.insertOrThrow("fixed_expenses", null, values)
    }

    fun updateFixedExpense(
        id: Long,
        name: String,
        mode: FixedMode,
        icon: String,
        amountCents: Long,
        categoryId: Long,
        chargeDay: Int,
        note: String,
        active: Boolean
    ) {
        val values = ContentValues().apply {
            put("name", name)
            put("mode", mode.ordinal)
            put("icon", icon)
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("charge_day", CycleMath.safeChargeDay(chargeDay))
            put("note", note)
            put("active", if (active) 1 else 0)
        }
        helper.writable.update("fixed_expenses", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteFixedExpense(id: Long) {
        val db = helper.writable
        db.delete("fixed_paid", "fixed_id = ?", arrayOf(id.toString()))
        db.delete("fixed_expenses", "id = ?", arrayOf(id.toString()))
    }

    /**
     * 某笔固定支出在某期的状态。
     * periodKey 用扣款日期（yyyy-MM-dd），保证跨月不串。
     */
    fun fixedStatus(fixedId: Long, periodKey: String): FixedStatus? =
        helper.readable.rawQuery(
            "SELECT paid, skipped, actual_cents, spread_note FROM fixed_paid " +
                "WHERE fixed_id = ? AND period_key = ?",
            arrayOf(fixedId.toString(), periodKey)
        ).use { c ->
            if (c.moveToFirst()) {
                FixedStatus(
                    paid = c.getInt(0) == 1,
                    skipped = c.getInt(1) == 1,
                    actualCents = c.getLong(2),
                    spreadNote = c.getString(3)
                )
            } else null
        }

    fun putFixedStatus(
        fixedId: Long,
        periodKey: String,
        paid: Boolean,
        skipped: Boolean,
        actualCents: Long,
        spreadNote: String?
    ) {
        val values = ContentValues().apply {
            put("fixed_id", fixedId)
            put("period_key", periodKey)
            put("paid", if (paid) 1 else 0)
            put("skipped", if (skipped) 1 else 0)
            put("actual_cents", actualCents)
            put("spread_note", spreadNote)
            put("updated_at", System.currentTimeMillis())
        }
        helper.writable.insertWithOnConflict(
            "fixed_paid", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun deleteFixedStatus(fixedId: Long, periodKey: String) {
        helper.writable.delete(
            "fixed_paid",
            "fixed_id = ? AND period_key = ?",
            arrayOf(fixedId.toString(), periodKey)
        )
    }

    fun allFixedStatuses(): Map<String, FixedStatus> =
        helper.readable.rawQuery(
            "SELECT fixed_id, period_key, paid, skipped, actual_cents, spread_note FROM fixed_paid",
            null
        ).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    put(
                        "${c.getLong(0)}|${c.getString(1)}",
                        FixedStatus(
                            paid = c.getInt(2) == 1,
                            skipped = c.getInt(3) == 1,
                            actualCents = c.getLong(4),
                            spreadNote = c.getString(5)
                        )
                    )
                }
            }
        }

    // ---------- 攒钱计划 ----------

    fun savingsGoals(includeInactive: Boolean = false): List<SavingsGoal> {
        val sql = buildString {
            append("SELECT id, name, target_cents, sort, active, mode FROM savings_goals")
            if (!includeInactive) append(" WHERE active = 1")
            append(" ORDER BY sort ASC, id ASC")
        }
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toGoal()) }
        }
    }

    fun insertSavingsGoal(
        name: String,
        targetCents: Long,
        mode: SavingsMode = SavingsMode.TARGET
    ): Long {
        val db = helper.writable
        val nextSort = db.rawQuery("SELECT IFNULL(MAX(sort), 0) + 1 FROM savings_goals", null)
            .use { if (it.moveToFirst()) it.getInt(0) else 1 }
        val values = ContentValues().apply {
            put("name", name)
            put("target_cents", targetCents)
            put("sort", nextSort)
            put("active", 1)
            put("mode", mode.ordinal)
        }
        fillRequiredColumns(db, "savings_goals", values)
        return db.insertOrThrow("savings_goals", null, values)
    }

    fun updateSavingsGoal(
        id: Long,
        name: String,
        targetCents: Long,
        active: Boolean,
        mode: SavingsMode
    ) {
        val values = ContentValues().apply {
            put("name", name)
            put("target_cents", targetCents)
            put("active", if (active) 1 else 0)
            put("mode", mode.ordinal)
        }
        helper.writable.update("savings_goals", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteSavingsGoal(id: Long) {
        val db = helper.writable
        db.delete("savings_progress", "goal_id = ?", arrayOf(id.toString()))
        db.delete("savings_goals", "id = ?", arrayOf(id.toString()))
    }

    fun savingsProgress(cycleKey: String): Map<Long, Long> =
        helper.readable.rawQuery(
            "SELECT goal_id, saved_cents FROM savings_progress WHERE cycle_key = ?",
            arrayOf(cycleKey)
        ).use { c -> buildMap { while (c.moveToNext()) put(c.getLong(0), c.getLong(1)) } }

    /** 每个计划跨所有周期的累计存入（MONTHLY 模式用来展示长期成果）。 */
    fun savingsTotals(): Map<Long, Long> =
        helper.readable.rawQuery(
            "SELECT goal_id, SUM(saved_cents) FROM savings_progress GROUP BY goal_id",
            null
        ).use { c -> buildMap { while (c.moveToNext()) put(c.getLong(0), c.getLong(1)) } }

    fun setSavingsProgress(goalId: Long, cycleKey: String, savedCents: Long) {
        val db = helper.writable
        if (savedCents <= 0) {
            db.delete(
                "savings_progress",
                "goal_id = ? AND cycle_key = ?",
                arrayOf(goalId.toString(), cycleKey)
            )
            return
        }
        val values = ContentValues().apply {
            put("goal_id", goalId)
            put("cycle_key", cycleKey)
            put("saved_cents", savedCents)
        }
        fillRequiredColumns(db, "savings_progress", values)
        db.insertWithOnConflict("savings_progress", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ---------- 映射 ----------

    private fun Cursor.toCategory(): Category = Category(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        icon = getString(getColumnIndexOrThrow("icon")) ?: "Sparkle",
        color = getLong(getColumnIndexOrThrow("color")),
        sort = getInt(getColumnIndexOrThrow("sort")),
        archived = getInt(getColumnIndexOrThrow("archived")) == 1,
        kind = TxKind.entries.getOrElse(getInt(getColumnIndexOrThrow("kind"))) { TxKind.EXPENSE },
        monthlyBudgetCents = getLong(getColumnIndexOrThrow("monthly_budget_cents"))
    )

    private fun Cursor.toRecord(): RecordItem {
        val spreadStartIdx = getColumnIndexOrThrow("spread_start")
        val spreadEndIdx = getColumnIndexOrThrow("spread_end")
        val fixedIdIdx = getColumnIndexOrThrow("fixed_id")
        val fixedPeriodIdx = getColumnIndexOrThrow("fixed_period")
        return RecordItem(
            id = getLong(getColumnIndexOrThrow("id")),
            amountCents = getLong(getColumnIndexOrThrow("amount_cents")),
            categoryId = getLong(getColumnIndexOrThrow("category_id")),
            categoryName = getString(getColumnIndexOrThrow("cat_name")),
            categoryIcon = getString(getColumnIndexOrThrow("cat_icon")) ?: "Sparkle",
            categoryColor = getLong(getColumnIndexOrThrow("cat_color")),
            note = getString(getColumnIndexOrThrow("note")) ?: "",
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
            savedAt = getLong(getColumnIndexOrThrow("saved_at")),
            kind = TxKind.entries.getOrElse(getInt(getColumnIndexOrThrow("kind"))) { TxKind.EXPENSE },
            tag = ExpenseTag.entries.getOrElse(getInt(getColumnIndexOrThrow("tag"))) {
                ExpenseTag.VARIABLE
            },
            spreadStart = if (isNull(spreadStartIdx)) null
            else CycleMath.localDate(getLong(spreadStartIdx)),
            spreadEnd = if (isNull(spreadEndIdx)) null
            else CycleMath.localDate(getLong(spreadEndIdx)),
            fixedId = if (isNull(fixedIdIdx)) null else getLong(fixedIdIdx),
            fixedPeriod = if (isNull(fixedPeriodIdx)) null else getString(fixedPeriodIdx)
        )
    }

    private fun Cursor.toFixed(): FixedExpense = FixedExpense(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        mode = FixedMode.entries.getOrElse(getInt(getColumnIndexOrThrow("mode"))) { FixedMode.FIXED },
        icon = getString(getColumnIndexOrThrow("icon")) ?: "Repeat",
        amountCents = getLong(getColumnIndexOrThrow("amount_cents")),
        categoryId = getLong(getColumnIndexOrThrow("category_id")),
        chargeDay = getInt(getColumnIndexOrThrow("charge_day")),
        note = getString(getColumnIndexOrThrow("note")) ?: "",
        active = getInt(getColumnIndexOrThrow("active")) == 1
    )

    private fun Cursor.toGoal(): SavingsGoal = SavingsGoal(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        targetCents = getLong(getColumnIndexOrThrow("target_cents")),
        sort = getInt(getColumnIndexOrThrow("sort")),
        active = getInt(getColumnIndexOrThrow("active")) == 1,
        mode = SavingsMode.entries.getOrElse(getInt(getColumnIndexOrThrow("mode"))) {
            SavingsMode.TARGET
        }
    )

    companion object {
        private const val BASE_RECORD_SELECT = """
            SELECT r.id, r.amount_cents, r.category_id, r.note, r.created_at, r.saved_at,
                   r.kind, r.tag, r.spread_start, r.spread_end,
                   r.fixed_id, r.fixed_period,
                   IFNULL(c.name, '已删除') AS cat_name,
                   IFNULL(c.icon, 'Sparkle') AS cat_icon,
                   IFNULL(c.color, 4294901760) AS cat_color
            FROM records r
            LEFT JOIN categories c ON c.id = r.category_id
        """
    }
}

/** 固定支出在某期的勾选状态。 */
data class FixedStatus(
    val paid: Boolean,
    val skipped: Boolean,
    val actualCents: Long,
    val spreadNote: String?
)
