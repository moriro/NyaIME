package com.kingzcheung.xime.settings

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

/** 自定义布局可用的功能键 token（如 `#shift`、`#tab`、`#delete`、`#esc` 等）。 */
enum class CustomFunctionKey(
    val token: String,
    val label: String,
    val actionId: String,
    val aliases: Set<String> = emptySet(),
) {
    SHIFT("#shift", "Shift", "shift", setOf("shift")),
    TAB("#tab", "Tab", "tab", setOf("tab")),
    DELETE("#delete", "⌫", "delete", setOf("delete", "backspace", "del", "退格")),
    ENTER("#enter", "↵", "enter", setOf("enter", "return", "回车")),
    SPACE("#space", "␣", "space", setOf("space", "空格")),
    SYMBOL("#symbol", "!@#", "symbol", setOf("symbol", "!@#", "符号")),
    NUMBER("#number", "123", "number", setOf("number", "123", "数字")),
    BACK("#abc", "返回", "abc", setOf("abc", "back", "返回")),
    LANG("#lang", "🌐", "switch_language", setOf("lang", "language", "globe", "earth", "🌐", "语言", "中英")),
    COMMA("#comma", ",", "comma", setOf(",", "，", "comma", "逗号")),
    PERIOD("#period", ".", "period", setOf(".", "。", "period", "句号")),
    ESC("#esc", "Esc", "esc", setOf("esc", "escape")),
    LEFT("#left", "←", "cursor_left", setOf("left", "←")),
    RIGHT("#right", "→", "cursor_right", setOf("right", "→")),
    UP("#up", "↑", "cursor_up", setOf("up", "↑")),
    DOWN("#down", "↓", "cursor_down", setOf("down", "↓")),
    HOME("#home", "行首", "line_start", setOf("home", "行首")),
    END("#end", "行尾", "line_end", setOf("end", "行尾")),
    COPY("#copy", "复制", "copy", setOf("copy", "复制")),
    PASTE("#paste", "粘贴", "paste", setOf("paste", "粘贴")),
    CUT("#cut", "剪切", "cut", setOf("cut", "剪切")),
    UNDO("#undo", "撤销", "undo", setOf("undo", "撤销")),
    REDO("#redo", "重做", "redo", setOf("redo", "重做")),
    SELECT_ALL("#select_all", "全选", "select_all", setOf("select_all", "selectall", "全选")),
    CLIPBOARD("#clipboard", "剪贴板", "clipboard", setOf("clipboard", "剪贴板")),
    ;

    companion object {
        fun fromToken(raw: String): CustomFunctionKey? = entries.firstOrNull { it.token == raw }

        fun resolveInput(raw: String): CustomFunctionKey? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            return entries.firstOrNull {
                it.token == lower || lower in it.aliases || it.label.equals(trimmed, ignoreCase = true)
            }
        }
    }
}

data class CustomKeyboardLayout(
    val id: String,
    val name: String,
    val rows: List<List<String>>,
    val redVowels: Boolean = false,
    val redMoved: Boolean = true,
    /**
     * 单独调过的按键宽度，单位是 26 键的一格；没有条目时按字母数（单字母 1 格、合并键 2 格）。
     * 只存差异，旧布局和内置排列读出来仍是空的，行为和以前完全一样。
     */
    val widths: Map<String, Float> = emptyMap(),
    /** 是否启用全键盘面板编辑（包含数字行、Shift、退格及底栏功能键）。 */
    val fullPanel: Boolean = false,
    /** 全键盘模式下顶部的数字行（null 表示不显示）。 */
    val numberRow: List<String>? = null,
    /** 全键盘模式下底栏按键（!@# / 123 / 逗号 / 空格 / 句号 / 🌐 / 回车）。 */
    val bottomRow: List<String>? = null,
    /** 适用的输入语言 ID 集合；为空表示应用于全部语言。 */
    val targetLanguages: Set<String> = emptySet(),
) {
    fun appliesToLanguage(language: InputLanguage): Boolean =
        targetLanguages.isEmpty() || language == InputLanguage.UNSPECIFIED ||
            language.id in targetLanguages || language.name in targetLanguages
    /** Precomputed for the per-key preedit path; copies rebuild it with the new rows. */
    val mergedGroups: List<String> = rows.flatten().filter { isLetterKey(it) && it.length > 1 }
    /** Four staggered rows of single letters (6/7/6/7, Typewise): a honeycomb, not the ten-unit frame. */
    val honeycomb: Boolean get() = !fullPanel && rows.map { it.size } == HONEYCOMB_ROWS

    /** 按物理顺序返回当前可编辑的所有排（标题 + 按键列表）。 */
    fun allEditableRows(): List<Pair<String, List<String>>> = if (!fullPanel) {
        listOf(
            "第 1 排" to rows.getOrElse(0) { emptyList() },
            "第 2 排" to rows.getOrElse(1) { emptyList() },
            "第 3 排" to rows.getOrElse(2) { emptyList() },
        )
    } else buildList {
        numberRow?.takeIf { it.isNotEmpty() }?.let { add("数字行" to it) }
        add("第 1 排" to rows.getOrElse(0) { emptyList() })
        add("第 2 排" to rows.getOrElse(1) { emptyList() })
        add("第 3 排" to rows.getOrElse(2) { emptyList() })
        bottomRow?.takeIf { it.isNotEmpty() }?.let { add("底栏" to it) }
    }

    /** 当前布局内包含的所有按键（含数字行与底栏）。 */
    fun allKeys(): List<String> = numberRow.orEmpty() + rows.flatten() + bottomRow.orEmpty()

    fun visualRowOf(key: String): Int = allEditableRows().indexOfFirst { (_, r) -> key in r }

    fun nominalSpan(key: String): Float = when {
        fullPanel && key == CustomFunctionKey.SPACE.token -> 3.5f
        fullPanel && key in setOf(
            CustomFunctionKey.SHIFT.token,
            CustomFunctionKey.DELETE.token,
            CustomFunctionKey.ENTER.token,
        ) -> 1.5f
        fullPanel && key in setOf(
            CustomFunctionKey.SYMBOL.token,
            CustomFunctionKey.NUMBER.token,
        ) -> 1.2f
        fullPanel && key == CustomFunctionKey.LANG.token -> 1.1f
        isLetterKey(key) -> key.length.toFloat()
        else -> 1f
    }

    /** 这个键占几格：用户调过就按调过的，否则按默认格数。 */
    fun widthOf(key: String): Float = widths[key] ?: nominalSpan(key)
    /**
     * 一排按键按原本的格数等比缩放后的宽度：调宽一个键，同排其它键按比例让出，
     * 整排仍占原来那么多格。键盘、编辑器和缩略预览共用这一份算法，三者看到的宽窄一致。
     */
    fun rowWidths(row: List<String>): List<Float> {
        val nominal = row.sumOf { nominalSpan(it).toDouble() }.toFloat().coerceAtLeast(0.001f)
        val total = row.sumOf { widthOf(it).toDouble() }.toFloat().coerceAtLeast(0.001f)
        return row.map { widthOf(it) * nominal / total }
    }
    /** 调宽一个键，按 0.1 格取整并限制在可用的范围；调回默认宽度就删掉条目。 */
    fun withWidth(key: String, width: Float): CustomKeyboardLayout {
        if (key !in allKeys()) return this
        val rounded = (width.coerceIn(MIN_WIDTH, MAX_WIDTH) * 10f).roundToInt() / 10f
        return copy(widths = if (rounded == nominalSpan(key)) widths - key else widths + (key to rounded))
    }

    fun valid(): Boolean {
        if (name.isBlank() || name.length > 32) return false
        if (honeycomb) return (id in BuiltinLetterLayouts.ids || id.matches(Regex("custom_pinyin_[a-f0-9]{32}"))) &&
            rows.flatten().all { it.length == 1 && it[0] in 'a'..'z' } &&
            rows.flatten().joinToString("").toSet() == ('a'..'z').toSet()
        // 内置排列（QWJRTK、Cyletix10、Colemak）是起点；自定义布局支持自由增删字母、符号与功能键（如 a / shift / tab）。
        if (!(id in BuiltinLetterLayouts.ids || id.matches(Regex("custom_pinyin_[a-f0-9]{32}")))) return false
        if (rows.size != 3 || rows.any { it.isEmpty() || it.size > MAX_KEYS_PER_ROW }) return false
        if (fullPanel) {
            if (numberRow != null && (numberRow.isEmpty() || numberRow.size > MAX_KEYS_PER_ROW)) return false
            if (bottomRow != null && (bottomRow.isEmpty() || bottomRow.size > MAX_KEYS_PER_ROW)) return false
        }
        val flat = if (fullPanel) allKeys() else rows.flatten()
        val nonEmpty = flat.filter { it != EMPTY_SLOT }
        if (flat.count { it == EMPTY_SLOT } > 1) return false
        if (nonEmpty.distinct().size != nonEmpty.size) return false
        if (!flat.all { it == EMPTY_SLOT || isFreeKey(it) }) return false
        return nonEmpty.isNotEmpty()
    }
    fun representative(c: Char): Char = rows.flatten().firstOrNull { c in it }?.first() ?: c
    fun encode(text: String) = text.map(::representative).joinToString("")
    /** Empty cells are editor-only; typing compacts them without creating a punctuation key. */
    fun typingRows(): List<List<String>> = rows.map { row -> row.filterNot { it == EMPTY_SLOT } }
    fun hasSemicolon() = rows.any { ";" in it }
    private fun hasExtraSlot() = hasSemicolon() || rows.any { EMPTY_SLOT in it }
    fun withSpareSlot(): CustomKeyboardLayout = if (hasExtraSlot() || honeycomb) this else
        copy(rows = rows.mapIndexed { index, row -> if (index == 1) row + EMPTY_SLOT else row })
    fun setSemicolonEnabled(enabled: Boolean): CustomKeyboardLayout {
        val layout = withSpareSlot()
        val newRows = layout.rows.map { row -> row.map {
            if (enabled && it == EMPTY_SLOT) ";" else if (!enabled && it == ";") EMPTY_SLOT else it
        } }
        // 空位和分号是同一格换了个内容，调过的宽度跟着走。
        val newWidths = when {
            enabled -> layout.widths[EMPTY_SLOT]?.let { layout.widths - EMPTY_SLOT + (";" to it) } ?: layout.widths
            else -> layout.widths[";"]?.let { layout.widths - ";" + (EMPTY_SLOT to it) } ?: layout.widths
        }
        return layout.copy(rows = newRows, widths = newWidths)
    }
    private fun referenceRows() = when {
        id == Cyletix10Layout.ID -> Cyletix10Layout.referenceRows
        hasExtraSlot() -> listOf(BASE[0], BASE[1] + ";", BASE[2])
        else -> BASE
    }
    private fun letterComparisonRow(row: List<String>): List<String> =
        if (!fullPanel) row else row.filter { !isFunctionKey(it) }

    /** A honeycomb has no QWERTY position to compare with, so no letter counts as moved. */
    fun movedLetters(): Set<Char> = if (honeycomb) emptySet() else rows.zip(referenceRows()).flatMap { (row, original) ->
        letterComparisonRow(row).joinToString("").zip(original)
            .filter { (letter, base) -> letter != base && letter in 'a'..'z' }
            .map { it.first }
    }.toSet()
    fun isRed(letter: Char): Boolean = letter.lowercaseChar().let {
        it in 'a'..'z' && ((redVowels && it in "aeiou") || (redMoved && it in movedLetters()))
    }
    fun swap(first: String, second: String): CustomKeyboardLayout {
        if (first == second) return this
        val vrA = visualRowOf(first); val vrB = visualRowOf(second)
        if (vrA < 0 || vrB < 0) return this
        if (!fullPanel && vrA != vrB && nominalSpan(first) != nominalSpan(second)) return this
        fun swapInRow(row: List<String>) = row.map { when (it) { first -> second; second -> first; else -> it } }
        return copy(
            rows = rows.map(::swapInRow),
            numberRow = numberRow?.let(::swapInRow),
            bottomRow = bottomRow?.let(::swapInRow),
        )
    }
    fun merge(left: String): CustomKeyboardLayout {
        val rowIndex = rows.indexOfFirst { left in it }
        val row = rows.getOrNull(rowIndex) ?: return this
        val index = row.indexOf(left)
        val right = row.getOrNull(index + 1)
        if (index < 0 || right == null || left.length != 1 || right.length != 1 || left[0] !in 'a'..'z' || right[0] !in 'a'..'z') return this
        val merged = left + right
        // 合并键接过左右两格的宽度，合并后这一片还是原来那么大。
        val width = widthOf(left) + widthOf(right)
        val kept = widths - left - right
        return copy(
            rows = rows.mapIndexed { i, r -> if (i == rowIndex) r.take(index) + merged + r.drop(index + 2) else r },
            widths = if (width == merged.length.toFloat()) kept else kept + (merged to width),
        )
    }
    fun split(key: String): CustomKeyboardLayout {
        if (rows.none { key in it } || !isLetterKey(key) || key.length <= 1) return this
        // 拆开的两格平分原来那一格的宽度；默认 2 格的合并键拆完各 1 格。
        val each = widthOf(key) / key.length
        val kept = widths - key
        return copy(
            rows = rows.map { row -> row.flatMap { if (it == key) it.map(Char::toString) else listOf(it) } },
            widths = if (each == 1f) kept else kept + key.map { it.toString() to each },
        )
    }

    /** 在指定排（含字母排）增加一个按键：支持字母（a~z）、功能键（shift/tab/esc/方向键等）及任意符号。 */
    fun addKey(rowIndex: Int, rawKey: String, afterKey: String? = null): CustomKeyboardLayout {
        if (honeycomb || rowIndex !in rows.indices) return this
        val key = normalizeKeyToken(rawKey) ?: return this
        if (key in allKeys()) return this
        val targetRow = rows[rowIndex]
        if (targetRow.size >= MAX_KEYS_PER_ROW) return this
        val insertAt = afterKey?.let { targetRow.indexOf(it) }?.takeIf { it >= 0 }?.plus(1)
            ?: if (targetRow.lastOrNull() == EMPTY_SLOT) targetRow.lastIndex else targetRow.size
        val nextRows = rows.mapIndexed { i, r ->
            if (i == rowIndex) r.take(insertAt) + key + r.drop(insertAt) else r
        }
        return copy(rows = nextRows)
    }

    /** 按可视排索引增加一个按键（支持数字行、第 1~3 排与底栏）。 */
    fun addKeyInVisualRow(visualRow: Int, rawKey: String, afterKey: String? = null): CustomKeyboardLayout {
        if (honeycomb) return this
        val editable = allEditableRows()
        if (visualRow !in editable.indices) return this
        val key = normalizeKeyToken(rawKey) ?: return this
        if (key in allKeys()) return this
        val label = editable[visualRow].first
        val targetRow = editable[visualRow].second
        if (targetRow.size >= MAX_KEYS_PER_ROW) return this
        val insertAt = afterKey?.let { targetRow.indexOf(it) }?.takeIf { it >= 0 }?.plus(1)
            ?: if (targetRow.lastOrNull() == EMPTY_SLOT) targetRow.lastIndex else targetRow.size
        val updatedRow = targetRow.take(insertAt) + key + targetRow.drop(insertAt)
        return replaceVisualRowList(label, updatedRow)
    }

    /** 自由删除选中按键（含数字行、字母排、底栏的功能键或符号），每排至少保留 1 个非空按键。 */
    fun removeKey(key: String): CustomKeyboardLayout {
        if (honeycomb || key == EMPTY_SLOT) return this
        val editable = allEditableRows()
        val vr = visualRowOf(key)
        if (vr < 0) return this
        val (label, row) = editable[vr]
        if (row.count { it != EMPTY_SLOT } <= 1) return this
        return replaceVisualRowList(label, row - key).copy(widths = widths - key)
    }

    /** 将选中的按键原位修改为另一按键（支持全键盘所有排），保留位置与自定义宽度。 */
    fun replaceKey(oldKey: String, rawNewKey: String): CustomKeyboardLayout {
        if (honeycomb || oldKey == EMPTY_SLOT) return this
        val newKey = normalizeKeyToken(rawNewKey) ?: return this
        if (oldKey == newKey || newKey in allKeys()) return this
        if (oldKey !in allKeys()) return this
        fun repl(row: List<String>) = row.map { if (it == oldKey) newKey else it }
        val nextWidths = widths[oldKey]?.let { widths - oldKey + (newKey to it) } ?: widths
        return copy(
            rows = rows.map(::repl),
            numberRow = numberRow?.let(::repl),
            bottomRow = bottomRow?.let(::repl),
            widths = nextWidths,
        )
    }

    /** 将选中按键跨排移动至另一字母排（[targetRow] 0..2）。 */
    fun moveToRow(key: String, targetRow: Int): CustomKeyboardLayout {
        val offset = if (fullPanel && !numberRow.isNullOrEmpty()) 1 else 0
        return moveToVisualRow(key, targetRow + offset)
    }

    /** 按可视排索引跨排移动任意按键（支持数字行、第 1~3 排与底栏之间互移）。 */
    fun moveToVisualRow(key: String, targetVisualRow: Int): CustomKeyboardLayout {
        if (honeycomb || key == EMPTY_SLOT) return this
        val editable = allEditableRows()
        val sourceVr = visualRowOf(key)
        if (sourceVr < 0 || targetVisualRow !in editable.indices || sourceVr == targetVisualRow) return this
        val (srcLabel, srcRow) = editable[sourceVr]
        val (dstLabel, dstRow) = editable[targetVisualRow]
        if (srcRow.count { it != EMPTY_SLOT } <= 1 || dstRow.size >= MAX_KEYS_PER_ROW) return this
        val insertAt = if (dstRow.lastOrNull() == EMPTY_SLOT) dstRow.lastIndex else dstRow.size
        return replaceVisualRowList(srcLabel, srcRow - key)
            .replaceVisualRowList(dstLabel, dstRow.take(insertAt) + key + dstRow.drop(insertAt))
    }

    private fun replaceVisualRowList(label: String, nextRow: List<String>): CustomKeyboardLayout = when (label) {
        "数字行" -> copy(numberRow = nextRow)
        "底栏" -> copy(bottomRow = nextRow)
        "第 1 排" -> copy(rows = listOf(nextRow, rows[1], rows[2]))
        "第 2 排" -> copy(rows = listOf(rows[0], nextRow, rows[2]))
        "第 3 排" -> copy(rows = listOf(rows[0], rows[1], nextRow))
        else -> this
    }

    /** 切换全键盘编辑模式，自动迁移或清理 Shift/退格/数字行/底栏。 */
    fun withFullPanel(enabled: Boolean, includeNumberRow: Boolean = true): CustomKeyboardLayout {
        if (enabled == fullPanel) return this
        return if (enabled) {
            val used = rows.flatten().toMutableSet()
            val row2 = buildList {
                if (CustomFunctionKey.SHIFT.token !in used) {
                    add(CustomFunctionKey.SHIFT.token); used.add(CustomFunctionKey.SHIFT.token)
                }
                addAll(rows.getOrElse(2) { emptyList() })
                if (CustomFunctionKey.DELETE.token !in used) {
                    add(CustomFunctionKey.DELETE.token); used.add(CustomFunctionKey.DELETE.token)
                }
            }.take(MAX_KEYS_PER_ROW)
            val num = if (includeNumberRow) DEFAULT_NUMBER_ROW.filter { it !in used }.also { used.addAll(it) } else null
            val bot = DEFAULT_BOTTOM_ROW.filter { it !in used }
            copy(
                fullPanel = true,
                rows = listOf(rows[0], rows[1].filterNot { it == EMPTY_SLOT }.ifEmpty { rows[1] }, row2),
                numberRow = num?.takeIf { it.isNotEmpty() },
                bottomRow = bot.takeIf { it.isNotEmpty() },
            )
        } else {
            val cleanRows = rows.mapIndexed { idx, row ->
                if (idx == 2) row.filterNot { it == CustomFunctionKey.SHIFT.token || it == CustomFunctionKey.DELETE.token }.ifEmpty { row }
                else row
            }
            val cleanKeys = cleanRows.flatten().toSet()
            copy(
                fullPanel = false,
                rows = cleanRows,
                numberRow = null,
                bottomRow = null,
                widths = widths.filterKeys { it in cleanKeys },
            )
        }
    }

    /** 在全键盘编辑下开关顶部的 1~0 数字行。 */
    fun withNumberRowEnabled(enabled: Boolean): CustomKeyboardLayout {
        if (!fullPanel) return this
        if (enabled) {
            if (!numberRow.isNullOrEmpty()) return this
            val used = (rows.flatten() + bottomRow.orEmpty()).toSet()
            val num = DEFAULT_NUMBER_ROW.filter { it !in used }.takeIf { it.isNotEmpty() } ?: return this
            return copy(numberRow = num)
        } else {
            if (numberRow == null) return this
            val removed = numberRow.toSet()
            return copy(numberRow = null, widths = widths - removed)
        }
    }

    fun canRemoveKey(key: String): Boolean = removeKey(key) != this
    /**
     * 这个单字母键在 26 键上占的那一格的字母（和 [gestures] 同一套位置），角标按这一格出；
     * 蜂窝没有对应的 26 键位置，按字母自己。分号键挪进字母区时（Cyletix10），被挤到多出来那一格的字母
     * 拿分号键占掉的那一格，26 个字母各占一格不落空，分号键自己不带角标。不在这个布局里的键、分号键返回 null。
     */
    fun positionLetter(key: String): String? {
        if (honeycomb) return key.takeIf { it.length == 1 && rows.any { row -> key in row } }
        if (isFunctionKey(key) || isExtraKey(key)) return null
        val reference = referenceRows()
        val slots = buildMap<String, Char> {
            rows.forEachIndexed { rowIndex, row ->
                var column = 0
                letterComparisonRow(row).forEach { cell ->
                    reference.getOrNull(rowIndex)?.getOrNull(column)?.let { put(cell, it) }
                    column += if (cell == EMPTY_SLOT) 1 else cell.length
                }
            }
        }
        fun letter(c: String) = c.length == 1 && c[0] in 'a'..'z'
        val slot = slots[key]?.takeIf { letter(key) } ?: return null
        if (slot in 'a'..'z') return slot.toString()
        val stranded = slots.filter { (cell, at) -> letter(cell) && at !in 'a'..'z' }.keys.toList()
        val freed = slots.filter { (cell, at) -> !letter(cell) && at in 'a'..'z' }.values.toList()
        return freed.getOrNull(stranded.indexOf(key))?.toString()
    }
    fun gestures(base: Map<String, KeyGestureConfig>): Map<String, KeyGestureConfig> {
        val result = base.toMutableMap()
        val ref = referenceRows()
        fun registerExtraOrFn(key: String) {
            if (isFunctionKey(key)) {
                val fn = CustomFunctionKey.fromToken(key)!!
                result[key] = KeyGestureConfig(tap = GestureDef(label = fn.label, value = fn.token))
            } else if (isExtraKey(key)) {
                val source = base[key] ?: KeyGestureConfig()
                result[key] = source.copy(tap = GestureDef(label = key, value = key))
            }
        }
        numberRow?.forEach { registerExtraOrFn(it) }
        bottomRow?.forEach { registerExtraOrFn(it) }
        rows.forEachIndexed { rowIndex, row ->
            var column = 0
            row.forEach { key ->
                if (key == EMPTY_SLOT) { column++; return@forEach }
                if (isFunctionKey(key) || isExtraKey(key)) {
                    registerExtraOrFn(key)
                    if (!fullPanel || !isFunctionKey(key)) column += 1
                    return@forEach
                }
                val source = base[key.first().toString()] ?: KeyGestureConfig()
                // Swipes keep their physical position; a honeycomb has none to keep, so each letter keeps its own.
                val refChar = ref.getOrNull(rowIndex)?.getOrNull(column)?.toString()
                val hint = if (honeycomb) source.swipeUp else refChar?.let { base[it]?.swipeUp }
                result[key] = source.copy(
                    tap = GestureDef(label = key, value = key.first().toString()), swipeUp = hint,
                    longPress = if (key.length == 1) source.longPress else mergedLongPress(key, base)
                )
                column += key.length
            }
        }
        return result
    }
    /**
     * 合并键长按气泡：键上每个字母自己的长按项依次排开（we 键是 w W e E ē é ě è ê ë），和单字母键长按出的一样，
     * 带声调的字母、大写都在（用户 11-17：长按合并键只有 w、e 两个拼音字母，声调字母出不来）。
     */
    private fun mergedLongPress(key: String, base: Map<String, KeyGestureConfig>): LongPressConfig =
        LongPressConfig("bubble", key.flatMap { c ->
            base[c.toString()]?.longPress?.values?.takeIf { it.isNotEmpty() }
                ?: listOf(GestureDef(label = c.toString(), value = c.toString()), GestureDef(label = c.uppercase(), value = c.uppercase()))
        }.distinctBy { it.label })
    /** Generate an independent prism; the base dictionary, translator and all other options are reused. */
    fun schema(base: String): String {
        require(valid())
        var text = base.replace("schema_id: rime_ice", "schema_id: $id")
            .replace("name: 雾凇拼音", "name: ${JSONObject.quote(name)}")
        if (mergedGroups.isNotEmpty()) {
            val speller = Regex("(?ms)^speller:.*?(?=^[a-zA-Z_][a-zA-Z_0-9]*:|\\z)").find(text)
                ?: error("中文26键缺少拼写器配置")
            check(speller.value.contains("  algebra:")) { "中文26键缺少编码规则" }
            text = text.replaceRange(speller.range, typoRulesAsFuzz(speller.value).trimEnd() + "\n" + mergedRules() + "\n")
            text = text.replace(Regex("(?m)^  prism:.*$"), "  prism: $id")
            if (!text.contains("  prism: $id")) text = text.replace("translator:\n", "translator:\n  prism: $id\n")
            val letters = "abcdefghijklmnopqrstuvwxyz"
            text = text.replace("cyime_particle_shortcuts:/common\n  alphabet: $letters",
                "cyime_particle_shortcuts:/common\n  alphabet: ${encode(letters)}")
        }
        return text
    }
    /**
     * 合并键的拼写规则：每组派生一条，把组里其他字母换成代表字母（键上第一个字母，点按送的就是它），原拼写保留。
     * 点按打出的全是代表字母，和原来整表 xlit 一样；长按气泡选的另一个字母（如 we 键的 e）也照原拼音认，
     * 不会被整表替换掉而解成别的字（xlit 时 wen 出“额”）。
     */
    fun mergedRules(): String = mergedGroups.joinToString("") { "    - derive/[${it.drop(1)}]/${it[0]}/\n" }

    /**
     * 雾凇「自动纠错」那段拼错的写法（hzi → zhi、shou 写成 hsou 再省成 hso）原来是 derive，和打对的同权。26 键上这些写法
     * 不是任何正确的拼音，合并键把组里的字母换成代表字母以后就撞上了：a、s 合并时 hso 成了 hao，haole 第二个是「瘦了」，
     * haolea 首选「瘦了啊」，纠错全关也一样（11-30 群友报的 18 键）。合并键布局上把这段改成 fuzz：拼错的照样打得出，
     * 排在打对的后面，同 14 键容错拼写降权。找不到这段的开头（abbrev 大写转小写那条）时原样不动。
     */
    internal fun typoRulesAsFuzz(speller: String): String {
        val at = speller.indexOf(TYPO_RULES_AFTER)
        if (at < 0) return speller
        val end = speller.indexOf('\n', at).let { if (it < 0) speller.length else it }
        return speller.substring(0, end) + speller.substring(end).replace(Regex("(?m)^(\\s*)- derive/"), "\$1- fuzz/")
    }

    companion object {
        const val EMPTY_SLOT = "_"
        const val MAX_KEYS_PER_ROW = 12
        /** 雾凇方案「v u 转换」的最后一条；它后面到拼写器结束都是「自动纠错」的拼错写法。 */
        internal const val TYPO_RULES_AFTER = "- abbrev/^(.*[A-Z].*)\$/\\L\$1/"
        /** 单键可调的最窄/最宽格数；再宽会挤压同排其它键的可点区域。 */
        const val MIN_WIDTH = 0.5f
        const val MAX_WIDTH = 5f
        fun isLetterKey(key: String): Boolean = key.length in 1..2 && key.all { it in 'a'..'z' }
        fun isFunctionKey(key: String): Boolean = CustomFunctionKey.fromToken(key) != null
        fun isExtraKey(key: String): Boolean =
            key.length in 1..3 && key != EMPTY_SLOT && !isFunctionKey(key) &&
                key.none { it == ',' || it == '/' || it.isWhitespace() || it in 'a'..'z' }
        fun isFreeKey(key: String): Boolean = isLetterKey(key) || isFunctionKey(key) || isExtraKey(key)

        /** 将用户输入规范为布局键 token：支持 `a`/`ab`、功能键名（`shift`/`tab`/`#tab` 等）或符号。 */
        fun normalizeKeyToken(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed == EMPTY_SLOT) return null
            CustomFunctionKey.resolveInput(trimmed)?.let { return it.token }
            val lower = trimmed.lowercase()
            if (isLetterKey(lower)) return lower
            if (isExtraKey(trimmed)) return trimmed
            return null
        }

        fun displayLabel(key: String, uppercaseLetters: Boolean = true): String = when {
            key == EMPTY_SLOT -> "空位"
            isFunctionKey(key) -> CustomFunctionKey.fromToken(key)!!.label
            uppercaseLetters && isLetterKey(key) -> key.uppercase()
            else -> key
        }

        fun defaultKeySpan(key: String): Float = if (isLetterKey(key)) key.length.toFloat() else 1f
        /** 1.15.19 及以前生成的整表替换规则（字母表 → 代表字母），初始化时换成 [mergedRules]。 */
        fun legacyRule(layout: CustomKeyboardLayout) = "    - xlit/abcdefghijklmnopqrstuvwxyz/${layout.encode("abcdefghijklmnopqrstuvwxyz")}/\n"
        val HONEYCOMB_ROWS = listOf(6, 7, 6, 7)
        val BASE = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        val DEFAULT_NUMBER_ROW = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val DEFAULT_BOTTOM_ROW = listOf(
            CustomFunctionKey.SYMBOL.token,
            CustomFunctionKey.NUMBER.token,
            CustomFunctionKey.COMMA.token,
            CustomFunctionKey.SPACE.token,
            CustomFunctionKey.PERIOD.token,
            CustomFunctionKey.LANG.token,
            CustomFunctionKey.ENTER.token,
        )
        fun fresh() = CustomKeyboardLayout("custom_pinyin_" + UUID.randomUUID().toString().replace("-", ""), "我的布局", BASE.map { it.map(Char::toString) })
        fun freshFullPanel(includeNumberRow: Boolean = true) = CustomKeyboardLayout(
            id = "custom_pinyin_" + UUID.randomUUID().toString().replace("-", ""),
            name = "我的布局",
            rows = listOf(
                BASE[0].map(Char::toString),
                BASE[1].map(Char::toString),
                listOf(CustomFunctionKey.SHIFT.token) + BASE[2].map(Char::toString) + listOf(CustomFunctionKey.DELETE.token),
            ),
            fullPanel = true,
            numberRow = if (includeNumberRow) DEFAULT_NUMBER_ROW else null,
            bottomRow = DEFAULT_BOTTOM_ROW,
        )
    }
}

/** User-owned layouts. A deleted sample is never seeded again; no personal dictionaries are deleted. */
object CustomKeyboardLayouts {
    const val REVISION = "custom_keyboard_layout_revision"
    const val STATUS = "custom_keyboard_layout_status"
    private var cached: List<CustomKeyboardLayout> by mutableStateOf(emptyList())
    fun find(id: String) = cached.firstOrNull { it.id == id } ?: BuiltinLetterLayouts.find(id)
    /** 方案用的自建布局：布局自己的拼音方案，或双拼在这个布局上的版本（见 DoublePinyinSchemes.isOnLayout）。 */
    fun forSchema(id: String) = find(id) ?: DoublePinyinSchemes.layoutOf(id)?.let { cached.firstOrNull { layout -> layout.id == it } }
    fun isCustom(id: String) = id in BuiltinLetterLayouts.ids || id.startsWith("custom_pinyin_")
    @Synchronized fun load(context: Context): List<CustomKeyboardLayout> {
        val file = File(context.filesDir, "custom-keyboard-layouts.json")
        if (!file.exists()) {
            cached = emptyList()
            persist(context, cached)
        } else {
            val array = JSONArray(file.readText())
            cached = (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val version = o.optInt("formatVersion", 1)
                val savedRows = o.getString("rows").split('/').map { it.split(',') }
                val migratedRows = if (version < 2 && savedRows.getOrNull(1)?.lastOrNull() == ";")
                    savedRows.mapIndexed { index, row -> if (index == 1) row.dropLast(1) + CustomKeyboardLayout.EMPTY_SLOT else row }
                else savedRows
                val fullPanel = version >= 4 && o.optBoolean("fullPanel", false)
                val numberRow = if (fullPanel && o.has("numberRow") && !o.isNull("numberRow")) {
                    o.optJSONArray("numberRow")?.let { arr -> (0 until arr.length()).map { idx -> arr.getString(idx) } }
                } else null
                val bottomRow = if (fullPanel && o.has("bottomRow") && !o.isNull("bottomRow")) {
                    o.optJSONArray("bottomRow")?.let { arr -> (0 until arr.length()).map { idx -> arr.getString(idx) } }
                } else null
                val targetLanguages = if (version >= 5 && o.has("targetLanguages") && !o.isNull("targetLanguages")) {
                    o.optJSONArray("targetLanguages")?.let { arr -> (0 until arr.length()).mapTo(LinkedHashSet()) { idx -> arr.getString(idx) } } ?: emptySet()
                } else emptySet()
                // 版本 3 才有键宽；版本 4 增加全键盘数字行与底栏键宽；版本 5 增加应用语言范围。
                val widths = if (version >= 3) {
                    val cells = migratedRows.flatten() + numberRow.orEmpty() + bottomRow.orEmpty()
                    val saved = o.optJSONObject("widths")
                    buildMap {
                        saved?.keys()?.forEach { key ->
                            val width = saved.optDouble(key).toFloat()
                            if (key in cells && width.isFinite() && width > 0f)
                                put(key, width.coerceIn(CustomKeyboardLayout.MIN_WIDTH, CustomKeyboardLayout.MAX_WIDTH))
                        }
                    }
                } else emptyMap()
                CustomKeyboardLayout(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    rows = migratedRows,
                    redVowels = o.optBoolean("redVowels"),
                    redMoved = o.optBoolean("redMoved", true),
                    widths = widths,
                    fullPanel = fullPanel,
                    numberRow = numberRow,
                    bottomRow = bottomRow,
                    targetLanguages = targetLanguages,
                )
            }.also { list -> require(list.all { it.valid() } && list.map { it.id }.distinct().size == list.size) }
        }
        return cached
    }
    private fun persist(context: Context, layouts: List<CustomKeyboardLayout>) {
        val array = JSONArray()
        layouts.forEach { layout ->
            val obj = JSONObject()
                .put("formatVersion", 5)
                .put("id", layout.id)
                .put("name", layout.name)
                .put("rows", layout.rows.joinToString("/") { it.joinToString(",") })
                .put("redVowels", layout.redVowels)
                .put("redMoved", layout.redMoved)
                .put("widths", JSONObject().apply { layout.widths.forEach { (key, width) -> put(key, width.toDouble()) } })
                .put("fullPanel", layout.fullPanel)
            if (layout.targetLanguages.isNotEmpty()) {
                obj.put("targetLanguages", JSONArray(layout.targetLanguages.sorted()))
            }
            if (layout.fullPanel) {
                layout.numberRow?.let { obj.put("numberRow", JSONArray(it)) }
                layout.bottomRow?.let { obj.put("bottomRow", JSONArray(it)) }
            }
            array.put(obj)
        }
        writeAtomically(File(context.filesDir, "custom-keyboard-layouts.json"), array.toString())
    }
    private fun writeAtomically(file: File, content: String) {
        val pending = File(file.parentFile, file.name + ".pending")
        try {
            pending.outputStream().use { stream -> stream.write(content.toByteArray()); stream.fd.sync() }
            java.nio.file.Files.move(pending.toPath(), file.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                java.nio.file.StandardCopyOption.REPLACE_EXISTING)
        } finally { pending.delete() }
    }

    fun save(context: Context, layout: CustomKeyboardLayout) {
        require(layout.valid()) { "布局名称需为 1 至 32 字，且每排至少保留 1 个有效按键" }
        // Never call schema migration while holding the layout lock: migration loads layouts too.
        synchronized(this) {
            val old = load(context)
            require(old.none { it.id != layout.id && it.name == layout.name }) { "已有同名方案" }
            val updated = if (old.any { it.id == layout.id }) old.map { if (it.id == layout.id) layout else it } else old + layout
            val dir = SchemaManager.getRimeDir(context)
            val base = File(dir, "rime_ice.schema.yaml")
            check(base.isFile) { "请先完成中文26键部署" }
            val schema = File(dir, "${layout.id}.schema.yaml")
            val previous = schema.takeIf { it.isFile }?.readText()
            try {
                writeAtomically(schema, layout.schema(base.readText()))
                persist(context, updated)
            } catch (e: Exception) {
                if (previous == null) schema.delete() else writeAtomically(schema, previous)
                throw e
            }
            cached = updated
        }
        // 双拼在合并键布局上的版本跟着这个布局的合并键重写，启用方案时一起提供。
        DoublePinyinSchemes.syncLayouts(context)
        SchemaManager.setEnabledSchemas(context, (SchemaManager.getEnabledSchemas(context) + layout.id).distinct())
        notifyChanged(context)
    }

    /**
     * The schema a layout should have now. Layout schemas are copies of 中文26键 (rime_ice) with their own ID,
     * name and key order, so they are generated again from the current rime_ice instead of staying a snapshot of
     * the version they were made from. A saved layout uses its rows; a built-in arrangement nobody adjusted keeps
     * the ID and name its file has. Null when rime_ice is not CyIME's own (a market version stays its own).
     */
    internal fun refreshedSchema(base: String, current: String, saved: CustomKeyboardLayout?): String? {
        if (!base.contains("schema_id: rime_ice") || !base.contains("cyime_neighbor_correction: true")) return null
        val text = saved?.takeIf { it.valid() }?.schema(base) ?: run {
            if (saved != null || !base.contains("name: 雾凇拼音")) return null
            val id = Regex("(?m)^  schema_id: (\\S+)").find(current)?.groupValues?.get(1) ?: return null
            val name = Regex("(?m)^  name: (.+)$").find(current)?.groupValues?.get(1) ?: return null
            base.replace("schema_id: rime_ice", "schema_id: $id").replace("name: 雾凇拼音", "name: $name")
        }
        return EnglishCandidatePolicy.install(text)
    }

    /** Bring every layout schema up to the current rime_ice; the previous file is backed up once. */
    fun followBaseSchema(context: Context) {
        synchronized(this) {
            val dir = SchemaManager.getRimeDir(context)
            val base = File(dir, "rime_ice.schema.yaml").takeIf { it.isFile }?.readText() ?: return
            val saved = load(context).associateBy { it.id }
            for (id in BuiltinLetterLayouts.ids + saved.keys) {
                val file = File(dir, "$id.schema.yaml")
                if (!file.isFile) continue
                val old = file.readText()
                val updated = refreshedSchema(base, old, saved[id]) ?: continue
                if (updated == old) continue
                val backup = File(context.filesDir, "rime-upgrade-backups/layout-base/${file.name}")
                if (!backup.exists()) { backup.parentFile!!.mkdirs(); writeAtomically(backup, old) }
                writeAtomically(file, updated)
            }
        }
    }

    /** Upgrade translator flags and the shared candidate policy; keep user key order and dictionaries. */
    fun enableMeasuredCorrection(context: Context) = synchronized(this) {
        val dir = SchemaManager.getRimeDir(context)
        for (layout in load(context)) {
            val file = File(dir, "${layout.id}.schema.yaml")
            if (!file.isFile) continue
            val old = file.readText()
            // 旧的整表 xlit 换成逐组派生：长按选的第二个字母按原拼音认（见 mergedRules），点按的结果不变。
            var updated = EnglishCandidatePolicy.install(old.replace(CustomKeyboardLayout.legacyRule(layout), layout.mergedRules()))
            if (!updated.contains("cyime_neighbor_correction: true")) {
                val section = Regex("(?ms)^translator:\\r?\\n.*?(?=^[a-zA-Z_][a-zA-Z_0-9]*:|\\z)").find(updated) ?: continue
                val translator = section.value.replace(Regex("(?m)^  enable_correction:.*\\r?\\n"), "")
                    .replaceFirst(Regex("^translator:\\r?\\n"), "translator:\n  enable_correction: true\n  cyime_neighbor_correction: true\n")
                updated = updated.replaceRange(section.range, translator)
            }
            if (updated == old) continue
            val backup = File(context.filesDir, "rime-upgrade-backups/neighbor-correction/${file.name}")
            if (!backup.exists()) { backup.parentFile!!.mkdirs(); writeAtomically(backup, old) }
            writeAtomically(file, updated)
        }
    }
    fun delete(context: Context, id: String) {
        val remaining = SchemaManager.getEnabledSchemas(context).filterNot { it == id }
        synchronized(this) {
            val old = load(context)
            require(old.any { it.id == id })
            val schema = File(SchemaManager.getRimeDir(context), "$id.schema.yaml")
            val previous = schema.takeIf { it.isFile }?.readText()
            // Remove only the schema we own; user dictionaries and learned data are retained.
            check(!schema.exists() || schema.delete()) { "无法删除布局配置" }
            try { persist(context, old.filterNot { it.id == id }) }
            catch (e: Exception) { if (previous != null) writeAtomically(schema, previous); throw e }
            cached = old.filterNot { it.id == id }
        }
        CustomLayoutSymbols.clear(context, id)
        // 删掉双拼在这个布局上的版本；正在用时换回那个双拼方案的 26 键。
        DoublePinyinSchemes.syncLayouts(context)
        if (SettingsPreferences.getCurrentSchema(context) == id) SettingsPreferences.setCurrentSchema(context, "rime_ice")
        SchemaManager.setEnabledSchemas(context, (remaining + "rime_ice").distinct())
        notifyChanged(context)
    }
    private fun notifyChanged(context: Context) {
        SettingsPreferences.getPrefsPublic(context).edit().putString(STATUS, "等待应用布局")
            .putLong(REVISION, System.currentTimeMillis()).apply()
    }
}
