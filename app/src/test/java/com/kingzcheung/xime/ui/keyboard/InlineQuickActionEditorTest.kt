package com.kingzcheung.xime.ui.keyboard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.kingzcheung.xime.keyboard.QuickActionLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class InlineQuickActionEditorTest {
    @Test fun hideAndRestoreAppendInOrderAndPreserveUnavailableEntries() {
        val saved = QuickActionLayout(listOf("emoji"), listOf("settings", "unavailable", "sound"))
        val editor = InlineQuickActionEditor()
        val available = listOf("emoji", "settings", "sound", "ocr", "glass")
        editor.start(saved, listOf("emoji"), listOf("settings", "sound"), available = available)
        assertEquals(listOf("ocr", "glass"), editor.unused)
        editor.toggleVisibility("sound")
        assertEquals(listOf("settings"), editor.menu)
        assertEquals(listOf("ocr", "glass", "sound"), editor.unused)
        editor.toggleVisibility("ocr")
        assertEquals(listOf("settings", "ocr"), editor.menu)
        assertEquals(listOf("glass", "sound"), editor.unused)
        val result = editor.finish()
        assertEquals(listOf("settings", "unavailable", "ocr"), result.menu)
        editor.start(result, listOf("emoji"), listOf("settings", "ocr"), available = available)
        editor.toggleVisibility("settings")
        assertEquals("「设置」不能撤掉", listOf("settings", "ocr"), editor.menu)
        assertEquals(listOf("settings", "unavailable", "ocr"), editor.finish().menu)
    }

    @Test fun hoveringShowsOrderBeforeReleaseAndAvoidsJitter() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(emptyList(), listOf("settings", "emoji", "clipboard")),
            emptyList(), listOf("settings", "emoji", "clipboard"))
        editor.register("settings", Rect(0f, 0f, 10f, 10f))
        editor.register("emoji", Rect(10f, 0f, 20f, 10f))
        editor.register("clipboard", Rect(20f, 0f, 30f, 10f))
        editor.begin(Offset(5f, 5f))
        editor.move(Offset(15f, 5f))
        assertEquals(listOf("emoji", "settings", "clipboard"), editor.menu)
        editor.move(Offset(16f, 5f)) // Before layout reports new bounds, do not swap back.
        assertEquals(listOf("emoji", "settings", "clipboard"), editor.menu)
        editor.register("emoji", Rect(0f, 0f, 10f, 10f))
        editor.register("settings", Rect(10f, 0f, 20f, 10f))
        editor.move(Offset(17f, 5f))
        editor.move(Offset(25f, 5f))
        assertEquals(listOf("emoji", "clipboard", "settings"), editor.menu)
        editor.cancelDrag()
        assertEquals(listOf("settings", "emoji", "clipboard"), editor.menu)
    }

    @Test fun hoveringAcrossSectionsPreviewsBeforeSaving() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(listOf("emoji"), listOf("settings")), listOf("emoji"), listOf("settings"))
        editor.register("emoji", Rect(0f, 0f, 10f, 10f))
        editor.register("settings", Rect(0f, 20f, 10f, 30f))
        editor.begin(Offset(5f, 5f))
        assertEquals(true, editor.dragFromToolbar)
        editor.move(Offset(5f, 25f))
        assertEquals(false, editor.dragFromToolbar)
        assertEquals(10f, editor.dragBounds.width)
        editor.register("emoji", Rect(10f, 20f, 20f, 30f))
        editor.toolbarArea = Rect(0f, 0f, 20f, 10f)
        editor.move(Offset(5f, 5f))
        assertEquals(true, editor.dragFromToolbar)
        editor.move(Offset(5f, 25f))
        assertEquals(emptyList<String>(), editor.toolbar)
        assertEquals(listOf("emoji", "settings"), editor.menu)
        editor.drop(Offset(5f, 25f))
        assertEquals(listOf("emoji", "settings"), editor.finish().menu)
    }

    @Test fun draggedItemKeepsTheGrabPointUnderTheFinger() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(listOf("emoji"), listOf("settings")), listOf("emoji"), listOf("settings"))
        editor.register("emoji", Rect(10f, 20f, 50f, 60f))
        editor.begin(Offset(15f, 30f))
        editor.move(Offset(85f, 110f))
        assertEquals(Offset(80f, 100f), editor.dragTopLeft())
        editor.cancelDrag()
    }

    @Test fun droppingOnLaterCardPlacesItAtThatPosition() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(emptyList(), listOf("settings", "emoji", "clipboard")),
            emptyList(), listOf("settings", "emoji", "clipboard"))
        editor.register("settings", Rect(0f, 0f, 10f, 10f))
        editor.register("clipboard", Rect(20f, 0f, 30f, 10f))
        editor.begin(Offset(5f, 5f))
        editor.drop(Offset(25f, 5f))
        assertEquals(listOf("emoji", "clipboard", "settings"), editor.menu)
    }

    @Test fun movesBetweenAreasAndRestoresHiddenEntriesOnSave() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(listOf("emoji", "hidden", "voice"), listOf("settings", "clipboard")),
            listOf("emoji", "voice"), listOf("settings", "clipboard"))
        editor.register("voice", Rect(10f, 0f, 20f, 10f))
        editor.register("clipboard", Rect(10f, 20f, 20f, 30f))
        editor.begin(Offset(15f, 5f))
        editor.drop(Offset(15f, 25f))
        assertEquals(listOf("emoji"), editor.toolbar)
        assertEquals(listOf("settings", "voice", "clipboard"), editor.menu)
        val saved = editor.finish()
        assertEquals(listOf("emoji", "hidden"), saved.toolbar)
        assertEquals(listOf("settings", "voice", "clipboard"), saved.menu)
        assertFalse(editor.active)
    }

    @Test fun emptyToolbarAcceptsDropAndCancelledDragDoesNotMove() {
        val editor = InlineQuickActionEditor()
        editor.start(QuickActionLayout(emptyList(), listOf("settings", "emoji")), emptyList(), listOf("settings", "emoji"))
        editor.toolbarArea = Rect(0f, 0f, 100f, 10f)
        editor.register("emoji", Rect(0f, 20f, 20f, 40f))
        editor.begin(Offset(10f, 30f))
        editor.cancelDrag()
        assertEquals(emptyList<String>(), editor.toolbar)
        editor.begin(Offset(10f, 30f))
        editor.drop(Offset(50f, 5f))
        assertEquals(listOf("emoji"), editor.toolbar)
        assertEquals(listOf("settings"), editor.menu)
    }

    @Test fun resetRestoresDefaultToolbarMenuAndUnusedOrderAndDropIntoUnusedWorks() {
        val editor = InlineQuickActionEditor()
        val available = listOf("emoji", "clipboard", "edit", "settings", "voice", "ocr")
        editor.start(QuickActionLayout(listOf("settings"), listOf("voice")), listOf("settings"), listOf("voice"), available = available)
        editor.unusedArea = Rect(0f, 60f, 100f, 90f)
        editor.register("voice", Rect(10f, 20f, 30f, 40f))
        editor.begin(Offset(20f, 30f))
        editor.drop(Offset(50f, 75f))
        assertEquals(emptyList<String>(), editor.menu)
        assertEquals(listOf("emoji", "clipboard", "edit", "ocr", "voice"), editor.unused)

        editor.reset()
        val expectedBar = com.kingzcheung.xime.keyboard.ToolbarButton.DEFAULT_VISIBLE.map { it.id }.filter { it in available }
        assertEquals(expectedBar, editor.toolbar)
        val expectedMenu = QuickActionLayout.defaultMenu(expectedBar).filter { it in available && it !in expectedBar }
        assertEquals(expectedMenu, editor.menu)
        assertEquals(available.filter { it !in expectedBar && it !in expectedMenu }, editor.unused)
    }

    @Test fun draggingSpacerFromUnusedSpawnsUniqueInstanceAndDroppingBackRemovesIt() {
        val editor = InlineQuickActionEditor()
        val available = listOf("emoji", "settings", "spacer", "spacer_flex", "spacer_panel")
        editor.start(
            QuickActionLayout(listOf("emoji"), listOf("settings")),
            visibleToolbar = listOf("emoji"),
            visibleMenu = listOf("settings"),
            visibleBottom = emptyList(),
            available = available,
        )
        assertEquals(listOf("spacer", "spacer_flex", "spacer_panel"), editor.unused)

        editor.toolbarArea = Rect(0f, 0f, 200f, 30f)
        editor.unusedArea = Rect(0f, 100f, 200f, 150f)
        editor.register("emoji", Rect(0f, 0f, 30f, 30f))
        editor.register("spacer", Rect(10f, 110f, 50f, 140f))

        // Dragging base spacer template from unused onto toolbar spawns spacer:1 while keeping template in unused.
        editor.begin(Offset(25f, 125f))
        assertEquals("spacer:1", editor.dragging)
        editor.drop(Offset(150f, 15f))
        assertEquals(listOf("emoji", "spacer:1"), editor.toolbar)
        assertEquals(listOf("spacer", "spacer_flex", "spacer_panel"), editor.unused)

        // Dragging the same base template again spawns spacer:2.
        editor.begin(Offset(25f, 125f))
        assertEquals("spacer:2", editor.dragging)
        editor.drop(Offset(150f, 15f))
        assertEquals(listOf("emoji", "spacer:1", "spacer:2"), editor.toolbar)
        assertEquals(listOf("spacer", "spacer_flex", "spacer_panel"), editor.unused)

        // Dragging spacer:1 back into unused removes that instance cleanly without duplicating template.
        editor.register("spacer:1", Rect(40f, 0f, 70f, 30f))
        editor.begin(Offset(55f, 15f))
        editor.drop(Offset(50f, 125f))
        assertEquals(listOf("emoji", "spacer:2"), editor.toolbar)
        assertEquals(listOf("spacer", "spacer_flex", "spacer_panel"), editor.unused)
    }
}
