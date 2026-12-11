package com.sauce.bubbleledger.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Craft
import com.sauce.bubbleledger.ui.theme.HandFont
import com.sauce.bubbleledger.ui.theme.MoneyStyle
import com.sauce.bubbleledger.ui.theme.Space
import com.sauce.bubbleledger.ui.theme.blockShape
import com.sauce.bubbleledger.ui.theme.pillShape
import com.sauce.bubbleledger.ui.theme.sheetShape

/**
 * 纸片卡片：左上 + 右下大圆角，其余小圆角 —— 像手撕下来的一张纸。
 * 这是全 App 的标志性形状，替代 Material 的均匀圆角卡片。
 */
/**
 * 纸片卡：**动漫手绘**的基础单元。
 *
 * 三个关键手法：
 *  1. 一圈可见的**墨线描边**（不是 1dp 淡灰线，而是 1.7dp 暖墨，透明度 0.72）——
 *     手绘/漫画里的物体都有明确轮廓，这是最直接的“非模板”信号；
 *  2. 不对称大圆角（左上、右下更圆），像随手撕下来的一张纸；
 *  3. 底部一层**硬投影**（无模糊、偏移 3dp），做出贴纸浮起来的错觉。
 */
@Composable
fun SheetCard(
    modifier: Modifier = Modifier,
    alt: Boolean = false,
    color: Color = Craft.colors.card,
    corner: Dp = 26.dp,
    tight: Dp = 9.dp,
    elevated: Boolean = false,
    padding: Dp = Space.md,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = Craft.colors
    val shape = if (alt) {
        RoundedCornerShape(topStart = tight, topEnd = corner, bottomEnd = tight, bottomStart = corner)
    } else {
        RoundedCornerShape(topStart = corner, topEnd = tight, bottomEnd = corner, bottomStart = tight)
    }
    val shadowOffset = 3.dp

    Column(
        modifier = modifier
            // 硬投影画在裁剪之外：drawBehind 在 clip 之前，所以不会被圆角切掉
            .drawBehind {
                val dy = shadowOffset.toPx()
                val path = Path().apply {
                    val r = corner.toPx()
                    val t = tight.toPx()
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = dy,
                            right = size.width,
                            bottom = size.height + dy,
                            topLeftCornerRadius = CornerRadius(if (alt) t else r),
                            topRightCornerRadius = CornerRadius(if (alt) r else t),
                            bottomRightCornerRadius = CornerRadius(if (alt) t else r),
                            bottomLeftCornerRadius = CornerRadius(if (alt) r else t)
                        )
                    )
                }
                drawPath(path, c.ink.copy(alpha = 0.10f))
            }
            .then(
                if (elevated) {
                    Modifier.shadow(
                        elevation = 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = c.shadowTint.copy(alpha = 0.18f),
                        spotColor = c.shadowTint.copy(alpha = 0.22f)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(color)
            .border(1.7.dp, c.ink.copy(alpha = 0.72f), shape)
            .padding(padding),
        content = content
    )
}

/** 眉标：小号、宽字距、全大写的标签。用于每块内容的顶部。 */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Craft.colors.inkFaint) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.6.sp
    )
}

/** 区块标题：左侧一道短竖线 + 楷体标题。 */
@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = Craft.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 15.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(c.rust)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = title,
            color = c.ink,
            fontFamily = HandFont,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

/**
 * 手作感进度条：轨道是细线，填充带一点毛边感（两端圆、内部有渐变）。
 */
@Composable
fun CraftBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = Craft.colors.lineSoft,
    fillColor: Color = Craft.colors.rust,
    danger: Boolean = false
) {
    val c = Craft.colors
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "bar"
    )
    val actual = if (danger) c.danger else fillColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animated > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(actual.copy(alpha = 0.75f), actual)
                        )
                    )
            )
        }
    }
}

/**
 * 图标徽标：方底小圆角 + 图标。
 * 不用「圆形底 + 图标」那种标配做法，改成不对称圆角的小纸片。
 */
@Composable
fun IconTile(
    icon: Doodle,
    tint: Color,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier,
    background: Color? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(
                RoundedCornerShape(
                    topStart = (size.value * 0.42f).dp,
                    topEnd = (size.value * 0.14f).dp,
                    bottomEnd = (size.value * 0.42f).dp,
                    bottomStart = (size.value * 0.14f).dp
                )
            )
            .background(background ?: tint.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon = icon, size = size * 0.5f, color = tint)
    }
}

/** 大额金额：楷体 + 表格数字，¥ 号缩小并与数字底对齐。 */
@Composable
fun MoneyText(
    cents: Long,
    modifier: Modifier = Modifier,
    fontSize: Int = 28,
    color: Color = Craft.colors.ink,
    showSign: Boolean = false
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = if (cents < 0 && !showSign) "" else "¥",
            color = color.copy(alpha = 0.55f),
            fontFamily = HandFont,
            fontSize = (fontSize * 0.5f).sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = (fontSize * 0.1f).dp)
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = Money.plain(kotlin.math.abs(cents)),
            color = color,
            style = MoneyStyle.copy(fontSize = fontSize.sp),
            maxLines = 1
        )
    }
}

/** 主按钮：墨色实心 + 药丸形。 */
@Composable
fun CraftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Doodle? = null
) {
    val c = Craft.colors
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(pillShape())
            .background(if (enabled) c.rust else c.line)
            .border(
                1.6.dp,
                c.ink.copy(alpha = if (enabled) 0.85f else 0.25f),
                pillShape()
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                DoodleIcon(icon, size = 16.dp, color = if (enabled) Color.White else c.inkFaint)
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled) Color.White else c.inkFaint,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

/** 细描边药丸按钮。 */
@Composable
fun GhostPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Doodle? = null,
    tint: Color = Craft.colors.inkSoft
) {
    val c = Craft.colors
    Row(
        modifier = modifier
            .clip(pillShape())
            .border(1.4.dp, c.ink.copy(alpha = 0.45f), pillShape())
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            DoodleIcon(icon, size = 12.dp, color = tint)
            Spacer(Modifier.width(4.dp))
        }
        Text(text = text, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

/** 实心药丸（选中态）：麦穗金软底 + 赭红字，不用墨黑。 */
@Composable
fun SolidPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = Craft.colors
    Box(
        modifier = modifier
            .clip(pillShape())
            .background(if (selected) c.mustard else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.6.dp, c.ink.copy(alpha = 0.8f), pillShape())
                else Modifier.border(1.2.dp, c.ink.copy(alpha = 0.3f), pillShape())
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) c.ink else c.inkSoft,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** 空状态：图标 + 楷体标题 + 说明 + 可选操作。 */
@Composable
fun EmptyBlock(
    icon: Doodle,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    val c = Craft.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        DoodleIcon(icon = icon, size = 30.dp, color = c.inkFaint)
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            color = c.ink,
            fontFamily = HandFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = subtitle,
            color = c.inkFaint,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
        if (action != null) {
            Spacer(Modifier.height(4.dp))
            action()
        }
    }
}

/** 顶栏：圆形返回按钮 + 楷体标题 + 可选副标题。 */
@Composable
fun CraftTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = Craft.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.md, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(1.dp, c.line, CircleShape)
                .background(c.card)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(Doodle.Back, size = 16.dp, color = c.ink)
        }
        Spacer(Modifier.width(Space.sm))
        Column {
            Text(
                text = title,
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 21.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(text = subtitle, color = c.inkFaint, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun CraftDialog(
    title: String,
    message: String,
    confirmText: String = "确定",
    dismissText: String = "再想想",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = Craft.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.card,
        shape = sheetShape(),
        title = {
            Text(
                text = title,
                color = c.ink,
                fontFamily = HandFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        },
        text = {
            Text(text = message, color = c.inkSoft, fontSize = 13.sp, lineHeight = 20.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText, color = c.danger, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText, color = c.inkFaint)
            }
        }
    )
}

/** 一条细分隔线，缩进对齐图标右侧。 */
@Composable
fun SoftDivider(modifier: Modifier = Modifier, startIndent: Dp = 0.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(1.dp)
            .background(Craft.colors.lineSoft)
    )
}

// 兼容旧名
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    color: Color = Craft.colors.card,
    corner: Dp = 22.dp,
    padding: Dp = Space.md,
    showBorder: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) = SheetCard(modifier, color = color, corner = corner, padding = padding, content = content)

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) = SectionHeading(title, modifier, trailing)

@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = Craft.colors.lineSoft,
    fillColor: Color = Craft.colors.rust,
    danger: Boolean = false
) = CraftBar(fraction, modifier, height, trackColor, fillColor, danger)

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Doodle? = null
) = CraftButton(text, onClick, modifier, enabled, icon)

@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) = CraftTopBar(title, onBack, modifier, subtitle, trailing)

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确定",
    dismissText: String = "再想想",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) = CraftDialog(title, message, confirmText, dismissText, onConfirm, onDismiss)

@Composable
fun ChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Doodle? = null
) = SolidPill(text, selected, onClick, modifier)

@Composable
fun EmptyHint(
    icon: Doodle,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) = EmptyBlock(icon, title, subtitle, modifier, action)
