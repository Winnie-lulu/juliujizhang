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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.components.PrimaryButton
import com.sauce.bubbleledger.ui.components.TopBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.icons.PICKABLE_ICONS
import com.sauce.bubbleledger.ui.icons.iconForFixed
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate
import java.util.Calendar
import androidx.compose.ui.text.input.TextFieldValue

/**
 * 固定支出编辑。三种模式表单不同：
 * - 固定金额：只要金额 + 扣款日
 * - 浮动金额：参考金额 + 扣款日，本月实际值在首页改
 * - 按量缴费：不填月额，改为「一次交多少 + 覆盖到哪天」，按天分摊
 */
@Composable
fun FixedEditScreen(
    vm: LedgerViewModel,
    fixedId: Long?,
    onBack: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val categories = state.expenseCategories

    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var mode by rememberSaveable { mutableStateOf(FixedMode.FIXED) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var chargeDay by rememberSaveable { mutableStateOf(5) }
    var iconKey by rememberSaveable { mutableStateOf(Doodle.Repeat.name) }
    var categoryId by rememberSaveable { mutableStateOf(0L) }
    var note by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var active by rememberSaveable { mutableStateOf(true) }
    var loaded by rememberSaveable { mutableStateOf(fixedId == null) }

    LaunchedEffect(fixedId) {
        if (fixedId != null && !loaded) {
            vm.loadFixed(fixedId)?.let { fixed ->
                name = TextFieldValue(fixed.name)
                mode = fixed.mode
                amountText = Money.plain(fixed.amountCents).replace(",", "")
                    .trimEnd('0').trimEnd('.')
                chargeDay = fixed.chargeDay
                iconKey = iconForFixed(fixed.icon).name
                categoryId = fixed.categoryId
                note = TextFieldValue(fixed.note)
                active = fixed.active
            }
            loaded = true
        }
    }

    LaunchedEffect(categories, loaded) {
        if (loaded && categoryId == 0L) {
            categoryId = categories.firstOrNull()?.id ?: 0L
        }
    }

    val cents = Money.parseInput(amountText)
    val canSave = name.text.isNotBlank() && categoryId != 0L &&
        (mode == FixedMode.METERED || cents != null)

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(
            title = if (fixedId == null) "新增固定支出" else "编辑固定支出",
            subtitle = "每月自动算进预算",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // 模式选择
            FieldBlock(label = "类型") {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    ModeOption(
                        mode = FixedMode.FIXED,
                        current = mode,
                        title = "固定金额",
                        desc = "每月金额固定：手机费、宽带、会员",
                        onPick = { mode = it }
                    )
                    ModeOption(
                        mode = FixedMode.VARIABLE,
                        current = mode,
                        title = "金额浮动",
                        desc = "每月金额浮动：生活费、补课费",
                        onPick = { mode = it }
                    )
                    ModeOption(
                        mode = FixedMode.METERED,
                        current = mode,
                        title = "按量缴费",
                        desc = "一次交多月：水电燃气，按天分摊",
                        onPick = { mode = it }
                    )
                }
            }

            FieldBlock(label = "名称") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            when (mode) {
                                FixedMode.FIXED -> "手机费 / 宽带 / 视频会员"
                                FixedMode.VARIABLE -> "生活费 / 补课费 / 往来款"
                                FixedMode.METERED -> "电费 / 水费 / 燃气费"
                            },
                            color = Ink.Tertiary,
                            fontSize = 13.sp
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
            }

            if (mode == FixedMode.METERED) {
                FieldBlock(label = "记账方式") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(Craft.colors.mustardSoft)
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "不设月额，按实际缴费记",
                                color = Ink.Primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "交一次水费 300 元、覆盖 3 个月，就记这笔 300，" +
                                    "系统按天数摊到每个月，每月看得见真实消耗。",
                                color = Ink.Secondary,
                                fontSize = 9.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            } else {
                FieldBlock(
                    label = if (mode == FixedMode.VARIABLE) "参考金额（每月可改）" else "金额"
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '.' }
                            if (filtered.length <= 10) amountText = filtered
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        prefix = { Text("¥", color = Ink.Tertiary) },
                        placeholder = { Text("0.00", color = Ink.Tertiary, fontSize = 13.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors()
                    )
                    if (mode == FixedMode.VARIABLE) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "这里填一个大概的数；哪个月不一样，到首页点金额改当月实际值。",
                            color = Ink.Tertiary,
                            fontSize = 9.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            FieldBlock(label = "每月记账日") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Ink.PaperDeep)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DoodleIcon(Doodle.Calendar, size = 13.dp, color = Ink.Secondary)
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "每月 $chargeDay 号",
                            color = Ink.Primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.weight(1f))
                        Text(text = "点下方切换", color = Ink.Tertiary, fontSize = 9.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                DayPicker(current = chargeDay, onPick = { chargeDay = it })
            }

            FieldBlock(label = "计入哪个分类") {
                Text(
                    text = "固定支出只记分类，不单独设图标。",
                    color = Ink.Tertiary,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(bottom = 7.dp, start = 2.dp)
                )
                categories.chunked(4).forEach { rowCats ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowCats.forEach { cat ->
                            val selected = categoryId == cat.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) Craft.colors.mustard else Color.Transparent)
                                    .then(
                                        if (selected) Modifier
                                        else Modifier.border(
                                            1.dp, Ink.Line, RoundedCornerShape(11.dp)
                                        )
                                    )
                                    .clickable { categoryId = cat.id }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.name,
                                    color = if (selected) Craft.colors.ink else Ink.Secondary,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(4 - rowCats.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            FieldBlock(label = "备注（可选）") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text("含宽带 / 自动续费", color = Ink.Tertiary, fontSize = 13.sp)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors()
                )
            }

            if (fixedId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Ink.Card)
                        .border(1.dp, Ink.Line, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "启用",
                            color = Ink.Primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(text = "关掉后不再计入预算", color = Ink.Tertiary, fontSize = 10.sp)
                    }
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Craft.colors.mustard,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Ink.Line
                        )
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.Paper)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            PrimaryButton(
                text = if (fixedId == null) "创建" else "保存修改",
                icon = if (fixedId == null) Doodle.Plus else Doodle.Check,
                enabled = canSave,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val amount = if (mode == FixedMode.METERED) 0L
                    else Money.parseInput(amountText) ?: return@PrimaryButton
                    vm.saveFixed(
                        id = fixedId,
                        name = name.text.take(20).trim(),
                        mode = mode,
                        iconKey = iconKey,
                        amountCents = amount,
                        categoryId = categoryId,
                        chargeDay = chargeDay,
                        note = note.text.take(60).trim(),
                        active = active,
                        onSaved = onBack
                    )
                }
            )
        }
    }
}

@Composable
private fun ModeOption(
    mode: FixedMode,
    current: FixedMode,
    title: String,
    desc: String,
    onPick: (FixedMode) -> Unit
) {
    val selected = mode == current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) Craft.colors.mustardSoft else Ink.Card)
            .then(
                if (selected) Modifier.border(1.5.dp, Craft.colors.mustard, RoundedCornerShape(13.dp))
                else Modifier.border(1.dp, Ink.Line, RoundedCornerShape(13.dp))
            )
            .clickable { onPick(mode) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(Craft.colors.mustard)
                    else Modifier.border(1.4.dp, Ink.Line, CircleShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                DoodleIcon(Doodle.Check, size = 10.dp, color = Craft.colors.ink)
            }
        }
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = title,
                color = Ink.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(1.dp))
            Text(text = desc, color = Ink.Tertiary, fontSize = 9.sp)
        }
    }
}

@Composable
private fun FieldBlock(label: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = label,
            color = Ink.Secondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
        )
        content()
    }
}

@Composable
private fun DayPicker(current: Int, onPick: (Int) -> Unit) {
    Column {
        (1..28).chunked(7).forEach { rowDays ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowDays.forEach { day ->
                    val selected = current == day
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(if (selected) Craft.colors.mustard else Color.Transparent)
                            .clickable { onPick(day) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$day",
                            color = if (selected) Craft.colors.ink else Ink.Tertiary,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Craft.colors.mustard,
    unfocusedBorderColor = Craft.colors.line,
    focusedContainerColor = Craft.colors.card,
    unfocusedContainerColor = Craft.colors.card,
    cursorColor = Craft.colors.rust
)
