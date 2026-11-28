package com.sauce.bubbleledger.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
import com.sauce.bubbleledger.ui.theme.Ink

/** 白卡片：没有阴影，只靠 1px 细边和圆角分层，更接近手账质感。 */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    color: Color = Ink.Card,
    corner: Dp = 22.dp,
    padding: Dp = 16.dp,
    showBorder: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(corner))
            .background(color)
            .then(
                if (showBorder) Modifier.border(1.dp, Ink.Line, RoundedCornerShape(corner))
                else Modifier
            )
            .padding(padding),
        content = content
    )
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Ink.Primary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** 圆角进度条。danger 时变红。 */
@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color = Ink.PaperDeep,
    fillColor: Color = Ink.Coral,
    danger: Boolean = false
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animated > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (danger) Ink.Alert else fillColor)
            )
        }
    }
}

/** 方底圆角图标容器，比圆形更利落。 */
@Composable
fun IconTile(
    icon: Doodle,
    tint: Color,
    background: Color = Color.Transparent,
    size: Dp = 42.dp,
    corner: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(if (background == Color.Transparent) tint.copy(alpha = 0.12f) else background),
        contentAlignment = Alignment.Center
    ) {
        DoodleIcon(icon = icon, size = size * 0.52f, color = tint)
    }
}

@Composable
fun MoneyText(
    cents: Long,
    modifier: Modifier = Modifier,
    fontSize: Int = 24,
    color: Color = Ink.Primary,
    weight: FontWeight = FontWeight.Bold
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            text = "¥",
            color = color.copy(alpha = 0.7f),
            fontSize = (fontSize * 0.52f).sp,
            fontWeight = weight,
            modifier = Modifier.padding(bottom = (fontSize * 0.12f).dp)
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = Money.plain(kotlin.math.abs(cents)),
            color = color,
            fontSize = fontSize.sp,
            fontWeight = weight,
            letterSpacing = (-0.6).sp,
            maxLines = 1
        )
    }
}

/** 主按钮：墨色实心，比粉渐变克制。 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Doodle? = null
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Ink.Primary else Ink.Line)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                DoodleIcon(icon, size = 17.dp, color = if (enabled) Color.White else Ink.Tertiary)
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled) Color.White else Ink.Tertiary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun GhostPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Doodle? = null,
    tint: Color = Ink.Secondary
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, Ink.Line, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            DoodleIcon(icon, size = 13.dp, color = tint)
            Spacer(Modifier.width(4.dp))
        }
        Text(text = text, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

/** 已选中的实心胶囊。 */
@Composable
fun ChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Doodle? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) Ink.Primary else Ink.Card)
            .then(if (selected) Modifier else Modifier.border(1.dp, Ink.Line, CircleShape))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            DoodleIcon(icon, size = 13.dp, color = if (selected) Color.White else Ink.Secondary)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            color = if (selected) Color.White else Ink.Secondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun EmptyHint(
    icon: Doodle,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Ink.PaperDeep),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(icon, size = 24.dp, color = Ink.Tertiary)
        }
        Text(text = title, color = Ink.Primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(
            text = subtitle,
            color = Ink.Tertiary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp
        )
        if (action != null) {
            Spacer(Modifier.height(2.dp))
            action()
        }
    }
}

@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .border(1.dp, Ink.Line, CircleShape)
                .background(Ink.Card)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            DoodleIcon(Doodle.Back, size = 17.dp, color = Ink.Primary)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = title, color = Ink.Primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(text = subtitle, color = Ink.Tertiary, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "确定",
    dismissText: String = "再想想",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Ink.Card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(text = title, color = Ink.Primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(text = message, color = Ink.Secondary, fontSize = 13.sp, lineHeight = 20.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = confirmText, color = Ink.Alert, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismissText, color = Ink.Tertiary)
            }
        }
    )
}
