package com.kingzcheung.xime.ui.keyboard

/** 固定键盘的下工具栏（快捷按钮）高度（dp）。 */
internal const val BOTTOM_BUTTON_ROW_DP = 44

/**
 * 键盘（连底部留白、导航条那一条）补足下工具栏高度后最多占屏幕高度的比例；超过就不出。
 * 手机默认高度、竖屏时有；键盘调得很高、分屏、横屏时不挤占应用。
 */
internal const val BOTTOM_BUTTON_ROW_MAX_SCREEN_FRACTION = 0.55f

/**
 * 下工具栏这一排实际加在卡片底部的高度（dp）；不显示时为 0（比如横屏、悬浮、键盘调得太高）。
 */
internal fun bottomButtonRowDp(
    hasButtons: Boolean,
    available: Boolean,
    screenWidthDp: Int,
    screenHeightDp: Int,
    keyboardTotalDp: Int,
    bottomPaddingDp: Int = 0,
): Int {
    if (!hasButtons || !available) return 0
    if (screenHeightDp <= screenWidthDp) return 0
    val rowHeight = maxOf(BOTTOM_BUTTON_ROW_DP, bottomPaddingDp)
    val withRow = keyboardTotalDp + (rowHeight - bottomPaddingDp)
    return if (withRow <= screenHeightDp * BOTTOM_BUTTON_ROW_MAX_SCREEN_FRACTION) rowHeight else 0
}
