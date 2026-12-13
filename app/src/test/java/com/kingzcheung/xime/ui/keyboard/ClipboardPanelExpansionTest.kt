package com.kingzcheung.xime.ui.keyboard

import androidx.compose.runtime.BroadcastFrameClock
import com.kingzcheung.xime.keyboard.KeyboardPage
import com.kingzcheung.xime.keyboard.MainType
import com.kingzcheung.xime.keyboard.OverlayRoute
import com.kingzcheung.xime.keyboard.PanelType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClipboardPanelExpansionTest {
    private val main = KeyboardPage.Main(MainType.FULL)
    private fun overlay(route: OverlayRoute) = KeyboardPage.Overlay(route, emptyList(), main)

    @Test fun clipboardTabsSplitWordsAndArrangeAcceptExpansion() {
        val routes = (0..2).map { OverlayRoute.Clipboard(it) } +
            listOf(
                OverlayRoute.SplitWords("文字"),
                OverlayRoute.ToolbarCustomize,
                OverlayRoute.Symbol,
                OverlayRoute.Emoji,
                OverlayRoute.Menu,
            )
        for (route in routes) {
            val page = overlay(route)
            assertTrue(clipboardPanelCanExpand(page, false, false))
            assertFalse(clipboardPanelCanExpand(page, true, false))
            assertFalse(clipboardPanelCanExpand(page, false, true))
        }
        for (page in listOf(main, KeyboardPage.Main(MainType.HANDWRITING),
            KeyboardPage.Panel(PanelType.NUMBER, MainType.FULL),
            overlay(OverlayRoute.Edit))) {
            assertFalse("$page", clipboardPanelCanExpand(page, false, false))
        }
    }

    @Test fun heightReservesBarsPaddingAndFloatingOffset() {
        assertEquals(ClipboardPanelBounds(280, 640), clipboardPanelBounds(280, 800, 0))
        assertEquals(ClipboardPanelBounds(280, 640), clipboardPanelBounds(280, 800, 80))
        assertEquals(ClipboardPanelBounds(280, 500), clipboardPanelBounds(280, 800, 300))
        assertEquals(ClipboardPanelBounds(270, 270), clipboardPanelBounds(280, 300, 30))
        for (screen in listOf(240, 360, 800, 1280)) for (normal in listOf(180, 280, 500)) {
            for (reserved in listOf(0, 24, 80, 160)) {
                val bounds = clipboardPanelBounds(normal, screen, reserved)
                assertTrue(bounds.collapsed in 1..bounds.expanded)
                assertTrue(bounds.expanded + reserved <= screen)
            }
        }
    }

    @Test fun tinyAndInvalidAvailableSpaceNeverCreatesReversedBounds() {
        assertEquals(ClipboardPanelBounds(1, 1), clipboardPanelBounds(0, 0, 10))
        assertEquals(ClipboardPanelBounds(100, 240), clipboardPanelBounds(100, 300, -20))
        assertFalse(ClipboardPanelBounds(270, 270).shouldExpand(270f))
    }

    @Test fun dragTracksDistanceBothWaysAndHasNoCoordinateFeedback() {
        val drag = ClipboardPanelDrag(ClipboardPanelBounds(200, 500), 200f, 700f)
        assertEquals(245f, drag.heightAt(655f), 0f)
        assertEquals(310f, drag.heightAt(590f), 0f)
        // Toolbar moving to a different local origin must not add another 110 dp.
        assertEquals(310f, drag.heightAt(590f), 0f)
        assertEquals(260f, drag.heightAt(640f), 0f)
        assertEquals(200f, drag.heightAt(700f), 0f)
    }

    @Test fun dragClampsWithoutLosingOriginAfterOverscroll() {
        val drag = ClipboardPanelDrag(ClipboardPanelBounds(200, 500), 350f, 700f)
        assertEquals(500f, drag.heightAt(0f), 0f)
        assertEquals(400f, drag.heightAt(650f), 0f)
        assertEquals(200f, drag.heightAt(1000f), 0f)
        assertEquals(300f, drag.heightAt(750f), 0f)
    }

    @Test fun shortEdgeDragSnapsBackAndArbitraryMidHeightStaysPut() = runTest {
        val changes = mutableListOf<Boolean>()
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500), backgroundScope, changes::add)
        panel.beginDrag(700f)
        panel.dragTo(685f) // +15dp within edgeSnapDp -> snaps back to collapsed
        assertEquals(215f, panel.height, 0f) // No early jump to expanded.
        panel.finishDrag()
        assertEquals(200, panel.contentHeight)
        val resumeHeight = panel.height
        panel.beginDrag(700f)
        panel.dragTo(540f) // +160dp from current height -> settles at intermediate resumeHeight + 160dp
        panel.finishDrag()
        val expectedMid = (resumeHeight + 160f).toInt()
        assertEquals(expectedMid, panel.contentHeight)
        assertEquals(expectedMid.toFloat(), panel.height, 0f)
        panel.animateTo(true)
        assertEquals(expectedMid, panel.contentHeight)
        assertEquals(listOf(false, true), changes)
        panel.dispose()
    }

    @Test fun settleHeightSupportsArbitraryMidpointsAndQuickFlicks() {
        val bounds = ClipboardPanelBounds(200, 500)
        assertEquals(200f, bounds.settleHeight(215f), 0f)
        assertEquals(350f, bounds.settleHeight(350f), 0f)
        assertEquals(420f, bounds.settleHeight(420f), 0f)
        assertEquals(500f, bounds.settleHeight(485f), 0f)
        assertEquals(500f, bounds.settleHeight(215f, velocityY = -600f), 0f)
        assertEquals(200f, bounds.settleHeight(420f, velocityY = 600f), 0f)
        assertEquals(200f, bounds.settleHeight(205f, velocityY = Float.NaN), 0f)
    }

    @Test fun cancelledQuickFlickDoesNotApplyItsVelocity() = runTest {
        val changes = mutableListOf<Boolean>()
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500), backgroundScope, changes::add)
        panel.beginDrag(700f)
        panel.dragTo(680f)
        panel.finishDrag(cancelled = true, velocityY = -2000f)
        assertEquals(listOf(false), changes)
        panel.dispose()
    }

    @Test fun cancelRestoresThePreviousTargetInsteadOfCommittingADrag() = runTest {
        val changes = mutableListOf<Boolean>()
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500), backgroundScope, changes::add)
        panel.beginDrag(700f)
        panel.dragTo(400f)
        panel.finishDrag(cancelled = true)
        assertEquals(listOf(false), changes)
        panel.animateTo(true)
        panel.beginDrag(700f)
        panel.dragTo(900f)
        panel.finishDrag(cancelled = true)
        assertEquals(listOf(false, true), changes)
        panel.dispose()
    }

    @Test fun expansionAnimationInterpolatesAndCanBeInterruptedByTheFinger() = runTest {
        val clock = BroadcastFrameClock()
        val scope = CoroutineScope(backgroundScope.coroutineContext + clock)
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500), scope) {}
        panel.animateTo(true)
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        clock.sendFrame(100_000_000L)
        runCurrent()
        val middle = panel.height
        assertTrue("Animation must pass through intermediate heights: $middle", middle > 200f && middle < 500f)
        panel.beginDrag(700f)
        panel.dragTo(720f)
        assertEquals(middle - 20f, panel.height, .001f)
        clock.sendFrame(300_000_000L)
        runCurrent()
        assertEquals(middle - 20f, panel.height, .001f)
        panel.dispose()
    }

    @Test fun completedAnimationAndDisposalLeaveNoFurtherDragCallbacks() = runTest {
        val clock = BroadcastFrameClock()
        var changes = 0
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500),
            CoroutineScope(backgroundScope.coroutineContext + clock)) { changes++ }
        panel.animateTo(true)
        runCurrent(); clock.sendFrame(0L); runCurrent()
        clock.sendFrame(300_000_000L); runCurrent()
        assertEquals(500f, panel.height, .001f)
        panel.beginDrag(600f)
        panel.dispose()
        panel.finishDrag()
        assertEquals(0, changes)
    }
    @Test fun motionCoversDragAndSnapAndOldCancellationCannotUnfreezeANewGesture() = runTest {
        val clock = BroadcastFrameClock()
        val panel = ClipboardPanelExpansion(ClipboardPanelBounds(200, 500),
            CoroutineScope(backgroundScope.coroutineContext + clock)) {}
        assertFalse(panel.isInMotion)
        panel.beginDrag(700f)
        panel.dragTo(600f)
        assertTrue(panel.isInMotion)
        assertEquals("fixed-card sizes stay at the old endpoint while dragging", 200, panel.contentHeight)
        panel.finishDrag(velocityY = -600f)
        assertTrue("release must not unfreeze the texture before settling", panel.isInMotion)
        assertEquals(500, panel.contentHeight)
        runCurrent(); clock.sendFrame(0L); runCurrent()
        clock.sendFrame(100_000_000L); runCurrent()
        panel.beginDrag(700f)
        panel.dragTo(720f)
        runCurrent() // let the cancelled old animation execute its finally block
        assertTrue(panel.isInMotion)
        panel.finishDrag(cancelled = true)
        assertEquals(500, panel.contentHeight)
        runCurrent(); clock.sendFrame(400_000_000L); runCurrent()
        clock.sendFrame(700_000_000L); runCurrent()
        assertFalse(panel.isInMotion)
        assertEquals(500f, panel.height, .001f)
        panel.beginDrag(700f)
        panel.dispose()
        runCurrent()
        assertFalse("closing/changing page cannot leave a frozen backdrop", panel.isInMotion)
    }

    @Test fun setHeightDpClampsAndNotifiesSettledHeight() = runTest {
        val expandedStates = mutableListOf<Boolean>()
        val settledHeights = mutableListOf<Int>()
        val panel = ClipboardPanelExpansion(
            bounds = ClipboardPanelBounds(200, 500),
            scope = backgroundScope,
            onExpandedChange = expandedStates::add,
        ).apply {
            onSettledHeightChange = settledHeights::add
        }
        panel.setHeightDp(360)
        assertEquals(360, panel.contentHeight)
        assertEquals(listOf(360), settledHeights)
        assertEquals(listOf(true), expandedStates)

        panel.setHeightDp(900)
        assertEquals(500, panel.contentHeight)
        assertEquals(listOf(360, 500), settledHeights)

        panel.setHeightDp(100)
        assertEquals(200, panel.contentHeight)
        assertEquals(listOf(360, 500, 200), settledHeights)
        assertEquals(listOf(true, true, false), expandedStates)
        panel.dispose()
    }

}
