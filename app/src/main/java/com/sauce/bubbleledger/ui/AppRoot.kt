package com.sauce.bubbleledger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import com.sauce.bubbleledger.data.FixedItem
import com.sauce.bubbleledger.data.SavingsMode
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
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape

private data class TabSpec(val route: Route, val icon: Doodle, val label: String)

private val TABS = listOf(
    TabSpec(Route.Income, Doodle.Wallet, "收入"),
    TabSpec(Route.Expense, Doodle.Chart, "支出"),
    TabSpec(Route.History, Doodle.Calendar, "历史"),
    TabSpec(Route.Mine, Doodle.Gear, "我的")
)

@Composable
fun AppRoot(vm: LedgerViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val stack by vm.stack.collectAsStateWithLifecycle()
    val route = stack.lastOrNull() ?: Route.Expense
    val c = Craft.colors

    val showTabs = route is Route.Income || route is Route.Expense ||
        route is Route.History || route is Route.Mine

    var fixedForMetered by remember { mutableStateOf<FixedItem?>(null) }

    // 返回键：先关浮层，再退页面。
    // 以前这里只判 stack.size，导致「登记缴费」浮层开着时按返回，
    // 浮层不关、底下的固定支出页却被 pop 了。
    BackHandler(enabled = fixedForMetered != null || stack.size > 1) {
        if (fixedForMetered != null) fixedForMetered = null else vm.back()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 像从水面往上看：顶部亮、底部沉，比纯色底更有纵深
            .background(
                Brush.verticalGradient(
                    0f to c.glowTop,
                    0.55f to c.paper,
                    1f to c.paperDeep
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {        when (val current = route) {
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
                onAdd = { vm.open(Route.SavingsEdit()) },
                onEdit = { vm.open(Route.SavingsEdit(it)) },
                onSetSaved = { s -> vm.setSavingsSaved(s.goal.id, s.savedCents) },
                onDelete = { vm.deleteSavingsGoal(it) {} },
                onBack = { vm.back() }
            )

            is Route.SavingsEdit -> {
                val existing = state.savings.firstOrNull { it.goal.id == current.goalId }
                SavingsEditScreen(
                    initialName = existing?.goal?.name ?: "",
                    initialTargetCents = existing?.goal?.targetCents ?: 0L,
                    initialMode = existing?.goal?.mode ?: SavingsMode.TARGET,
                    isNew = current.goalId == null,
                    onSave = { name, target, mode, active ->
                        vm.saveSavingsGoal(current.goalId, name, target, mode, active) {
                            vm.back()
                        }
                    },
                    onBack = { vm.back() }
                )
            }

            is Route.Settings -> SettingsScreen(
                state = state,
                onSetStartDay = { vm.setCycleStartDay(it) },
                onSetDefaultBudget = { vm.setDefaultBudget(it) },
                onSetThemeMode = { vm.setThemeMode(it) },
                onOpenFixed = { vm.open(Route.Fixed) },
                onOpenCategories = { vm.open(Route.Categories) },
                onOpenAbout = { vm.open(Route.About) },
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

        fixedForMetered?.let { item ->
            MeteredPayScreen(
                vm = vm,
                fixed = item.fixed,
                today = java.time.LocalDate.now(),
                onBack = { fixedForMetered = null }
            )
        }

        if (showTabs && fixedForMetered == null) {
            // 底部渐隐：内容从导航条下方滚过去时不至于糊在药丸四周
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to c.paper.copy(alpha = 0.86f),
                            1f to c.paper
                        )
                    )
            )
            CraftBottomBar(
                current = route,
                onSelect = { vm.switchTab(it) },
                onAdd = {
                    val kind = if (route is Route.Income) TxKind.INCOME else TxKind.EXPENSE
                    vm.open(Route.Add(kind = kind))
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // 写库失败/读库失败的提示：以前只写进 state 从不显示，
        // 用户看到的是「点了保存没反应」。现在必须浮出来，并且几秒后自己消失。
        state.loadError?.let { message ->
            LaunchedEffect(message) {
                delay(4000)
                vm.clearError()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp)
                    .padding(horizontal = Space.md)
                    .clip(pillShape())
                    .background(c.ink.copy(alpha = 0.92f))
                    .clickable { vm.clearError() }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = message,
                    color = c.paper,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 * 底部导航：**不用** Material 的 NavigationBar。
 *
 * 换成一条「手写标签式」的栏：选中项是墨色实心药丸里嵌图标 + 标签，
 * 未选中只留图标，中间是凸起的记账按钮。
 * 这样避开了 NavigationBar 的默认选中胶囊，那是最强的「原生模板感」信号。
 */
@Composable
private fun CraftBottomBar(
    current: Route,
    onSelect: (Route) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Craft.colors
    val left = TABS.take(2)
    val right = TABS.drop(2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.md, end = Space.md, top = Space.xs, bottom = Space.sm)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = pillShape(),
                    ambientColor = c.shadowTint.copy(alpha = 0.22f),
                    spotColor = c.shadowTint.copy(alpha = 0.26f)
                )
                .clip(pillShape())
                .background(c.card)
                .padding(horizontal = 5.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            left.forEach { TabItem(it, current, onSelect, Modifier.weight(1f)) }
            Spacer(Modifier.weight(0.9f))
            right.forEach { TabItem(it, current, onSelect, Modifier.weight(1f)) }
        }

        // 中间：凸起圆钮，水面青到深水的渐变（不用墨黑）
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-13).dp)
                .size(50.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    ambientColor = c.mustard.copy(alpha = 0.35f),
                    spotColor = c.mustard.copy(alpha = 0.35f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(c.mustard, lerp(c.mustard, c.ink, 0.28f))
                    )
                )
                .border(2.dp, c.card, CircleShape)
                .clickable(onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(Doodle.Plus, size = 21.dp, color = Color.White)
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
    val c = Craft.colors
    val selected = current::class == spec.route::class
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.92f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "tabScale"
    )

    Box(
        modifier = modifier
            .padding(horizontal = 1.dp)
            .clip(pillShape())
            .then(
                if (selected) Modifier.background(c.mustardSoft) else Modifier
            )
            .then(
                if (selected) Modifier.border(1.dp, c.mustard.copy(alpha = 0.6f), pillShape())
                else Modifier
            )
            .clickable { onSelect(spec.route) }
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.scale(scale)
        ) {
            DoodleIcon(
                icon = spec.icon,
                size = 16.dp,
                color = if (selected) c.rustDeep else c.inkSoft
            )
            if (selected) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = spec.label,
                    color = c.rustDeep,
                    fontFamily = HandFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
