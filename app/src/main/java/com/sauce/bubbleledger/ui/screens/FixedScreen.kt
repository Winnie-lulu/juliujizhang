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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.CraftTopBar
import com.sauce.bubbleledger.ui.components.EmptyBlock
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.MoneyText
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape

/**
 * 固定支出管理：三种模式的说明与入口都在这儿。
 *
 * 每张卡从「信息 + 一行图标点 + 一行按钮」压到两行：
 * 第一行讲清楚「是什么、多少钱」，第二行只放这一步真正要做的一个动作，
 * 其余（编辑、删除、跳过）退成小图标或文字按钮。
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
    val c = Craft.colors
    var deleteTarget by remember { mutableStateOf<FixedItem?>(null) }
    var actualTarget by remember { mutableStateOf<FixedItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            CraftTopBar(
                title = "固定支出",
                onBack = onBack,
                subtitle = "${state.fixedItems.size} 项 · 固定 / 浮动 / 按量",
                modifier = Modifier.padding(horizontal = Space.sm),
                trailing = {
                    GhostPill(
                        text = "新增",
                        icon = Doodle.Plus,
                        onClick = { onEdit(null) },
                        tint = c.rustDeep
                    )
                }
            )
        }

        item {
            Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
                SummaryCard(state)
            }
        }

        if (state.fixedItems.isEmpty()) {
            item {
                Box(modifier = Modifier.padding(horizontal = Space.md)) {
                    SheetCard {
                        EmptyBlock(
                            icon = Doodle.Repeat,
                            title = "还没有固定支出",
                            subtitle = "手机费、宽带、视频会员、水电燃气，都能放进来",
                            action = {
                                GhostPill(
                                    text = "添加第一个",
                                    icon = Doodle.Plus,
                                    onClick = { onEdit(null) },
                                    tint = c.ink
                                )
                            }
                        )
                    }
                }
            }
        } else {
            items(state.fixedItems.size) { index ->
                val item = state.fixedItems[index]
                Box(modifier = Modifier.padding(horizontal = Space.md, vertical = 5.dp)) {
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
        }

        item {
            Box(modifier = Modifier.padding(horizontal = Space.md, vertical = Space.xs)) {
                SheetCard(
                    color = c.mustardSoft.copy(alpha = 0.5f),
                    corner = 18.dp,
                    tight = 5.dp,
                    padding = 14.dp
                ) {
                    Eyebrow("三种类型怎么选", color = c.rustDeep)
                    Spacer(Modifier.height(7.dp))
                    TipRow("固定金额", "每月一模一样，勾一下就记好")
                    Spacer(Modifier.height(4.dp))
                    TipRow("金额浮动", "每月不一样，点金额改当月实际值")
                    Spacer(Modifier.height(4.dp))
                    TipRow("按量缴费", "一次交多月，登记后按天分摊")
                }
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
    val c = Craft.colors
    Row {
        Text(
            text = title,
            color = c.ink,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(56.dp)
        )
        Text(text = desc, color = c.inkSoft, fontSize = 9.sp)
    }
}

@Composable
private fun SummaryCard(state: UiState) {
    val c = Craft.colors
    val total = state.fixedItems.filter { !it.skipped }.sumOf { it.actualCents }
    val pending = state.fixedItems.count { !it.paid && !it.skipped }
    val ratio = if (state.budgetCents > 0) {
        (total.toFloat() / state.budgetCents).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(sheetShape(corner = 26, tight = 8))
            .background(Brush.linearGradient(listOf(c.mustardSoft, c.card)))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("本月固定", color = c.rustDeep)
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (pending > 0) "$pending 项待处理" else "都处理好了",
                    color = if (pending > 0) c.rust else c.success,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(6.dp))
            MoneyText(cents = total, fontSize = 34, color = c.ink)
            Spacer(Modifier.height(10.dp))
            if (state.budgetCents > 0) {
                CraftBar(
                    fraction = ratio,
                    height = 5.dp,
                    fillColor = c.mustard,
                    trackColor = c.card
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        text = "占预算 ${(ratio * 100).toInt()}%",
                        color = c.inkSoft,
                        fontSize = 9.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "预算 ${Money.pretty(state.budgetCents)}",
                        color = c.inkFaint,
                        fontSize = 9.sp
                    )
                }
            } else {
                Text(
                    text = "还没设预算。设了之后这里会显示固定支出占多少。",
                    color = c.inkSoft,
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
    val c = Craft.colors
    val skipped = item.skipped
    val metered = item.fixed.mode == FixedMode.METERED
    val muted = item.paid || skipped

    SheetCard(corner = 20.dp, tight = 6.dp, padding = 13.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 勾选框：手作感的圆角方块
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(blockShape(7))
                    .background(
                        when {
                            item.paid -> c.olive
                            skipped -> c.line
                            else -> Color.Transparent
                        }
                    )
                    .then(
                        if (item.paid || skipped) Modifier
                        else Modifier.border(1.3.dp, c.line, blockShape(7))
                    )
                    .clickable(enabled = !metered && !skipped, onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                when {
                    item.paid -> DoodleIcon(Doodle.Check, size = 11.dp, color = c.card)
                    skipped -> DoodleIcon(Doodle.Close, size = 9.dp, color = c.inkFaint)
                    metered -> DoodleIcon(Doodle.Bolt, size = 10.dp, color = c.inkFaint)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.fixed.name,
                        color = if (muted) c.inkFaint else c.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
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
                    color = c.inkFaint,
                    fontSize = 9.sp,
                    lineHeight = 13.sp
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (skipped) "—" else Money.pretty(item.actualCents),
                color = if (muted) c.inkFaint else c.ink,
                style = MoneyStyle.copy(fontSize = 14.sp),
                modifier = Modifier.then(
                    if (item.fixed.mode == FixedMode.VARIABLE && !skipped) {
                        Modifier
                            .clip(blockShape(6))
                            .clickable(onClick = onEditActual)
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                    } else Modifier
                )
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            // 这一行只留「这一步真正要做的事」
            when {
                metered -> ActionText("登记缴费", Doodle.Bolt, c.rustDeep, onMeteredPay)
                item.paid -> ActionText("取消记账", Doodle.Close, c.inkSoft, onToggle)
                else -> ActionText("标记已扣", Doodle.Check, c.oliveDeep, onToggle)
            }
            if (!metered && item.fixed.mode == FixedMode.VARIABLE && !item.paid) {
                Spacer(Modifier.width(6.dp))
                ActionText("改金额", Doodle.Edit, c.inkSoft, onEditActual)
            }
            Spacer(Modifier.weight(1f))
            ActionText(
                if (skipped) "恢复" else "本月跳过",
                Doodle.Repeat,
                c.inkFaint,
                onSkip
            )
            Spacer(Modifier.width(4.dp))
            ActionIcon(Doodle.Edit, onEdit)
            Spacer(Modifier.width(4.dp))
            ActionIcon(Doodle.Trash, onDelete, faint = true)
        }

        if (item.fixed.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.fixed.note,
                color = c.inkFaint,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

/** 描边药丸动作：比实心色块轻，一行可以并排放三四个。 */
@Composable
private fun ActionText(text: String, icon: Doodle, tint: Color, onClick: () -> Unit) {
    val c = Craft.colors
    Row(
        modifier = Modifier
            .clip(pillShape())
            .border(1.dp, c.line, pillShape())
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DoodleIcon(icon, size = 9.dp, color = tint)
        Spacer(Modifier.width(3.dp))
        Text(text = text, color = tint, fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ActionIcon(icon: Doodle, onClick: () -> Unit, faint: Boolean = false) {
    val c = Craft.colors
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(c.lineSoft)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon, size = 11.dp, color = if (faint) c.inkFaint else c.inkSoft)
    }
}

@Composable
private fun ModeTagSmall(mode: FixedMode) {
    val c = Craft.colors
    val (text, tint) = when (mode) {
        FixedMode.FIXED -> "固定" to c.oliveDeep
        FixedMode.VARIABLE -> "浮动" to c.rustDeep
        FixedMode.METERED -> "按量" to c.inkSoft
    }
    Box(
        modifier = Modifier
            .clip(pillShape())
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(text = text, color = tint, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}
