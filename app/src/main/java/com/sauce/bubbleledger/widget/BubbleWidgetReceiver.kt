package com.sauce.bubbleledger.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 小组件接收器。
 *
 * Glance 的默认实现靠 GlanceAppWidgetReceiver 自己去起 CoroutineWorker 渲染，
 * 在部分国产 ROM（vivo OriginOS / 小米）上会被后台策略打断，
 * 表现就是小组件永远停在 initialLayout（"正在准备账本"）。
 *
 * 这里在 onEnabled / onUpdate 里主动触发一次 updateAll，并做一次延迟重试，
 * 让组件在系统给的那点时间里至少完成一次真实渲染。
 */
class BubbleWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = BubbleWidget()

    private val retryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshWithRetry(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        refreshWithRetry(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> refreshWithRetry(context)
        }
    }

    private fun refreshWithRetry(context: Context) {
        val appContext = context.applicationContext
        retryScope.launch {
            repeat(3) { attempt ->
                val ok = runCatching {
                    BubbleWidget().updateAll(appContext)
                    true
                }.getOrElse {
                    Log.w(TAG, "widget update attempt ${attempt + 1} failed", it)
                    false
                }
                if (ok) {
                    Log.i(TAG, "widget updated on attempt ${attempt + 1}")
                    return@launch
                }
                delay(1200L * (attempt + 1))
            }
            Log.e(TAG, "widget update gave up after retries")
        }
    }

    companion object {
        private const val TAG = "BubbleWidgetReceiver"

        /** 供 App 内主动刷新用。 */
        fun requestRefresh(context: Context) {
            val intent = Intent(context, BubbleWidgetReceiver::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_IDS,
                    AppWidgetManager.getInstance(context)
                        .getAppWidgetIds(
                            ComponentName(context, BubbleWidgetReceiver::class.java)
                        )
                )
            }
            runCatching { context.sendBroadcast(intent) }
        }
    }
}
