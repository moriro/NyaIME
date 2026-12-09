package com.kingzcheung.xime.ui.keyboard

import com.kingzcheung.xime.keyboard.ToolbarButton
import org.junit.Assert.assertEquals
import org.junit.Test

class UndoRedoToolbarTest {

    @Test
    fun redoAppearsNextToUndoOnlyWhenConfiguredWithoutRedoAndCanRedo() {
        val base = listOf(ToolbarButton.CLIPBOARD.id, ToolbarButton.UNDO.id, ToolbarButton.SETTINGS.id)

        assertEquals(
            listOf(ToolbarButton.CLIPBOARD.id, ToolbarButton.UNDO.id, ToolbarButton.REDO.id, ToolbarButton.SETTINGS.id),
            resolveVisibleToolbarIds(base, canUndo = true, canRedo = true),
        )
        assertEquals(
            base,
            resolveVisibleToolbarIds(base, canUndo = true, canRedo = false),
        )

        val bothConfigured = listOf(ToolbarButton.REDO.id, ToolbarButton.CLIPBOARD.id, ToolbarButton.UNDO.id)
        assertEquals(
            bothConfigured,
            resolveVisibleToolbarIds(bothConfigured, canUndo = true, canRedo = true),
        )
    }
}
