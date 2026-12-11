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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.CategorySpend
import com.sauce.bubbleledger.data.Money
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
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape
import com.sauce.bubbleledger.ui.theme.sheetShapeAlt

/**
 * 收入页 —— 「收成账」。
 *
 * 和支出页刻意做区分：支出页是「一块暖光带 + 溢出卡片」，
 * 收入页改成**账页写法**——
 *  1. 大数字压在一条麦金高亮条上（像账本里用荧光笔划出的那一行）；
 *  2. 支出 / 结余折成「收支对照」一行，用一条比例线说话；
 *  3. 来源用细条比例，不占地；
 *  4. 明细是紧凑列表，和支出页同一套行组件。
 */
@Composable
fun IncomeScreen(
    state: UiState,
    onAddIncome: () -> Unit,
    onEditRecord: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCategories: () -> Unit,
    onSeeAll: () -> Unit
) {
    val c = Craft.colors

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
                WheatMark(size = 26.dp, color = c.rustDeep)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = state.cycle.shortLabel,
                        color = c.inkFaint,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    )
                    Text(
                        text = "收入",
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
        }

        // ---------- 收成主卡（本页焦点） ----------
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                SheetCard(elevated = true, corner = 26.dp, tight = 8.dp, padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Eyebrow("本周期收入", color = c.inkFaint)
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(pillShape())
                                .background(c.oliveSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${state.incomeRecords.size} 笔",
                                color = c.oliveDeep,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    // 高亮条：像账本上划出来的一行
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(sheetShapeAlt(corner = 14, tight = 4))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        c.mustardSoft.copy(alpha = 0.95f),
                                        c.mustardSoft.copy(alpha = 0.35f)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        MoneyText(
                            cents = state.incomeCents,
                            fontSize = 38,
                            color = c.oliveDeep
                        )
                    }

                    if (state.incomeCents <= 0L) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "还没有记收入，先记一笔工资或副业进账。",
                            color = c.inkFaint,
                            fontSize = 9.sp,
                            lineHeight = 14.sp
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // 收支对照：一条比例线 + 两端标注
                    val ratio = if (state.incomeCents > 0) {
                        (state.expenseCents.toFloat() / state.incomeCents).coerceIn(0f, 1f)
                    } else 0f
                    Row {
                        Text(
                            text = "支出 ${Money.pretty(state.expenseCents)}",
                            color = c.inkSoft,
                            fontSize = 10.sp
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (state.incomeCents > 0) {
                                "占收入 ${(ratio * 100).toInt()}%"
                            } else "—",
                            color = c.inkFaint,
                            fontSize = 9.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    CraftBar(
                        fraction = ratio,
                        height = 6.dp,
                        fillColor = if (state.netCents >= 0) c.olive else c.danger,
                        trackColor = c.lineSoft
                    )
                    Spacer(Modifier.height(12.dp))
                    SoftDivider()
                    Spacer(Modifier.height(10.dp))

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (state.netCents >= 0) "结余" else "超支",
                            color = c.inkFaint,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = Money.pretty(kotlin.math.abs(state.netCents)),
                            color = if (state.netCents >= 0) c.ink else c.danger,
                            style = MoneyStyle.copy(fontSize = 22.sp)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "还有 ${state.daysLeft} 天",
                            color = c.inkFaint,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }
        }

        // ---------- 收入来源 ----------
        item {
            SectionHeading(
                title = "收入来源",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                ),
                trailing = { GhostPill("分类", { onOpenCategories() }, icon = Doodle.Palette) }
            )
        }
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                if (state.incomeBreakdown.isEmpty()) {
                    SheetCard(alt = true) {
                        EmptyBlock(
                            icon = Doodle.Wallet,
                            title = "还没有收入",
                            subtitle = "工资、奖金、副业进账，都算收成",
                            action = {
                                GhostPill(
                                    "记一笔",
                                    onAddIncome,
                                    icon = Doodle.Plus,
                                    tint = c.oliveDeep
                                )
                            }
                        )
                    }
                } else {
                    SheetCard(alt = true, padding = Space.md) {
                        state.incomeBreakdown.take(6).forEachIndexed { i, item ->
                            if (i > 0) Spacer(Modifier.height(13.dp))
                            SourceRow(item)
                        }
                    }
                }
            }
        }

        // ---------- 最近收入 ----------
        item {
            SectionHeading(
                title = "最近进账",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                ),
                trailing = {
                    if (state.incomeRecords.isNotEmpty()) {
                        GhostPill("全部", onSeeAll)
                    }
                }
            )
        }
        if (state.incomeRecords.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md)) {
                    EmptyBlock(
                        icon = Doodle.Sparkle,
                        title = "还没有进账记录",
                        subtitle = "记下第一笔，这一栏就活了",
                        action = {
                            GhostPill("记一笔", onAddIncome, icon = Doodle.Plus, tint = c.ink)
                        }
                    )
                }
            }
        } else {
            items(state.incomeRecords.take(8).size) { index ->
                val record = state.incomeRecords[index]
                Column(Modifier.padding(horizontal = Space.md)) {
                    TxRow(
                        record = record,
                        onClick = { onEditRecord(record.id) },
                        sign = "+",
                        amountColor = c.oliveDeep
                    )
                    if (index < minOf(7, state.incomeRecords.size - 1)) {
                        SoftDivider(startIndent = 46.dp)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(Space.lg))
            Text(
                text = "收成有早有晚，记下来就不会漏",
                modifier = Modifier.fillMaxWidth(),
                color = c.inkFaint,
                fontFamily = HandFont,
                fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

/** 一个收入来源：图标 + 名称 + 细比例条 + 金额。 */
@Composable
private fun SourceRow(item: CategorySpend) {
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
                Text(text = "${item.count} 笔", color = c.inkFaint, fontSize = 8.sp)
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
    }
}
