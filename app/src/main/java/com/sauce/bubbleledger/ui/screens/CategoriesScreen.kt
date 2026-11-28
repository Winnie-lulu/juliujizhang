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
import com.sauce.bubbleledger.data.Category
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.UiState
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.GhostPill
import com.sauce.bubbleledger.ui.components.IconTile
import com.sauce.bubbleledger.ui.components.PaperCard
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.PICKABLE_ICONS
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.CATEGORY_PALETTE
import com.sauce.bubbleledger.ui.theme.Ink

/**
 * 分类管理。支出分类可设月预算（管「饭钱」这种同分类多笔），收入分类不设预算。
 */
@Composable
fun CategoriesScreen(
    state: UiState,
    onSaveCategory: (id: Long?, name: String, icon: String, color: Long, kind: TxKind, budgetCents: Long) -> Unit,
    onDeleteCategory: (id: Long, onResult: (Boolean, Int) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var kind by remember { mutableStateOf(TxKind.EXPENSE) }
    var editorTarget by remember { mutableStateOf<Category?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

    val list = if (kind == TxKind.EXPENSE) state.expenseCategories else state.incomeCategories
    val totalRecords = state.usage.values.sumOf { it.count }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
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
                        text = "分类",
                        color = Ink.Primary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "${list.size} 个 · 共 $totalRecords 笔",
                        color = Ink.Tertiary,
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                GhostPill(
                    text = "新建",
                    icon = Doodle.Plus,
                    onClick = {
                        editorTarget = null
                        showEditor = true
                    },
                    tint = Ink.Primary
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ink.Card)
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

        if (list.isEmpty()) {
            item {
                PaperCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DoodleIcon(Doodle.Palette, size = 24.dp, color = Ink.Tertiary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "这个类型还没有分类",
                            color = Ink.Secondary,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(9.dp))
                        GhostPill(
                            text = "新建一个",
                            icon = Doodle.Plus,
                            onClick = {
                                editorTarget = null
                                showEditor = true
                            },
                            tint = Ink.Primary
                        )
                    }
                }
            }
        } else {
            items(list, key = { it.id }) { category ->
                val usage = state.usage[category.id]
                val tint = Color(category.color)
                PaperCard(padding = 12.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(
                            icon = iconForCategory(category.name, category.icon),
                            tint = tint,
                            size = 38.dp,
                            corner = 12.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.name,
                                color = Ink.Primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    if (usage == null || usage.count == 0) {
                                        append("还没用过")
                                    } else {
                                        append("${usage.count} 笔 · ${Money.pretty(usage.totalCents)}")
                                    }
                                    if (category.monthlyBudgetCents > 0) {
                                        append(" · 月预算 ${Money.pretty(category.monthlyBudgetCents)}")
                                    }
                                },
                                color = Ink.Tertiary,
                                fontSize = 9.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Ink.PaperDeep)
                                .clickable {
                                    editorTarget = category
                                    showEditor = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            DoodleIcon(Doodle.Edit, size = 13.dp, color = Ink.Secondary)
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Ink.PaperDeep)
                                .clickable { deleteTarget = category },
                            contentAlignment = Alignment.Center
                        ) {
                            DoodleIcon(Doodle.Trash, size = 13.dp, color = Ink.Tertiary)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (kind == TxKind.EXPENSE) {
                    "月预算适合「吃饭」这种一个分类多笔的情况：设个数，多笔记账自动累计。" +
                        "删除有账单的分类时它会被隐藏，历史账单不会丢。"
                } else {
                    "收入分类不设预算。AI 小说、公众号这类探索收入可以放「收入探索」。"
                },
                color = Ink.Tertiary,
                fontSize = 9.sp,
                lineHeight = 15.sp
            )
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
            }
        )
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

@Composable
private fun KindBtn(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Ink.Primary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else Ink.Secondary,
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
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var iconKey by remember {
        mutableStateOf(initial?.let { iconForCategory(it.name, it.icon).name } ?: Doodle.Food.name)
    }
    var color by remember {
        mutableStateOf(initial?.color ?: CATEGORY_PALETTE.first().value.toLong())
    }
    var budgetText by remember {
        mutableStateOf(
            initial?.monthlyBudgetCents?.takeIf { it > 0 }
                ?.let { Money.plain(it).replace(",", "") } ?: ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = if (initial == null) {
                    if (kind == TxKind.EXPENSE) "新建支出分类" else "新建收入分类"
                } else {
                    "编辑分类"
                },
                color = Ink.Primary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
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
                    onValueChange = { if (it.length <= 8) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("名称", fontSize = 11.sp) },
                    placeholder = { Text("食 / 奶茶", color = Ink.Tertiary, fontSize = 13.sp) },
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
                        prefix = { Text("¥", color = Ink.Tertiary) },
                        placeholder = { Text("比如吃饭 1500", color = Ink.Tertiary, fontSize = 12.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(13.dp),
                        colors = editorColors()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "图标",
                    color = Ink.Secondary,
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Ink.Primary else Ink.PaperDeep)
                                    .clickable { iconKey = icon.name },
                                contentAlignment = Alignment.Center
                            ) {
                                DoodleIcon(
                                    icon = icon,
                                    size = 16.dp,
                                    color = if (selected) Color.White else Ink.Secondary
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
                    color = Ink.Secondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CATEGORY_PALETTE.forEach { c ->
                        val selected = color == c.value.toLong()
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, Ink.Primary, CircleShape)
                                    } else Modifier
                                )
                                .clickable { color = c.value.toLong() },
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
                    onSave(name.trim(), iconKey, color, budget)
                },
                enabled = name.isNotBlank()
            ) {
                Text(
                    text = if (initial == null) "创建" else "保存",
                    color = if (name.isNotBlank()) Ink.Primary else Ink.Tertiary,
                    fontWeight = FontWeight.Bold
                )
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
private fun editorColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink.Primary,
    unfocusedBorderColor = Ink.Line,
    focusedContainerColor = Ink.PaperDeep,
    unfocusedContainerColor = Ink.PaperDeep,
    cursorColor = Ink.Primary
)
