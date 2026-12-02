package com.kingzcheung.xime.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LlmApiProfilesTest {
    @Test
    fun upsertAndJsonRoundTripPreserveProfiles() {
        val (list1, p1) = LlmApiProfiles.upsert(
            existing = emptyList(),
            name = "DeepSeek",
            provider = "DeepSeek",
            apiUrl = "https://api.deepseek.com/v1",
            apiKey = "sk-test-1",
            model = "deepseek-chat",
            customHeaders = "",
        )
        val (list2, p2) = LlmApiProfiles.upsert(
            existing = list1,
            name = "本地 Ollama",
            provider = "自定义兼容接口",
            apiUrl = "http://127.0.0.1:11434/v1",
            apiKey = "",
            model = "qwen2.5:7b",
            customHeaders = "X-Test: 1",
        )
        assertEquals(2, list2.size)

        // 同名覆盖保留 id
        val (list3, p1Updated) = LlmApiProfiles.upsert(
            existing = list2,
            name = "deepseek",
            provider = "DeepSeek",
            apiUrl = "https://api.deepseek.com/v1",
            apiKey = "sk-test-2",
            model = "deepseek-reasoner",
            customHeaders = "",
        )
        assertEquals(2, list3.size)
        assertEquals(p1.id, p1Updated.id)
        assertEquals("deepseek-reasoner", list3.first().model)

        val json = LlmApiProfiles.toJson(list3)
        val parsed = LlmApiProfiles.parseJson(json)
        assertEquals(list3, parsed)

        val afterDelete = LlmApiProfiles.delete(parsed, p2.id)
        assertEquals(1, afterDelete.size)
        assertEquals(p1.id, afterDelete.single().id)
    }

    @Test
    fun parseInvalidJsonReturnsEmptyList() {
        assertTrue(LlmApiProfiles.parseJson(null).isEmpty())
        assertTrue(LlmApiProfiles.parseJson("not json").isEmpty())
    }
}
