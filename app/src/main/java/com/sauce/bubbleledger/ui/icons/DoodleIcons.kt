package com.sauce.bubbleledger.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 手绘线稿图标。全部自己用 Path 画，24×24 网格、圆头圆角、约 1.75px 描边，
 * 不依赖 emoji 字体；换手机、换系统都不会变成方块。
 */
enum class Doodle {
    Food, Transit, Shopping, Fun, Study, Home, Health, Sparkle,
    Shirt, Wallet, Piggy, Repeat, Phone, Wifi, Play, Cloud,
    Music, Game, Chart, Palette, Heart, Plus, Back, Edit, Trash,
    Check, Calendar, Target, Bolt, Droplet, Gift
}

/** 分类默认图标。 */
fun iconForCategory(name: String, stored: String): Doodle {
    Doodle.entries.firstOrNull { it.name.equals(stored, ignoreCase = true) }?.let { return it }
    return when (name) {
        "衣" -> Doodle.Shirt
        "食" -> Doodle.Food
        "住" -> Doodle.Home
        "行" -> Doodle.Transit
        "学习" -> Doodle.Study
        "医疗" -> Doodle.Health
        "娱乐" -> Doodle.Fun
        "工资" -> Doodle.Wallet
        "收入探索" -> Doodle.Sparkle
        else -> Doodle.Sparkle
    }
}

fun iconForFixed(stored: String): Doodle =
    Doodle.entries.firstOrNull { it.name.equals(stored, ignoreCase = true) } ?: Doodle.Repeat

/** 可选图标（新建分类时用）。 */
val PICKABLE_ICONS = listOf(
    Doodle.Food, Doodle.Shirt, Doodle.Home, Doodle.Transit,
    Doodle.Study, Doodle.Health, Doodle.Fun, Doodle.Sparkle,
    Doodle.Wallet, Doodle.Piggy, Doodle.Repeat, Doodle.Chart,
    Doodle.Phone, Doodle.Wifi, Doodle.Play, Doodle.Cloud,
    Doodle.Bolt, Doodle.Droplet, Doodle.Gift, Doodle.Heart
)

@Composable
fun DoodleIcon(
    icon: Doodle,
    size: Dp = 22.dp,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val tint = if (color == Color.Unspecified) Color(0xFF2E2A2B) else color
        drawDoodle(icon, tint)
    }
}

private fun DrawScope.drawDoodle(icon: Doodle, tint: Color) {
    val u = size.minDimension / 24f
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    val strokeWidth = 1.75f * u
    val pen = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(tint, p(x1, y1), p(x2, y2), strokeWidth = strokeWidth, cap = StrokeCap.Round)
    fun circle(cx: Float, cy: Float, r: Float) =
        drawCircle(tint, r * u, p(cx, cy), style = pen)
    fun dot(cx: Float, cy: Float, r: Float = 1.1f) = drawCircle(tint, r * u, p(cx, cy))
    fun round(x: Float, y: Float, w: Float, h: Float, r: Float = 3f) =
        drawRoundRect(
            tint, topLeft = p(x, y), size = Size(w * u, h * u),
            cornerRadius = CornerRadius(r * u, r * u), style = pen
        )
    fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float) =
        drawArc(
            tint, start, sweep, useCenter = false,
            topLeft = p(x, y), size = Size(w * u, h * u), style = pen
        )
    fun path(block: Path.() -> Unit) {
        val path = Path().apply { block() }
        drawPath(path, tint, style = pen)
    }

    when (icon) {
        // 碗 + 筷子
        Doodle.Food -> {
            arc(4f, 8f, 16f, 14f, 0f, 180f)
            line(4f, 15f, 20f, 15f)
            line(13f, 3f, 11f, 9f)
            line(17f, 3f, 15f, 9f)
        }
        // 巴士
        Doodle.Transit -> {
            round(4.5f, 2.5f, 15f, 16f, 4f)
            line(4.5f, 9.5f, 19.5f, 9.5f)
            line(10f, 3.2f, 10f, 8.8f)
            line(14f, 3.2f, 14f, 8.8f)
            dot(8.5f, 13f, 1.3f)
            dot(15.5f, 13f, 1.3f)
            line(8f, 21f, 8f, 18.5f)
            line(16f, 21f, 16f, 18.5f)
        }
        // 纸袋
        Doodle.Shopping -> {
            path {
                moveTo(5f * u, 8f * u)
                lineTo(19f * u, 8f * u)
                lineTo(20f * u, 21f * u)
                lineTo(4f * u, 21f * u)
                close()
            }
            arc(8.5f, 3.5f, 7f, 8f, 180f, 180f)
            line(5f, 12f, 5f, 21f)
        }
        // 游戏手柄
        Doodle.Fun -> {
            path {
                moveTo(6.4f * u, 7.5f * u)
                lineTo(17.6f * u, 7.5f * u)
                quadraticTo(21.5f * u, 7.5f * u, 21f * u, 11.5f * u)
                lineTo(20.2f * u, 17f * u)
                quadraticTo(19.8f * u, 20f * u, 17.2f * u, 19f * u)
                lineTo(15.4f * u, 18f * u)
                lineTo(8.6f * u, 18f * u)
                lineTo(6.8f * u, 19f * u)
                quadraticTo(4.2f * u, 20f * u, 3.8f * u, 17f * u)
                lineTo(3f * u, 11.5f * u)
                quadraticTo(2.5f * u, 7.5f * u, 6.4f * u, 7.5f * u)
                close()
            }
            line(6.4f, 11.5f, 6.4f, 14.5f)
            line(4.9f, 13f, 7.9f, 13f)
            dot(16.6f, 12.4f, 1.05f)
            dot(18.6f, 14.4f, 1.05f)
        }
        // 摊开的书
        Doodle.Study -> {
            path {
                moveTo(12f * u, 6f * u)
                quadraticTo(8f * u, 4f * u, 3.5f * u, 5.5f * u)
                lineTo(3.5f * u, 18f * u)
                quadraticTo(8f * u, 16.5f * u, 12f * u, 18.5f * u)
                quadraticTo(16f * u, 16.5f * u, 20.5f * u, 18f * u)
                lineTo(20.5f * u, 5.5f * u)
                quadraticTo(16f * u, 4f * u, 12f * u, 6f * u)
            }
            line(12f, 6f, 12f, 18.5f)
        }
        // 小房子
        Doodle.Home -> {
            path {
                moveTo(4f * u, 11f * u)
                lineTo(12f * u, 4f * u)
                lineTo(20f * u, 11f * u)
                lineTo(20f * u, 20f * u)
                lineTo(4f * u, 20f * u)
                close()
            }
            round(10f, 14f, 4f, 6f, 1.5f)
        }
        // 胶囊
        Doodle.Health -> {
            rotate(degrees = -45f, pivot = p(12f, 12f)) {
                round(3.5f, 8.2f, 17f, 7.6f, 3.8f)
                line(12f, 8.4f, 12f, 15.6f)
            }
        }
        // 四角星
        Doodle.Sparkle -> {
            path {
                moveTo(12f * u, 3.5f * u)
                quadraticTo(13.5f * u, 10.5f * u, 20.5f * u, 12f * u)
                quadraticTo(13.5f * u, 13.5f * u, 12f * u, 20.5f * u)
                quadraticTo(10.5f * u, 13.5f * u, 3.5f * u, 12f * u)
                quadraticTo(10.5f * u, 10.5f * u, 12f * u, 3.5f * u)
            }
        }
        // T 恤
        Doodle.Shirt -> {
            path {
                moveTo(9f * u, 4f * u)
                lineTo(15f * u, 4f * u)
                lineTo(20.5f * u, 7.5f * u)
                lineTo(18f * u, 11f * u)
                lineTo(16.5f * u, 10f * u)
                lineTo(16.5f * u, 20.5f * u)
                lineTo(7.5f * u, 20.5f * u)
                lineTo(7.5f * u, 10f * u)
                lineTo(6f * u, 11f * u)
                lineTo(3.5f * u, 7.5f * u)
                close()
            }
            arc(9f, 3f, 6f, 4.5f, 0f, 180f)
        }
        // 钱包
        Doodle.Wallet -> {
            round(3.5f, 6.5f, 17f, 13f, 3.5f)
            line(3.5f, 10.5f, 20.5f, 10.5f)
            round(15f, 12.5f, 6f, 4.5f, 1.5f)
            dot(17.8f, 14.75f, 0.9f)
        }
        // 存钱罐
        Doodle.Piggy -> {
            path {
                moveTo(4.5f * u, 13.5f * u)
                quadraticTo(4.5f * u, 8f * u, 12f * u, 8f * u)
                quadraticTo(19.5f * u, 8f * u, 19.5f * u, 13.5f * u)
                quadraticTo(19.5f * u, 18f * u, 12f * u, 18f * u)
                quadraticTo(4.5f * u, 18f * u, 4.5f * u, 13.5f * u)
                close()
            }
            line(7f, 18f, 7f, 20.5f)
            line(17f, 18f, 17f, 20.5f)
            line(9.5f, 9f, 9f, 6.5f)
            dot(15.5f, 12f, 1.1f)
            arc(18.5f, 12.5f, 3f, 3f, 270f, 180f)
        }
        // 循环箭头（固定支出）
        Doodle.Repeat -> {
            arc(5f, 5f, 14f, 14f, 40f, 260f)
            line(18f, 5.5f, 18.5f, 9.5f)
            line(18f, 5.5f, 14.5f, 8f)
        }
        // 手机
        Doodle.Phone -> {
            round(7f, 2.5f, 10f, 19f, 3f)
            line(10.2f, 5.2f, 13.8f, 5.2f)
            dot(12f, 18.4f, 1f)
        }
        // wifi
        Doodle.Wifi -> {
            arc(3f, 7f, 18f, 18f, 215f, 110f)
            arc(6.5f, 10.5f, 11f, 11f, 215f, 110f)
            dot(12f, 17.5f, 1.4f)
        }
        // 播放
        Doodle.Play -> {
            round(3.5f, 3.5f, 17f, 17f, 5f)
            path {
                moveTo(9.5f * u, 8f * u)
                lineTo(15.5f * u, 12f * u)
                lineTo(9.5f * u, 16f * u)
                close()
            }
        }
        // 云
        Doodle.Cloud -> {
            arc(5f, 9f, 14f, 10f, 150f, 260f)
            arc(8f, 6.5f, 8f, 8f, 180f, 200f)
            line(8f, 18.5f, 17f, 18.5f)
        }
        // 音符
        Doodle.Music -> {
            dot(7f, 15.5f, 2.2f)
            line(9f, 15f, 9f, 5f)
            line(9f, 5f, 18f, 6.5f)
            dot(17f, 10.5f, 2.2f)
            line(19f, 10f, 19f, 18f)
        }
        // 摇杆
        Doodle.Game -> {
            circle(12f, 13f, 7.5f)
            dot(12f, 13f, 2.4f)
            line(12f, 5.5f, 12f, 8f)
            line(12f, 18f, 12f, 20.5f)
            line(4.5f, 13f, 7f, 13f)
            line(17f, 13f, 19.5f, 13f)
        }
        // 柱状图
        Doodle.Chart -> {
            line(4f, 20f, 20f, 20f)
            line(6f, 20f, 6f, 12f)
            line(11f, 20f, 11f, 7f)
            line(16f, 20f, 16f, 14f)
            round(4f, 3.5f, 3f, 3f, 1.5f)
        }
        // 调色盘
        Doodle.Palette -> {
            arc(3.5f, 5f, 17f, 15f, 0f, 360f)
            dot(8f, 9f, 1.4f)
            dot(13f, 8f, 1.4f)
            dot(16f, 12.5f, 1.4f)
            dot(9.5f, 14.5f, 1.4f)
        }
        // 心
        Doodle.Heart -> {
            path {
                moveTo(12f * u, 20f * u)
                quadraticTo(2.5f * u, 13f * u, 6f * u, 7.5f * u)
                quadraticTo(9f * u, 3.5f * u, 12f * u, 8f * u)
                quadraticTo(15f * u, 3.5f * u, 18f * u, 7.5f * u)
                quadraticTo(21.5f * u, 13f * u, 12f * u, 20f * u)
            }
        }
        Doodle.Plus -> {
            line(12f, 5f, 12f, 19f)
            line(5f, 12f, 19f, 12f)
        }
        Doodle.Back -> {
            path {
                moveTo(14.5f * u, 5.5f * u)
                lineTo(8f * u, 12f * u)
                lineTo(14.5f * u, 18.5f * u)
            }
        }
        // 铅笔
        Doodle.Edit -> {
            path {
                moveTo(6f * u, 18f * u)
                lineTo(15.5f * u, 8.5f * u)
                lineTo(18f * u, 11f * u)
                lineTo(8.5f * u, 20.5f * u)
                close()
            }
            line(15.5f, 8.5f, 18.5f, 5.5f)
            line(18.5f, 5.5f, 20.5f, 7.5f)
            line(20.5f, 7.5f, 18f, 11f)
        }
        // 垃圾桶
        Doodle.Trash -> {
            round(6f, 7.5f, 12f, 13.5f, 3f)
            line(4.5f, 7.5f, 19.5f, 7.5f)
            line(9.5f, 4.5f, 14.5f, 4.5f)
            line(10f, 11f, 10f, 16f)
            line(14f, 11f, 14f, 16f)
        }
        Doodle.Check -> {
            path {
                moveTo(5.5f * u, 12.5f * u)
                lineTo(10f * u, 17f * u)
                lineTo(18.5f * u, 7.5f * u)
            }
        }
        // 日历
        Doodle.Calendar -> {
            round(4f, 6f, 16f, 15f, 4f)
            line(4f, 10.5f, 20f, 10.5f)
            line(8.5f, 3.5f, 8.5f, 7f)
            line(15.5f, 3.5f, 15.5f, 7f)
            dot(9f, 14.5f, 1.2f)
            dot(15f, 14.5f, 1.2f)
        }
        // 靶心
        Doodle.Target -> {
            circle(12f, 12f, 8f)
            circle(12f, 12f, 4f)
            dot(12f, 12f, 1.2f)
        }
        // 闪电（电费）
        Doodle.Bolt -> {
            path {
                moveTo(13.5f * u, 3f * u)
                lineTo(6.5f * u, 13.5f * u)
                lineTo(11.5f * u, 13.5f * u)
                lineTo(10.5f * u, 21f * u)
                lineTo(17.5f * u, 10.5f * u)
                lineTo(12.5f * u, 10.5f * u)
                close()
            }
        }
        // 水滴（水费）
        Doodle.Droplet -> {
            path {
                moveTo(12f * u, 3.5f * u)
                quadraticTo(18.5f * u, 11f * u, 18.5f * u, 14.5f * u)
                quadraticTo(18.5f * u, 20.5f * u, 12f * u, 20.5f * u)
                quadraticTo(5.5f * u, 20.5f * u, 5.5f * u, 14.5f * u)
                quadraticTo(5.5f * u, 11f * u, 12f * u, 3.5f * u)
                close()
            }
        }
        // 礼物（奖励）
        Doodle.Gift -> {
            round(3.5f, 9f, 17f, 11f, 2.5f)
            line(3.5f, 13f, 20.5f, 13f)
            line(12f, 9f, 12f, 20f)
            path {
                moveTo(12f * u, 9f * u)
                quadraticTo(8f * u, 8.5f * u, 7f * u, 6f * u)
                quadraticTo(6f * u, 3.5f * u, 9f * u, 4.5f * u)
                quadraticTo(11f * u, 5.5f * u, 12f * u, 9f * u)
                close()
            }
            path {
                moveTo(12f * u, 9f * u)
                quadraticTo(16f * u, 8.5f * u, 17f * u, 6f * u)
                quadraticTo(18f * u, 3.5f * u, 15f * u, 4.5f * u)
                quadraticTo(13f * u, 5.5f * u, 12f * u, 9f * u)
                close()
            }
        }
    }
}
