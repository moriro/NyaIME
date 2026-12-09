package com.kingzcheung.xime.service

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class ClipboardMultilineCommitTest {

    @Test
    fun notionAndWebEditTextWithoutSendActionCommitLinesWithEnter() {
        val notionInfo = EditorInfo().apply {
            packageName = "notion.id"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_ACTION_NONE
        }
        assertTrue(shouldCommitLinesWithEnter(notionInfo, "第一行\n第二行"))
        assertFalse(shouldCommitLinesWithEnter(notionInfo, "只有一行"))

        val webEditor = EditorInfo().apply {
            packageName = "com.example.browser"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT
            imeOptions = EditorInfo.IME_ACTION_DONE
        }
        assertTrue(shouldCommitLinesWithEnter(webEditor, "a\r\nb"))

        val chatSendEditor = EditorInfo().apply {
            packageName = "com.tencent.mm"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT
            imeOptions = EditorInfo.IME_ACTION_SEND
        }
        assertFalse(shouldCommitLinesWithEnter(chatSendEditor, "line1\nline2"))
    }

    @Test
    fun commitMultilineClipboardTextInterleavesCommitTextAndKeycodeEnter() {
        val events = mutableListOf<String>()
        val ic = mock<InputConnection>().also { m ->
            whenever(m.commitText(any(), any())).thenAnswer { inv ->
                events += "commit:${inv.getArgument<CharSequence>(0)}"
                true
            }
            whenever(m.sendKeyEvent(any())).thenAnswer {
                events += "key_event"
                true
            }
        }

        assertTrue(ic.commitMultilineClipboardText("第一行\r\n\n第三行"))
        assertEquals(
            listOf(
                "commit:第一行",
                "key_event",
                "key_event",
                "key_event",
                "key_event",
                "commit:第三行",
            ),
            events,
        )
    }
}
