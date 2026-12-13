package com.kingzcheung.xime.settings

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.ui.keyboard.KeyGestureActions
import com.kingzcheung.xime.ui.keyboard.KeyboardKeyMetrics
import com.kingzcheung.xime.ui.keyboard.SymbolInputMode
import com.kingzcheung.xime.ui.keyboard.withSymbolInput
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class KeySymbolConfigCodecTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @After fun cleanup() {
        CustomKeySymbols.saveQwertyExtras(app, false, emptyMap(), reload = false)
        CustomKeySymbols.saveQwertyExtras(app, true, emptyMap(), reload = false)
        CustomKeySymbols.saveCharKeys(app, false, emptyMap(), reload = false)
        CustomKeySymbols.saveCharKeys(app, true, emptyMap(), reload = false)
    }

    @Test fun parsesDelimitedEscapesAndUnicodeWithoutSingleCharSplit() {
        // 强制使用 ; 分隔，无分号的多字符文本保持为一个完整条目
        assertEquals(listOf("F_f"), KeySymbolConfigCodec.parseValue("F_f"))
        assertEquals(listOf("23456789"), KeySymbolConfigCodec.parseValue("23456789"))
        assertEquals(listOf("2", "3", "4", "5", "6", "7", "8", "9"), KeySymbolConfigCodec.parseValue("2;3;4;5;6;7;8;9"))
        assertEquals(listOf("A", "a", "/", "\\", ";"), KeySymbolConfigCodec.parseValue("""A;a;/;\\;\;"""))
        assertEquals(listOf("_", "——"), KeySymbolConfigCodec.parseValue("_;——"))
        assertEquals(listOf("；;"), KeySymbolConfigCodec.parseValue("""；\;"""))
        assertEquals(listOf("；", ";"), KeySymbolConfigCodec.parseValue("""；;\;"""))
        assertEquals(listOf(";"), KeySymbolConfigCodec.parseValue("""\;"""))
        assertEquals(listOf(" ", "\u3000", "\t", "\n"), KeySymbolConfigCodec.parseValue("""\s;\w;\t;\n"""))
        assertEquals(listOf("\u3000", "A", "😀"), KeySymbolConfigCodec.parseValue("""\u3000;\u0041;\u{1F600}"""))
        assertEquals(listOf("", "", "a", "b"), KeySymbolConfigCodec.parseValue(";;a;b"))
        assertEquals("␣", KeySymbolConfigCodec.displayLabel(" "))
        assertEquals("□", KeySymbolConfigCodec.displayLabel("\u3000"))

        val withActions = KeySymbolConfigCodec.parseValue("""c;\imeCopy;\imePaste;\imeUndo;\imeRedo""")
        assertEquals(listOf("c", "\\imeCopy", "\\imePaste", "\\imeUndo", "\\imeRedo"), withActions)
        assertEquals("copy", KeySymbolConfigCodec.actionIdOf(withActions[1]))
        assertEquals("复制", KeySymbolConfigCodec.displayLabel(withActions[1]))
        assertEquals("""c;\imeCopy;\imePaste;\imeUndo;\imeRedo""", KeySymbolConfigCodec.formatValue(withActions))
        assertEquals(listOf("z", "\\imeUndo"), KeySymbolConfigCodec.parseValue("""z;\imeUndo"""))

        // 兼容读取历史 \cy... 动作并规范化为 \ime...
        val legacyActions = KeySymbolConfigCodec.parseValue("""c;\cyCopy;\cyPaste;\cyUndo;\cyRedo""")
        assertEquals(listOf("c", "\\imeCopy", "\\imePaste", "\\imeUndo", "\\imeRedo"), legacyActions)
        assertEquals("copy", KeySymbolConfigCodec.actionIdOf("\\cyCopy"))
        // formatValue 始终用 ; 分隔，不再紧凑连写
        assertEquals("a;b", KeySymbolConfigCodec.formatValue(listOf("a", "b")))
    }

    @Test fun parsesAllBuiltInPresetsWithoutErrors() {
        for (preset in KeySymbolPresets.all) {
            val code = preset.code ?: continue
            val parsed = KeySymbolConfigCodec.parseSchemeCode(code)
            assertTrue("Preset ${preset.id} had errors: ${parsed.errors}", parsed.errors.isEmpty())
            assertTrue(parsed.entries.isNotEmpty())
        }
        val zh = KeySymbolConfigCodec.parseSchemeCode(KeySymbolPresets.byId("gboard_zh_cn")!!.code!!)
        assertEquals(listOf("_", "——"), zh.entries["f"])
        assertEquals(listOf("；", ";"), zh.entries["b"])
        assertEquals(listOf("，", "、"), zh.entries[","])
        assertEquals(15, zh.entries["."]!!.size)
        assertEquals("……", zh.entries["."]!![1])
        assertEquals("——", zh.entries["."]!!.last())

        val accents = KeySymbolConfigCodec.parseSchemeCode(KeySymbolPresets.byId("gboard_alphabet_accents")!!.code!!)
        assertEquals(listOf(">", "í", "î", "ì", "ĭ", "ī", "ï", "ĩ", "ĳ", "į", "ı"), accents.entries["i"])
    }

    @Test fun roundTripsExportAndApplySchemeCode() {
        val zhPreset = KeySymbolPresets.byId("gboard_zh_cn")!!.code!!
        val parsed = KeySymbolConfigCodec.parseSchemeCode(zhPreset)
        val base = QwertySwipeSymbols.slotIds.associateWith { "" }
        val applied = CustomKeySymbols.applySchemeEntries(parsed.entries, base)

        assertEquals("～", applied.qwertyValues["up.q"])
        assertEquals("~", applied.qwertyValues["down.q"])
        assertEquals(listOf("「"), applied.letterExtras["t"])
        assertEquals(listOf("¹", "½", "⅓", "¼", "⅛"), applied.charKeys["1"])
        assertEquals(listOf("，", "、"), applied.charKeys[","])

        val exported = CustomKeySymbols.exportQwertyCode("test", applied.qwertyValues, applied.letterExtras, applied.charKeys)
        val reparsed = KeySymbolConfigCodec.parseSchemeCode(exported)
        assertTrue(reparsed.errors.isEmpty())
        assertEquals(applied.charKeys["."], reparsed.entries["."])
        assertEquals(listOf("【", "[", "「"), reparsed.entries["t"])
    }

    @Test fun multiRowGridMetricsKeepTopToBottomLeftToRightOrderAndStepIn2D() {
        val items = listOf(">", "í", "î", "ì", "ĭ", "ī", "ï", "ĩ", "ĳ", "į", "ı")
        val cols = KeyboardKeyMetrics.longPressGridColumns(items.size)
        assertEquals(4, cols)
        val (ordered, anchorIdx) = KeyboardKeyMetrics.longPressGridOrder(
            items = items, nearFirst = listOf(">"), keyCenterX = 220f, gridLeft = 100f, cellWidth = 50f, columns = cols)
        assertEquals(items, ordered)
        assertEquals(0, anchorIdx)

        // 从上到下、从左到右：往下一格进第二行（+cols），往右一格加一列（+1）
        assertEquals(0, KeyboardKeyMetrics.longPressGridStep(anchorIdx, 0f, 0f, 50f, 44f, cols, items.size))
        assertEquals(4, KeyboardKeyMetrics.longPressGridStep(anchorIdx, 0f, 44f, 50f, 44f, cols, items.size))
        assertEquals(5, KeyboardKeyMetrics.longPressGridStep(anchorIdx, 50f, 44f, 50f, 44f, cols, items.size))
    }

    @Test fun octaFlickDirectionFollowsNineOClockClockwiseOrder() {
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.TAP, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(5f, 5f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.LEFT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(-40f, 0f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.UP_LEFT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(-30f, -30f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.UP, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(0f, -40f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.UP_RIGHT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(30f, -30f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.RIGHT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(40f, 0f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.DOWN_RIGHT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(30f, 30f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.DOWN, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(0f, 40f, 20f))
        assertEquals(com.kingzcheung.xime.ui.keyboard.OctaFlickDirection.DOWN_LEFT, com.kingzcheung.xime.ui.keyboard.octaFlickDirection(-30f, 30f, 20f))
    }

    @Test fun allBuiltinKeySymbolPresetsParseCleanly() {
        val ids = KeySymbolPresets.all.map { it.id }.toSet()
        assertTrue("vertical_flick" in ids)
        assertTrue("cross_flick" in ids)
        assertTrue("octa_flick" in ids)
        assertTrue("long_press_bubble" in ids)
        for (preset in KeySymbolPresets.all) {
            val code = preset.code ?: continue
            val parsed = KeySymbolConfigCodec.parseSchemeCode(code)
            assertTrue("Preset ${preset.id} had errors: ${parsed.errors}", parsed.errors.isEmpty())
            assertTrue("Preset ${preset.id} parsed empty", parsed.entries.isNotEmpty())
        }
    }

    @Test fun longPressModeOpensPopupWhenExtrasConfigured() {
        val events = mutableListOf<String>()
        val base = KeyGestureActions(
            text = "t", onTap = {}, onPress = {}, onRelease = {}, onPreview = {},
            upText = "【", downText = "[",
            onUp = { events += "up:$it" },
            onDown = { events += "down:$it" },
            onLongPressSelect = { events += "extra:$it" },
        )
        val mapped = base.withSymbolInput(SymbolInputMode.LONG_PRESS, "【", extraSymbols = listOf("「", "{"))
        assertEquals(listOf("【", "「", "{"), mapped.longPressItems)
        mapped.onLongPressSelect!!.invoke("「")
        assertEquals(listOf("extra:「"), events)
    }

    @Test fun longPressModeIncludesDownAndHorizontalSymbols() {
        val base = KeyGestureActions(
            text = "y", onTap = {}, onPress = {}, onRelease = {}, onPreview = {},
            upText = "]", downText = "ÿ",
            onUp = {}, onDown = {}, onLongPressSelect = {},
        )
        val mapped = base.withSymbolInput(
            mode = SymbolInputMode.LONG_PRESS,
            symbol = "]",
            downSymbol = "ÿ",
            leftSymbol = "«",
            rightSymbol = "»",
            extraSymbols = listOf("ý"),
        )
        assertEquals(listOf("]", "ÿ", "«", "»", "ý"), mapped.longPressItems)
    }

    @Test fun emptyStaysEmptyWithoutCyNoneAndPreservesEmptySlots() {
        // 兼容解析历史 \cyNone 与 \imeNone 为空位
        val legacy = KeySymbolConfigCodec.parseValue("""a;b;\cyNone;c;\imeNone;d;eve""")
        assertEquals(listOf("a", "b", "", "c", "", "d", "eve"), legacy)
        assertTrue(KeySymbolConfigCodec.isNoneToken("\\imeNone"))
        assertTrue(KeySymbolConfigCodec.isNoneToken("\\cyNone"))
        val slots = KeySymbolConfigCodec.toSlots4("""a;b;;c;d;;eve""")
        assertEquals("a", slots.left)
        assertEquals("b", slots.up)
        assertEquals("", slots.right)
        assertEquals("c", slots.down)
        // extras 中间空位保留，不因过滤导致后续方向错位
        assertEquals(listOf("d", "", "eve"), slots.extras)

        val formatted = KeySymbolConfigCodec.formatValue4(
            KeySymbolConfigCodec.fromSlots4(left = "a", up = "b", right = "", down = "c", extras = listOf("d", "", "eve")),
        )
        assertEquals("a;b;;c;d;;eve", formatted)
        assertTrue(!formatted.contains(KeySymbolConfigCodec.NONE_TOKEN))
        assertEquals(slots, KeySymbolConfigCodec.toSlots4(formatted))

        // 可见操作列表不包含 \cyNone，并包含新增实用动作
        assertTrue(KeySymbolConfigCodec.visibleActionEscapes.none { it.token == KeySymbolConfigCodec.NONE_TOKEN })
        val moreActions = KeySymbolConfigCodec.parseValue("""\cyClear;\cyClearAll;\cyUndoClear;\cyForwardDelete;\cyHideKeyboard;\cyMenu;\cyEditPanel""")
        assertEquals("clear_composition", KeySymbolConfigCodec.actionIdOf(moreActions[0]))
        assertEquals("clear_all", KeySymbolConfigCodec.actionIdOf(moreActions[1]))
        assertEquals("undo_clear", KeySymbolConfigCodec.actionIdOf(moreActions[2]))
        assertEquals("forward_delete", KeySymbolConfigCodec.actionIdOf(moreActions[3]))
        assertEquals("hide_keyboard", KeySymbolConfigCodec.actionIdOf(moreActions[4]))
        assertEquals("menu", KeySymbolConfigCodec.actionIdOf(moreActions[5]))
        assertEquals("edit_panel", KeySymbolConfigCodec.actionIdOf(moreActions[6]))
    }

    @Test fun multiLanguageKeyExtensionStorageIsIsolated() {
        CustomKeySymbols.saveLangUpDown(app, "ja", mapOf("up.q" to "あ", "down.q" to ""), reload = false)
        CustomKeySymbols.saveLangHorizontal(app, "ja", mapOf("left.q" to "「", "right.q" to "」"), reload = false)
        CustomKeySymbols.saveLangExtras(app, "ja", mapOf("q" to listOf("ぁ", "", "ア")), reload = false)
        assertEquals(mapOf("up.q" to "あ", "down.q" to ""), CustomKeySymbols.loadLangUpDown(app, "ja"))
        assertEquals(mapOf("left.q" to "「", "right.q" to "」"), CustomKeySymbols.loadLangHorizontal(app, "ja"))
        assertEquals(mapOf("q" to listOf("ぁ", "", "ア")), CustomKeySymbols.loadLangExtras(app, "ja"))
        assertTrue(CustomKeySymbols.loadLangUpDown(app, "ko").isEmpty())
    }

    @Test fun userPresetCrudRoundTrip() {
        val preset = CustomKeySymbols.UserPreset(
            id = "test_preset_1",
            name = "我的测试方案",
            boardTag = "zh",
            code = "a = @;#;\\cyNone;$;á",
        )
        CustomKeySymbols.saveUserPreset(app, preset)
        val loaded = CustomKeySymbols.loadUserPresets(app, "zh")
        assertTrue(loaded.any { it.id == preset.id && it.name == preset.name && it.code == preset.code })
        CustomKeySymbols.deleteUserPreset(app, preset.id)
        assertTrue(CustomKeySymbols.loadUserPresets(app, "zh").none { it.id == preset.id })
    }

    @Test fun actionLabelsStayWithinThreeFullWidthCharsAndPresetsFillAllDirections() {
        for (entry in KeySymbolConfigCodec.actionEscapes) {
            assertTrue("动作文案超 3 字: ${entry.token} -> ${entry.label}", entry.label.length <= 3)
        }
        val cross = KeySymbolPresets.all.first { it.id == "cross_flick" }
        val octa = KeySymbolPresets.all.first { it.id == "octa_flick" }
        assertTrue(cross.fourWay)
        assertTrue(octa.fourWay)
        val crossParsed = KeySymbolConfigCodec.parseSchemeCode(cross.code!!)
        val octaParsed = KeySymbolConfigCodec.parseSchemeCode(octa.code!!)
        assertTrue(crossParsed.errors.isEmpty())
        assertTrue(octaParsed.errors.isEmpty())
        for (ch in 'a'..'z') {
            val k = ch.toString()
            assertEquals("cross $k should have 4 items", 4, crossParsed.entries[k]?.count { it.isNotEmpty() })
            assertEquals("octa $k should have 8 items", 8, octaParsed.entries[k]?.count { it.isNotEmpty() })
        }
        val appliedOcta = CustomKeySymbols.applySchemeEntries(octaParsed.entries, QwertySwipeSymbols.slotIds.associateWith { "" }, fourWay = octa.fourWay)
        // 验证 j 键按 9 点钟顺时针映射完整 8 方位：左(+)、左上(±)、上(×)、右上(÷)、右(=)、右下(≠)、下(≈)、左下(∞)
        assertEquals("+", appliedOcta.horizValues["left.j"])
        assertEquals("±", appliedOcta.qwertyValues["up.j"])
        assertEquals("×", appliedOcta.horizValues["right.j"])
        assertEquals("÷", appliedOcta.qwertyValues["down.j"])
        assertEquals(listOf("=", "≠", "≈", "∞"), appliedOcta.letterExtras["j"])
        // 验证新增 user preset: 26键 米字拂动
        val imeOcta = KeySymbolPresets.byId("octa_26_ime")!!
        assertTrue(imeOcta.fourWay)
        val imeOctaParsed = KeySymbolConfigCodec.parseSchemeCode(imeOcta.code!!)
        assertTrue(imeOctaParsed.errors.isEmpty())
        assertEquals("switch_ime", KeySymbolConfigCodec.actionIdOf(imeOctaParsed.entries["w"]!![0]))
        assertEquals("paste", KeySymbolConfigCodec.actionIdOf(imeOctaParsed.entries["v"]!![0]))
        assertEquals("clipboard", KeySymbolConfigCodec.actionIdOf(imeOctaParsed.entries["v"]!![1]))
    }
}
