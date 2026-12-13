package com.kingzcheung.xime.ui.settings

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kingzcheung.xime.settings.CustomFunctionKey
import com.kingzcheung.xime.settings.CustomKeySymbols
import com.kingzcheung.xime.settings.KeySymbolConfigCodec
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.NumberPanelKind
import com.kingzcheung.xime.settings.NumberPanelLayout
import com.kingzcheung.xime.settings.NumberPanelLayouts
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.MainTapGestureMode
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences

private val NUMBER_EXT_PRESETS: List<Pair<String, String>> = listOf(
    "常用上标 / 下标" to buildString {
        append("# 常用上标与下标（前两项为上拂/下拂，后续为长按气泡）\n")
        append("1 = ¹;₁\n")
        append("2 = ²;₂\n")
        append("3 = ³;₃\n")
        append("4 = ⁴;₄\n")
        append("5 = ⁵;₅\n")
        append("6 = ⁶;₆\n")
        append("7 = ⁷;₇\n")
        append("8 = ⁸;₈\n")
        append("9 = ⁹;₉\n")
        append("0 = ⁰;₀;°;‰\n")
    },
    "货币与数学" to buildString {
        append("# 货币与数学扩展\n")
        append("1 = !;¡\n")
        append("2 = @\n")
        append("3 = #\n")
        append("4 = ¥;$;€;£\n")
        append("5 = %;‰\n")
        append("6 = ^\n")
        append("7 = &\n")
        append("8 = *;×\n")
        append("9 = (;[\n")
        append("0 = );];≈\n")
        append(". = :;…;·\n")
    },
    "分数与序号" to buildString {
        append("# 分数与序号\n")
        append("1 = ①;½;⅓;¼\n")
        append("2 = ②;⅔;⅖\n")
        append("3 = ③;¾;⅜\n")
        append("4 = ④;⅘\n")
        append("5 = ⑤;⅝\n")
        append("6 = ⑥;⅚\n")
        append("7 = ⑦;⅞\n")
        append("8 = ⑧\n")
        append("9 = ⑨\n")
        append("0 = ⓪;°\n")
    },
)

@Composable
internal fun NumberPanelExtensionEditor(
    onResetReady: ((() -> Unit)?) -> Unit = {},
) {
    val context = LocalContext.current
    val inputPrefs = rememberKeyboardInputPreferences()
    KeysConfigHelper.configVersion.collectAsState().value
    val allPanels = remember(NumberPanelLayouts.revision) { NumberPanelLayouts.all(context) }
    var selectedPanelId by remember(inputPrefs.activeNumberPanelId, allPanels) {
        mutableStateOf(
            allPanels.firstOrNull { it.id == inputPrefs.activeNumberPanelId }?.id
                ?: allPanels.first().id,
        )
    }
    val previewPanel = allPanels.firstOrNull { it.id == selectedPanelId } ?: allPanels.first()
    var extMap by remember { mutableStateOf(CustomKeySymbols.loadNumberPanelExtensions(context)) }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var showCodeEditor by remember { mutableStateOf(false) }
    var codeText by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var showPresets by remember { mutableStateOf(false) }
    val fourWay = inputPrefs.mainTapGestureMode in setOf(
        MainTapGestureMode.LEFT_RIGHT,
        MainTapGestureMode.CROSS,
        MainTapGestureMode.OCTA,
    )
    val palette = rememberPreviewPalette()

    fun saveExtensions(next: Map<String, List<String>>) {
        CustomKeySymbols.saveNumberPanelExtensions(context, next, reload = true)
        extMap = CustomKeySymbols.loadNumberPanelExtensions(context)
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onResetReady {
            saveExtensions(emptyMap())
            Toast.makeText(context, "已恢复数字面板按键扩展默认", Toast.LENGTH_SHORT).show()
        }
        onDispose { onResetReady(null) }
    }

    val previewGridRows: List<List<String>> = remember(previewPanel) {
        when (previewPanel.kind) {
            NumberPanelKind.CLASSIC_123 -> listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9", "@"),
                listOf("0", "."),
            )
            NumberPanelKind.CLASSIC_789 -> listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3", "@"),
                listOf("0", "."),
            )
            NumberPanelKind.GRID -> previewPanel.rows
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("number-panel-extension-editor"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "点选下方任意数字或字符键，配置上/下/左/右拂与长按气泡扩展（适配所有数字面板及自定义数字面板）。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 切换预览哪一个数字面板
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            allPanels.forEach { panel ->
                FilterChip(
                    selected = panel.id == previewPanel.id,
                    onClick = { selectedPanelId = panel.id },
                    label = { Text(panel.name) },
                )
            }
        }

        // 实时交互键位预览
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.bg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                previewGridRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        row.forEach { token ->
                            val isFn = token.startsWith("#") || CustomFunctionKey.fromToken(token) != null
                            val isEnter = token == CustomFunctionKey.ENTER.token
                            val displayLabel = NumberPanelLayout.displayToken(token)
                            val norm = KeySymbolConfigCodec.normalizeKey(token)
                            val slots = extMap[norm].orEmpty()
                            val upText = if (fourWay) slots.getOrNull(1) else slots.getOrNull(0)
                            val downText = if (fourWay) slots.getOrNull(3) else slots.getOrNull(1)
                            val hasExtras = (if (fourWay) slots.drop(4) else slots.drop(2)).any { it.isNotEmpty() }
                            val bg = when {
                                isEnter -> palette.accent
                                isFn -> palette.special
                                else -> palette.key
                            }
                            val fg = when {
                                isEnter -> accentForegroundFor(palette.accent)
                                isFn -> palette.text.copy(alpha = 0.72f)
                                else -> palette.text
                            }
                            val w = if (previewPanel.kind == NumberPanelKind.GRID) previewPanel.widthOf(token) else 1f
                            Box(
                                modifier = Modifier
                                    .weight(w)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape((palette.cornerDp * 0.7f).coerceAtLeast(4f).dp))
                                    .background(bg)
                                    .clickable(enabled = !isFn) { editingKey = token }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("num-ext-key:$norm"),
                            ) {
                                Box(Modifier.align(Alignment.Center)) {
                                    PreviewKeyCapContent(
                                        label = displayLabel,
                                        fg = fg,
                                        iconSize = 15.dp,
                                        fontSizeSp = 13f,
                                        fontWeight = FontWeight.Medium,
                                        useSpaceIcon = true,
                                    )
                                }
                                if (!isFn && !upText.isNullOrEmpty()) {
                                    Text(
                                        text = KeySymbolConfigCodec.displayLabel(upText),
                                        fontSize = 8.sp,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    )
                                }
                                if (!isFn && !downText.isNullOrEmpty()) {
                                    Text(
                                        text = KeySymbolConfigCodec.displayLabel(downText),
                                        fontSize = 8.sp,
                                        color = palette.text.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.align(Alignment.BottomStart),
                                    )
                                }
                                if (!isFn && hasExtras) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val keys = previewPanel.allEditableKeys()
                    codeText = CustomKeySymbols.exportNumberPanelCode("数字面板按键扩展", keys, extMap)
                    codeError = null
                    showCodeEditor = true
                },
                modifier = Modifier.weight(1f).testTag("num-ext-code-btn"),
            ) { Text("代码编辑") }
            OutlinedButton(
                onClick = { showPresets = true },
                modifier = Modifier.weight(1f).testTag("num-ext-preset-btn"),
            ) { Text("预设") }
        }
    }

    editingKey?.let { rawKey ->
        val norm = KeySymbolConfigCodec.normalizeKey(rawKey)
        val current = extMap[norm].orEmpty()
        val initialItems = if (fourWay) {
            KeySymbolConfigCodec.fromSlots4(
                left = current.getOrNull(0).orEmpty(),
                up = current.getOrNull(1).orEmpty(),
                right = current.getOrNull(2).orEmpty(),
                down = current.getOrNull(3).orEmpty(),
                extras = current.drop(4),
            )
        } else {
            // 统一映射为 [left="", up, right="", down, ...extras] 以便复用 KeySymbolDialog 的方向与预览
            KeySymbolConfigCodec.fromSlots4(
                left = "",
                up = current.getOrNull(0).orEmpty(),
                right = "",
                down = current.getOrNull(1).orEmpty(),
                extras = current.drop(2),
            )
        }
        KeySymbolDialog(
            key = "num:$norm",
            keyTitle = "编辑按键「$rawKey」扩展",
            initialItems = initialItems,
            previewMode = inputPrefs.mainTapGestureMode,
            isFourWaySlotKey = fourWay,
            onDismiss = { editingKey = null },
            onDone = { parsedItems ->
                val cleaned = if (fourWay) {
                    parsedItems.dropLastWhile { it.isEmpty() }
                } else {
                    KeySymbolConfigCodec.fromSlots(
                        up = parsedItems.getOrNull(1).orEmpty(),
                        down = parsedItems.getOrNull(3).orEmpty(),
                        extras = parsedItems.drop(4),
                    )
                }
                val next = extMap.toMutableMap()
                if (cleaned.none { it.isNotEmpty() }) next.remove(norm) else next[norm] = cleaned
                saveExtensions(next)
                editingKey = null
            },
        )
    }

    if (showCodeEditor) {
        Dialog(
            onDismissRequest = { showCodeEditor = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(max = 680.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("编辑数字面板按键扩展代码", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "每行格式：`按键 = 符号1;符号2;...`，`#` 开头为注释。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!codeError.isNullOrEmpty()) {
                        Text(codeError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    NumberedSearchableEditor(
                        text = codeText,
                        onTextChange = { codeText = it; codeError = null },
                        modifier = Modifier.fillMaxWidth().height(320.dp),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showCodeEditor = false }) { Text("取消") }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            val parsed = KeySymbolConfigCodec.parseSchemeCode(codeText)
                            if (parsed.errors.isNotEmpty()) {
                                codeError = parsed.errors.first()
                            } else {
                                saveExtensions(parsed.entries)
                                showCodeEditor = false
                                Toast.makeText(context, "已保存数字面板扩展", Toast.LENGTH_SHORT).show()
                            }
                        }) { Text("应用保存") }
                    }
                }
            }
        }
    }

    if (showPresets) {
        AlertDialog(
            onDismissRequest = { showPresets = false },
            title = { Text("套用数字面板扩展预设") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NUMBER_EXT_PRESETS.forEach { (presetName, presetCode) ->
                        OutlinedButton(
                            onClick = {
                                val parsed = KeySymbolConfigCodec.parseSchemeCode(presetCode)
                                saveExtensions(parsed.entries)
                                showPresets = false
                                Toast.makeText(context, "已套用预设「$presetName」", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(presetName) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresets = false }) { Text("关闭") }
            },
        )
    }
}
