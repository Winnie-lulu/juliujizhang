package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sauce.bubbleledger.data.SavingsState
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.components.ProgressBar
import com.sauce.bubbleledger.ui.components.TopBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate

@Composable
fun CycleDetailScreen(
    vm: LedgerViewModel,
    cycleKey: String,
    onBack: () -> Unit,
    onEditRecord: (Long) -> Unit
) {
    var detail by remember(cycleKey) { mutableStateOf<CycleDetail?>(null) }
    var loading by remember(cycleKey) { mutableStateOf(true) }

    LaunchedEffect(cycleKey) {
        detail = vm.loadCycleDetail(cycleKey)
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(title = "周期详情", onBack = onBack)

        val data = detail
        if (data == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (loading) "正在翻账本…" else "这个周期的账本找不到了",
                    color = Ink.Tertiary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                item { Overview(data) }
                item { FixedSplit(data) }

                item { SectionLabel("支出分类") }
                item {
                    if (data.breakdown.isEmpty()) {
                        EmptyCard("这个周期没有支出")
                    } else {
                        PaperCard(padding = 13.dp) {
                            data.breakdown.forEachIndexed { i, item ->
                                if (i > 0) Spacer(Modifier.height(11.dp))
                                BreakdownRow(item, Ink.Coral)
                            }
                        }
                    }
                }

                item { SectionLabel("收入来源") }
                item {
                    if (data.incomeBreakdown.isEmpty()) {
                        EmptyCard("这个周期没有收入")
                    } else {
                        PaperCard(padding = 13.dp) {
                            data.incomeBreakdown.forEachIndexed { i, item ->
                                if (i > 0) Spacer(Modifier.height(11.dp))
                                BreakdownRow(item, Ink.Sage)
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("账单明细")
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${data.records.size} 笔",
                            color = Ink.Tertiary,
                            fontSize = 9.sp
                        )
                    }
                }

                if (data.records.isEmpty()) {
                    item { EmptyCard("这里还空着") }
                } else {
                    val grouped = data.records
                        .groupBy { CycleMath.localDate(it.createdAt) }
                        .toSortedMap(compareByDescending { it })
                    grouped.forEach { (date, records) ->
                        item(key = "d-$date") {
                            Text(
                                text = Money.dayLabel(date, LocalDate.now()) +
                                    "  ${date.monthValue}/${date.dayOfMonth}",
                                color = Ink.Tertiary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 3.dp, start = 3.dp)
                            )
                        }
                        item(key = "c-$date") {
                            PaperCard(padding = 6.dp) {
                                records.forEachIndexed { i, record ->
                                    TxRow(record = record, onClick = { onEditRecord(record.id) })
                                    if (i < records.size - 1) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(start = 52.dp, end = 10.dp)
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
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Ink.Secondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 3.dp)
    )
}

@Composable
private fun EmptyCard(text: String) {
    PaperCard {
        Text(text = text, color = Ink.Tertiary, fontSize = 11.sp)
    }
}

@Composable
private fun Overview(data: CycleDetail) {
    val s = data.summary
    PaperCard(color = Ink.PaperDeep, showBorder = false, padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = s.cycle.label, color = Ink.Secondary, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            if (s.active) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Ink.Primary)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(text = "进行中", color = Color.White, fontSize = 8.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "收入", color = Ink.Tertiary, fontSize = 9.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Money.pretty(s.incomeCents),
                    color = Ink.Green2,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "支出", color = Ink.Tertiary, fontSize = 9.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Money.pretty(s.expenseCents),
                    color = Ink.Primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "结余", color = Ink.Tertiary, fontSize = 9.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (s.netCents >= 0) Money.pretty(s.netCents)
                    else "−" + Money.pretty(-s.netCents),
                    color = if (s.netCents >= 0) Ink.Good else Ink.Alert,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (s.budgetCents > 0) {
            Spacer(Modifier.height(12.dp))
            val progress = (s.expenseCents.toFloat() / s.budgetCents).coerceIn(0f, 1f)
            val over = s.expenseCents > s.budgetCents
            ProgressBar(
                fraction = progress,
                height = 6.dp,
                fillColor = if (over) Ink.Alert else Ink.Coral
            )
            Spacer(Modifier.height(6.dp))
            Row {
                Text(
                    text = "预算 ${Money.pretty(s.budgetCents)}",
                    color = Ink.Tertiary,
                    fontSize = 9.sp
                )
                Spacer(Modifier.weight(1f))
                val diff = s.budgetCents - s.expenseCents
                Text(
                    text = if (over) "超支 ${Money.pretty(-diff)}" else "还剩 ${Money.pretty(diff)}",
                    color = if (over) Ink.Alert else Ink.Good,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** 固定 vs 非固定 的占比条。 */
@Composable
private fun FixedSplit(data: CycleDetail) {
    val s = data.summary
    val total = s.expenseCents
    if (total <= 0) return
    val fixedRatio = (s.fixedCents.toFloat() / total).coerceIn(0f, 1f)

    PaperCard(padding = 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "固定 / 非固定",
                color = Ink.Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(text = "占支出比", color = Ink.Tertiary, fontSize = 8.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            if (fixedRatio > 0f) {
                Box(
                    modifier = Modifier
                        .weight(fixedRatio)
                        .fillMaxSize()
                        .background(Ink.Lilac)
                )
            }
            if (fixedRatio < 1f) {
                Box(
                    modifier = Modifier
                        .weight(1f - fixedRatio)
                        .fillMaxSize()
                        .background(Ink.Coral.copy(alpha = 0.7f))
                )
            }
        }
        Spacer(Modifier.height(9.dp))
        Row {
            Legend(Ink.Lilac, "固定 ${Money.pretty(s.fixedCents)}")
            Spacer(Modifier.width(14.dp))
            Legend(Ink.Coral.copy(alpha = 0.7f), "非固定 ${Money.pretty(s.variableCents)}")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "固定占比 ${(fixedRatio * 100).toInt()}%",
            color = Ink.Tertiary,
            fontSize = 8.sp
        )
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .height(6.dp)
                .width(6.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(text = text, color = Ink.Secondary, fontSize = 8.sp)
    }
}

@Composable
private fun BreakdownRow(item: CategorySpend, tint: Color) {
    val c = Color(item.category.color)
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(
            icon = iconForCategory(item.category.name, item.category.icon),
            tint = c,
            size = 30.dp,
            corner = 9.dp
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category.name,
                    color = Ink.Primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(4.dp))
                Text(text = "${item.count}", color = Ink.Tertiary, fontSize = 8.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = Money.pretty(item.totalCents),
                    color = Ink.Primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
            ProgressBar(
                fraction = item.share.coerceAtLeast(0.02f),
                height = 4.dp,
                fillColor = c
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(text = "${(item.share * 100).toInt()}%", color = Ink.Tertiary, fontSize = 8.sp)
    }
}
