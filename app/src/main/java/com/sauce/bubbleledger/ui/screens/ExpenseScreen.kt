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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.RecordItem
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.EmptyBlock
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.WheatMark
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.icons.iconForFixed
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape
import com.sauce.bubbleledger.ui.theme.sheetShapeAlt
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 支出页 —— 手作感布局。
 *
 * 层次设计（反「等宽卡片堆叠」）：
 *  1. 顶部是**一块延伸到状态栏下方的暖色背景带**，主数字从带子里溢出来，
 *     压在下方卡片之上（offset + zIndex），形成层次。
 *  2. 主数字是全页唯一的大字号元素，其余全部退让。
 *  3. 固定支出与分类花销用**不同形状**的卡片（正/反纸片）交替，避免单调。
 *  4. 底部最近账单用**紧凑列表**而不是卡片，形成疏密节奏。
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
    val c = Craft.colors
    var showBudget by remember { mutableStateOf(false) }
    var actualTarget by remember { mutableStateOf<FixedItem?>(null) }

    val today = LocalDate.now()
    val elapsedDays = (ChronoUnit.DAYS.between(state.cycle.start, today).toInt() + 1)
        .coerceAtLeast(1)
    val avg = state.expenseCents / elapsedDays

    Box(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 144.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // ---- 第 1 屏：背景带 + 主数字（重叠） ----
            item { HeroBlock(state, onOpenSettings = onOpenSettings, onEditBudget = { showBudget = true }) }

            // ---- 三个小指标：合成一条数据带（不再三张等宽卡） ----
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.md)
                        // 之前用 offset(-10dp) 让数据带压在主卡下面，
                        // 卡片加了硬投影之后看起来像两块面板叠在一起。
                        // 改成正常间距，谁也不压谁。
                        .padding(top = Space.xs)
                        .clip(blockShape(16))
                        .background(c.card)
                        .border(1.dp, c.line.copy(alpha = 0.9f), blockShape(16))
                        .padding(vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniStat(
                        label = "今日",
                        cents = state.todayExpenseCents,
                        sub = "${state.expenseRecords.count { CycleMath.localDate(it.createdAt) == today }} 笔",
                        tint = c.slate,
                        modifier = Modifier.weight(1f)
                    )
                    StatDivider()
                    MiniStat(
                        label = "日均",
                        cents = avg,
                        sub = "共 ${state.expenseRecords.size} 笔",
                        tint = c.olive,
                        modifier = Modifier.weight(1f)
                    )
                    StatDivider()
                    MiniStat(
                        label = "待扣",
                        cents = state.pendingFixedCents,
                        sub = "${state.pendingFixed.size} 项",
                        tint = c.mustard,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- 固定支出 ----
            item {
                SectionHeading(
                    title = "每月固定",
                    modifier = Modifier.padding(start = Space.md, end = Space.md, top = Space.xs),
                    trailing = { GhostPill("管理", { onOpenFixed() }, icon = Doodle.Repeat) }
                )
            }
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
                    FixedSection(
                        items = state.fixedItems,
                        onToggle = onToggleFixed,
                        onEditActual = { actualTarget = it },
                        onSkip = onSkipFixed,
                        onAdd = onAddFixed,
                        onManage = onOpenFixed
                    )
                }
            }

            // ---- 分类花销 ----
            item {
                SectionHeading(
                    title = "花在哪儿",
                    modifier = Modifier.padding(start = Space.md, end = Space.md, top = Space.md),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // 把周期写在标题旁：这组数只算最近一个账期，不是全部历史
                            Text(
                                text = state.cycle.shortLabel,
                                color = c.inkFaint,
                                fontSize = 9.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            GhostPill("分类", { onOpenCategories() }, icon = Doodle.Palette)
                        }
                    }
                )
            }
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
                    if (state.breakdown.isEmpty()) {
                        SheetCard(alt = true) {
                            EmptyBlock(
                                icon = Doodle.Sparkle,
                                title = "这个周期还没有支出",
                                subtitle = "记下第一笔，就知道钱去哪儿了"
                            )
                        }
                    } else {
                        SheetCard(alt = true, padding = Space.md) {
                            state.breakdown.take(6).forEachIndexed { i, item ->
                                if (i > 0) Spacer(Modifier.height(13.dp))
                                CategoryRow(item)
                            }
                        }
                    }
                }
            }

            // ---- 最近账单：紧凑列表，无卡片 ----
            item {
                SectionHeading(
                    title = "最近",
                    modifier = Modifier.padding(start = Space.md, end = Space.md, top = Space.md),
                    trailing = {
                        if (state.expenseRecords.isNotEmpty()) {
                            // 带上条数：一眼能看出「今天记的几笔在不在」
                            GhostPill("全部 ${state.expenseRecords.size}", onSeeAll)
                        }
                    }
                )
            }
            if (state.expenseRecords.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = Space.md)) {
                        EmptyBlock(
                            icon = Doodle.Food,
                            title = "还没有账单",
                            subtitle = "一杯奶茶也值得被记住",
                            action = {
                                GhostPill("记一笔", onAddExpense, icon = Doodle.Plus, tint = c.ink)
                            }
                        )
                    }
                }
            } else {
                items(state.expenseRecords.take(12).size) { index ->
                    val record = state.expenseRecords[index]
                    Column(Modifier.padding(horizontal = Space.md)) {
                        CompactRow(record = record, onClick = { onEditRecord(record.id) })
                        if (index < minOf(11, state.expenseRecords.size - 1)) {
                            SoftDivider(startIndent = 46.dp)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(Space.lg))
                Text(
                    text = "记下的每一笔，都是认真生活的证据",
                    modifier = Modifier.fillMaxWidth(),
                    color = c.inkFaint,
                    fontFamily = HandFont,
                    fontSize = 11.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }

    if (showBudget) {
        AmountDialog(
            title = "本周期预算",
            hint = state.cycle.label + " · 只影响这一个周期",
            currentCents = state.budgetCents,
            onDismiss = { showBudget = false },
            onConfirm = {
                onSetBudget(it)
                showBudget = false
            }
        )
    }

    actualTarget?.let { item ->
        AmountDialog(
            title = "本月实际「${item.fixed.name}」",
            hint = "浮动项：这个月实际花了多少",
            currentCents = item.actualCents,
            onDismiss = { actualTarget = null },
            onConfirm = {
                onEditFixedActual(item.copy(actualCents = it))
                actualTarget = null
            }
        )
    }
}

/**
 * Hero 区：背景带从顶部铺开，主数字卡片压在带子下沿（溢出一半）。
 */
@Composable
private fun HeroBlock(
    state: UiState,
    onOpenSettings: () -> Unit,
    onEditBudget: () -> Unit
) {
    val c = Craft.colors
    val over = state.overBudget
    val hasBudget = state.hasBudget
    // 已花没超预算，但把待扣的固定支出算进去就变负了 —— 一样是「不够花」，
    // 得跟超预算一样用红色，不能悄悄显示个负数还标成「能花」。
    val shortfall = hasBudget && state.availableCents < 0

    Box(modifier = Modifier.fillMaxWidth()) {
        // 背景带：绝对定位，不参与 Box 尺寸计算
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to c.mustardSoft.copy(alpha = 0.55f),
                        0.35f to c.paper.copy(alpha = 0.30f),
                        1f to c.paper
                    )
                )
        )

        Column(modifier = Modifier.padding(horizontal = Space.md)) {
            // 顶栏
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Space.xs, bottom = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheatMark(size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = Money.fullDayLabel(LocalDate.now()).take(9),
                        color = c.inkFaint,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "支出",
                        color = c.ink,
                        fontFamily = HandFont,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.6).sp
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.dp, c.line, CircleShape)
                        .background(c.card)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    DoodleIcon(Doodle.Gear, size = 15.dp, color = c.inkSoft)
                }
            }

            // 主数字卡片：纸片形、带阴影、略微歪
            SheetCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEditBudget),
                elevated = true,
                corner = 26.dp,
                tight = 8.dp,
                padding = 18.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow(
                        text = state.cycle.shortLabel,
                        color = c.inkFaint
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(pillShape())
                            .background(c.lineSoft)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "还有 ${state.daysLeft} 天",
                            color = c.inkSoft,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = when {
                        !hasBudget -> "本周期已花"
                        over -> "超出预算"
                        shortfall -> "扣掉待扣后还差"
                        state.pendingFixedCents > 0 -> "扣掉待扣后能花"
                        else -> "还能花"
                    },
                    color = c.inkFaint,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(2.dp))
                MoneyText(
                    cents = if (!hasBudget) state.expenseCents else state.availableCents,
                    fontSize = 42,
                    color = if (over || shortfall) c.danger else c.ink
                )

                if (state.pendingFixedCents > 0 && hasBudget) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "已预留 ${Money.pretty(state.pendingFixedCents)}",
                        color = c.inkFaint,
                        fontSize = 9.sp
                    )
                }

                Spacer(Modifier.height(16.dp))
                CraftBar(
                    fraction = if (hasBudget) state.progress else 0f,
                    height = 6.dp,
                    fillColor = if (over) c.danger else c.rust,
                    danger = over
                )
                Spacer(Modifier.height(9.dp))
                Row {
                    Text(
                        text = if (hasBudget) {
                            "已花 ${Money.pretty(state.expenseCents)} / ${Money.pretty(state.budgetCents)}"
                        } else {
                            "点一下设置预算"
                        },
                        color = c.inkSoft,
                        fontSize = 9.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${(state.progress * 100).toInt()}%",
                        color = c.inkFaint,
                        fontFamily = HandFont,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    cents: Long,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val c = Craft.colors
    Column(
        modifier = modifier.padding(horizontal = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 12.dp, height = 2.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Spacer(Modifier.width(5.dp))
            Text(text = label, color = c.inkFaint, fontSize = 9.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = Money.pretty(cents),
            color = c.ink,
            style = MoneyStyle.copy(fontSize = 17.sp),
            maxLines = 1
        )
        Spacer(Modifier.height(1.dp))
        Text(text = sub, color = c.inkFaint, fontSize = 8.sp)
    }
}

/** 数据带里的细分隔线。 */
@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(30.dp)
            .background(Craft.colors.lineSoft)
    )
}

@Composable
private fun FixedSection(
    items: List<FixedItem>,
    onToggle: (FixedItem) -> Unit,
    onEditActual: (FixedItem) -> Unit,
    onSkip: (FixedItem) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit
) {
    val c = Craft.colors

    if (items.isEmpty()) {
        SheetCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon = Doodle.Repeat, tint = c.mustard, size = 40.dp)
                Spacer(Modifier.width(Space.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "还没有固定支出",
                        color = c.ink,
                        fontFamily = HandFont,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "手机费、宽带、会员、水电",
                        color = c.inkFaint,
                        fontSize = 10.sp
                    )
                }
                GhostPill("添加", onAdd, icon = Doodle.Plus, tint = c.ink)
            }
        }
        return
    }

    val pending = items.filter { !it.paid && !it.skipped }
    val show = (pending.ifEmpty { items }).take(3)
    val rest = items.size - show.size

    SheetCard(padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Money.pretty(items.filter { !it.skipped }.sumOf { it.actualCents }),
                color = c.ink,
                style = MoneyStyle.copy(fontSize = 15.sp)
            )
            Spacer(Modifier.width(6.dp))
            Text(text = "本月固定", color = c.inkFaint, fontSize = 9.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (pending.isNotEmpty()) "${pending.size} 项待处理" else "都处理好了",
                color = if (pending.isNotEmpty()) c.rust else c.success,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(10.dp))
        show.forEachIndexed { i, item ->
            FixedRow(
                item = item,
                onToggle = { onToggle(item) },
                onEditActual = { onEditActual(item) },
                onSkip = { onSkip(item.copy(skipped = !item.skipped)) }
            )
            if (i < show.size - 1) SoftDivider(startIndent = 40.dp)
        }
        if (rest > 0) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(pillShape())
                    .background(c.lineSoft)
                    .clickable(onClick = onManage)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "还有 $rest 项", color = c.inkSoft, fontSize = 9.sp)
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
    val c = Craft.colors
    val skipped = item.skipped
    val muted = item.paid || skipped
    val editable = item.fixed.mode == FixedMode.VARIABLE && !skipped
    // 按量缴费只能通过「登记缴费」处理，不能直接勾：
    // 勾出来的账没有金额（¥0），还会绕过本期分摊
    val metered = item.fixed.mode == FixedMode.METERED

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 勾选框：手绘感的圆角方块
        Box(
            modifier = Modifier
                .size(21.dp)
                .clip(blockShape(7))
                .background(
                    when {
                        item.paid -> c.olive
                        skipped -> c.line
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (item.paid || skipped) Modifier
                    else Modifier.border(1.3.dp, c.line, blockShape(7))
                )
                .clickable(enabled = !skipped && !metered, onClick = onToggle),
            contentAlignment = Alignment.Center
        ) {
            when {
                item.paid -> DoodleIcon(Doodle.Check, size = 11.dp, color = c.paper)
                skipped -> DoodleIcon(Doodle.Close, size = 9.dp, color = c.inkFaint)
                metered -> DoodleIcon(Doodle.Bolt, size = 10.dp, color = c.inkFaint)
            }
        }
        Spacer(Modifier.width(9.dp))
        DoodleIcon(
            icon = iconForFixed(item.fixed.icon),
            size = 14.dp,
            color = if (muted) c.inkFaint else c.mustard
        )
        Spacer(Modifier.width(7.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fixed.name,
                color = if (muted) c.inkFaint else c.ink,
                fontSize = 12.5f.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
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
                },
                color = c.inkFaint,
                fontSize = 9.sp
            )
        }
        Text(
            text = if (skipped) "—" else Money.pretty(item.actualCents),
            color = when {
                skipped -> c.inkFaint
                item.paid -> c.inkFaint
                else -> c.ink
            },
            style = MoneyStyle.copy(fontSize = 13.sp),
            modifier = Modifier
                .then(
                    if (editable) {
                        Modifier
                            .clip(blockShape(6))
                            .clickable(onClick = onEditActual)
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    } else Modifier
                )
        )
        Spacer(Modifier.width(6.dp))
        // 跳过：清晰的小药丸，不用糊掉的小圆图标
        Box(
            modifier = Modifier
                .clip(pillShape())
                .background(if (skipped) c.rustSoft else Color.Transparent)
                .then(
                    if (skipped) Modifier
                    else Modifier.border(1.dp, c.lineSoft, pillShape())
                )
                .clickable(onClick = onSkip)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (skipped) "恢复" else "跳过",
                color = if (skipped) c.rust else c.inkFaint,
                fontSize = 8.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CategoryRow(item: CategorySpend) {
    val c = Craft.colors
    val tint = Color(item.category.color)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(
            icon = iconForCategory(item.category.name, item.category.icon),
            tint = tint,
            size = 34.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category.name,
                    color = c.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(5.dp))
                Text(text = "${item.count}", color = c.inkFaint, fontSize = 8.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = Money.pretty(item.totalCents),
                    color = if (item.overBudget) c.danger else c.ink,
                    style = MoneyStyle.copy(fontSize = 12.sp)
                )
            }
            Spacer(Modifier.height(5.dp))
            CraftBar(
                fraction = if (item.hasBudget) item.budgetProgress else item.share.coerceAtLeast(0.02f),
                height = 4.dp,
                fillColor = if (item.overBudget) c.danger else tint
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (item.hasBudget) "月预算 ${Money.pretty(item.category.monthlyBudgetCents)}"
            else "${(item.share * 100).toInt()}%",
            color = c.inkFaint,
            fontSize = 8.sp
        )
    }
}

/** 紧凑行：列表用，无卡片背景，靠分隔线。 */
@Composable
internal fun CompactRow(
    record: RecordItem,
    onClick: () -> Unit,
    sign: String = "−",
    amountColor: Color? = null
) {
    val c = Craft.colors
    val tint = Color(record.categoryColor)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DoodleIcon(
            icon = iconForCategory(record.categoryName, record.categoryIcon),
            size = 17.dp,
            color = tint
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            val hasNote = record.note.isNotBlank()
            val day = Money.dayLabel(CycleMath.localDate(record.createdAt), LocalDate.now())
            Text(
                text = if (hasNote) record.note else record.categoryName,
                color = c.ink,
                fontSize = 12.5f.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                // 没备注时标题已经是分类名了，副标题再写一遍「食 · 食 · 今天」很蠢
                text = if (hasNote) "${record.categoryName} · $day" else day,
                color = c.inkFaint,
                fontSize = 9.sp
            )
        }
        Text(
            text = sign + Money.pretty(record.amountCents),
            color = amountColor ?: c.ink,
            style = MoneyStyle.copy(fontSize = 13.sp)
        )
    }
}

/** 金额输入弹窗（供本页与固定支出复用）。 */
@Composable
fun AmountDialog(
    title: String,
    hint: String,
    currentCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val c = Craft.colors
    var text by remember {
        mutableStateOf(if (currentCents > 0) Money.plain(currentCents).replace(",", "") else "")
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = sheetShape(),
        title = {
            Text(
                text = title,
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column {
                Text(text = hint, color = c.inkFaint, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) text = filtered
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("¥", color = c.inkFaint, fontFamily = HandFont) },
                    placeholder = { Text("0.00", color = c.inkFaint, fontSize = 12.sp) },
                    shape = blockShape(12),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.ink,
                        unfocusedBorderColor = c.line,
                        focusedContainerColor = c.paperDeep,
                        unfocusedContainerColor = c.paperDeep,
                        cursorColor = c.rust
                    )
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onConfirm(Money.parseInput(text) ?: 0L) }
            ) {
                Text(text = "保存", color = c.rust, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text(text = "取消", color = c.inkFaint)
            }
        }
    )
}

/** 供其它页面复用的行组件。 */
@Composable
fun TxRow(
    record: RecordItem,
    onClick: () -> Unit,
    sign: String = "−",
    amountColor: Color? = null
) = CompactRow(record, onClick, sign, amountColor)