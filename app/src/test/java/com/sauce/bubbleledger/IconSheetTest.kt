package com.sauce.bubbleledger

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

/** 把所有手绘图标排成一张对照图，肉眼确认没有画歪。 */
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
            Doodle.entries.chunked(6).forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowIcons.forEach { icon ->
                        Column(
                            modifier = Modifier.size(56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DoodleIcon(icon = icon, size = 30.dp, color = Ink.Primary)
                            Text(text = icon.name.take(7), fontSize = 6.sp, color = Ink.Secondary)
                        }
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
        val width = 411 * 3
        val height = decor.height.coerceAtLeast(600)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))

        val outDir = File("build/screenshots").apply { mkdirs() }
        val file = File(outDir, "10-icon-sheet.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("ICONS -> ${file.absolutePath}")
        assertTrue(file.length() > 1000)
    }
}
