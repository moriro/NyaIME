package com.kingzcheung.xime.settings

import android.content.Context
import java.io.File
import java.util.Locale

/**
 * Language-independent main keyboard panel definition (`#fg-ime-261213.175617`).
 *
 * Panels are loaded from `default_config/panels/` and overridden/extended by
 * `user_config/panels/` (plus existing [CustomKeyboardLayouts]).
 */
data class PanelDefinition(
    val id: String,
    val metadata: ConfigMetadata,
    val kind: LayoutKind,
    val rows: List<List<String>> = emptyList(),
    val widths: Map<String, Float> = emptyMap(),
    val hasSemicolon: Boolean = false,
    val keycapStyle: String = "default",
    val builtIn: Boolean = true,
    val sourceFile: String? = null,
) {
    fun displayName(locale: Locale = Locale.getDefault()): String =
        metadata.resolveDisplayName(locale, fallback = id)

    fun toInputLayout(): InputLayout = when (id) {
        PanelLibrary.ID_26KEY -> InputLayout.QWERTY
        PanelLibrary.ID_14KEY -> InputLayout.MERGED14
        PanelLibrary.ID_9KEY -> InputLayout.T9
        PanelLibrary.ID_12KEY_KANA -> InputLayout.KANA
        PanelLibrary.ID_26KEY_CANGJIE -> InputLayout("qwerty_cangjie", displayName(), LayoutKind.ALPHABETIC)
        PanelLibrary.ID_STROKE -> InputLayout.STROKE
        PanelLibrary.ID_ZHUYIN -> InputLayout.ZHUYIN
        else -> InputLayout(id, displayName(), kind)
    }

    fun toCustomKeyboardLayoutOrNull(): CustomKeyboardLayout? {
        if (rows.isEmpty()) return null
        if (kind != LayoutKind.ALPHABETIC && kind != LayoutKind.MERGED) return null
        return CustomKeyboardLayout(
            id = id,
            name = displayName(),
            rows = rows,
            redMoved = id != PanelLibrary.ID_TYPEWISE && keycapStyle != "honeycomb",
            widths = widths,
        )
    }
}

object PanelLibrary {
    const val ID_26KEY = "26key"
    const val ID_26KEY_SEMICOLON = "26key_semicolon"
    const val ID_14KEY = "14key"
    const val ID_9KEY = "9key"
    const val ID_GBOARD_CLEARFLOW = "gboard_clearflow"
    const val ID_26KEY_CANGJIE = "26key_cangjie"
    const val ID_12KEY_KANA = "12key_kana"
    const val ID_QWJRTK = "pinyin_qwjrtk"
    const val ID_CYLETIX10 = "pinyin_cyletix10"
    const val ID_COLEMAK = "pinyin_colemak"
    const val ID_TYPEWISE = "pinyin_typewise"
    const val ID_STROKE = "stroke"
    const val ID_ZHUYIN = "zhuyin"

    private val defaultQwertyRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m"),
    )

    private val defaultQwertySemicolonRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", ";"),
        listOf("z", "x", "c", "v", "b", "n", "m"),
    )

    private val default14KeyRows: List<List<String>> = listOf(
        listOf("qw", "er", "ty", "ui", "op"),
        listOf("as", "df", "gh", "jk", "l"),
        listOf("zx", "cv", "bn", "m"),
    )

    /** Built-in fallback list matching `assets/default_config/panels/`. */
    val builtinFallbackPanels: List<PanelDefinition> = listOf(
        PanelDefinition(
            id = ID_26KEY,
            metadata = ConfigMetadata(
                name = "26Key",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "26 Key", "zh" to "26键", "zh_tw" to "26鍵"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = defaultQwertyRows,
            hasSemicolon = false,
            keycapStyle = "default",
        ),
        PanelDefinition(
            id = ID_26KEY_SEMICOLON,
            metadata = ConfigMetadata(
                name = "26KeySemicolon",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "26 Key + Semicolon", "zh" to "26键带分号", "zh_tw" to "26鍵帶分號"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = defaultQwertySemicolonRows,
            hasSemicolon = true,
            keycapStyle = "default",
        ),
        PanelDefinition(
            id = ID_14KEY,
            metadata = ConfigMetadata(
                name = "14Key",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "14 Key", "zh" to "14键", "zh_tw" to "14鍵"),
            ),
            kind = LayoutKind.MERGED,
            rows = default14KeyRows,
        ),
        PanelDefinition(
            id = ID_9KEY,
            metadata = ConfigMetadata(
                name = "9Key",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "9 Key", "zh" to "9键", "zh_tw" to "9鍵"),
            ),
            kind = LayoutKind.T9,
            rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            ),
        ),
        PanelDefinition(
            id = ID_GBOARD_CLEARFLOW,
            metadata = ConfigMetadata(
                name = "GboardClearFlow",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Gboard ClearFlow", "zh" to "Gboard ClearFlow", "zh_tw" to "Gboard ClearFlow"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = defaultQwertyRows,
            keycapStyle = "clearflow",
        ),
        PanelDefinition(
            id = ID_26KEY_CANGJIE,
            metadata = ConfigMetadata(
                name = "26KeyCangjie",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "26 Key Cangjie", "zh" to "26键仓颉", "zh_tw" to "26鍵倉頡"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = defaultQwertyRows,
            keycapStyle = "cangjie",
        ),
        PanelDefinition(
            id = ID_12KEY_KANA,
            metadata = ConfigMetadata(
                name = "12KeyKana",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "12 Key Kana", "zh" to "12键假名", "zh_tw" to "12鍵假名"),
            ),
            kind = LayoutKind.KANA_KEYPAD,
            rows = listOf(
                listOf("あ", "か", "さ"),
                listOf("た", "な", "は"),
                listOf("ま", "や", "ら"),
                listOf("わ"),
            ),
            keycapStyle = "kana_flick",
        ),
        PanelDefinition(
            id = ID_QWJRTK,
            metadata = ConfigMetadata(
                name = "QWJRTK",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "QWJRTK", "zh" to "QWJRTK（双拇指）", "zh_tw" to "QWJRTK（雙拇指）"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = QwjrtkLayout.preset.rows,
        ),
        PanelDefinition(
            id = ID_CYLETIX10,
            metadata = ConfigMetadata(
                name = "Cyletix10",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Cyletix10", "zh" to "Cyletix10", "zh_tw" to "Cyletix10"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = Cyletix10Layout.rows,
            hasSemicolon = true,
        ),
        PanelDefinition(
            id = ID_COLEMAK,
            metadata = ConfigMetadata(
                name = "Colemak",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Colemak", "zh" to "Colemak", "zh_tw" to "Colemak"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = ColemakLayout.rows,
            hasSemicolon = true,
        ),
        PanelDefinition(
            id = ID_TYPEWISE,
            metadata = ConfigMetadata(
                name = "Typewise",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Typewise", "zh" to "Typewise 蜂窝", "zh_tw" to "Typewise 蜂巢"),
            ),
            kind = LayoutKind.ALPHABETIC,
            rows = TypewiseLayout.rows,
            keycapStyle = "honeycomb",
        ),
        PanelDefinition(
            id = ID_ZHUYIN,
            metadata = ConfigMetadata(
                name = "Zhuyin",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Zhuyin (Daqian)", "zh" to "大千注音", "zh_tw" to "大千注音"),
            ),
            kind = LayoutKind.ZHUYIN,
            rows = listOf(
                listOf("ㄅ", "ㄉ", "ˇ", "ˋ", "ㄓ", "ˊ", "˙", "ㄚ", "ㄞ", "ㄢ", "ㄦ"),
                listOf("ㄆ", "ㄊ", "ㄍ", "ㄐ", "ㄔ", "ㄗ", "ㄧ", "ㄛ", "ㄟ", "ㄣ"),
                listOf("ㄇ", "ㄋ", "ㄎ", "ㄑ", "ㄕ", "ㄘ", "ㄨ", "ㄜ", "ㄠ", "ㄤ"),
                listOf("ㄈ", "ㄌ", "ㄏ", "ㄒ", "ㄖ", "ㄙ", "ㄩ", "ㄝ", "ㄡ", "ㄥ"),
            ),
            keycapStyle = "zhuyin",
        ),
        PanelDefinition(
            id = ID_STROKE,
            metadata = ConfigMetadata(
                name = "Stroke",
                version = "1.0.261213",
                localizedNames = mapOf("en" to "Stroke", "zh" to "笔画面板", "zh_tw" to "筆畫面板"),
            ),
            kind = LayoutKind.STROKE_KEYPAD,
            rows = listOf(
                listOf("一", "丨", "丿"),
                listOf("丶", "乛", "＊"),
            ),
            keycapStyle = "stroke",
        ),
    )

    private val preferredBuiltinOrder = builtinFallbackPanels.mapIndexed { idx, p -> p.id to idx }.toMap()

    fun all(context: Context? = null, rootDir: File? = context?.filesDir): List<PanelDefinition> {
        val byId = LinkedHashMap<String, PanelDefinition>()
        builtinFallbackPanels.forEach { byId[it.id] = it }

        if (rootDir != null) {
            val entries = NyaimeConfigDirs.listMergedEntries(
                context = context,
                rootDir = rootDir,
                category = ConfigCategory.PANELS,
                extensions = setOf(".yaml", ".yml"),
            )
            for (entry in entries) {
                val decoded = decodeYaml(entry.content, builtIn = !entry.isUserOverride, sourceFile = entry.fileName)
                if (decoded != null) {
                    byId[decoded.id] = decoded
                }
            }
        }

        // Include saved CustomKeyboardLayouts if not already overridden via user_config/panels/*.yaml
        val customLayouts = if (context != null) CustomKeyboardLayouts.load(context) else emptyList()
        for (custom in customLayouts) {
            if (custom.id !in byId) {
                val kind = if (custom.mergedGroups.isNotEmpty()) LayoutKind.MERGED else LayoutKind.ALPHABETIC
                byId[custom.id] = PanelDefinition(
                    id = custom.id,
                    metadata = ConfigMetadata(
                        name = custom.name,
                        version = "1.0.261213",
                        localizedNames = mapOf("zh" to custom.name, "en" to custom.name),
                    ),
                    kind = kind,
                    rows = custom.rows,
                    widths = custom.widths,
                    hasSemicolon = custom.rows.flatten().any { it == ";" },
                    keycapStyle = if (custom.honeycomb) "honeycomb" else "custom",
                    builtIn = false,
                )
            }
        }

        return byId.values.sortedWith(
            compareBy<PanelDefinition> { preferredBuiltinOrder[it.id] ?: Int.MAX_VALUE }
                .thenBy { !it.builtIn }
                .thenBy { it.id.lowercase(Locale.ROOT) }
        )
    }

    fun find(id: String?, context: Context? = null, rootDir: File? = context?.filesDir): PanelDefinition? {
        if (id.isNullOrBlank()) return null
        return all(context, rootDir).firstOrNull { it.id == id }
    }

    fun saveUserPanel(
        context: Context? = null,
        panel: PanelDefinition,
        rootDir: File = context?.filesDir ?: error("rootDir required"),
    ): File {
        val clean = panel.copy(
            id = panel.id.trim().ifBlank { "custom_panel_${System.currentTimeMillis()}" },
            builtIn = false,
        )
        return NyaimeConfigDirs.writeUserFile(
            rootDir = rootDir,
            category = ConfigCategory.PANELS,
            fileName = "${clean.id}.yaml",
            content = encodeYaml(clean),
        )
    }

    fun deleteUserPanel(
        context: Context? = null,
        id: String,
        rootDir: File = context?.filesDir ?: error("rootDir required"),
    ): Boolean = NyaimeConfigDirs.deleteUserFile(
        rootDir = rootDir,
        category = ConfigCategory.PANELS,
        fileName = "$id.yaml",
    )

    fun inferPanelIdForSchema(schemaId: String): String = when {
        schemaId in setOf("double_pinyin_mspy", "double_pinyin_sogou", "double_pinyin_ziguang", "double_pinyin_pyjj") ->
            ID_26KEY_SEMICOLON
        schemaId == "t9_pinyin" || schemaId == "t9" || DoublePinyinSchemes.isT9(schemaId) -> ID_9KEY
        schemaId == "japanese_kana" -> ID_12KEY_KANA
        schemaId == "pinyin_14jian" || DoublePinyinSchemes.isK14(schemaId) -> ID_14KEY
        schemaId == "cyime_cangjie" || schemaId == "cyime_quick" || schemaId == "cangjie5" -> ID_26KEY_CANGJIE
        schemaId == "cyime_zhuyin" -> ID_ZHUYIN
        schemaId == "stroke" || schemaId == "stroke_phrase" -> ID_STROKE
        schemaId in BuiltinLetterLayouts.ids -> schemaId
        else -> ID_26KEY
    }

    fun encodeYaml(panel: PanelDefinition): String {
        val meta = if (panel.metadata.name.isBlank()) {
            panel.metadata.copy(name = panel.id)
        } else {
            panel.metadata
        }
        val body = buildString {
            append("id: ").appendLine(AnnotatedYamlHeader.quoteValue(panel.id))
            append("kind: ").appendLine(panel.kind.name)
            append("semicolon: ").appendLine(panel.hasSemicolon.toString())
            append("keycap_style: ").appendLine(AnnotatedYamlHeader.quoteValue(panel.keycapStyle))
            if (panel.rows.isNotEmpty()) {
                appendLine("rows:")
                panel.rows.forEach { row ->
                    val items = row.joinToString(", ") { AnnotatedYamlHeader.quoteValue(it) }
                    append("  - [").append(items).appendLine("]")
                }
            }
            if (panel.widths.isNotEmpty()) {
                appendLine("widths:")
                panel.widths.toSortedMap().forEach { (k, v) ->
                    append("  ").append(AnnotatedYamlHeader.quoteValue(k)).append(": ").appendLine(v.toString())
                }
            }
        }
        return AnnotatedYamlHeader.format(meta, body)
    }

    fun decodeYaml(
        raw: String,
        builtIn: Boolean = false,
        sourceFile: String? = null,
    ): PanelDefinition? {
        val doc = AnnotatedYamlHeader.parse(raw)
        var id = ""
        var kind = LayoutKind.ALPHABETIC
        var hasSemicolon = false
        var keycapStyle = "default"
        val rows = ArrayList<List<String>>()
        val widths = LinkedHashMap<String, Float>()
        var section = ""

        for (rawLine in doc.body.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val indent = rawLine.indexOfFirst { !it.isWhitespace() }.let { if (it < 0) 0 else it }
            if (indent == 0) {
                section = ""
                val colon = trimmed.indexOf(':')
                if (colon <= 0) continue
                val key = trimmed.substring(0, colon).trim()
                val value = trimmed.substring(colon + 1).trim()
                when (key) {
                    "id" -> id = AnnotatedYamlHeader.unquoteValue(value)
                    "kind" -> kind = runCatching { LayoutKind.valueOf(AnnotatedYamlHeader.unquoteValue(value).uppercase(Locale.ROOT)) }
                        .getOrDefault(LayoutKind.ALPHABETIC)
                    "semicolon" -> hasSemicolon = AnnotatedYamlHeader.unquoteValue(value).equals("true", ignoreCase = true)
                    "keycap_style" -> keycapStyle = AnnotatedYamlHeader.unquoteValue(value).ifBlank { "default" }
                    "rows" -> section = "rows"
                    "widths" -> section = "widths"
                }
            } else if (section == "rows" && trimmed.startsWith("-")) {
                val itemRaw = trimmed.removePrefix("-").trim()
                val parsedRow = parseInlineRow(itemRaw)
                if (parsedRow.isNotEmpty()) rows += parsedRow
            } else if (section == "widths") {
                val colon = trimmed.indexOf(':')
                if (colon > 0) {
                    val key = AnnotatedYamlHeader.unquoteValue(trimmed.substring(0, colon).trim())
                    val width = AnnotatedYamlHeader.unquoteValue(trimmed.substring(colon + 1).trim()).toFloatOrNull()
                    if (key.isNotEmpty() && width != null && width.isFinite()) {
                        widths[key] = width
                    }
                }
            }
        }

        if (id.isBlank()) {
            id = doc.metadata.name.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_]+"), "_")
        }
        if (id.isBlank()) return null
        val effectiveMeta = if (doc.metadata.name.isBlank()) doc.metadata.copy(name = id) else doc.metadata
        val inferredSemicolon = hasSemicolon || rows.flatten().any { it == ";" }
        return PanelDefinition(
            id = id,
            metadata = effectiveMeta,
            kind = kind,
            rows = rows,
            widths = widths,
            hasSemicolon = inferredSemicolon,
            keycapStyle = keycapStyle,
            builtIn = builtIn,
            sourceFile = sourceFile,
        )
    }

    internal fun parseInlineRow(raw: String): List<String> {
        val inner = if (raw.startsWith("[") && raw.endsWith("]")) {
            raw.substring(1, raw.length - 1)
        } else {
            raw
        }
        val items = ArrayList<String>()
        val token = StringBuilder()
        var quoteChar: Char? = null
        var escaped = false
        for (ch in inner) {
            when {
                escaped -> {
                    token.append(ch)
                    escaped = false
                }
                ch == '\\' && quoteChar != null -> escaped = true
                quoteChar != null -> {
                    if (ch == quoteChar) {
                        quoteChar = null
                    } else {
                        token.append(ch)
                    }
                }
                ch == '"' || ch == '\'' -> quoteChar = ch
                ch == ',' -> {
                    val v = token.toString().trim()
                    if (v.isNotEmpty()) items += v
                    token.clear()
                }
                else -> token.append(ch)
            }
        }
        val tail = token.toString().trim()
        if (tail.isNotEmpty()) items += tail
        return items
    }
}
