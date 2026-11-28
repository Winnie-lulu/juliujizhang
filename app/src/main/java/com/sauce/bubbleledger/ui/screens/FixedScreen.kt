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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForFixed
import com.sauce.bubbleledger.ui.theme.Ink

/**
 * 固定支出管理：三种模式的说明与入口都在这儿。
 */
@Composable
fun FixedScreen(
    state: UiState,
    onEdit: (Long?) -> Unit,
    onToggle: (FixedItem) -> Unit,
    onEditActual: (FixedItem) -> Unit,
    onSkip: (FixedItem) -> Unit,
    onMeteredPay: (FixedItem) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var deleteTarget by remember { mutableStateOf<FixedItem?>(null) }
    var actualTarget by remember { mutableStateOf<FixedItem?>(null) }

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
                Column {
                    Text(
                        text = "固定支出",
                        color = Ink.Primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(text = "固定 / 浮动 / 按量 三种都支持", color = Ink.Tertiary, fontSize = 10.sp)
                }
                Spacer(Modifier.weight(1f))
                GhostPill(
                    text = "新增",
                    icon = Doodle.Plus,
                    onClick = { onEdit(null) },
                    tint = Ink.Primary
                )
            }
        }

        item { SummaryCard(state) }

        if (state.fixedItems.isEmpty()) {
            item {
                PaperCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconTile(
                            icon = Doodle.Repeat,
                            tint = Ink.Lilac,
                            size = 46.dp,
                            corner = 15.dp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "还没有固定支出",
                            color = Ink.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "手机费 39 元 · 宽带 60 元\n健身房月卡 199 元 · 电费按量",
                            color = Ink.Tertiary,
                            fontSize = 10.sp,
                            lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        GhostPill(
                            text = "添加第一个",
                            icon = Doodle.Plus,
                            onClick = { onEdit(null) },
                            tint = Ink.Primary
                        )
                    }
                }
            }
        } else {
            items(state.fixedItems, key = { it.fixed.id }) { item ->
                FixedCard(
                    item = item,
                    onToggle = { onToggle(item) },
                    onEditActual = { actualTarget = item },
                    onSkip = { onSkip(item.copy(skipped = !item.skipped)) },
                    onMeteredPay = { onMeteredPay(item) },
                    onEdit = { onEdit(item.fixed.id) },
                    onDelete = { deleteTarget = item }
                )
            }
        }

        item {
            PaperCard(color = Ink.PaperDeep, showBorder = false, padding = 13.dp) {
                Text(
                    text = "三种类型怎么选",
                    color = Ink.Primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(7.dp))
                TipRow("固定金额", "每月一模一样，勾一下就记好")
                TipRow("金额浮动", "每月不一样，点金额改当月实际值")
                TipRow("按量缴费", "一次交多月，登记后按天分摊")
            }
        }
    }

    deleteTarget?.let { item ->
        ConfirmDialog(
            title = "删除「${item.fixed.name}」？",
            message = "之后不会再自动计入预算，已记的账单会保留。",
            confirmText = "删除",
            onConfirm = {
                onDelete(item.fixed.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    actualTarget?.let { item ->
        AmountDialog(
            title = "本月实际「${item.fixed.name}」",
            hint = "浮动项：这个月实际花了多少",
            currentCents = item.actualCents,
            onDismiss = { actualTarget = null },
            onConfirm = {
                onEditActual(item.copy(actualCents = it))
                actualTarget = null
            }
        )
    }
}

@Composable
private fun TipRow(title: String, desc: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(text = title, color = Ink.Secondary, fontSize = 9.sp, modifier = Modifier.width(58.dp))
        Text(text = desc, color = Ink.Tertiary, fontSize = 9.sp)
    }
}

@Composable
private fun SummaryCard(state: UiState) {
    val total = state.fixedItems.filter { !it.skipped }.sumOf { it.actualCents }
    val pending = state.fixedItems.count { !it.paid && !it.skipped }
    val ratio = if (state.budgetCents > 0) total * 100 / state.budgetCents else 0

    PaperCard(color = Ink.LilacSoft, showBorder = false, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(
                icon = Doodle.Repeat,
                tint = Ink.Lilac,
                background = Color.White.copy(alpha = 0.7f),
                size = 38.dp
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "本月固定支出", color = Ink.Secondary, fontSize = 10.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = Money.pretty(total),
                    color = Ink.Primary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (pending > 0) "$pending 项待处理" else "都处理好了",
                    color = if (pending > 0) Ink.Coral else Ink.Good,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${state.fixedItems.size} 项 · 占预算 ${if (ratio > 0) "$ratio%" else "—"}",
                    color = Ink.Tertiary,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
private fun FixedCard(
    item: FixedItem,
    onToggle: () -> Unit,
    onEditActual: () -> Unit,
    onSkip: () -> Unit,
    onMeteredPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val skipped = item.skipped
    val metered = item.fixed.mode == FixedMode.METERED

    PaperCard(padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            item.paid -> Ink.Primary
                            skipped -> Ink.Line
                            else -> Color.Transparent
                        }
                    )
                    .then(
                        if (item.paid || skipped) Modifier
                        else Modifier.border(1.4.dp, Ink.Line, RoundedCornerShape(8.dp))
                    )
                    .clickable(enabled = !metered && !skipped, onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                when {
                    item.paid -> DoodleIcon(Doodle.Check, size = 13.dp, color = Color.White)
                    skipped -> DoodleIcon(Doodle.Back, size = 10.dp, color = Ink.Tertiary)
                    metered -> DoodleIcon(Doodle.Bolt, size = 11.dp, color = Ink.Tertiary)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.fixed.name,
                        color = if (skipped) Ink.Tertiary else Ink.Primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(5.dp))
                    ModeTagSmall(item.fixed.mode)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append("${item.chargeDate.monthValue}/${item.chargeDate.dayOfMonth}")
                        when {
                            skipped -> append(" · 本月跳过")
                            item.paid -> append(" · 已记")
                            metered -> append(" · 点「登记缴费」")
                            item.daysUntil > 0 -> append(" · ${item.daysUntil} 天后")
                            item.daysUntil == 0 -> append(" · 今天")
                            else -> append(" · 待确认")
                        }
                        item.spreadHint?.let { append(" · $it") }
                    },
                    color = Ink.Tertiary,
                    fontSize = 9.sp,
                    lineHeight = 13.sp
                )
            }
            Spacer(Modifier.width(5.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (skipped) "—" else Money.pretty(item.actualCents),
                    color = if (skipped || item.paid) Ink.Tertiary else Ink.Primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Row {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Ink.PaperDeep)
                            .clickable(onClick = onEdit),
                        contentAlignment = Alignment.Center
                    ) {
                        DoodleIcon(Doodle.Edit, size = 12.dp, color = Ink.Secondary)
                    }
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Ink.PaperDeep)
                            .clickable(onClick = onDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        DoodleIcon(Doodle.Trash, size = 12.dp, color = Ink.Tertiary)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (metered) {
                SmallAction(
                    text = "登记缴费",
                    icon = Doodle.Bolt,
                    tint = Ink.Sky,
                    onClick = onMeteredPay
                )
            } else {
                SmallAction(
                    text = if (item.paid) "取消记账" else "标记已扣",
                    icon = Doodle.Check,
                    tint = if (item.paid) Ink.Tertiary else Ink.Sage,
                    onClick = onToggle
                )
                if (item.fixed.mode == FixedMode.VARIABLE) {
                    SmallAction(
                        text = "改本月金额",
                        icon = Doodle.Edit,
                        tint = Ink.Butter,
                        onClick = onEditActual
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            SmallAction(
                text = if (skipped) "恢复" else "本月跳过",
                icon = Doodle.Back,
                tint = Ink.Tertiary,
                onClick = onSkip
            )
        }

        if (item.fixed.note.isNotBlank()) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = item.fixed.note,
                color = Ink.Tertiary,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun SmallAction(text: String, icon: Doodle, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DoodleIcon(icon, size = 10.dp, color = tint)
        Spacer(Modifier.width(3.dp))
        Text(text = text, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ModeTagSmall(mode: FixedMode) {
    val (text, tint) = when (mode) {
        FixedMode.FIXED -> "固定" to Ink.Sage
        FixedMode.VARIABLE -> "浮动" to Ink.Butter
        FixedMode.METERED -> "按量" to Ink.Sky
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(text = text, color = tint, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}
