package com.kingzcheung.xime.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.ui.keyboard.KeyboardLayoutState
import com.kingzcheung.xime.ui.keyboard.initialKeyboardLayoutState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PanelLibraryAndStrategyTest {

    private lateinit var app: Application

    private var originalLocale: Locale = Locale.getDefault()

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
        app = ApplicationProvider.getApplicationContext()
        SettingsPreferences.getPrefsPublic(app).edit().clear().commit()
        KeysConfigHelper.setActivePanelOverride(null)
        InputStrategyStore.clearExplicitStrategies(app)
        NyaimeConfigDirs.ensureStructure(app.filesDir)
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
        KeysConfigHelper.setActivePanelOverride(null)
        InputStrategyStore.clearExplicitStrategies(app)
        app.filesDir.resolve("user_config").deleteRecursively()
        app.filesDir.resolve("default_config").deleteRecursively()
    }

    @Test
    fun panelLibraryContainsAllRequiredLanguageIndependentPanels() {
        val panels = PanelLibrary.all(app)
        val byId = panels.associateBy { it.id }

        val requiredIds = listOf(
            PanelLibrary.ID_26KEY,
            PanelLibrary.ID_26KEY_SEMICOLON,
            PanelLibrary.ID_14KEY,
            PanelLibrary.ID_9KEY,
            PanelLibrary.ID_GBOARD_CLEARFLOW,
            PanelLibrary.ID_26KEY_CANGJIE,
            PanelLibrary.ID_12KEY_KANA,
            PanelLibrary.ID_QWJRTK,
            PanelLibrary.ID_CYLETIX10,
            PanelLibrary.ID_COLEMAK,
            PanelLibrary.ID_TYPEWISE,
        )
        requiredIds.forEach { id ->
            assertNotNull("Missing panel $id", byId[id])
        }

        val semiPanel = byId.getValue(PanelLibrary.ID_26KEY_SEMICOLON)
        assertTrue(semiPanel.hasSemicolon)
        assertTrue(";" in semiPanel.rows[1])
        assertEquals("26键带分号", semiPanel.displayName(Locale.SIMPLIFIED_CHINESE))
        assertEquals("26 Key + Semicolon", semiPanel.displayName(Locale.US))
        assertEquals("26鍵帶分號", semiPanel.displayName(Locale.TAIWAN))

        assertEquals(LayoutKind.MERGED, byId.getValue(PanelLibrary.ID_14KEY).kind)
        assertEquals(LayoutKind.T9, byId.getValue(PanelLibrary.ID_9KEY).kind)
        assertEquals(LayoutKind.KANA_KEYPAD, byId.getValue(PanelLibrary.ID_12KEY_KANA).kind)
        assertEquals("cangjie", byId.getValue(PanelLibrary.ID_26KEY_CANGJIE).keycapStyle)
        assertEquals("clearflow", byId.getValue(PanelLibrary.ID_GBOARD_CLEARFLOW).keycapStyle)
    }

    @Test
    fun userPanelAndNumberPanelSaveOverrideAndDelete() {
        val customPanel = PanelDefinition(
            id = "custom_ergo_26",
            metadata = ConfigMetadata(
                name = "Ergo26",
                version = "1.0.0",
                localizedNames = mapOf("zh" to "自定义人体工学26键", "en" to "Ergo 26"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", ";"),
                listOf("z", "x", "c", "v", "b", "n", "m"),
            ),
            hasSemicolon = true,
            builtIn = false,
        )
        PanelLibrary.saveUserPanel(app, customPanel)
        val loadedPanel = PanelLibrary.find("custom_ergo_26", app)
        assertNotNull(loadedPanel)
        assertTrue(loadedPanel!!.hasSemicolon)
        assertFalse(loadedPanel.builtIn)

        assertTrue(PanelLibrary.deleteUserPanel(app, "custom_ergo_26"))
        assertNull(PanelLibrary.find("custom_ergo_26", app))

        val numPanel = NumberPanelLayout(
            id = "custom_num_ip",
            name = "IP 数字",
            subtitle = "带点与冒号",
            builtIn = false,
            kind = NumberPanelKind.GRID,
            rows = listOf(
                listOf("1", "2", "3", CustomFunctionKey.DELETE.token),
                listOf("4", "5", "6", "."),
                listOf("7", "8", "9", ":"),
                listOf(CustomFunctionKey.BACK.token, "0", "/", CustomFunctionKey.ENTER.token),
            ),
        )
        NumberPanelLayouts.saveCustom(app, numPanel)
        val mergedNums = NumberPanelLayouts.allMerged(app)
        assertTrue(mergedNums.any { it.id == "custom_num_ip" })
        assertTrue(app.filesDir.resolve("user_config/num_panels/custom_num_ip.yaml").isFile)

        NumberPanelLayouts.deleteCustom(app, "custom_num_ip")
        assertFalse(app.filesDir.resolve("user_config/num_panels/custom_num_ip.yaml").isFile)
    }

    @Test
    fun canonicalStrategiesSupportSameLanguageMultiplePanelsAndCycling() {
        val samples = InputStrategyStore.sampleStrategies()
        val labels = samples.map { it.displayLabel(app, locale = Locale.SIMPLIFIED_CHINESE) }
        assertEquals(
            listOf(
                "26键-中文-小鹤双拼",
                "26键带分号-中文-微软双拼",
                "12键假名-日语-片假名",
                "12键假名-日语-平假名",
            ),
            labels,
        )

        // Any language can pick any panel even without a matched scheme
        val customPairing = InputStrategy(
            id = "zh_on_12kana_no_scheme",
            panelId = PanelLibrary.ID_12KEY_KANA,
            languageId = InputLanguage.CHINESE.id,
            schemeId = "",
            enabled = true,
        )
        val savedList = samples + customPairing
        InputStrategyStore.saveStrategies(app, savedList)

        assertTrue(InputStrategyStore.hasExplicitStrategies(app))
        assertTrue(app.filesDir.resolve("user_config/nyaime_config/strategies.yaml").isFile)

        val reloaded = InputStrategyStore.loadAll(app)
        assertEquals(savedList.map { it.id }, reloaded.map { it.id })
        assertEquals(InputStrategyVariant.KATAKANA, reloaded[2].variant)
        assertEquals(InputStrategyVariant.HIRAGANA, reloaded[3].variant)
        assertEquals("12键假名-中文-直输", reloaded[4].displayLabel(app, locale = Locale.SIMPLIFIED_CHINESE))

        // Language switch cycles through enabled strategies in order
        val s1 = InputStrategyStore.nextStrategy(reloaded, "zh_flypy_26")
        assertEquals("zh_mspy_26_semi", s1?.id)
        val s2 = InputStrategyStore.nextStrategy(reloaded, s1?.id)
        assertEquals("ja_katakana_12", s2?.id)
        val s3 = InputStrategyStore.nextStrategy(reloaded, s2?.id)
        assertEquals("ja_hiragana_12", s3?.id)
        val wrap = InputStrategyStore.nextStrategy(reloaded, "zh_on_12kana_no_scheme")
        assertEquals("zh_flypy_26", wrap?.id)

        // Menu choices expose all enabled strategies with STRATEGY_MENU_PREFIX and accurate panel/scheme subtitles
        val menu = InputStrategyStore.menuChoices(app, emptyList(), "double_pinyin_flypy", "zh_flypy_26")
        assertEquals(5, menu.size)
        assertEquals("strategy:zh_mspy_26_semi", menu[1].schemaId)
        assertEquals("26键带分号-中文-微软双拼", menu[1].name)
        assertEquals("26键带分号 · 中文 · 微软双拼", menu[1].description)
        assertEquals("12键假名 · 日语 · 片假名", menu[2].description)
        assertEquals("12键假名 · 日语 · 平假名", menu[3].description)
    }

    @Test
    fun strategySchemeCatalogResolvesSchemesFromPanelAndLanguage() {
        val panels = PanelLibrary.all(app).associateBy { it.id }

        val semiZh = StrategySchemeCatalog.optionsFor(panels.getValue(PanelLibrary.ID_26KEY_SEMICOLON), InputLanguage.CHINESE)
        assertEquals("double_pinyin_mspy", semiZh.first().schemeId)

        val kanaJa = StrategySchemeCatalog.optionsFor(panels.getValue(PanelLibrary.ID_12KEY_KANA), InputLanguage.JAPANESE)
        assertTrue(kanaJa.any { it.schemeId == "japanese_kana" && it.variant == InputStrategyVariant.HIRAGANA && it.displayName == "平假名" })
        assertTrue(kanaJa.any { it.schemeId == "japanese_kana" && it.variant == InputStrategyVariant.KATAKANA && it.displayName == "片假名" })

        val nineZh = StrategySchemeCatalog.optionsFor(panels.getValue(PanelLibrary.ID_9KEY), InputLanguage.CHINESE)
        assertTrue(nineZh.any { it.schemeId == "t9_pinyin" })

        val cangjieZh = StrategySchemeCatalog.optionsFor(panels.getValue(PanelLibrary.ID_26KEY_CANGJIE), InputLanguage.CHINESE)
        assertEquals("cyime_cangjie", cangjieZh.first().schemeId)

        val unmatched = StrategySchemeCatalog.optionsFor(panels.getValue(PanelLibrary.ID_12KEY_KANA), InputLanguage.CHINESE)
        assertEquals(1, unmatched.size)
        assertFalse(unmatched.first().nativeMatch)
        assertEquals("", unmatched.first().schemeId)

        // Switching between two strategies is allowed even in English mode or sharing schema
        assertTrue(ImeSchemaRequests.needsSwitch("strategy:ja_katakana_12", "rime_ice", englishNow = true, activeStrategyId = "zh_flypy_26"))
        assertFalse(ImeSchemaRequests.needsSwitch("strategy:zh_flypy_26", "rime_ice", englishNow = false, activeStrategyId = "zh_flypy_26"))
    }

    @Test
    fun workspaceOrganizerSyncsCopiesDefaultAndAppliesUserEdits() {
        val rimeDir = app.filesDir.resolve("rime").apply { mkdirs() }
        rimeDir.resolve("xime.custom.yaml").writeText("patch:\n  style/horizontal: true\n")
        rimeDir.resolve("custom_phrase.txt").writeText("nya\t喵\t1\n")

        val tree = NyaimeWorkspaceOrganizer.syncWorkspace(app, app.filesDir, rimeDir)
        assertTrue(tree.defaultCategoryDir(ConfigCategory.PANELS).resolve("26KeySemicolon.yaml").isFile)
        assertTrue(tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG).resolve("settings.yaml").isFile)
        assertTrue(tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG).resolve("xime.custom.yaml").isFile)
        assertTrue(tree.userDicDir.resolve("custom_phrase.txt").isFile)
        assertTrue(tree.defaultDicDir.resolve("dictionaries.yaml").isFile)

        // Default is read-only; copy to user_config creates editable override
        val defFile = tree.defaultCategoryDir(ConfigCategory.PANELS).resolve("26KeySemicolon.yaml")
        assertTrue(NyaimeWorkspaceOrganizer.isReadOnlyDefault(app.filesDir, defFile))
        val copied = NyaimeWorkspaceOrganizer.copyDefaultToUser(app.filesDir, defFile)!!
        assertTrue(copied.isFile)
        assertTrue(NyaimeWorkspaceOrganizer.isUserEditableDir(app.filesDir, copied))

        // Editing user_config/nyaime_config/strategies.yaml reloads strategies cleanly
        val userStrategiesFile = tree.userCategoryDir(ConfigCategory.NYAIME_CONFIG).resolve(InputStrategyStore.STRATEGIES_FILE_NAME)
        userStrategiesFile.writeText(InputStrategyStore.encodeYaml(InputStrategyStore.sampleStrategies()))
        val stratMsg = NyaimeWorkspaceOrganizer.applyUserEdit(app, userStrategiesFile, app.filesDir, rimeDir)
        assertTrue("策略" in stratMsg)
        assertTrue(InputStrategyStore.hasExplicitStrategies(app))
        assertEquals(4, InputStrategyStore.loadAll(app).size)

        // Editing user_dic/custom_phrase.txt syncs back to rime/
        val userPhraseFile = tree.userDicDir.resolve("custom_phrase.txt")
        userPhraseFile.writeText("ime\t输入法\t1\n")
        NyaimeWorkspaceOrganizer.applyUserEdit(app, userPhraseFile, app.filesDir, rimeDir)
        assertTrue(rimeDir.resolve("custom_phrase.txt").readText().contains("输入法"))
        rimeDir.deleteRecursively()
    }

    @Test
    fun legacyCompatibilityPreservedWhenNoExplicitStrategiesConfigured() {
        assertFalse(InputStrategyStore.hasExplicitStrategies(app))
        val derived = InputStrategyStore.loadAll(app)
        assertTrue(derived.isNotEmpty())

        val schemas = listOf(
            SchemaInfo("rime_ice", "雾凇拼音", "", "", "", isDownloaded = true),
            InputModes.english,
        )
        val choices = InputStrategyStore.menuChoices(app, schemas, "rime_ice", null)
        val legacy = InputModes.languageChoices(
            schemas = schemas,
            currentModeId = "rime_ice",
            remembered = InputModes.rememberedModes(app, schemas),
            languageOrder = InputModes.languageOrder(app),
            selectedProfiles = InputModes.selectedProfiles(app),
        )
        assertEquals(legacy.map { it.schemaId }, choices.map { it.schemaId })
    }

    @Test
    fun katakanaConverterAndPanelOverrideWorkCleanly() {
        assertEquals("アイウエオ カキクケコ 東京 ABC", JapaneseKatakanaConverter.hiraganaToKatakana("あいうえお かきくけこ 東京 ABC"))
        assertEquals("あいうえお", JapaneseKatakanaConverter.katakanaToHiragana("アイウエオ"))

        val semiPanel = PanelLibrary.find(PanelLibrary.ID_26KEY_SEMICOLON, app)!!
        KeysConfigHelper.setActivePanelOverride(semiPanel)
        val zhRows = KeysConfigHelper.getKeyRows("rime_ice", isAsciiMode = false)
        val enRows = KeysConfigHelper.getKeyRows("rime_ice", isAsciiMode = true)
        assertTrue(";" in zhRows[1])
        assertTrue(";" in enRows[1])

        val ninePanel = PanelLibrary.find(PanelLibrary.ID_9KEY, app)!!
        KeysConfigHelper.setActivePanelOverride(ninePanel)
        assertEquals(KeyboardLayoutState.T9Pinyin, initialKeyboardLayoutState(isAsciiMode = false, schemaId = "rime_ice"))

        KeysConfigHelper.setActivePanelOverride(null)
        assertEquals(KeyboardLayoutState.Chinese, initialKeyboardLayoutState(isAsciiMode = false, schemaId = "rime_ice"))
    }
}
