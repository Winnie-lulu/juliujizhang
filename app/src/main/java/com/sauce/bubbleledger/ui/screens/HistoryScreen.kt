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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.sauce.bubbleledger.data.CycleSummary
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.components.ProgressBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Ink

/** 历史：每个周期的开源/节流对比。 */
@Composable
fun HistoryScreen(
    state: UiState,
    onOpenCycle: (String) -> Unit
) {
    val count = state.history.size
    val incomeSum = state.history.sumOf { it.incomeCents }
    val expenseSum = state.history.sumOf { it.expenseCents }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                Text(
                    text = "历史",
                    color = Ink.Primary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "开源节流，看长期",
                    color = Ink.Tertiary,
                    fontSize = 11.sp
                )
            }
        }

        item {
            PaperCard(padding = 16.dp) {
                Text(
                    text = "累计 · $count 个周期",
                    color = Ink.Secondary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "收入", color = Ink.Tertiary, fontSize = 9.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Money.pretty(incomeSum),
                            color = Ink.Green2,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "支出", color = Ink.Tertiary, fontSize = 9.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Money.pretty(expenseSum),
                            color = Ink.Primary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                val net = incomeSum - expenseSum
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "结余", color = Ink.Secondary, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (net >= 0) Money.pretty(net) else "−" + Money.pretty(-net),
                        color = if (net >= 0) Ink.Good else Ink.Alert,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            Text(
                text = "每个周期",
                color = Ink.Secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 3.dp)
            )
        }

        if (state.history.isEmpty()) {
            item {
                PaperCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DoodleIcon(Doodle.Calendar, size = 22.dp, color = Ink.Tertiary)
                        Spacer(Modifier.height(7.dp))
                        Text(text = "还没有历史", color = Ink.Tertiary, fontSize = 11.sp)
                    }
                }
            }
        } else {
            items(state.history, key = { it.cycle.key }) { summary ->
                CycleCard(summary = summary, onClick = { onOpenCycle(summary.cycle.key) })
            }
        }
    }
}

@Composable
private fun CycleCard(summary: CycleSummary, onClick: () -> Unit) {
    val hasBudget = summary.budgetCents > 0
    val progress = if (hasBudget) {
        (summary.expenseCents.toFloat() / summary.budgetCents).coerceIn(0f, 1f)
    } else 0f
    val over = hasBudget && summary.expenseCents > summary.budgetCents
    val net = summary.incomeCents - summary.expenseCents

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        padding = 15.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = summary.cycle.label,
                color = Ink.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            if (summary.active) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Ink.Primary)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "进行中",
                        color = Color.White,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(text = "${summary.count} 笔", color = Ink.Tertiary, fontSize = 9.sp)
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "收入", color = Ink.Tertiary, fontSize = 8.sp)
                Spacer(Modifier.height(1.dp))
                Text(
                    text = Money.pretty(summary.incomeCents),
                    color = if (summary.incomeCents > 0) Ink.Green2 else Ink.Tertiary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "支出", color = Ink.Tertiary, fontSize = 8.sp)
                Spacer(Modifier.height(1.dp))
                Text(
                    text = Money.pretty(summary.expenseCents),
                    color = Ink.Primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "结余", color = Ink.Tertiary, fontSize = 8.sp)
                Spacer(Modifier.height(1.dp))
                Text(
                    text = if (net >= 0) Money.pretty(net) else "−" + Money.pretty(-net),
                    color = if (net >= 0) Ink.Good else Ink.Alert,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        ProgressBar(
            fraction = progress,
            height = 5.dp,
            fillColor = if (over) Ink.Alert else Ink.Coral
        )
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "固定 ${Money.pretty(summary.fixedCents)} · " +
                    "非固定 ${Money.pretty(summary.variableCents)}",
                color = Ink.Tertiary,
                fontSize = 8.sp
            )
            Spacer(Modifier.weight(1f))
            if (hasBudget) {
                val diff = summary.budgetCents - summary.expenseCents
                Text(
                    text = if (over) "超支 ${Money.pretty(-diff)}" else "还剩 ${Money.pretty(diff)}",
                    color = if (over) Ink.Alert else Ink.Good,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(4.dp))
            DoodleIcon(Doodle.Back, size = 10.dp, color = Ink.Tertiary)
        }
    }
}
