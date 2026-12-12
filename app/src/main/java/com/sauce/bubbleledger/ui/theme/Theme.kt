package com.sauce.bubbleledger.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.R

/**
 * 「温暖手作感」设计系统。
 *
 * 三个反「AI 默认脸」的核心决策：
 *
 * 1. **字体分两套**：标题与大额数字用霞鹜文楷（手写楷体，SIL OFL），
 *    正文用系统 sans。楷体的笔锋是这套 UI 的性格来源。
 * 2. **圆角分三档语言**，不是所有容器一个圆角：
 *    - 药丸（Pill）：标签、按钮、小徽章
 *    - 纸片（Sheet）：卡片、面板 —— 只用左上和右下大圆角，其余小圆角，像手撕的纸
 *    - 圆角块（Block）：图标底、输入框
 * 3. **暖纸底色 + 亚麻纹理**，不是纯白或冷灰平面。
 */

// ---------- 字体 ----------

/** 标题/数字：霞鹜文楷（子集化后 362KB） */
val HandFont = FontFamily(
    Font(R.font.wenkai_regular, FontWeight.Normal),
    Font(R.font.wenkai_medium, FontWeight.Medium)
)

/** 正文：系统 sans（中文渲染最稳，零体积） */
val TextFont = FontFamily.SansSerif

// ---------- 配色：暖纸 · 赭石 · 橄榄 ----------

@Immutable
data class CraftColors(
    // 底
    val paper: Color,
    val paperDeep: Color,
    val card: Color,
    val cardRaised: Color,
    val line: Color,
    val lineSoft: Color,
    // 字
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    // 强调（稀缺使用）
    val rust: Color,
    val rustDeep: Color,
    val rustSoft: Color,
    val olive: Color,
    val oliveDeep: Color,
    val oliveSoft: Color,
    val mustard: Color,
    val mustardSoft: Color,
    val slate: Color,
    val slateSoft: Color,
    val plum: Color,
    val plumSoft: Color,
    // 语义
    val danger: Color,
    val dangerSoft: Color,
    val success: Color,
    val successSoft: Color,
    // 氛围
    val glowTop: Color,
    val glowBottom: Color,
    val shadowTint: Color,
)

val LightCraft = CraftColors(
    // 聚流：晨雾一样的浅青灰底 + 纯白卡片。
    // 主色是「水位线」的蓝绿，支出用珊瑚红，收入用海绿。
    paper = Color(0xFFEFF7F8),
    paperDeep = Color(0xFFE2EFF2),
    card = Color(0xFFFFFFFF),
    cardRaised = Color(0xFFFFFFFF),
    line = Color(0xFFD2E4E8),
    lineSoft = Color(0xFFE7F1F3),

    ink = Color(0xFF1F3A42),
    inkSoft = Color(0xFF4F707B),
    inkFaint = Color(0xFF8AA6AF),

    // 珊瑚红：支出 / 警示
    rust = Color(0xFFE2705A),
    rustDeep = Color(0xFFB8543F),
    rustSoft = Color(0xFFFBEAE4),
    // 海绿：收入 / 达成
    olive = Color(0xFF3F8F76),
    oliveDeep = Color(0xFF2C6B58),
    oliveSoft = Color(0xFFE4F2EC),
    // 水面蓝：主色
    mustard = Color(0xFF3FA3B5),
    mustardSoft = Color(0xFFE3F4F7),
    slate = Color(0xFF6B8CA6),
    slateSoft = Color(0xFFE8F0F5),
    plum = Color(0xFF7E7FA8),
    plumSoft = Color(0xFFECECF6),

    danger = Color(0xFFD5533F),
    dangerSoft = Color(0xFFFAE6E1),
    success = Color(0xFF3F8F76),
    successSoft = Color(0xFFE4F2EC),

    glowTop = Color(0xFFE6F4F6),
    glowBottom = Color(0xFFEFF7F8),
    shadowTint = Color(0xFF4A6B75),
)

/**
 * 夜间模式：**深水底**，不是纯黑。
 *
 * 聚流的夜里像站在水边看倒影：底色是偏青的深墨，卡片略亮一档，
 * 靠水面蓝和海绿提神。
 */
val DarkCraft = CraftColors(
    paper = Color(0xFF10262B),
    paperDeep = Color(0xFF0B1C21),
    card = Color(0xFF17323A),
    cardRaised = Color(0xFF1E3D46),
    line = Color(0xFF2A4C56),
    lineSoft = Color(0xFF193138),

    ink = Color(0xFFE6F2F4),
    inkSoft = Color(0xFFA9C4CA),
    inkFaint = Color(0xFF7898A0),

    rust = Color(0xFFF09075),
    rustDeep = Color(0xFFF7A88E),
    rustSoft = Color(0xFF3A231D),
    olive = Color(0xFF6FC1A5),
    oliveDeep = Color(0xFF95D6BE),
    oliveSoft = Color(0xFF17332A),
    mustard = Color(0xFF63C4D6),
    mustardSoft = Color(0xFF143038),
    slate = Color(0xFF8FB4CC),
    slateSoft = Color(0xFF152B33),
    plum = Color(0xFFA9A9D6),
    plumSoft = Color(0xFF1F2036),

    danger = Color(0xFFF08A72),
    dangerSoft = Color(0xFF3A201B),
    success = Color(0xFF6FC1A5),
    successSoft = Color(0xFF17332A),

    glowTop = Color(0xFF15303A),
    glowBottom = Color(0xFF0E2228),
    shadowTint = Color(0xFF000000),
)

val LocalCraft = staticCompositionLocalOf { LightCraft }

/** 分类可选配色。 */
@Composable
fun craftPalette(): List<Color> = with(LocalCraft.current) {
    listOf(rust, olive, mustard, slate, plum)
}

@Composable
fun softOf(color: Color): Color = with(LocalCraft.current) {
    when (color) {
        rust -> rustSoft
        olive -> oliveSoft
        mustard -> mustardSoft
        slate -> slateSoft
        plum -> plumSoft
        else -> color.copy(alpha = 0.14f)
    }
}

// ---------- 形状：三档语言 ----------

/**
 * 纸片形：左上、右下大圆角，其余小 —— 像撕下来的一张纸。
 * 这是本 App 的标志性形状语言。
 */
fun sheetShape(corner: Int = 22, tight: Int = 6) = RoundedCornerShape(
    topStart = corner.dp,
    topEnd = tight.dp,
    bottomEnd = corner.dp,
    bottomStart = tight.dp
)

/** 反向纸片（右上、左下大圆角），用于交替节奏。 */
fun sheetShapeAlt(corner: Int = 22, tight: Int = 6) = RoundedCornerShape(
    topStart = tight.dp,
    topEnd = corner.dp,
    bottomEnd = tight.dp,
    bottomStart = corner.dp
)

fun pillShape() = RoundedCornerShape(percent = 50)

fun blockShape(radius: Int = 12) = RoundedCornerShape(radius.dp)

// Material 3 的 Shapes，仍然给系统组件一套一致的值
val CraftShapes = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// ---------- 排版：强层级 ----------

private val tightHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

val CraftTypography = Typography(
    // 大额数字 / 页面主标题 —— 楷体，字距收紧
    displayLarge = TextStyle(
        fontFamily = HandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 44.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum",
        lineHeightStyle = tightHeight
    ),
    displayMedium = TextStyle(
        fontFamily = HandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum",
        lineHeightStyle = tightHeight
    ),
    displaySmall = TextStyle(
        fontFamily = HandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 27.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    // 区块标题 —— 楷体
    headlineMedium = TextStyle(
        fontFamily = HandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = HandFont,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    // 正文 —— 系统 sans
    titleMedium = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5f.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    // 眉标（全大写 + 宽字距）
    labelLarge = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp
    ),
    labelMedium = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = TextFont,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.4.sp
    )
)

/** 金额专用：楷体 + 表格数字，保证数字等宽不跳动。 */
val MoneyStyle = TextStyle(
    fontFamily = HandFont,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
    letterSpacing = (-0.6).sp
)

// ---------- 间距 ----------

object Space {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}
