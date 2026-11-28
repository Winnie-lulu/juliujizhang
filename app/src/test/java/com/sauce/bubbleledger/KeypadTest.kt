package com.sauce.bubbleledger

import com.sauce.bubbleledger.data.Money
import com.sauce.bubbleledger.ui.screens.appendKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** 自绘数字键盘的输入规则（纯函数，不依赖 UI）。 */
class KeypadTest {

    private fun type(keys: String): String {
        var text = ""
        keys.forEach { text = appendKey(text, it.toString()) }
        return text
    }

    @Test
    fun `正常录入小数`() {
        assertEquals("12.5", type("12.5"))
        assertEquals(1250L, Money.parseInput(type("12.5")))
    }

    @Test
    fun `第二个小数点被忽略`() {
        assertEquals("12.5", type("12.5."))
    }

    @Test
    fun `小数最多两位`() {
        assertEquals("12.50", type("12.509"))
    }

    @Test
    fun `退格删除一位`() {
        assertEquals("12.5", appendKey("12.50", "⌫"))
        assertEquals("", appendKey("1", "⌫"))
        assertEquals("", appendKey("", "⌫"))
    }

    @Test
    fun `先输小数点自动补零`() {
        assertEquals("0.", appendKey("", "."))
        assertEquals("0.5", appendKey(appendKey("", "."), "5"))
    }

    @Test
    fun `整数最多七位`() {
        assertEquals(7, type("9999999999").length)
        assertEquals("9999999", type("9999999999"))
    }

    @Test
    fun `首位零被替换`() {
        assertEquals("5", appendKey("0", "5"))
        assertEquals("0.", appendKey("0", "."))
    }
}
