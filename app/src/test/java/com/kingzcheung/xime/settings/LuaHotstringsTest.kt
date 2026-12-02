package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LuaHotstringsTest {
    private val fixedDate = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, 28, 23, 30, 53)
        set(Calendar.MILLISECOND, 0)
    }.time

    @Test fun defaultScriptExpandsNowAndChineseNow() {
        val byCode = LuaHotstrings.evaluateScript(
            LuaHotstrings.DEFAULT_SCRIPT,
            code = "now",
            nowProvider = { fixedDate },
        )
        assertNull(byCode.error)
        assertEquals(listOf("2026.11.28 周六 23:30:53"), byCode.candidates.map { it.text })

        val byCandidate = LuaHotstrings.evaluateScript(
            LuaHotstrings.DEFAULT_SCRIPT,
            code = "xianzai",
            primaryCandidate = "现在",
            nowProvider = { fixedDate },
        )
        assertNull(byCandidate.error)
        assertEquals(listOf("2026.11.28 周六 23:30:53"), byCandidate.candidates.map { it.text })
    }

    @Test fun defaultScriptExpandsTimeEmailSigmaAndRandWithDigitSwitch() {
        val sj = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "sj", nowProvider = { fixedDate })
        assertEquals(listOf("23:30:53", "23：30：53"), sj.candidates.map { it.text })

        val shijian = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "shijian", nowProvider = { fixedDate })
        assertEquals(listOf("23:30:53", "23：30：53"), shijian.candidates.map { it.text })

        val email = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "@", before = "user@")
        assertEquals(listOf("gmail.com", "qq.com"), email.candidates.map { it.text })

        val sigma = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "sigma")
        assertEquals(listOf("σ", "Σ"), sigma.candidates.map { it.text })

        val randOn = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "rand4", digitInput = true)
        assertEquals(1, randOn.candidates.size)
        assertTrue(randOn.candidates.first().text.matches(Regex("^\\d{4}$")))

        val randOff = LuaHotstrings.evaluateScript(LuaHotstrings.DEFAULT_SCRIPT, code = "rand4", digitInput = false)
        assertTrue("关闭数字输入开关后 rand4 不触发", randOff.candidates.isEmpty())
    }

    @Test fun sandboxBlocksDangerousGlobals() {
        val evil = LuaHotstrings.evaluateScript(
            script = "function expand(ctx) return { tostring(io), tostring(os), tostring(luajava), tostring(debug) } end",
            code = "test",
        )
        assertNull(evil.error)
        assertEquals(listOf("nil", "nil", "nil", "nil"), evil.candidates.map { it.text })

        val loop = LuaHotstrings.evaluateScript(
            script = "function expand(ctx) while true do end end",
            code = "test",
        )
        assertTrue("死循环脚本应被指令上限安全拦截", loop.candidates.isEmpty() && loop.error != null)
    }

    @Test fun builtInSnippetsInsertAndEvaluateCleanly() {
        var script = LuaHotstrings.DEFAULT_SCRIPT
        LuaHotstrings.SNIPPETS.forEach { snippet ->
            val (next, added) = LuaHotstrings.insertSnippet(script, snippet)
            assertTrue("snippet ${snippet.id} should be added", added)
            script = next
            val (again, addedAgain) = LuaHotstrings.insertSnippet(script, snippet)
            assertTrue("snippet ${snippet.id} should not duplicate", !addedAgain && again == script)
        }

        val iso = LuaHotstrings.evaluateScript(script, code = "iso", nowProvider = { fixedDate })
        assertNull(iso.error)
        assertEquals(listOf("2026-11-28T23:30:53", "2026-11-28"), iso.candidates.map { it.text })

        val uuid = LuaHotstrings.evaluateScript(script, code = "uuid")
        assertNull(uuid.error)
        assertEquals(2, uuid.candidates.size)
        assertEquals(36, uuid.candidates[0].text.length)
        assertEquals(8, uuid.candidates[1].text.length)

        val upper = LuaHotstrings.evaluateScript(script, code = "upper", clipboardProvider = { "hello world" })
        assertNull(upper.error)
        assertEquals(listOf("HELLO WORLD"), upper.candidates.map { it.text })

        val join = LuaHotstrings.evaluateScript(script, code = "join", clipboardProvider = { "line1\n  line2\r\nline3" })
        assertNull(join.error)
        assertEquals(listOf("line1 line2 line3"), join.candidates.map { it.text })

        val md = LuaHotstrings.evaluateScript(script, code = "mdlink", clipboardProvider = { "https://example.com" })
        assertNull(md.error)
        assertEquals(listOf("[标题](https://example.com)"), md.candidates.map { it.text })
    }
}
