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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.kingzcheung.xime.settings.NumberPanelLayout
import com.kingzcheung.xime.settings.NumberPanelLayouts
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text

private val NUMBER_FUNCTION_KEY_OPTIONS = listOf(
    CustomFunctionKey.DELETE,
    CustomFunctionKey.SPACE,
    CustomFunctionKey.ENTER,
    CustomFunctionKey.SYMBOL,
    CustomFunctionKey.BACK,
    CustomFunctionKey.LEFT,
    CustomFunctionKey.RIGHT,
    CustomFunctionKey.UP,
    CustomFunctionKey.DOWN,
    CustomFunctionKey.COPY,
    CustomFunctionKey.PASTE,
    CustomFunctionKey.UNDO,
    CustomFunctionKey.REDO,
    CustomFunctionKey.TAB,
    CustomFunctionKey.ESC,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NumberPanelEditorDialog(
    initialPanel: NumberPanelLayout,
    isNew: Boolean,
    onSaved: (NumberPanelLayout) -> Unit,
    onDeleted: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(initialPanel.id) { mutableStateOf(initialPanel) }
    var selectedRow by remember(initialPanel.id) { mutableIntStateOf(0) }
    var selectedCol by remember(initialPanel.id) { mutableIntStateOf(0) }
    val selectedToken = draft.rows.getOrNull(selectedRow)?.getOrNull(selectedCol)
    var keyTokenInput by remember(selectedRow, selectedCol, selectedToken) {
        mutableStateOf(selectedToken.orEmpty())
    }
    var fnMenuExpanded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val palette = rememberPreviewPalette()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 740.dp)
                .testTag("number-panel-editor-dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isNew) "新建数字面板" else "编辑数字面板",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "删除此数字面板",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it.take(32)) },
                    label = { Text("面板名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("number-panel-name-input"),
                )

                // 快速模板
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "套用模板",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NumberPanelLayouts.templates.forEach { (tplName, tpl) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    draft = draft.copy(
                                        rows = tpl.rows,
                                        widths = tpl.widths,
                                        name = if (draft.name.isBlank() || draft.name == "自定义数字") tplName else draft.name,
                                    )
                                    selectedRow = 0
                                    selectedCol = 0
                                },
                                label = { Text(tplName) },
                            )
                        }
                    }
                }

                // 实时交互网格预览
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
                        draft.rows.forEachIndexed { rIdx, row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                row.forEachIndexed { cIdx, token ->
                                    val chosen = rIdx == selectedRow && cIdx == selectedCol
                                    val isFn = token.startsWith("#")
                                    val bgColor = when {
                                        token == CustomFunctionKey.ENTER.token -> palette.accent
                                        isFn -> palette.special
                                        else -> palette.key
                                    }
                                    val fgColor = if (token == CustomFunctionKey.ENTER.token) Color.White else palette.text
                                    Box(
                                        modifier = Modifier
                                            .weight(draft.widthOf(token))
                                            .height(38.dp)
                                            .clip(RoundedCornerShape((palette.cornerDp * 0.7f).coerceAtLeast(4f).dp))
                                            .background(bgColor)
                                            .then(
                                                if (chosen) Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape((palette.cornerDp * 0.7f).coerceAtLeast(4f).dp),
                                                ) else Modifier,
                                            )
                                            .clickable {
                                                selectedRow = rIdx
                                                selectedCol = cIdx
                                            }
                                            .testTag("number-editor-cell:$rIdx:$cIdx"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = NumberPanelLayout.displayToken(token),
                                            fontSize = 12.sp,
                                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                            color = fgColor,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 当前选中格编辑控件
                if (selectedToken != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "选中按键（第 ${selectedRow + 1} 排第 ${selectedCol + 1} 个）：${NumberPanelLayout.displayToken(selectedToken)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = keyTokenInput,
                                    onValueChange = { next ->
                                        keyTokenInput = next
                                        if (next.trim().isNotEmpty()) {
                                            draft = draft.replaceKeyAt(selectedRow, selectedCol, next)
                                        }
                                    },
                                    label = { Text("字符 / token") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                Box {
                                    OutlinedButton(onClick = { fnMenuExpanded = true }) {
                                        Text("功能键 ▾")
                                    }
                                    DropdownMenu(
                                        expanded = fnMenuExpanded,
                                        onDismissRequest = { fnMenuExpanded = false },
                                        modifier = Modifier.heightIn(max = 260.dp),
                                    ) {
                                        NUMBER_FUNCTION_KEY_OPTIONS.forEach { fn ->
                                            DropdownMenuItem(
                                                text = { Text("${fn.label} (${fn.token})") },
                                                onClick = {
                                                    fnMenuExpanded = false
                                                    keyTokenInput = fn.token
                                                    draft = draft.replaceKeyAt(selectedRow, selectedCol, fn.token)
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            val currentWidth = draft.widthOf(selectedToken)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("键宽倍数：${"%.1f".format(currentWidth)}", style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { draft = draft.withWidth(selectedToken, currentWidth - 0.1f) },
                                        enabled = currentWidth > 0.5f,
                                    ) { Text("－") }
                                    OutlinedButton(
                                        onClick = { draft = draft.withWidth(selectedToken, currentWidth + 0.1f) },
                                        enabled = currentWidth < 3.0f,
                                    ) { Text("＋") }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val (next, pos) = draft.moveKey(selectedRow, selectedCol, 0, -1)
                                        draft = next
                                        selectedRow = pos.first
                                        selectedCol = pos.second
                                    },
                                    enabled = selectedCol > 0,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("左移")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val (next, pos) = draft.moveKey(selectedRow, selectedCol, 0, 1)
                                        draft = next
                                        selectedRow = pos.first
                                        selectedCol = pos.second
                                    },
                                    enabled = selectedCol < (draft.rows.getOrNull(selectedRow)?.lastIndex ?: 0),
                                ) {
                                    Text("右移")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val (next, pos) = draft.moveKey(selectedRow, selectedCol, -1, 0)
                                        draft = next
                                        selectedRow = pos.first
                                        selectedCol = pos.second
                                    },
                                    enabled = selectedRow > 0 && (draft.rows.getOrNull(selectedRow)?.size ?: 0) > 1,
                                ) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("上移")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val (next, pos) = draft.moveKey(selectedRow, selectedCol, 1, 0)
                                        draft = next
                                        selectedRow = pos.first
                                        selectedCol = pos.second
                                    },
                                    enabled = selectedRow < draft.rows.lastIndex && (draft.rows.getOrNull(selectedRow)?.size ?: 0) > 1,
                                ) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("下移")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = draft.insertKeyAt(selectedRow, selectedCol, "+")
                                        if (next !== draft) {
                                            draft = next
                                            selectedCol = (selectedCol + 1).coerceAtMost(draft.rows[selectedRow].lastIndex)
                                        }
                                    },
                                    enabled = (draft.rows.getOrNull(selectedRow)?.size ?: 0) < 10,
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("插入键")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val next = draft.removeKeyAt(selectedRow, selectedCol)
                                        draft = next
                                        selectedCol = selectedCol.coerceAtMost((draft.rows.getOrNull(selectedRow)?.size ?: 1) - 1)
                                    },
                                    enabled = (draft.rows.getOrNull(selectedRow)?.size ?: 0) > 1,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                ) {
                                    Text("删除此键")
                                }
                            }
                        }
                    }
                }

                // 排管理
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { draft = draft.addRow() },
                        enabled = draft.rows.size < 5,
                        modifier = Modifier.weight(1f),
                    ) { Text("+ 增加一排") }
                    OutlinedButton(
                        onClick = {
                            draft = draft.removeRow(selectedRow)
                            selectedRow = selectedRow.coerceAtMost(draft.rows.lastIndex)
                            selectedCol = selectedCol.coerceAtMost((draft.rows.getOrNull(selectedRow)?.size ?: 1) - 1)
                        },
                        enabled = draft.rows.size > 2,
                        modifier = Modifier.weight(1f),
                    ) { Text("- 删除当前排") }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!draft.valid()) {
                                Toast.makeText(context, "请填写有效面板名称并保证每排至少 1 个按键", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            NumberPanelLayouts.saveCustom(context, draft)
                            val saved = NumberPanelLayouts.find(context, draft.id) ?: draft
                            SettingsPreferences.setActiveNumberPanelId(context, saved.id)
                            onSaved(saved)
                        },
                        modifier = Modifier.testTag("number-panel-save-btn"),
                    ) {
                        Text("保存并启用")
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除数字面板") },
            text = { Text("确定要删除自定义数字面板「${draft.name}」吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        NumberPanelLayouts.deleteCustom(context, draft.id)
                        onDeleted(draft.id)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            },
        )
    }
}
