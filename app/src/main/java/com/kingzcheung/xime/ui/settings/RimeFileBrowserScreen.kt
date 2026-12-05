package com.kingzcheung.xime.ui.settings

import android.graphics.Typeface
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.kingzcheung.xime.settings.CategorizedRimeEntry
import com.kingzcheung.xime.settings.ExportMode
import com.kingzcheung.xime.settings.ExportResult
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.RimeDefaultDiffState
import com.kingzcheung.xime.settings.RimeExportManager
import com.kingzcheung.xime.settings.RimeFileCategory
import com.kingzcheung.xime.settings.RimeFileClassifier
import com.kingzcheung.xime.settings.RimeFileQuickFilter
import com.kingzcheung.xime.settings.SchemaManager
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.component.Magnifier
import org.eclipse.tm4e.core.registry.IThemeSource
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FileEntry(
    val file: File,
    val isDirectory: Boolean,
    val name: String,
    val size: Long,
    val lastModified: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RimeFileBrowserContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val rootDir = remember { SchemaManager.getRimeDir(context) }
    var currentDir by remember { mutableStateOf(rootDir) }
    var categoryView by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf(RimeFileQuickFilter.ALL) }
    var collapsedCategories by remember { mutableStateOf(setOf(RimeFileCategory.SYSTEM_AND_CACHE)) }
    var entries by remember { mutableStateOf(listOf<CategorizedRimeEntry>()) }
    var searchEntries by remember { mutableStateOf(listOf<CategorizedRimeEntry>()) }
    var viewingEntry by remember { mutableStateOf<CategorizedRimeEntry?>(null) }
    var showDeleteDialog by remember { mutableStateOf<File?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportMode by remember { mutableStateOf(ExportMode.CONFIG_ONLY) }
    var exportInProgress by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<ExportResult?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun toEntry(file: File): CategorizedRimeEntry {
        val rel = file.absolutePath.removePrefix(rootDir.absolutePath).trimStart('/', '\\').ifEmpty { file.name }
        val isDir = file.isDirectory
        return CategorizedRimeEntry(
            file = file,
            relativePath = rel,
            isDirectory = isDir,
            name = file.name,
            size = if (isDir) 0L else file.length(),
            lastModified = file.lastModified(),
            category = RimeFileClassifier.classify(file.name, isDir, rel),
            isUserCustom = RimeFileClassifier.isUserCustom(file.name, rel),
            diffState = RimeFileClassifier.diffAgainstBundledAsset(context, rel, file),
        )
    }

    // 列目录和逐个读文件大小放到 IO 线程：大目录（词库、build）在主线程读会卡住页面。
    fun refresh() {
        val dir = currentDir
        scope.launch {
            entries = withContext(Dispatchers.IO) {
                dir.listFiles()
                    ?.map(::toEntry)
                    ?.sortedWith(compareByDescending<CategorizedRimeEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
                    ?: emptyList()
            }
        }
    }

    // 输入搜索词时在根目录递归扫描最多 2 层，便于跨目录快速定位配置或词库。
    LaunchedEffect(searchQuery, currentDir) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchEntries = emptyList()
        } else {
            val base = currentDir
            searchEntries = withContext(Dispatchers.IO) {
                val out = ArrayList<CategorizedRimeEntry>()
                fun walk(dir: File, depth: Int) {
                    val children = dir.listFiles() ?: return
                    for (child in children) {
                        if (out.size >= 400) return
                        val item = toEntry(child)
                        if (item.name.contains(q, ignoreCase = true) || item.relativePath.contains(q, ignoreCase = true)) {
                            out += item
                        }
                        if (child.isDirectory && depth < 2 && !child.name.endsWith(".userdb")) {
                            walk(child, depth + 1)
                        }
                    }
                }
                walk(base, 0)
                out.sortedWith(compareByDescending<CategorizedRimeEntry> { it.isUserCustom }.thenBy { it.relativePath.lowercase() })
            }
        }
    }

    fun deleteFile(file: File) {
        if (file.isDirectory) {
            file.deleteRecursively()
        } else {
            file.delete()
        }
        showDeleteDialog = null
        refresh()
        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已删除: ${file.name}", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(currentDir) { refresh() }

    val activeSource = if (searchQuery.isNotBlank()) searchEntries else entries
    val filteredEntries = remember(activeSource, quickFilter, searchQuery) {
        activeSource.filter { RimeFileClassifier.matchesFilter(it, quickFilter, searchQuery) }
    }
    val showCategorized = categoryView && currentDir == rootDir && searchQuery.isBlank()

    SettingsSubPages(viewingEntry, onBack = { viewingEntry = null }) { targetEntry ->
        if (targetEntry != null) {
            YamlEditor(
                file = targetEntry.file,
                relativePath = targetEntry.relativePath,
                onDeleted = {
                    viewingEntry = null
                    refresh()
                },
                onSaved = { refresh() },
                onBack = { viewingEntry = null }
            )
        } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Rime 配置文件", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val rel = if (currentDir == rootDir) {
                                if (categoryView) "分类视图（不改变实际目录）" else "原始目录 files/rime/"
                            } else {
                                currentDir.absolutePath.removePrefix(rootDir.absolutePath)
                            }
                            Text(rel, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    navigationIcon = {
                        if (currentDir == rootDir) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                            }
                        } else {
                            IconButton(onClick = { currentDir = currentDir.parentFile ?: rootDir }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "上级目录")
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                categoryView = !categoryView
                                if (categoryView) currentDir = rootDir
                            },
                            modifier = Modifier.testTag("rime-browser-view-toggle"),
                        ) {
                            Icon(
                                imageVector = if (categoryView) Icons.Default.FolderOpen else Icons.Default.Category,
                                contentDescription = if (categoryView) "切换原始目录" else "切换分类视图",
                            )
                        }
                        if (currentDir != rootDir) {
                            IconButton(onClick = { currentDir = rootDir }) {
                                Icon(Icons.Default.Home, contentDescription = "根目录")
                            }
                        }
                        IconButton(onClick = { refresh() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "刷新")
                        }
                        IconButton(onClick = { showExportDialog = true }) {
                            Icon(Icons.Default.IosShare, contentDescription = "导出")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                // 当前路径面包屑栏（直观展示物理目录层级，点击可跳回任意上级）
                val relSegments = remember(currentDir, rootDir) {
                    currentDir.absolutePath
                        .removePrefix(rootDir.absolutePath)
                        .trim('/', '\\')
                        .split('/', '\\')
                        .filter { it.isNotEmpty() }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("rime-current-path"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "files/rime",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { currentDir = rootDir },
                        )
                        var acc = rootDir
                        relSegments.forEach { seg ->
                            acc = File(acc, seg)
                            val targetDir = acc
                            Text("/", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = seg,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { currentDir = targetDir },
                            )
                        }
                        if (showCategorized && relSegments.isEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "· 分类视图",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                // 搜索框 + 快捷筛选标签
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("按文件名搜索 Rime 配置、方案或词库…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "清空搜索")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("rime-browser-search"),
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(RimeFileQuickFilter.entries, key = { it.name }) { filter ->
                        FilterChip(
                            selected = quickFilter == filter,
                            onClick = { quickFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("rime-filter:${filter.name}"),
                        )
                    }
                }

                if (filteredEntries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (searchQuery.isNotBlank() || quickFilter != RimeFileQuickFilter.ALL) "未找到匹配的文件" else "空目录",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    val onOpenEntry: (CategorizedRimeEntry) -> Unit = { entry ->
                        if (entry.isDirectory) {
                            currentDir = entry.file
                            searchQuery = ""
                        } else if (entry.name.endsWith(".bin") || entry.name.endsWith(".gram")) {
                            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "不支持打开二进制文件", Toast.LENGTH_SHORT).show()
                        } else {
                            viewingEntry = entry
                        }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.settingsGutterScroll(listState).fillMaxSize()
                    ) {
                        if (showCategorized) {
                            val grouped = RimeFileCategory.entries
                                .map { cat -> cat to filteredEntries.filter { it.category == cat } }
                                .filter { (_, list) -> list.isNotEmpty() }
                            grouped.forEach { (category, groupItems) ->
                                val isCollapsed = category in collapsedCategories && quickFilter == RimeFileQuickFilter.ALL
                                item(key = "cat-header:${category.name}") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                collapsedCategories = if (isCollapsed) {
                                                    collapsedCategories - category
                                                } else {
                                                    collapsedCategories + category
                                                }
                                            }
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .testTag("rime-cat:${category.name}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                "${category.label}（${groupItems.size}）",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                category.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                            contentDescription = if (isCollapsed) "展开" else "收起",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                                if (!isCollapsed) {
                                    items(groupItems, key = { "cat:${it.file.absolutePath}" }) { entry ->
                                        FileEntryRow(
                                            entry = entry,
                                            showRelativePath = false,
                                            onView = { onOpenEntry(entry) },
                                            onDelete = { showDeleteDialog = entry.file },
                                            onShare = { RimeExportManager.shareSingleFile(context, entry.file) },
                                        )
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 72.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredEntries, key = { "raw:${it.file.absolutePath}" }) { entry ->
                                FileEntryRow(
                                    entry = entry,
                                    showRelativePath = searchQuery.isNotBlank(),
                                    onView = { onOpenEntry(entry) },
                                    onDelete = { showDeleteDialog = entry.file },
                                    onShare = { RimeExportManager.shareSingleFile(context, entry.file) },
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 72.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    showDeleteDialog?.let { file ->
        val isDir = file.isDirectory
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text(if (isDir) "删除目录" else "删除文件") },
            text = { Text("确定删除「${file.name}」？${if (isDir) "\n目录内的所有内容将被删除。" else ""}") },
            confirmButton = {
                TextButton(onClick = { deleteFile(file) }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("取消")
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("导出 Rime 配置") },
            text = {
                Column {
                    Text("选择导出范围：")
                    Spacer(Modifier.height(12.dp))
                    ExportMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { exportMode = mode }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = exportMode == mode,
                                onClick = { exportMode = mode }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(mode.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (exportMode == ExportMode.CONFIG_ONLY)
                            "不含编译生成的文件"
                        else
                            "包含全部文件",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExportDialog = false
                        exportInProgress = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                RimeExportManager.exportArchive(context, exportMode)
                            }
                            exportInProgress = false
                            result.fold(
                                onSuccess = { exportResult ->
                                    snackbarHostState.showSnackbar(com.kingzcheung.xime.ui.i18n.UiTexts.text(context, "已保存到 Downloads/${exportResult.fileName}"))
                                },
                                onFailure = { error ->
                                    val kept = (error as? com.kingzcheung.xime.settings.ExportSaveException)?.kept
                                    if (kept != null) {
                                        // 没存进「下载」：说清楚，并让用户把留在应用里的备份包分享出去
                                        val action = snackbarHostState.showSnackbar(
                                            com.kingzcheung.xime.ui.i18n.UiTexts.text(context, "没能保存到「下载」文件夹，备份包已留在应用里"), actionLabel = com.kingzcheung.xime.ui.i18n.UiTexts.text(context, "分享"),
                                            duration = androidx.compose.material3.SnackbarDuration.Long)
                                        if (action == androidx.compose.material3.SnackbarResult.ActionPerformed)
                                            runCatching { RimeExportManager.shareSingleFile(context, kept) }
                                    } else snackbarHostState.showSnackbar(com.kingzcheung.xime.ui.i18n.UiTexts.text(context, "导出失败: ${error.message}"))
                                }
                            )
                        }
                    },
                    enabled = !exportInProgress
                ) {
                    Text(if (exportInProgress) "导出中..." else "开始导出")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExportDialog = false },
                    enabled = !exportInProgress
                ) {
                    Text("取消")
                }
            }
        )
    }

    if (exportInProgress) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("导出中") },
            text = { Text("正在打包 Rime 配置…") },
            confirmButton = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YamlEditor(
    file: File,
    relativePath: String,
    onDeleted: () -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val directlyEditable = remember(file.name) { RimeFileClassifier.isDirectlyEditable(file.name) }
    var isEditing by remember(file) { mutableStateOf(directlyEditable) }
    var isModified by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<CodeEditor?>(null) }
    var textLength by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val keyboardConfig = file.name == "xime.custom.yaml" || file.name == "xime.yaml"
    fun reloadKeyboardConfig() {
        if (!keyboardConfig) return
        val appContext = context.applicationContext
        Thread { runCatching { KeysConfigHelper.loadConfig(appContext) } }.start()
    }

    var savedContent by remember(file) {
        mutableStateOf(
            try {
                val text = file.readText(Charsets.UTF_8)
                if (text.startsWith('\uFEFF')) text.substring(1) else text
            } catch (_: Exception) {
                ""
            },
        )
    }
    val initialContent = savedContent
    val bundledDefault = remember(context, relativePath) {
        RimeFileClassifier.readBundledAssetText(context, relativePath)
    }
    var diffFromDefault by remember(savedContent, bundledDefault) {
        mutableStateOf(
            when {
                bundledDefault == null -> RimeDefaultDiffState.USER_ADDED
                savedContent == bundledDefault -> RimeDefaultDiffState.UNMODIFIED
                else -> RimeDefaultDiffState.MODIFIED
            },
        )
    }

    fun save() {
        val content = editor?.text?.toString() ?: return
        try {
            file.writeText(content, Charsets.UTF_8)
            savedContent = content
            isModified = false
            diffFromDefault = when {
                bundledDefault == null -> RimeDefaultDiffState.USER_ADDED
                content == bundledDefault -> RimeDefaultDiffState.UNMODIFIED
                else -> RimeDefaultDiffState.MODIFIED
            }
            reloadKeyboardConfig()
            onSaved()
            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, if (keyboardConfig) "已保存，键盘已更新" else "已保存", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "保存失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun restoreDefault() {
        val def = bundledDefault ?: return
        try {
            file.writeText(def, Charsets.UTF_8)
            savedContent = def
            editor?.setText(def)
            isModified = false
            diffFromDefault = RimeDefaultDiffState.UNMODIFIED
            reloadKeyboardConfig()
            onSaved()
            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已恢复默认配置", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "恢复失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除文件") },
            text = { Text("删除「${file.name}」？删除后不能恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    file.delete()
                    reloadKeyboardConfig()
                    com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已删除: ${file.name}", Toast.LENGTH_SHORT).show()
                    onDeleted()
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("恢复默认配置") },
            text = { Text("将「${file.name}」恢复为安装包内置默认内容并保存？当前修改将被覆盖。") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    restoreDefault()
                }) {
                    Text("恢复默认", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("取消") }
            },
        )
    }

    val isDark = isSystemInDarkTheme()
    val editorBgArgb = MaterialTheme.colorScheme.surfaceContainerLowest.toArgb()
    val editorFgArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val editorGutterBgArgb = MaterialTheme.colorScheme.surfaceContainerLow.toArgb()
    val editorLineNumArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

    val textmateReady = remember {
        try {
            val appCtx = context.applicationContext
            FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(appCtx.assets))
            val themeReg = ThemeRegistry.getInstance()
            themeReg.loadTheme(
                ThemeModel(
                    IThemeSource.fromInputStream(
                        FileProviderRegistry.getInstance().tryGetInputStream("textmate/themes/light.json"),
                        "light.json", null
                    ), "Light"
                )
            )
            themeReg.setTheme("Light")
            GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
            true
        } catch (_: Exception) {
            false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(file.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val sizeStr = formatSize(file.length())
                        val dateStr = dateFormat.format(Date(file.lastModified()))
                        val diffLabel = when {
                            isModified -> " · 未保存"
                            diffFromDefault == RimeDefaultDiffState.MODIFIED -> " · 相对默认已更改"
                            diffFromDefault == RimeDefaultDiffState.UNMODIFIED -> " · 默认"
                            diffFromDefault == RimeDefaultDiffState.USER_ADDED -> " · 新增文件"
                            else -> ""
                        }
                        Text(
                            "$sizeStr · $dateStr$diffLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                isModified -> MaterialTheme.colorScheme.error
                                diffFromDefault == RimeDefaultDiffState.MODIFIED -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (isEditing && isModified) {
                        IconButton(onClick = { save() }) {
                            Icon(Icons.Default.Check, contentDescription = "保存",
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    } else if (isEditing && directlyEditable) {
                        IconButton(onClick = { save() }) {
                            Icon(Icons.Default.Check, contentDescription = "保存",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (bundledDefault != null && (diffFromDefault == RimeDefaultDiffState.MODIFIED || isModified)) {
                        IconButton(onClick = { showResetConfirm = true }) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = "恢复默认",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(onClick = {
                        isEditing = !isEditing
                        editor?.editable = isEditing
                    }) {
                        Icon(
                            if (isEditing) Icons.Default.Visibility else Icons.Default.Edit,
                            contentDescription = if (isEditing) "只读预览" else "编辑",
                            tint = if (isEditing) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            AndroidView(
                factory = { ctx ->
                    CodeEditor(ctx).apply {
                        editable = isEditing
                        typefaceText = Typeface.MONOSPACE
                        setText(initialContent)
                        setTextSize(12f)
                        tabWidth = 4
                        isLineNumberEnabled = true
                        isWordwrap = false
                        isHighlightCurrentLine = false
                        nonPrintablePaintingFlags = 0
                        getComponent(Magnifier::class.java).setEnabled(false)

                        if (textmateReady && (file.name.endsWith(".yaml", true) || file.name.endsWith(".yml", true))) {
                            runCatching {
                                colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance())
                                setEditorLanguage(TextMateLanguage.create("source.yaml", false))
                            }
                        }
                        if (isDark) {
                            runCatching {
                                colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.WHOLE_BACKGROUND, editorBgArgb)
                                colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.TEXT_NORMAL, editorFgArgb)
                                colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.LINE_NUMBER_BACKGROUND, editorGutterBgArgb)
                                colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.LINE_NUMBER, editorLineNumArgb)
                            }
                        }

                        subscribeEvent(ContentChangeEvent::class.java) { _, _ ->
                            val nowText = text.toString()
                            textLength = nowText.length
                            isModified = nowText != initialContent
                            if (bundledDefault != null) {
                                diffFromDefault = if (nowText == bundledDefault) {
                                    RimeDefaultDiffState.UNMODIFIED
                                } else {
                                    RimeDefaultDiffState.MODIFIED
                                }
                            }
                        }

                        editor = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FileEntryRow(
    entry: CategorizedRimeEntry,
    showRelativePath: Boolean = false,
    onView: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit = {},
) {
    val badge = RimeFileClassifier.badgeFor(entry)
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onView),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(
                        if (entry.isDirectory) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                    contentDescription = null,
                    tint = if (entry.isDirectory) MaterialTheme.colorScheme.onPrimaryContainer
                           else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        headlineContent = {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = Int.MAX_VALUE,
                softWrap = true,
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (showRelativePath && entry.relativePath != entry.name) {
                    Text(
                        text = entry.relativePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (badge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (entry.isUserCustom) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isUserCustom) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    if (!entry.isDirectory && entry.diffState != RimeDefaultDiffState.UNKNOWN) {
                        val isMod = entry.diffState == RimeDefaultDiffState.MODIFIED
                        val isAdded = entry.diffState == RimeDefaultDiffState.USER_ADDED
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when {
                                isMod -> MaterialTheme.colorScheme.tertiaryContainer
                                isAdded -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Text(
                                text = entry.diffState.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isMod -> MaterialTheme.colorScheme.onTertiaryContainer
                                    isAdded -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                    val metaText = buildString {
                        if (!entry.isDirectory && entry.size > 0) append(formatSize(entry.size)).append(" · ")
                        append(dateFormat.format(Date(entry.lastModified)))
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        trailingContent = {
            if (!entry.isDirectory) {
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "分享",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    )
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> "%.1f MB".format(bytes.toDouble() / (1024 * 1024))
    }
}
