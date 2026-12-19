package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.FrostedGlassConfig
import com.kingzcheung.xime.settings.InputStrategyStore
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.NyaimeWorkspaceOrganizer
import com.kingzcheung.xime.settings.PanelLibrary
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.InputStrategySection
import com.kingzcheung.xime.ui.settings.PanelLibrarySection
import com.kingzcheung.xime.ui.settings.RimeFileBrowserContent
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-xhdpi")
class StrategySwitchingUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var app: Application
    private var originalLocale: java.util.Locale = java.util.Locale.getDefault()

    @Before
    fun setUp() {
        originalLocale = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale.SIMPLIFIED_CHINESE)
        app = ApplicationProvider.getApplicationContext()
        SettingsPreferences.getPrefsPublic(app).edit().clear().commit()
        AppFonts.initialize(app)
        KeysConfigHelper.loadConfig(app)
        KeysConfigHelper.setActivePanelOverride(null)
        KeyboardThemes.initFromConfig(app)
        InputStrategyStore.clearExplicitStrategies(app)
    }

    @After
    fun tearDown() {
        java.util.Locale.setDefault(originalLocale)
        KeysConfigHelper.setActivePanelOverride(null)
        InputStrategyStore.clearExplicitStrategies(app)
    }

    @Test
    fun languageMenuShowsAndDispatchesAllConfiguredStrategies() {
        val samples = InputStrategyStore.sampleStrategies()
        InputStrategyStore.saveStrategies(app, samples)
        val menuChoices = InputStrategyStore.menuChoices(app, emptyList(), "double_pinyin_flypy", "zh_flypy_26")
        val pickedIds = mutableListOf<String>()

        rule.setContent {
            MaterialTheme {
                LanguageMenuCard(
                    schemas = menuChoices,
                    selectedId = "strategy:zh_flypy_26",
                    width = 240.dp,
                    height = 240.dp,
                    rowHeight = 48.dp,
                    glass = FrostedGlassConfig(enabled = false),
                    blurBehind = false,
                    scroll = rememberScrollState(),
                    onViewport = {},
                    onChoose = { id -> pickedIds += id },
                )
            }
        }

        rule.onNodeWithText("26键-中文-小鹤双拼").assertIsDisplayed()
        rule.onNodeWithText("26键带分号-中文-微软双拼").assertIsDisplayed()
        rule.onNodeWithText("12键假名-日语-片假名").assertIsDisplayed()
        rule.onNodeWithText("12键假名-日语-平假名").assertIsDisplayed()
        rule.onNodeWithText("12键假名 · 日语 · 片假名").assertIsDisplayed()
        rule.onNodeWithText("12键假名 · 日语 · 平假名").assertIsDisplayed()

        rule.onNodeWithTag("language-schema:strategy:ja_katakana_12").performClick()
        assertEquals(listOf("strategy:ja_katakana_12"), pickedIds)
    }

    @Test
    fun fileBrowserExposesOrganizedDefaultAndUserDirectories() {
        NyaimeWorkspaceOrganizer.syncWorkspace(app, app.filesDir)
        rule.setContent {
            MaterialTheme {
                RimeFileBrowserContent(onBack = {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("default_config").assertIsDisplayed()
        rule.onNodeWithText("default_dic").assertIsDisplayed()
        rule.onNodeWithText("user_config").assertIsDisplayed()
        rule.onNodeWithText("user_dic").assertIsDisplayed()
    }

    @Test
    fun japaneseKanaLayoutRendersKatakanaKeycapsWhenKatakanaModeEnabled() {
        rule.setContent {
            CompositionLocalProvider(
                LocalKeyboardInputPreferences provides KeyboardInputPreferences(kanaDirectionHints = false),
            ) {
                MaterialTheme {
                    Box(Modifier.requiredSize(360.dp, 240.dp)) {
                        JapaneseKanaKeyboardLayout(
                            onKanaAction = {},
                            onKeyPress = {},
                            keyBackgroundColor = Color.White,
                            keyTextColor = Color.Black,
                            specialKeyBackgroundColor = Color.LightGray,
                            katakanaMode = true,
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("ア").assertIsDisplayed()
        rule.onNodeWithText("カ").assertIsDisplayed()
        rule.onNodeWithText("サ").assertIsDisplayed()
    }

    @Test
    fun strategyAndPanelLibrarySectionsRenderCleanly() {
        val samples = InputStrategyStore.sampleStrategies()
        val panels = PanelLibrary.all(app)

        rule.setContent {
            MaterialTheme {
                Column {
                    InputStrategySection(
                        strategies = samples,
                        explicitEnabled = true,
                        activeStrategyId = "zh_flypy_26",
                        availableSchemas = emptyList(),
                        onUpdateStrategies = {},
                        onSelectActiveStrategy = {},
                        onEditStrategy = { _, _ -> },
                        onLoadSampleStrategies = {},
                        onResetStrategies = {},
                    )
                    PanelLibrarySection(
                        panels = panels,
                        activePanelId = PanelLibrary.ID_26KEY,
                        onOpenCategory = {},
                    )
                }
            }
        }

        rule.onNodeWithTag("strategy-section").assertIsDisplayed()
        rule.onNodeWithTag("strategy-row:zh_flypy_26").assertIsDisplayed()
        rule.onNodeWithTag("strategy-row:zh_mspy_26_semi").assertIsDisplayed()
        rule.onNodeWithTag("panel-library-section").assertIsDisplayed()
        rule.onNodeWithTag("panel-card:26key_semicolon").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("panel-card:12key_kana").performScrollTo().assertIsDisplayed()
    }
}
