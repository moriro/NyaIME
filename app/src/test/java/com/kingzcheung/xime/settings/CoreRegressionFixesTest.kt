package com.kingzcheung.xime.settings

import com.kingzcheung.xime.keyboard.KeyboardInputPage
import com.kingzcheung.xime.keyboard.modeSlotTarget
import com.kingzcheung.xime.ui.keyboard.isFullWidthDisplayChar
import com.kingzcheung.xime.ui.keyboard.shouldWrapFullWidthBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreRegressionFixesTest {

    @Test
    fun `full width wrapping box wraps punctuation and excludes all commands`() {
        // Genuine full-width punctuation/symbols should be wrapped
        assertTrue(shouldWrapFullWidthBox("，", "，"))
        assertTrue(shouldWrapFullWidthBox("。", "。"))
        assertTrue(shouldWrapFullWidthBox("！", "！"))
        assertTrue(shouldWrapFullWidthBox("？", "？"))
        assertTrue(shouldWrapFullWidthBox("（", "（"))
        assertTrue(shouldWrapFullWidthBox("￥", "￥"))
        assertTrue(shouldWrapFullWidthBox(null, "【"))
        assertTrue(isFullWidthDisplayChar("「"))

        // Half-width punctuation should NOT be wrapped
        assertFalse(shouldWrapFullWidthBox(",", ","))
        assertFalse(shouldWrapFullWidthBox(".", "."))
        assertFalse(shouldWrapFullWidthBox("!", "!"))

        // Command tokens and truncated Chinese command labels must NEVER be boxed
        assertFalse(shouldWrapFullWidthBox("\\imeCopy", "复制"))
        assertFalse(shouldWrapFullWidthBox("\\imeCopy", "复"))
        assertFalse(shouldWrapFullWidthBox("\\cyCopy", "复"))
        assertFalse(shouldWrapFullWidthBox("\\imePaste", "粘贴"))
        assertFalse(shouldWrapFullWidthBox("\\imeClipboard", "剪贴板"))
        assertFalse(shouldWrapFullWidthBox("\\imeClipboard", "剪"))
        assertFalse(shouldWrapFullWidthBox("\\imeUndo", "撤销"))
        assertFalse(shouldWrapFullWidthBox("\\imeRedo", "重做"))
        assertFalse(shouldWrapFullWidthBox("\\imeSelectAll", "全选"))
        assertFalse(shouldWrapFullWidthBox("\\imeClear", "清"))
        assertFalse(shouldWrapFullWidthBox(null, "复制"))
        assertFalse(shouldWrapFullWidthBox(null, "剪贴板"))
        assertFalse(shouldWrapFullWidthBox(null, "退格"))
    }

    @Test
    fun `number panel mode slot uses number action matching Alt key trigger`() {
        val numberTarget = modeSlotTarget(KeyboardInputPage.TEXT, 2, "中文")
        assertEquals("123", numberTarget.label)
        assertEquals("number", numberTarget.action)
    }

    @Test
    fun `panel library and strategy catalog support cangjie zhuyin and stroke`() {
        val ids = PanelLibrary.builtinFallbackPanels.map { it.id }.toSet()
        assertTrue(PanelLibrary.ID_26KEY_CANGJIE in ids)
        assertTrue(PanelLibrary.ID_ZHUYIN in ids)
        assertTrue(PanelLibrary.ID_STROKE in ids)

        assertEquals(PanelLibrary.ID_26KEY_CANGJIE, PanelLibrary.inferPanelIdForSchema("cyime_cangjie"))
        assertEquals(PanelLibrary.ID_26KEY_CANGJIE, PanelLibrary.inferPanelIdForSchema("cyime_quick"))
        assertEquals(PanelLibrary.ID_ZHUYIN, PanelLibrary.inferPanelIdForSchema("cyime_zhuyin"))
        assertEquals(PanelLibrary.ID_STROKE, PanelLibrary.inferPanelIdForSchema("stroke"))

        val cangjiePanel = PanelLibrary.builtinFallbackPanels.first { it.id == PanelLibrary.ID_26KEY_CANGJIE }
        val zhuyinPanel = PanelLibrary.builtinFallbackPanels.first { it.id == PanelLibrary.ID_ZHUYIN }
        val strokePanel = PanelLibrary.builtinFallbackPanels.first { it.id == PanelLibrary.ID_STROKE }

        val cangjieSchemes = StrategySchemeCatalog.optionsFor(cangjiePanel, InputLanguage.CHINESE)
        assertNotNull(cangjieSchemes.firstOrNull { it.schemeId == "cyime_cangjie" })
        assertNotNull(cangjieSchemes.firstOrNull { it.schemeId == "cyime_quick" })

        val zhuyinSchemes = StrategySchemeCatalog.optionsFor(zhuyinPanel, InputLanguage.CHINESE)
        assertNotNull(zhuyinSchemes.firstOrNull { it.schemeId == "cyime_zhuyin" })

        val strokeSchemes = StrategySchemeCatalog.optionsFor(strokePanel, InputLanguage.CHINESE)
        assertNotNull(strokeSchemes.firstOrNull { it.schemeId == "stroke" })
    }

    @Test
    fun `selective backup filter isolates settings vs panels_schemes vs key_extensions`() {
        val sampleJson = """
            {
              "dark_mode": {"t":"i","v":1},
              "current_schema": {"t":"s","v":"rime_ice"},
              "active_input_strategy_id_v1": {"t":"s","v":"zh_flypy_26"},
              "qwerty_symbol_up_q": {"t":"s","v":"1"},
              "llm_api_key": {"t":"s","v":"secret"}
            }
        """.trimIndent()

        val settingsOnly = BackupManager.parsePrefs(
            BackupManager.filterSettingsJson(sampleJson, setOf(BackupCategory.SETTINGS)).toByteArray()
        )
        assertEquals(setOf("dark_mode"), settingsOnly.keys)

        val panelsOnly = BackupManager.parsePrefs(
            BackupManager.filterSettingsJson(sampleJson, setOf(BackupCategory.PANELS_SCHEMES)).toByteArray()
        )
        assertEquals(setOf("current_schema", "active_input_strategy_id_v1"), panelsOnly.keys)

        val extOnly = BackupManager.parsePrefs(
            BackupManager.filterSettingsJson(sampleJson, setOf(BackupCategory.KEY_EXTENSIONS)).toByteArray()
        )
        assertEquals(setOf("qwerty_symbol_up_q"), extOnly.keys)
    }
}
