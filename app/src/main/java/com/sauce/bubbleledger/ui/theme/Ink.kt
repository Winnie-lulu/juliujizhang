package com.sauce.bubbleledger.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 旧配色名的兼容层。
 *
 * 新的设计系统在 [CraftColors]，这里把旧名映射过去，
 * 让尚未重写的页面也能正常工作。新代码请直接用 `Craft.colors`。
 */
object Ink {
    val Paper: Color @Composable get() = Craft.colors.paper
    val PaperDeep: Color @Composable get() = Craft.colors.paperDeep
    val Card: Color @Composable get() = Craft.colors.card
    val Line: Color @Composable get() = Craft.colors.line

    val Primary: Color @Composable get() = Craft.colors.ink
    val Secondary: Color @Composable get() = Craft.colors.inkSoft
    val Tertiary: Color @Composable get() = Craft.colors.inkFaint

    val Water: Color @Composable get() = Craft.colors.rust
    val WaterSoft: Color @Composable get() = Craft.colors.rustSoft
    val WaterDeep: Color @Composable get() = Craft.colors.rustDeep

    val Deep: Color @Composable get() = Craft.colors.slate
    val DeepSoft: Color @Composable get() = Craft.colors.slateSoft
    val Mist: Color @Composable get() = Craft.colors.inkFaint
    val MistSoft: Color @Composable get() = Craft.colors.slateSoft
    val Sand: Color @Composable get() = Craft.colors.mustard
    val SandSoft: Color @Composable get() = Craft.colors.mustardSoft

    val Alert: Color @Composable get() = Craft.colors.danger
    val AlertSoft: Color @Composable get() = Craft.colors.dangerSoft
    val Good: Color @Composable get() = Craft.colors.success
    val GoodSoft: Color @Composable get() = Craft.colors.successSoft
    val GoodDeep: Color @Composable get() = Craft.colors.oliveDeep

    // 别名（旧代码里各处用过）
    val Coral: Color @Composable get() = Craft.colors.rust
    val CoralSoft: Color @Composable get() = Craft.colors.rustSoft
    val Sage: Color @Composable get() = Craft.colors.olive
    val SageSoft: Color @Composable get() = Craft.colors.oliveSoft
    val Lilac: Color @Composable get() = Craft.colors.plum
    val LilacSoft: Color @Composable get() = Craft.colors.plumSoft
    val Butter: Color @Composable get() = Craft.colors.mustard
    val ButterSoft: Color @Composable get() = Craft.colors.mustardSoft
    val Blush: Color @Composable get() = Craft.colors.rust
    val BlushSoft: Color @Composable get() = Craft.colors.rustSoft
    val Sky: Color @Composable get() = Craft.colors.slate
    val SkySoft: Color @Composable get() = Craft.colors.slateSoft
    val Wheat: Color @Composable get() = Craft.colors.mustard
    val WheatSoft: Color @Composable get() = Craft.colors.mustardSoft
    val WheatDeep: Color @Composable get() = Craft.colors.rustDeep
    val Clay: Color @Composable get() = Craft.colors.rust
    val ClaySoft: Color @Composable get() = Craft.colors.rustSoft
    val Leaf: Color @Composable get() = Craft.colors.olive
    val LeafSoft: Color @Composable get() = Craft.colors.oliveSoft
    val LeafDeep: Color @Composable get() = Craft.colors.oliveDeep
    val Plum: Color @Composable get() = Craft.colors.plum
    val PlumSoft: Color @Composable get() = Craft.colors.plumSoft
    val Green2: Color @Composable get() = Craft.colors.oliveDeep
}

/** 旧调用点用的调色板。 */
@Composable
fun categoryPalette(): List<Color> = craftPalette()
