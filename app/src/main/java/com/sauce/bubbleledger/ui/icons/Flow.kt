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
 * 品牌标识：**「丰」**。
 *
 * 字形本身就是麦穗垂穗的象形——横画是麦行，竖画是麦茎，
 * 意思又正好对上「丰收 / 丰年」，和「麦穗记账」互为注解。
 *
 * 为什么不用麦穗线稿或谷仓：
 *  - 麦穗线稿在 16dp 会糊成几根细线；
 *  - 谷仓的屋顶 + 门 + 侧墙在三四个像素里会变成黑块；
 *  - 「丰」只有 4 笔，结构极简，缩到 14dp 仍认得出。
 */
@Composable
fun WheatMark(
    size: Dp = 26.dp,
    color: Color = Color(0xFFD9A441),
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_feng),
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
