package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateBarOrderTest {

    @Test
    fun defaultOrderMatchesFiveVisualSlots() {
        val config = CandidateBarLayoutConfig()
        assertFalse(config.customEnabled)
        assertEquals(
            listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.EXPAND,
                CandidateBarSlot.CLOSE,
            ),
            config.order,
        )
        assertEquals(config.order, config.visibleSlots())
    }

    @Test
    fun moveAndToggleVisibilityPreserveCandidatesAndEnableCustom() {
        val moved = CandidateBarLayoutConfig().move(CandidateBarSlot.CLOSE, -2)
        assertTrue(moved.customEnabled)
        assertEquals(
            listOf(
                CandidateBarSlot.MENU,
                CandidateBarSlot.COMPOSING,
                CandidateBarSlot.CLOSE,
                CandidateBarSlot.CANDIDATES,
                CandidateBarSlot.EXPAND,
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
            ),
            parsed,
        )
    }
}
