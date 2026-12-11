package com.sauce.bubbleledger.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.sauce.bubbleledger.data.Prefs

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

/**
 * 把「外观」设置解析成实际是否走深色。
 *
 * 0 跟随系统、1 浅色、2 深色。默认是 1 —— 纸感浅色是这个 App 的主形态，
 * 手机系统开了深色也不该把界面翻成黑底，除非用户自己选。
 */
@Composable
fun resolveDarkTheme(themeMode: Int): Boolean = when (themeMode) {
    Prefs.THEME_DARK -> true
    Prefs.THEME_LIGHT -> false
    else -> isSystemInDarkTheme()
}

@Composable
fun CraftTheme(
    themeMode: Int = Prefs.THEME_LIGHT,
    content: @Composable () -> Unit
) {
    val dark = resolveDarkTheme(themeMode)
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
fun BubbleTheme(
    themeMode: Int = Prefs.THEME_LIGHT,
    content: @Composable () -> Unit
) = CraftTheme(themeMode = themeMode, content = content)

@Composable
fun WaterTheme(
    themeMode: Int = Prefs.THEME_LIGHT,
    content: @Composable () -> Unit
) = CraftTheme(themeMode = themeMode, content = content)

@Composable
fun WheatTheme(
    themeMode: Int = Prefs.THEME_LIGHT,
    content: @Composable () -> Unit
) = CraftTheme(themeMode = themeMode, content = content)
