package com.kingzcheung.xime.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

/** 数字面板类型：经典 123/789 九宫格，或自由排布的网格面板（预设及自定义）。 */
enum class NumberPanelKind {
    CLASSIC_123,
    CLASSIC_789,
    GRID,
}

/** 数字面板配置；内置预设不可删除，自定义面板保存为 JSON 并支持增删改排与键扩展。 */
data class NumberPanelLayout(
    val id: String,
    val name: String,
    val subtitle: String = "",
    val builtIn: Boolean = false,
    val kind: NumberPanelKind = NumberPanelKind.GRID,
    val rows: List<List<String>> = emptyList(),
    val widths: Map<String, Float> = emptyMap(),
) {
    fun valid(): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trimmed.length > 32) return false
        if (kind == NumberPanelKind.GRID) {
            if (rows.size !in 2..5) return false
            if (rows.any { row -> row.isEmpty() || row.size > 10 || row.any { it.isBlank() } }) return false
        }
        return true
    }

    fun nominalSpan(key: String): Float = when (key) {
        CustomFunctionKey.ENTER.token, CustomFunctionKey.SPACE.token -> 1.3f
        CustomFunctionKey.SYMBOL.token, CustomFunctionKey.BACK.token, CustomFunctionKey.DELETE.token -> 1.1f
        else -> 1f
    }

    fun widthOf(key: String): Float = widths[key] ?: nominalSpan(key)

    fun withWidth(key: String, width: Float): NumberPanelLayout {
        val rounded = (width.coerceIn(0.5f, 3.0f) * 10f).roundToInt() / 10f
        val next = if (rounded == nominalSpan(key)) widths - key else widths + (key to rounded)
        return copy(widths = next)
    }

    fun previewRows(): List<List<String>> = when (kind) {
        NumberPanelKind.CLASSIC_123 -> listOf(
            listOf("+", "1", "2", "3", "⌫"),
            listOf("-", "4", "5", "6", "␣"),
            listOf("*", "7", "8", "9", "@"),
            listOf("!@#", "0", ".", "↵"),
        )
        NumberPanelKind.CLASSIC_789 -> listOf(
            listOf("+", "7", "8", "9", "⌫"),
            listOf("-", "4", "5", "6", "␣"),
            listOf("*", "1", "2", "3", "@"),
            listOf("!@#", "0", ".", "↵"),
        )
        NumberPanelKind.GRID -> rows.map { row -> row.map(::displayToken) }
    }

    fun allEditableKeys(): List<String> = when (kind) {
        NumberPanelKind.CLASSIC_123, NumberPanelKind.CLASSIC_789 ->
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", ".", "@")
        NumberPanelKind.GRID ->
            rows.flatten().filter { !it.startsWith("#") }.distinct()
    }

    fun replaceKeyAt(row: Int, col: Int, rawToken: String): NumberPanelLayout {
        val tok = rawToken.trim()
        if (tok.isEmpty() || row !in rows.indices || col !in rows[row].indices) return this
        val nextRows = rows.mapIndexed { rIdx, r ->
            if (rIdx == row) r.mapIndexed { cIdx, old -> if (cIdx == col) tok else old } else r
        }
        return copy(rows = nextRows)
    }

    fun insertKeyAt(row: Int, afterCol: Int, rawToken: String): NumberPanelLayout {
        val tok = rawToken.trim()
        if (tok.isEmpty() || row !in rows.indices || rows[row].size >= 10) return this
        val insertIdx = (afterCol + 1).coerceIn(0, rows[row].size)
        val nextRows = rows.mapIndexed { rIdx, r ->
            if (rIdx == row) r.take(insertIdx) + tok + r.drop(insertIdx) else r
        }
        return copy(rows = nextRows)
    }

    fun removeKeyAt(row: Int, col: Int): NumberPanelLayout {
        if (row !in rows.indices || col !in rows[row].indices || rows[row].size <= 1) return this
        val nextRows = rows.mapIndexed { rIdx, r ->
            if (rIdx == row) r.filterIndexed { cIdx, _ -> cIdx != col } else r
        }
        return copy(rows = nextRows)
    }

    fun moveKey(row: Int, col: Int, dRow: Int, dCol: Int): Pair<NumberPanelLayout, Pair<Int, Int>> {
        if (row !in rows.indices || col !in rows[row].indices) return this to (row to col)
        if (dCol != 0) {
            val targetCol = col + dCol
            if (targetCol !in rows[row].indices) return this to (row to col)
            val updatedRow = rows[row].toMutableList().apply {
                val item = this[col]
                this[col] = this[targetCol]
                this[targetCol] = item
            }
            val nextRows = rows.mapIndexed { rIdx, r -> if (rIdx == row) updatedRow else r }
            return copy(rows = nextRows) to (row to targetCol)
        }
        if (dRow != 0) {
            val targetRow = row + dRow
            if (targetRow !in rows.indices || rows[row].size <= 1 || rows[targetRow].size >= 10) {
                return this to (row to col)
            }
            val moved = rows[row][col]
            val targetCol = col.coerceAtMost(rows[targetRow].size)
            val nextRows = rows.mapIndexed { rIdx, r ->
                when (rIdx) {
                    row -> r.filterIndexed { cIdx, _ -> cIdx != col }
                    targetRow -> r.take(targetCol) + moved + r.drop(targetCol)
                    else -> r
                }
            }
            return copy(rows = nextRows) to (targetRow to targetCol)
        }
        return this to (row to col)
    }

    fun addRow(defaultRow: List<String> = listOf("0", ".", CustomFunctionKey.ENTER.token)): NumberPanelLayout {
        if (rows.size >= 5) return this
        return copy(rows = rows + listOf(defaultRow))
    }

    fun removeRow(row: Int): NumberPanelLayout {
        if (rows.size <= 2 || row !in rows.indices) return this
        return copy(rows = rows.filterIndexed { rIdx, _ -> rIdx != row })
    }

    companion object {
        fun displayToken(token: String): String = when (token) {
            CustomFunctionKey.BACK.token -> "返回"
            CustomFunctionKey.SYMBOL.token -> "!@#"
            else -> CustomFunctionKey.fromToken(token)?.label ?: token
        }
    }
}

object NumberPanelLayouts {
    const val ID_CLASSIC_123 = "classic_123"
    const val ID_CLASSIC_789 = "classic_789"
    const val ID_CALCULATOR = "calculator"
    const val ID_COMPACT_LARGE = "compact_large"
    private const val PREF_KEY = "custom_number_panels_v1"

    var revision by mutableIntStateOf(0)
        private set

    private val UNIFORM_GRID_WIDTHS = mapOf(
        CustomFunctionKey.DELETE.token to 1f,
        CustomFunctionKey.SPACE.token to 1f,
        CustomFunctionKey.SYMBOL.token to 1f,
        CustomFunctionKey.BACK.token to 1f,
        CustomFunctionKey.ENTER.token to 1f,
    )

    private val COMPACT_4X4_WIDTHS = mapOf(
        CustomFunctionKey.DELETE.token to 1f,
        CustomFunctionKey.SPACE.token to 1f,
        CustomFunctionKey.SYMBOL.token to 0.5f,
        CustomFunctionKey.BACK.token to 0.5f,
        CustomFunctionKey.ENTER.token to 1f,
    )

    val builtinPresets: List<NumberPanelLayout> = listOf(
        NumberPanelLayout(
            id = ID_CLASSIC_123,
            name = "标准 123",
            subtitle = "1 2 3 在上 · 经典九宫格",
            builtIn = true,
            kind = NumberPanelKind.CLASSIC_123,
        ),
        NumberPanelLayout(
            id = ID_CLASSIC_789,
            name = "小键盘 789",
            subtitle = "7 8 9 在上 · 电脑小键盘",
            builtIn = true,
            kind = NumberPanelKind.CLASSIC_789,
        ),
        NumberPanelLayout(
            id = ID_CALCULATOR,
            name = "计算器",
            subtitle = "常用运算符与括号",
            builtIn = true,
            kind = NumberPanelKind.GRID,
            rows = listOf(
                listOf("(", ")", "%", "÷", CustomFunctionKey.DELETE.token),
                listOf("7", "8", "9", "×", CustomFunctionKey.SPACE.token),
                listOf("4", "5", "6", "-", "="),
                listOf("1", "2", "3", "+", "."),
                listOf(CustomFunctionKey.SYMBOL.token, CustomFunctionKey.BACK.token, "0", ",", CustomFunctionKey.ENTER.token),
            ),
            widths = UNIFORM_GRID_WIDTHS,
        ),
        NumberPanelLayout(
            id = ID_COMPACT_LARGE,
            name = "大键极简",
            subtitle = "无侧栏 · 大按键",
            builtIn = true,
            kind = NumberPanelKind.GRID,
            rows = listOf(
                listOf("1", "2", "3", CustomFunctionKey.DELETE.token),
                listOf("4", "5", "6", CustomFunctionKey.SPACE.token),
                listOf("7", "8", "9", "-"),
                listOf(CustomFunctionKey.SYMBOL.token, CustomFunctionKey.BACK.token, "0", ".", CustomFunctionKey.ENTER.token),
            ),
            widths = COMPACT_4X4_WIDTHS,
        ),
    )

    val templates: List<Pair<String, NumberPanelLayout>> = listOf(
        "标准 4×4" to NumberPanelLayout(
            id = "tpl_std4x4",
            name = "自定义数字",
            kind = NumberPanelKind.GRID,
            rows = listOf(
                listOf("1", "2", "3", CustomFunctionKey.DELETE.token),
                listOf("4", "5", "6", CustomFunctionKey.SPACE.token),
                listOf("7", "8", "9", "@"),
                listOf(CustomFunctionKey.SYMBOL.token, CustomFunctionKey.BACK.token, "0", ".", CustomFunctionKey.ENTER.token),
            ),
            widths = COMPACT_4X4_WIDTHS,
        ),
        "计算器" to builtinPresets[2],
        "大键极简" to builtinPresets[3],
        "十六进制" to NumberPanelLayout(
            id = "tpl_hex",
            name = "十六进制",
            kind = NumberPanelKind.GRID,
            rows = listOf(
                listOf("A", "B", "C", "D", "E", "F"),
                listOf("1", "2", "3", "4", "5", CustomFunctionKey.DELETE.token),
                listOf("6", "7", "8", "9", "0", CustomFunctionKey.SPACE.token),
                listOf(CustomFunctionKey.SYMBOL.token, CustomFunctionKey.BACK.token, "0x", ":", ".", CustomFunctionKey.ENTER.token),
            ),
            widths = UNIFORM_GRID_WIDTHS,
        ),
    )

    private var cachedCustom: List<NumberPanelLayout>? = null
    private var cachedRaw: String? = null

    @Synchronized
    fun loadCustom(context: Context): List<NumberPanelLayout> {
        val raw = SettingsPreferences.getPrefsPublic(context).getString(PREF_KEY, null).orEmpty()
        if (cachedCustom != null && cachedRaw == raw) return cachedCustom.orEmpty()
        val parsed = decodeList(raw)
        cachedRaw = raw
        cachedCustom = parsed
        return parsed
    }

    fun allMerged(context: Context, rootDir: File = context.filesDir): List<NumberPanelLayout> {
        val byId = LinkedHashMap<String, NumberPanelLayout>()
        builtinPresets.forEach { byId[it.id] = it }
        val entries = NyaimeConfigDirs.listMergedEntries(
            context = context,
            rootDir = rootDir,
            category = ConfigCategory.NUM_PANELS,
            extensions = setOf(".yaml", ".yml"),
        )
        for (entry in entries) {
            val decoded = decodeYaml(entry.content, builtIn = !entry.isUserOverride)
            if (decoded != null) byId[decoded.id] = decoded
        }
        loadCustom(context).forEach { custom ->
            if (custom.id !in byId) byId[custom.id] = custom
        }
        return byId.values.toList()
    }

    fun all(context: Context): List<NumberPanelLayout> = allMerged(context)

    fun find(context: Context, id: String?): NumberPanelLayout? =
        id?.let { target -> allMerged(context).firstOrNull { it.id == target } }

    fun encodeYaml(panel: NumberPanelLayout): String {
        val meta = ConfigMetadata(
            name = panel.name,
            version = "1.0.261213",
            localizedNames = mapOf("zh" to panel.name, "en" to panel.name),
        )
        val body = buildString {
            append("id: ").appendLine(AnnotatedYamlHeader.quoteValue(panel.id))
            append("subtitle: ").appendLine(AnnotatedYamlHeader.quoteValue(panel.subtitle))
            append("kind: ").appendLine(panel.kind.name)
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

    fun decodeYaml(raw: String, builtIn: Boolean = false): NumberPanelLayout? {
        val doc = AnnotatedYamlHeader.parse(raw)
        var id = ""
        var subtitle = if (builtIn) "" else "自定义面板"
        var kind = NumberPanelKind.GRID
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
                    "subtitle" -> subtitle = AnnotatedYamlHeader.unquoteValue(value)
                    "kind" -> kind = runCatching { NumberPanelKind.valueOf(AnnotatedYamlHeader.unquoteValue(value).uppercase()) }
                        .getOrDefault(NumberPanelKind.GRID)
                    "rows" -> section = "rows"
                    "widths" -> section = "widths"
                }
            } else if (section == "rows" && trimmed.startsWith("-")) {
                val parsed = PanelLibrary.parseInlineRow(trimmed.removePrefix("-").trim())
                if (parsed.isNotEmpty()) rows += parsed
            } else if (section == "widths") {
                val colon = trimmed.indexOf(':')
                if (colon > 0) {
                    val k = AnnotatedYamlHeader.unquoteValue(trimmed.substring(0, colon).trim())
                    val v = AnnotatedYamlHeader.unquoteValue(trimmed.substring(colon + 1).trim()).toFloatOrNull()
                    if (k.isNotEmpty() && v != null && v in 0.5f..3.0f) widths[k] = v
                }
            }
        }
        if (id.isBlank()) return null
        val displayName = doc.metadata.resolveDisplayName(fallback = id)
        val panel = NumberPanelLayout(
            id = id,
            name = displayName,
            subtitle = subtitle,
            builtIn = builtIn,
            kind = kind,
            rows = rows,
            widths = widths,
        )
        return panel.takeIf { it.valid() }
    }

    fun resolveActive(context: Context, activeId: String?): NumberPanelLayout =
        find(context, activeId) ?: builtinPresets.first()

    @Synchronized
    fun saveCustom(context: Context, panel: NumberPanelLayout): List<NumberPanelLayout> {
        val clean = panel.copy(
            id = panel.id.ifBlank { "custom_num_" + UUID.randomUUID().toString().replace("-", "").take(16) },
            name = panel.name.trim(),
            builtIn = false,
            kind = NumberPanelKind.GRID,
        )
        require(clean.valid()) { "数字面板名称或按键行无效" }
        val existing = loadCustom(context)
        val updated = if (existing.any { it.id == clean.id }) {
            existing.map { if (it.id == clean.id) clean else it }
        } else {
            existing + clean
        }
        persistCustom(context, updated)
        runCatching {
            NyaimeConfigDirs.writeUserFile(
                rootDir = context.filesDir,
                category = ConfigCategory.NUM_PANELS,
                fileName = "${clean.id}.yaml",
                content = encodeYaml(clean),
            )
        }
        return updated
    }

    @Synchronized
    fun deleteCustom(context: Context, id: String): List<NumberPanelLayout> {
        val updated = loadCustom(context).filterNot { it.id == id }
        persistCustom(context, updated)
        runCatching {
            NyaimeConfigDirs.deleteUserFile(
                rootDir = context.filesDir,
                category = ConfigCategory.NUM_PANELS,
                fileName = "$id.yaml",
            )
        }
        if (SettingsPreferences.getActiveNumberPanelId(context) == id) {
            SettingsPreferences.setActiveNumberPanelId(context, ID_CLASSIC_123)
        }
        return updated
    }

    fun freshCustom(template: NumberPanelLayout? = null): NumberPanelLayout {
        val base = template ?: templates.first().second
        val id = "custom_num_" + UUID.randomUUID().toString().replace("-", "").take(16)
        return base.copy(
            id = id,
            name = if (base.builtIn || template != null) "自定义数字" else base.name,
            subtitle = "自定义面板",
            builtIn = false,
            kind = NumberPanelKind.GRID,
        )
    }

    private fun persistCustom(context: Context, list: List<NumberPanelLayout>) {
        val raw = encodeList(list)
        check(SettingsPreferences.getPrefsPublic(context).edit().putString(PREF_KEY, raw).commit()) {
            "无法保存自定义数字面板"
        }
        cachedRaw = raw
        cachedCustom = list
        revision++
    }

    internal fun encodeList(list: List<NumberPanelLayout>): String {
        val arr = JSONArray()
        list.forEach { panel ->
            arr.put(JSONObject().apply {
                put("id", panel.id)
                put("name", panel.name)
                put("subtitle", panel.subtitle)
                put("rows", JSONArray().apply {
                    panel.rows.forEach { r -> put(JSONArray(r)) }
                })
                if (panel.widths.isNotEmpty()) {
                    put("widths", JSONObject().apply {
                        panel.widths.forEach { (k, v) -> put(k, v.toDouble()) }
                    })
                }
            })
        }
        return arr.toString()
    }

    internal fun decodeList(raw: String): List<NumberPanelLayout> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    val subtitle = obj.optString("subtitle", "自定义面板")
                    val rowsArr = obj.optJSONArray("rows") ?: continue
                    val rows = buildList {
                        for (r in 0 until rowsArr.length()) {
                            val rowArr = rowsArr.optJSONArray(r) ?: continue
                            add(List(rowArr.length()) { c -> rowArr.optString(c) }.filter { it.isNotEmpty() })
                        }
                    }
                    val widthsObj = obj.optJSONObject("widths")
                    val widths = buildMap {
                        if (widthsObj != null) {
                            val keys = widthsObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = widthsObj.optDouble(k, -1.0).toFloat()
                                if (v in 0.5f..3.0f) put(k, v)
                            }
                        }
                    }
                    val panel = NumberPanelLayout(
                        id = id,
                        name = name,
                        subtitle = subtitle.ifBlank { "自定义面板" },
                        builtIn = false,
                        kind = NumberPanelKind.GRID,
                        rows = rows,
                        widths = widths,
                    )
                    if (id.isNotBlank() && panel.valid()) add(panel)
                }
            }
        }.getOrDefault(emptyList())
    }
}
