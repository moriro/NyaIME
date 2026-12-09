package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.keyboard.EmojiSymbolClassicIcon
import com.kingzcheung.xime.keyboard.EmojiSymbolDiagonalIcon
import com.kingzcheung.xime.keyboard.EmojiSymbolEnlargedIcon
import com.kingzcheung.xime.keyboard.EmojiSymbolIconPreset
import com.kingzcheung.xime.keyboard.emojiSymbolIconForPreset
import com.kingzcheung.xime.settings.SettingsPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class CornerBadgeAndIconPrefsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun multiBadgePositionsPersistAndFallbackFromLegacySingleKey() {
        val raw = SymbolBadgePosition.encodeSet(
            setOf(SymbolBadgePosition.TOP_LEFT, SymbolBadgePosition.BOTTOM_RIGHT, SymbolBadgePosition.CENTER_RIGHT),
        )
        assertEquals(
            setOf(SymbolBadgePosition.TOP_LEFT, SymbolBadgePosition.CENTER_RIGHT, SymbolBadgePosition.BOTTOM_RIGHT),
            SymbolBadgePosition.parseSet(raw),
        )
        assertEquals(
            setOf(SymbolBadgePosition.TOP_RIGHT),
            SymbolBadgePosition.parseSet(null, SymbolBadgePosition.TOP_RIGHT.name),
        )

        val multi = KeyboardInputPreferences(
            symbolBadgePositions = setOf(SymbolBadgePosition.TOP_RIGHT, SymbolBadgePosition.BOTTOM_LEFT),
        )
        multi.save(context)
        val read = KeyboardInputPreferences.read(context)
        assertEquals(setOf(SymbolBadgePosition.TOP_RIGHT, SymbolBadgePosition.BOTTOM_LEFT), read.symbolBadgePositions)
    }

    @Test fun wheelAndBubbleOpacitiesSplitAndMigrateFromLegacyKey() {
        SettingsPreferences.getPrefsPublic(context).edit()
            .remove("wheel_opacity")
            .remove("bubble_opacity")
            .putFloat("wheel_bubble_opacity", 0.65f)
            .commit()
        val migrated = KeyboardInputPreferences.read(context)
        assertEquals(0.65f, migrated.wheelOpacity, 0.001f)
        assertEquals(0.65f, migrated.bubbleOpacity, 0.001f)

        migrated.copy(wheelOpacity = 0.4f, bubbleOpacity = 0.85f).save(context)
        val splitRead = KeyboardInputPreferences.read(context)
        assertEquals(0.4f, splitRead.wheelOpacity, 0.001f)
        assertEquals(0.85f, splitRead.bubbleOpacity, 0.001f)
    }

    @Test fun emojiSymbolIconPresetsResolveAndRoundTrip() {
        assertEquals(EmojiSymbolIconPreset.DIAGONAL_SLANT, EmojiSymbolIconPreset.fromId(null))
        assertEquals(EmojiSymbolIconPreset.ENLARGED, EmojiSymbolIconPreset.fromId("261207220916"))
        assertEquals(EmojiSymbolIconPreset.CLASSIC, EmojiSymbolIconPreset.fromId("261207223713"))
        assertSame(EmojiSymbolDiagonalIcon, emojiSymbolIconForPreset(null))
        assertSame(EmojiSymbolEnlargedIcon, emojiSymbolIconForPreset("261207220916"))
        assertSame(EmojiSymbolClassicIcon, emojiSymbolIconForPreset("261207223713"))

        KeyboardInputPreferences(emojiSymbolIconPreset = "261207220916").save(context)
        assertEquals("261207220916", KeyboardInputPreferences.read(context).emojiSymbolIconPreset)
    }

    @Test fun shiftSlideTargetsOneShotCtrlAndAltAutoClearAfterSingleUse() {
        val sent = mutableListOf<Char>()
        val targets = ShiftSlideTargets()

        targets.latchCtrl { sent += it }
        assertTrue(targets.ctrlLatched)
        assertTrue(targets.ctrlFaces)
        targets.finish()
        assertTrue("ctrl latch survives release until used", targets.ctrlLatched)
        assertTrue(targets.ctrlTap("c"))
        assertEquals(listOf('c'), sent)
        assertFalse("ctrl latch auto-clears after one shortcut", targets.ctrlLatched)
        assertFalse(targets.ctrlFaces)

        targets.latchAlt { sent += it }
        assertTrue(targets.altLatched)
        assertTrue(targets.altFaces)
        assertFalse("latchAlt clears ctrlLatched", targets.ctrlLatched)
        targets.finish()
        assertTrue("alt latch survives release until used", targets.altLatched)
        assertTrue(targets.ctrlTap("v"))
        assertEquals(listOf('c', 'v'), sent)
        assertFalse("alt latch auto-clears after one shortcut", targets.altLatched)
        assertFalse(targets.altFaces)
    }

    @Test fun cornerBadgeWidthLimitCapsToOneFullWidthOrTwoHalfWidthChars() {
        assertEquals("你好", formatCornerBadgeLabel("你好", limitWidth = false))
        assertEquals("abc", formatCornerBadgeLabel("abc", limitWidth = false))

        assertEquals("你", formatCornerBadgeLabel("你好", limitWidth = true))
        assertEquals("《", formatCornerBadgeLabel("《》", limitWidth = true))
        assertEquals("ab", formatCornerBadgeLabel("abc", limitWidth = true))
        assertEquals("ab", formatCornerBadgeLabel("ab", limitWidth = true))
        assertEquals("a", formatCornerBadgeLabel("a你", limitWidth = true))
        assertEquals("你", formatCornerBadgeLabel("你a", limitWidth = true))
        assertEquals("1", formatCornerBadgeLabel("1", limitWidth = true))

        KeyboardInputPreferences(cornerBadgeLimitWidth = true).save(context)
        assertTrue(KeyboardInputPreferences.read(context).cornerBadgeLimitWidth)
        KeyboardInputPreferences(cornerBadgeLimitWidth = false).save(context)
        assertFalse(KeyboardInputPreferences.read(context).cornerBadgeLimitWidth)
    }
}
