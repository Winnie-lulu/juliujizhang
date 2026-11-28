package com.sauce.bubbleledger.widget

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.sauce.bubbleledger.MainActivity
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.data.WidgetSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 4×2 卡片：本周期剩余预算 + 进度 + 已花/预算 + 剩余天数。
 * 右上角「＋」直接去记一笔；左上角是麦穗标识。
 */
class BubbleWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // 先给一份真实内容（不是 initialLayout 占位），
        // 万一后面读取数据库失败，用户至少看到"暂无数据"而不是"正在准备账本"。
        val snapshot = runCatching {
            withContext(Dispatchers.IO) { WidgetData.load(context) }
        }.getOrElse {
            Log.w("BubbleWidget", "load snapshot failed", it)
            WidgetSnapshot(
                budgetCents = 0,
                spentCents = 0,
                todaySpentCents = 0,
                daysLeft = 0,
                progress = 0f,
                incomeCents = 0,
                pendingFixedCents = 0,
                pendingFixedCount = 0,
                failed = true
            )
        }
        provideContent { WidgetContent(snapshot) }
    }
}

private val InkText = Color(0xFF1E3A44)
private val InkSub = Color(0xFF5D7C87)
private val InkFaint = Color(0xFF96AFB8)
private val Paper = Color(0xFFF6FAFB)
private val PaperDeep = Color(0xFFEAF2F5)
private val WheatColor = Color(0xFF3E8EA6)
private val Alert = Color(0xFFC4614A)

@Composable
internal fun WidgetContent(snapshot: WidgetSnapshot) {
    val context = LocalContext.current
    val size: DpSize = LocalSize.current
    val trackWidth: Dp = (size.width - 32.dp).coerceAtLeast(80.dp)
    val fillWidth: Dp =
        if (snapshot.progress <= 0f) 0.dp
        else (trackWidth * snapshot.progress).coerceAtLeast(7.dp)

    val openApp = Intent(context, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    val openAdd = Intent(context, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        putExtra(MainActivity.EXTRA_OPEN_ADD, true)
    }

    val over = snapshot.remainingCents < 0

    if (snapshot.failed) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(Paper))
                .cornerRadius(24.dp)
                .appWidgetBackground()
                .padding(16.dp)
                .clickable(actionStartActivity(openApp)),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "聚流记账",
                style = TextStyle(
                    color = ColorProvider(WheatColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = "点开更新一下",
                style = TextStyle(color = ColorProvider(InkText), fontSize = 15.sp),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(3.dp))
            Text(
                text = "账本读取超时，打开 App 即可恢复",
                style = TextStyle(color = ColorProvider(InkFaint), fontSize = 9.sp),
                maxLines = 2
            )
        }
        return
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Paper))
            .cornerRadius(24.dp)
            .appWidgetBackground()
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .clickable(actionStartActivity(openApp))
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            // 麦穗小标识（用文字模拟的极简麦穗，Glance 里放不了 Canvas）
            Text(
                text = "聚流记账",
                style = TextStyle(
                    color = ColorProvider(WheatColor),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (snapshot.pendingFixedCount > 0) {
                Spacer(GlanceModifier.width(5.dp))
                Text(
                    text = "· ${snapshot.pendingFixedCount} 项待扣",
                    style = TextStyle(color = ColorProvider(InkFaint), fontSize = 9.sp),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .background(ColorProvider(InkText))
                    .cornerRadius(14.dp)
                    .clickable(actionStartActivity(openAdd)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "＋",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }

        Text(
            text = when {
                !snapshot.hasBudget -> "本周期已花"
                over -> "超支"
                snapshot.pendingFixedCents > 0 -> "扣掉待扣固定后能花"
                else -> "还能花"
            },
            style = TextStyle(color = ColorProvider(InkFaint), fontSize = 10.sp),
            maxLines = 1
        )
        Text(
            text = if (snapshot.hasBudget) {
                Money.pretty(snapshot.remainingCents)
            } else {
                Money.pretty(snapshot.spentCents)
            },
            style = TextStyle(
                color = ColorProvider(if (over) Alert else InkText),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )

        Spacer(GlanceModifier.height(6.dp))
        Box(
            modifier = GlanceModifier
                .width(trackWidth)
                .height(7.dp)
                .background(ColorProvider(PaperDeep))
                .cornerRadius(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (fillWidth > 0.dp) {
                Box(
                    modifier = GlanceModifier
                        .width(fillWidth)
                        .fillMaxHeight()
                        .background(ColorProvider(if (over) Alert else WheatColor))
                        .cornerRadius(4.dp)
                ) {}
            }
        }

        Spacer(GlanceModifier.height(5.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = if (snapshot.hasBudget) {
                    "已花 ${Money.pretty(snapshot.spentCents)} / ${Money.pretty(snapshot.budgetCents)}"
                } else {
                    "点开设个预算吧"
                },
                style = TextStyle(color = ColorProvider(InkFaint), fontSize = 9.sp),
                maxLines = 1
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = "还有 ${snapshot.daysLeft} 天",
                style = TextStyle(color = ColorProvider(InkSub), fontSize = 9.sp),
                maxLines = 1
            )
        }
    }
}
