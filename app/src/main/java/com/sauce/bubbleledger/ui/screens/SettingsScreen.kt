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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Ink

@Composable
fun SettingsScreen(
    state: UiState,
    onSetStartDay: (Int) -> Unit,
    onSetDefaultBudget: (Long) -> Unit,
    onOpenFixed: () -> Unit,
    onOpenCategories: () -> Unit,
    onBack: () -> Unit
) {
    var showStartDay by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, Ink.Line, CircleShape)
                        .background(Ink.Card)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    DoodleIcon(Doodle.Back, size = 17.dp, color = Ink.Primary)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "设置",
                    color = Ink.Primary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
            }
        }

        item {
            PaperCard(padding = 14.dp) {
                SettingRow(
                    icon = Doodle.Calendar,
                    title = "记账周期",
                    subtitle = "每月 ${state.startDay} 日开始 · 还有 ${state.daysLeft} 天",
                    actionText = "修改",
                    onAction = { showStartDay = true }
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Ink.PaperDeep)
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "本周期 ${state.cycle.label}",
                            color = Ink.Secondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "已过 ${(state.elapsed * 100).toInt()}% · 共 ${state.cycle.totalDays} 天",
                            color = Ink.Tertiary,
                            fontSize = 9.sp
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "改了起始日，历史周期会按新日期重新划分，账单不会丢。",
                    color = Ink.Tertiary,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        item {
            PaperCard(padding = 14.dp) {
                SettingRow(
                    icon = Doodle.Target,
                    title = "默认支出预算",
                    subtitle = if (state.budgetCents > 0) "每周期 ${Money.pretty(state.budgetCents)}"
                    else "还没有设置",
                    actionText = "修改",
                    onAction = { showBudget = true }
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "给所有「没单独设置过」的周期兜底；节流页点预算卡片可只改当前周期。",
                    color = Ink.Tertiary,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        item {
            PaperCard(padding = 14.dp) {
                SettingRow(
                    icon = Doodle.Repeat,
                    title = "固定支出",
                    subtitle = if (state.fixedItems.isEmpty()) "手机费、宽带、会员、水电"
                    else "${state.fixedItems.size} 项 · 本月 ${Money.pretty(state.fixedItems.filter { !it.skipped }.sumOf { it.actualCents })}",
                    actionText = "管理",
                    onAction = onOpenFixed
                )
            }
        }

        item {
            PaperCard(padding = 14.dp) {
                SettingRow(
                    icon = Doodle.Palette,
                    title = "分类",
                    subtitle = "支出 ${state.expenseCategories.size} 个 · 收入 ${state.incomeCategories.size} 个",
                    actionText = "管理",
                    onAction = onOpenCategories
                )
            }
        }

        item {
            PaperCard(padding = 14.dp, color = Ink.PaperDeep, showBorder = false) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Doodle.Home, tint = Ink.Sky, size = 36.dp, corner = 11.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "桌面小组件",
                            color = Ink.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "长按桌面空白处 → 小组件 → 记账",
                            color = Ink.Secondary,
                            fontSize = 9.sp
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "显示本周期剩余预算、进度和天数，右上角「＋」直接记一笔。",
                    color = Ink.Tertiary,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }

    if (showStartDay) {
        StartDayDialog(
            current = state.startDay,
            onDismiss = { showStartDay = false },
            onPick = {
                onSetStartDay(it)
                showStartDay = false
            }
        )
    }

    if (showBudget) {
        BudgetDialog(
            currentCents = state.budgetCents,
            onDismiss = { showBudget = false },
            onConfirm = {
                onSetDefaultBudget(it)
                showBudget = false
            }
        )
    }
}

@Composable
private fun SettingRow(
    icon: Doodle,
    title: String,
    subtitle: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(
            icon = icon,
            tint = Ink.Secondary,
            background = Ink.PaperDeep,
            size = 36.dp,
            corner = 11.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Ink.Primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, color = Ink.Tertiary, fontSize = 9.sp, maxLines = 1)
        }
        GhostPill(text = actionText, onClick = onAction, tint = Ink.Secondary)
    }
}

@Composable
private fun StartDayDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "每月几号开始新周期？",
                color = Ink.Primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "比如选 10，就是 10 号到次月 9 号为一个周期。",
                    color = Ink.Tertiary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(12.dp))
                (1..28).chunked(7).forEach { rowDays ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowDays.forEach { day ->
                            val selected = day == current
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Ink.Primary else Ink.PaperDeep)
                                    .clickable { onPick(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$day",
                                    color = if (selected) Color.White else Ink.Secondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "关闭", color = Ink.Tertiary)
            }
        }
    )
}

@Composable
private fun BudgetDialog(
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
            Text(
                text = "默认支出预算",
                color = Ink.Primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(text = "之后每个新周期都先按这个数来", color = Ink.Tertiary, fontSize = 10.sp)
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
                    placeholder = { Text("3000", color = Ink.Tertiary, fontSize = 12.sp) },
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

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(Ink.Paper).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.dp, Ink.Line, CircleShape)
                    .background(Ink.Card)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                DoodleIcon(Doodle.Back, size = 17.dp, color = Ink.Primary)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "关于",
                color = Ink.Primary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(20.dp))
        PaperCard(padding = 18.dp) {
            Text(
                text = "记账",
                color = Ink.Primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(4.dp))
            Text(text = "开源 · 节流 · 历史 · 我的", color = Ink.Tertiary, fontSize = 11.sp)
            Spacer(Modifier.height(16.dp))
            AboutRow("版本", "1.3")
            Spacer(Modifier.height(7.dp))
            AboutRow("数据", "只存在这台手机上")
            Spacer(Modifier.height(7.dp))
            AboutRow("备份", "暂未提供")
            Spacer(Modifier.height(14.dp))
            Text(
                text = "固定支出分三种：固定金额、金额浮动、按量缴费。" +
                    "按量缴费会按天分摊到你覆盖的每个周期，所以水电费也能看得准。",
                color = Ink.Secondary,
                fontSize = 10.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row {
        Text(text = label, color = Ink.Tertiary, fontSize = 10.sp)
        Spacer(Modifier.weight(1f))
        Text(text = value, color = Ink.Secondary, fontSize = 10.sp)
    }
}
