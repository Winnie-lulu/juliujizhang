package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.WheatMark
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape

/**
 * 我的页 —— 「账本背面」。
 *
 * 原来四个工具是 2×2 等宽格子，每格一样重，扫起来像后台面板。
 * 现在改成：
 *  1. 攒钱计划独占一张有分量的卡（有进度、有主数字）；
 *  2. 本周期概览收成一条收支对照，不再四行等重罗列；
 *  3. 工具收成一条**目录式列表**（一行一项、靠分隔线切分），像账本封底的口袋。
 */
@Composable
fun MineScreen(
    state: UiState,
    onOpenSavings: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFixed: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val c = Craft.colors
    val saved = state.savingsSaved
    val target = state.savingsTarget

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
                        text = "我的",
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
                        .background(c.card)
                        .clickable(onClick = onOpenSettings),
                    contentAlignment = Alignment.Center
                ) {
                    DoodleIcon(Doodle.Gear, size = 15.dp, color = c.inkSoft)
                }
            }
        }

        // ---------- 攒钱（焦点） ----------
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(sheetShape(corner = 26, tight = 8))
                        .background(
                            Brush.linearGradient(listOf(c.mustardSoft, c.card))
                        )
                        .padding(16.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Eyebrow("攒钱计划", color = c.rustDeep)
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(pillShape())
                                    .background(c.card)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (state.savings.isEmpty()) "还没有计划"
                                    else "${state.savingsDone}/${state.savings.size} 达成",
                                    color = c.inkSoft,
                                    fontSize = 9.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            MoneyText(cents = saved, fontSize = 32, color = c.ink)
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = if (target > 0) {
                                    "目标 ${Money.pretty(target)}"
                                } else "点这里设个目标",
                                color = c.inkFaint,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        CraftBar(
                            fraction = if (target > 0) {
                                (saved.toFloat() / target).coerceIn(0f, 1f)
                            } else 0f,
                            height = 6.dp,
                            fillColor = c.mustard,
                            trackColor = c.card
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.savings.isEmpty()) {
                                    "先设一个目标，比如换手机、旅行"
                                } else {
                                    "本周期存下 ${Money.pretty(saved)}"
                                },
                                color = c.inkSoft,
                                fontSize = 9.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(pillShape())
                                    .background(c.rust)
                                    .clickable(onClick = onOpenSavings)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (state.savings.isEmpty()) "去设置" else "查看",
                                    color = androidx.compose.ui.graphics.Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------- 本周期 ----------
        item {
            SectionHeading(
                title = "本周期",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                )
            )
        }
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                SheetCard(alt = true, corner = 22.dp, tight = 6.dp, padding = 14.dp) {
                    // 收支对照：一条线 + 三个落点，而不是四行等重的表
                    Row(verticalAlignment = Alignment.Bottom) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "收入", color = c.inkFaint, fontSize = 9.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = Money.pretty(state.incomeCents),
                                color = c.oliveDeep,
                                style = MoneyStyle.copy(fontSize = 17.sp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "支出", color = c.inkFaint, fontSize = 9.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = Money.pretty(state.expenseCents),
                                color = c.ink,
                                style = MoneyStyle.copy(fontSize = 17.sp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (state.netCents >= 0) "结余" else "超支",
                                color = c.inkFaint,
                                fontSize = 9.sp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = Money.pretty(kotlin.math.abs(state.netCents)),
                                color = if (state.netCents >= 0) c.ink else c.danger,
                                style = MoneyStyle.copy(fontSize = 17.sp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SoftDivider()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "其中固定 ${Money.pretty(state.fixedCents)} · " +
                            "非固定 ${Money.pretty(state.variableCents)}" +
                            if (state.hasBudget) {
                                " · 预算 ${Money.pretty(state.budgetCents)}"
                            } else "",
                        color = c.inkFaint,
                        fontSize = 9.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // ---------- 工具目录 ----------
        item {
            SectionHeading(
                title = "管理",
                modifier = Modifier.padding(
                    start = Space.md, end = Space.md,
                    top = Space.md, bottom = Space.xs
                )
            )
        }
        item {
            Box(modifier = Modifier.padding(horizontal = Space.md)) {
                SheetCard(corner = 22.dp, tight = 6.dp, padding = 6.dp) {
                    ToolRow(
                        icon = Doodle.Repeat,
                        title = "固定支出",
                        sub = if (state.fixedItems.isEmpty()) "手机费、宽带、会员、水电"
                        else "${state.fixedItems.size} 项 · 本月 ${Money.pretty(state.fixedBudgetCents)}",
                        onClick = onOpenFixed
                    )
                    SoftDivider(startIndent = 46.dp)
                    ToolRow(
                        icon = Doodle.Palette,
                        title = "分类管理",
                        sub = "支出 ${state.expenseCategories.size} 个 · 收入 ${state.incomeCategories.size} 个",
                        onClick = onOpenCategories
                    )
                    SoftDivider(startIndent = 46.dp)
                    ToolRow(
                        icon = Doodle.Target,
                        title = "记账设置",
                        sub = "外观 · 周期 · 预算",
                        onClick = onOpenSettings
                    )
                    SoftDivider(startIndent = 46.dp)
                    ToolRow(
                        icon = Doodle.Sparkle,
                        title = "关于麦穗记账",
                        sub = "版本 7.7 · 数据只在本机",
                        onClick = onOpenAbout
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(Space.lg))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheatMark(size = 13.dp, color = c.mustard)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "麦穗记账 · 7.7",
                    color = c.inkFaint,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun ToolRow(
    icon: Doodle,
    title: String,
    sub: String,
    onClick: () -> Unit
) {
    val c = Craft.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon = icon, tint = c.rustDeep, background = c.mustardSoft, size = 32.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 12.5f.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = sub,
                color = c.inkFaint,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
        DoodleIcon(
            Doodle.Back,
            size = 11.dp,
            color = c.inkFaint,
            modifier = Modifier.rotate(180f)
        )
    }
}
