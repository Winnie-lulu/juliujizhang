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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.SavingsState
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.components.TopBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Ink

/**
 * 攒钱计划：用「水位」表达进度 —— 每个计划是一只杯子，水位到哪儿一目了然。
 * 比一根细进度条直观，也贴合「聚流」的水主题。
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
    var deleteTarget by remember { mutableStateOf<SavingsState?>(null) }
    var addTarget by remember { mutableStateOf<SavingsState?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(
            title = "攒钱计划",
            subtitle = "本周期 ${state.cycle.shortLabel}",
            onBack = onBack,
            trailing = { GhostPill(text = "新增", icon = Doodle.Plus, onClick = onAdd, tint = Ink.Primary) }
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { TotalCard(state) }

            if (state.savings.isEmpty()) {
                item {
                    EmptyGoalCard(onAdd)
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(Ink.PaperDeep)
                        .padding(13.dp)
                ) {
                    DoodleIcon(Doodle.Droplet, size = 14.dp, color = Ink.Mist)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "每存一笔点「存入」，累加到本周期。换周期重新算，不会混。",
                        color = Ink.Secondary,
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

/** 顶部汇总：所有计划的整体水位。 */
@Composable
private fun TotalCard(state: UiState) {
    val saved = state.savingsSaved
    val target = state.savingsTarget
    val ratio = if (target > 0) (saved.toFloat() / target).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2E6B7C), Color(0xFF3E8EA6))
                )
            )
            .padding(18.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "本周期已存",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${state.savingsDone}/${state.savings.size} 已达成",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 9.sp
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                text = Money.pretty(saved),
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp
            )
            if (target > 0) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "目标 ${Money.pretty(target)} · ${(ratio * 100).toInt()}%",
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(13.dp))
                // 水位条
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    if (ratio > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(9.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGoalCard(onAdd: () -> Unit) {
    PaperCard(padding = 20.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 空杯子
            Canvas(modifier = Modifier.size(52.dp)) {
                val u = size.minDimension / 24f
                val cup = Path().apply {
                    moveTo(5f * u, 5f * u)
                    lineTo(19f * u, 5f * u)
                    lineTo(17.2f * u, 20f * u)
                    lineTo(6.8f * u, 20f * u)
                    close()
                }
                drawPath(cup, Ink.Mist, style = Stroke(width = 1.6f * u, cap = StrokeCap.Round))
                drawLine(
                    Ink.Line, start = Offset(6.2f * u, 15f * u), end = Offset(17.8f * u, 15f * u),
                    strokeWidth = 1.4f * u, cap = StrokeCap.Round
                )
            }
            Spacer(Modifier.height(11.dp))
            Text(
                text = "还没有攒钱计划",
                color = Ink.Primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "比如：换电脑 5000、旅行 3000",
                color = Ink.Tertiary,
                fontSize = 10.sp
            )
            Spacer(Modifier.height(11.dp))
            GhostPill(text = "新建计划", icon = Doodle.Plus, onClick = onAdd, tint = Ink.Primary)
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
    val done = state.reached
    val waterColor = if (done) Ink.Good else Ink.Water

    PaperCard(padding = 15.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WaterCup(progress = state.progress, color = waterColor, size = 52.dp)
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = state.goal.name,
                        color = Ink.Primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (done) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Ink.GoodSoft)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "已达成",
                                color = Ink.Good,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = Money.pretty(state.savedCents),
                        color = waterColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "/ ${Money.pretty(state.goal.targetCents)}",
                        color = Ink.Tertiary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = buildString {
                        append("${(state.progress * 100).toInt()}%")
                        val left = state.goal.targetCents - state.savedCents
                        if (left > 0) append(" · 还差 ${Money.pretty(left)}")
                        else append(" · 多存 ${Money.pretty(-left)}")
                    },
                    color = Ink.Tertiary,
                    fontSize = 9.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 主操作：存入
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(waterColor.copy(alpha = 0.12f))
                    .clickable(onClick = onAddSaved)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoodleIcon(Doodle.Plus, size = 12.dp, color = waterColor)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "存入",
                    color = waterColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.weight(1f))
            IconBtn(Doodle.Edit, Ink.Secondary, onEdit)
            Spacer(Modifier.width(8.dp))
            IconBtn(Doodle.Trash, Ink.Tertiary, onDelete)
        }
    }
}

@Composable
private fun IconBtn(icon: Doodle, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Ink.PaperDeep)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon, size = 13.dp, color = tint)
    }
}

/** 一只杯子，里面按进度注水。 */
@Composable
fun WaterCup(progress: Float, color: Color, size: androidx.compose.ui.unit.Dp = 52.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val k = w / 24f
        val strokeW = 1.6f * k

        fun px(v: Float) = v * k
        fun py(v: Float) = v * (h / 24f)

        // 杯口椭圆（体现"杯子"而不是"梯形"）
        val rimRx = px(7.2f)
        val rimRy = py(1.5f)

        // 杯壁（左右两条斜线）
        val leftWall = Path().apply {
            moveTo(px(4.8f), py(4.6f))
            lineTo(px(6.9f), py(20.4f))
        }
        val rightWall = Path().apply {
            moveTo(px(19.2f), py(4.6f))
            lineTo(px(17.1f), py(20.4f))
        }
        // 杯底弧
        val bottom = Path().apply {
            moveTo(px(6.9f), py(20.4f))
            quadraticTo(px(12f), py(22.2f), px(17.1f), py(20.4f))
        }

        val bodyPen = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // ---- 水 ----
        val p = progress.coerceIn(0f, 1f)
        if (p > 0.005f) {
            // 水面所在 y
            val surfaceY = 20.2f - (20.2f - 5.0f) * p
            // 该高度杯子内壁的半宽（线性插值 4.8..6.9 之间的壁）
            val t = ((surfaceY - 4.6f) / (20.4f - 4.6f)).coerceIn(0f, 1f)
            val halfW = 7.2f - t * (7.2f - 5.2f)

            val waterBody = Path().apply {
                moveTo(px(12f - halfW * 0.98f), py(surfaceY))
                lineTo(px(12f + halfW * 0.98f), py(surfaceY))
                lineTo(px(17.1f - 0.5f), py(20.4f))
                quadraticTo(px(12f), py(22.0f), px(6.9f + 0.5f), py(20.4f))
                close()
            }
            drawPath(waterBody, color.copy(alpha = 0.34f))

            // 水面椭圆
            drawOval(
                color = color.copy(alpha = 0.30f),
                topLeft = Offset(px(12f - halfW), py(surfaceY) - py(1.1f)),
                size = Size(px(halfW * 2f), py(2.2f))
            )
            // 水面前沿弧（高光）
            val surfaceArc = Path().apply {
                moveTo(px(12f - halfW), py(surfaceY))
                quadraticTo(px(12f), py(surfaceY + 1.1f), px(12f + halfW), py(surfaceY))
            }
            drawPath(surfaceArc, color, style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round))
        } else {
            // 空杯：底上画一点水痕波纹，避免像垃圾桶
            val hint = Path().apply {
                moveTo(px(8.4f), py(18.2f))
                quadraticTo(px(12f), py(19.6f), px(15.6f), py(18.2f))
            }
            drawPath(
                hint,
                color.copy(alpha = 0.35f),
                style = Stroke(width = strokeW * 0.8f, cap = StrokeCap.Round)
            )
        }

        // ---- 杯体轮廓 ----
        drawPath(leftWall, Ink.Primary.copy(alpha = 0.6f), style = bodyPen)
        drawPath(rightWall, Ink.Primary.copy(alpha = 0.6f), style = bodyPen)
        drawPath(bottom, Ink.Primary.copy(alpha = 0.6f), style = bodyPen)

        // 杯口椭圆（后半弧淡、前半弧实）
        drawOval(
            color = Ink.Primary.copy(alpha = 0.6f),
            topLeft = Offset(px(12f) - rimRx, py(4.6f) - rimRy),
            size = Size(rimRx * 2f, rimRy * 2f),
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
    var text by remember {
        mutableStateOf(if (currentCents > 0) Money.plain(currentCents).replace(",", "") else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(text = title, color = Ink.Primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(text = hint, color = Ink.Tertiary, fontSize = 10.sp)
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
                    placeholder = { Text("0.00", color = Ink.Tertiary, fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Ink.Water,
                        unfocusedBorderColor = Ink.Line,
                        focusedContainerColor = Ink.PaperDeep,
                        unfocusedContainerColor = Ink.PaperDeep,
                        cursorColor = Ink.Water
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(Money.parseInput(text) ?: 0L) }) {
                Text(text = "存入", color = Ink.Water, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消", color = Ink.Tertiary)
            }
        }
    )
}

/** 攒钱计划的增删改。 */
@Composable
fun SavingsEditScreen(
    initialName: String,
    initialTargetCents: Long,
    isNew: Boolean,
    onSave: (name: String, targetCents: Long, active: Boolean) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var target by remember {
        mutableStateOf(
            if (initialTargetCents > 0) Money.plain(initialTargetCents).replace(",", "") else ""
        )
    }
    val canSave = name.isNotBlank() && (Money.parseInput(target) ?: 0L) > 0

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(
            title = if (isNew) "新建攒钱计划" else "编辑攒钱计划",
            subtitle = "设个目标，一点点注满",
            onBack = onBack
        )
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = "计划名称",
                color = Ink.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
            )
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 16) name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("换电脑 / 旅行 / 应急金", color = Ink.Tertiary, fontSize = 13.sp) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ink.Water,
                    unfocusedBorderColor = Ink.Line,
                    focusedContainerColor = Ink.Card,
                    unfocusedContainerColor = Ink.Card,
                    cursorColor = Ink.Water
                )
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "目标金额",
                color = Ink.Secondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
            )
            OutlinedTextField(
                value = target,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it == '.' }
                    if (filtered.length <= 10) target = filtered
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                prefix = { Text("¥", color = Ink.Tertiary) },
                placeholder = { Text("5000", color = Ink.Tertiary, fontSize = 13.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ink.Water,
                    unfocusedBorderColor = Ink.Line,
                    focusedContainerColor = Ink.Card,
                    unfocusedContainerColor = Ink.Card,
                    cursorColor = Ink.Water
                )
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "取消", color = Ink.Secondary, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (canSave) Ink.Water else Ink.Line)
                        .clickable(enabled = canSave) {
                            onSave(name.trim(), Money.parseInput(target) ?: 0L, true)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isNew) "创建" else "保存",
                        color = if (canSave) Color.White else Ink.Tertiary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
