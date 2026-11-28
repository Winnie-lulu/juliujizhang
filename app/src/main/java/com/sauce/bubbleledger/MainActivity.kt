package com.sauce.bubbleledger

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.sauce.bubbleledger.ui.AppRoot
import com.sauce.bubbleledger.ui.LedgerViewModel
import com.sauce.bubbleledger.ui.theme.BubbleTheme

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: LedgerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[LedgerViewModel::class.java]
        handleWidgetIntent(intent)
        setContent {
            BubbleTheme {
                AppRoot(viewModel)
            }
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
