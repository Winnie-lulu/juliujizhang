package com.sauce.bubbleledger.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sauce.bubbleledger.R

/**
 * 品牌麦穗标识。
 *
 * 直接使用 Tabler Icons 的 `wheat`（MIT, Pawel Kuna）矢量图，
 * 与 App 内其他线稿图标同源，粗细、圆角、网格完全一致。
 *
 * 之前用 Canvas 手绘的版本在小尺寸下会走形（缩成一根斜杠），
 * 换用现成矢量后 16dp 也清晰。
 */
@Composable
fun WheatMark(
    size: Dp = 26.dp,
    color: Color = Color(0xFFD9A441),
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.ic_wheat_brand),
        contentDescription = "麦穗记账",
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(color)
    )
}

/** 圆角方块里的麦穗，用于页头徽标。 */
@Composable
fun WheatBadge(
    size: Dp = 38.dp,
    tint: Color = Color(0xFFD9A441),
    accent: Color = Color(0xFF9A6B2E),
    background: Color = Color(0xFFFBEFCF),
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(
        topStart = (size.value * 0.34f).dp,
        topEnd = (size.value * 0.12f).dp,
        bottomEnd = (size.value * 0.34f).dp,
        bottomStart = (size.value * 0.12f).dp
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        WheatMark(size = size * 0.58f, color = tint)
    }
}

// ---------- 兼容旧引用 ----------

@Composable
fun FlowMark(
    size: Dp = 26.dp,
    color: Color = Color(0xFFD9A441),
    accent: Color = Color(0xFF9A6B2E),
    stroke: Float = 1.35f,
    modifier: Modifier = Modifier
) = WheatMark(size, color, modifier)

@Composable
fun FlowBadge(
    size: Dp = 38.dp,
    tint: Color = Color(0xFFD9A441),
    accent: Color = Color(0xFF9A6B2E),
    background: Color = Color(0xFFFBEFCF),
    modifier: Modifier = Modifier
) = WheatBadge(size, tint, accent, background, modifier)
