package com.kingzcheung.xime.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * 纯设置 YAML 导入导出（用于首页顶栏「配置文件」：只读写设置偏好，不包含词库、按键扩展、剪贴板历史或本机状态）。
 */
object SettingsYamlConfig {
    private const val PREFS_SETTINGS = "kime_settings"
    private val EXTRA_PREFS = listOf("caption_mode", "handwriting", "model_download_source")
    private val PARTIAL_PREFS = BackupManager.PARTIAL_PREFS

    internal val PANEL_SCHEME_EXACT = setOf(
        "current_schema",
        "current_schema_dual",
        "enabled_schemas",
        "enabled_languages",
        "active_input_strategy_id_v1",
        "previous_input_strategy_id_v1",
        "input_strategies_explicit_v1",
        "input_strategies_yaml_v1",
        "active_number_panel_id",
        "custom_number_panels_v1",
        "custom_keyboard_layouts",
        "active_custom_layout_id",
        "pinyin_schemes",
    )

    internal val PANEL_SCHEME_PREFIXES = listOf(
        "input_strategies_",
        "active_input_strategy",
        "schema_",
        "enabled_schema",
        "double_pinyin_",
        "number_panel_",
        "custom_number_panel",
        "panel_",
        "strategy_",
        "rime_schema_",
    )

    internal val KEY_EXTENSION_EXACT = setOf(
        "symbol_tab_order_v1",
        "symbol_hidden_tabs_v1",
        "custom_symbol_tabs_v1",
    )

    internal val KEY_EXTENSION_PREFIXES = listOf(
        "key_symbol",
        "qwerty_symbol",
        "char_key_symbols",
        "side_symbol",
        "t9_key_symbols",
        "stroke_side_symbols",
        "custom_symbol",
        "symbol_tab_",
        "symbol_hidden_",
        "letter_swipe_",
        "t9_swipe_",
    )

    private val EXCLUDED_EXACT = BackupManager.DEVICE_STATE_KEYS +
        PANEL_SCHEME_EXACT +
        KEY_EXTENSION_EXACT

    private val EXCLUDED_PREFIXES = listOf(
        "device_",
        "llm_api_",
        "cell_",
        "dict_",
        "user_dict",
        "ngram_",
        "learned_",
        "learning_",
        "custom_phrase",
        "user_phrase",
        "backup_",
    ) + PANEL_SCHEME_PREFIXES + KEY_EXTENSION_PREFIXES

    internal fun isPanelSchemeKey(key: String): Boolean =
        key in PANEL_SCHEME_EXACT || PANEL_SCHEME_PREFIXES.any { key.startsWith(it) }

    internal fun isKeyExtensionKey(key: String): Boolean =
        key in KEY_EXTENSION_EXACT || KEY_EXTENSION_PREFIXES.any { key.startsWith(it) }

    internal fun isPureSettingKey(key: String): Boolean {
        if (key in EXCLUDED_EXACT) return false
        return EXCLUDED_PREFIXES.none { prefix -> key.startsWith(prefix) }
    }

    fun exportYaml(context: Context): String {
        val sections = LinkedHashMap<String, Map<String, Any?>>()
        val mainPrefs = context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE).all
            .filterKeys(::isPureSettingKey)
            .toSortedMap()
        sections[PREFS_SETTINGS] = mainPrefs
        for (name in EXTRA_PREFS) {
            val map = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
                .filterKeys(::isPureSettingKey)
                .toSortedMap()
            if (map.isNotEmpty()) sections[name] = map
        }
        for ((name, allowedKeys) in PARTIAL_PREFS) {
            val map = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
                .filterKeys { it in allowedKeys }
                .toSortedMap()
            if (map.isNotEmpty()) sections[name] = map
        }
        return encodeYaml(sections)
    }

    internal fun encodeYaml(sections: Map<String, Map<String, Any?>>): String = buildString {
        appendLine("# NyaIME 纯设置配置文件（不含词库、按键扩展与本机状态）")
        sections.forEach { (storeName, entries) ->
            append(storeName).appendLine(":")
            if (entries.isEmpty()) {
                appendLine("  {}")
            } else {
                entries.toSortedMap().forEach { (k, v) ->
                    append("  ").append(formatKey(k)).append(": ")
                    when (v) {
                        is Boolean -> appendLine(v.toString())
                        is Int, is Long -> appendLine(v.toString())
                        is Float -> appendLine(formatFloat(v))
                        is Double -> appendLine(v.toString())
                        is String -> appendLine(quoteYamlString(v))
                        is Set<*> -> {
                            appendLine()
                            v.mapNotNull { it?.toString() }.sorted().forEach { item ->
                                append("    - ").appendLine(quoteYamlString(item))
                            }
                            if (v.isEmpty()) appendLine("    []")
                        }
                        else -> appendLine(quoteYamlString(v?.toString().orEmpty()))
                    }
                }
            }
        }
    }

    fun exportYamlWithHeader(context: Context): String {
        val body = exportYaml(context)
        return AnnotatedYamlHeader.format(
            ConfigMetadata(
                name = "NyaimeSettings",
                version = "1.0.261213",
                localizedNames = mapOf(
                    "en" to "NyaIME Settings",
                    "zh" to "NyaIME 设置",
                    "zh_tw" to "NyaIME 設定",
                ),
            ),
            body,
        )
    }

    fun syncUserSettingsSnapshot(context: Context, rootDir: java.io.File = context.filesDir) {
        runCatching {
            NyaimeConfigDirs.writeUserFile(
                rootDir = rootDir,
                category = ConfigCategory.NYAIME_CONFIG,
                fileName = "settings.yaml",
                content = exportYamlWithHeader(context),
            )
        }
    }

    /** 将 YAML 应用到当前设置，保留不在纯设置范围内的本机状态/词库/按键扩展键不变。 */
    fun importYaml(context: Context, yamlText: String): Int {
        val parsed = decodeYaml(yamlText)
        var appliedCount = 0
        for ((storeName, entries) in parsed) {
            val isMain = storeName == PREFS_SETTINGS
            val isExtra = storeName in EXTRA_PREFS
            val partialAllowed = PARTIAL_PREFS[storeName]
            if (!isMain && !isExtra && partialAllowed == null) continue

            val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val existingAll = prefs.all
            val editor = prefs.edit()
            if (isMain || isExtra) {
                existingAll.keys.filter(::isPureSettingKey).forEach { editor.remove(it) }
            } else if (partialAllowed != null) {
                partialAllowed.forEach { editor.remove(it) }
            }
            for ((key, rawVal) in entries) {
                if (partialAllowed != null && key !in partialAllowed) continue
                if (!isPureSettingKey(key)) continue
                applyTypedValue(editor, key, rawVal, existingAll[key])
                appliedCount++
            }
            editor.commit()
        }
        return appliedCount
    }

    internal fun decodeYaml(yamlText: String): Map<String, Map<String, Any>> {
        val result = LinkedHashMap<String, LinkedHashMap<String, Any>>()
        var currentSection: LinkedHashMap<String, Any>? = null
        var currentListKey: String? = null
        var currentList: MutableList<String>? = null

        fun flushList() {
            val sec = currentSection
            val key = currentListKey
            val list = currentList
            if (sec != null && key != null && list != null) {
                sec[key] = list.toSet()
            }
            currentListKey = null
            currentList = null
        }

        val lines = yamlText.lines()
        for ((idx, rawLine) in lines.withIndex()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//") || trimmed.startsWith("@") || trimmed == "---") continue
            val indent = rawLine.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 0 else it }
            if (indent == 0) {
                flushList()
                val colon = trimmed.indexOf(':')
                if (colon <= 0) throw IllegalArgumentException("第 ${idx + 1} 行格式无效：$trimmed")
                val sectionName = trimmed.substring(0, colon).trim()
                val rest = trimmed.substring(colon + 1).trim()
                val map = result.getOrPut(sectionName) { LinkedHashMap() }
                currentSection = map
                if (rest.isNotEmpty() && rest != "{}") {
                    throw IllegalArgumentException("第 ${idx + 1} 行节值无效：$trimmed")
                }
            } else if (trimmed.startsWith("- ")) {
                val list = currentList ?: throw IllegalArgumentException("第 ${idx + 1} 行列表项缺少键：$trimmed")
                list += unquoteYamlString(trimmed.removePrefix("- ").trim())
            } else if (currentList != null && trimmed == "[]") {
                flushList()
            } else {
                flushList()
                val sec = currentSection ?: throw IllegalArgumentException("第 ${idx + 1} 行缺少顶层节：$trimmed")
                val colon = trimmed.indexOf(':')
                if (colon <= 0) throw IllegalArgumentException("第 ${idx + 1} 行键值对无效：$trimmed")
                val key = unquoteYamlString(trimmed.substring(0, colon).trim())
                val rawValue = trimmed.substring(colon + 1).trim()
                if (rawValue.isEmpty()) {
                    currentListKey = key
                    currentList = ArrayList()
                } else if (rawValue == "[]") {
                    sec[key] = emptySet<String>()
                } else {
                    sec[key] = parseScalar(rawValue)
                }
            }
        }
        flushList()
        return result
    }

    private fun applyTypedValue(editor: SharedPreferences.Editor, key: String, value: Any, existing: Any?) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is String -> editor.putString(key, value)
            is Set<*> -> editor.putStringSet(key, value.mapNotNull { it?.toString() }.toSet())
            is Double -> editor.putFloat(key, value.toFloat())
            is Float -> editor.putFloat(key, value)
            is Long -> when (existing) {
                is Float -> editor.putFloat(key, value.toFloat())
                is Int -> editor.putInt(key, value.toInt())
                else -> if (value in Int.MIN_VALUE..Int.MAX_VALUE) editor.putInt(key, value.toInt()) else editor.putLong(key, value)
            }
            is Int -> when (existing) {
                is Float -> editor.putFloat(key, value.toFloat())
                is Long -> editor.putLong(key, value.toLong())
                else -> editor.putInt(key, value)
            }
        }
    }

    private fun parseScalar(raw: String): Any {
        if ((raw.startsWith("\"") && raw.endsWith("\"")) || (raw.startsWith("'") && raw.endsWith("'"))) {
            return unquoteYamlString(raw)
        }
        return when (raw.lowercase()) {
            "true" -> true
            "false" -> false
            else -> {
                if ('.' in raw || 'e' in raw || 'E' in raw) {
                    raw.toDoubleOrNull() ?: unquoteYamlString(raw)
                } else {
                    raw.toLongOrNull() ?: unquoteYamlString(raw)
                }
            }
        }
    }

    private fun formatFloat(v: Float): String {
        val s = v.toString()
        return if ('.' in s || 'e' in s || 'E' in s) s else "$s.0"
    }

    private fun formatKey(k: String): String =
        if (k.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }) k else quoteYamlString(k)

    private fun quoteYamlString(s: String): String = buildString {
        append('"')
        for (ch in s) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun unquoteYamlString(raw: String): String {
        if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
            val inner = raw.substring(1, raw.length - 1)
            val out = StringBuilder(inner.length)
            var i = 0
            while (i < inner.length) {
                val ch = inner[i]
                if (ch == '\\' && i + 1 < inner.length) {
                    when (val nxt = inner[++i]) {
                        '\\' -> out.append('\\')
                        '"' -> out.append('"')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        else -> out.append('\\').append(nxt)
                    }
                } else {
                    out.append(ch)
                }
                i++
            }
            return out.toString()
        }
        if (raw.length >= 2 && raw.startsWith("'") && raw.endsWith("'")) {
            return raw.substring(1, raw.length - 1).replace("''", "'")
        }
        return raw
    }
}
