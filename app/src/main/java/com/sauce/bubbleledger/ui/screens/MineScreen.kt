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
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.components.ProgressBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Ink

/** 我的：设置 / 攒钱计划 / 分类 / 关于。 */
@Composable
fun MineScreen(
    state: UiState,
    onOpenSavings: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFixed: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                Text(
                    text = "我的",
                    color = Ink.Primary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
                Spacer(Modifier.height(3.dp))
                Text(text = "攒钱、分类、设置都在这儿", color = Ink.Tertiary, fontSize = 11.sp)
            }
        }

        // 攒钱计划
        item {
            val saved = state.savingsSaved
            val target = state.savingsTarget
            PaperCard(color = Ink.ButterSoft, showBorder = false, padding = 15.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(
                        icon = Doodle.Piggy,
                        tint = Ink.Butter,
                        background = Color.White.copy(alpha = 0.7f),
                        size = 38.dp
                    )
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "攒钱计划", color = Ink.Primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.savings.isEmpty()) {
                                "还没有计划 · 点进去设一个"
                            } else {
                                "本周期存了 ${Money.pretty(saved)} · ${state.savingsDone}/${state.savings.size} 已达成"
                            },
                            color = Ink.Secondary,
                            fontSize = 10.sp
                        )
                    }
                    GhostPill(text = "查看", onClick = onOpenSavings, tint = Ink.Primary)
                }
                if (state.savings.isNotEmpty() && target > 0) {
                    Spacer(Modifier.height(10.dp))
                    ProgressBar(
                        fraction = (saved.toFloat() / target).coerceIn(0f, 1f),
                        height = 6.dp,
                        fillColor = Ink.Butter
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(
                    icon = Doodle.Repeat,
                    title = "固定支出",
                    sub = "${state.fixedItems.size} 项",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFixed
                )
                QuickCard(
                    icon = Doodle.Target,
                    title = "设置",
                    sub = "周期 · 预算",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSettings
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard(
                    icon = Doodle.Palette,
                    title = "分类管理",
                    sub = "支出 ${state.expenseCategories.size} · 收入 ${state.incomeCategories.size}",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCategories
                )
                QuickCard(
                    icon = Doodle.Piggy,
                    title = "攒钱计划",
                    sub = "${state.savings.size} 个",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSavings
                )
            }
        }

        // 本周期概览
        item {
            PaperCard(padding = 15.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "本周期概览",
                        color = Ink.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(text = state.cycle.shortLabel, color = Ink.Tertiary, fontSize = 9.sp)
                }
                Spacer(Modifier.height(11.dp))
                OverviewRow("收入", Money.pretty(state.incomeCents), Ink.Green2)
                Spacer(Modifier.height(7.dp))
                OverviewRow("支出", Money.pretty(state.expenseCents), Ink.Primary)
                Spacer(Modifier.height(7.dp))
                OverviewRow(
                    "其中固定",
                    Money.pretty(state.fixedCents),
                    Ink.Secondary
                )
                Spacer(Modifier.height(7.dp))
                OverviewRow("其中非固定", Money.pretty(state.variableCents), Ink.Secondary)
                Spacer(Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Ink.Line)
                )
                Spacer(Modifier.height(9.dp))
                OverviewRow(
                    "结余",
                    if (state.netCents >= 0) Money.pretty(state.netCents)
                    else "−" + Money.pretty(-state.netCents),
                    if (state.netCents >= 0) Ink.Good else Ink.Alert
                )
            }
        }

        item {
            PaperCard(padding = 14.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAbout),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DoodleIcon(Doodle.Sparkle, size = 16.dp, color = Ink.Secondary)
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "关于",
                            color = Ink.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "版本 1.3 · 数据只在本机", color = Ink.Tertiary, fontSize = 9.sp)
                    }
                    DoodleIcon(Doodle.Back, size = 13.dp, color = Ink.Tertiary)
                }
            }
        }
    }
}

@Composable
private fun QuickCard(
    icon: Doodle,
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PaperCard(modifier = modifier.clickable(onClick = onClick), padding = 14.dp) {
        DoodleIcon(icon, size = 18.dp, color = Ink.Secondary)
        Spacer(Modifier.height(9.dp))
        Text(text = title, color = Ink.Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(1.dp))
        Text(text = sub, color = Ink.Tertiary, fontSize = 9.sp)
    }
}

@Composable
private fun OverviewRow(label: String, value: String, tint: Color) {
    Row {
        Text(text = label, color = Ink.Secondary, fontSize = 10.sp)
        Spacer(Modifier.weight(1f))
        Text(text = value, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
