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
        return db.insertOrThrow("categories", null, values)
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

        return if (count == 0) {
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
        spreadEnd: LocalDate? = null
    ): Long {
        val values = ContentValues().apply {
            put("amount_cents", amountCents)
            put("category_id", categoryId)
            put("note", note)
            put("created_at", createdAt)
            put("kind", kind.ordinal)
            put("tag", tag.ordinal)
            if (spreadStart != null) put("spread_start", CycleMath.startMillis(spreadStart))
            if (spreadEnd != null) put("spread_end", CycleMath.startMillis(spreadEnd))
        }
        return helper.writable.insertOrThrow("records", null, values)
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

    fun setBudget(cycleKey: String, amountCents: Long) {
        if (amountCents <= 0) {
            helper.writable.delete("budgets", "cycle_key = ?", arrayOf(cycleKey))
            return
        }
        val values = ContentValues().apply {
            put("cycle_key", cycleKey)
            put("amount_cents", amountCents)
        }
        helper.writable.insertWithOnConflict(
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
        return helper.writable.insertOrThrow("fixed_expenses", null, values)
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
            append("SELECT id, name, target_cents, sort, active FROM savings_goals")
            if (!includeInactive) append(" WHERE active = 1")
            append(" ORDER BY sort ASC, id ASC")
        }
        return helper.readable.rawQuery(sql, null).use { c ->
            buildList { while (c.moveToNext()) add(c.toGoal()) }
        }
    }

    fun insertSavingsGoal(name: String, targetCents: Long): Long {
        val db = helper.writable
        val nextSort = db.rawQuery("SELECT IFNULL(MAX(sort), 0) + 1 FROM savings_goals", null)
            .use { if (it.moveToFirst()) it.getInt(0) else 1 }
        val values = ContentValues().apply {
            put("name", name)
            put("target_cents", targetCents)
            put("sort", nextSort)
            put("active", 1)
        }
        return db.insertOrThrow("savings_goals", null, values)
    }

    fun updateSavingsGoal(id: Long, name: String, targetCents: Long, active: Boolean) {
        val values = ContentValues().apply {
            put("name", name)
            put("target_cents", targetCents)
            put("active", if (active) 1 else 0)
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
        return RecordItem(
            id = getLong(getColumnIndexOrThrow("id")),
            amountCents = getLong(getColumnIndexOrThrow("amount_cents")),
            categoryId = getLong(getColumnIndexOrThrow("category_id")),
            categoryName = getString(getColumnIndexOrThrow("cat_name")),
            categoryIcon = getString(getColumnIndexOrThrow("cat_icon")) ?: "Sparkle",
            categoryColor = getLong(getColumnIndexOrThrow("cat_color")),
            note = getString(getColumnIndexOrThrow("note")) ?: "",
            createdAt = getLong(getColumnIndexOrThrow("created_at")),
            kind = TxKind.entries.getOrElse(getInt(getColumnIndexOrThrow("kind"))) { TxKind.EXPENSE },
            tag = ExpenseTag.entries.getOrElse(getInt(getColumnIndexOrThrow("tag"))) {
                ExpenseTag.VARIABLE
            },
            spreadStart = if (isNull(spreadStartIdx)) null
            else CycleMath.localDate(getLong(spreadStartIdx)),
            spreadEnd = if (isNull(spreadEndIdx)) null
            else CycleMath.localDate(getLong(spreadEndIdx))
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
        active = getInt(getColumnIndexOrThrow("active")) == 1
    )

    companion object {
        private const val BASE_RECORD_SELECT = """
            SELECT r.id, r.amount_cents, r.category_id, r.note, r.created_at,
                   r.kind, r.tag, r.spread_start, r.spread_end,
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
