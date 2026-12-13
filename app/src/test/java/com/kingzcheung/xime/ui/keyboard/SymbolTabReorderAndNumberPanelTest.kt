package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.data.CustomSymbolTabs
import com.kingzcheung.xime.settings.CustomFunctionKey
import com.kingzcheung.xime.settings.CustomKeySymbols
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.NumberPanelKind
import com.kingzcheung.xime.settings.NumberPanelLayout
import com.kingzcheung.xime.settings.NumberPanelLayouts
import com.kingzcheung.xime.settings.SettingsPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class SymbolTabReorderAndNumberPanelTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun reorderVisibleTabIdsPreservesHiddenTabSlots() {
        val all = listOf("recent", "emoji", "hidden_a", "symbols", "hidden_b", "math", "cjk")
        val visibleNew = listOf("math", "recent", "cjk", "emoji", "symbols")
        assertEquals(
            listOf("math", "recent", "hidden_a", "cjk", "hidden_b", "emoji", "symbols"),
            reorderVisibleTabIds(all, visibleNew),
        )
    }

    @Test
    fun numberPanelPresetsAndCustomRoundTripAndSyncWithTop789() {
        val presetIds = NumberPanelLayouts.builtinPresets.map { it.id }
        assertEquals(
            listOf(
                NumberPanelLayouts.ID_CLASSIC_123,
                NumberPanelLayouts.ID_CLASSIC_789,
                NumberPanelLayouts.ID_CALCULATOR,
                NumberPanelLayouts.ID_COMPACT_LARGE,
            ),
            presetIds,
        )

        SettingsPreferences.setActiveNumberPanelId(context, NumberPanelLayouts.ID_CLASSIC_789)
        assertTrue(SettingsPreferences.isNumberPadTop789(context))
        assertEquals(NumberPanelKind.CLASSIC_789, NumberPanelLayouts.resolveActive(context, SettingsPreferences.getActiveNumberPanelId(context)).kind)

        SettingsPreferences.setNumberPadTop789(context, false)
        assertEquals(NumberPanelLayouts.ID_CLASSIC_123, SettingsPreferences.getActiveNumberPanelId(context))

        val custom = NumberPanelLayouts.freshCustom()
            .copy(id = "custom_num_test01", name = "测试面板")
            .replaceKeyAt(0, 0, "A")
            .insertKeyAt(0, 0, "B")
            .withWidth(CustomFunctionKey.ENTER.token, 1.8f)
        assertTrue(custom.valid())
        NumberPanelLayouts.saveCustom(context, custom)

        val loaded = NumberPanelLayouts.find(context, "custom_num_test01")
        assertEquals("测试面板", loaded?.name)
        assertEquals("A", loaded?.rows?.get(0)?.get(0))
        assertEquals("B", loaded?.rows?.get(0)?.get(1))
        assertEquals(1.8f, loaded?.widthOf(CustomFunctionKey.ENTER.token) ?: 0f, 0.01f)

        SettingsPreferences.setActiveNumberPanelId(context, "custom_num_test01")
        assertEquals("custom_num_test01", KeyboardInputPreferences.read(context).activeNumberPanelId)

        NumberPanelLayouts.deleteCustom(context, "custom_num_test01")
        assertNull(NumberPanelLayouts.find(context, "custom_num_test01"))
        assertEquals(NumberPanelLayouts.ID_CLASSIC_123, SettingsPreferences.getActiveNumberPanelId(context))
    }

    @Test
    fun numberPanelLayoutImmutableEditingOperations() {
        val base = NumberPanelLayout(
            id = "test_edit",
            name = "Edit",
            rows = listOf(listOf("1", "2"), listOf("3", "4"), listOf("0", CustomFunctionKey.ENTER.token)),
        )
        val (movedRight, pos1) = base.moveKey(0, 0, 0, 1)
        assertEquals(0 to 1, pos1)
        assertEquals(listOf("2", "1"), movedRight.rows[0])

        val (movedDown, pos2) = movedRight.moveKey(0, 1, 1, 0)
        assertEquals(1 to 1, pos2)
        assertEquals(listOf("2"), movedDown.rows[0])
        assertEquals(listOf("3", "1", "4"), movedDown.rows[1])

        val added = movedDown.addRow()
        assertEquals(4, added.rows.size)
        val removed = added.removeRow(3)
        assertEquals(3, removed.rows.size)
        assertFalse(removed.removeKeyAt(0, 0).rows[0].isEmpty())
    }

    @Test
    fun numberPanelKeyExtensionsResolveTwoWayAndFourWay() {
        CustomKeySymbols.saveNumberPanelExtensions(
            context,
            mapOf(
                "1" to listOf("①", "¹", "¼", "½", "⅓"),
                "2" to listOf("²", "₂"),
            ),
            reload = true,
        )

        val saved = CustomKeySymbols.loadNumberPanelExtensions(context)
        assertEquals(listOf("①", "¹", "¼", "½", "⅓"), saved["1"])

        val twoWay = KeysConfigHelper.resolveNumberPanelKeyExtension("1", fourWay = false)
        assertEquals("①", twoWay.up)
        assertEquals("¹", twoWay.down)
        assertEquals(listOf("¼", "½", "⅓"), twoWay.extras)

        val fourWay = KeysConfigHelper.resolveNumberPanelKeyExtension("1", fourWay = true)
        assertEquals("①", fourWay.left)
        assertEquals("¹", fourWay.up)
        assertEquals("¼", fourWay.right)
        assertEquals("½", fourWay.down)
        assertEquals(listOf("⅓"), fourWay.extras)

        // 空槽位保留位置，不向前折叠错位
        CustomKeySymbols.saveNumberPanelExtensions(
            context,
            mapOf("2" to listOf("←", "", "→", "↓", "", "↘", "", "↙")),
            reload = true,
        )
        val sparse = KeysConfigHelper.resolveNumberPanelKeyExtension("2", fourWay = true)
        assertEquals("←", sparse.left)
        assertNull(sparse.up)
        assertEquals("→", sparse.right)
        assertEquals("↓", sparse.down)
        assertEquals(listOf("", "↘", "", "↙"), sparse.extras)
    }

    @Test
    fun compactLargeAndStd4x4NumberPanelRowsAlignToSameColumnTotalWidth() {
        val calc = NumberPanelLayouts.builtinPresets.first { it.id == NumberPanelLayouts.ID_CALCULATOR }
        calc.rows.forEach { row -> assertEquals(5.0, row.sumOf { calc.widthOf(it).toDouble() }, 0.001) }

        val compact = NumberPanelLayouts.builtinPresets.first { it.id == NumberPanelLayouts.ID_COMPACT_LARGE }
        compact.rows.forEach { row -> assertEquals(4.0, row.sumOf { compact.widthOf(it).toDouble() }, 0.001) }

        val std4x4 = NumberPanelLayouts.templates.first { it.first == "标准 4×4" }.second
        std4x4.rows.forEach { row -> assertEquals(4.0, row.sumOf { std4x4.widthOf(it).toDouble() }, 0.001) }

        val hex = NumberPanelLayouts.templates.first { it.first == "十六进制" }.second
        hex.rows.forEach { row -> assertEquals(6.0, row.sumOf { hex.widthOf(it).toDouble() }, 0.001) }
    }

    @Test
    fun resolveHorizontalTabSwapMovesAndPreventsStalePingPong() {
        val order = listOf("recent", "emoji", "symbols", "math")
        val initialLayout = mapOf(
            "recent" to (0 to 80),
            "emoji" to (84 to 80),
            "symbols" to (168 to 80),
            "math" to (252 to 80),
        )
        // 右拖经过 emoji 中点时交换
        val swappedRight = resolveHorizontalTabSwap(order, "recent", pointerX = 130f, visibleItems = initialLayout)
        assertEquals(listOf("emoji", "recent", "symbols", "math"), swappedRight)

        // 若 Compose 尚未重排版（visibleItems 仍是交换前坐标，emoji 仍在左侧 84、recent 仍在 0）：禁止向左回弹抖动
        assertNull(resolveHorizontalTabSwap(swappedRight!!, "recent", pointerX = 130f, visibleItems = initialLayout))

        // 重排版完成后（emoji 在 0，recent 在 84）：继续向右拖可正常与 symbols 交换，或明确左拖跨过 emoji 中点再左移
        val relaidOut = mapOf(
            "emoji" to (0 to 80),
            "recent" to (84 to 80),
            "symbols" to (168 to 80),
            "math" to (252 to 80),
        )
        val swappedLeft = resolveHorizontalTabSwap(swappedRight, "recent", pointerX = 30f, visibleItems = relaidOut)
        assertEquals(listOf("recent", "emoji", "symbols", "math"), swappedLeft)
    }

    @Test
    fun customSymbolTabsOrderPersistsAcrossCacheClearAndUpdatesRevision() {
        CustomSymbolTabs.clearCache()
        val revBefore = CustomSymbolTabs.revision
        val targetOrder = listOf("math", "symbols", "recent", "emoji", "kaomoji", "cjk", "shapes")
        CustomSymbolTabs.saveTabOrder(context, targetOrder)
        assertTrue(CustomSymbolTabs.revision > revBefore)

        CustomSymbolTabs.clearCache()
        val reloaded = CustomSymbolTabs.loadTabOrder(context)
        assertEquals(targetOrder, reloaded)
    }
}
