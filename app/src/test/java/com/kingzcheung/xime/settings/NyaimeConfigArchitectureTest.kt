package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Locale

class NyaimeConfigArchitectureTest {

    @Test
    fun annotatedYamlHeaderParsesAndFormatsRoundTripWithLocaleResolution() {
        val sample = """
            @name="26Key"
            @version="1.0.261213"
            @name_lang_en="26 Key"
            @name_lang_zh="26键"
            @name_lang_zh_tw="26鍵"

            id: 26key
            kind: ALPHABETIC
        """.trimIndent()

        val parsed = AnnotatedYamlHeader.parse(sample)
        assertEquals("26Key", parsed.metadata.name)
        assertEquals("1.0.261213", parsed.metadata.version)
        assertEquals("26 Key", parsed.metadata.localizedNames["en"])
        assertEquals("26键", parsed.metadata.localizedNames["zh"])
        assertEquals("26鍵", parsed.metadata.localizedNames["zh_tw"])
        assertTrue(parsed.body.contains("id: 26key"))

        assertEquals("26鍵", parsed.metadata.resolveDisplayName(Locale.TAIWAN))
        assertEquals("26键", parsed.metadata.resolveDisplayName(Locale.SIMPLIFIED_CHINESE))
        assertEquals("26 Key", parsed.metadata.resolveDisplayName(Locale.US))
        assertEquals("26键", parsed.metadata.resolveDisplayName(Locale.FRANCE))

        val formatted = AnnotatedYamlHeader.format(parsed.metadata, parsed.body)
        val reparsed = AnnotatedYamlHeader.parse(formatted)
        assertEquals(parsed.metadata, reparsed.metadata)
        assertEquals(parsed.body.trim(), reparsed.body.trim())
    }

    @Test
    fun configDirStructureAndLayerOverridePrecedence() {
        val tempRoot = Files.createTempDirectory("nyaime_dirs_test").toFile()
        try {
            val layout = NyaimeConfigDirs.ensureStructure(tempRoot)
            assertTrue(layout.defaultConfigDir.isDirectory)
            assertTrue(layout.defaultDicDir.isDirectory)
            assertTrue(layout.userConfigDir.isDirectory)
            assertTrue(layout.userDicDir.isDirectory)
            ConfigCategory.entries.forEach { category ->
                assertTrue(layout.defaultCategoryDir(category).isDirectory)
                assertTrue(layout.userCategoryDir(category).isDirectory)
            }

            File(layout.defaultCategoryDir(ConfigCategory.PANELS), "26Key.yaml").writeText(
                """
                @name="26Key"
                @version="1.0.261213"
                @name_lang_zh="默认26键"

                id: 26key
                kind: ALPHABETIC
                """.trimIndent()
            )
            NyaimeConfigDirs.writeUserFile(
                rootDir = tempRoot,
                category = ConfigCategory.PANELS,
                fileName = "26Key.yaml",
                content = """
                @name="26Key"
                @version="1.0.261214"
                @name_lang_zh="用户26键"

                id: 26key
                kind: ALPHABETIC
                semicolon: true
                """.trimIndent(),
            )
            NyaimeConfigDirs.writeUserFile(
                rootDir = tempRoot,
                category = ConfigCategory.PANELS,
                fileName = "CustomBoard.yaml",
                content = """
                @name="CustomBoard"
                @name_lang_zh="我的面板"

                id: custom_board
                kind: ALPHABETIC
                """.trimIndent(),
            )

            val entries = NyaimeConfigDirs.listMergedEntries(
                context = null,
                rootDir = tempRoot,
                category = ConfigCategory.PANELS,
            )
            assertEquals(2, entries.size)
            val overrideEntry = entries.first { it.fileName == "26Key.yaml" }
            assertTrue(overrideEntry.isUserOverride)
            assertTrue(overrideEntry.content.contains("用户26键"))

            val userOnly = entries.first { it.fileName == "CustomBoard.yaml" }
            assertTrue(userOnly.isUserOverride)

            // Default file remains intact
            val diskDefault = File(layout.defaultCategoryDir(ConfigCategory.PANELS), "26Key.yaml").readText()
            assertTrue(diskDefault.contains("默认26键"))
            assertFalse(diskDefault.contains("用户26键"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun allBundledDefaultConfigAssetsParseCleanly() {
        val assetRoot = listOf(
            File("src/main/assets/default_config"),
            File("app/src/main/assets/default_config"),
        ).firstOrNull { it.isDirectory }
        assertNotNull("default_config asset dir must exist", assetRoot)

        val panelsDir = File(assetRoot!!, "panels")
        val panelFiles = panelsDir.listFiles { f -> f.isFile && f.extension == "yaml" }.orEmpty()
        assertTrue(panelFiles.size >= 11)
        val panelIds = mutableSetOf<String>()
        panelFiles.forEach { file ->
            val decoded = PanelLibrary.decodeYaml(file.readText(), builtIn = true, sourceFile = file.name)
            assertNotNull("Panel YAML failed to parse: ${file.name}", decoded)
            assertTrue("Missing localized name in ${file.name}", decoded!!.metadata.localizedNames.isNotEmpty())
            panelIds += decoded.id
        }
        assertTrue(PanelLibrary.ID_26KEY in panelIds)
        assertTrue(PanelLibrary.ID_26KEY_SEMICOLON in panelIds)
        assertTrue(PanelLibrary.ID_14KEY in panelIds)
        assertTrue(PanelLibrary.ID_9KEY in panelIds)
        assertTrue(PanelLibrary.ID_GBOARD_CLEARFLOW in panelIds)
        assertTrue(PanelLibrary.ID_26KEY_CANGJIE in panelIds)
        assertTrue(PanelLibrary.ID_12KEY_KANA in panelIds)

        val numPanelsDir = File(assetRoot, "num_panels")
        val numFiles = numPanelsDir.listFiles { f -> f.isFile && f.extension == "yaml" }.orEmpty()
        assertTrue(numFiles.size >= 4)
        numFiles.forEach { file ->
            val decoded = NumberPanelLayouts.decodeYaml(file.readText(), builtIn = true)
            assertNotNull("NumPanel YAML failed to parse: ${file.name}", decoded)
        }

        val defaultStrategiesFile = File(assetRoot, "nyaime_config/default_strategies.yaml")
        assertTrue(defaultStrategiesFile.isFile)
        val decodedStrategies = InputStrategyStore.decodeYaml(defaultStrategiesFile.readText())
        assertEquals(4, decodedStrategies.size)

        val defaultSettingsFile = File(assetRoot, "nyaime_config/default_settings.yaml")
        assertTrue(defaultSettingsFile.isFile)
        val settingsSections = SettingsYamlConfig.decodeYaml(defaultSettingsFile.readText())
        assertTrue("kime_settings" in settingsSections)

        val schemesCatalogFile = File(assetRoot, "schemes/SchemesCatalog.yaml")
        assertTrue(schemesCatalogFile.isFile)
        val catalogDoc = AnnotatedYamlHeader.parse(schemesCatalogFile.readText())
        assertEquals("SchemesCatalog", catalogDoc.metadata.name)
        assertTrue(catalogDoc.body.contains("double_pinyin_flypy"))

        val keyExtsDir = File(assetRoot, "key_exts")
        val keyExtFiles = keyExtsDir.listFiles { f -> f.isFile && f.extension == "txt" }.orEmpty()
        assertTrue(keyExtFiles.size >= 3)
        keyExtFiles.forEach { file ->
            assertTrue("key_ext ${file.name} should not be empty", file.readText().isNotBlank())
        }
    }

    @Test
    fun settingsYamlDecodeAcceptsAnnotatedHeader() {
        val annotatedSettings = """
            @name="NyaimeSettings"
            @version="1.0.261213"
            @name_lang_zh="NyaIME 设置"

            kime_settings:
              active_number_panel_id: "calculator"
              vibrator_enabled: false
        """.trimIndent()
        val parsed = SettingsYamlConfig.decodeYaml(annotatedSettings)
        assertEquals("calculator", parsed["kime_settings"]?.get("active_number_panel_id"))
        assertEquals(false, parsed["kime_settings"]?.get("vibrator_enabled"))
    }
}
