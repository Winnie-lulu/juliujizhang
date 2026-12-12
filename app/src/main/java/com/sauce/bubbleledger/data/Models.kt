package com.sauce.bubbleledger.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 账目方向：支出 / 收入。 */
enum class TxKind { EXPENSE, INCOME }

/** 支出标签：固定支出 / 非固定支出。收入没有标签。 */
enum class ExpenseTag { FIXED, VARIABLE }

/**
 * 固定支出的三种形态。
 * - FIXED：金额每月固定（手机费、宽带、会员），勾选即记
 * - VARIABLE：金额每月浮动（生活费、补课费），设参考值、当月可改，也可勾「本月不发生」
 * - METERED：按量缴费（水电），一次交多月，金额按覆盖天数分摊到各周期
 */
enum class FixedMode { FIXED, VARIABLE, METERED }

/**
 * 攒钱计划的两种类型。
 * - TARGET：攒够某个目标金额就收工（换电脑 5000）
 * - MONTHLY：每个周期固定存多少，长期重复（每月存 500）
 *
 * 两者的账都由 savings_progress 按周期累计，区别在于读法：
 * TARGET 看「离目标还差多少」，MONTHLY 看「本周期存够没有」+「累计存了多少」。
 */
enum class SavingsMode {
    TARGET, MONTHLY;

    val label: String
        get() = when (this) {
            TARGET -> "攒够目标"
            MONTHLY -> "每月存"
        }
}

/** 一个分类。收入分类与支出分类用 kind 区分。 */
data class Category(
    val id: Long,
    val name: String,
    val icon: String,
    val color: Long,
    val sort: Int,
    val archived: Boolean,
    val kind: TxKind,
    /** 该分类每个周期的预算，0 表示不设。用来管「饭钱」这类同分类多笔的情况。 */
    val monthlyBudgetCents: Long
)

/** 一条账目，已连上分类信息。 */
data class RecordItem(
    val id: Long,
    val amountCents: Long,
    val categoryId: Long,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: Long,
    val note: String,
    val createdAt: Long,
    /**
     * 真正按下保存的时刻（wall clock），只用于「最近」列表排序。
     *
     * created_at 是**记账日期**：用户能自己挑，固定支出还会被提前写到未来的
     * 扣款日（8月25日的房租在 8月1日就生成了）。按它倒序排，那些未来日期的
     * 固定支出就会永久压在今天刚记的账上面。
     *
     * 老账目没有这个值（0），排序时回退到 created_at。
     */
    val savedAt: Long = 0,
    val kind: TxKind,
    val tag: ExpenseTag,
    /** 分摊区间（只有水电这种按量缴费才有），闭开区间。 */
    val spreadStart: LocalDate?,
    val spreadEnd: LocalDate?,
    /**
     * 这条账由哪条固定支出生成（手工记的账为 null）。
     *
     * 有了它，勾选/取消勾选才能精确对上账目：
     * 以前靠「备注 + 金额 + 日期」猜，用户改过金额或备注就删不掉，
     * 同名同额的两条固定支出还会互相删错。
     */
    val fixedId: Long? = null,
    /** 固定支出对应的扣款日（`yyyy-MM-dd`），配合 [fixedId] 定位唯一一条。 */
    val fixedPeriod: String? = null
) {
    val isSpread: Boolean get() = spreadStart != null && spreadEnd != null

    /** 这条账落在某个周期里应计的金额（分摊记录按重叠天数折算）。 */
    fun amountIn(cycleStart: LocalDate, cycleEnd: LocalDate): Long {
        if (!isSpread) {
            val d = CycleMath.localDate(createdAt)
            return if (d >= cycleStart && d < cycleEnd) amountCents else 0L
        }
        val start = spreadStart!!
        val end = spreadEnd!!
        val totalDays = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1)
        val overlapStart = maxOf(start, cycleStart)
        val overlapEnd = minOf(end, cycleEnd)
        val overlapDays = ChronoUnit.DAYS.between(overlapStart, overlapEnd)
        if (overlapDays <= 0) return 0L
        return amountCents * overlapDays / totalDays
    }

    /** 该记录是否触及这个周期（用于列表过滤）。 */
    fun touches(cycleStart: LocalDate, cycleEnd: LocalDate): Boolean {
        if (!isSpread) {
            val d = CycleMath.localDate(createdAt)
            return d >= cycleStart && d < cycleEnd
        }
        return spreadStart!! < cycleEnd && spreadEnd!! > cycleStart
    }
}

/** 记账周期。start 含、endExclusive 不含。 */
data class Cycle(
    val start: LocalDate,
    val endExclusive: LocalDate,
    val startDay: Int
) {
    val key: String get() = start.toString()

    val label: String
        get() {
            val last = endExclusive.minusDays(1)
            return "${start.monthValue}月${start.dayOfMonth}日 - ${last.monthValue}月${last.dayOfMonth}日"
        }

    val shortLabel: String
        get() {
            val last = endExclusive.minusDays(1)
            return "${start.monthValue}.${start.dayOfMonth} - ${last.monthValue}.${last.dayOfMonth}"
        }

    val totalDays: Int get() = ChronoUnit.DAYS.between(start, endExclusive).toInt()
}

/** 某分类在本周期的花销 + 月预算进度。 */
data class CategorySpend(
    val category: Category,
    val totalCents: Long,
    val count: Int,
    val share: Float
) {
    val hasBudget: Boolean get() = category.monthlyBudgetCents > 0
    val budgetProgress: Float
        get() = if (!hasBudget) 0f
        else (totalCents.toFloat() / category.monthlyBudgetCents).coerceIn(0f, 1f)
    val overBudget: Boolean get() = hasBudget && totalCents > category.monthlyBudgetCents
}

/** 历史列表里的一张周期卡片。 */
data class CycleSummary(
    val cycle: Cycle,
    val expenseCents: Long,
    val incomeCents: Long,
    val fixedCents: Long,
    val variableCents: Long,
    val budgetCents: Long,
    val count: Int,
    val topIcon: String,
    val topName: String,
    val active: Boolean
) {
    val netCents: Long get() = incomeCents - expenseCents
}

/** 周期详情页的数据。 */
data class CycleDetail(
    val summary: CycleSummary,
    val breakdown: List<CategorySpend>,
    val incomeBreakdown: List<CategorySpend>,
    val records: List<RecordItem>
)

/** 分类管理页的用量统计。 */
data class CategoryUsage(
    val count: Int,
    val totalCents: Long
)

/**
 * 每月固定支出。amountCents 的含义随 mode 变化：
 * FIXED = 固定金额；VARIABLE = 参考金额；METERED = 不用（按实际缴费）
 */
data class FixedExpense(
    val id: Long,
    val name: String,
    val mode: FixedMode,
    val icon: String,
    val amountCents: Long,
    val categoryId: Long,
    val chargeDay: Int,
    val note: String,
    val active: Boolean
)

/** 固定支出在本周期的状态。 */
data class FixedItem(
    val fixed: FixedExpense,
    val paid: Boolean,
    val chargeDate: LocalDate,
    val daysUntil: Int,
    /** 本月实际发生额（VARIABLE 可改；METERED 是分摊到本期的部分）。 */
    val actualCents: Long,
    /** 本月标记为「不发生」。 */
    val skipped: Boolean,
    /** METERED 记录的分摊说明，如「覆盖 3 个月」。 */
    val spreadHint: String?
)

/** 攒钱计划。 */
data class SavingsGoal(
    val id: Long,
    val name: String,
    /**
     * TARGET 模式下是总目标；MONTHLY 模式下是**每个周期要存的钱**。
     * 两种情况都拿它当分母算本周期进度，所以字段没有改名。
     */
    val targetCents: Long,
    val sort: Int,
    val active: Boolean,
    val mode: SavingsMode = SavingsMode.TARGET
)

/** 攒钱计划在某周期的状态。 */
data class SavingsState(
    val goal: SavingsGoal,
    /** 本周期存进去的钱。 */
    val savedCents: Long,
    val done: Boolean,
    /** 这个计划从建立到现在一共存了多少（跨周期累加）。 */
    val totalSavedCents: Long = 0
) {
    /**
     * 用来和 targetCents 比的那个数。
     *
     * - 「攒够目标」看**累计**：5000 的电脑要攒好几个月，如果每个周期清零，
     *   进度永远停在个位数，「达成」也永远不会亮。
     * - 「每月存」看**本周期**：这个类型本身就是每期重新算。
     */
    val effectiveSavedCents: Long
        get() = if (goal.mode == SavingsMode.MONTHLY) savedCents else totalSavedCents

    val progress: Float
        get() = if (goal.targetCents <= 0) 0f
        else (effectiveSavedCents.toFloat() / goal.targetCents).coerceIn(0f, 1f)

    val reached: Boolean
        get() = goal.targetCents > 0 && effectiveSavedCents >= goal.targetCents
}

/** 桌面小组件需要的快照。 */
data class WidgetSnapshot(
    val budgetCents: Long,
    val spentCents: Long,
    val todaySpentCents: Long,
    val daysLeft: Int,
    val progress: Float,
    val incomeCents: Long,
    val pendingFixedCents: Long,
    val pendingFixedCount: Int,
    /** 读取失败：小组件显示"点开看看"而不是空白。 */
    val failed: Boolean = false
) {
    val remainingCents: Long get() = budgetCents - spentCents - pendingFixedCents
    val hasBudget: Boolean get() = budgetCents > 0
}
