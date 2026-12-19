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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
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
import com.kingzcheung.xime.settings.NyaimeWorkspaceOrganizer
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

private enum class ConfigBrowserScope(val label: String) {
    WORKSPACE("NyaIME 目录"),
    RIME("Rime 引擎目录"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RimeFileBrowserContent(onBack: () -> Unit) {
    val context = LocalContext.current
    val filesRoot = remember { context.filesDir }
    val rimeRoot = remember { SchemaManager.getRimeDir(context) }
    var browserScope by remember { mutableStateOf(ConfigBrowserScope.WORKSPACE) }
    val rootDir = if (browserScope == ConfigBrowserScope.WORKSPACE) filesRoot else rimeRoot
    var currentDir by remember { mutableStateOf(filesRoot) }
    var searchQuery by remember { mutableStateOf("") }
    var quickFilter by remember { mutableStateOf(RimeFileQuickFilter.ALL) }
    var entries by remember { mutableStateOf(listOf<CategorizedRimeEntry>()) }
    var searchEntries by remember { mutableStateOf(listOf<CategorizedRimeEntry>()) }
    var viewingEntry by remember { mutableStateOf<CategorizedRimeEntry?>(null) }
    var showDeleteDialog by remember { mutableStateOf<File?>(null) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFileName by remember { mutableStateOf("") }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportMode by remember { mutableStateOf(ExportMode.CONFIG_ONLY) }
    var exportInProgress by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<ExportResult?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun toEntry(file: File): CategorizedRimeEntry {
        val rel = file.absolutePath.removePrefix(rootDir.absolutePath).trimStart('/', '\\').ifEmpty { file.name }
        val isDir = file.isDirectory
        val isUser = if (browserScope == ConfigBrowserScope.WORKSPACE) {
            NyaimeWorkspaceOrganizer.isUserEditableDir(filesRoot, file)
        } else {
            RimeFileClassifier.isUserCustom(file.name, rel)
        }
        return CategorizedRimeEntry(
            file = file,
            relativePath = rel,
            isDirectory = isDir,
            name = file.name,
            size = if (isDir) 0L else file.length(),
            lastModified = file.lastModified(),
            category = RimeFileClassifier.classify(file.name, isDir, rel),
            isUserCustom = isUser,
            diffState = if (browserScope == ConfigBrowserScope.RIME) {
                RimeFileClassifier.diffAgainstBundledAsset(context, rel, file)
            } else {
                RimeDefaultDiffState.UNKNOWN
            },
        )
    }

    // 列目录和逐个读文件大小放到 IO 线程：大目录（词库、build）在主线程读会卡住页面。
    fun refresh(syncFirst: Boolean = false) {
        val dir = currentDir
        val activeScope = browserScope
        scope.launch {
            entries = withContext(Dispatchers.IO) {
                if (syncFirst && activeScope == ConfigBrowserScope.WORKSPACE) {
                    runCatching { NyaimeWorkspaceOrganizer.syncWorkspace(context, filesRoot, rimeRoot) }
                }
                val children = if (activeScope == ConfigBrowserScope.WORKSPACE && dir.absolutePath == filesRoot.absolutePath) {
                    NyaimeWorkspaceOrganizer.workspaceTopFolders(filesRoot)
                } else {
                    dir.listFiles()?.toList().orEmpty()
                }
                children
                    .map(::toEntry)
                    .let { list ->
                        if (activeScope == ConfigBrowserScope.WORKSPACE && dir.absolutePath == filesRoot.absolutePath) list
                        else list.sortedWith(compareByDescending<CategorizedRimeEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
                    }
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
                    val children = if (browserScope == ConfigBrowserScope.WORKSPACE && dir.absolutePath == filesRoot.absolutePath) {
                        NyaimeWorkspaceOrganizer.workspaceTopFolders(filesRoot).toTypedArray()
                    } else {
                        dir.listFiles() ?: return
                    }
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

    LaunchedEffect(browserScope, currentDir) {
        refresh(syncFirst = currentDir.absolutePath == filesRoot.absolutePath)
    }

    val activeSource = if (searchQuery.isNotBlank()) searchEntries else entries
    val filteredEntries = remember(activeSource, quickFilter, searchQuery) {
        activeSource.filter { RimeFileClassifier.matchesFilter(it, quickFilter, searchQuery) }
    }

    SettingsSubPages(viewingEntry, onBack = { viewingEntry = null }) { targetEntry ->
        if (targetEntry != null) {
            val readOnlyDefault = browserScope == ConfigBrowserScope.WORKSPACE &&
                NyaimeWorkspaceOrganizer.isReadOnlyDefault(filesRoot, targetEntry.file)
            YamlEditor(
                file = targetEntry.file,
                relativePath = targetEntry.relativePath,
                readOnlyDefault = readOnlyDefault,
                filesRoot = filesRoot,
                onCopyDefaultToUser = { copiedFile ->
                    val rel = copiedFile.absolutePath.removePrefix(filesRoot.absolutePath).trimStart('/', '\\')
                    viewingEntry = toEntry(copiedFile).copy(relativePath = rel)
                    refresh()
                    com.kingzcheung.xime.ui.i18n.UiToast.makeText(
                        context,
                        "已复制到 user_config / user_dic，可自由编辑",
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onDeleted = {
                    viewingEntry = null
                    refresh()
                },
                onSaved = {
                    if (browserScope == ConfigBrowserScope.WORKSPACE &&
                        NyaimeWorkspaceOrganizer.isUserEditableDir(filesRoot, targetEntry.file)
                    ) {
                        val msg = NyaimeWorkspaceOrganizer.applyUserEdit(context, targetEntry.file, filesRoot, rimeRoot)
                        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    refresh()
                },
                onBack = { viewingEntry = null }
            )
        } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("配置文件", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val rel = if (currentDir == rootDir) "" else
                                currentDir.absolutePath.removePrefix(rootDir.absolutePath).replace('\\', '/')
                            if (rel.isNotEmpty()) {
                                Text(
                                    rel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                        if (browserScope == ConfigBrowserScope.WORKSPACE &&
                            NyaimeWorkspaceOrganizer.isUserEditableDir(filesRoot, currentDir) &&
                            currentDir.absolutePath != File(filesRoot, "user_config").absolutePath
                        ) {
                            IconButton(onClick = {
                                newFileName = ""
                                showNewFileDialog = true
                            }) {
                                Icon(Icons.Default.Add, contentDescription = "新建文件")
                            }
                        }
                        IconButton(onClick = { currentDir = rootDir }) {
                            Icon(Icons.Default.Home, contentDescription = "根目录")
                        }
                        IconButton(onClick = { refresh(syncFirst = true) }) {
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
                // 目录视图切换（NyaIME 结构化配置目录 / 原始 Rime 引擎目录）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ConfigBrowserScope.entries.forEach { tabScope ->
                        FilterChip(
                            selected = browserScope == tabScope,
                            onClick = {
                                if (browserScope != tabScope) {
                                    browserScope = tabScope
                                    currentDir = if (tabScope == ConfigBrowserScope.WORKSPACE) filesRoot else rimeRoot
                                    searchQuery = ""
                                }
                            },
                            label = { Text(tabScope.label) },
                            modifier = Modifier.testTag("browser-scope:${tabScope.name}"),
                        )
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
                        items(filteredEntries, key = { "raw:${it.file.absolutePath}" }) { entry ->
                            val folderNote = if (browserScope == ConfigBrowserScope.WORKSPACE && entry.isDirectory) {
                                NyaimeWorkspaceOrganizer.folderSubtitle(entry.relativePath)
                            } else ""
                            val allowDelete = browserScope != ConfigBrowserScope.WORKSPACE ||
                                NyaimeWorkspaceOrganizer.isUserEditableDir(filesRoot, entry.file)
                            FileEntryRow(
                                entry = entry,
                                folderSubtitle = folderNote,
                                allowDelete = allowDelete,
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

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("新建配置文件") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "将在 ${currentDir.name}/ 下新建文件（推荐 .yaml 或 .txt）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newFileName,
                        onValueChange = { newFileName = it },
                        singleLine = true,
                        label = { Text("文件名") },
                        placeholder = { Text("my_custom.yaml") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val cleaned = newFileName.trim().ifBlank { "custom_${System.currentTimeMillis()}.yaml" }
                        val safeName = if ('.' in cleaned) cleaned else "$cleaned.yaml"
                        val target = File(currentDir, safeName)
                        if (!target.exists()) {
                            val stub = if (safeName.endsWith(".yaml", ignoreCase = true)) {
                                "@name=\"${safeName.substringBeforeLast('.')}\"\n@version=\"1.0.261213\"\n@name_lang_zh=\"${safeName.substringBeforeLast('.')}\"\n\n"
                            } else ""
                            target.writeText(stub, Charsets.UTF_8)
                        }
                        showNewFileDialog = false
                        viewingEntry = toEntry(target)
                        refresh()
                    }
                ) { Text("创建并编辑") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("取消") }
            },
        )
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
    readOnlyDefault: Boolean = false,
    filesRoot: File? = null,
    onCopyDefaultToUser: (File) -> Unit = {},
    onDeleted: () -> Unit,
    onSaved: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val directlyEditable = remember(file.name, readOnlyDefault) {
        !readOnlyDefault && RimeFileClassifier.isDirectlyEditable(file.name)
    }
    var isEditing by remember(file, readOnlyDefault) { mutableStateOf(directlyEditable) }
    var isModified by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<CodeEditor?>(null) }
    var textLength by remember { mutableIntStateOf(0) }
    var findVisible by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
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
            if (keyboardConfig) {
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已保存，键盘已更新", Toast.LENGTH_SHORT).show()
            } else if (filesRoot == null || !NyaimeWorkspaceOrganizer.isUserEditableDir(filesRoot, file)) {
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已保存", Toast.LENGTH_SHORT).show()
            }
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

    val darkMode = com.kingzcheung.xime.settings.SettingsPreferences.getDarkMode(context)
    val isDark = when (darkMode) {
        1 -> true
        0 -> false
        else -> isSystemInDarkTheme()
    }
    val calmBgArgb = if (isDark) 0xFF1A1C1E.toInt() else 0xFFFAF9F6.toInt()
    val calmFgArgb = if (isDark) 0xFFDCE0E6.toInt() else 0xFF24292F.toInt()
    val calmGutterBgArgb = if (isDark) 0xFF202326.toInt() else 0xFFF3F1EC.toInt()
    val calmLineNumArgb = if (isDark) 0xFF8B949E.toInt() else 0xFF6E7781.toInt()
    val targetThemeName = if (isDark) "Dark" else "Light"

    val textmateReady = remember(targetThemeName) {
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
            themeReg.loadTheme(
                ThemeModel(
                    IThemeSource.fromInputStream(
                        FileProviderRegistry.getInstance().tryGetInputStream("textmate/themes/dark.json"),
                        "dark.json", null
                    ), "Dark"
                )
            )
            themeReg.setTheme(targetThemeName)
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
                    if (readOnlyDefault && filesRoot != null) {
                        TextButton(onClick = {
                            NyaimeWorkspaceOrganizer.copyDefaultToUser(filesRoot, file)?.let(onCopyDefaultToUser)
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("复制编辑")
                        }
                    } else if (isEditing && isModified) {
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
                    if (!readOnlyDefault && bundledDefault != null && (diffFromDefault == RimeDefaultDiffState.MODIFIED || isModified)) {
                        IconButton(onClick = { showResetConfirm = true }) {
                            Icon(
                                Icons.Default.RestartAlt,
                                contentDescription = "恢复默认",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(onClick = {
                        findVisible = !findVisible
                        if (!findVisible) {
                            findQuery = ""
                            runCatching { editor?.searcher?.stopSearch() }
                        }
                    }) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "搜索",
                            tint = if (findVisible) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!readOnlyDefault) {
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
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            if (findVisible) {
                EditorFindBar(
                    query = findQuery,
                    onQueryChange = { q ->
                        findQuery = q
                        val ed = editor
                        if (ed != null) {
                            if (q.isEmpty()) runCatching { ed.searcher.stopSearch() }
                            else runCatching {
                                ed.searcher.search(q, io.github.rosemoe.sora.widget.EditorSearcher.SearchOptions(true, false))
                            }
                        }
                    },
                    onPrevious = {
                        if (findQuery.isNotEmpty()) runCatching { editor?.searcher?.gotoPrevious() }
                    },
                    onNext = {
                        if (findQuery.isNotEmpty()) runCatching { editor?.searcher?.gotoNext() }
                    },
                    placeholder = "搜索文件内容…",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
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
                        runCatching {
                            colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.WHOLE_BACKGROUND, calmBgArgb)
                            colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.TEXT_NORMAL, calmFgArgb)
                            colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.LINE_NUMBER_BACKGROUND, calmGutterBgArgb)
                            colorScheme.setColor(io.github.rosemoe.sora.widget.schemes.EditorColorScheme.LINE_NUMBER, calmLineNumArgb)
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
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }
}

private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FileEntryRow(
    entry: CategorizedRimeEntry,
    folderSubtitle: String = "",
    allowDelete: Boolean = true,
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
                if (folderSubtitle.isNotBlank()) {
                    Text(
                        text = folderSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showRelativePath && entry.relativePath != entry.name) {
                    val parentDir = entry.relativePath.substringBeforeLast('/', "")
                    if (parentDir.isNotEmpty()) {
                        Text(
                            text = parentDir,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                    if (allowDelete) {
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
