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

/** 全部图标对照图，用于肉眼检查手绘风格是否统一、小尺寸是否清晰。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconSheetTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun Sheet() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.Paper)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("手绘图标（Oreo Doodle Icons, MIT + 自绘补齐）", color = Ink.Primary, fontSize = 13.sp)

            Doodle.entries.chunked(8).forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowIcons.forEach { icon ->
                        Column(
                            modifier = Modifier.padding(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DoodleIcon(icon = icon, size = 30.dp, color = Ink.Primary)
                            Text(
                                text = icon.name.take(8),
                                fontSize = 6.sp,
                                color = Ink.Tertiary
                            )
                        }
                    }
                }
            }

            Text("小尺寸检验 (16 / 20 / 24dp)", color = Ink.Primary, fontSize = 12.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(16, 20, 24, 32).forEach { s ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            listOf(
                                Doodle.Food, Doodle.Transit, Doodle.Home,
                                Doodle.Wallet, Doodle.Piggy, Doodle.Chart
                            ).forEach { ic ->
                                DoodleIcon(icon = ic, size = s.dp, color = Ink.Primary)
                            }
                        }
                        Text("${s}dp", fontSize = 7.sp, color = Ink.Tertiary)
                    }
                }
            }
        }
    }

    @Test
    fun drawIconSheet() {
        compose.setContent { Sheet() }
        compose.waitForIdle()

        val decor: View = compose.activity.window.decorView
        val w = 411 * 3
        val h = 520 * 3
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
        val f = File(dir, "10-icon-sheet.png")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("ICONS -> ${f.absolutePath}")
        assertTrue(f.length() > 1000)
    }
}
