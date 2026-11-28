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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sauce.bubbleledger.data.Money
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
import com.sauce.bubbleledger.ui.icons.FlowMark
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate

/**
 * 开源页：本周期收入 + 收入分类（工资 / 收入探索）+ 结余。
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
                        text = state.cycle.shortLabel,
                        color = Ink.Tertiary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FlowMark(size = 26.dp, color = Ink.Water, accent = Ink.WaterDeep)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "开源",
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

        // 收入主卡
        item {
            PaperCard(color = Ink.SageSoft, showBorder = false, padding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "本周期收入", color = Ink.Secondary, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${state.incomeRecords.size} 笔",
                        color = Ink.Secondary,
                        fontSize = 9.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                MoneyText(cents = state.incomeCents, fontSize = 36, color = Ink.Green2)
                Spacer(Modifier.height(14.dp))
                // 收支对比
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "支出 ${Money.pretty(state.expenseCents)}",
                        color = Ink.Secondary,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (state.netCents >= 0) {
                            "结余 ${Money.pretty(state.netCents)}"
                        } else {
                            "超支 ${Money.pretty(-state.netCents)}"
                        },
                        color = if (state.netCents >= 0) Ink.Good else Ink.Alert,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(7.dp))
                val ratio = if (state.incomeCents > 0) {
                    (state.expenseCents.toFloat() / state.incomeCents).coerceIn(0f, 1f)
                } else 0f
                ProgressBar(
                    fraction = ratio,
                    height = 6.dp,
                    fillColor = if (state.netCents >= 0) Ink.Sage else Ink.Alert,
                    trackColor = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.incomeCents > 0) {
                        "支出占收入 ${(ratio * 100).toInt()}%"
                    } else {
                        "还没有收入记录"
                    },
                    color = Ink.Tertiary,
                    fontSize = 9.sp
                )
            }
        }

        item {
            SectionTitle(
                title = "收入来源",
                trailing = {
                    GhostPill(text = "编辑分类", icon = Doodle.Palette, onClick = onOpenCategories)
                }
            )
        }

        item {
            if (state.incomeBreakdown.isEmpty()) {
                PaperCard(padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(
                            icon = Doodle.Wallet,
                            tint = Ink.Sage,
                            size = 38.dp,
                            corner = 12.dp
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "还没有收入",
                                color = Ink.Primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "记工资、副业、AI 小说这类探索收入",
                                color = Ink.Tertiary,
                                fontSize = 10.sp
                            )
                        }
                        GhostPill(text = "记一笔", icon = Doodle.Plus, onClick = onAddIncome)
                    }
                }
            } else {
                PaperCard(padding = 15.dp) {
                    state.incomeBreakdown.forEachIndexed { index, item ->
                        if (index > 0) Spacer(Modifier.height(13.dp))
                        IncomeRow(item)
                    }
                }
            }
        }

        item {
            SectionTitle(
                title = "最近收入",
                trailing = {
                    if (state.incomeRecords.isNotEmpty()) {
                        GhostPill(text = "全部", onClick = onSeeAll)
                    }
                }
            )
        }
        item {
            if (state.incomeRecords.isEmpty()) {
                PaperCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DoodleIcon(Doodle.Wallet, size = 22.dp, color = Ink.Tertiary)
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = "记下第一笔收入吧",
                            color = Ink.Tertiary,
                            fontSize = 11.sp
                        )
                    }
                }
            } else {
                PaperCard(padding = 6.dp) {
                    state.incomeRecords.take(8).forEachIndexed { index, record ->
                        TxRow(record = record, onClick = { onEditRecord(record.id) })
                        if (index < minOf(7, state.incomeRecords.size - 1)) {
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
}

@Composable
private fun IncomeRow(item: CategorySpend) {
    val tint = Color(item.category.color)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(
            icon = iconForCategory(item.category.name, item.category.icon),
            tint = tint,
            size = 34.dp,
            corner = 10.dp
        )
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
                    color = Ink.Green2,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(5.dp))
            ProgressBar(
                fraction = item.share.coerceAtLeast(0.02f),
                height = 5.dp,
                fillColor = tint
            )
        }
    }
}
