package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CycleSummary
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.EmptyBlock
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShapeAlt

/**
 * 历史页 —— 「一垄一垄看」。
 *
 * 原先每个周期一张等高卡片，扫不出趋势。改成：
 *  1. 焦点是一张**走势卡**：累计支出做大字，下面一排周期柱，出来的形状本身就是信息；
 *  2. 柱子里当前周期用麦金实心，其余是浅线，一眼能找到「现在站在哪儿」；
 *  3. 明细退成**行**（周期 / 结余 / 进度），只靠分隔线切分，不再套卡片。
 */
@Composable
fun HistoryScreen(
    state: UiState,
    onOpenCycle: (String) -> Unit
) {
    val c = Craft.colors
    val count = state.history.size
    val incomeSum = state.history.sumOf { it.incomeCents }
    val expenseSum = state.history.sumOf { it.expenseCents }
    val net = incomeSum - expenseSum
    // 柱状图最多显示 8 个周期，从旧到新（左 → 右）
    val chart = state.history.reversed().take(8)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 144.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ---------- 页头 ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Space.md, end = Space.md, top = Space.xs, bottom = Space.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "$count 个周期",
                        color = c.inkFaint,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "历史",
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
                        .clip(pillShape())
                        .background(c.mustardSoft)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (net >= 0) "结余 ${Money.pretty(net)}"
                        else "超支 ${Money.pretty(-net)}",
                        color = if (net >= 0) c.oliveDeep else c.danger,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ---------- 走势卡（焦点） ----------
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                SheetCard(elevated = true, corner = 26.dp, tight = 8.dp, padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Eyebrow("累计支出", color = c.inkFaint)
                        Spacer(Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(c.mustard)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(text = "本期", color = c.inkFaint, fontSize = 8.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    MoneyText(cents = expenseSum, fontSize = 36, color = c.ink)

                    Spacer(Modifier.height(10.dp))
                    Row {
                        Text(
                            text = "收入 ${Money.pretty(incomeSum)}",
                            color = c.oliveDeep,
                            fontSize = 10.sp
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = "平均每期花 ${Money.pretty(if (count > 0) expenseSum / count else 0L)}",
                            color = c.inkFaint,
                            fontSize = 9.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    SoftDivider()
                    Spacer(Modifier.height(12.dp))

                    if (chart.isEmpty()) {
                        Text(
                            text = "还没有可对比的周期",
                            color = c.inkFaint,
                            fontSize = 10.sp
                        )
                    } else if (chart.size < 3) {
                        // 只有一两个周期时，柱状图会变成一根柱子 + 一个色块，
                        // 换成两行横向对比，信息密度更对得上
                        PairCompare(chart)
                    } else {
                        SpendChart(items = chart)
                    }
                }
            }
        }

        // ---------- 全周期分类（放在「每个周期」前面） ----------
        item {
            SectionHeading(
                title = "全周期",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                ),
                trailing = {
                    if (state.allTimeBreakdown.isNotEmpty()) {
                        Text(
                            text = "共 ${state.allTimeBreakdown.sumOf { it.count }} 笔",
                            color = c.inkFaint,
                            fontSize = 9.sp
                        )
                    }
                }
            )
        }
        if (state.allTimeBreakdown.isNotEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
                    SheetCard(alt = true, padding = Space.md) {
                        state.allTimeBreakdown.take(8).forEachIndexed { i, item ->
                            if (i > 0) Spacer(Modifier.height(13.dp))
                            AllTimeCategoryRow(item)
                        }
                    }
                }
            }
        }

        // ---------- 每个周期 ----------
        item {
            SectionHeading(
                title = "每个周期",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                )
            )
        }

        if (state.history.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md)) {
                    EmptyBlock(
                        icon = Doodle.Calendar,
                        title = "还没有历史",
                        subtitle = "过完一个周期，这里就会长出第一格"
                    )
                }
            }
        } else {
            items(state.history.size) { index ->
                val summary = state.history[index]
                Column(Modifier.padding(horizontal = Space.md)) {
                    CycleRow(summary = summary, onClick = { onOpenCycle(summary.cycle.key) })
                    if (index < state.history.size - 1) {
                        SoftDivider(startIndent = 0.dp)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(Space.lg))
            Text(
                text = "周期叠起来，才看得出一年过得怎样",
                modifier = Modifier.fillMaxWidth(),
                color = c.inkFaint,
                fontFamily = HandFont,
                fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

/**
 * 周期少（1–2 个）时的横向对比：一条线一个周期，新的在上。
 */
@Composable
private fun PairCompare(items: List<CycleSummary>) {
    val c = Craft.colors
    val max = items.maxOfOrNull { it.expenseCents }?.coerceAtLeast(1L) ?: 1L

    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        items.reversed().forEach { s ->
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${s.cycle.start.monthValue}/${s.cycle.start.dayOfMonth} 起" +
                            if (s.active) " · 本期" else "",
                        color = if (s.active) c.rustDeep else c.inkFaint,
                        fontSize = 9.sp,
                        fontWeight = if (s.active) FontWeight.Bold else FontWeight.Normal
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = Money.pretty(s.expenseCents),
                        color = c.ink,
                        style = MoneyStyle.copy(fontSize = 11.sp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(blockShape(3))
                        .background(c.lineSoft)
                ) {
                    val f = (s.expenseCents.toFloat() / max).coerceIn(0f, 1f)
                    if (f > 0.004f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(f)
                                .fillMaxHeight()
                                .clip(blockShape(3))
                                .background(if (s.active) c.mustard else c.inkFaint.copy(alpha = 0.5f))
                        )
                    }
                }
            }
        }
    }
}

/**
 * 一排周期柱：高度按支出占最高值的比例，当前周期用麦金实心。
 * 柱底标周期短名。
 */
@Composable
private fun SpendChart(items: List<CycleSummary>) {
    val c = Craft.colors
    val max = items.maxOfOrNull { it.expenseCents }?.coerceAtLeast(1L) ?: 1L
    // 柱子定宽：周期少的时候不会被拉成一整块色块，多的时候也排得下
    val barWidth = if (items.size <= 3) 34.dp else 24.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally)
    ) {
        items.forEach { s ->
            val f = (s.expenseCents.toFloat() / max).coerceIn(0.04f, 1f)
            Column(
                modifier = Modifier.width(barWidth),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 柱子区：占满剩余高度，柱子从底部往上长
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(f)
                            .clip(blockShape(5))
                            .background(if (s.active) c.mustard else c.lineSoft)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "${s.cycle.start.monthValue}/${s.cycle.start.dayOfMonth}",
                    color = if (s.active) c.rustDeep else c.inkFaint,
                    fontSize = 7.sp,
                    fontWeight = if (s.active) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

/** 全周期分类一行：图标 / 名称 / 笔数 / 金额 / 占比条。不显示月预算（那是按周期的）。 */
@Composable
private fun AllTimeCategoryRow(item: CategorySpend) {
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
                    color = c.ink,
                    style = MoneyStyle.copy(fontSize = 12.sp)
                )
            }
            Spacer(Modifier.height(5.dp))
            CraftBar(
                fraction = item.share.coerceAtLeast(0.02f),
                height = 4.dp,
                fillColor = tint
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "${(item.share * 100).toInt()}%",
            color = c.inkFaint,
            fontSize = 8.sp
        )
    }
}

/** 一个周期：一行讲完（周期名 / 笔数 / 支出 / 结余 / 预算进度）。 */
@Composable
private fun CycleRow(summary: CycleSummary, onClick: () -> Unit) {
    val c = Craft.colors
    val hasBudget = summary.budgetCents > 0
    val progress = if (hasBudget) {
        (summary.expenseCents.toFloat() / summary.budgetCents).coerceIn(0f, 1f)
    } else 0f
    val over = hasBudget && summary.expenseCents > summary.budgetCents
    val net = summary.incomeCents - summary.expenseCents

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = summary.cycle.label,
                color = c.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            if (summary.active) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(pillShape())
                        .background(c.mustard)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "本期",
                        color = c.ink,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = Money.pretty(summary.expenseCents),
                color = if (over) c.danger else c.ink,
                style = MoneyStyle.copy(fontSize = 14.sp)
            )
        }

        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${summary.count} 笔 · 收入 ${Money.pretty(summary.incomeCents)}",
                color = c.inkFaint,
                fontSize = 9.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (net >= 0) "结余 ${Money.pretty(net)}" else "超支 ${Money.pretty(-net)}",
                color = if (net >= 0) c.oliveDeep else c.danger,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (hasBudget) {
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    CraftBar(
                        fraction = progress,
                        height = 4.dp,
                        fillColor = if (over) c.danger else c.rust
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    color = c.inkFaint,
                    fontSize = 8.sp
                )
            }
        }

        Spacer(Modifier.height(1.dp))
    }
}
