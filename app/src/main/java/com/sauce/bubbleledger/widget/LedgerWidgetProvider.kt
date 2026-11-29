package com.sauce.bubbleledger.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.sauce.bubbleledger.MainActivity
import com.sauce.bubbleledger.R
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.WidgetSnapshot

/**
 * 4×2 桌面小组件。
 *
 * **为什么不用 Jetpack Glance**：
 * Glance 的渲染链路是 `GlanceAppWidget -> CoroutineWorker -> updateAppWidget`，
 * 依赖后台协程调度。在 vivo OriginOS / MIUI 这类激进省电的 ROM 上，
 * 后台任务会被当成「无用唤醒」中断，表现就是组件永远停在 initialLayout
 * （"正在准备账本"）。
 *
 * 改用传统 RemoteViews 后，流程变成：
 *   onUpdate() ——同步读库——> 同步 build RemoteViews ——> updateAppWidget()
 * 没有协程、没有 Worker、没有跨进程调度。只要 onUpdate 被调用到，就一定渲染成功。
 *
 * 数据新鲜度靠三件事保证：
 *  1. App 内任何写入后主动调 [refreshAll]
 *  2. 监听开机 / 覆盖安装广播
 *  3. `updatePeriodMillis` 30 分钟兜底
 */
class LedgerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        Log.i(TAG, "onUpdate ids=${appWidgetIds.toList()}")
        paint(context.applicationContext, appWidgetManager, appWidgetIds.toList())
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        // 尺寸变化后进度条宽度要重算
        paint(context.applicationContext, appWidgetManager, listOf(appWidgetId))
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Log.i(TAG, "onEnabled —— 首个组件被添加")
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Log.i(TAG, "refresh on ${intent.action}")
                refreshAll(context)
            }
        }
    }

    // ---------- 渲染 ----------

    /**
     * 同步渲染给定的一组组件。
     * 任何异常都在内部兜住 —— 绝不能抛回系统宿主，否则组件会被标记为损坏。
     */
    private fun paint(
        context: Context,
        manager: AppWidgetManager,
        ids: List<Int>
    ) {
        if (ids.isEmpty()) return

        val snapshot = try {
            WidgetData.load(context)
        } catch (t: Throwable) {
            Log.e(TAG, "WidgetData.load failed", t)
            null
        }

        ids.forEach { id ->
            val views = try {
                if (snapshot == null) {
                    buildFallback(context)
                } else {
                    buildViews(context, manager, id, snapshot)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "buildViews failed for id=$id", t)
                buildFallback(context)
            }
            runCatching { manager.updateAppWidget(id, views) }
                .onFailure { Log.e(TAG, "updateAppWidget failed id=$id", it) }
        }
    }

    /** 读不到数据时的保底布局：给可操作的信息，不显示"准备中"这种废话。 */
    private fun buildFallback(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_main)
        views.setTextViewText(R.id.tv_brand, context.getString(R.string.widget_brand))
        views.setTextViewText(R.id.tv_pending, "")
        views.setTextViewText(R.id.tv_label, "点一下打开账本")
        views.setTextViewText(R.id.tv_amount, "—")
        views.setViewVisibility(R.id.v_progress, View.GONE)
        views.setTextViewText(R.id.tv_spent, "")
        views.setTextViewText(R.id.tv_days, "")
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        views.setOnClickPendingIntent(R.id.btn_add, openAdd(context))
        return views
    }

    internal fun buildViews(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        snap: WidgetSnapshot
    ): RemoteViews {        val over = snap.remainingCents < 0
        val views = RemoteViews(context.packageName, R.layout.widget_main)

        // 品牌行
        views.setTextViewText(R.id.tv_brand, context.getString(R.string.widget_brand))
        views.setTextViewText(
            R.id.tv_pending,
            if (snap.pendingFixedCount > 0) {
                "· ${snap.pendingFixedCount} 项待扣 ${Money.pretty(snap.pendingFixedCents)}"
            } else {
                ""
            }
        )

        // 标签
        views.setTextViewText(
            R.id.tv_label,
            when {
                !snap.hasBudget -> "本周期已花"
                over -> "超支"
                snap.pendingFixedCents > 0 -> "扣掉待扣固定后能花"
                else -> "还能花"
            }
        )

        // 主数字
        val amount = if (snap.hasBudget) snap.remainingCents else snap.spentCents
        views.setTextViewText(R.id.tv_amount, Money.pretty(amount))
        views.setTextColor(
            R.id.tv_amount,
            context.getColor(if (over) R.color.alert else R.color.ink_primary)
        )

        // 进度条：RemoteViews 没有 layout_weight，用绝对宽度
        if (snap.progress > 0.001f) {
            val density = context.resources.displayMetrics.density
            val widthDp = availableWidthDp(manager, widgetId)
            val trackDp = (widthDp - 32).coerceAtLeast(60)
            val fillPx = (trackDp * snap.progress * density).toInt()
                .coerceAtLeast((3 * density).toInt())

            views.setViewVisibility(R.id.v_progress, View.VISIBLE)
            views.setViewLayoutWidth(
                R.id.v_progress, fillPx.toFloat(), TypedValue.COMPLEX_UNIT_PX
            )
            views.setInt(
                R.id.v_progress, "setBackgroundResource",
                if (over) R.drawable.widget_fill_alert else R.drawable.widget_fill
            )
        } else {
            views.setViewVisibility(R.id.v_progress, View.GONE)
        }

        // 底部
        views.setTextViewText(
            R.id.tv_spent,
            if (snap.hasBudget) {
                "已花 ${Money.pretty(snap.spentCents)} / ${Money.pretty(snap.budgetCents)}"
            } else {
                "点开设个预算吧"
            }
        )
        views.setTextViewText(R.id.tv_days, "还有 ${snap.daysLeft} 天")

        // 点击
        views.setOnClickPendingIntent(R.id.widget_root, openApp(context))
        views.setOnClickPendingIntent(R.id.btn_add, openAdd(context))

        return views
    }

    private fun availableWidthDp(manager: AppWidgetManager, widgetId: Int): Int {
        val options = runCatching { manager.getAppWidgetOptions(widgetId) }.getOrNull()
            ?: return 250
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        return minW.coerceIn(180, 600)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(
            context, 100, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAdd(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(MainActivity.EXTRA_OPEN_ADD, true)
        }
        return PendingIntent.getActivity(
            context, 101, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val TAG = "LedgerWidget"

        /**
         * App 内数据变动后调用，刷新所有已放置的组件。
         *
         * 内部在 IO 线程同步读库再 updateAppWidget —— 这仍然是「同步渲染」，
         * 只是把整个渲染块搬到了后台线程，不依赖 WorkManager / CoroutineWorker
         * 那种可能被 ROM 砍掉的调度链路。
         */
        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            Thread {
                runCatching {
                    val manager = AppWidgetManager.getInstance(appContext)
                    val component = ComponentName(appContext, LedgerWidgetProvider::class.java)
                    val ids = manager.getAppWidgetIds(component)
                    Log.i(TAG, "refreshAll ids=${ids.toList()}")
                    if (ids.isEmpty()) return@runCatching
                    LedgerWidgetProvider().repaint(appContext, manager, ids.toList())
                }.onFailure { Log.e(TAG, "refreshAll failed", it) }
            }.apply { name = "widget-refresh"; priority = Thread.MIN_PRIORITY }.start()
        }
    }

    /** 供 companion 内的刷新复用（paint 是 private，同 class 内可访问）。 */
    private fun repaint(
        context: Context,
        manager: AppWidgetManager,
        ids: List<Int>
    ) = paint(context, manager, ids)
}
