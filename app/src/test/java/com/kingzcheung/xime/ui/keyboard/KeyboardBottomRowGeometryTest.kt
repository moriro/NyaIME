package com.kingzcheung.xime.ui.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardBottomRowGeometryTest {
    @Test fun portraitFixedKeyboardShowsBottomRowWithinFractionLimit() {
        assertEquals(
            BOTTOM_BUTTON_ROW_DP,
            bottomButtonRowDp(
                hasButtons = true,
                available = true,
                screenWidthDp = 412,
                screenHeightDp = 915,
                keyboardTotalDp = 320,
                bottomPaddingDp = 0,
            ),
        )
    }

    @Test fun bottomRowHidesWhenEmptyUnavailableLandscapeOrTooTall() {
        assertEquals(0, bottomButtonRowDp(false, true, 412, 915, 320, 0))
        assertEquals(0, bottomButtonRowDp(true, false, 412, 915, 320, 0))
        assertEquals(0, bottomButtonRowDp(true, true, 915, 412, 220, 0))
        assertEquals(0, bottomButtonRowDp(true, true, 412, 915, 490, 0))
    }

    @Test fun bottomRowReusesExistingBottomPaddingInsteadOfDoubleCounting() {
        assertEquals(
            60,
            bottomButtonRowDp(
                hasButtons = true,
                available = true,
                screenWidthDp = 412,
                screenHeightDp = 915,
                keyboardTotalDp = 320,
                bottomPaddingDp = 60,
            ),
        )
    }
}
