package com.kingzcheung.xime.ui.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.kingzcheung.xime.service.keyboardLiteralWidth

internal data class KeyboardPunctuation(val full: Boolean, val japanese: Boolean, val numberPanel: Boolean = false,
    val chinese: Boolean = false)
internal val LocalKeyboardPunctuation = staticCompositionLocalOf<KeyboardPunctuation?> { null }

/** Render literal key labels through the exact same policy used by commitLiteralText. */
@Composable
internal fun punctuationKeyLabel(raw: String): String {
    val policy = LocalKeyboardPunctuation.current ?: return raw
    return keyboardLiteralWidth(raw, policy.full, policy.japanese, policy.numberPanel, chineseKeyboard = policy.chinese)
}

/**
 * 判断字符是否为全角标点/全角符号（含全角空格 \u3000、全角 ASCII \uFF01..\uFF60、CJK 标点 \u3001..\u303F 等），
 * 用于「角标轮盘与气泡的全角字符显示包裹方块」开关开启时与半角符号作视觉区分。
 */
internal fun isFullWidthDisplayChar(text: String): Boolean {
    if (text.length != 1) return false
    val c = text[0]
    return c == '\u3000' ||
        c in '\u3001'..'\u303F' ||
        c in '\uFF01'..'\uFF60' ||
        c in '\uFFE0'..'\uFFE6' ||
        c in "“”‘’—…·"
}
