package com.sauce.bubbleledger.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 「聚流」水纹标识。
 *
 * 形态取自 lucide 的 `waves` 与 `droplets`（均 MIT）：三道水流波纹 + 一点水滴。
 * 这里重绘为：上方三道汇入的细流（越往下越汇聚），下方一个蓄起的水面。
 * 寓意「多条流水汇成一处」。
 *
 * 坐标：24×24。
 */
object Flow {

    fun draw(
        scope: DrawScope,
        tint: Color,
        accent: Color = tint,
        stroke: Float = 1.6f,
        filled: Boolean = false
    ) {
        val u = scope.size.minDimension / 24f
        val w = stroke * u
        val pen = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)

        /** 一道水波：从 (x0,y) 起，往右走，起伏如 "~" */
        fun wave(x0: Float, x1: Float, y: Float, amp: Float, phase: Float = 0f) {
            val span = x1 - x0
            val p = Path().apply {
                moveTo(x0 * u, y * u)
                // 用两段对称的二次曲线拼一个完整波
                val mid1 = x0 + span * 0.25f
                val mid2 = x0 + span * 0.75f
                val a = amp * (if (phase > 0f) -1f else 1f)
                quadraticTo(
                    mid1 * u, (y - a) * u,
                    (x0 + span * 0.5f) * u, y * u
                )
                quadraticTo(
                    mid2 * u, (y + a) * u,
                    x1 * u, y * u
                )
            }
            scope.drawPath(p, tint, style = pen)
        }

        // 三道自上而下汇聚的水流：上面窄、下面宽
        wave(7.6f, 16.4f, 6.4f, 1.5f)
        wave(4.9f, 19.1f, 10.6f, 1.9f, 1f)
        wave(2.9f, 21.1f, 15.0f, 2.2f)

        // 底部水面：一条较粗的弧，像蓄起的一汪
        val pool = Path().apply {
            moveTo(3.4f * u, 19.3f * u)
            quadraticTo(12f * u, 22.6f * u, 20.6f * u, 19.3f * u)
        }
        scope.drawPath(
            pool, accent,
            style = Stroke(width = w * 1.5f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun FlowMark(
    size: Dp = 26.dp,
    color: Color = Color(0xFF3E8EA6),
    accent: Color = Color(0xFF255E71),
    stroke: Float = 1.6f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        Flow.draw(this, color, accent, stroke)
    }
}

/** 圆角方块里的水纹（页头徽标）。 */
@Composable
fun FlowBadge(
    size: Dp = 38.dp,
    tint: Color = Color(0xFF3E8EA6),
    accent: Color = Color(0xFF255E71),
    background: Color = Color(0xFFDDEDF2),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.28f
        drawRoundRect(
            color = background,
            topLeft = Offset.Zero,
            size = Size(this.size.width, this.size.height),
            cornerRadius = CornerRadius(r, r)
        )
        Flow.draw(this, tint, accent, stroke = 1.5f)
    }
}

// ---------- 兼容旧引用（原麦穗 API） ----------

@Composable
fun WheatMark(
    size: Dp = 28.dp,
    color: Color = Color(0xFF3E8EA6),
    ropeColor: Color = Color(0xFF255E71),
    stroke: Float = 1.5f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        Flow.draw(this, color, ropeColor, stroke)
    }
}

@Composable
fun WheatBadge(
    size: Dp = 40.dp,
    tint: Color = Color(0xFF3E8EA6),
    rope: Color = Color(0xFF255E71),
    background: Color = Color(0xFFDDEDF2),
    modifier: Modifier = Modifier
) {
    FlowBadge(size = size, tint = tint, accent = rope, background = background, modifier = modifier)
}
