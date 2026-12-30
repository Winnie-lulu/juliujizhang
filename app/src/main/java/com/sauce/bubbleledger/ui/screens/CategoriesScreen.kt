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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Category
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.CraftTopBar
import com.sauce.bubbleledger.ui.components.EmptyBlock
import androidx.compose.ui.graphics.Brush
import com.sauce.bubbleledger.ui.components.Eyebrow
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.SheetCard
import com.sauce.bubbleledger.ui.components.SoftDivider
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.PICKABLE_ICONS
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.categoryPalette
import com.sauce.bubbleledger.ui.theme.pillShape
import kotlinx.coroutines.delay
import androidx.compose.ui.text.input.TextFieldValue

/**
 * 分类管理。支出分类可设月预算（管「饭钱」这种同分类多笔），收入分类不设预算。
 *
 * 结构上从「一分类一张卡」改成**一页一张清单**：
 * 图标、名称、用量、预算用一条横线排开，加减项留在右侧，
 * 这样 10 个分类一屏能看完，不会被卡片间距切碎。
 */
@Composable
fun CategoriesScreen(
    state: UiState,
    onSaveCategory: (id: Long?, name: String, icon: String, color: Long, kind: TxKind, budgetCents: Long) -> Unit,
    onDeleteCategory: (id: Long, onResult: (Boolean, Int) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val c = Craft.colors
    var kind by remember { mutableStateOf(TxKind.EXPENSE) }
    var editorTarget by remember { mutableStateOf<Category?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }
    var justSaved by remember { mutableStateOf<String?>(null) }

    val list = if (kind == TxKind.EXPENSE) state.expenseCategories else state.incomeCategories
    // 用量看「最近一个账期」，不是历来的总数
    val totalRecords = state.cycleUsage.values.sumOf { it.count }

    LazyColumn(
        contentPadding = PaddingValues(start = Space.md, end = Space.md, top = 0.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ---------- 页头 ----------
        item {
            CraftTopBar(
                title = "分类",
                onBack = onBack,
                subtitle = "${list.size} 个 · 本周期共 $totalRecords 笔",
                modifier = Modifier.padding(horizontal = 0.dp),
                trailing = {
                    GhostPill(
                        text = "新建",
                        icon = Doodle.Plus,
                        onClick = {
                            editorTarget = null
                            showEditor = true
                        },
                        tint = c.rustDeep
                    )
                }
            )
        }

        // ---------- 支出 / 收入 切换 ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(pillShape())
                    .background(c.paperDeep)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                KindBtn("支出分类", kind == TxKind.EXPENSE, Modifier.weight(1f)) {
                    kind = TxKind.EXPENSE
                }
                KindBtn("收入分类", kind == TxKind.INCOME, Modifier.weight(1f)) {
                    kind = TxKind.INCOME
                }
            }
        }

        // ---------- 清单 ----------
        item {
            Spacer(Modifier.height(10.dp))
            if (list.isEmpty()) {
                SheetCard {
                    EmptyBlock(
                        icon = Doodle.Palette,
                        title = "这个类型还没有分类",
                        subtitle = "加一个，记账时才有地方放",
                        action = {
                            GhostPill(
                                text = "新建一个",
                                icon = Doodle.Plus,
                                onClick = {
                                    editorTarget = null
                                    showEditor = true
                                },
                                tint = c.ink
                            )
                        }
                    )
                }
            } else {
                SheetCard(corner = 22.dp, tight = 6.dp, padding = 6.dp) {
                    list.forEachIndexed { index, category ->
                        val usage = state.cycleUsage[category.id]
                        CategoryRow(
                            category = category,
                            usageText = buildString {
                                if (usage == null || usage.count == 0) {
                                    append("本周期还没用过")
                                } else {
                                    append("本周期 ${usage.count} 笔 · ${Money.pretty(usage.totalCents)}")
                                }
                            },
                            onEdit = {
                                editorTarget = category
                                showEditor = true
                            },
                            onDelete = { deleteTarget = category }
                        )
                        if (index < list.size - 1) SoftDivider(startIndent = 52.dp)
                    }
                }
            }
        }

        // ---------- 说明 ----------
        item {
            Spacer(Modifier.height(12.dp))
            SheetCard(
                color = c.mustardSoft.copy(alpha = 0.5f),
                corner = 18.dp,
                tight = 5.dp,
                padding = 13.dp
            ) {
                Eyebrow(
                    if (kind == TxKind.EXPENSE) "月预算怎么用" else "收入分类",
                    color = c.rustDeep
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (kind == TxKind.EXPENSE) {
                        "「吃饭」这种一个分类多笔的情况，给它设个月预算：多笔记账自动累计，" +
                            "超了就变红。删除有账单的分类只会隐藏，历史账单仍在。"
                    } else {
                        "收入分类不设预算。工资之外的钱，比如副业、稿费、利息，" +
                            "统一放「收入探索」也够用。"
                    },
                    color = c.inkSoft,
                    fontSize = 9.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }

    if (showEditor) {
        CategoryEditor(
            initial = editorTarget,
            kind = kind,
            onDismiss = { showEditor = false },
            onSave = { name, icon, color, budget ->
                onSaveCategory(editorTarget?.id, name, icon, color, kind, budget)
                showEditor = false
                // 明确告诉用户「存上了」：对话框一关就没别的反馈，
                // 会被误以为没保存
                justSaved = if (editorTarget == null) {
                    "已创建「$name」"
                } else {
                    "已保存「$name」"
                }
            }
        )
    }

    // 保存提示：盖在页面底部，3 秒后自己消失
    justSaved?.let { message ->
        LaunchedEffect(message) {
            delay(3000)
            justSaved = null
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .clip(pillShape())
                    .background(c.ink.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(
                    text = message,
                    color = c.paper,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    deleteTarget?.let { category ->
        val used = state.usage[category.id]?.count ?: 0
        ConfirmDialog(
            title = "删除「${category.name}」？",
            message = if (used > 0) {
                "这个分类下有 $used 笔账。删除后分类会隐藏，历史账单仍保留名称和金额。"
            } else {
                "这个分类还没有账单，删除后不可恢复。"
            },
            confirmText = "删除",
            onConfirm = {
                deleteTarget = null
                onDeleteCategory(category.id) { _, _ -> }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

/** 清单里的一行。 */
@Composable
private fun CategoryRow(
    category: Category,
    usageText: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = Craft.colors
    val tint = Color(category.color)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(
            icon = iconForCategory(category.name, category.icon),
            tint = tint,
            size = 34.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = category.name,
                    color = c.ink,
                    fontSize = 12.5f.sp,
                    fontWeight = FontWeight.Medium
                )
                if (category.monthlyBudgetCents > 0) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(pillShape())
                            .background(tint.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "月预算 ${Money.pretty(category.monthlyBudgetCents)}",
                            color = tint,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(text = usageText, color = c.inkFaint, fontSize = 9.sp)
        }
        ActionDot(icon = Doodle.Edit, onClick = onEdit)
        Spacer(Modifier.width(6.dp))
        ActionDot(icon = Doodle.Trash, onClick = onDelete, faint = true)
    }
}

@Composable
private fun ActionDot(icon: Doodle, onClick: () -> Unit, faint: Boolean = false) {
    val c = Craft.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon, size = 13.dp, color = if (faint) c.inkFaint else c.inkSoft)
    }
}

@Composable
private fun KindBtn(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = Craft.colors
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(pillShape())
            .background(if (selected) c.mustard else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) c.ink else c.inkSoft,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun CategoryEditor(
    initial: Category?,
    kind: TxKind,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, color: Long, budgetCents: Long) -> Unit
) {
    val c = Craft.colors
    var name by remember { mutableStateOf(TextFieldValue(initial?.name ?: "")) }
    var iconKey by remember {
        mutableStateOf(initial?.let { iconForCategory(it.name, it.icon).name } ?: Doodle.Food.name)
    }
    var color by remember {
        mutableStateOf(initial?.color ?: 0xFFC2654AL)
    }
    var budgetText by remember {
        mutableStateOf(
            initial?.monthlyBudgetCents?.takeIf { it > 0 }
                ?.let { Money.plain(it).replace(",", "") } ?: ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initial == null) {
                    if (kind == TxKind.EXPENSE) "新建支出分类" else "新建收入分类"
                } else {
                    "编辑分类"
                },
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("名称", fontSize = 11.sp) },
                    placeholder = { Text("食 / 奶茶", color = c.inkFaint, fontSize = 13.sp) },
                    shape = RoundedCornerShape(13.dp),
                    colors = editorColors()
                )

                if (kind == TxKind.EXPENSE) {
                    Spacer(Modifier.height(11.dp))
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.length <= 10) budgetText = filtered
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("每月预算（可选）", fontSize = 11.sp) },
                        prefix = { Text("¥", color = c.inkFaint) },
                        placeholder = { Text("比如吃饭 1500", color = c.inkFaint, fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(13.dp),
                        colors = editorColors()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "图标",
                    color = c.inkSoft,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                PICKABLE_ICONS.chunked(8).forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        rowIcons.forEach { icon ->
                            val selected = iconKey == icon.name
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(blockShape(10))
                                    .background(if (selected) c.mustard else c.paperDeep)
                                    .clickable { iconKey = icon.name },
                                contentAlignment = Alignment.Center
                            ) {
                                DoodleIcon(
                                    icon = icon,
                                    size = 16.dp,
                                    color = if (selected) c.ink else c.inkSoft
                                )
                            }
                        }
                        repeat(8 - rowIcons.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(5.dp))
                }

                Spacer(Modifier.height(7.dp))
                Text(
                    text = "颜色",
                    color = c.inkSoft,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categoryPalette().forEach { swatch ->
                        // 注意：不能用 swatch.value.toLong()。
                        // Color.value 是 64 位打包值（低 32 位是色彩空间 id，sRGB=0），
                        // 而 Color(Long) 只把低 32 位当 ARGB —— 存进去再读回来会变成全透明。
                        val swatchArgb = swatch.toArgb().toLong() and 0xFFFFFFFFL
                        val selected = (color and 0xFFFFFFFFL) == swatchArgb
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.dp, c.ink, CircleShape)
                                    } else Modifier
                                )
                                .clickable { color = swatchArgb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                DoodleIcon(Doodle.Check, size = 12.dp, color = Color.White)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val budget = Money.parseInput(budgetText) ?: 0L
                    onSave(name.text.take(12).trim(), iconKey, color, budget)
                },
                enabled = name.text.isNotBlank()
            ) {
                Text(
                    text = if (initial == null) "创建" else "保存",
                    color = if (name.text.isNotBlank()) c.rustDeep else c.inkFaint,
                    fontWeight = FontWeight.Bold
                )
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
private fun editorColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Craft.colors.mustard,
    unfocusedBorderColor = Craft.colors.line,
    focusedContainerColor = Craft.colors.paperDeep,
    unfocusedContainerColor = Craft.colors.paperDeep,
    cursorColor = Craft.colors.rust
)
