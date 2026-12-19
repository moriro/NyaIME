package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsYamlConfigTest {

    @Test
    fun encodeAndDecodeRoundTripPreservesTypedSettings() {
        val sections = linkedMapOf<String, Map<String, Any?>>(
            "kime_settings" to linkedMapOf(
                "dark_mode" to 1,
                "number_row_enabled" to true,
                "key_border_opacity" to 0.35f,
                "theme_id" to "liquid_glass",
                "enabled_languages" to setOf("zh", "en", "ja"),
                "quoted_note" to "line1\nline2 \"quoted\"",
            ),
            "handwriting" to linkedMapOf(
                "stroke_width" to 14,
            ),
        )

        val yaml = SettingsYamlConfig.encodeYaml(sections)
        val decoded = SettingsYamlConfig.decodeYaml(yaml)

        val main = decoded["kime_settings"]!!
        assertEquals(1L, main["dark_mode"])
        assertEquals(true, main["number_row_enabled"])
        assertEquals(0.35, (main["key_border_opacity"] as Double), 1e-5)
        assertEquals("liquid_glass", main["theme_id"])
        assertEquals(setOf("zh", "en", "ja"), main["enabled_languages"])
        assertEquals("line1\nline2 \"quoted\"", main["quoted_note"])
        assertEquals(14L, decoded["handwriting"]!!["stroke_width"])
    }

    @Test
    fun pureSettingKeyFilterExcludesDictionariesKeyExtensionsPanelsSchemesAndDeviceState() {
        assertTrue(SettingsYamlConfig.isPureSettingKey("dark_mode"))
        assertTrue(SettingsYamlConfig.isPureSettingKey("number_row_height_percent"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("qwerty_symbol_up_q"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("cell_dictionary_enabled"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("symbol_tab_order_v1"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("custom_keyboard_layouts"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("current_schema"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("enabled_schemas"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("enabled_languages"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("active_input_strategy_id_v1"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("active_number_panel_id"))
        assertFalse(SettingsYamlConfig.isPureSettingKey("llm_api_key"))
    }
}
