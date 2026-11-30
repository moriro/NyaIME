package com.kingzcheung.xime.ui.render

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.keyboard.*
import com.kingzcheung.xime.ui.settings.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w420dp-h1000dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CornerVisibilitySettingsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private var dark by mutableStateOf(true)
    private var width by mutableStateOf(360)
    private var appearance by mutableStateOf(false)

    private fun shot(name: String) {
        val out = System.getenv("CYIME_RENDER_OUT") ?: return
        val bounds = rule.onNodeWithTag("settings-root").fetchSemanticsNode().boundsInRoot
        val root = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        rule.runOnIdle { root.draw(android.graphics.Canvas(bitmap)) }
        val crop = Bitmap.createBitmap(bitmap, bounds.left.toInt(), bounds.top.toInt(),
            bounds.width.toInt(), bounds.height.toInt())
        File(out).mkdirs()
        File(out, "$name.png").outputStream().use { crop.compress(Bitmap.CompressFormat.PNG, 100, it) }
        crop.recycle(); bitmap.recycle()
    }

    @Test fun independentSwitchesKeepStoredValuesUnderThemeCornersPage() {
        AppFonts.initialize(rule.activity)
        SettingsPreferences.setSwipeUpHintsEnabled(rule.activity, false)
        SettingsPreferences.setSwipeDownHintsEnabled(rule.activity, true)
        KeyboardInputPreferences(symbolInputMode = SymbolInputMode.LONG_PRESS, reverseSymbolSwipe = true).save(rule.activity)
        rule.setContent {
            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.requiredSize(width.dp, 920.dp).testTag("settings-root")) {
                    CornersWheelsAndBubblesSection()
                }
            }
        }
        rule.onNodeWithTag("corner-hint-top-right").assertIsOff()
        rule.onNodeWithTag("corner-hint-bottom-left").assertIsOn()
        rule.onNodeWithTag("corner-hint-top-right").performClick()
        rule.onNodeWithTag("corner-hint-bottom-left").performClick()
        rule.onNodeWithTag("corner-hint-top-right").assertIsOn()
        rule.onNodeWithTag("corner-hint-bottom-left").assertIsOff()
        rule.runOnIdle {
            val saved = KeyboardInputPreferences.read(rule.activity)
            assertEquals(SymbolInputMode.LONG_PRESS, saved.symbolInputMode)
            assertTrue(saved.reverseSymbolSwipe)
            assertTrue(SettingsPreferences.isSwipeUpHintsEnabled(rule.activity))
            assertFalse(SettingsPreferences.isSwipeDownHintsEnabled(rule.activity))
        }
        for (title in listOf("显示右上角标", "显示左下角标", "显示十字轮盘角标", "显示米字轮盘角标", "显示右下角圆点角标", "显示 中文-双拼 角标", "显示 日语-假名 角标")) {
            assertEquals(SettingsRoutes.Theme, SettingsSearchIndex.single { it.title == title }.target)
        }
    }
}
