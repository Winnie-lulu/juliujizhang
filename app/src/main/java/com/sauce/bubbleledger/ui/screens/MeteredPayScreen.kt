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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.sauce.bubbleledger.data.Cycle
import com.sauce.bubbleledger.data.CycleMath
import com.sauce.bubbleledger.data.ExpenseTag
import com.sauce.bubbleledger.data.FixedExpense
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.LedgerRepository
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.components.PrimaryButton
import com.sauce.bubbleledger.ui.components.TopBar
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.Ink
import java.time.LocalDate
import java.util.Calendar
import androidx.compose.ui.text.input.TextFieldValue

/**
 * 「按量缴费」交费登记：填这次交了多少 + 这笔钱管到哪天，
 * 系统按天数摊到覆盖的每个周期，所以每月看到的是真实消耗而不是某月一次性大额。
 */
@Composable
fun MeteredPayScreen(
    vm: LedgerViewModel,
    fixed: FixedExpense,
    today: LocalDate,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var amountText by rememberSaveable { mutableStateOf("") }
    var startDate by rememberSaveable { mutableStateOf(today) }
    var months by rememberSaveable { mutableStateOf(3) }
    var note by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }

    val endExclusive = startDate.plusMonths(months.toLong())
    val cents = Money.parseInput(amountText)
    val perMonth = if (cents != null) {
        val days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endExclusive)
            .coerceAtLeast(1)
        (cents * 30 / days)
    } else 0L

    fun pickDate(initial: LocalDate, onPick: (LocalDate) -> Unit) {
        val cal = Calendar.getInstance().apply {
            set(initial.year, initial.monthValue - 1, initial.dayOfMonth)
        }
        DatePickerDialog(
            context,
            { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(modifier = Modifier.fillMaxSize().background(Ink.Paper)) {
        TopBar(title = "登记缴费 · ${fixed.name}", subtitle = "按天分摊到各周期", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            FieldBlock("这次交了多少") {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.length <= 10) amountText = filtered
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    prefix = { Text("¥", color = Ink.Tertiary) },
                    placeholder = { Text("300", color = Ink.Tertiary, fontSize = 13.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = outlineColors()
                )
            }

            FieldBlock("从哪天开始算") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .background(Ink.Card)
                        .border(1.dp, Ink.Line, RoundedCornerShape(13.dp))
                        .clickable { pickDate(startDate) { startDate = it } }
                        .padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DoodleIcon(Doodle.Calendar, size = 13.dp, color = Ink.Secondary)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${startDate.year}年${startDate.monthValue}月${startDate.dayOfMonth}日",
                        color = Ink.Primary,
                        fontSize = 12.sp
                    )
                }
            }

            FieldBlock("这笔钱管几个月") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 6, 12).forEach { m ->
                        val selected = months == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) Craft.colors.mustard else Craft.colors.card
                                )
                                .then(
                                    if (selected) Modifier
                                    else Modifier.border(1.dp, Ink.Line, RoundedCornerShape(11.dp))
                                )
                                .clickable { months = m },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${m}月",
                                color = if (selected) Craft.colors.ink else Ink.Secondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            FieldBlock("备注（可选）") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("11-12 月电费", color = Ink.Tertiary, fontSize = 13.sp) },
                    shape = RoundedCornerShape(14.dp),
                    colors = outlineColors()
                )
            }

            // 分摊预览
            if (cents != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Craft.colors.mustardSoft)
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "分摊预览",
                            color = Craft.colors.rustDeep,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Row {
                            Text(
                                text = Money.pretty(cents),
                                color = Ink.Primary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "÷ $months 个月",
                                color = Ink.Secondary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "约每月 ${Money.pretty(perMonth)}",
                            color = Ink.Primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = CycleMath.spreadLabel(startDate, endExclusive),
                            color = Ink.Secondary,
                            fontSize = 9.sp
                        )
                    }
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
                text = "记下这次缴费",
                icon = Doodle.Check,
                enabled = cents != null,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val amount = Money.parseInput(amountText) ?: return@PrimaryButton
                    // 登记缴费除了写一条分摊账，还要把「本期这一笔」记成已处理，
                    // 否则固定支出页永远显示 ¥0、待处理数不减，
                    // 用户还可能再点一次「标记已扣」重复记账。
                    vm.saveMeteredPayment(
                        fixed = fixed,
                        amountCents = amount,
                        start = startDate,
                        endExclusive = endExclusive,
                        note = note.text.take(40).ifBlank { fixed.name },
                        onSaved = onBack
                    )
                }
            )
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
private fun outlineColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Craft.colors.mustard,
    unfocusedBorderColor = Craft.colors.line,
    focusedContainerColor = Craft.colors.card,
    unfocusedContainerColor = Craft.colors.card,
    cursorColor = Craft.colors.rust
)
