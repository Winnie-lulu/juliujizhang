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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.Prefs
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.SectionHeading
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.WheatMark
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.sheetShape

@Composable
fun SettingsScreen(
    state: UiState,
    onSetStartDay: (Int) -> Unit,
    onSetDefaultBudget: (Long) -> Unit,
    onSetThemeMode: (Int) -> Unit,
    onOpenFixed: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit
) {
    val c = Craft.colors
    var showStartDay by remember { mutableStateOf(false) }
    var showBudget by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------- 页头 ----------
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, c.line, CircleShape)
                        .background(c.card)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    DoodleIcon(Doodle.Back, size = 16.dp, color = c.ink)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "设置",
                        color = c.ink,
                        fontFamily = HandFont,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        text = "把账本调成你顺手的样子",
                        color = c.inkFaint,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // ---------- 外观（本页焦点） ----------
        item {
            SheetCard(corner = 26.dp, tight = 7.dp, padding = 16.dp) {
                Eyebrow("外观", color = c.rust)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = "日间 / 夜间",
                    color = c.ink,
                    fontFamily = HandFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeSwatch(
                        label = "日间",
                        mode = Prefs.THEME_LIGHT,
                        selected = state.themeMode == Prefs.THEME_LIGHT,
                        onClick = { onSetThemeMode(Prefs.THEME_LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeSwatch(
                        label = "夜间",
                        mode = Prefs.THEME_DARK,
                        selected = state.themeMode == Prefs.THEME_DARK,
                        onClick = { onSetThemeMode(Prefs.THEME_DARK) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeSwatch(
                        label = "跟随手机",
                        mode = Prefs.THEME_SYSTEM,
                        selected = state.themeMode == Prefs.THEME_SYSTEM,
                        onClick = { onSetThemeMode(Prefs.THEME_SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    text = when (state.themeMode) {
                        Prefs.THEME_DARK -> "夜间是暖褐纸底，不是纯黑，看久了不刺眼。"
                        Prefs.THEME_SYSTEM -> "跟着手机的深色开关走，白天纸黄、夜里暖褐。"
                        else -> "日间是麦穗纸黄底 —— 这是默认的样子，不会跟着手机变。"
                    },
                    color = c.inkFaint,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // ---------- 记账周期 ----------
        item {
            SectionHeading(title = "记账")
            Spacer(Modifier.height(8.dp))
            SheetCard(alt = true, corner = 22.dp, tight = 6.dp, padding = 15.dp) {
                SettingRow(
                    icon = Doodle.Calendar,
                    title = "周期从每月 ${state.startDay} 日开始",
                    subtitle = "本周期 ${state.cycle.label} · 还有 ${state.daysLeft} 天",
                    actionText = "修改",
                    onAction = { showStartDay = true }
                )
                Spacer(Modifier.height(12.dp))
                // 周期进度：一条细线 + 两端标注，比整块色块轻
                CraftBar(
                    fraction = state.elapsed,
                    height = 5.dp,
                    fillColor = c.mustard
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        text = "已过 ${(state.elapsed * 100).toInt()}%",
                        color = c.inkFaint,
                        fontSize = 9.sp
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "共 ${state.cycle.totalDays} 天",
                        color = c.inkFaint,
                        fontSize = 9.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "改了起始日，历史周期会按新日期重新划分，账单不会丢。",
                    color = c.inkFaint,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // ---------- 预算 ----------
        item {
            SheetCard(corner = 22.dp, tight = 6.dp, padding = 15.dp) {
                SettingRow(
                    icon = Doodle.Target,
                    title = "默认支出预算",
                    subtitle = if (state.budgetCents > 0) {
                        "每周期 ${Money.pretty(state.budgetCents)}"
                    } else {
                        "还没有设置"
                    },
                    actionText = "修改",
                    onAction = { showBudget = true }
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "给所有「没单独设置过」的周期兜底；支出页点预算卡片可以只改当前周期。",
                    color = c.inkFaint,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // ---------- 管理 ----------
        item {
            SheetCard(corner = 22.dp, tight = 6.dp, padding = 6.dp) {
                RowItem(
                    icon = Doodle.Repeat,
                    title = "固定支出",
                    value = if (state.fixedItems.isEmpty()) "未设置"
                    else "${state.fixedItems.size} 项",
                    onClick = onOpenFixed
                )
                SoftDivider(startIndent = 46.dp)
                RowItem(
                    icon = Doodle.Palette,
                    title = "分类",
                    value = "支出 ${state.expenseCategories.size} · 收入 ${state.incomeCategories.size}",
                    onClick = onOpenCategories
                )
                SoftDivider(startIndent = 46.dp)
                RowItem(
                    icon = Doodle.Receipt,
                    title = "关于麦穗记账",
                    value = "版本 7.7",
                    onClick = onOpenAbout
                )
            }
        }

        // ---------- 桌面小组件 ----------
        item {
            SheetCard(
                color = c.mustardSoft.copy(alpha = 0.55f),
                corner = 22.dp,
                tight = 6.dp,
                padding = 15.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = Doodle.Home, tint = c.rustDeep, size = 36.dp, background = c.card)
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "桌面小组件",
                            color = c.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "长按桌面空白处 → 小组件 → 麦穗记账",
                            color = c.inkSoft,
                            fontSize = 9.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "显示本周期还剩多少、进度和天数，右上角「＋」直接记一笔。",
                    color = c.inkSoft,
                    fontSize = 9.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // ---------- 页脚 ----------
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WheatMark(size = 14.dp, color = c.mustard)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "麦穗记账 · 只存在这台手机上",
                    color = c.inkFaint,
                    fontSize = 9.sp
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

// ---------- 组件 ----------

/**
 * 外观选项：一块**缩略页面**，不是「图标 + 文字」的按钮。
 * 三个选项并排，选中的那格换成金色软底 + 描边。
 *
 * 预览色是硬编码的 —— 它要展示的是「那个主题长什么样」，
 * 不能跟着当前主题走，否则夜间模式下「日间」那格也会变暗。
 */
@Composable
private fun ThemeSwatch(
    label: String,
    mode: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Craft.colors
    val shape = sheetShape(corner = 12, tight = 4)

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.mustardSoft else c.card)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) c.mustard else c.line,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ModePreview(mode = mode)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (selected) {
                DoodleIcon(Doodle.Check, size = 9.dp, color = c.rustDeep)
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = label,
                color = if (selected) c.rustDeep else c.inkSoft,
                fontSize = 9.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

/** 一小块缩略页面：底色 + 一条金色标题线 + 两条墨线。 */
@Composable
private fun ModePreview(mode: Int) {
    val lightBg = Color(0xFFFAF6EC)
    val lightLine = Color(0xFFE8DCC4)
    val darkBg = Color(0xFF2A2317)
    val darkLine = Color(0xFF52452F)

    @Composable
    fun page(bg: Color, line: Color, accent: Color, modifier: Modifier = Modifier) {
        Box(
            modifier = modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(bg)
                .padding(horizontal = 5.dp, vertical = 4.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(line)
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(line)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            // 预览框用主题线色：日间是浅褐线，夜间是深褐线，都不抢戏
            .border(1.dp, Craft.colors.line, RoundedCornerShape(6.dp))
    ) {
        when (mode) {
            Prefs.THEME_LIGHT -> page(
                lightBg, lightLine, Color(0xFFD9A441), Modifier.weight(1f)
            )

            Prefs.THEME_DARK -> page(
                darkBg, darkLine, Color(0xFFE8BE72), Modifier.weight(1f)
            )

            else -> {
                page(lightBg, lightLine, Color(0xFFD9A441), Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Craft.colors.line)
                )
                page(darkBg, darkLine, Color(0xFFE8BE72), Modifier.weight(1f))
            }
        }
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
    val c = Craft.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon = icon, tint = c.rustDeep, background = c.mustardSoft, size = 36.dp)
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = c.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = c.inkFaint,
                fontSize = 9.sp,
                maxLines = 1
            )
        }
        GhostPill(text = actionText, onClick = onAction, tint = c.rustDeep)
    }
}

/** 管理列表里的一行：图标 + 标题 + 右侧值 + 箭头。 */
@Composable
private fun RowItem(
    icon: Doodle,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    val c = Craft.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DoodleIcon(icon, size = 16.dp, color = c.inkSoft)
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = c.ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            color = c.inkFaint,
            fontSize = 9.sp,
            maxLines = 1
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(c.lineSoft),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(
                Doodle.Back,
                size = 9.dp,
                color = c.inkFaint,
                modifier = Modifier.rotate(180f)
            )
        }
    }
}

@Composable
private fun StartDayDialog(current: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val c = Craft.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "每月几号开始新周期？",
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column {
                Text(
                    text = "比如选 10，就是 10 号到次月 9 号为一个周期。",
                    color = c.inkFaint,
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
                                    .background(if (selected) c.mustard else c.paperDeep)
                                    .clickable { onPick(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$day",
                                    color = if (selected) c.ink else c.inkSoft,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        // 行不足 7 个时补空位，保持列宽一致
                        repeat(7 - rowDays.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "关闭", color = c.inkFaint)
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
    val c = Craft.colors
    var text by remember {
        mutableStateOf(if (currentCents > 0) Money.plain(currentCents).replace(",", "") else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "默认支出预算",
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column {
                Text(text = "之后每个新周期都先按这个数来", color = c.inkFaint, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) text = filtered
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("¥", color = c.inkFaint) },
                    placeholder = { Text("3000", color = c.inkFaint, fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.mustard,
                        unfocusedBorderColor = c.line,
                        focusedContainerColor = c.paperDeep,
                        unfocusedContainerColor = c.paperDeep,
                        cursorColor = c.rust
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(Money.parseInput(text) ?: 0L) }) {
                Text(text = "保存", color = c.rustDeep, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消", color = c.inkFaint)
            }
        }
    )
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = Craft.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.paper)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.dp, c.line, CircleShape)
                    .background(c.card)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                DoodleIcon(Doodle.Back, size = 16.dp, color = c.ink)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "关于",
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(Modifier.height(18.dp))

        SheetCard(corner = 26.dp, tight = 7.dp, padding = 18.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(sheetShape(corner = 15, tight = 5))
                        .background(c.mustardSoft),
                    contentAlignment = Alignment.Center
                ) {
                    WheatMark(size = 26.dp, color = c.mustard)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "麦穗记账",
                        color = c.ink,
                        fontFamily = HandFont,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(text = "版本 7.7", color = c.inkFaint, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "记每一笔，看一片田。收入 · 支出 · 历史 · 我的。",
                color = c.inkSoft,
                fontSize = 11.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(14.dp))
            SoftDivider()
            Spacer(Modifier.height(10.dp))
            AboutRow("数据", "只存在这台手机上")
            Spacer(Modifier.height(7.dp))
            AboutRow("备份", "暂未提供")
            Spacer(Modifier.height(7.dp))
            AboutRow("字体", "霞鹜文楷 Lite · SIL OFL")
            Spacer(Modifier.height(7.dp))
            AboutRow("图标", "Oreo Doodle Icons · MIT")
        }

        Spacer(Modifier.height(12.dp))
        SheetCard(
            color = c.mustardSoft.copy(alpha = 0.5f),
            corner = 20.dp,
            tight = 6.dp,
            padding = 15.dp
        ) {
            Eyebrow("固定支出", color = c.rustDeep)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "分三种：固定金额、金额浮动、按量缴费。" +
                    "按量缴费会按天分摊到你覆盖的每个周期，所以水电费也能看得准。",
                color = c.inkSoft,
                fontSize = 10.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    val c = Craft.colors
    Row {
        Text(text = label, color = c.inkFaint, fontSize = 10.sp)
        Spacer(Modifier.weight(1f))
        Text(text = value, color = c.inkSoft, fontSize = 10.sp)
    }
}
