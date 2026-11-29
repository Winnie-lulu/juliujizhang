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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sauce.bubbleledger.ui.icons.Doodle
import com.sauce.bubbleledger.ui.icons.DoodleIcon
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

/**
 * 单图标放大对照：检查猪、碗、水滴等自绘图标在各尺寸下的辨识度。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconDetailTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val focus = listOf(
        Doodle.Piggy, Doodle.Food, Doodle.Droplet, Doodle.Bolt,
        Doodle.Wallet, Doodle.Shirt, Doodle.Wifi, Doodle.Music,
        Doodle.Palette, Doodle.Chart
    )

    @Composable
    private fun Sheet() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.Paper)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("自绘图标 放大检查", color = Ink.Primary, fontSize = 14.sp)

            // 大尺寸细节
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                focus.take(5).forEach { ic ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DoodleIcon(icon = ic, size = 56.dp, color = Ink.Primary)
                        Text(ic.name, fontSize = 7.sp, color = Ink.Tertiary)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                focus.drop(5).forEach { ic ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DoodleIcon(icon = ic, size = 56.dp, color = Ink.Primary)
                        Text(ic.name, fontSize = 7.sp, color = Ink.Tertiary)
                    }
                }
            }

            // 各尺寸
            Text("各尺寸 (14 / 18 / 22 / 28 / 36dp)", color = Ink.Primary, fontSize = 12.sp)
            listOf(14, 18, 22, 28, 36).forEach { s ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s}dp", fontSize = 8.sp, color = Ink.Tertiary, modifier = Modifier.padding(end = 4.dp))
                    focus.forEach { ic ->
                        DoodleIcon(icon = ic, size = s.dp, color = Ink.Primary)
                    }
                }
            }

            // 配色（分类色）
            Text("配色", color = Ink.Primary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DoodleIcon(icon = Doodle.Piggy, size = 40.dp, color = Ink.Water)
                DoodleIcon(icon = Doodle.Piggy, size = 40.dp, color = Ink.Good)
                DoodleIcon(icon = Doodle.Piggy, size = 40.dp, color = Ink.Sand)
                DoodleIcon(icon = Doodle.Piggy, size = 40.dp, color = Ink.Deep)
                DoodleIcon(icon = Doodle.Piggy, size = 40.dp, color = Ink.WaterDeep)
            }
        }
    }

    @Test
    fun drawDetailSheet() {
        compose.setContent { Sheet() }
        compose.waitForIdle()

        val decor: View = compose.activity.window.decorView
        val w = 411 * 3
        val h = 560 * 3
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
        val f = File(dir, "11-icon-detail.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("DETAIL -> ${f.absolutePath}")
        assertTrue(f.length() > 1000)
    }
}
