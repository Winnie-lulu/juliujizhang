package com.sauce.bubbleledger.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.components.ConfirmDialog
import com.sauce.bubbleledger.ui.components.PrimaryButton
import com.sauce.bubbleledger.ui.components.TopBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.iconForCategory
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate
import java.util.Calendar

@Composable
fun AddRecordScreen(
    vm: LedgerViewModel,
    recordId: Long?,
    initialKind: TxKind,
    onBack: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var kind by rememberSaveable { mutableStateOf(initialKind) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var categoryId by rememberSaveable { mutableStateOf(0L) }
    var dateMillis by rememberSaveable { mutableStateOf(System.currentTimeMillis()) }
    var tag by rememberSaveable { mutableStateOf(ExpenseTag.VARIABLE) }
    var loaded by rememberSaveable { mutableStateOf(recordId == null) }
    var showDelete by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }

    val categories = state.categoriesFor(kind)

    LaunchedEffect(recordId) {
        if (recordId != null && !loaded) {
            vm.loadRecord(recordId)?.let { record ->
                amountText = formatAmountForEdit(record.amountCents)
                note = record.note
                categoryId = record.categoryId
                dateMillis = record.createdAt
                kind = record.kind
                tag = record.tag
            }
            loaded = true
        }
    }

    // 切换收入/支出后，分类要跟着换
    LaunchedEffect(kind, categories) {
        if (loaded && categories.none { it.id == categoryId }) {
            categoryId = categories.firstOrNull()?.id ?: 0L
        }
    }

    val amountCents = Money.parseInput(amountText)
    val canSave = amountCents != null && categoryId != 0L
    val today = LocalDate.now()
    val dateLabel = Money.dayLabel(CycleMath.localDate(dateMillis), today) +
        " " + Money.timeLabel(dateMillis)

    fun openDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    timeInMillis = dateMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                dateMillis = picked.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(
            title = when {
                recordId != null -> "改一笔"
                kind == TxKind.INCOME -> "记收入"
                else -> "记支出"
            },
            onBack = onBack,
            trailing = {
                if (recordId != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.dp, Ink.Line, CircleShape)
                            .background(Ink.Card)
                            .clickable { showDelete = true },
                        contentAlignment = Alignment.Center
                    ) {
                        DoodleIcon(Doodle.Trash, size = 15.dp, color = Ink.Tertiary)
                    }
                }
            }
        )

        // 收入 / 支出 切换（新记录时才显示）
        if (recordId == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Ink.Card)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                KindTab("支出", kind == TxKind.EXPENSE, Modifier.weight(1f)) {
                    kind = TxKind.EXPENSE
                }
                KindTab("收入", kind == TxKind.INCOME, Modifier.weight(1f)) {
                    kind = TxKind.INCOME
                }
            }
        }

        // 金额
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (kind == TxKind.INCOME) "+¥" else "¥",
                    color = if (kind == TxKind.INCOME) Ink.Good else Ink.Tertiary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 7.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = amountText.ifEmpty { "0.00" },
                    color = if (amountText.isEmpty()) Ink.Tertiary else Ink.Primary,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1.2).sp,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                CircleChip(
                    icon = Doodle.Calendar,
                    text = dateLabel,
                    onClick = { openDatePicker() }
                )
                CircleChip(text = "昨天", onClick = {
                    dateMillis = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_MONTH, -1)
                    }.timeInMillis
                }, muted = true)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 支出标签：固定 / 非固定
            if (kind == TxKind.EXPENSE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "类型", color = Ink.Secondary, fontSize = 10.sp)
                    Spacer(Modifier.width(8.dp))
                    TagChip(
                        text = "非固定",
                        selected = tag == ExpenseTag.VARIABLE,
                        tint = Ink.Coral
                    ) { tag = ExpenseTag.VARIABLE }
                    Spacer(Modifier.width(6.dp))
                    TagChip(
                        text = "固定",
                        selected = tag == ExpenseTag.FIXED,
                        tint = Ink.Sage
                    ) { tag = ExpenseTag.FIXED }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (kind == TxKind.INCOME) "收入类型" else "分类",
                    color = Ink.Secondary,
                    fontSize = 10.sp
                )
                Spacer(Modifier.weight(1f))
                Text(text = "在「分类」里可增删", color = Ink.Tertiary, fontSize = 9.sp)
            }

            if (categories.isEmpty()) {
                PaperlessHint("还没有分类，去「我的 → 分类」添加")
            } else {
                categories.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowItems.forEach { category ->
                            CategoryTile(
                                category = category,
                                selected = category.id == categoryId,
                                onClick = { categoryId = category.id },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ink.Card)
                    .border(1.dp, Ink.Line, RoundedCornerShape(14.dp))
                    .clickable { showNoteDialog = true }
                    .padding(horizontal = 13.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DoodleIcon(Doodle.Edit, size = 13.dp, color = Ink.Tertiary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = note.ifBlank { "备注（可选）" },
                    color = if (note.isBlank()) Ink.Tertiary else Ink.Primary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (note.isNotBlank()) {
                    Text(
                        text = "清空",
                        color = Ink.Secondary,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { note = "" }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(Ink.Card)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
        ) {
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫")
            )
            keys.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowKeys.forEach { key ->
                        KeypadKey(
                            label = key,
                            modifier = Modifier.weight(1f),
                            isBackspace = key == "⌫",
                            onClick = { amountText = appendKey(amountText, key) }
                        )
                    }
                }
                Spacer(Modifier.height(7.dp))
            }
            PrimaryButton(
                text = if (recordId == null) "保存" else "保存修改",
                icon = Doodle.Check,
                onClick = {
                    val cents = Money.parseInput(amountText)
                    if (cents == null) return@PrimaryButton
                    vm.saveRecord(
                        id = recordId,
                        amountCents = cents,
                        categoryId = categoryId,
                        note = note.trim(),
                        createdAt = dateMillis,
                        kind = kind,
                        tag = if (kind == TxKind.INCOME) ExpenseTag.VARIABLE else tag,
                        spreadStart = null,
                        spreadEnd = null,
                        onSaved = onBack
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = canSave
            )
        }
    }

    if (showNoteDialog) {
        NoteDialog(
            initial = note,
            onDismiss = { showNoteDialog = false },
            onConfirm = { value ->
                note = value
                showNoteDialog = false
            }
        )
    }

    if (showDelete && recordId != null) {
        ConfirmDialog(
            title = "删掉这笔？",
            message = "删掉之后就找不回来了。",
            confirmText = "删除",
            onConfirm = {
                showDelete = false
                vm.deleteRecord(recordId) { onBack() }
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun KindTab(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Ink.Primary else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else Ink.Secondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun TagChip(text: String, selected: Boolean, tint: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) tint.copy(alpha = 0.18f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, tint.copy(alpha = 0.5f), CircleShape)
                else Modifier.border(1.dp, Ink.Line, CircleShape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) tint else Ink.Tertiary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun CircleChip(
    text: String,
    onClick: () -> Unit,
    icon: Doodle? = null,
    muted: Boolean = false
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Ink.Card)
            .border(1.dp, Ink.Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            DoodleIcon(icon, size = 12.dp, color = Ink.Secondary)
            Spacer(Modifier.width(5.dp))
        }
        Text(text = text, color = if (muted) Ink.Tertiary else Ink.Secondary, fontSize = 11.sp)
    }
}

@Composable
private fun PaperlessHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ink.Card)
            .border(1.dp, Ink.Line, RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = Ink.Tertiary, fontSize = 11.sp)
    }
}

@Composable
private fun CategoryTile(
    category: com.sauce.bubbleledger.data.Category,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = iconForCategory(category.name, category.icon)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) Ink.Primary else Ink.PaperDeep),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(
                icon = icon,
                size = 21.dp,
                color = if (selected) Color.White else Ink.Secondary
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.name,
            color = if (selected) Ink.Primary else Ink.Secondary,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun KeypadKey(
    label: String,
    modifier: Modifier = Modifier,
    isBackspace: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (isBackspace) Ink.PaperDeep else Ink.Card)
            .then(
                if (isBackspace) Modifier
                else Modifier.border(1.dp, Ink.Line, RoundedCornerShape(13.dp))
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isBackspace) {
            DoodleIcon(Doodle.Back, size = 17.dp, color = Ink.Secondary)
        } else {
            Text(
                text = label,
                color = Ink.Primary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun NoteDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(text = "备注", color = Ink.Primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 40) text = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text("奶茶、地铁、和朋友吃饭…", color = Ink.Tertiary, fontSize = 12.sp)
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ink.Primary,
                    unfocusedBorderColor = Ink.Line,
                    focusedContainerColor = Ink.PaperDeep,
                    unfocusedContainerColor = Ink.PaperDeep,
                    cursorColor = Ink.Primary
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }) {
                Text(text = "好", color = Ink.Primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "取消", color = Ink.Tertiary)
            }
        }
    )
}

internal fun appendKey(current: String, key: String): String {
    return when (key) {
        "⌫" -> current.dropLast(1)
        "." -> when {
            current.contains(".") -> current
            current.isEmpty() -> "0."
            else -> "$current."
        }
        else -> {
            val dotIndex = current.indexOf('.')
            if (dotIndex >= 0 && current.length - dotIndex > 2) return current
            if (dotIndex < 0 && current.length >= 7) return current
            if (current == "0") key else current + key
        }
    }
}

private fun formatAmountForEdit(cents: Long): String {
    val text = String.format(java.util.Locale.US, "%.2f", cents / 100.0)
    return text.trimEnd('0').trimEnd('.')
}
