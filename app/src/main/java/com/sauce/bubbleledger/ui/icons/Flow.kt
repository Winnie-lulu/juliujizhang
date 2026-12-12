package com.sauce.bubbleledger.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sauce.bubbleledger.R

/**
 * 品牌标识：**水彩徽章**（水滴汇入江流）。
 *
 * 这张图是用户自己给的，已经是成品：圆形、白底、深青圆环、青绿河流、
 * 品红与土黄两条支流。所以这里**不加任何 tint**——染色会把水彩的层次压成
 * 一个单色块，正是之前「红色水滴像血」那种错误的根源。
 *
 * dp 尺寸只决定成品画多大，图形本身的细节比例由 PNG 负责。
 */
@Composable
fun WheatMark(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(R.drawable.ic_brand_water),
        contentDescription = "聚流记账",
        modifier = modifier.size(size)
    )
}

/** 圆形底托里的徽章，用于需要一点体积感的页头。 */
@Composable
fun WheatBadge(
    size: Dp = 38.dp,
    background: Color = Color(0xFFFFFFFF),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        WheatMark(size = size * 0.92f)
    }
}

// ---------- 兼容旧引用 ----------

@Composable
fun FlowMark(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) = WheatMark(size, modifier)

@Composable
fun FlowBadge(
    size: Dp = 38.dp,
    background: Color = Color(0xFFFFFFFF),
    modifier: Modifier = Modifier
) = WheatBadge(size, background, modifier)
