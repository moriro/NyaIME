package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
    onDraggingChange: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val tabsRevision = CustomSymbolTabs.revision
    var customTabs by remember { mutableStateOf(CustomSymbolTabs.load(context)) }
    var tabOrder by remember { mutableStateOf(CustomSymbolTabs.loadTabOrder(context)) }
    var hiddenTabs by remember { mutableStateOf(CustomSymbolTabs.loadHiddenTabs(context)) }
    var editorDialogOpen by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf(CustomSymbolTabs.TEMPLATE_CODE) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showPresetsDialog by remember { mutableStateOf(false) }

    val allTabs = remember(customTabs, tabOrder) { UnifiedSymbolCatalog.allTabs(customTabs, tabOrder) }
    val customById = remember(customTabs) { customTabs.associateBy { it.id } }
    var previewTabId by remember { mutableStateOf(allTabs.firstOrNull { it.id !in hiddenTabs }?.id ?: allTabs.firstOrNull()?.id) }
    val previewTab = allTabs.firstOrNull { it.id == previewTabId } ?: allTabs.firstOrNull()

    var dragOrderIds by remember { mutableStateOf(allTabs.map { it.id }) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(allTabs) {
        if (draggingId == null) {
            dragOrderIds = allTabs.map { it.id }
            if (previewTabId == null || allTabs.none { it.id == previewTabId }) {
                previewTabId = allTabs.firstOrNull { it.id !in hiddenTabs }?.id ?: allTabs.firstOrNull()?.id
            }
        }
    }
    LaunchedEffect(tabsRevision) {
        if (draggingId == null) {
            customTabs = CustomSymbolTabs.load(context)
            tabOrder = CustomSymbolTabs.loadTabOrder(context)
            hiddenTabs = CustomSymbolTabs.loadHiddenTabs(context)
        }
    }
    var dragTranslationY by remember { mutableFloatStateOf(0f) }
    val rowBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var listCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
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
        val previewPalette = rememberPreviewPalette()
        val keyCornerDp = (previewPalette.cornerDp * 0.7f).coerceAtLeast(3f).dp
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = previewPalette.bg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("symbol-panel-preview-card"),
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = previewTab?.title?.let { "面板 · $it" } ?: "符号面板",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = previewPalette.text,
                    )
                    Text(
                        text = if (previewTab?.id in hiddenTabs) "已隐藏" else "可见",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (previewTab?.id in hiddenTabs) MaterialTheme.colorScheme.error else previewPalette.accent,
                    )
                }
                val sampleItems = previewTab?.sections?.flatMap { it.items }?.take(18).orEmpty()
                if (sampleItems.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        sampleItems.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(keyCornerDp))
                                    .background(previewPalette.key)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.primary + if (item.variants.isNotEmpty()) "·" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = previewPalette.text,
                                    fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.keyFontFamily,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "当前分类（${previewTab?.title ?: "常用"}）包含动态内容或表情网格",
                        style = MaterialTheme.typography.bodySmall,
                        color = previewPalette.text.copy(alpha = 0.72f),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("返回", "，", "␣", "。", "⌫", "↵").forEachIndexed { i, lbl ->
                        Box(
                            modifier = Modifier
                                .weight(if (i == 2) 1.8f else 1f)
                                .clip(RoundedCornerShape(keyCornerDp))
                                .background(if (i == 5) previewPalette.accent else previewPalette.special)
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (i == 5) Color.White else previewPalette.text,
                            )
                        }
                    }
                }
            }
        }

        // 2. 操作按钮：[新建] [预设]（点击进入编号搜索弹窗编辑，不在列表上方占屏）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    editingId = null
                    code = CustomSymbolTabs.TEMPLATE_CODE
                    errorText = null
                    editorDialogOpen = true
                },
                modifier = Modifier.testTag("symbol-tab-new-btn"),
            ) {
                Text("新建")
            }
            OutlinedButton(
                onClick = { showPresetsDialog = true },
                modifier = Modifier.testTag("symbol-tab-presets-btn"),
            ) {
                Text("预设")
            }
        }

        HorizontalDivider()
        Text(
            text = "符号 tab（点击切换上方预览，右侧支持删除/重置 · 编辑 · 显示 · 拖动排序）",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.onGloballyPositioned { listCoords = it },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val latestOrder by rememberUpdatedState(dragOrderIds)
            val latestAllTabs by rememberUpdatedState(allTabs)
            val latestOnDraggingChange by rememberUpdatedState(onDraggingChange)
            orderedTabs.forEach { tab ->
                key(tab.id) {
                    val custom = customById[tab.id]
                    val isBuiltIn = UnifiedSymbolCatalog.isBuiltInId(tab.id)
                    val isModifiedBuiltIn = isBuiltIn && custom != null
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
                        shadowElevation = if (isDragging) 4.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .onGloballyPositioned { coords ->
                                if (coords.size.height > 0) {
                                    rowBounds[tab.id] = coords.positionInParent().y to coords.size.height.toFloat()
                                }
                            }
                            .graphicsLayer {
                                translationY = if (isDragging) dragTranslationY else 0f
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
                                if (isModifiedBuiltIn) append(" · 已修改")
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
                            // 1. 删除（自定义） / 重置（预制）icon
                            if (isBuiltIn) {
                                IconButton(
                                    enabled = isModifiedBuiltIn,
                                    onClick = {
                                        customTabs = CustomSymbolTabs.resetBuiltIn(context, tab.id)
                                        hiddenTabs = CustomSymbolTabs.loadHiddenTabs(context)
                                        if (editingId == tab.id) {
                                            editingId = null
                                            code = CustomSymbolTabs.TEMPLATE_CODE
                                            editorDialogOpen = false
                                        }
                                        Toast.makeText(context, "已重置「${tab.title}」为默认", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "重置${tab.title}",
                                        tint = if (isModifiedBuiltIn) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        customTabs = CustomSymbolTabs.remove(context, tab.id)
                                        tabOrder = CustomSymbolTabs.loadTabOrder(context)
                                        if (editingId == tab.id) {
                                            editingId = null
                                            editorDialogOpen = false
                                        }
                                        Toast.makeText(context, "已删除「${tab.title}」", Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "删除${tab.title}",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            // 2. 编辑 icon（弹窗使用 NumberedSearchableEditor）
                            IconButton(
                                onClick = {
                                    editingId = tab.id
                                    code = UnifiedSymbolCatalog.exportTabCode(tab)
                                    errorText = null
                                    previewTabId = tab.id
                                    editorDialogOpen = true
                                },
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "编辑${tab.title}", modifier = Modifier.size(18.dp))
                            }
                            // 3. 显示 icon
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
                            // 4. 排序拖动 icon：在父级 Column 静态坐标系下计算位移，互换槽位时不发生跳变
                            var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .onGloballyPositioned { handleCoords = it }
                                    .pointerInput(tab.id) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                            val listC = listCoords?.takeIf { it.isAttached }
                                            val handleC = handleCoords?.takeIf { it.isAttached }
                                            val initialBounds = rowBounds[tab.id]
                                            if (listC == null || handleC == null || initialBounds == null) return@awaitEachGesture
                                            down.consume()
                                            val startFingerY = listC.localPositionOf(handleC, down.position).y
                                            val grabOffsetInRow = startFingerY - initialBounds.first
                                            val draggedHeight = initialBounds.second
                                            val startOrder = latestOrder.toList()
                                            val workingOrder = startOrder.toMutableList()
                                            var moved = false
                                            var committed = false
                                            fun commitIfNeeded() {
                                                if (!committed && moved && workingOrder != startOrder) {
                                                    committed = true
                                                    val finalOrder = workingOrder.toList()
                                                    tabOrder = finalOrder
                                                    CustomSymbolTabs.saveTabOrder(context, finalOrder)
                                                }
                                            }
                                            draggingId = tab.id
                                            dragTranslationY = 0f
                                            latestOnDraggingChange(true)
                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        commitIfNeeded()
                                                        break
                                                    }
                                                    change.consume()
                                                    val lc = listCoords?.takeIf { it.isAttached } ?: continue
                                                    val hc = handleCoords?.takeIf { it.isAttached } ?: continue
                                                    val fingerY = lc.localPositionOf(hc, change.position).y
                                                    val desiredTop = fingerY - grabOffsetInRow
                                                    val currentBounds = rowBounds[tab.id] ?: initialBounds
                                                    val currentLayoutTop = currentBounds.first
                                                    dragTranslationY = desiredTop - currentLayoutTop
                                                    val desiredCenter = desiredTop + draggedHeight / 2f
                                                    val curIdx = workingOrder.indexOf(tab.id)
                                                    if (curIdx >= 0) {
                                                        val nextId = workingOrder.getOrNull(curIdx + 1)
                                                        val nextBounds = nextId?.let { rowBounds[it] }
                                                        val prevId = workingOrder.getOrNull(curIdx - 1)
                                                        val prevBounds = prevId?.let { rowBounds[it] }
                                                        if (nextId != null && nextBounds != null &&
                                                            nextBounds.first > currentBounds.first &&
                                                            desiredCenter > nextBounds.first + nextBounds.second * 0.5f
                                                        ) {
                                                            workingOrder.add(curIdx + 1, workingOrder.removeAt(curIdx))
                                                            moved = true
                                                            dragOrderIds = workingOrder.toList()
                                                        } else if (prevId != null && prevBounds != null &&
                                                            prevBounds.first < currentBounds.first &&
                                                            desiredCenter < prevBounds.first + prevBounds.second * 0.5f
                                                        ) {
                                                            workingOrder.add(curIdx - 1, workingOrder.removeAt(curIdx))
                                                            moved = true
                                                            dragOrderIds = workingOrder.toList()
                                                        }
                                                    }
                                                }
                                            } finally {
                                                commitIfNeeded()
                                                draggingId = null
                                                dragTranslationY = 0f
                                                latestOnDraggingChange(false)
                                            }
                                        }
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
        }
        Spacer(Modifier.height(4.dp))

        if (editorDialogOpen) {
            AlertDialog(
                onDismissRequest = { editorDialogOpen = false },
                title = { Text(if (editingId != null) "编辑符号标签" else "新建符号标签") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "@title 名称，@icon 图标，@perline 每行数量，[标题] 子分类，每行用 ; 分隔主符号与长按变体",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NumberedSearchableEditor(
                            text = code,
                            onTextChange = {
                                code = it
                                errorText = null
                            },
                            editable = true,
                            isYaml = false,
                            placeholderQuery = "搜索符号或分类标题…",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .testTag("symbol-panel-code-input"),
                        )
                        errorText?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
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
                            ) { Text("粘贴") }
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("NyaIME symbol tab", code))
                                    Toast.makeText(context, "已复制方案代码", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("复制") }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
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
                                customTabs = CustomSymbolTabs.load(context)
                                previewTabId = saved.id
                                editorDialogOpen = false
                                editingId = null
                                code = CustomSymbolTabs.TEMPLATE_CODE
                                Toast.makeText(
                                    context,
                                    if (targetId != null) "已保存「${saved.title}」" else "已添加「${saved.title}」",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    ) { Text(if (editingId != null) "保存" else "添加") }
                },
                dismissButton = {
                    TextButton(onClick = { editorDialogOpen = false }) { Text("取消") }
                },
            )
        }

        if (showPresetsDialog) {
            AlertDialog(
                onDismissRequest = { showPresetsDialog = false },
                title = { Text("符号面板预设") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                UnifiedSymbolCatalog.builtInIds.forEach { builtInId ->
                                    CustomSymbolTabs.resetBuiltIn(context, builtInId)
                                }
                                CustomSymbolTabs.saveTabOrder(context, UnifiedSymbolCatalog.builtInTabs.map { it.id })
                                CustomSymbolTabs.saveHiddenTabs(context, emptySet())
                                customTabs = CustomSymbolTabs.load(context)
                                tabOrder = CustomSymbolTabs.loadTabOrder(context)
                                hiddenTabs = CustomSymbolTabs.loadHiddenTabs(context)
                                showPresetsDialog = false
                                Toast.makeText(context, "已恢复符号面板默认标签", Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("恢复全部预制分类为默认", style = MaterialTheme.typography.titleSmall)
                                Text("还原预制分类顺序、显示状态与符号内容", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().clickable {
                                showPresetsDialog = false
                                editingId = null
                                code = CustomSymbolTabs.TEMPLATE_CODE
                                errorText = null
                                editorDialogOpen = true
                            },
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("从模板新建自定义标签", style = MaterialTheme.typography.titleSmall)
                                Text("打开带行号的代码模板，添加常用分组与长按变体", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPresetsDialog = false }) { Text("关闭") }
                },
            )
        }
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
