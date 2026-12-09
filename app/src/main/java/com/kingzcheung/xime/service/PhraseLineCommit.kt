package com.kingzcheung.xime.service

import android.os.SystemClock
import android.text.InputType
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

/**
 * 判断剪贴板多行文本是否需要通过发送 `KEYCODE_ENTER` 逐行上屏：
 * Notion（`notion.id`）及 WebView 富文本编辑器常会丢弃 `commitText` 中的 `\n`，
 * 对明确带有发送动作的聊天框（如微信 `IME_ACTION_SEND`）则保持普通 `commitText` 避免误发消息。
 */
internal fun shouldCommitLinesWithEnter(editorInfo: EditorInfo?, text: String): Boolean {
    if ('\n' !in text && '\r' !in text) return false
    val pkg = editorInfo?.packageName.orEmpty().lowercase()
    val imeAction = (editorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
    val sendsOnEnter = imeAction == EditorInfo.IME_ACTION_SEND ||
        imeAction == EditorInfo.IME_ACTION_GO ||
        imeAction == EditorInfo.IME_ACTION_SEARCH
    if (sendsOnEnter) return false
    if ("notion" in pkg) return true
    val variation = (editorInfo?.inputType ?: 0) and InputType.TYPE_MASK_VARIATION
    return variation == InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT
}

/**
 * 对 Notion / WebView 等吞掉 `\n` 的富文本编辑器，在非批编辑模式下交替调用 `commitText` 与 `KEYCODE_ENTER` 还原换行。
 */
internal fun InputConnection.commitMultilineClipboardText(text: String): Boolean {
    val lines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    if (lines.first().isNotEmpty() && !commitText(lines.first(), 1)) return false
    val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
    for (line in lines.drop(1)) {
        val now = SystemClock.uptimeMillis()
        sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER, 0, 0, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags))
        if (line.isNotEmpty() && !commitText(line, 1)) return false
    }
    return true
}

/**
 * 多行短语逐行上屏：第一行照常替换输入框里的拼音编码，之后每行先上屏一个换行（和按回车键一样）再上屏这一行。
 * 整段一次 commitText 时，三星笔记这类富文本框会把编码留在前面、把第一行在结尾再补一遍、光标停在中间（11-05 用户截图）；
 * 一行一行上屏是这些输入框天天走的路。整段算一次编辑。
 */
internal fun InputConnection.commitPhraseLines(text: String): Boolean {
    val lines = text.split('\n')
    beginBatchEdit()
    try {
        // 第一行即使是空的也要上屏：它替换掉组合区里的编码。
        if (!commitText(lines.first(), 1)) return false
        for (line in lines.drop(1)) {
            if (!commitText("\n", 1)) return false
            if (line.isNotEmpty() && !commitText(line, 1)) return false
        }
        return true
    } finally {
        endBatchEdit()
    }
}
