package com.sauce.bubbleledger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 「聚流记账」—— 水元素配色。
 *
 * 取意：多条细流汇成一处。所以主色是水的青蓝，深色是静水的墨青，
 * 强调色用浅水面的月白与一点暖金（阳光落在水面上）。
 * 低饱和、冷底、留白多，避免花哨。
 */
object Ink {
    // 底色：带一点青的纸白，而不是暖米色
    val Paper = Color(0xFFF6FAFB)       // 水面薄雾
    val PaperDeep = Color(0xFFEAF2F5)   // 稍深一档
    val Card = Color(0xFFFDFEFE)        // 近白
    val Line = Color(0xFFDFEAEE)        // 分界

    // 文字：深水色，不用纯黑
    val Primary = Color(0xFF1E3A44)     // 静水深青
    val Secondary = Color(0xFF5D7C87)   // 中景水色
    val Tertiary = Color(0xFF96AFB8)    // 远处水色

    // 主色：流水青
    val Water = Color(0xFF3E8EA6)       // 主流
    val WaterSoft = Color(0xFFDDEDF2)
    val WaterDeep = Color(0xFF255E71)

    // 辅色
    val Deep = Color(0xFF33697C)        // 深流
    val DeepSoft = Color(0xFFD9E8EC)
    val Mist = Color(0xFF7FA9B8)        // 雾
    val MistSoft = Color(0xFFE6F0F3)
    val Sand = Color(0xFFC9A87C)        // 沙岸（暖一点的对照色）
    val SandSoft = Color(0xFFF4ECE0)

    // 语义色
    const val AlertHex = 0xFFC4614A
    val Alert = Color(AlertHex)
    val AlertSoft = Color(0xFFF7E3DE)
    val Good = Color(0xFF3F8A78)
    val GoodSoft = Color(0xFFDDEEE9)

    // 兼容旧命名（避免大面积改动）
    val Green2 = Good
    val GoodDeep = Color(0xFF2D6A5C)
    val Coral = Water
    val CoralSoft = WaterSoft
    val Sage = Good
    val SageSoft = GoodSoft
    val Lilac = Deep
    val LilacSoft = DeepSoft
    val Butter = Sand
    val ButterSoft = SandSoft
    val Blush = Sand
    val BlushSoft = SandSoft
    val Sky = Mist
    val SkySoft = MistSoft
    val Wheat = Water
    val WheatSoft = WaterSoft
    val WheatDeep = WaterDeep
    val Clay = Sand
    val ClaySoft = SandSoft
    val Leaf = Good
    val LeafSoft = GoodSoft
    val LeafDeep = GoodDeep
    val Plum = Deep
    val PlumSoft = DeepSoft
}

/** 分类可选配色。 */
val CATEGORY_PALETTE = listOf(
    Ink.Water, Ink.Good, Ink.Sand, Ink.Mist, Ink.Deep, Ink.WaterDeep
)

fun softOf(color: Long): Color = when (Color(color)) {
    Ink.Water -> Ink.WaterSoft
    Ink.Good -> Ink.GoodSoft
    Ink.Sand -> Ink.SandSoft
    Ink.Mist -> Ink.MistSoft
    Ink.Deep -> Ink.DeepSoft
    Ink.WaterDeep -> Ink.WaterSoft
    else -> Color(color).copy(alpha = 0.14f)
}

val BubbleShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private val BubbleTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun WaterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink.Primary,
            onPrimary = Color.White,
            primaryContainer = Ink.WaterSoft,
            onPrimaryContainer = Ink.Primary,
            secondary = Ink.Water,
            onSecondary = Color.White,
            background = Ink.Paper,
            onBackground = Ink.Primary,
            surface = Ink.Card,
            onSurface = Ink.Primary,
            surfaceVariant = Ink.PaperDeep,
            onSurfaceVariant = Ink.Secondary,
            outline = Ink.Line,
            outlineVariant = Ink.Line,
            error = Ink.Alert
        ),
        shapes = BubbleShapes,
        typography = BubbleTypography,
        content = content
    )
}

/** 兼容旧调用。 */
@Composable
fun WheatTheme(content: @Composable () -> Unit) = WaterTheme(content)

@Composable
fun BubbleTheme(content: @Composable () -> Unit) = WaterTheme(content)
