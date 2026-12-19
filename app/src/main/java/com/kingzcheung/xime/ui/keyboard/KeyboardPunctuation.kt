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
 * 用于「全角包裹方块」开关开启时与半角符号作视觉区分。
 * 排除命令动作与普通汉字（如复制、粘贴、剪贴板等命令名称）。
 */
internal fun isFullWidthDisplayChar(text: String): Boolean {
    if (text.isEmpty() || text.codePointCount(0, text.length) != 1) return false
    if (com.kingzcheung.xime.settings.KeySymbolConfigCodec.isActionToken(text)) return false
    val cp = text.codePointAt(0)
    if (Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN) return false
    return isFullWidthPunctuationOrSymbol(cp)
}

internal fun shouldWrapFullWidthBox(rawToken: String?, shown: String): Boolean {
    if (com.kingzcheung.xime.settings.KeySymbolConfigCodec.isActionToken(rawToken)) return false
    if (com.kingzcheung.xime.settings.KeySymbolConfigCodec.isActionDisplayLabel(shown)) return false
    return isFullWidthDisplayChar(shown)
}

private fun isFullWidthPunctuationOrSymbol(cp: Int): Boolean =
    cp == 0x3000 ||
        cp in 0x3001..0x303F ||
        cp in 0xFE10..0xFE1F ||
        cp in 0xFE30..0xFE6F ||
        cp in 0xFF01..0xFF60 ||
        cp in 0xFFE0..0xFFE6 ||
        cp == '“'.code ||
        cp == '”'.code ||
        cp == '‘'.code ||
        cp == '’'.code ||
        cp == '—'.code ||
        cp == '…'.code ||
        cp == '·'.code

/** 判断 Unicode 码点在键帽角标排版中是否按全角（2 倍半角宽度）计宽。 */
internal fun isFullWidthCodePoint(cp: Int): Boolean =
    cp == 0x3000 ||
        cp in 0x1100..0x11FF ||
        cp in 0x3001..0x318F ||
        cp in 0x31A0..0x31FF ||
        cp in 0x3400..0x4DBF ||
        cp in 0x4E00..0x9FFF ||
        cp in 0xAC00..0xD7AF ||
        cp in 0xF900..0xFAFF ||
        cp in 0xFF01..0xFF60 ||
        cp in 0xFFE0..0xFFE6 ||
        cp in 0x20000..0x2FA1F ||
        cp >= 0x1F000 ||
        cp == '“'.code ||
        cp == '”'.code ||
        cp == '‘'.code ||
        cp == '’'.code ||
        cp == '—'.code ||
        cp == '…'.code ||
        cp == '·'.code

/** 当角标仅选中正上/正下（上下显示）时，允许显示至多 3 个全角字符（6 半角单位）；其余情况至多 1 个全角 / 2 个半角字符。 */
internal fun isVerticalOnlyBadgePositions(positions: Set<SymbolBadgePosition>): Boolean =
    positions.isNotEmpty() && positions.all {
        it == SymbolBadgePosition.TOP_CENTER || it == SymbolBadgePosition.BOTTOM_CENTER
    }

internal fun cornerBadgeMaxHalfWidthUnits(positions: Set<SymbolBadgePosition>): Int =
    if (isVerticalOnlyBadgePositions(positions)) 6 else 2

/** 当开启长度限制时，将角标文本截断为不超过 [maxHalfWidthUnits] 个半角宽度的字符。 */
internal fun formatCornerBadgeLabel(
    text: String,
    limitWidth: Boolean,
    maxHalfWidthUnits: Int = 2,
): String {
    if (!limitWidth || text.isEmpty()) return text
    val out = StringBuilder(text.length)
    var width = 0
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val charCount = Character.charCount(cp)
        val cpWidth = if (isFullWidthCodePoint(cp)) 2 else 1
        if (width + cpWidth > maxHalfWidthUnits) break
        out.appendCodePoint(cp)
        width += cpWidth
        i += charCount
    }
    return out.toString()
}
