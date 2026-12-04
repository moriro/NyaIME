package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateBarOrderTest {

    @Test
    fun defaultOrderMatchesSixVisualSlots() {
        val config = CandidateBarLayoutConfig()
        assertFalse(config.customEnabled)
        assertEquals(
            listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.HIDE_KEYBOARD,
            ),
            config.order,
        )
        assertEquals(config.order, config.visibleSlots())
        assertTrue(config.mergeRightButtons)
    }

    @Test
    fun moveAndToggleVisibilityPreserveCandidatesAndEnableCustom() {
        val moved = CandidateBarLayoutConfig().move(CandidateBarSlot.CLOSE, -1)
        assertTrue(moved.customEnabled)
        assertEquals(
            listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.HIDE_KEYBOARD,
            ),
            moved.order,
        )

        val hiddenMenu = moved.toggleVisibility(CandidateBarSlot.MENU)
        assertFalse(CandidateBarSlot.MENU in hiddenMenu.visibleSlots())
        // 候选词不可隐藏
        val triedHideCandidates = hiddenMenu.toggleVisibility(CandidateBarSlot.CANDIDATES)
        assertTrue(CandidateBarSlot.CANDIDATES in triedHideCandidates.visibleSlots())
    }

    @Test
    fun parseOrderAppendsMissingSlotsWithoutDuplicates() {
        val parsed = CandidateBarLayoutConfig.parseOrder("close,candidates,close,unknown")
        assertEquals(
            listOf(
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.HIDE_KEYBOARD,
            ),
            parsed,
        )
    }

    @Test
    fun presetsProduceExpectedVisibleSlots() {
        assertEquals(CandidateBarSlot.DEFAULT_ORDER, CandidateBarPreset.FULL.toConfig().visibleSlots())
        assertEquals(
            listOf(CandidateBarSlot.MENU, CandidateBarSlot.CANDIDATES, CandidateBarSlot.EXPAND),
            CandidateBarPreset.DEFAULT.toConfig().visibleSlots(),
        )
        assertEquals(
            listOf(CandidateBarSlot.CANDIDATES, CandidateBarSlot.EXPAND, CandidateBarSlot.CLOSE),
            CandidateBarPreset.CLASSIC.toConfig().visibleSlots(),
        )
        assertEquals(
            listOf(CandidateBarSlot.MENU, CandidateBarSlot.CANDIDATES, CandidateBarSlot.HIDE_KEYBOARD),
            CandidateBarPreset.RIGHT_HIDE.toConfig().visibleSlots(),
        )
    }
}
