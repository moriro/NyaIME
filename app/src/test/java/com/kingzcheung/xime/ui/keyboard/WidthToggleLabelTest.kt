package com.kingzcheung.xime.ui.keyboard

import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 验证已移除的 full_shape 会被历史配置兼容过滤，简繁与常规按钮状态文案正常。 */
class WidthToggleLabelTest {
    @Test fun removedFullShapeIsFilteredAndRemainingButtonsShowLabels() {
        assertNull(ToolbarButton.fromId("full_shape"))
        assertEquals(emptyList<String>(), ToolbarButton.normalizeIds(listOf("full_shape", "auto_full_width")))
        val trad = ToolbarButtonItem.Builtin(ToolbarButton.TRADITIONAL)
        assertEquals("繁体", trad.stateLabel(active = true))
        assertEquals("简体", trad.stateLabel(active = false))
        val glass = ToolbarButtonItem.Builtin(ToolbarButton.GLASS)
        assertEquals(glass.label, glass.stateLabel(active = true))
        assertEquals(glass.label, glass.stateLabel(active = false))
    }
}
