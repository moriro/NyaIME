package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.selection.toggleable
import com.kingzcheung.xime.data.CustomSymbolTabs
import com.kingzcheung.xime.data.UnifiedSymbolCatalog
import com.kingzcheung.xime.data.UnifiedTabKind
import com.kingzcheung.xime.ui.i18n.Text

/**
 * 符号面板配置与分类编辑页：
 * - 上方实时「面板」预览
 * - 中间「编辑框」新建或修改符号标签方案
 * - 下方「符号tab」列表：[编辑icon] [显示icon] [排序拖动icon]
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SymbolPanelTabEditor(
    showPanelToggles: Boolean = false,
) {
    val context = LocalContext.current
    var customTabs by remember { mutableStateOf(CustomSymbolTabs.load(context)) }
    var tabOrder by remember { mutableStateOf(CustomSymbolTabs.loadTabOrder(context)) }
    var hiddenTabs by remember { mutableStateOf(CustomSymbolTabs.loadHiddenTabs(context)) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingBuiltinSourceId by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf(CustomSymbolTabs.TEMPLATE_CODE) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val allTabs = remember(customTabs, tabOrder) { UnifiedSymbolCatalog.allTabs(customTabs, tabOrder) }
    val customById = remember(customTabs) { customTabs.associateBy { it.id } }
    var previewTabId by remember(allTabs) { mutableStateOf(allTabs.firstOrNull { it.id !in hiddenTabs }?.id ?: allTabs.firstOrNull()?.id) }
    val previewTab = allTabs.firstOrNull { it.id == previewTabId } ?: allTabs.firstOrNull()

    var dragOrderIds by remember(allTabs) { mutableStateOf(allTabs.map { it.id }) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragAccumulatorPx by remember { mutableStateOf(0f) }
    val rowStepPx = with(LocalDensity.current) { 52.dp.toPx() }
    val orderedTabs = remember(allTabs, dragOrderIds) {
        val byId = allTabs.associateBy { it.id }
        dragOrderIds.mapNotNull { byId[it] } + allTabs.filter { it.id !in dragOrderIds }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("symbol-panel-editor"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. 「面板」实际预览
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("symbol-panel-preview-card"),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = previewTab?.title?.let { "面板 · $it" } ?: "符号面板",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (previewTab?.id in hiddenTabs) "已隐藏" else "可见",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (previewTab?.id in hiddenTabs) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
                val sampleItems = previewTab?.sections?.flatMap { it.items }?.take(18).orEmpty()
                if (sampleItems.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sampleItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = item.primary + if (item.variants.isNotEmpty()) "·" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        "当前分类（${previewTab?.title ?: "常用"}）包含动态内容或表情网格",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("返回", "，", "␣", "。", "⌫", "↵").forEachIndexed { i, lbl ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.weight(if (i == 2) 1.8f else 1f),
                        ) {
                            Box(Modifier.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 2. 「编辑框」
        Text(
            text = if (editingId != null) "编辑自定义符号标签（保存后生效）"
            else "编辑框：@title 名称，@icon 图标，@perline 每行数量，[标题] 子分类，每行用 ; 分隔主符号与长按变体",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = code,
            onValueChange = {
                code = it
                errorText = null
            },
            label = { Text("编辑框") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 132.dp, max = 220.dp)
                .testTag("symbol-panel-code-input"),
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily,
                fontSize = 12.sp,
            ),
            isError = errorText != null,
            supportingText = errorText?.let { msg -> { Text(msg) } },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val clip = cm?.primaryClip?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (clip.isNullOrBlank()) {
                        Toast.makeText(context, "剪贴板为空", Toast.LENGTH_SHORT).show()
                    } else {
                        code = clip
                        errorText = null
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("粘贴")
            }
            OutlinedButton(
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("CyIME symbol tab", code))
                    Toast.makeText(context, "已复制方案代码", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("复制")
            }
            Button(
                onClick = {
                    val targetId = editingId
                    val saved = if (targetId != null) {
                        CustomSymbolTabs.updateFromCode(context, targetId, code)
                    } else {
                        CustomSymbolTabs.addFromCode(context, code)
                    }
                    if (saved == null) {
                        errorText = "未解析到有效符号，请检查格式"
                    } else {
                        editingBuiltinSourceId?.let { srcId ->
                            val nextHidden = hiddenTabs + srcId
                            hiddenTabs = nextHidden
                            CustomSymbolTabs.saveHiddenTabs(context, nextHidden)
                        }
                        customTabs = CustomSymbolTabs.load(context)
                        previewTabId = saved.id
                        editingId = null
                        editingBuiltinSourceId = null
                        Toast.makeText(
                            context,
                            if (targetId != null) "已保存「${saved.title}」" else "已添加「${saved.title}」",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                modifier = Modifier.weight(1.3f),
            ) {
                Text(if (editingId != null) "保存修改" else "添加为新标签")
            }
        }
        if (editingId != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = {
                    editingId = null
                    editingBuiltinSourceId = null
                    code = CustomSymbolTabs.TEMPLATE_CODE
                    errorText = null
                }) {
                    Text("取消编辑，切回新建")
                }
                TextButton(onClick = {
                    editingId?.let { id ->
                        customTabs = CustomSymbolTabs.remove(context, id)
                        tabOrder = CustomSymbolTabs.loadTabOrder(context)
                        editingId = null
                        code = CustomSymbolTabs.TEMPLATE_CODE
                    }
                }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Text(" 删除此标签", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        HorizontalDivider()
        Text(
            text = "符号 tab（点击切换上方预览，右侧支持编辑 / 显示 / 拖动排序）",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            orderedTabs.forEach { tab ->
                val custom = customById[tab.id]
                val isHidden = tab.id in hiddenTabs
                val isDragging = draggingId == tab.id
                val visibleCount = orderedTabs.count { it.id !in hiddenTabs }
                val count = if (custom != null) custom.sections.sumOf { it.items.size }
                else if (tab.kind == UnifiedTabKind.SYMBOLS) tab.sections.sumOf { it.items.size }
                else 0
                val isSelectedPreview = previewTab?.id == tab.id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelectedPreview) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragAccumulatorPx.coerceIn(-rowStepPx * 0.45f, rowStepPx * 0.45f) else 0f
                        }
                        .clickable { previewTabId = tab.id },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val titleText = buildString {
                            if (tab.label.isNotEmpty() && tab.label != tab.title) append(tab.label).append("  ")
                            append(tab.title)
                            if (count > 0) append("（").append(count).append("）")
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelectedPreview) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // 1. 编辑 icon
                        if (custom != null || tab.sections.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (custom != null) {
                                        editingId = custom.id
                                        editingBuiltinSourceId = null
                                        code = CustomSymbolTabs.formatTabCode(custom.title, custom.icon, custom.sections, custom.perLine)
                                    } else {
                                        editingId = null
                                        editingBuiltinSourceId = tab.id
                                        code = CustomSymbolTabs.formatTabCode(tab.title, tab.label, tab.sections, 0)
                                    }
                                    errorText = null
                                    previewTabId = tab.id
                                },
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "编辑${tab.title}", modifier = Modifier.size(18.dp))
                            }
                        }
                        // 2. 显示 icon
                        IconButton(
                            onClick = {
                                if (!isHidden && visibleCount <= 1) {
                                    Toast.makeText(context, "至少保留 1 个显示的符号标签", Toast.LENGTH_SHORT).show()
                                } else {
                                    val nextHidden = if (isHidden) hiddenTabs - tab.id else hiddenTabs + tab.id
                                    hiddenTabs = nextHidden
                                    CustomSymbolTabs.saveHiddenTabs(context, nextHidden)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isHidden) "显示${tab.title}" else "隐藏${tab.title}",
                                tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        // 3. 排序拖动 icon
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .pointerInput(tab.id, orderedTabs) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggingId = tab.id
                                            dragAccumulatorPx = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumulatorPx += dragAmount
                                            val curIdx = dragOrderIds.indexOf(tab.id)
                                            if (curIdx >= 0) {
                                                if (dragAccumulatorPx > rowStepPx * 0.6f && curIdx < dragOrderIds.lastIndex) {
                                                    val next = dragOrderIds.toMutableList()
                                                    next.add(curIdx + 1, next.removeAt(curIdx))
                                                    dragOrderIds = next
                                                    dragAccumulatorPx -= rowStepPx
                                                } else if (dragAccumulatorPx < -rowStepPx * 0.6f && curIdx > 0) {
                                                    val next = dragOrderIds.toMutableList()
                                                    next.add(curIdx - 1, next.removeAt(curIdx))
                                                    dragOrderIds = next
                                                    dragAccumulatorPx += rowStepPx
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragAccumulatorPx = 0f
                                            tabOrder = dragOrderIds
                                            CustomSymbolTabs.saveTabOrder(context, dragOrderIds)
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragAccumulatorPx = 0f
                                            dragOrderIds = allTabs.map { it.id }
                                        },
                                    )
                                }
                                .testTag("symbol-tab-drag:${tab.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.DragHandle,
                                contentDescription = "拖动排序${tab.title}",
                                tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SymbolPanelToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    tag: String,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, colors = settingsSwitchColors())
    }
}

@Composable
internal fun CustomSymbolTabsSettingsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义符号分类") },
        text = {
            SymbolPanelTabEditor(showPanelToggles = false)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}
