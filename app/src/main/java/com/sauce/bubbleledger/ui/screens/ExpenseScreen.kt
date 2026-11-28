package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.RecordItem
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.components.ProgressBar
import com.sauce.bubbleledger.ui.components.SectionTitle
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.icons.iconForFixed
import com.sauce.bubbleledger.ui.icons.FlowMark
import com.sauce.bubbleledger.data.CategoryUsage
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 节流页：支出总览 + 固定支出（三种模式）+ 分类（含月预算）+ 最近账单。
 */
@Composable
fun ExpenseScreen(
    state: UiState,
    onAddExpense: () -> Unit,
    onAddFixed: () -> Unit,
    onEditRecord: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onSetBudget: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFixed: () -> Unit,
    onToggleFixed: (FixedItem) -> Unit,
    onEditFixedActual: (FixedItem) -> Unit,
    onSkipFixed: (FixedItem) -> Unit,
    onOpenSavings: () -> Unit
) {
    var showBudgetDialog by remember { mutableStateOf(false) }
    var actualEditTarget by remember { mutableStateOf<FixedItem?>(null) }
    val today = LocalDate.now()
    val elapsedDays = (ChronoUnit.DAYS.between(state.cycle.start, today).toInt() + 1)
        .coerceAtLeast(1)
    val dailyAverage = state.expenseCents / elapsedDays

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Money.fullDayLabel(today).take(6),
                        color = Ink.Tertiary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FlowMark(size = 26.dp, color = Ink.Water, accent = Ink.WaterDeep)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "节流",
                            color = Ink.Primary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, Ink.Line, CircleShape)
                        .background(Ink.Card)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    DoodleIcon(Doodle.Target, size = 17.dp, color = Ink.Secondary)
                }
            }
        }

        item { ExpensePanel(state = state, onEditBudget = { showBudgetDialog = true }) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(
                    icon = Doodle.Calendar,
                    label = "今日",
                    cents = state.todayExpenseCents,
                    sub = "${state.expenseRecords.count { CycleMath.localDate(it.createdAt) == today }} 笔",
                    tint = Ink.Sky,
                    modifier = Modifier.weight(1f)
                )
                MiniStat(
                    icon = Doodle.Chart,
                    label = "日均",
                    cents = dailyAverage,
                    sub = "共 ${state.expenseRecords.size} 笔",
                    tint = Ink.Sage,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 固定支出
        item {
            SectionTitle(
                title = "固定支出",
                trailing = { GhostPill(text = "管理", icon = Doodle.Repeat, onClick = onOpenFixed) }
            )
        }
        item {
            FixedBlock(
                items = state.fixedItems,
                onToggle = onToggleFixed,
                onEditActual = { actualEditTarget = it },
                onSkip = onSkipFixed,
                onManage = onOpenFixed,
                onAdd = onAddFixed
            )
        }

        // 分类
        item {
            SectionTitle(
                title = "分类花销",
                trailing = {
                    GhostPill(text = "编辑分类", icon = Doodle.Palette, onClick = onOpenCategories)
                }
            )
        }
        item {
            if (state.breakdown.isEmpty()) {
                PaperCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DoodleIcon(Doodle.Sparkle, size = 24.dp, color = Ink.Tertiary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "这个周期还没有支出",
                            color = Ink.Secondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                PaperCard(padding = 15.dp) {
                    state.breakdown.forEachIndexed { index, item ->
                        if (index > 0) Spacer(Modifier.height(13.dp))
                        CategoryRow(item)
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "最近账单",
                trailing = {
                    if (state.expenseRecords.isNotEmpty()) {
                        GhostPill(text = "全部", onClick = onSeeAll)
                    }
                }
            )
        }
        item {
            if (state.expenseRecords.isEmpty()) {
                PaperCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DoodleIcon(Doodle.Food, size = 18.dp, color = Ink.Tertiary)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "还没有账单",
                            color = Ink.Tertiary,
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.weight(1f))
                        GhostPill(text = "记一笔", icon = Doodle.Plus, onClick = onAddExpense)
                    }
                }
            } else {
                PaperCard(padding = 6.dp) {
                    state.expenseRecords.take(6).forEachIndexed { index, record ->
                        TxRow(record = record, onClick = { onEditRecord(record.id) })
                        if (index < minOf(5, state.expenseRecords.size - 1)) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = 54.dp, end = 10.dp)
                                    .height(1.dp)
                                    .background(Ink.Line)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        AmountDialog(
            title = "本周期支出预算",
            hint = state.cycle.label + " · 只影响这一个周期",
            currentCents = state.budgetCents,
            onDismiss = { showBudgetDialog = false },
            onConfirm = {
                onSetBudget(it)
                showBudgetDialog = false
            }
        )
    }

    actualEditTarget?.let { item ->
        AmountDialog(
            title = "本月实际「${item.fixed.name}」",
            hint = "浮动项：这个月实际花了多少",
            currentCents = item.actualCents,
            onDismiss = { actualEditTarget = null },
            onConfirm = {
                onEditFixedActual(item.copy(actualCents = it))
                actualEditTarget = null
            }
        )
    }
}

@Composable
private fun ExpensePanel(state: UiState, onEditBudget: () -> Unit) {
    val hasBudget = state.hasBudget
    val over = state.overBudget

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditBudget),
        padding = 18.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DoodleIcon(Doodle.Calendar, size = 13.dp, color = Ink.Tertiary)
            Spacer(Modifier.width(5.dp))
            Text(text = state.cycle.shortLabel, color = Ink.Secondary, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Ink.PaperDeep)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoodleIcon(Doodle.Repeat, size = 11.dp, color = Ink.Secondary)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "还有 ${state.daysLeft} 天",
                    color = Ink.Secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = when {
                !hasBudget -> "本周期已花"
                over -> "超支"
                state.pendingFixedCents > 0 -> "扣掉待扣固定后能花"
                else -> "还能花"
            },
            color = Ink.Tertiary,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(1.dp))
        MoneyText(
            cents = if (!hasBudget) state.expenseCents else state.availableCents,
            fontSize = 38,
            color = if (over) Ink.Alert else Ink.Primary
        )
        if (state.pendingFixedCents > 0 && hasBudget) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = "已预留 ${Money.pretty(state.pendingFixedCents)} 给待扣固定",
                color = Ink.Tertiary,
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        ProgressBar(
            fraction = if (hasBudget) state.progress else 0f,
            height = 7.dp,
            fillColor = if (over) Ink.Alert else Ink.Coral
        )
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (hasBudget) {
                    "已花 ${Money.pretty(state.expenseCents)} / ${Money.pretty(state.budgetCents)}"
                } else {
                    "点一下设置预算"
                },
                color = Ink.Secondary,
                fontSize = 10.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "固定 ${Money.pretty(state.fixedCents)} · 非固定 ${Money.pretty(state.variableCents)}",
                color = Ink.Tertiary,
                fontSize = 9.sp
            )
        }
    }
}

@Composable
private fun MiniStat(
    icon: Doodle,
    label: String,
    cents: Long,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    PaperCard(modifier = modifier, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DoodleIcon(icon, size = 13.dp, color = tint)
            Spacer(Modifier.width(5.dp))
            Text(text = label, color = Ink.Secondary, fontSize = 10.sp)
        }
        Spacer(Modifier.height(9.dp))
        MoneyText(cents = cents, fontSize = 21)
        Spacer(Modifier.height(2.dp))
        Text(text = sub, color = Ink.Tertiary, fontSize = 9.sp)
    }
}

@Composable
private fun FixedBlock(
    items: List<FixedItem>,
    onToggle: (FixedItem) -> Unit,
    onEditActual: (FixedItem) -> Unit,
    onSkip: (FixedItem) -> Unit,
    onManage: () -> Unit,
    onAdd: () -> Unit
) {
    if (items.isEmpty()) {
        PaperCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon = Doodle.Repeat, tint = Ink.Lilac, size = 38.dp, corner = 12.dp)
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "还没有固定支出",
                        color = Ink.Primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "手机费、宽带、会员、水电",
                        color = Ink.Tertiary,
                        fontSize = 10.sp
                    )
                }
                GhostPill(text = "添加", icon = Doodle.Plus, onClick = onAdd, tint = Ink.Primary)
            }
        }
        return
    }

    // 只显示待处理的前 3 条，其余去「管理」页
    val pending = items.filter { !it.paid && !it.skipped }
    val showList = (pending.ifEmpty { items }).take(3)
    val restCount = items.size - showList.size

    PaperCard(padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "本月固定 ${Money.pretty(items.filter { !it.skipped }.sumOf { it.actualCents })}",
                color = Ink.Secondary,
                fontSize = 10.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (pending.isNotEmpty()) "${pending.size} 项待处理" else "都处理好了",
                color = if (pending.isNotEmpty()) Ink.Coral else Ink.Good,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(9.dp))
        showList.forEachIndexed { index, item ->
            FixedRow(
                item = item,
                onToggle = { onToggle(item) },
                onEditActual = { onEditActual(item) },
                onSkip = { onSkip(item.copy(skipped = !item.skipped)) }
            )
            if (index < showList.size - 1) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 36.dp)
                        .height(1.dp)
                        .background(Ink.Line)
                )
            }
        }
        if (restCount > 0) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(Ink.PaperDeep)
                    .clickable(onClick = onManage)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "还有 $restCount 项 · 去管理",
                    color = Ink.Secondary,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun FixedRow(
    item: FixedItem,
    onToggle: () -> Unit,
    onEditActual: () -> Unit,
    onSkip: () -> Unit
) {
    val skipped = item.skipped
    val muted = item.paid || skipped
    val editable = item.fixed.mode == FixedMode.VARIABLE && !skipped

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 勾选框
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(
                    when {
                        item.paid -> Ink.Primary
                        skipped -> Ink.Line
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (item.paid || skipped) Modifier
                    else Modifier.border(1.4.dp, Ink.Line, RoundedCornerShape(7.dp))
                )
                .clickable(enabled = !skipped, onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            when {
                item.paid -> DoodleIcon(Doodle.Check, size = 12.dp, color = Color.White)
                skipped -> DoodleIcon(Doodle.Back, size = 10.dp, color = Ink.Tertiary)
            }
        }
        Spacer(Modifier.width(9.dp))
        DoodleIcon(
            icon = iconForFixed(item.fixed.icon),
            size = 15.dp,
            color = if (muted) Ink.Tertiary else Ink.Lilac
        )
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.fixed.name,
                    color = if (muted) Ink.Tertiary else Ink.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                Spacer(Modifier.width(4.dp))
                ModeTag(item.fixed.mode)
            }
            Text(
                text = buildString {
                    append("${item.chargeDate.monthValue}/${item.chargeDate.dayOfMonth}")
                    when {
                        skipped -> append(" · 本月跳过")
                        item.paid -> append(" · 已记")
                        item.daysUntil > 0 -> append(" · ${item.daysUntil} 天后")
                        item.daysUntil == 0 -> append(" · 今天")
                        else -> append(" · 待确认")
                    }
                    item.spreadHint?.let { append(" · $it") }
                },
                color = Ink.Tertiary,
                fontSize = 9.sp
            )
        }
        Spacer(Modifier.width(6.dp))
        // 金额（浮动项可点改）
        Text(
            text = if (skipped) "—" else Money.pretty(item.actualCents),
            color = when {
                skipped -> Ink.Tertiary
                item.paid -> Ink.Tertiary
                else -> Ink.Primary
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .then(
                    if (editable) {
                        Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(onClick = onEditActual)
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    } else Modifier
                )
        )
        if (editable) {
            Spacer(Modifier.width(1.dp))
            DoodleIcon(Doodle.Edit, size = 9.dp, color = Ink.Tertiary)
        }
        Spacer(Modifier.width(6.dp))
        // 跳过：小图标按钮
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (skipped) Ink.Coral.copy(alpha = 0.14f) else Ink.PaperDeep)
                .clickable(onClick = onSkip),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(
                icon = if (skipped) Doodle.Repeat else Doodle.Back,
                size = 10.dp,
                color = if (skipped) Ink.Coral else Ink.Tertiary
            )
        }
    }
}

@Composable
private fun ModeTag(mode: FixedMode) {
    val (text, tint) = when (mode) {
        FixedMode.FIXED -> "固定" to Ink.Sage
        FixedMode.VARIABLE -> "浮动" to Ink.Butter
        FixedMode.METERED -> "按量" to Ink.Sky
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(text = text, color = tint, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CategoryRow(item: CategorySpend) {
    val tint = Color(item.category.color)
    val icon = iconForCategory(item.category.name, item.category.icon)
    val hasBudget = item.hasBudget

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon = icon, tint = tint, size = 34.dp, corner = 10.dp)
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.category.name,
                        color = Ink.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(text = "${item.count} 笔", color = Ink.Tertiary, fontSize = 8.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = Money.pretty(item.totalCents),
                        color = if (item.overBudget) Ink.Alert else Ink.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                if (hasBudget) {
                    ProgressBar(
                        fraction = item.budgetProgress,
                        height = 4.dp,
                        fillColor = if (item.overBudget) Ink.Alert else tint
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "月预算 ${Money.pretty(item.category.monthlyBudgetCents)}" +
                            if (item.overBudget) " · 超了" else "",
                        color = if (item.overBudget) Ink.Alert else Ink.Tertiary,
                        fontSize = 8.sp
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .weight(item.share.coerceAtLeast(0.02f))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.7f))
                        )
                        Box(
                            modifier = Modifier
                                .weight((1f - item.share).coerceAtLeast(0.02f))
                                .height(4.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${(item.share * 100).toInt()}%",
                            color = Ink.Tertiary,
                            fontSize = 8.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TxRow(record: RecordItem, onClick: () -> Unit) {
    val tint = Color(record.categoryColor)
    val income = record.kind == TxKind.INCOME
    val spread = record.isSpread

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = iconForCategory(record.categoryName, record.categoryIcon),
            tint = tint,
            size = 34.dp,
            corner = 10.dp
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = record.note.ifBlank { record.categoryName },
                    color = Ink.Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                if (spread) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Ink.Sky.copy(alpha = 0.16f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(text = "分摊", color = Ink.Sky, fontSize = 7.sp)
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                text = buildString {
                    append(record.categoryName)
                    append(" · ")
                    append(Money.dayLabel(CycleMath.localDate(record.createdAt), LocalDate.now()))
                    if (record.tag == com.sauce.bubbleledger.data.ExpenseTag.FIXED && !income) {
                        append(" · 固定")
                    }
                },
                color = Ink.Tertiary,
                fontSize = 9.sp
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = (if (income) "+" else "−") + Money.pretty(record.amountCents),
            color = if (income) Ink.Good else Ink.Primary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun AmountDialog(
    title: String,
    hint: String,
    currentCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var text by remember {
        mutableStateOf(if (currentCents > 0) Money.plain(currentCents).replace(",", "") else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(text = title, color = Ink.Primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(text = hint, color = Ink.Tertiary, fontSize = 10.sp, lineHeight = 15.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) text = filtered
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("¥", color = Ink.Tertiary) },
                    placeholder = { Text("0.00", color = Ink.Tertiary, fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Ink.Primary,
                        unfocusedBorderColor = Ink.Line,
                        focusedContainerColor = Ink.PaperDeep,
                        unfocusedContainerColor = Ink.PaperDeep,
                        cursorColor = Ink.Primary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(Money.parseInput(text) ?: 0L) }) {
                Text(text = "保存", color = Ink.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消", color = Ink.Tertiary)
            }
        }
    )
}
