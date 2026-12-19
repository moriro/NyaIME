package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.CustomKeySymbols
import com.kingzcheung.xime.settings.KeySymbolConfigCodec
import com.kingzcheung.xime.settings.KeySymbolPresets
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.NumberPanelLayouts
import com.kingzcheung.xime.settings.QwertySwipeSymbols
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.LiveCornerWheelBubbleCard
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-xhdpi")
class CrashRegressionAndGestureSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun resetAppState(): Application {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SettingsPreferences.getPrefsPublic(app).edit().clear().commit()
        AppFonts.initialize(app)
        KeysConfigHelper.loadConfig(app)
        KeyboardThemes.initFromConfig(app)
        return app
    }

    @Test
    fun numberRowDefaultFractionsWorkInCrossAndOctaModesAndConfiguredActionsDispatch() {
        val app = resetAppState()
        val typed = mutableListOf<String>()
        val menus = mutableListOf<List<String>>()
        val actions = mutableListOf<String>()
        var mode by mutableStateOf(MainTapGestureMode.CROSS)

        rule.setContent {
            CompositionLocalProvider(
                LocalKeyboardInputPreferences provides KeyboardInputPreferences(
                    numberRow = true,
                ).withMainTapGestureMode(mode),
                LocalKeyboardInputActions provides KeyboardInputActions(
                    onLetterSwipeAction = { actions += it },
                ),
            ) {
                MaterialTheme {
                    Box(Modifier.requiredSize(360.dp, 64.dp)) {
                        NumberKeyRow(
                            keys = listOf("1", "2", "3", "4"),
                            splitAt = -1,
                            splitGap = 0.dp,
                            keyBackgroundColor = Color.White,
                            keyTextColor = Color.Black,
                            shadowEnabled = false,
                            shadowElevation = 0.dp,
                            shadowShapeRadius = 0.dp,
                            onInput = { typed += it },
                            onKeyPressDown = null,
                            onKeyRelease = null,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            onSwipeStateChange = { state, _ -> if (state.isLongPress) menus += state.longPressItems },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()

        // Default unconfigured digit still pops NUMBER_ROW_FRACTIONS in CROSS mode
        rule.onNodeWithTag("number-row-key:1", useUnmergedTree = true).performTouchInput { longClick(durationMillis = 900L) }
        rule.waitForIdle()
        assertTrue("Expected NUMBER_ROW_FRACTIONS in CROSS mode, got $menus", menus.any { it == NUMBER_ROW_FRACTIONS })
        assertTrue("Expected fraction typed in CROSS mode, got $typed", typed.lastOrNull() in NUMBER_ROW_FRACTIONS)

        // Switch to OCTA mode with custom extension including an \ime action
        menus.clear()
        typed.clear()
        CustomKeySymbols.saveCharKeys(
            app,
            english = false,
            values = mapOf("1" to listOf("\\imeCopy", "¹", "。", "½", "Ⅰ")),
        )
        KeysConfigHelper.loadConfig(app)
        rule.runOnIdle { mode = MainTapGestureMode.OCTA }
        rule.waitForIdle()

        // Swipe left on configured digit "1" dispatches copy action
        rule.onNodeWithTag("number-row-key:0", useUnmergedTree = true).performTouchInput {
            down(center)
            moveBy(Offset(-80f, 0f))
            up()
        }
        rule.waitForIdle()
        assertTrue("Expected copy action from configured left flick, got $actions", "copy" in actions)
    }

    @Test
    fun qwertyNumberRowAndFlickDiscRenderWithOctaPresetAndFullWidthBoxes() {
        val app = resetAppState()
        val preset = KeySymbolPresets.byId("octa_26_ime")
        assertNotNull(preset)
        val parsed = KeySymbolConfigCodec.parseSchemeCode(preset!!.code!!)
        assertTrue("Preset parse errors: ${parsed.errors}", parsed.errors.isEmpty())
        val emptyBase = QwertySwipeSymbols.slotIds.associateWith { "" }
        val applied = CustomKeySymbols.applySchemeEntries(parsed.entries, emptyBase, fourWay = preset.fourWay)
        QwertySwipeSymbols.save(app, false, applied.qwertyValues)
        CustomKeySymbols.saveQwertyExtras(app, false, applied.letterExtras, reload = false)
        CustomKeySymbols.saveQwertyHorizontal(app, false, applied.horizValues, reload = false)
        CustomKeySymbols.saveCharKeys(app, false, applied.charKeys, reload = true)

        val prefs = KeyboardInputPreferences(
            numberRow = true,
            octaCornerHints = true,
            fullWidthCharBox = true,
            fullWidthCharBoxOpacity = 1f,
            cornerBadgeEnabled = true,
            symbolBadgeStyle = SymbolBadgeStyle.CONTENT,
            symbolBadgePositions = SymbolBadgePosition.entries.toSet(),
        ).withMainTapGestureMode(MainTapGestureMode.OCTA)
        val octaSampleLabels = mapOf(
            OctaFlickDirection.TAP to "Q",
            OctaFlickDirection.LEFT to "\\imeEsc",
            OctaFlickDirection.UP_LEFT to "～",
            OctaFlickDirection.UP to "~",
            OctaFlickDirection.UP_RIGHT to "^",
            OctaFlickDirection.RIGHT to "\\imeMenu",
            OctaFlickDirection.DOWN_RIGHT to "\t",
            OctaFlickDirection.DOWN to "。",
            OctaFlickDirection.DOWN_LEFT to "、",
        )
        val discSampleLabels = mapOf(
            KanaFlickDirection.TAP to "A",
            KanaFlickDirection.LEFT to "，",
            KanaFlickDirection.UP to "。",
            KanaFlickDirection.RIGHT to "；",
            KanaFlickDirection.DOWN to "！",
        )

        rule.setContent {
            CompositionLocalProvider(
                LocalKeyboardInputPreferences provides prefs,
                LocalKeyboardPunctuation provides KeyboardPunctuation(full = true, japanese = false),
            ) {
                MaterialTheme {
                    Surface(Modifier.requiredSize(400.dp, 320.dp)) {
                        Column(Modifier.fillMaxWidth()) {
                            NumberKeyRow(
                                keys = listOf("1", "2", "3", "4", "5"),
                                splitAt = -1,
                                splitGap = 0.dp,
                                keyBackgroundColor = Color.DarkGray,
                                keyTextColor = Color.White,
                                shadowEnabled = false,
                                shadowElevation = 0.dp,
                                shadowShapeRadius = 0.dp,
                                onInput = {},
                                onKeyPressDown = null,
                                onKeyRelease = null,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            )
                            Row(Modifier.fillMaxWidth().height(56.dp)) {
                                for (k in listOf("q", "w", "a", "v", "n", "m")) {
                                    SwipeableKeyButton(
                                        text = k.uppercase(),
                                        onClick = {},
                                        backgroundColor = Color.DarkGray,
                                        textColor = Color.White,
                                        modifier = Modifier.weight(1f),
                                        swipeText = KeysConfigHelper.getSwipeUpLabel(k, false),
                                        swipeDownKeyLabel = KeysConfigHelper.getKeyGesture(k, false)?.swipeDown?.label,
                                        swipeLeftText = KeysConfigHelper.getCustomLeftSymbol(k, false),
                                        swipeRightText = KeysConfigHelper.getCustomRightSymbol(k, false),
                                        customLongPressSymbols = KeysConfigHelper.getCustomLongPressSymbols(k, false),
                                    )
                                }
                            }
                            DirectionDiscPreview(
                                labels = discSampleLabels,
                                direction = KanaFlickDirection.UP,
                                background = Color.DarkGray,
                                foreground = Color.White,
                            )
                            DirectionDiscPreview8(
                                labels = octaSampleLabels,
                                direction = OctaFlickDirection.DOWN,
                                background = Color.DarkGray,
                                foreground = Color.White,
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun numberKeyboardLayoutRendersAllBuiltinPresetsWithOctaAndFullWidthBoxes() {
        val app = resetAppState()
        CustomKeySymbols.saveNumberPanelExtensions(
            app,
            mapOf(
                "1" to listOf("\\imeCopy", "¹", "。", "½", "Ⅰ"),
                "." to listOf(",", "：", "；", "…"),
            ),
        )
        var panelId by mutableStateOf(NumberPanelLayouts.ID_CLASSIC_123)
        rule.setContent {
            CompositionLocalProvider(
                LocalKeyboardInputPreferences provides KeyboardInputPreferences(
                    activeNumberPanelId = panelId,
                    octaCornerHints = true,
                    fullWidthCharBox = true,
                    symbolBadgeStyle = SymbolBadgeStyle.CONTENT,
                ).withMainTapGestureMode(MainTapGestureMode.OCTA),
            ) {
                MaterialTheme {
                    Surface(Modifier.requiredSize(400.dp, 260.dp)) {
                        NumberKeyboardLayout(
                            onKeyPress = {},
                            keyBackgroundColor = Color.DarkGray,
                            keyTextColor = Color.White,
                            specialKeyBackgroundColor = Color.Gray,
                        )
                    }
                }
            }
        }
        for (preset in NumberPanelLayouts.builtinPresets) {
            rule.runOnIdle { panelId = preset.id }
            rule.waitForIdle()
        }
    }

    @Test
    fun presetsParseCleanlyAndSettingsCornerPreviewRendersWithoutCrash() {
        resetAppState()
        for (preset in KeySymbolPresets.all) {
            val code = preset.code ?: continue
            val parsed = KeySymbolConfigCodec.parseSchemeCode(code)
            assertTrue("Preset ${preset.id} had parse errors: ${parsed.errors}", parsed.errors.isEmpty())
            assertTrue("Preset ${preset.id} parsed empty entries", parsed.entries.isNotEmpty())
        }

        rule.setContent {
            MaterialTheme {
                Surface(Modifier.requiredSize(400.dp, 220.dp)) {
                    LiveCornerWheelBubbleCard(
                        cornerOpacity = 0.85f,
                        fullWidthBox = true,
                        fullWidthBoxOpacity = 1f,
                        flickEffect = FlickVisualEffect.SECTOR,
                        pressBubbleCornerDp = 12f,
                        cornerBadgeEnabled = true,
                        badgeStyle = SymbolBadgeStyle.CONTENT,
                        badgePositions = SymbolBadgePosition.entries.toSet(),
                        wheelOpacity = 0.9f,
                        bubbleOpacity = 0.9f,
                    )
                }
            }
        }
        rule.waitForIdle()
    }
}
