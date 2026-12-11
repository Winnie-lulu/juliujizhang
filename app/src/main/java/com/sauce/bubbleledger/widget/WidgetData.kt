package com.sauce.bubbleledger.widget

import android.content.Context
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.FixedExpense
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.data.WidgetSnapshot
import java.time.LocalDate

/** 小组件只读它需要的几个数。 */
object WidgetData {

    fun load(context: Context): WidgetSnapshot {
        val repo = LedgerRepository(context)
        val today = LocalDate.now()
        val cycle = CycleMath.cycleFor(today, repo.prefs.cycleStartDay)
        val touching = repo.recordsTouching(cycle)

        val expenses = touching.filter { it.kind == TxKind.EXPENSE }
        val incomes = touching.filter { it.kind == TxKind.INCOME }
        fun amountOf(r: com.sauce.bubbleledger.data.RecordItem) =
            r.amountIn(cycle.start, cycle.endExclusive)

        val spent = expenses.sumOf { amountOf(it) }
        val income = incomes.sumOf { amountOf(it) }

        val todayStart = CycleMath.startMillis(today)
        val todayEnd = CycleMath.startMillis(today.plusDays(1))
        val todaySpent = expenses
            .filter { it.createdAt in todayStart until todayEnd }
            .sumOf { it.amountCents }

        val budget = repo.budgetOrNull(cycle.key) ?: repo.prefs.defaultBudgetCents

        // 待扣的固定支出要预扣。
        // 注意：浮动项要用「本月实际值」，不能只看参考金额，
        // 否则 App 里写「能花 6177」、桌面组件写「能花 7177」，差一笔。
        val statuses = repo.allFixedStatuses()
        val pending = repo.fixedExpenses().filter { item ->
            val chargeDate = CycleMath.chargeDateIn(cycle, item.chargeDay)
            val st = statuses["${item.id}|${chargeDate}"]
            !(st?.paid == true) && !(st?.skipped == true)
        }.filter { it.mode != FixedMode.METERED }

        fun pendingAmountOf(item: FixedExpense): Long = when (item.mode) {
            FixedMode.FIXED -> item.amountCents
            FixedMode.VARIABLE -> {
                val chargeDate = CycleMath.chargeDateIn(cycle, item.chargeDay)
                statuses["${item.id}|${chargeDate}"]?.actualCents?.takeIf { it > 0 }
                    ?: item.amountCents
            }
            FixedMode.METERED -> 0L
        }

        return WidgetSnapshot(
            budgetCents = budget,
            spentCents = spent,
            todaySpentCents = todaySpent,
            daysLeft = CycleMath.daysLeft(cycle, today),
            progress = if (budget > 0) (spent.toFloat() / budget).coerceIn(0f, 1f) else 0f,
            incomeCents = income,
            pendingFixedCents = pending.sumOf { pendingAmountOf(it) },
            pendingFixedCount = pending.size
        )
    }
}
