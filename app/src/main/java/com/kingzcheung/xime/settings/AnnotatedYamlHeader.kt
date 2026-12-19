package com.kingzcheung.xime.settings

import java.util.Locale

/**
 * Metadata parsed from leading `@key="value"` annotations on NyaIME config files.
 *
 * Example:
 * ```yaml
 * @name="26Key"
 * @version="1.0.261213"
 * @name_lang_en="26 Key"
 * @name_lang_zh="26键"
 * @name_lang_zh_tw="26鍵"
 * ```
 */
data class ConfigMetadata(
    val name: String = "",
    val version: String = "",
    val localizedNames: Map<String, String> = emptyMap(),
    val extra: Map<String, String> = emptyMap(),
) {
    fun resolveDisplayName(locale: Locale = Locale.getDefault(), fallback: String = name): String {
        val lang = locale.language.lowercase(Locale.ROOT)
        val country = locale.country.lowercase(Locale.ROOT)
        val script = locale.script.lowercase(Locale.ROOT)
        val candidates = buildList {
            if (lang.isNotBlank() && country.isNotBlank()) add("${lang}_${country}")
            if (lang == "zh" && script == "hant") add("zh_tw")
            if (lang == "zh" && script == "hans") add("zh_cn")
            if (lang.isNotBlank()) add(lang)
            add("zh")
            add("en")
        }
        for (key in candidates) {
            localizedNames[key]?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return name.ifBlank { fallback }
    }
}

data class AnnotatedConfigDocument(
    val metadata: ConfigMetadata,
    val body: String,
)

object AnnotatedYamlHeader {
    private val headerLineRegex = Regex("""^@([A-Za-z0-9_.-]+)\s*=\s*(.*)$""")
    private const val NAME_LANG_PREFIX = "name_lang_"

    fun parse(raw: String): AnnotatedConfigDocument {
        val lines = raw.replace("\r\n", "\n").split('\n')
        var name = ""
        var version = ""
        val localized = LinkedHashMap<String, String>()
        val extra = LinkedHashMap<String, String>()

        var bodyStartIndex = 0
        var inHeader = true
        while (inHeader && bodyStartIndex < lines.size) {
            val trimmed = lines[bodyStartIndex].trim()
            when {
                trimmed.isEmpty() -> bodyStartIndex++
                trimmed.startsWith("//") || trimmed.startsWith("#") -> {
                    // Only treat leading comments before non-header body as header preamble if we haven't seen body yet
                    val nextNonBlank = (bodyStartIndex + 1 until lines.size)
                        .firstOrNull { lines[it].trim().isNotEmpty() }
                    if (name.isEmpty() && version.isEmpty() && localized.isEmpty() && extra.isEmpty() &&
                        (nextNonBlank == null || !lines[nextNonBlank].trim().startsWith("@"))
                    ) {
                        inHeader = false
                    } else {
                        bodyStartIndex++
                    }
                }
                trimmed == "---" -> {
                    bodyStartIndex++
                    inHeader = false
                }
                trimmed.startsWith("@") -> {
                    val match = headerLineRegex.matchEntire(trimmed)
                    if (match != null) {
                        val key = match.groupValues[1].trim()
                        val value = unquoteValue(match.groupValues[2].trim())
                        when {
                            key == "name" -> name = value
                            key == "version" -> version = value
                            key.startsWith(NAME_LANG_PREFIX) -> {
                                val langTag = normalizeLangTag(key.removePrefix(NAME_LANG_PREFIX))
                                if (langTag.isNotEmpty() && value.isNotEmpty()) {
                                    localized[langTag] = value
                                }
                            }
                            else -> extra[key] = value
                        }
                        bodyStartIndex++
                    } else {
                        inHeader = false
                    }
                }
                else -> inHeader = false
            }
        }

        val body = lines.drop(bodyStartIndex)
            .dropWhile { it.isBlank() }
            .joinToString("\n")
        return AnnotatedConfigDocument(
            metadata = ConfigMetadata(
                name = name,
                version = version,
                localizedNames = localized,
                extra = extra,
            ),
            body = body,
        )
    }

    fun format(metadata: ConfigMetadata, body: String): String = buildString {
        var wroteHeader = false
        if (metadata.name.isNotBlank()) {
            append("@name=").appendLine(quoteValue(metadata.name))
            wroteHeader = true
        }
        if (metadata.version.isNotBlank()) {
            append("@version=").appendLine(quoteValue(metadata.version))
            wroteHeader = true
        }
        metadata.localizedNames.toSortedMap().forEach { (lang, value) ->
            if (value.isNotBlank()) {
                append("@").append(NAME_LANG_PREFIX).append(normalizeLangTag(lang))
                    .append('=').appendLine(quoteValue(value))
                wroteHeader = true
            }
        }
        metadata.extra.toSortedMap().forEach { (key, value) ->
            if (key.isNotBlank()) {
                append("@").append(key.trim()).append('=').appendLine(quoteValue(value))
                wroteHeader = true
            }
        }
        val cleanBody = body.replace("\r\n", "\n").trimStart('\n')
        if (wroteHeader && cleanBody.isNotEmpty()) {
            appendLine()
        }
        append(cleanBody)
        if (cleanBody.isNotEmpty() && !cleanBody.endsWith('\n')) {
            appendLine()
        }
    }

    internal fun normalizeLangTag(tag: String): String =
        tag.trim().replace('-', '_').lowercase(Locale.ROOT)

    internal fun quoteValue(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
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

    internal fun unquoteValue(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
            val inner = trimmed.substring(1, trimmed.length - 1)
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
        if (trimmed.length >= 2 && trimmed.startsWith('\'') && trimmed.endsWith('\'')) {
            return trimmed.substring(1, trimmed.length - 1).replace("''", "'")
        }
        return trimmed
    }
}
