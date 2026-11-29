package com.sauce.bubbleledger.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private fun craftScheme(c: CraftColors, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = c.ink,
        onPrimary = c.paper,
        primaryContainer = c.rustSoft,
        onPrimaryContainer = c.rustDeep,
        secondary = c.olive,
        onSecondary = c.paper,
        secondaryContainer = c.oliveSoft,
        onSecondaryContainer = c.oliveDeep,
        tertiary = c.mustard,
        onTertiary = c.ink,
        background = c.paper,
        onBackground = c.ink,
        surface = c.card,
        onSurface = c.ink,
        surfaceVariant = c.paperDeep,
        onSurfaceVariant = c.inkSoft,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.cardRaised,
        surfaceContainerLow = c.paper,
        outline = c.line,
        outlineVariant = c.lineSoft,
        error = c.danger,
        onError = Color.White,
        errorContainer = c.dangerSoft,
        onErrorContainer = c.danger
    )
} else {
    lightColorScheme(
        primary = c.ink,
        onPrimary = Color.White,
        primaryContainer = c.rustSoft,
        onPrimaryContainer = c.rustDeep,
        secondary = c.olive,
        onSecondary = Color.White,
        secondaryContainer = c.oliveSoft,
        onSecondaryContainer = c.oliveDeep,
        tertiary = c.mustard,
        onTertiary = c.ink,
        background = c.paper,
        onBackground = c.ink,
        surface = c.card,
        onSurface = c.ink,
        surfaceVariant = c.paperDeep,
        onSurfaceVariant = c.inkSoft,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.cardRaised,
        surfaceContainerLow = c.paper,
        outline = c.line,
        outlineVariant = c.lineSoft,
        error = c.danger,
        onError = Color.White,
        errorContainer = c.dangerSoft,
        onErrorContainer = c.danger
    )
}

@Composable
fun CraftTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val craft = if (dark) DarkCraft else LightCraft
    CompositionLocalProvider(LocalCraft provides craft) {
        MaterialTheme(
            colorScheme = craftScheme(craft, dark),
            typography = CraftTypography,
            shapes = CraftShapes,
            content = content
        )
    }
}

/** 便捷访问器。 */
object Craft {
    val colors: CraftColors
        @Composable get() = LocalCraft.current
}

// 兼容旧调用
@Composable
fun BubbleTheme(content: @Composable () -> Unit) = CraftTheme(content = content)

@Composable
fun WaterTheme(content: @Composable () -> Unit) = CraftTheme(content = content)

@Composable
fun WheatTheme(content: @Composable () -> Unit) = CraftTheme(content = content)
