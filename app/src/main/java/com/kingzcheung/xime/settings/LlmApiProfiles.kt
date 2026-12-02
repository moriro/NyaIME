package com.kingzcheung.xime.settings

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * LLM API 多组配置方案：允许保存、切换、更新与删除多组接口配置（如 DeepSeek、Gemini、本地 Ollama 等）。
 * 仅存在本机 SharedPreferences，不随公开备份导出（与 apiKey 保持一致）。
 */
data class LlmApiProfile(
    val id: String,
    val name: String,
    val provider: String,
    val apiUrl: String,
    val apiKey: String,
    val model: String,
    val customHeaders: String = "",
)

object LlmApiProfiles {
    const val KEY_PROFILES = "llm_api_profiles_json"
    const val KEY_ACTIVE_ID = "llm_api_active_profile_id"

    fun parseJson(raw: String?): List<LlmApiProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<LlmApiProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                list += LlmApiProfile(
                    id = id,
                    name = name,
                    provider = obj.optString("provider", "自定义兼容接口"),
                    apiUrl = obj.optString("apiUrl", ""),
                    apiKey = obj.optString("apiKey", ""),
                    model = obj.optString("model", ""),
                    customHeaders = obj.optString("customHeaders", ""),
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun toJson(profiles: List<LlmApiProfile>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("provider", p.provider)
                put("apiUrl", p.apiUrl)
                put("apiKey", p.apiKey)
                put("model", p.model)
                put("customHeaders", p.customHeaders)
            })
        }
        return arr.toString()
    }

    fun loadAll(context: Context): List<LlmApiProfile> =
        parseJson(SettingsPreferences.getPrefsPublic(context).getString(KEY_PROFILES, null))

    fun getActiveId(context: Context): String? =
        SettingsPreferences.getPrefsPublic(context).getString(KEY_ACTIVE_ID, null)?.takeIf { it.isNotBlank() }

    fun setActiveId(context: Context, id: String?) {
        val edit = SettingsPreferences.getPrefsPublic(context).edit()
        if (id.isNullOrBlank()) edit.remove(KEY_ACTIVE_ID) else edit.putString(KEY_ACTIVE_ID, id)
        edit.apply()
    }

    fun saveAll(context: Context, profiles: List<LlmApiProfile>) {
        SettingsPreferences.getPrefsPublic(context).edit()
            .putString(KEY_PROFILES, toJson(profiles))
            .apply()
    }

    /** 按名称新增或覆盖同名方案，并返回更新后的列表与目标方案。 */
    fun upsert(
        existing: List<LlmApiProfile>,
        name: String,
        provider: String,
        apiUrl: String,
        apiKey: String,
        model: String,
        customHeaders: String,
    ): Pair<List<LlmApiProfile>, LlmApiProfile> {
        val trimmedName = name.trim().ifEmpty { provider.ifBlank { "未命名方案" } }
        val sameIdx = existing.indexOfFirst { it.name.equals(trimmedName, ignoreCase = true) }
        val id = if (sameIdx >= 0) existing[sameIdx].id else UUID.randomUUID().toString().take(8)
        val profile = LlmApiProfile(
            id = id,
            name = trimmedName,
            provider = provider,
            apiUrl = apiUrl.trim(),
            apiKey = apiKey.trim(),
            model = model.trim(),
            customHeaders = customHeaders,
        )
        val next = existing.toMutableList()
        if (sameIdx >= 0) next[sameIdx] = profile else next += profile
        return next to profile
    }

    fun delete(existing: List<LlmApiProfile>, id: String): List<LlmApiProfile> =
        existing.filterNot { it.id == id }

    /** 将选中的方案写入当前激活的 LLM API 配置。 */
    fun applyToSettings(context: Context, profile: LlmApiProfile) {
        SettingsPreferences.setLlmApiProvider(context, profile.provider)
        SettingsPreferences.setLlmApiUrl(context, profile.apiUrl)
        SettingsPreferences.setLlmApiKey(context, profile.apiKey)
        SettingsPreferences.setLlmModel(context, profile.model)
        SettingsPreferences.setLlmApiHeaders(context, profile.customHeaders)
        setActiveId(context, profile.id)
    }
}
