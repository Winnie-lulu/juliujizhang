package com.sauce.bubbleledger

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.ui.icons.FlowBadge
import com.sauce.bubbleledger.ui.icons.FlowMark
import com.sauce.bubbleledger.ui.screens.WaterCup
import com.sauce.bubbleledger.ui.theme.Ink
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** 水纹标识与水位杯的各尺寸对照。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WheatRenderTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun Sheet() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.Paper)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("水纹标识 尺寸检查", color = Ink.Primary, fontSize = 15.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                listOf(16, 22, 26, 40, 64).forEach { s ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FlowMark(size = s.dp, color = Ink.Water, accent = Ink.WaterDeep)
                        Text("${s}dp", color = Ink.Tertiary, fontSize = 8.sp)
                    }
                }
            }

            Text("徽章", color = Ink.Primary, fontSize = 13.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(28, 40, 56).forEach { s ->
                    FlowBadge(size = s.dp, tint = Ink.Water, accent = Ink.WaterDeep)
                }
            }

            Text("配色", color = Ink.Primary, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FlowMark(size = 48.dp, color = Ink.WaterDeep, accent = Ink.Primary)
                FlowMark(size = 48.dp, color = Ink.Good, accent = Ink.GoodDeep)
                FlowMark(size = 48.dp, color = Ink.Primary, accent = Ink.Primary)
            }

            Text("攒钱水位杯", color = Ink.Primary, fontSize = 13.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0f, 0.15f, 0.4f, 0.7f, 1f).forEach { p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WaterCup(progress = p, color = Ink.Water, size = 56.dp)
                        Text("${(p * 100).toInt()}%", color = Ink.Tertiary, fontSize = 8.sp)
                    }
                }
            }
        }
    }

    @Test
    fun drawWheatSheet() {
        compose.setContent { Sheet() }
        compose.waitForIdle()

        val decor: View = compose.activity.window.decorView
        val w = 411 * 3
        val h = 620 * 3
        if (decor.width <= 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, w, h)
            compose.waitForIdle()
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(0xFFF6FAFB.toInt())
        decor.draw(canvas)

        val dir = File("build/screenshots").apply { mkdirs() }
        val f = File(dir, "40-flow-mark.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("FLOW -> ${f.absolutePath}")
        assertTrue(f.length() > 1000)
    }
}