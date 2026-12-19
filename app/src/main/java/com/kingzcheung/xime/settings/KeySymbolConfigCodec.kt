package com.kingzcheung.xime.settings

import java.text.BreakIterator
import java.util.Locale

/**
 * 按键滑动与长按符号配置编解码。
 *
 * 规则：
 * - 强制使用未转义的 `;` 分隔各个槽位（不再自动按单字拆分），如 `a;b;c`、`23456789`（整体一项）、`;a;;b`（第 1/3 项为空）。
 * - 兼容读取历史 `\cyNone` 与 `\imeNone` 视为空占位 `""`，格式化时不再写入 `\imeNone`。
 * - 转义支持：`\\` `\;` `\s` `\ `(空格) `\w`(全角空格) `\t` `\n` `\r` `\uXXXX` `\u{X...}`。
 * - 前两项对应原先的上滑 / 下滑符号（或四向拂动的左/上/右/下），其余项用于长按弹出选择或米字八向。
 */
internal object KeySymbolConfigCodec {
    const val MAX_ITEMS = 30
    const val NONE_TOKEN = "\\imeNone"
    private const val LEGACY_NONE_TOKEN = "\\cyNone"
    private const val NONE_SENTINEL = "\u0000"

    /**
     * 通过 `\ime...` 转义触发的特殊编辑/面板动作（兼容读取历史 `\cy...`）。
     * token 形如 `\imeCopy`，内部直接保留该规范串以便区分普通文字与动作，格式化时原样写出。
     */
    data class ActionEscape(
        val token: String,
        val actionId: String,
        val label: String,
        val aliases: List<String> = emptyList(),
    )

    val actionEscapes: List<ActionEscape> = listOf(
        ActionEscape(NONE_TOKEN, "none", "空", listOf(LEGACY_NONE_TOKEN)),
        ActionEscape("\\imeClear", "clear_composition", "清空", listOf("\\cyClear")),
        ActionEscape("\\imeClearAll", "clear_all", "清全框", listOf("\\cyClearAll")),
        ActionEscape("\\imeUndoClear", "undo_clear", "撤清空", listOf("\\cyUndoClear")),
        ActionEscape("\\imeCopy", "copy", "复制", listOf("\\cyCopy")),
        ActionEscape("\\imePaste", "paste", "粘贴", listOf("\\cyPaste")),
        ActionEscape("\\imePastePlain", "paste_plain", "纯文本", listOf("\\cyPastePlain")),
        ActionEscape("\\imeCut", "cut", "剪切", listOf("\\cyCut")),
        ActionEscape("\\imeUndo", "undo", "撤销", listOf("\\cyUndo")),
        ActionEscape("\\imeRedo", "redo", "重做", listOf("\\cyRedo")),
        ActionEscape("\\imeSelectAll", "select_all", "全选", listOf("\\cySelectAll")),
        ActionEscape("\\imeClipboard", "clipboard", "剪贴板", listOf("\\cyClipboard")),
        ActionEscape("\\imeHome", "home", "段首", listOf("\\cyHome")),
        ActionEscape("\\imeEnd", "end", "段尾", listOf("\\cyEnd")),
        ActionEscape("\\imeLineStart", "line_start", "行首", listOf("\\cyLineStart")),
        ActionEscape("\\imeLineEnd", "line_end", "行尾", listOf("\\cyLineEnd")),
        ActionEscape("\\imeSend", "send", "发送", listOf("\\cySend")),
        ActionEscape("\\imeNewline", "newline", "换行", listOf("\\cyNewline")),
        ActionEscape("\\imeSplit", "syllable_split", "分词", listOf("\\cySplit")),
        ActionEscape("\\imeDelete", "delete", "退格", listOf("\\cyDelete")),
        ActionEscape("\\imeForwardDelete", "forward_delete", "向后删", listOf("\\cyForwardDelete")),
        ActionEscape("\\imeVoice", "voice", "语音", listOf("\\cyVoice")),
        ActionEscape("\\imeCursorLeft", "cursor_left", "左移", listOf("\\cyCursorLeft")),
        ActionEscape("\\imeCursorRight", "cursor_right", "右移", listOf("\\cyCursorRight")),
        ActionEscape("\\imeCursorUp", "cursor_up", "上移", listOf("\\cyCursorUp")),
        ActionEscape("\\imeCursorDown", "cursor_down", "下移", listOf("\\cyCursorDown")),
        ActionEscape("\\imeSelectLeft", "select_arrow_left", "左选", listOf("\\cySelectLeft")),
        ActionEscape("\\imeSelectRight", "select_arrow_right", "右选", listOf("\\cySelectRight")),
        ActionEscape("\\imeSelectLineStart", "select_line_start", "选行首", listOf("\\cySelectLineStart")),
        ActionEscape("\\imeSelectLineEnd", "select_line_end", "选行尾", listOf("\\cySelectLineEnd")),
        ActionEscape("\\imeTab", "tab", "制表", listOf("\\cyTab")),
        ActionEscape("\\imeEsc", "esc", "Esc", listOf("\\cyEsc")),
        ActionEscape("\\imeShift", "shift", "大小写", listOf("\\cyShift")),
        ActionEscape("\\imeSwitchLang", "switch_language", "切语言", listOf("\\cySwitchLang")),
        ActionEscape("\\imeSwitchIme", "switch_ime", "切输入", listOf("\\cySwitchIme")),
        ActionEscape("\\imeHideKeyboard", "hide_keyboard", "收键盘", listOf("\\cyHideKeyboard")),
        ActionEscape("\\imeMenu", "menu", "工具栏", listOf("\\cyMenu")),
        ActionEscape("\\imeEditPanel", "edit_panel", "编辑栏", listOf("\\cyEditPanel")),
        ActionEscape("\\imeSymbol", "symbol", "符号页", listOf("\\cySymbol")),
        ActionEscape("\\imeNumber", "number", "数字页", listOf("\\cyNumber")),
        ActionEscape("\\imeEnter", "enter", "回车", listOf("\\cyEnter")),
        ActionEscape("\\imeSpace", "space", "空格", listOf("\\cySpace")),
    )

    /** 弹窗「操作 ▽」展示的实用操作列表（不包含 `\imeNone` 空占位）。 */
    val visibleActionEscapes: List<ActionEscape> by lazy {
        actionEscapes.filterNot { isNoneToken(it.token) }
    }

    private val actionByLowerToken: Map<String, ActionEscape> = buildMap {
        for (entry in actionEscapes) {
            put(entry.token.lowercase(Locale.ROOT), entry)
            for (alias in entry.aliases) {
                put(alias.lowercase(Locale.ROOT), entry)
            }
        }
    }

    fun isNoneToken(token: String?): Boolean =
        token != null && (token.equals(NONE_TOKEN, ignoreCase = true) || token.equals(LEGACY_NONE_TOKEN, ignoreCase = true))

    /** 若 [token] 是特殊动作转义（如 `\cyCopy`），返回对应的动作 id，否则返回 null（`\cyNone` 返回 null）。 */
    fun actionIdOf(token: String?): String? {
        if (token.isNullOrEmpty() || isNoneToken(token)) return null
        return actionByLowerToken[token.lowercase(Locale.ROOT)]?.actionId
    }

    private val actionDisplayLabels: Set<String> by lazy {
        actionEscapes.map { it.label }.toSet()
    }

    fun isActionToken(token: String?): Boolean = actionIdOf(token) != null

    fun isActionDisplayLabel(label: String?): Boolean =
        !label.isNullOrEmpty() && label in actionDisplayLabels

    /** 解析单个按键的配置值，强制按未转义的 `;` 分隔（允许空串占位，表示该方向不设符号）。 */
    fun parseValue(raw: String): List<String> {
        if (raw.isEmpty()) return emptyList()
        return parseDelimited(raw).take(MAX_ITEMS)
    }

    /** 解析前两项和长按列表的拆分结果。 */
    data class KeySlots(
        val up: String,
        val down: String,
        val extras: List<String>,
    ) {
        val all: List<String>
            get() = buildList {
                if (up.isNotEmpty()) add(up)
                if (down.isNotEmpty() && down != up) add(down)
                extras.forEach { if (it.isNotEmpty() && it !in this) add(it) }
            }
    }

    fun toSlots(raw: String): KeySlots {
        val items = parseValue(raw)
        val up = items.getOrNull(0).orEmpty()
        val down = items.getOrNull(1).orEmpty()
        val extras = items.drop(2).dropLastWhile { it.isEmpty() }
        return KeySlots(up, down, extras)
    }

    fun fromSlots(up: String, down: String, extras: List<String>): List<String> {
        val cleanExtras = extras.dropLastWhile { it.isEmpty() }
        val result = mutableListOf<String>()
        if (cleanExtras.isNotEmpty()) {
            result += up
            result += down
            result += cleanExtras
        } else if (down.isNotEmpty()) {
            result += up
            result += down
        } else if (up.isNotEmpty()) {
            result += up
        }
        return result
    }

    /** 解析四向拂动（与日语假名同序：左、上、右、下）与长按气泡列表的拆分结果。 */
    data class KeySlots4(
        val left: String,
        val up: String,
        val right: String,
        val down: String,
        val extras: List<String>,
    ) {
        val all: List<String>
            get() = buildList {
                listOf(left, up, right, down).forEach { if (it.isNotEmpty() && it !in this) add(it) }
                extras.forEach { if (it.isNotEmpty() && it !in this) add(it) }
            }
    }

    fun toSlots4(raw: String): KeySlots4 {
        val items = parseValue(raw)
        val left = items.getOrNull(0).orEmpty()
        val up = items.getOrNull(1).orEmpty()
        val right = items.getOrNull(2).orEmpty()
        val down = items.getOrNull(3).orEmpty()
        val extras = items.drop(4).dropLastWhile { it.isEmpty() }
        return KeySlots4(left = left, up = up, right = right, down = down, extras = extras)
    }

    fun fromSlots4(left: String, up: String, right: String, down: String, extras: List<String>): List<String> {
        val cleanExtras = extras.dropLastWhile { it.isEmpty() }
        val result = mutableListOf(left, up, right, down)
        result += cleanExtras
        while (result.isNotEmpty() && result.last().isEmpty()) result.removeAt(result.lastIndex)
        return result
    }

    /** 格式化配置值：强制使用 `;` 分隔，空槽位保持为空（不填充 `\cyNone`）。 */
    fun formatValue4(items: List<String>): String = formatValue(items)

    /** 格式化符号列表：强制使用 `;` 分隔，空槽位保持为空串。 */
    fun formatValue(items: List<String>): String {
        val trimmed = items.dropLastWhile { it.isEmpty() }
        if (trimmed.isEmpty()) return ""
        return trimmed.joinToString(";") { if (it.isEmpty()) "" else escapeToken(it) }
    }

    /** 在键帽、长按气泡或预览芯片中显示的友好文案（空白/控制字符与特殊动作可视化，上屏仍按原字符/动作执行）。 */
    fun displayLabel(symbol: String): String {
        actionByLowerToken[symbol.lowercase(Locale.ROOT)]?.let { return it.label }
        return when (symbol) {
            " " -> "␣"
            "\u3000" -> "□"
            "\t" -> "⇥"
            "\n", "\r" -> "↵"
            else -> symbol
        }
    }

    data class SchemeParseResult(
        val entries: LinkedHashMap<String, List<String>>,
        val errors: List<String>,
    )

    /** 解析整套方案代码（`key = value`，`#` 开头为注释）。 */
    fun parseSchemeCode(code: String): SchemeParseResult {
        val entries = LinkedHashMap<String, List<String>>()
        val errors = mutableListOf<String>()
        code.lines().forEachIndexed { lineIndex, rawLine ->
            val lineNo = lineIndex + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEachIndexed
            val eq = rawLine.indexOf('=')
            if (eq < 0) {
                errors += "第 $lineNo 行缺少 '='：$trimmed"
                return@forEachIndexed
            }
            val key = normalizeKey(rawLine.substring(0, eq).trim())
            if (key.isEmpty()) {
                errors += "第 $lineNo 行按键名为空"
                return@forEachIndexed
            }
            var valuePart = rawLine.substring(eq + 1)
            // 只剥离 `=` 后面紧跟的一个常规排版空格，保留后续或转义出的空格
            if (valuePart.startsWith(" ")) valuePart = valuePart.substring(1)
            valuePart = valuePart.trimEnd('\r')
            entries[key] = parseValue(valuePart)
        }
        return SchemeParseResult(entries, errors)
    }

    /** 把整套按键配置格式化为可复制粘贴的代码文本。 */
    fun formatSchemeCode(
        title: String?,
        keyOrderGroups: List<Pair<String?, List<String>>>,
        itemsForKey: (String) -> List<String>,
        extraKeys: Collection<String> = emptyList(),
    ): String = buildString {
        if (!title.isNullOrBlank()) append("# $title\n")
        val emitted = LinkedHashSet<String>()
        keyOrderGroups.forEachIndexed { groupIndex, (header, keys) ->
            val lines = keys.mapNotNull { key ->
                val norm = normalizeKey(key)
                if (!emitted.add(norm)) return@mapNotNull null
                val formatted = formatValue(itemsForKey(norm))
                if (formatted.isEmpty()) null else "$norm = $formatted"
            }
            if (lines.isNotEmpty()) {
                if (isNotEmpty() && groupIndex > 0) append('\n')
                if (!header.isNullOrBlank()) append("# $header\n")
                lines.forEach { append(it).append('\n') }
            }
        }
        val extraLines = extraKeys.map(::normalizeKey).filter { it.isNotEmpty() && emitted.add(it) }.mapNotNull { key ->
            val formatted = formatValue(itemsForKey(key))
            if (formatted.isEmpty()) null else "$key = $formatted"
        }
        if (extraLines.isNotEmpty()) {
            if (isNotEmpty()) append('\n')
            append("# 其他按键\n")
            extraLines.forEach { append(it).append('\n') }
        }
    }.trimEnd('\n')

    fun normalizeKey(key: String): String = when (key) {
        "，" -> ","
        "。" -> "."
        else -> key.lowercase(Locale.ROOT)
    }

    private fun parseDelimited(raw: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < raw.length) {
            when (raw[i]) {
                ';' -> {
                    val token = current.toString()
                    result += if (token == NONE_SENTINEL) "" else token.replace(NONE_SENTINEL, "")
                    current.setLength(0)
                    i++
                }
                '\\' -> {
                    val (decoded, len) = decodeEscape(raw, i)
                    current.append(decoded)
                    i += len
                }
                else -> {
                    current.append(raw[i])
                    i++
                }
            }
        }
        val token = current.toString()
        result += if (token == NONE_SENTINEL) "" else token.replace(NONE_SENTINEL, "")
        return result
    }

    private fun decodeEscape(raw: String, start: Int): Pair<String, Int> {
        if (start + 1 >= raw.length) return "\\" to 1
        // 优先匹配 \ime<ActionName> 与历史 \cy<ActionName> 特殊动作转义
        val prefixLen = when {
            start + 4 < raw.length &&
                raw.regionMatches(start + 1, "ime", 0, 3, ignoreCase = true) -> 4
            start + 3 < raw.length &&
                raw.regionMatches(start + 1, "cy", 0, 2, ignoreCase = true) -> 3
            else -> 0
        }
        if (prefixLen > 0) {
            var end = start + prefixLen
            while (end < raw.length && (raw[end].isLetterOrDigit() || raw[end] == '_')) end++
            val candidate = raw.substring(start, end)
            val matched = actionByLowerToken[candidate.lowercase(Locale.ROOT)]
            if (matched != null) {
                val decoded = if (matched.token == NONE_TOKEN) NONE_SENTINEL else matched.token
                return decoded to (end - start)
            }
        }
        val next = raw[start + 1]
        return when (next) {
            '\\' -> "\\" to 2
            ';' -> ";" to 2
            's', ' ' -> " " to 2
            'w' -> "\u3000" to 2
            't' -> "\t" to 2
            'n' -> "\n" to 2
            'r' -> "\r" to 2
            'u' -> decodeUnicodeEscape(raw, start)
            else -> next.toString() to 2
        }
    }

    private fun decodeUnicodeEscape(raw: String, start: Int): Pair<String, Int> {
        // 支持 \u{1F600} 和 \u3000 两种形式
        if (start + 2 < raw.length && raw[start + 2] == '{') {
            val close = raw.indexOf('}', start + 3)
            if (close > start + 3 && close - (start + 3) <= 6) {
                val hex = raw.substring(start + 3, close)
                val cp = hex.toIntOrNull(16)
                if (cp != null && Character.isValidCodePoint(cp)) {
                    return String(Character.toChars(cp)) to (close - start + 1)
                }
            }
        }
        if (start + 6 <= raw.length) {
            val hex = raw.substring(start + 2, start + 6)
            val cp = hex.toIntOrNull(16)
            if (cp != null) return cp.toChar().toString() to 6
        }
        return "u" to 2
    }

    private fun escapeToken(token: String): String {
        if (token.isEmpty()) return ""
        actionByLowerToken[token.lowercase(Locale.ROOT)]?.let { return it.token }
        val sb = StringBuilder(token.length + 2)
        var i = 0
        while (i < token.length) {
            val cp = token.codePointAt(i)
            val charCount = Character.charCount(cp)
            when (cp) {
                '\\'.code -> sb.append("\\\\")
                ';'.code -> sb.append("\\;")
                ' '.code -> sb.append("\\s")
                '\u3000'.code -> sb.append("\\w")
                '\t'.code -> sb.append("\\t")
                '\n'.code -> sb.append("\\n")
                '\r'.code -> sb.append("\\r")
                else -> {
                    if (cp < 0x20 || cp == 0x00A0 || cp == 0x200B) {
                        sb.append("\\u%04X".format(cp))
                    } else {
                        sb.appendCodePoint(cp)
                    }
                }
            }
            i += charCount
        }
        return sb.toString()
    }

    private fun graphemeCount(text: String): Int = graphemes(text).size

    internal fun graphemes(text: String): List<String> {
        if (text.isEmpty()) return emptyList()
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(text)
        val result = mutableListOf<String>()
        var start = iterator.first()
        var end = iterator.next()
        while (end != BreakIterator.DONE) {
            result.add(text.substring(start, end))
            start = end
            end = iterator.next()
        }
        return result
    }
}
