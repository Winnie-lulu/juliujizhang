package com.sauce.bubbleledger

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 分类颜色在 Compose 与数据库之间来回转换。
 *
 * 背景：`Color.value` 是 64 位打包值（低 32 位是色彩空间 id，sRGB 为 0），
 * 而 `Color(Long)` 只把低 32 位当 ARGB。直接把 `.value.toLong()` 存库，
 * 读回来就是**全透明** —— 分类建出来了，但看不见。
 */
class ColorRoundTripTest {

    /** 库里只存 32 位 ARGB，必须这样写。 */
    private fun toStoredArgb(color: Color): Long = color.toArgb().toLong() and 0xFFFFFFFFL

    @Test
    fun `toArgb 往返完全一致`() {
        val original = Color(0xFFD9A441)
        val restored = Color(toStoredArgb(original))

        assertEquals(original.toArgb(), restored.toArgb())
        assertEquals(1f, restored.alpha)
    }

    @Test
    fun `value_toLong 往返会丢 alpha 这是反例`() {
        val original = Color(0xFFD9A441)
        val restored = Color(original.value.toLong())

        // 证明旧写法确实是错的，防止有人改回去
        assertNotEquals(
            "旧写法必须还原不出原色，否则这条测试没有意义",
            original.toArgb(),
            restored.toArgb()
        )
        assertEquals("旧写法会把 alpha 抹成 0", 0f, restored.alpha)
    }

    @Test
    fun `所有调色板颜色存取后都不透明`() {
        val palette = listOf(
            0xFFC2654AL, // rust
            0xFF7A9159L, // olive
            0xFFD9A441L, // mustard
            0xFF7A8F99L, // slate
            0xFF9A7D8BL  // plum
        )
        palette.forEach { argb ->
            val roundTrip = Color(toStoredArgb(Color(argb))).toArgb().toLong() and 0xFFFFFFFFL
            assertEquals("0x${argb.toString(16)} 往返后变了", argb, roundTrip)
            assertTrue("alpha 必须是满的", (roundTrip ushr 24) == 0xFFL)
        }
    }

    @Test
    fun `库里已有的透明颜色能被识别出来`() {
        // 用户用 5.2 之前的版本建过分类，颜色可能是这种打包值
        val brokenValue = Color(0xFFD9A441).value.toLong()
        val restored = Color(brokenValue)
        assertEquals("这种值读出来就是透明，需要迁移修复", 0f, restored.alpha)
    }
}
