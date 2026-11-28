package com.sauce.bubbleledger.ui

import android.app.Application
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sauce.bubbleledger.data.Category
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CategoryUsage
import com.sauce.bubbleledger.data.Cycle
import com.sauce.bubbleledger.data.CycleDetail
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.CycleSummary
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedExpense
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.RecordItem
import com.sauce.bubbleledger.data.SavingsGoal
import com.sauce.bubbleledger.data.SavingsState
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.BubbleWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

sealed interface Route {
    /** 开源：收入 */
    data object Income : Route
    /** 节流：支出 */
    data object Expense : Route
    data object History : Route
    data object Mine : Route

    data object Categories : Route
    data object Fixed : Route
    data object Savings : Route
    data object Settings : Route
    data object About : Route

    data class Add(val recordId: Long? = null, val kind: TxKind = TxKind.EXPENSE) : Route
    data class CycleDetail(val key: String) : Route
    data class FixedEdit(val fixedId: Long? = null) : Route
    data class SavingsEdit(val goalId: Long? = null) : Route
}

data class UiState(
    val loading: Boolean = true,
    val expenseCategories: List<Category> = emptyList(),
    val incomeCategories: List<Category> = emptyList(),
    val usage: Map<Long, CategoryUsage> = emptyMap(),
    val cycle: Cycle = CycleMath.cycleFor(LocalDate.now(), 10),
    val startDay: Int = 10,
    val budgetCents: Long = 0L,

    // 支出
    val expenseRecords: List<RecordItem> = emptyList(),
    val expenseCents: Long = 0L,
    val fixedCents: Long = 0L,
    val variableCents: Long = 0L,
    val todayExpenseCents: Long = 0L,
    val breakdown: List<CategorySpend> = emptyList(),

    // 收入
    val incomeRecords: List<RecordItem> = emptyList(),
    val incomeCents: Long = 0L,
    val incomeBreakdown: List<CategorySpend> = emptyList(),

    // 周期信息
    val daysLeft: Int = 0,
    val elapsed: Float = 0f,

    // 固定支出
    val fixedItems: List<FixedItem> = emptyList(),

    // 攒钱
    val savings: List<SavingsState> = emptyList(),

    val history: List<CycleSummary> = emptyList(),

    /** 读取失败时的提示；非空说明数据库出了问题但要保证还能进 App。 */
    val loadError: String? = null
) {
    val remainingCents: Long get() = budgetCents - expenseCents
    val hasBudget: Boolean get() = budgetCents > 0L
    val progress: Float
        get() = if (budgetCents <= 0L) 0f
        else (expenseCents.toFloat() / budgetCents).coerceIn(0f, 1f)
    val overBudget: Boolean get() = hasBudget && expenseCents > budgetCents

    val pendingFixed: List<FixedItem> get() = fixedItems.filter { !it.paid && !it.skipped }
    val pendingFixedCents: Long get() = pendingFixed.sumOf { it.actualCents }
    val fixedBudgetCents: Long
        get() = fixedItems.filter { !it.skipped }.sumOf { it.actualCents }
    /** 扣掉尚未扣的固定支出后真正能自由支配的钱。 */
    val availableCents: Long get() = remainingCents - pendingFixedCents

    val netCents: Long get() = incomeCents - expenseCents
    val savingsSaved: Long get() = savings.sumOf { it.savedCents }
    val savingsTarget: Long get() = savings.sumOf { it.goal.targetCents }
    val savingsDone: Int get() = savings.count { it.reached }

    fun categoriesFor(kind: TxKind): List<Category> =
        if (kind == TxKind.INCOME) incomeCategories else expenseCategories
}

class LedgerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = LedgerRepository(app)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _stack = MutableStateFlow<List<Route>>(listOf(Route.Expense))
    val stack: StateFlow<List<Route>> = _stack.asStateFlow()

    init {
        reload()
    }

    // ---------- 导航 ----------

    fun open(route: Route) {
        _stack.update { it + route }
    }

    fun switchTab(route: Route) {
        if (route is Route.Income || route is Route.Expense ||
            route is Route.History || route is Route.Mine
        ) {
            _stack.value = listOf(route)
        }
    }

    fun back() {
        _stack.update { if (it.size > 1) it.dropLast(1) else it }
    }

    fun openAddFromWidget(kind: TxKind) {
        _stack.value = listOf(Route.Expense, Route.Add(kind = kind))
    }

    // ---------- 读取 ----------

    fun reload() {
        viewModelScope.launch {
            val next = withContext(Dispatchers.IO) {
                // 数据库 / 日期计算任何一步抛异常都不能让进程崩掉。
                // 真机（尤其国产 ROM 首次建库、SD 卡损坏、后台被杀）出现过
                // SQLiteDatabaseCorruptException / IllegalStateException，
                // 这里兜底成「空账本 + 错误提示」，让 UI 还能进去。
                runCatching { buildState() }.getOrElse { error ->
                    Log.e("LedgerVM", "buildState failed", error)
                    _state.value.copy(loading = false, loadError = error.message ?: "读取失败")
                }
            }
            _state.value = next
            withContext(Dispatchers.IO) {
                runCatching { BubbleWidget().updateAll(getApplication()) }
                    .onFailure { Log.w("LedgerVM", "widget update failed", it) }
            }
        }
    }

    private fun buildState(): UiState {
        val today = LocalDate.now()
        val startDay = repo.prefs.cycleStartDay
        val cycle = CycleMath.cycleFor(today, startDay)
        val budget = repo.budgetOrNull(cycle.key) ?: repo.prefs.defaultBudgetCents

        val touching = repo.recordsTouching(cycle)
        val expenses = touching.filter { it.kind == TxKind.EXPENSE }
        val incomes = touching.filter { it.kind == TxKind.INCOME }

        // 分摊记录按重叠天数折算，不按原始金额
        fun amountOf(r: RecordItem) = r.amountIn(cycle.start, cycle.endExclusive)

        val expenseTotal = expenses.sumOf { amountOf(it) }
        val incomeTotal = incomes.sumOf { amountOf(it) }
        val fixedTotal = expenses.filter { it.tag == ExpenseTag.FIXED }.sumOf { amountOf(it) }
        val variableTotal = expenses.filter { it.tag == ExpenseTag.VARIABLE }.sumOf { amountOf(it) }

        val todayStart = CycleMath.startMillis(today)
        val todayEnd = CycleMath.startMillis(today.plusDays(1))
        val todayExpense = expenses
            .filter { it.createdAt in todayStart until todayEnd }
            .sumOf { it.amountCents }

        val allCats = repo.allCategories()
        val catById = allCats.associateBy { it.id }

        fun breakdownOf(list: List<RecordItem>, total: Long): List<CategorySpend> {
            val group = list.groupBy { it.categoryId }
            val sums = group.mapValues { (_, rs) -> rs.sumOf { amountOf(it) } }
            return group.map { (catId, rs) ->
                val first = rs.first()
                val cat = catById[catId] ?: Category(
                    catId, first.categoryName, first.categoryIcon, first.categoryColor,
                    Int.MAX_VALUE, true, first.kind, 0
                )
                CategorySpend(
                    category = cat,
                    totalCents = sums.getValue(catId),
                    count = rs.size,
                    share = if (total > 0) sums.getValue(catId).toFloat() / total else 0f
                )
            }.sortedByDescending { it.totalCents }
        }

        val expenseBreakdown = breakdownOf(expenses, expenseTotal)
        val incomeBreakdown = breakdownOf(incomes, incomeTotal)

        // 历史
        val allRecords = repo.allRecords()
        val byCycle = allRecords.groupBy {
            CycleMath.cycleFor(CycleMath.localDate(it.createdAt), startDay).key
        }
        val budgetMap = repo.allBudgets()

        var floor: LocalDate? = allRecords.lastOrNull()?.let {
            CycleMath.cycleFor(CycleMath.localDate(it.createdAt), startDay).start
        }
        budgetMap.keys.minOrNull()?.let { key ->
            runCatching { LocalDate.parse(key) }.getOrNull()?.let { d ->
                if (floor == null || d.isBefore(floor)) floor = d
            }
        }

        val history = mutableListOf<CycleSummary>()
        var cursor = cycle
        var guard = 0
        while (guard < 60) {
            val rs = byCycle[cursor.key].orEmpty()
            val exp = rs.filter { it.kind == TxKind.EXPENSE }
            val inc = rs.filter { it.kind == TxKind.INCOME }
            val expTotal = exp.sumOf { it.amountCents }
            val incTotal = inc.sumOf { it.amountCents }
            val top = exp.groupBy { it.categoryId }
                .maxByOrNull { e -> e.value.sumOf { it.amountCents } }
                ?.value?.firstOrNull()

            history += CycleSummary(
                cycle = cursor,
                expenseCents = expTotal,
                incomeCents = incTotal,
                fixedCents = exp.filter { it.tag == ExpenseTag.FIXED }.sumOf { it.amountCents },
                variableCents = exp.filter { it.tag == ExpenseTag.VARIABLE }
                    .sumOf { it.amountCents },
                budgetCents = budgetMap[cursor.key] ?: repo.prefs.defaultBudgetCents,
                count = rs.size,
                topIcon = top?.categoryIcon ?: "Sparkle",
                topName = top?.categoryName ?: "还没记账",
                active = cursor.key == cycle.key
            )
            if (floor != null && !cursor.start.isAfter(floor)) break
            cursor = CycleMath.previous(cursor)
            guard++
        }

        return UiState(
            loading = false,
            expenseCategories = repo.expenseCategories(),
            incomeCategories = repo.incomeCategories(),
            usage = repo.categoryUsage(),
            cycle = cycle,
            startDay = startDay,
            budgetCents = budget,
            expenseRecords = expenses,
            expenseCents = expenseTotal,
            fixedCents = fixedTotal,
            variableCents = variableTotal,
            todayExpenseCents = todayExpense,
            breakdown = expenseBreakdown,
            incomeRecords = incomes,
            incomeCents = incomeTotal,
            incomeBreakdown = incomeBreakdown,
            daysLeft = CycleMath.daysLeft(cycle, today),
            elapsed = CycleMath.elapsedFraction(cycle, today),
            fixedItems = buildFixedItems(cycle, today, catById),
            savings = buildSavings(cycle),
            history = history
        )
    }

    private fun buildFixedItems(
        cycle: Cycle,
        today: LocalDate,
        catById: Map<Long, Category>
    ): List<FixedItem> {
        val fixed = repo.fixedExpenses()
        if (fixed.isEmpty()) return emptyList()
        val statuses = repo.allFixedStatuses()

        return fixed.map { item ->
            val chargeDate = CycleMath.chargeDateIn(cycle, item.chargeDay)
            val key = chargeDate.toString()
            val status = statuses["${item.id}|$key"]
            val skipped = status?.skipped == true
            val paid = status?.paid == true

            val actual = when (item.mode) {
                FixedMode.FIXED -> item.amountCents
                // 浮动项：本月记过就用实际值，否则用参考值
                FixedMode.VARIABLE -> status?.actualCents?.takeIf { it > 0 } ?: item.amountCents
                // 按量缴费：从分摊记录里算本期应计
                FixedMode.METERED -> status?.actualCents ?: 0L
            }

            FixedItem(
                fixed = item,
                paid = paid,
                chargeDate = chargeDate,
                daysUntil = ChronoUnit.DAYS.between(today, chargeDate).toInt(),
                actualCents = if (skipped) 0L else actual,
                skipped = skipped,
                spreadHint = status?.spreadNote
            )
        }.sortedBy { it.chargeDate }
    }

    private fun buildSavings(cycle: Cycle): List<SavingsState> {
        val goals = repo.savingsGoals()
        if (goals.isEmpty()) return emptyList()
        val progress = repo.savingsProgress(cycle.key)
        return goals.map { goal ->
            val saved = progress[goal.id] ?: 0L
            SavingsState(goal = goal, savedCents = saved, done = saved >= goal.targetCents)
        }
    }

    suspend fun loadRecord(id: Long): RecordItem? = withContext(Dispatchers.IO) {
        repo.recordById(id)
    }

    suspend fun loadCycleDetail(key: String): CycleDetail? = withContext(Dispatchers.IO) {
        val startDay = repo.prefs.cycleStartDay
        val cycle = CycleMath.cycleFromKey(key, startDay) ?: return@withContext null
        val touching = repo.recordsTouching(cycle)
        val expenses = touching.filter { it.kind == TxKind.EXPENSE }
        val incomes = touching.filter { it.kind == TxKind.INCOME }
        fun amountOf(r: RecordItem) = r.amountIn(cycle.start, cycle.endExclusive)

        val expTotal = expenses.sumOf { amountOf(it) }
        val incTotal = incomes.sumOf { amountOf(it) }
        val cats = repo.allCategories().associateBy { it.id }

        fun breakdownOf(list: List<RecordItem>, total: Long): List<CategorySpend> =
            list.groupBy { it.categoryId }.map { (catId, rs) ->
                val first = rs.first()
                val cat = cats[catId] ?: Category(
                    catId, first.categoryName, first.categoryIcon, first.categoryColor,
                    Int.MAX_VALUE, true, first.kind, 0
                )
                val sub = rs.sumOf { amountOf(it) }
                CategorySpend(cat, sub, rs.size, if (total > 0) sub.toFloat() / total else 0f)
            }.sortedByDescending { it.totalCents }

        val budget = repo.budgetOrNull(cycle.key) ?: repo.prefs.defaultBudgetCents
        val top = breakdownOf(expenses, expTotal).firstOrNull()

        CycleDetail(
            summary = CycleSummary(
                cycle = cycle,
                expenseCents = expTotal,
                incomeCents = incTotal,
                fixedCents = expenses.filter { it.tag == ExpenseTag.FIXED }
                    .sumOf { amountOf(it) },
                variableCents = expenses.filter { it.tag == ExpenseTag.VARIABLE }
                    .sumOf { amountOf(it) },
                budgetCents = budget,
                count = touching.size,
                topIcon = top?.category?.icon ?: "Sparkle",
                topName = top?.category?.name ?: "还没记账",
                active = cycle.key == CycleMath.cycleFor(LocalDate.now(), startDay).key
            ),
            breakdown = breakdownOf(expenses, expTotal),
            incomeBreakdown = breakdownOf(incomes, incTotal),
            records = touching
        )
    }

    // ---------- 账目写入 ----------

    fun saveRecord(
        id: Long?,
        amountCents: Long,
        categoryId: Long,
        note: String,
        createdAt: Long,
        kind: TxKind,
        tag: ExpenseTag,
        spreadStart: LocalDate?,
        spreadEnd: LocalDate?,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (id == null) {
                    repo.insertRecord(
                        amountCents, categoryId, note, createdAt, kind, tag,
                        spreadStart, spreadEnd
                    )
                } else {
                    repo.updateRecord(
                        id, amountCents, categoryId, note, createdAt, kind, tag,
                        spreadStart, spreadEnd
                    )
                }
            }
            reload()
            onSaved()
        }
    }

    fun deleteRecord(id: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteRecord(id) }
            reload()
            onDeleted()
        }
    }

    // ---------- 分类 ----------

    fun saveCategory(
        id: Long?,
        name: String,
        icon: String,
        color: Long,
        kind: TxKind,
        monthlyBudgetCents: Long,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (id == null) {
                    repo.insertCategory(name, icon, color, kind, monthlyBudgetCents)
                } else {
                    repo.updateCategory(id, name, icon, color, monthlyBudgetCents)
                }
            }
            reload()
            onSaved()
        }
    }

    fun deleteCategory(id: Long, onResult: (archived: Boolean, recordCount: Int) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repo.deleteCategory(id) }
            reload()
            onResult(result.archived, result.recordCount)
        }
    }

    fun setCategoryBudget(categoryId: Long, cents: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val cat = repo.allCategories().firstOrNull { it.id == categoryId } ?: return@withContext
                repo.updateCategory(cat.id, cat.name, cat.icon, cat.color, cents)
            }
            reload()
        }
    }

    // ---------- 设置 ----------

    fun setCycleStartDay(day: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.prefs.cycleStartDay = day }
            reload()
        }
    }

    fun setCurrentCycleBudget(cents: Long) {
        val key = _state.value.cycle.key
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setBudget(key, cents) }
            reload()
        }
    }

    fun setDefaultBudget(cents: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.prefs.defaultBudgetCents = cents }
            reload()
        }
    }

    // ---------- 固定支出 ----------

    fun saveFixed(
        id: Long?,
        name: String,
        mode: FixedMode,
        iconKey: String,
        amountCents: Long,
        categoryId: Long,
        chargeDay: Int,
        note: String,
        active: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (id == null) {
                    repo.insertFixedExpense(
                        name, mode, iconKey, amountCents, categoryId, chargeDay, note
                    )
                } else {
                    repo.updateFixedExpense(
                        id, name, mode, iconKey, amountCents, categoryId, chargeDay, note, active
                    )
                }
            }
            reload()
            onSaved()
        }
    }

    /** 勾选/取消：勾上就在扣款日记一笔，取消就删掉。 */
    fun toggleFixedPaid(item: FixedItem) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val key = item.chargeDate.toString()
                if (item.paid) {
                    repo.putFixedStatus(
                        item.fixed.id, key, paid = false, skipped = false,
                        actualCents = item.actualCents, spreadNote = item.spreadHint
                    )
                    repo.allRecords()
                        .firstOrNull { matchesFixed(item, it) }
                        ?.let { repo.deleteRecord(it.id) }
                } else {
                    val amount = item.actualCents
                    repo.putFixedStatus(
                        item.fixed.id, key, paid = true, skipped = false,
                        actualCents = amount, spreadNote = item.spreadHint
                    )
                    if (amount > 0 && repo.allRecords().none { matchesFixed(item, it) }) {
                        val millis = CycleMath.startMillis(item.chargeDate) + 9 * 3_600_000L
                        repo.insertRecord(
                            amountCents = amount,
                            categoryId = item.fixed.categoryId,
                            note = item.fixed.name,
                            createdAt = millis,
                            kind = TxKind.EXPENSE,
                            tag = ExpenseTag.FIXED
                        )
                    }
                }
            }
            reload()
        }
    }

    private fun matchesFixed(item: FixedItem, record: RecordItem): Boolean {
        val date = CycleMath.localDate(record.createdAt)
        return record.note == item.fixed.name &&
            record.amountCents == item.actualCents &&
            date == item.chargeDate
    }

    /** 浮动项：本月改成别的金额，顺带更新已记的账。 */
    fun setFixedActual(item: FixedItem, cents: Long) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val key = item.chargeDate.toString()
                repo.putFixedStatus(
                    item.fixed.id, key, paid = item.paid, skipped = false,
                    actualCents = cents, spreadNote = item.spreadHint
                )
                if (item.paid) {
                    repo.allRecords().firstOrNull { matchesFixed(item, it) }?.let { old ->
                        repo.updateRecord(
                            old.id, cents, old.categoryId, old.note, old.createdAt,
                            old.kind, old.tag, old.spreadStart, old.spreadEnd
                        )
                    }
                }
            }
            reload()
        }
    }

    /** 本月不发生。 */
    fun skipFixed(item: FixedItem, skipped: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val key = item.chargeDate.toString()
                if (skipped) {
                    repo.allRecords().firstOrNull { matchesFixed(item, it) }
                        ?.let { repo.deleteRecord(it.id) }
                }
                repo.putFixedStatus(
                    item.fixed.id, key, paid = false, skipped = skipped,
                    actualCents = item.actualCents, spreadNote = item.spreadHint
                )
            }
            reload()
        }
    }

    fun deleteFixed(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteFixedExpense(id) }
            reload()
            onDone()
        }
    }

    suspend fun loadFixed(id: Long): FixedExpense? = withContext(Dispatchers.IO) {
        repo.fixedExpenses(includeInactive = true).firstOrNull { it.id == id }
    }

    // ---------- 攒钱计划 ----------

    fun saveSavingsGoal(
        id: Long?,
        name: String,
        targetCents: Long,
        active: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (id == null) {
                    repo.insertSavingsGoal(name, targetCents)
                } else {
                    repo.updateSavingsGoal(id, name, targetCents, active)
                }
            }
            reload()
            onSaved()
        }
    }

    fun deleteSavingsGoal(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteSavingsGoal(id) }
            reload()
            onDone()
        }
    }

    fun setSavingsSaved(goalId: Long, cents: Long) {
        val key = _state.value.cycle.key
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.setSavingsProgress(goalId, key, cents) }
            reload()
        }
    }

    fun cycleStartDayNow(): Int = repo.prefs.cycleStartDay
}
