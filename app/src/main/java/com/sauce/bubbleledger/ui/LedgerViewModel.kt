package com.sauce.bubbleledger.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sauce.bubbleledger.data.Category
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CategoryUsage
import com.sauce.bubbleledger.data.Cycle
import com.sauce.bubbleledger.data.CycleDetail
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.CycleSummary
import com.sauce.bubbleledger.data.DbHelper
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedExpense
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Prefs
import com.sauce.bubbleledger.data.RecordItem
import com.sauce.bubbleledger.data.SavingsGoal
import com.sauce.bubbleledger.data.SavingsMode
import com.sauce.bubbleledger.data.SavingsState
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.widget.LedgerWidgetProvider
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
    /** 收入页 */
    data object Income : Route
    /** 支出页 */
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

    /** 最近一个账期（本周期）每个分类的笔数与金额 —— 支出页「花在哪儿」和分类页的用量用它。 */
    val cycleUsage: Map<Long, CategoryUsage> = emptyMap(),

    /** 全周期（所有历史账目合计）的分类支出 —— 历史页顶部的「全周期」用它。 */
    val allTimeBreakdown: List<CategorySpend> = emptyList(),
    val cycle: Cycle = CycleMath.cycleFor(LocalDate.now(), 10),
    val startDay: Int = 10,
    val budgetCents: Long = 0L,

    /** 外观：0 跟随系统、1 浅色、2 深色。默认浅色。 */
    val themeMode: Int = Prefs.THEME_LIGHT,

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
    val savingsSaved: Long get() = savings.sumOf { it.effectiveSavedCents }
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

    /**
     * reload 会并发：点保存触发一次、onResume 触发一次、连续快速操作再触发几次。
     * 每个都是独立协程，没有序号保护的话，**先发起但后完成**的那次会把新数据
     * 盖回旧数据 —— 用户看到的就是「明明保存了，列表还是老样子」。
     *
     * 注意：必须声明在 init 之前，因为 init 里就会调 reload()。
     */
    private val reloadSeq = java.util.concurrent.atomic.AtomicLong(0)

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
        val seq = reloadSeq.incrementAndGet()
        viewModelScope.launch {
            val next = withContext(Dispatchers.IO) {
                // 先补一次结构：旧库可能缺列（例如 categories.icon），
                // 不补的话查询会一直报 no such column，账本整个打不开。
                runCatching { DbHelper.ensureSchema(getApplication()) }
                    .onFailure { Log.e(TAG, "ensureSchema failed", it) }

                // 数据库 / 日期计算任何一步抛异常都不能让进程崩掉。
                // 真机（尤其国产 ROM 首次建库、SD 卡损坏、后台被杀）出现过
                // SQLiteDatabaseCorruptException / IllegalStateException，
                // 这里兜底成「空账本 + 错误提示」，让 UI 还能进去。
                runCatching { buildState() }.getOrElse { error ->
                    Log.e(TAG, "buildState failed", error)
                    _state.value.copy(
                        loading = false,
                        // 不要把这句 SQL 原文抛给用户看
                        loadError = "账本读取失败，已尝试自动修复，请重新打开 App"
                    )
                }
            }
            // 有更新的 reload 已经跑过（或正在跑）就别覆盖它
            if (seq != reloadSeq.get()) return@launch
            _state.value = next
            // refreshAll 内部已经吞掉异常并做 IO，这里直接调即可
            LedgerWidgetProvider.refreshAll(getApplication())
        }
    }

    private fun buildState(): UiState {
        val today = LocalDate.now()
        val startDay = repo.prefs.cycleStartDay
        val cycle = CycleMath.cycleFor(today, startDay)
        val budget = repo.budgetOrNull(cycle.key) ?: repo.prefs.defaultBudgetCents

        val touching = repo.recordsTouching(cycle)
        // 按**保存时刻**倒序：刚记的那笔永远在最上面。
        // 不能用 created_at —— 那是记账日期，固定支出会提前写到未来的扣款日，
        // 直接排会把「8月25日的房租」顶到「今天记的三顿饭」前面。
        // 老账目 saved_at = 0，回退到 created_at。
        val newestFirst = compareByDescending<RecordItem> {
            if (it.savedAt > 0) it.savedAt else it.createdAt
        }.thenByDescending { it.id }
        val expenses = touching.filter { it.kind == TxKind.EXPENSE }.sortedWith(newestFirst)
        val incomes = touching.filter { it.kind == TxKind.INCOME }.sortedWith(newestFirst)

        // 分摊记录按重叠天数折算，不按原始金额
        fun amountOf(r: RecordItem) = r.amountIn(cycle.start, cycle.endExclusive)

        val expenseTotal = expenses.sumOf { amountOf(it) }
        val incomeTotal = incomes.sumOf { amountOf(it) }
        val fixedTotal = expenses.filter { it.tag == ExpenseTag.FIXED }.sumOf { amountOf(it) }
        val variableTotal = expenses.filter { it.tag == ExpenseTag.VARIABLE }.sumOf { amountOf(it) }

        val todayStart = CycleMath.startMillis(today)
        val todayEnd = CycleMath.startMillis(today.plusDays(1))
        // 「今日」也要按天折算：今天登记一笔覆盖 3 个月的电费 300，
        // 今日应该是今天的份额（约 3.3 元），不是 300。
        // 否则首页「今日」和「本周期已花」永远对不上。
        val todayExpense = expenses
            .filter { it.createdAt in todayStart until todayEnd }
            .sumOf { it.amountIn(today, today.plusDays(1)) }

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

        // 全周期分类：不按周期切，分摊账按原始金额整笔计入 —— 「全周期」就该是这笔钱的全貌
        val allExpenses = allRecords.filter { it.kind == TxKind.EXPENSE }
        val allTimeTotal = allExpenses.sumOf { it.amountCents }
        val allTimeBreakdown = allExpenses.groupBy { it.categoryId }.map { (catId, rs) ->
            val first = rs.first()
            val cat = catById[catId] ?: Category(
                catId, first.categoryName, first.categoryIcon, first.categoryColor,
                Int.MAX_VALUE, true, first.kind, 0
            )
            val sub = rs.sumOf { it.amountCents }
            CategorySpend(
                category = cat,
                totalCents = sub,
                count = rs.size,
                share = if (allTimeTotal > 0) sub.toFloat() / allTimeTotal else 0f
            )
        }.sortedByDescending { it.totalCents }

        // 最近一个账期（本周期）每个分类的笔数与金额 —— 分类页的用量显示用它
        val cycleUsage = touching.groupBy { it.categoryId }.map { (catId, rs) ->
            catId to CategoryUsage(count = rs.size, totalCents = rs.sumOf { amountOf(it) })
        }.toMap()

        // 按周期分组。
        // 注意：分摊记录（水电）会跨好几个月，只按 createdAt 归到「记账那天所在的周期」
        // 会让后面每个周期都看不到它。必须把它塞进它真正覆盖的每个周期。
        val byCycle = mutableMapOf<String, MutableList<RecordItem>>()
        allRecords.forEach { r ->
            val start = r.spreadStart
            val end = r.spreadEnd
            if (start != null && end != null && r.isSpread) {
                var c = CycleMath.cycleFor(start, startDay)
                var g = 0
                while (g < 36 && c.start.isBefore(end)) {
                    if (r.touches(c.start, c.endExclusive)) {
                        byCycle.getOrPut(c.key) { mutableListOf() }.add(r)
                    }
                    c = CycleMath.next(c)
                    g++
                }
            } else {
                val key = CycleMath.cycleFor(CycleMath.localDate(r.createdAt), startDay).key
                byCycle.getOrPut(key) { mutableListOf() }.add(r)
            }
        }
        val budgetMap = repo.allBudgets()

        var floor: LocalDate? = allRecords.lastOrNull()?.let { r ->
            val from = r.spreadStart ?: CycleMath.localDate(r.createdAt)
            CycleMath.cycleFor(from, startDay).start
        }
        budgetMap.keys.minOrNull()?.let { key ->
            runCatching { LocalDate.parse(key) }.getOrNull()?.let { d ->
                if (floor == null || d.isBefore(floor)) floor = d
            }
        }
        // 空账本时 floor 为 null，循环的退出条件会永远不成立，
        // 结果跑满 guard 60 次，历史页显示「60 个周期」全是 ¥0。
        // 兜底成当前周期，新用户只看到一行「本期」。
        if (floor == null) floor = cycle.start

        val history = mutableListOf<CycleSummary>()
        var cursor = cycle
        var guard = 0
        while (guard < 60) {
            val rs = byCycle[cursor.key].orEmpty()
            val exp = rs.filter { it.kind == TxKind.EXPENSE }
            val inc = rs.filter { it.kind == TxKind.INCOME }
            // 和支出页、周期详情页保持同一口径：分摊记录按重叠天数折算
            fun inCycle(r: RecordItem) = r.amountIn(cursor.start, cursor.endExclusive)

            val expTotal = exp.sumOf { inCycle(it) }
            val incTotal = inc.sumOf { inCycle(it) }
            val top = exp.groupBy { it.categoryId }
                .maxByOrNull { e -> e.value.sumOf { inCycle(it) } }
                ?.value?.firstOrNull()

            history += CycleSummary(
                cycle = cursor,
                expenseCents = expTotal,
                incomeCents = incTotal,
                fixedCents = exp.filter { it.tag == ExpenseTag.FIXED }.sumOf { inCycle(it) },
                variableCents = exp.filter { it.tag == ExpenseTag.VARIABLE }
                    .sumOf { inCycle(it) },
                budgetCents = budgetMap[cursor.key] ?: repo.prefs.defaultBudgetCents,
                count = rs.size,
                topIcon = top?.categoryIcon ?: "Sparkle",
                topName = top?.categoryName ?: "还没记账",
                active = cursor.key == cycle.key
            )
            if (!cursor.start.isAfter(floor)) break
            cursor = CycleMath.previous(cursor)
            guard++
        }

        return UiState(
            loading = false,
            expenseCategories = repo.expenseCategories(),
            incomeCategories = repo.incomeCategories(),
            usage = repo.categoryUsage(),
            cycleUsage = cycleUsage,
            allTimeBreakdown = allTimeBreakdown,
            cycle = cycle,
            startDay = startDay,
            themeMode = repo.prefs.themeMode,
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
        val totals = repo.savingsTotals()
        return goals.map { goal ->
            val saved = progress[goal.id] ?: 0L
            SavingsState(
                goal = goal,
                savedCents = saved,
                done = saved >= goal.targetCents,
                totalSavedCents = totals[goal.id] ?: saved
            )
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
            val error = runCatching {
                withContext(Dispatchers.IO) {
                    DbHelper.ensureSchema(getApplication())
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
            }.onFailure { Log.e(TAG, "saveRecord failed", it) }.exceptionOrNull()

            if (error != null) {
                // 写库失败不能让 App 闪退：留在当前页并把原因说出来
                _state.update { it.copy(loadError = "这一笔没存上：" + shortReason(error)) }
                return@launch
            }
            reload()
            onSaved()
        }
    }

    fun deleteRecord(id: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { repo.deleteRecord(id) }
            }.onFailure { Log.e(TAG, "deleteRecord failed", it) }.isSuccess
            if (!ok) return@launch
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
            val error = runCatching {
                withContext(Dispatchers.IO) {
                    // 旧库可能缺列（categories.icon 之类），写之前再补一次结构。
                    // 启动时补过就只是一次原子判断，几乎零成本。
                    DbHelper.ensureSchema(getApplication())

                    if (id == null) {
                        repo.insertCategory(name, icon, color, kind, monthlyBudgetCents)
                    } else {
                        repo.updateCategory(id, name, icon, color, monthlyBudgetCents)
                    }
                }
            }.onFailure { Log.e(TAG, "saveCategory failed", it) }.exceptionOrNull()

            if (error != null) {
                // 以前这里静默 return，界面关掉对话框就什么都没发生，
                // 用户只会觉得「点了没反应」。必须把原因说出来。
                _state.update {
                    it.copy(loadError = "分类没存上：" + shortReason(error))
                }
                return@launch
            }
            reload()
            onSaved()
        }
    }

    fun deleteCategory(id: Long, onResult: (archived: Boolean, recordCount: Int) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { repo.deleteCategory(id) }
            }.onFailure { Log.e(TAG, "deleteCategory failed", it) }.getOrNull() ?: return@launch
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

    /**
     * 改「每月几号开始新周期」。
     *
     * 预算、攒钱进度、固定支出勾选状态都是按周期键（起始日 / 扣款日）存的，
     * 起始日一变，旧键就对不上了：手动设的预算会回落成默认值、
     * 已勾的固定支出会变回未勾选（再勾一次就重复记账）。
     *
     * 所以换起始日前，先把这三张表里**属于当前周期**的记录搬到新键上。
     */
    fun setCycleStartDay(day: Int) {
        val oldStartDay = _state.value.startDay
        val today = LocalDate.now()
        val oldCycle = CycleMath.cycleFor(today, oldStartDay)
        val newCycle = CycleMath.cycleFor(today, day)

        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (oldCycle.key != newCycle.key) {
                        repo.remapCycleKeys(
                            oldKey = oldCycle.key,
                            newKey = newCycle.key,
                            oldStart = oldCycle.start,
                            newStart = newCycle.start,
                            oldStartDay = oldStartDay,
                            newStartDay = day
                        )
                    }
                    repo.prefs.cycleStartDay = day
                }
            }.onFailure { Log.e(TAG, "setCycleStartDay failed", it) }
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

    /** 外观切换。写盘后立刻广播新状态，主题会即时重算，不用重启。 */
    fun setThemeMode(mode: Int) {
        _state.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.prefs.themeMode = mode }
        }
    }

    /** 关掉错误提示。 */
    fun clearError() {
        _state.update { it.copy(loadError = null) }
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
            val error = runCatching {
                withContext(Dispatchers.IO) {
                    DbHelper.ensureSchema(getApplication())
                    val savedId = if (id == null) {
                        repo.insertFixedExpense(
                            name, mode, iconKey, amountCents, categoryId, chargeDay, note
                        )
                    } else {
                        repo.updateFixedExpense(
                            id, name, mode, iconKey, amountCents, categoryId, chargeDay, note, active
                        )
                        id
                    }
                    // 改了「参考金额」或「类型」之后，本月待扣要跟着变。
                    // 否则老的本月记录（fixed_paid.actual_cents）会一直压住新金额，
                    // 用户看到的就是「金额改了，待扣不动」。
                    syncPendingAmount(savedId, amountCents, chargeDay)
                }
            }.onFailure { Log.e(TAG, "saveFixed failed", it) }.exceptionOrNull()

            if (error != null) {
                _state.update { it.copy(loadError = "固定支出没存上：" + shortReason(error)) }
                return@launch
            }
            reload()
            onSaved()
        }
    }

    /**
     * 保存固定支出后，把「本月这一笔」对齐到新的金额。
     *
     * 三种情况分开处理：
     *  - 本月还没处理 → 只更新状态里的实际金额，待扣立刻跟着变；
     *  - 本月已经勾了「已扣」→ 待扣本来就不含它，但**已经记下的那笔账**
     *    也要改成新金额，否则界面上哪里都不动，用户以为没生效；
     *  - 本月已跳过 → 不动。
     */
    private fun syncPendingAmount(fixedId: Long, amountCents: Long, chargeDay: Int) {
        val startDay = repo.prefs.cycleStartDay
        val cycle = CycleMath.cycleFor(LocalDate.now(), startDay)
        val key = CycleMath.chargeDateIn(cycle, chargeDay).toString()
        val status = repo.allFixedStatuses()["$fixedId|$key"] ?: return

        when {
            status.skipped -> Unit

            status.paid -> {
                // 已记的那笔账要跟着改
                val record = repo.recordForFixed(fixedId, key)
                    ?: repo.allRecords().firstOrNull {
                        it.fixedId == fixedId && it.fixedPeriod == key
                    }
                if (record != null && record.amountCents != amountCents) {
                    repo.updateRecord(
                        record.id, amountCents, record.categoryId, record.note,
                        record.createdAt, record.kind, record.tag,
                        record.spreadStart, record.spreadEnd
                    )
                }
                repo.putFixedStatus(
                    fixedId, key, paid = true, skipped = false,
                    actualCents = amountCents, spreadNote = status.spreadNote
                )
            }

            else -> repo.putFixedStatus(
                fixedId, key, paid = false, skipped = false,
                actualCents = amountCents, spreadNote = status.spreadNote
            )
        }
    }

    /** 勾选/取消：勾上就在扣款日记一笔，取消就删掉。 */
    fun toggleFixedPaid(item: FixedItem) {
        viewModelScope.launch {
            runCatching {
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
                                tag = ExpenseTag.FIXED,
                                fixedId = item.fixed.id,
                                fixedPeriod = key
                            )
                        }
                    }
                }
            }.onFailure { Log.e(TAG, "toggleFixedPaid failed", it) }
            reload()
        }
    }

    /**
     * 这条账是不是某条固定支出在某个扣款日生成的。
     *
     * 优先用 `fixed_id + fixed_period` 精确匹配；老账目没有这两个字段，
     * 才回退到「备注 + 金额 + 日期」的猜测（并且只当作兜底）。
     */
    private fun matchesFixed(item: FixedItem, record: RecordItem): Boolean {
        val key = item.chargeDate.toString()
        if (record.fixedId != null) {
            return record.fixedId == item.fixed.id && record.fixedPeriod == key
        }
        val date = CycleMath.localDate(record.createdAt)
        return record.note == item.fixed.name &&
            record.amountCents == item.actualCents &&
            date == item.chargeDate
    }

    /** 把异常压成一句人话，别把整条 SQL 甩给用户。 */
    private fun shortReason(t: Throwable): String {
        val msg = t.message?.trim().orEmpty()
        if (msg.isEmpty()) return t::class.java.simpleName
        return msg.lineSequence().first().take(64)
    }

    /** 浮动项：本月改成别的金额，顺带更新已记的账。 */
    fun setFixedActual(item: FixedItem, cents: Long) {
        viewModelScope.launch {
            runCatching {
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
            }.onFailure { Log.e(TAG, "setFixedActual failed", it) }
            reload()
        }
    }

    /** 本月不发生。 */
    fun skipFixed(item: FixedItem, skipped: Boolean) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val key = item.chargeDate.toString()
                    if (skipped) {
                        repo.allRecords().firstOrNull { matchesFixed(item, it) }
                            ?.let { repo.deleteRecord(it.id) }
                    }
                    // 关键：跳过时把**当前实际金额**存住，恢复时再原样写回。
                    // 以前这里写的是 item.actualCents，而 skipped 状态下它已经被
                    // 置成 0（见 buildFixedItems），于是「跳过 → 恢复」会把
                    // 用户改过的 3000 冲成参考值 2000，甚至 0。
                    val keepCents = if (item.skipped && !skipped) {
                        // 正在恢复：库里的真实值读回来
                        repo.allFixedStatuses()["${item.fixed.id}|$key"]?.actualCents
                            ?: item.actualCents
                    } else {
                        item.actualCents
                    }
                    repo.putFixedStatus(
                        item.fixed.id, key, paid = false, skipped = skipped,
                        actualCents = keepCents, spreadNote = item.spreadHint
                    )
                }
            }.onFailure { Log.e(TAG, "skipFixed failed", it) }
            reload()
        }
    }

    /**
     * 「按量缴费」登记一次交费。
     *
     * 做两件事：
     *  1. 写一条带 spread 区间的账（分摊到覆盖的每个周期）；
     *  2. 把**本期所属的那次扣款**标成已处理，并记下本期应分摊的金额。
     *
     * 只做第 1 步的话，固定支出页永远显示 ¥0、待处理数不减，
     * 用户还能在首页再勾一次「标记已扣」，于是同一笔钱记两遍。
     */
    fun saveMeteredPayment(
        fixed: FixedExpense,
        amountCents: Long,
        start: LocalDate,
        endExclusive: LocalDate,
        note: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) {
                    repo.insertRecord(
                        amountCents = amountCents,
                        categoryId = fixed.categoryId,
                        note = note,
                        createdAt = CycleMath.startMillis(start) + 9 * 3_600_000L,
                        kind = TxKind.EXPENSE,
                        tag = ExpenseTag.FIXED,
                        spreadStart = start,
                        spreadEnd = endExclusive,
                        // 记到第一个覆盖到的周期上，方便精确回溯
                        fixedId = fixed.id,
                        fixedPeriod = CycleMath
                            .chargeDateIn(CycleMath.cycleFor(start, repo.prefs.cycleStartDay), fixed.chargeDay)
                            .toString()
                    )

                    // 本次缴费覆盖到的每个周期，都把对应的固定支出标记为已处理，
                    // 金额写「该周期实际分摊到的钱」。
                    val cycleStartDay = repo.prefs.cycleStartDay
                    val totalDays = ChronoUnit.DAYS.between(start, endExclusive)
                        .coerceAtLeast(1)
                    var cursor = CycleMath.cycleFor(start, cycleStartDay)
                    var guard = 0
                    while (guard < 24 && cursor.start.isBefore(endExclusive)) {
                        val overlapStart = maxOf(cursor.start, start)
                        val overlapEnd = minOf(cursor.endExclusive, endExclusive)
                        val overlapDays = ChronoUnit.DAYS.between(overlapStart, overlapEnd)
                        if (overlapDays > 0) {
                            val share = amountCents * overlapDays / totalDays
                            val chargeDate = CycleMath.chargeDateIn(cursor, fixed.chargeDay)
                            repo.putFixedStatus(
                                fixed.id,
                                chargeDate.toString(),
                                paid = true,
                                skipped = false,
                                actualCents = share,
                                spreadNote = CycleMath.spreadLabel(start, endExclusive)
                            )
                        }
                        cursor = CycleMath.next(cursor)
                        guard++
                    }
                }
            }.onFailure { Log.e(TAG, "saveMeteredPayment failed", it) }.isSuccess
            if (!ok) {
                _state.update { it.copy(loadError = "这次缴费没记上，请再试一次") }
                return@launch
            }
            reload()
            onSaved()
        }
    }

    fun deleteFixed(id: Long, onDone: () -> Unit) {        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { repo.deleteFixedExpense(id) }
            }.onFailure { Log.e(TAG, "deleteFixed failed", it) }.isSuccess
            if (!ok) return@launch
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
        mode: SavingsMode,
        active: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val error = runCatching {
                withContext(Dispatchers.IO) {
                    DbHelper.ensureSchema(getApplication())
                    if (id == null) {
                        repo.insertSavingsGoal(name, targetCents, mode)
                    } else {
                        repo.updateSavingsGoal(id, name, targetCents, active, mode)
                    }
                }
            }.onFailure { Log.e(TAG, "saveSavingsGoal failed", it) }.exceptionOrNull()

            if (error != null) {
                _state.update { it.copy(loadError = "攒钱计划没存上：" + shortReason(error)) }
                return@launch
            }
            reload()
            onSaved()
        }
    }

    fun deleteSavingsGoal(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                withContext(Dispatchers.IO) { repo.deleteSavingsGoal(id) }
            }.onFailure { Log.e(TAG, "deleteSavingsGoal failed", it) }.isSuccess
            if (!ok) return@launch
            reload()
            onDone()
        }
    }

    fun setSavingsSaved(goalId: Long, cents: Long) {
        val key = _state.value.cycle.key
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repo.setSavingsProgress(goalId, key, cents) }
            }.onFailure { Log.e(TAG, "setSavingsSaved failed", it) }
            reload()
        }
    }

    fun cycleStartDayNow(): Int = repo.prefs.cycleStartDay

    companion object {
        private const val TAG = "LedgerVM"
    }
}
