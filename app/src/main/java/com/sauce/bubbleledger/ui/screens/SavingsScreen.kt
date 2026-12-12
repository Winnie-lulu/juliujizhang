package com.sauce.bubbleledger.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.SavingsMode
import com.sauce.bubbleledger.data.SavingsState
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.CraftBar
import com.sauce.bubbleledger.ui.components.CraftTopBar
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.SolidPill
import com.sauce.bubbleledger.ui.components.CraftDialog as ConfirmDialog
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape
import androidx.compose.ui.text.input.TextFieldValue

/**
 * 攒钱计划：水位杯表达进度。
 * 用深色 hero 卡承接「攒」的情绪重量，下方每个计划是一张纸片。
 */
@Composable
fun SavingsScreen(
    state: UiState,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onSetSaved: (SavingsState) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val c = Craft.colors
    var deleteTarget by remember { mutableStateOf<SavingsState?>(null) }
    var addTarget by remember { mutableStateOf<SavingsState?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(c.paper)) {
        CraftTopBar(
            title = "攒钱计划",
            subtitle = "本周期 ${state.cycle.shortLabel}",
            onBack = onBack,
            trailing = {
                GhostPill("新增", onAdd, icon = Doodle.Plus, tint = c.ink)
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(start = Space.md, end = Space.md, top = Space.xs, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(Space.sm)
        ) {
            item { TotalCard(state) }

            if (state.savings.isEmpty()) {
                item {
                    SheetCard(elevated = true, alt = true) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = Space.md),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DoodleIcon(Doodle.Piggy, size = 40.dp, color = c.inkFaint)
                            Spacer(Modifier.height(Space.xs))
                            Text(
                                text = "还没有攒钱计划",
                                color = c.ink,
                                fontFamily = HandFont,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "比如：换电脑 5000、旅行 3000",
                                color = c.inkFaint,
                                fontSize = 11.sp
                            )
                            Spacer(Modifier.height(Space.sm))
                            GhostPill("新建计划", onAdd, icon = Doodle.Plus, tint = c.ink)
                        }
                    }
                }
            } else {
                items(state.savings, key = { it.goal.id }) { s ->
                    GoalCard(
                        state = s,
                        onAddSaved = { addTarget = s },
                        onEdit = { onEdit(s.goal.id) },
                        onDelete = { deleteTarget = s }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(blockShape(14))
                        .background(c.paperDeep)
                        .padding(13.dp)
                ) {
                    DoodleIcon(Doodle.Droplet, size = 13.dp, color = c.slate)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "每存一笔点「存入」。攒够目标按累计算，每月存按本周期算。",
                        color = c.inkSoft,
                        fontSize = 10.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    deleteTarget?.let { s ->
        ConfirmDialog(
            title = "删除「${s.goal.name}」？",
            message = "之前的存入记录会一起清掉。",
            confirmText = "删除",
            onConfirm = {
                onDelete(s.goal.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }

    addTarget?.let { target ->
        SaveAmountDialog(
            title = "存入「${target.goal.name}」",
            hint = "这次存多少，会累加到本周期",
            currentCents = 0L,
            onDismiss = { addTarget = null },
            onConfirm = { cents ->
                onSetSaved(target.copy(savedCents = target.savedCents + cents))
                addTarget = null
            }
        )
    }
}

/** 顶部汇总：深墨底 + 金色水位条，是页面情绪最重的一块。 */
@Composable
private fun TotalCard(state: UiState) {
    val c = Craft.colors
    val saved = state.savingsSaved
    val target = state.savingsTarget
    val ratio = if (target > 0) (saved.toFloat() / target).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(sheetShape(corner = 26, tight = 8))
            .background(
                Brush.linearGradient(
                    listOf(c.mustardSoft, c.card)
                )
            )
            .border(1.dp, c.mustard.copy(alpha = 0.35f), sheetShape(corner = 26, tight = 8))
            .padding(18.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "已存总额",
                    color = c.inkSoft,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${state.savingsDone} / ${state.savings.size} 已达成",
                    color = c.rustDeep,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = Money.pretty(saved),
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 38.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-1.2).sp
            )
            if (target > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "目标 ${Money.pretty(target)} · ${(ratio * 100).toInt()}%",
                    color = c.inkSoft,
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(c.card.copy(alpha = 0.8f))
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(listOf(c.mustard, c.rust))
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalCard(
    state: SavingsState,
    onAddSaved: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Craft.colors
    val done = state.reached
    val accent = if (done) c.olive else c.mustard
    val monthly = state.goal.mode == SavingsMode.MONTHLY
    val target = state.goal.targetCents

    SheetCard(padding = 15.dp, elevated = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WaterCup(progress = state.progress, color = accent, size = 54.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.goal.name,
                        color = c.ink,
                        fontFamily = HandFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    // 类型标：一眼分出「攒够为止」还是「每月固定存」
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(pillShape())
                            .background(if (monthly) c.mustardSoft else c.paperDeep)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (monthly) "每月" else "目标",
                            color = if (monthly) c.mustard else c.inkFaint,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (done) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(pillShape())
                                .background(c.oliveSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (monthly) "本期达标" else "达成",
                                color = c.oliveDeep,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Money.pretty(state.effectiveSavedCents),
                        color = accent,
                        style = MoneyStyle.copy(fontSize = 20.sp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "/ ${Money.pretty(target)}",
                        color = c.inkFaint,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = buildString {
                        if (monthly) append("本周期 ")
                        append("${(state.progress * 100).toInt()}%")
                        val left = target - state.effectiveSavedCents
                        if (left > 0) append(" · 还差 ${Money.pretty(left)}")
                        else append(" · 多存 ${Money.pretty(-left)}")
                    },
                    color = c.inkFaint,
                    fontSize = 9.sp
                )
                // 每月存：本周期会清零，所以再给一行「一共存了多少」，
                // 否则用户会觉得上个月的钱凭空消失了。
                // 攒够目标本身就是累计口径，不需要再补一行。
                if (monthly && state.totalSavedCents > 0) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "累计已存 ${Money.pretty(state.totalSavedCents)}",
                        color = c.mustard,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(13.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(pillShape())
                    .background(accent.copy(alpha = 0.13f))
                    .clickable(onClick = onAddSaved)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoodleIcon(Doodle.Plus, size = 11.dp, color = accent)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "存入",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.weight(1f))
            SmallIconBtn(Doodle.Edit, c.inkSoft, onEdit)
            Spacer(Modifier.width(7.dp))
            SmallIconBtn(Doodle.Trash, c.inkFaint, onDelete)
        }
    }
}

@Composable
private fun SmallIconBtn(icon: Doodle, tint: Color, onClick: () -> Unit) {
    val c = Craft.colors
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(c.paperDeep)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon, size = 12.dp, color = tint)
    }
}

/** 一只杯子，里面按进度注水。 */
@Composable
fun WaterCup(progress: Float, color: Color, size: androidx.compose.ui.unit.Dp = 52.dp) {
    val c = Craft.colors
    val inkColor = c.ink.copy(alpha = 0.55f)
    val rimColor = c.line

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val k = w / 24f
        val strokeW = 1.55f * k

        fun px(v: Float) = v * k
        fun py(v: Float) = v * (h / 24f)

        val bodyPen = Stroke(width = strokeW, cap = StrokeCap.Round)

        val p = progress.coerceIn(0f, 1f)
        if (p > 0.005f) {
            val surfaceY = 20.2f - (20.2f - 5.0f) * p
            val t = ((surfaceY - 4.6f) / (20.4f - 4.6f)).coerceIn(0f, 1f)
            val halfW = 7.2f - t * (7.2f - 5.2f)

            val waterBody = Path().apply {
                moveTo(px(12f - halfW * 0.98f), py(surfaceY))
                lineTo(px(12f + halfW * 0.98f), py(surfaceY))
                lineTo(px(17.1f - 0.5f), py(20.4f))
                quadraticTo(px(12f), py(22.0f), px(6.9f + 0.5f), py(20.4f))
                close()
            }
            drawPath(waterBody, color.copy(alpha = 0.30f))

            drawOval(
                color = color.copy(alpha = 0.26f),
                topLeft = Offset(px(12f - halfW), py(surfaceY) - py(1.1f)),
                size = androidx.compose.ui.geometry.Size(px(halfW * 2f), py(2.2f))
            )
            val surfaceArc = Path().apply {
                moveTo(px(12f - halfW), py(surfaceY))
                quadraticTo(px(12f), py(surfaceY + 1.1f), px(12f + halfW), py(surfaceY))
            }
            drawPath(surfaceArc, color, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round))
        } else {
            val hint = Path().apply {
                moveTo(px(8.4f), py(18.2f))
                quadraticTo(px(12f), py(19.6f), px(15.6f), py(18.2f))
            }
            drawPath(
                hint, color.copy(alpha = 0.30f),
                style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
            )
        }

        // 杯壁
        val leftWall = Path().apply {
            moveTo(px(4.8f), py(4.6f)); lineTo(px(6.9f), py(20.4f))
        }
        val rightWall = Path().apply {
            moveTo(px(19.2f), py(4.6f)); lineTo(px(17.1f), py(20.4f))
        }
        val bottom = Path().apply {
            moveTo(px(6.9f), py(20.4f))
            quadraticTo(px(12f), py(22.2f), px(17.1f), py(20.4f))
        }
        drawPath(leftWall, inkColor, style = bodyPen)
        drawPath(rightWall, inkColor, style = bodyPen)
        drawPath(bottom, inkColor, style = bodyPen)

        // 杯口椭圆
        val rimRx = px(7.2f)
        val rimRy = py(1.5f)
        drawOval(
            color = if (p > 0.005f) inkColor else rimColor,
            topLeft = Offset(px(12f) - rimRx, py(4.6f) - rimRy),
            size = androidx.compose.ui.geometry.Size(rimRx * 2f, rimRy * 2f),
            style = bodyPen
        )
    }
}

@Composable
private fun SaveAmountDialog(
    title: String,
    hint: String,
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
        shape = sheetShape(),
        title = {
            Text(
                text = title,
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column {
                Text(text = hint, color = c.inkFaint, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) text = filtered
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("¥", color = c.inkFaint, fontFamily = HandFont) },
                    placeholder = { Text("0.00", color = c.inkFaint, fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = blockShape(12),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.ink,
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
                Text(text = "存入", color = c.rust, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消", color = c.inkFaint)
            }
        }
    )
}

/** 攒钱计划的增删改。 */
@Composable
fun SavingsEditScreen(
    initialName: String,
    initialTargetCents: Long,
    initialMode: SavingsMode,
    isNew: Boolean,
    onSave: (name: String, targetCents: Long, mode: SavingsMode, active: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val c = Craft.colors
    var name by remember { mutableStateOf(TextFieldValue(initialName)) }
    var mode by remember { mutableStateOf(initialMode) }
    var target by remember {
        mutableStateOf(
            if (initialTargetCents > 0) Money.plain(initialTargetCents).replace(",", "") else ""
        )
    }
    val canSave = name.text.isNotBlank() && (Money.parseInput(target) ?: 0L) > 0

    Column(modifier = Modifier.fillMaxSize().background(c.paper)) {
        CraftTopBar(
            title = if (isNew) "新建攒钱计划" else "编辑计划",
            subtitle = if (mode == SavingsMode.MONTHLY) "每期存一点，水攒成河" else "设个目标，一点点注满",
            onBack = onBack
        )
        Column(modifier = Modifier.padding(horizontal = Space.md)) {
            Eyebrow("计划名称")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = HandFont,
                    fontSize = 16.sp
                ),
                placeholder = {
                    Text("换电脑 / 旅行 / 应急金", color = c.inkFaint, fontSize = 13.sp)
                },
                shape = blockShape(13),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.ink,
                    unfocusedBorderColor = c.line,
                    focusedContainerColor = c.card,
                    unfocusedContainerColor = c.card,
                    cursorColor = c.rust
                )
            )
            Spacer(Modifier.height(Space.md))

            // 类型：攒够目标（一次性） / 每月存（长期重复）
            Eyebrow("类型")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                SolidPill(
                    text = "攒够目标",
                    selected = mode == SavingsMode.TARGET,
                    onClick = { mode = SavingsMode.TARGET }
                )
                SolidPill(
                    text = "每月存",
                    selected = mode == SavingsMode.MONTHLY,
                    onClick = { mode = SavingsMode.MONTHLY }
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (mode == SavingsMode.MONTHLY) {
                    "每个周期存固定金额，换周期重新算，累计金额会一直保留。"
                } else {
                    "存到目标金额就算完成，适合换电脑、旅行这种一次性的。"
                },
                color = c.inkFaint,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(Space.md))

            Eyebrow(if (mode == SavingsMode.MONTHLY) "每个周期存多少" else "目标金额")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = target,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it == '.' }
                    if (filtered.length <= 10) target = filtered
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = HandFont,
                    fontSize = 20.sp
                ),
                prefix = { Text("¥", color = c.inkFaint, fontFamily = HandFont) },
                placeholder = {
                    Text(
                        if (mode == SavingsMode.MONTHLY) "500" else "5000",
                        color = c.inkFaint,
                        fontSize = 14.sp
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = blockShape(13),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.ink,
                    unfocusedBorderColor = c.line,
                    focusedContainerColor = c.card,
                    unfocusedContainerColor = c.card,
                    cursorColor = c.rust
                )
            )
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(pillShape())
                        .border(1.dp, c.line, pillShape())
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "取消", color = c.inkSoft, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(pillShape())
                        .background(if (canSave) c.ink else c.line)
                        .clickable(enabled = canSave) {
                            onSave(
                                name.text.take(20).trim(),
                                Money.parseInput(target) ?: 0L,
                                mode,
                                true
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isNew) "创建" else "保存",
                        color = if (canSave) c.paper else c.inkFaint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
