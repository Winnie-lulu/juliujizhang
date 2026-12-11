package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.CycleDetail
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.CraftTopBar
import com.sauce.bubbleledger.ui.components.EmptyBlock
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import java.time.LocalDate

/**
 * 某一个周期的回看页。
 *
 * 结构：一处主数字（这个周期花了多少）→ 固定/非固定占比 → 分类 → 按日分组的明细。
 * 明细按天分组，日期做成小标题，比一张长列表好读。
 */
@Composable
fun CycleDetailScreen(
    vm: LedgerViewModel,
    cycleKey: String,
    onBack: () -> Unit,
    onEditRecord: (Long) -> Unit
) {
    val c = Craft.colors
    var detail by remember(cycleKey) { mutableStateOf<CycleDetail?>(null) }
    var loading by remember(cycleKey) { mutableStateOf(true) }

    LaunchedEffect(cycleKey) {
        detail = vm.loadCycleDetail(cycleKey)
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(c.paper)) {
        CraftTopBar(
            title = "周期详情",
            onBack = onBack,
            subtitle = detail?.summary?.cycle?.label,
            modifier = Modifier.padding(horizontal = Space.sm)
        )

        val data = detail
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (loading) "正在翻账本…" else "这个周期的账本找不到了",
                    color = c.inkFaint,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 44.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                item { Overview(data) }
                item { FixedSplit(data) }

                item {
                    SectionHeading(
                        title = "支出分类",
                        modifier = Modifier.padding(Space.md, Space.md, Space.md, Space.xs)
                    )
                }
                item {
                    Box(modifier = Modifier.padding(horizontal = Space.md)) {
                        if (data.breakdown.isEmpty()) {
                            SheetCard {
                                EmptyBlock(
                                    icon = Doodle.Sparkle,
                                    title = "这个周期没有支出",
                                    subtitle = "空着也是记录"
                                )
                            }
                        } else {
                            SheetCard(alt = true, corner = 22.dp, tight = 6.dp, padding = Space.md) {
                                data.breakdown.forEachIndexed { i, item ->
                                    if (i > 0) Spacer(Modifier.height(13.dp))
                                    BreakdownRow(item)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeading(
                        title = "收入来源",
                        modifier = Modifier.padding(Space.md, Space.md, Space.md, Space.xs)
                    )
                }
                item {
                    Box(modifier = Modifier.padding(horizontal = Space.md)) {
                        if (data.incomeBreakdown.isEmpty()) {
                            SheetCard {
                                EmptyBlock(
                                    icon = Doodle.Wallet,
                                    title = "这个周期没有收入",
                                    subtitle = "下一轮记上就好"
                                )
                            }
                        } else {
                            SheetCard(alt = true, corner = 22.dp, tight = 6.dp, padding = Space.md) {
                                data.incomeBreakdown.forEachIndexed { i, item ->
                                    if (i > 0) Spacer(Modifier.height(13.dp))
                                    BreakdownRow(item)
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeading(
                        title = "账单明细",
                        modifier = Modifier.padding(Space.md, Space.md, Space.md, Space.xs),
                        trailing = {
                            Text(
                                text = "${data.records.size} 笔",
                                color = c.inkFaint,
                                fontSize = 9.sp
                            )
                        }
                    )
                }

                if (data.records.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = Space.md)) {
                            EmptyBlock(
                                icon = Doodle.Receipt,
                                title = "这里还空着",
                                subtitle = "那几天大概没花钱"
                            )
                        }
                    }
                } else {
                    val grouped = data.records
                        .groupBy { CycleMath.localDate(it.createdAt) }
                        .toSortedMap(compareByDescending { it })
                    grouped.forEach { (date, records) ->
                        item(key = "d-$date") {
                            Text(
                                text = Money.dayLabel(date, LocalDate.now()) +
                                    "  ${date.monthValue}/${date.dayOfMonth}",
                                color = c.inkFaint,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(
                                    start = Space.md + 3.dp,
                                    top = 8.dp,
                                    bottom = 6.dp
                                )
                            )
                        }
                        item(key = "c-$date") {
                            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                                Column {
                                    records.forEachIndexed { i, record ->
                                        TxRow(
                                            record = record,
                                            onClick = { onEditRecord(record.id) },
                                            // 这一页收支混排，符号要跟着 kind 走，
                                            // 否则工资会显示成「−¥5,000」
                                            sign = if (record.kind == TxKind.INCOME) "+" else "−",
                                            amountColor = if (record.kind == TxKind.INCOME) {
                                                c.oliveDeep
                                            } else {
                                                c.ink
                                            }
                                        )
                                        if (i < records.size - 1) {
                                            SoftDivider(startIndent = 46.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Overview(data: CycleDetail) {
    val c = Craft.colors
    val s = data.summary
    val overBudget = s.budgetCents > 0 && s.expenseCents > s.budgetCents

    Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
        SheetCard(elevated = true, corner = 26.dp, tight = 8.dp, padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow(if (s.active) "本周期 · 进行中" else "已结束", color = c.inkFaint)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${s.count} 笔",
                    color = c.inkFaint,
                    fontSize = 9.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(text = "这个周期花了", color = c.inkFaint, fontSize = 10.sp)
            MoneyText(
                cents = s.expenseCents,
                fontSize = 34,
                color = if (overBudget) c.danger else c.ink
            )
            Spacer(Modifier.height(10.dp))
            Row {
                Text(
                    text = "收入 ${Money.pretty(s.incomeCents)}",
                    color = c.oliveDeep,
                    fontSize = 10.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (s.netCents >= 0) {
                        "结余 ${Money.pretty(s.netCents)}"
                    } else {
                        "超支 ${Money.pretty(-s.netCents)}"
                    },
                    color = if (s.netCents >= 0) c.ink else c.danger,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (s.budgetCents > 0) {
                Spacer(Modifier.height(12.dp))
                CraftBar(
                    fraction = (s.expenseCents.toFloat() / s.budgetCents).coerceIn(0f, 1f),
                    height = 6.dp,
                    fillColor = if (overBudget) c.danger else c.rust
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        text = "预算 ${Money.pretty(s.budgetCents)}",
                        color = c.inkFaint,
                        fontSize = 9.sp
                    )
                    Spacer(Modifier.weight(1f))
                    val diff = s.budgetCents - s.expenseCents
                    Text(
                        text = if (overBudget) {
                            "超支 ${Money.pretty(-diff)}"
                        } else {
                            "还剩 ${Money.pretty(diff)}"
                        },
                        color = if (overBudget) c.danger else c.success,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** 固定 vs 非固定 的占比条：麦金 vs 赭红。 */
@Composable
private fun FixedSplit(data: CycleDetail) {
    val c = Craft.colors
    val s = data.summary
    val total = s.expenseCents
    if (total <= 0) return
    val fixedRatio = (s.fixedCents.toFloat() / total).coerceIn(0f, 1f)

    Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
        SheetCard(corner = 22.dp, tight = 6.dp, padding = 15.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "固定 / 非固定",
                    color = c.ink,
                    fontFamily = HandFont,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "固定占 ${(fixedRatio * 100).toInt()}%",
                    color = c.inkFaint,
                    fontSize = 8.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(blockShape(5))
            ) {
                if (fixedRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(fixedRatio)
                            .fillMaxSize()
                            .background(c.mustard)
                    )
                }
                if (fixedRatio < 1f) {
                    Box(
                        modifier = Modifier
                            .weight(1f - fixedRatio)
                            .fillMaxSize()
                            .background(c.rust.copy(alpha = 0.75f))
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            Row {
                Legend(c.mustard, "固定 ${Money.pretty(s.fixedCents)}")
                Spacer(Modifier.width(14.dp))
                Legend(c.rust.copy(alpha = 0.75f), "非固定 ${Money.pretty(s.variableCents)}")
            }
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    val c = Craft.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .height(6.dp)
                .width(6.dp)
                .clip(blockShape(2))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(text = text, color = c.inkSoft, fontSize = 8.sp)
    }
}

@Composable
private fun BreakdownRow(item: CategorySpend) {
    val c = Craft.colors
    val tint = Color(item.category.color)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(
            icon = iconForCategory(item.category.name, item.category.icon),
            tint = tint,
            size = 32.dp
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category.name,
                    color = c.ink,
                    fontSize = 11.5f.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(4.dp))
                Text(text = "${item.count} 笔", color = c.inkFaint, fontSize = 8.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = Money.pretty(item.totalCents),
                    color = c.ink,
                    style = MoneyStyle.copy(fontSize = 11.5f.sp)
                )
            }
            Spacer(Modifier.height(4.dp))
            CraftBar(
                fraction = item.share.coerceAtLeast(0.02f),
                height = 4.dp,
                fillColor = tint
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${(item.share * 100).toInt()}%",
            color = c.inkFaint,
            fontSize = 8.sp,
            modifier = Modifier.width(24.dp)
        )
    }
}
