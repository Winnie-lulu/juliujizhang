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
    // 动漫手绘方向：底色是奶油纸，卡片是纯白 —— 这样 1.7dp 的墨线描边才立得住。
    paper = Color(0xFFFDF3E2),
    paperDeep = Color(0xFFF6E7CB),
    card = Color(0xFFFFFFFF),
    cardRaised = Color(0xFFFFFFFF),
    line = Color(0xFFE7D6B4),
    lineSoft = Color(0xFFF4E8D2),

    ink = Color(0xFF3A332A),
    inkSoft = Color(0xFF736655),
    inkFaint = Color(0xFFA3957F),

    // 赭红：暖，用于强调与警示
    rust = Color(0xFFC2654A),
    rustDeep = Color(0xFF9A4A31),
    rustSoft = Color(0xFFF8E5DA),
    // 麦绿：收成、达成
    olive = Color(0xFF7A9159),
    oliveDeep = Color(0xFF566B3C),
    oliveSoft = Color(0xFFEDF1E0),
    // 麦穗金：主色，大面积暖黄
    mustard = Color(0xFFD9A441),
    mustardSoft = Color(0xFFFBEFCF),
    slate = Color(0xFF7A8F99),
    slateSoft = Color(0xFFEDF0F1),
    plum = Color(0xFF9A7D8B),
    plumSoft = Color(0xFFF0E8ED),

    danger = Color(0xFFB8503A),
    dangerSoft = Color(0xFFF9E4DD),
    success = Color(0xFF628044),
    successSoft = Color(0xFFEAF0DF),

    glowTop = Color(0xFFFFF6E3),
    glowBottom = Color(0xFFF8EDD6),
    shadowTint = Color(0xFF9A8558),
)

/**
 * 夜间模式：**暖褐纸底**，不是纯黑。
 *
 * 麦穗主题的夜里应该是灯下的旧纸，而不是关灯的房间——
 * 所以底色带明显的棕黄，卡片只比底色亮一档，靠暖金和赭红提神。
 */
val DarkCraft = CraftColors(
    paper = Color(0xFF2A2317),
    paperDeep = Color(0xFF201A11),
    card = Color(0xFF342B1D),
    cardRaised = Color(0xFF3E3424),
    line = Color(0xFF52452F),
    lineSoft = Color(0xFF362D1E),

    ink = Color(0xFFF3ECDD),
    inkSoft = Color(0xFFC3B69F),
    inkFaint = Color(0xFF8E8168),

    rust = Color(0xFFE08D68),
    rustDeep = Color(0xFFEFA584),
    rustSoft = Color(0xFF3D2A1C),
    olive = Color(0xFFA7BE85),
    oliveDeep = Color(0xFFC3D6A4),
    oliveSoft = Color(0xFF2A3420),
    mustard = Color(0xFFE8BE72),
    mustardSoft = Color(0xFF3A2E18),
    slate = Color(0xFF9DB2BC),
    slateSoft = Color(0xFF232B2C),
    plum = Color(0xFFBE9FB0),
    plumSoft = Color(0xFF312326),

    danger = Color(0xFFE8846A),
    dangerSoft = Color(0xFF40251B),
    success = Color(0xFFA7BE85),
    successSoft = Color(0xFF2A3420),

    glowTop = Color(0xFF2C2417),
    glowBottom = Color(0xFF1E1810),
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
