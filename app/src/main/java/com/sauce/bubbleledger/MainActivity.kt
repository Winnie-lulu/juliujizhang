package com.sauce.bubbleledger

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sauce.bubbleledger.ui.AppRoot
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.theme.BubbleTheme
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LedgerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[LedgerViewModel::class.java]
        handleWidgetIntent(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            BubbleTheme(themeMode = state.themeMode) {
                // 系统导航栏 / 状态栏跟着 App 主题走。
                // 不处理的话夜间模式会留一条白底导航栏，非常刺眼。
                val dark = resolveDarkTheme(state.themeMode)
                val paper = Craft.colors.paper
                SideEffect { applySystemBars(dark, paper.toArgb()) }
                AppRoot(viewModel)
            }
        }
    }

    /**
     * 把系统栏刷成纸色。
     *
     * @param dark true = 夜间（浅色图标），false = 日间（深色图标）
     * @param paperArgb 当前主题的纸底色
     */
    private fun applySystemBars(dark: Boolean, paperArgb: Int) {
        val lightIcons = if (dark) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        enableEdgeToEdge(
            statusBarStyle = lightIcons,
            navigationBarStyle = lightIcons
        )
        window.navigationBarColor = paperArgb
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.reload()
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_ADD, false) == true) {
            intent.removeExtra(EXTRA_OPEN_ADD)
            viewModel.openAddFromWidget(com.sauce.bubbleledger.data.TxKind.EXPENSE)
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD = "open_add"
    }
}
