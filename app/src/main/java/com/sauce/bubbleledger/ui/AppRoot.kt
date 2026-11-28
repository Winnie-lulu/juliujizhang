package com.sauce.bubbleledger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sauce.bubbleledger.data.FixedMode
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.TxKind
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.screens.AboutScreen
import com.sauce.bubbleledger.ui.screens.AddRecordScreen
import com.sauce.bubbleledger.ui.screens.CategoriesScreen
import com.sauce.bubbleledger.ui.screens.CycleDetailScreen
import com.sauce.bubbleledger.ui.screens.ExpenseScreen
import com.sauce.bubbleledger.ui.screens.FixedEditScreen
import com.sauce.bubbleledger.ui.screens.FixedScreen
import com.sauce.bubbleledger.ui.screens.HistoryScreen
import com.sauce.bubbleledger.ui.screens.IncomeScreen
import com.sauce.bubbleledger.ui.screens.MeteredPayScreen
import com.sauce.bubbleledger.ui.screens.MineScreen
import com.sauce.bubbleledger.ui.screens.SavingsEditScreen
import com.sauce.bubbleledger.ui.screens.SavingsScreen
import com.sauce.bubbleledger.ui.screens.SettingsScreen
import com.sauce.bubbleledger.ui.theme.Ink

private data class TabSpec(val route: Route, val icon: Doodle, val label: String)

private val TABS = listOf(
    TabSpec(Route.Income, Doodle.Wallet, "开源"),
    TabSpec(Route.Expense, Doodle.Chart, "节流"),
    TabSpec(Route.History, Doodle.Calendar, "历史"),
    TabSpec(Route.Mine, Doodle.Target, "我的")
)

@Composable
fun AppRoot(vm: LedgerViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stack by vm.stack.collectAsStateWithLifecycle()
    val route = stack.lastOrNull() ?: Route.Expense

    val showTabs = route is Route.Income || route is Route.Expense ||
        route is Route.History || route is Route.Mine

    BackHandler(enabled = stack.size > 1) { vm.back() }

    var fixedForMetered by remember { mutableStateOf<FixedItem?>(null) }
    var savingsEditTarget by remember { mutableStateOf<Long?>(null) }
    var savingsIsNew by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.Paper)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        when (val current = route) {
            is Route.Income -> IncomeScreen(
                state = state,
                onAddIncome = { vm.open(Route.Add(kind = TxKind.INCOME)) },
                onEditRecord = { vm.open(Route.Add(it, TxKind.INCOME)) },
                onOpenSettings = { vm.open(Route.Settings) },
                onOpenCategories = { vm.open(Route.Categories) },
                onSeeAll = { vm.switchTab(Route.History) }
            )

            is Route.Expense -> ExpenseScreen(
                state = state,
                onAddExpense = { vm.open(Route.Add(kind = TxKind.EXPENSE)) },
                onAddFixed = { vm.open(Route.FixedEdit()) },
                onEditRecord = { vm.open(Route.Add(it, TxKind.EXPENSE)) },
                onOpenSettings = { vm.open(Route.Settings) },
                onSetBudget = { vm.setCurrentCycleBudget(it) },
                onSeeAll = { vm.switchTab(Route.History) },
                onOpenCategories = { vm.open(Route.Categories) },
                onOpenFixed = { vm.open(Route.Fixed) },
                onToggleFixed = { vm.toggleFixedPaid(it) },
                onEditFixedActual = { item -> vm.setFixedActual(item, item.actualCents) },
                onSkipFixed = { vm.skipFixed(it, it.skipped) },
                onOpenSavings = { vm.open(Route.Savings) }
            )

            is Route.History -> HistoryScreen(
                state = state,
                onOpenCycle = { vm.open(Route.CycleDetail(it)) }
            )

            is Route.Mine -> MineScreen(
                state = state,
                onOpenSavings = { vm.open(Route.Savings) },
                onOpenCategories = { vm.open(Route.Categories) },
                onOpenFixed = { vm.open(Route.Fixed) },
                onOpenSettings = { vm.open(Route.Settings) },
                onOpenAbout = { vm.open(Route.About) }
            )

            is Route.Categories -> CategoriesScreen(
                state = state,
                onSaveCategory = { id, name, icon, color, kind, budget ->
                    vm.saveCategory(id, name, icon, color, kind, budget) {}
                },
                onDeleteCategory = { id, onResult -> vm.deleteCategory(id, onResult) },
                onBack = { vm.back() }
            )

            is Route.Fixed -> FixedScreen(
                state = state,
                onEdit = { vm.open(Route.FixedEdit(it)) },
                onToggle = { vm.toggleFixedPaid(it) },
                onEditActual = { item -> vm.setFixedActual(item, item.actualCents) },
                onSkip = { vm.skipFixed(it, it.skipped) },
                onMeteredPay = { fixedForMetered = it },
                onDelete = { vm.deleteFixed(it) {} },
                onBack = { vm.back() }
            )

            is Route.FixedEdit -> FixedEditScreen(
                vm = vm,
                fixedId = current.fixedId,
                onBack = { vm.back() }
            )

            is Route.Savings -> SavingsScreen(
                state = state,
                onAdd = {
                    savingsEditTarget = null
                    savingsIsNew = true
                    vm.open(Route.SavingsEdit())
                },
                onEdit = { id ->
                    savingsEditTarget = id
                    savingsIsNew = false
                    vm.open(Route.SavingsEdit(id))
                },
                onSetSaved = { s -> vm.setSavingsSaved(s.goal.id, s.savedCents) },
                onDelete = { vm.deleteSavingsGoal(it) {} },
                onBack = { vm.back() }
            )

            is Route.SavingsEdit -> {
                val existing = state.savings.firstOrNull { it.goal.id == current.goalId }
                SavingsEditScreen(
                    initialName = existing?.goal?.name ?: "",
                    initialTargetCents = existing?.goal?.targetCents ?: 0L,
                    isNew = current.goalId == null,
                    onSave = { name, target, active ->
                        vm.saveSavingsGoal(current.goalId, name, target, active) { vm.back() }
                    },
                    onBack = { vm.back() }
                )
            }

            is Route.Settings -> SettingsScreen(
                state = state,
                onSetStartDay = { vm.setCycleStartDay(it) },
                onSetDefaultBudget = { vm.setDefaultBudget(it) },
                onOpenFixed = { vm.open(Route.Fixed) },
                onOpenCategories = { vm.open(Route.Categories) },
                onBack = { vm.back() }
            )

            is Route.About -> AboutScreen(onBack = { vm.back() })

            is Route.Add -> AddRecordScreen(
                vm = vm,
                recordId = current.recordId,
                initialKind = current.kind,
                onBack = { vm.back() }
            )

            is Route.CycleDetail -> CycleDetailScreen(
                vm = vm,
                cycleKey = current.key,
                onBack = { vm.back() },
                onEditRecord = { vm.open(Route.Add(it)) }
            )
        }

        // 按量缴费登记
        fixedForMetered?.let { item ->
            MeteredPayScreen(
                vm = vm,
                fixed = item.fixed,
                today = java.time.LocalDate.now(),
                onBack = { fixedForMetered = null }
            )
        }

        if (showTabs && fixedForMetered == null) {
            BottomTabs(
                current = route,
                onSelect = { vm.switchTab(it) },
                onAdd = {
                    val kind = if (route is Route.Income) TxKind.INCOME else TxKind.EXPENSE
                    vm.open(Route.Add(kind = kind))
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun BottomTabs(
    current: Route,
    onSelect: (Route) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val left = TABS.take(2)
    val right = TABS.drop(2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color(0x142E2A2B),
                    spotColor = Color(0x142E2A2B)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(Ink.Card)
                .padding(horizontal = 5.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            left.forEach { TabItem(it, current, onSelect, Modifier.weight(1f)) }
            Spacer(Modifier.weight(0.8f))
            right.forEach { TabItem(it, current, onSelect, Modifier.weight(1f)) }
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-12).dp)
                .size(52.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x332E2A2B),
                    spotColor = Color(0x332E2A2B)
                )
                .clip(CircleShape)
                .background(Ink.Primary)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(Doodle.Plus, size = 23.dp, color = Color.White)
        }
    }
}

@Composable
private fun TabItem(
    spec: TabSpec,
    current: Route,
    onSelect: (Route) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = current::class == spec.route::class
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onSelect(spec.route) }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DoodleIcon(
                icon = spec.icon,
                size = 18.dp,
                color = if (selected) Ink.Primary else Ink.Tertiary
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = spec.label,
                color = if (selected) Ink.Primary else Ink.Tertiary,
                fontSize = 9.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
