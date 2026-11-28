package com.sauce.bubbleledger

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

/**
 * 小组件「桌面选择器里看不到」的回归测试。
 *
 * Robolectric 不解析 manifest 的 receiver，`installedProviders` 恒为空，
 * 不能拿来判断真机。所以这里直接校验配置文件与类：
 *  - widget info XML 必备字段（缺 previewImage 时 MIUI/ColorOS 会不显示）
 *  - initialLayout 必须能 inflate（不能 inflate 时系统直接丢弃组件）
 *  - receiver / widget 类真实存在可实例化（加载失败会静默不显示）
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetDiscoveryTest {

    private data class WidgetInfo(
        val tag: String,
        val attrs: Map<String, String>
    )

    private fun loadWidgetInfo(): WidgetInfo {
        val ctx: Context = RuntimeEnvironment.getApplication()
        val resId = ctx.resources.getIdentifier("bubble_widget_info", "xml", ctx.packageName)
        assertTrue("必须能找到 @xml/bubble_widget_info", resId != 0)

        val parser = ctx.resources.getXml(resId)
        var tag: String? = null
        val attrs = mutableMapOf<String, String>()
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && tag == null) {
                tag = parser.name
                for (i in 0 until parser.attributeCount) {
                    // 去掉 android: 前缀，只留本地名
                    val raw = parser.getAttributeName(i)
                    val local = raw.substringAfter(':')
                    attrs[local] = parser.getAttributeValue(i) ?: ""
                }
            }
            ev = parser.next()
        }
        parser.close()
        return WidgetInfo(requireNotNull(tag), attrs)
    }

    @Test
    fun `widget info 必备字段齐全`() {
        val info = loadWidgetInfo()
        assertEquals("appwidget-provider", info.tag)
        println("widget attrs = ${info.attrs}")

        listOf(
            "minWidth", "minHeight", "initialLayout", "resizeMode",
            "widgetCategory", "description", "previewImage"
        ).forEach { key ->
            assertTrue("widget info 缺字段 $key", info.attrs.containsKey(key))
        }
    }

    @Test
    fun `initialLayout 能 inflate`() {
        val info = loadWidgetInfo()
        val raw = info.attrs.getValue("initialLayout")
        println("initialLayout raw = $raw")

        val ctx: Context = RuntimeEnvironment.getApplication()
        val id = resolveRef(ctx, raw, "layout")
        val view = android.view.LayoutInflater.from(ctx).inflate(id, null)
        assertNotNull("initialLayout 必须能 inflate，否则系统丢弃组件", view)
        println("inflated = ${view.javaClass.name}")
    }

    @Test
    fun `previewImage 能解析成 drawable`() {
        val info = loadWidgetInfo()
        val raw = info.attrs.getValue("previewImage")
        println("previewImage raw = $raw")
        val ctx: Context = RuntimeEnvironment.getApplication()
        val id = resolveRef(ctx, raw, "drawable")
        val drawable = ctx.getDrawable(id)
        assertNotNull("previewImage 必须是可用 drawable", drawable)
    }

    @Test
    fun `description 不是空字符串`() {
        val info = loadWidgetInfo()
        val raw = info.attrs.getValue("description")
        val ctx: Context = RuntimeEnvironment.getApplication()
        val id = resolveRef(ctx, raw, "string")
        val text = ctx.getString(id)
        println("description = $text")
        assertTrue("description 不能为空", text.isNotBlank())
    }

    /** 解析 @7f0a0001 或 @xml/xxx 两种写法的资源引用。 */
    private fun resolveRef(ctx: Context, raw: String, expectedType: String): Int {
        val trimmed = raw.trim()
        if (trimmed.startsWith("@")) {
            val body = trimmed.removePrefix("@")
            body.toIntOrNull()?.let { return it }
            // @xml/name 形式
            val name = body.substringAfter('/', body)
            val id = ctx.resources.getIdentifier(name, expectedType, ctx.packageName)
            assertTrue("无法解析引用 $raw", id != 0)
            return id
        }
        error("引用格式非法: $raw")
    }

    @Test
    fun `receiver 类存在且可实例化`() {
        val cls = Class.forName("com.sauce.bubbleledger.widget.BubbleWidgetReceiver")
        val instance = cls.getDeclaredConstructor().newInstance()
        assertTrue(
            "必须是 AppWidgetProvider 子类",
            instance is android.appwidget.AppWidgetProvider
        )
        println("receiver ok = ${cls.name}")
    }

    @Test
    fun `Glance widget 实现类存在`() {
        val cls = Class.forName("com.sauce.bubbleledger.widget.BubbleWidget")
        val instance = cls.getDeclaredConstructor().newInstance()
        assertTrue(instance is androidx.glance.appwidget.GlanceAppWidget)
    }
}
