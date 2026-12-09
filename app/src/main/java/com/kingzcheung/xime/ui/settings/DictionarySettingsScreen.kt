package com.kingzcheung.xime.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kingzcheung.xime.ui.menubar.dragOrderItem
import com.kingzcheung.xime.ui.menubar.rememberDragOrder
import com.kingzcheung.xime.ui.menubar.reorderOnDragHandle
import com.kingzcheung.xime.viewmodel.CustomPhraseUiState
import com.kingzcheung.xime.viewmodel.CustomPhraseViewModel
import com.kingzcheung.xime.viewmodel.MAX_PHRASE_PLACE
import com.kingzcheung.xime.viewmodel.phrasePlace
import kotlinx.coroutines.launch

/**
 * 词库：我的短语（打编码出固定短语）、导入词库（下载/导入、开关、删除）、删掉的候选（旧版本藏起来的词）、
 * 查词（一个词在内置词库、导入词库、我的短语里有没有，编码是什么）。四个标签同一种排法：顶部一个输入框，
 * 下面一行一条，连成和其他设置页一样的卡片（SettingsGroupRow），不放说明段落。短语对所有键盘通用。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionarySettingsContent(
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onCellDictionaries: () -> Unit = {},
    onContribute: () -> Unit = {},
    initialTab: Int = 0,
) {
    var selectedDictTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val customPhraseVM: CustomPhraseViewModel = viewModel(key = "dict_custom_phrase")
    val customPhraseState by customPhraseVM.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { customPhraseVM.loadShared() }
    var extraSheet by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = extraSheet != null) { extraSheet = null }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text("词库") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            if (extraSheet == "phrases") {
                FloatingActionButton(
                    onClick = { customPhraseVM.showAddDialog() },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "添加短语", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = selectedDictTab, containerColor = MaterialTheme.colorScheme.surface) {
                listOf("自学习", "自定义", "查词").forEachIndexed { index, title ->
                    Tab(selected = selectedDictTab == index, onClick = { extraSheet = null; selectedDictTab = index }) {
                        Box(Modifier.height(48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                            Text(title, maxLines = 1, softWrap = false, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
            when (extraSheet) {
                "phrases" -> CustomPhraseTabContent(viewModel = customPhraseVM, uiState = customPhraseState)
                "hotstrings" -> LuaHotstringsTabContent()
                "suppressed" -> T9SuppressionPanel()
                else -> when (selectedDictTab) {
                    0 -> SelfLearningTabContent(
                        onOpenSuppressed = { extraSheet = "suppressed" },
                    )
                    1 -> CustomDictionariesTabContent(
                        onOpenPhrases = { extraSheet = "phrases" },
                        onOpenHotstrings = { extraSheet = "hotstrings" },
                    )
                    else -> DictionaryLookupPanel()
                }
            }
        }
    }
}

@Composable
private fun SelfLearningTabContent(
    onOpenSuppressed: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val toggles = com.kingzcheung.xime.ui.keyboard.rememberQuickToggleStates()
    var unlearnRejected by remember {
        mutableStateOf(com.kingzcheung.xime.settings.SettingsPreferences.isUnlearnRejectedCommit(context))
    }
    var minLearnCount by remember {
        mutableIntStateOf(
            if (com.kingzcheung.xime.settings.SettingsPreferences.isMinLearnCountEnabled(context)) {
                com.kingzcheung.xime.settings.SettingsPreferences.getMinLearnCount(context).coerceIn(2, 10)
            } else 1
        )
    }
    var lockWordOrder by remember {
        mutableStateOf(com.kingzcheung.xime.settings.SettingsPreferences.isLockWordOrder(context))
    }
    var showLearnedMark by remember {
        mutableStateOf(com.kingzcheung.xime.settings.SettingsPreferences.showLearnedMark(context))
    }
    var query by remember { mutableStateOf("") }
    var words by remember { mutableStateOf<List<com.kingzcheung.xime.settings.DictEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var statusMsg by remember { mutableStateOf("") }

    fun reload() {
        loading = true
        scope.launch {
            val res = com.kingzcheung.xime.settings.LearnedWordsManager.loadLearnedWords(context)
            loading = false
            res.onSuccess { words = it }
                .onFailure { statusMsg = "读取自学习词条失败：${it.message}" }
        }
    }
    LaunchedEffect(Unit) { reload() }

    val filtered = remember(words, query) {
        val q = query.trim()
        if (q.isEmpty()) words.take(200)
        else words.filter { it.word.contains(q, ignoreCase = true) || it.code.contains(q, ignoreCase = true) }.take(200)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "learn-options") {
            SettingsSection(title = "自学习选项", searchKey = "自学习") {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalCheckboxRow(
                        options = listOf(
                            HorizontalCheckboxOption("incognito", "无痕模式", checked = toggles.incognito, searchAnchor = "无痕模式", testTag = "dict-incognito"),
                            HorizontalCheckboxOption(
                                "skip_del",
                                "删掉刚打的词不学习",
                                checked = unlearnRejected,
                                enabled = !toggles.incognito,
                                searchAnchor = "删掉刚打的词不学习",
                                testTag = "dict-skip-deleted",
                            ),
                            HorizontalCheckboxOption(
                                "lock_order",
                                "固定词序",
                                checked = lockWordOrder,
                                enabled = !toggles.incognito,
                                searchAnchor = "固定词序",
                                testTag = "dict-lock-order",
                            ),
                            HorizontalCheckboxOption(
                                "learned_mark",
                                "显示自学习角标",
                                checked = showLearnedMark,
                                searchAnchor = "显示自学习角标",
                                testTag = "dict-learned-mark",
                            ),
                        ),
                        onToggle = { id, on ->
                            when (id) {
                                "incognito" -> com.kingzcheung.xime.settings.SettingsPreferences.setIncognito(context, on)
                                "skip_del" -> {
                                    unlearnRejected = on
                                    com.kingzcheung.xime.settings.SettingsPreferences.setUnlearnRejectedCommit(context, on)
                                }
                                "lock_order" -> {
                                    lockWordOrder = on
                                    com.kingzcheung.xime.settings.SettingsPreferences.setLockWordOrder(context, on)
                                }
                                "learned_mark" -> {
                                    showLearnedMark = on
                                    com.kingzcheung.xime.settings.SettingsPreferences.setShowLearnedMark(context, on)
                                }
                            }
                        },
                    )
                    if (toggles.incognito) {
                        Text(
                            "无痕模式已开启：不会记录新词或调整词序（与「删掉刚打的词不学习」「固定词序」互斥）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("自学习最少输入次数", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (minLearnCount <= 1) "1 次（每次都学）" else "$minLearnCount 次",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = minLearnCount.toFloat(),
                        onValueChange = { raw ->
                            val c = kotlin.math.round(raw).toInt().coerceIn(1, 10)
                            minLearnCount = c
                            if (c <= 1) {
                                com.kingzcheung.xime.settings.SettingsPreferences.setMinLearnCountEnabled(context, false)
                            } else {
                                com.kingzcheung.xime.settings.SettingsPreferences.setMinLearnCountEnabled(context, true)
                                com.kingzcheung.xime.settings.SettingsPreferences.setMinLearnCount(context, c)
                            }
                        },
                        enabled = !toggles.incognito,
                        valueRange = 1f..10f,
                        steps = 8,
                        modifier = Modifier.settingsSearchAnchor("输入少于x次的不学习"),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = onOpenSuppressed) { Text("管理隐藏/删掉的候选 ›") }
                        TextButton(onClick = ::reload) { Text("刷新词表") }
                    }
                }
            }
        }
        item(key = "learn-search") {
            DictionarySearchField(query, { query = it }, "筛选已学习的词或编码", Modifier.fillMaxWidth())
        }
        if (statusMsg.isNotEmpty()) {
            item { Text(statusMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
        item(key = "learn-header") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("词", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.4f))
                Text("编码", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1.2f))
                Text("频率", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(52.dp))
                Spacer(Modifier.width(40.dp))
            }
        }
        when {
            loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            filtered.isEmpty() -> item {
                DictionaryEmptyLine("暂无匹配的自学习词条")
            }
            else -> itemsIndexed(filtered, key = { i, e -> "${e.word}_${e.code}_$i" }) { row, entry ->
                SettingsGroupRow(row, filtered.size) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(entry.word, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
                        Text(entry.code, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.2f))
                        Text("${entry.weight ?: 0}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(52.dp))
                        IconButton(onClick = {
                            scope.launch {
                                com.kingzcheung.xime.settings.LearnedWordsManager.deleteLearnedWord(context, entry)
                                words = words.filterNot { it.word == entry.word && it.code == entry.code }
                            }
                        }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "忘记${entry.word}", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomDictionariesTabContent(
    onOpenPhrases: () -> Unit,
    onOpenHotstrings: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val model: com.kingzcheung.xime.viewmodel.CellDictionaryViewModel = viewModel()
    val state by model.uiState.collectAsStateWithLifecycle()
    val importer = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(model::import) }
    var showExport by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<Pair<String?, com.kingzcheung.xime.settings.DictionaryExport.Format>?>(null) }
    val exporter = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val job = pendingExport
        pendingExport = null
        if (uri != null && job != null) model.export(uri, job.first, job.second)
    }
    var browserDict by remember { mutableStateOf<com.kingzcheung.xime.settings.InstalledCellDictionary?>(null) }
    var browserQuery by remember { mutableStateOf("") }
    var browserTotalMatches by remember { mutableIntStateOf(0) }
    var browserLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var browserLoading by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editBodyText by remember { mutableStateOf("") }
    var editTruncated by remember { mutableStateOf(false) }

    val sortedInstalled = remember(state.dictionaries.installed) {
        state.dictionaries.installed.sortedBy { it.priority }
    }
    val dragOrder = rememberDragOrder(sortedInstalled.map { it.id }) { reordered ->
        model.reorder(reordered)
    }
    val byId = remember(sortedInstalled) { sortedInstalled.associateBy { it.id } }
    val displayInstalled = remember(dragOrder.order, sortedInstalled) {
        dragOrder.order.mapNotNull { byId[it] } + sortedInstalled.filter { it.id !in dragOrder.order }
    }
    val schemas = remember(context) { com.kingzcheung.xime.settings.SchemaManager.discoverSchemas(context) }

    LaunchedEffect(browserDict?.id, browserQuery) {
        val target = browserDict ?: return@LaunchedEffect
        browserLoading = true
        val (total, lines) = model.loadDictionaryLines(target.id, browserQuery, limit = 500)
        browserTotalMatches = total
        browserLines = lines
        browserLoading = false
    }

    LazyColumn(
        state = dragOrder.list,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "custom-jump-note") {
            SettingsNote("下载更多在线分类词库请前往「插件 › 词库」", jumps = listOf("插件 › 词库"))
        }
        item(key = "custom-actions") {
            SettingsSection(title = "格式与导入导出") {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { uriHandler.openUri("https://github.com/studyzy/imewlconverter") } },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("格式转换器")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { importer.launch(arrayOf("*/*")) },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("导入") }
                        OutlinedButton(
                            onClick = { showExport = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("导出") }
                    }
                    if (state.dictionaries.pending) {
                        Button(
                            onClick = model::apply,
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("应用更改到输入法引擎") }
                    }
                    state.message?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        item(key = "custom-list-title") {
            SettingsGroupTitle("已安装词库（按优先级排列）")
        }
        if (displayInstalled.isEmpty()) {
            item { DictionaryEmptyLine("还没有已安装或导入的词库") }
        } else {
            itemsIndexed(displayInstalled, key = { _, d -> d.id }) { idx, dict ->
                val isNetwork = dict.sourceUrl.isNotBlank() || dict.id.startsWith("sogou_") || dict.id.startsWith("builtin_")
                val isLocal = !isNetwork
                val isDragging = dragOrder.dragging == dict.id
                var scopeMenuOpen by remember { mutableStateOf(false) }
                val scopeLabel = when {
                    dict.scope == "all" -> "全部(all)"
                    dict.scope == "lang:zh" -> "中文(lang)"
                    dict.scope == "lang:en" -> "英文(lang)"
                    dict.scope.startsWith("schema:") -> schemas.firstOrNull { it.schemaId == dict.scope.removePrefix("schema:") }?.name ?: dict.scope
                    else -> "全部"
                }
                SettingsGroupRow(
                    index = idx,
                    count = displayInstalled.size,
                    modifier = dragOrderItem(dragOrder, dict.id, displayInstalled.size > 1),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isNetwork) Icons.Default.Public else Icons.Default.Folder,
                            contentDescription = if (isNetwork) "网络词库" else "本地词库",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(dict.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${dict.count} 词", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box {
                                    TextButton(onClick = { scopeMenuOpen = true }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                        Text("应用于: $scopeLabel", style = MaterialTheme.typography.labelSmall)
                                    }
                                    DropdownMenu(expanded = scopeMenuOpen, onDismissRequest = { scopeMenuOpen = false }) {
                                        DropdownMenuItem(text = { Text("全部 (all)") }, onClick = { scopeMenuOpen = false; model.setScope(dict.id, "all") })
                                        DropdownMenuItem(text = { Text("中文 (lang)") }, onClick = { scopeMenuOpen = false; model.setScope(dict.id, "lang:zh") })
                                        DropdownMenuItem(text = { Text("英文 (lang)") }, onClick = { scopeMenuOpen = false; model.setScope(dict.id, "lang:en") })
                                        schemas.take(12).forEach { schema ->
                                            DropdownMenuItem(
                                                text = { Text("方案: ${schema.name}") },
                                                onClick = { scopeMenuOpen = false; model.setScope(dict.id, "schema:${schema.schemaId}") },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        IconButton(onClick = {
                            browserQuery = ""
                            browserDict = dict
                            if (isLocal) {
                                editName = dict.name
                                editBodyText = ""
                                editTruncated = false
                                scope.launch {
                                    val (txt, trunc) = model.loadEditableDictionaryText(dict.id)
                                    editBodyText = txt
                                    editTruncated = trunc
                                }
                            }
                        }) {
                            Icon(
                                imageVector = if (isLocal) Icons.Default.Edit else Icons.Default.Visibility,
                                contentDescription = if (isLocal) "编辑${dict.name}" else "查看${dict.name}",
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .reorderOnDragHandle(dragOrder, dict.id, displayInstalled.size > 1)
                                .testTag("dict-drag:${dict.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.DragHandle,
                                contentDescription = "拖动排序${dict.name}",
                                tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        item(key = "custom-legacy-entries") {
            SettingsSection(title = "短语与热字串") {
                SettingsItem(Icons.Default.Edit, "我的短语", "添加与导入自定义编码短语和置顶词", onClick = onOpenPhrases, showArrow = true, searchKey = "我的短语")
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(Icons.Default.Edit, "热字串", "通过 Lua 热字串脚本自动展开动态文本", onClick = onOpenHotstrings, showArrow = true, searchKey = "热字串")
            }
        }
    }

    if (showExport) {
        DictionaryExportDialog(state.dictionaries.installed, onDismiss = { showExport = false }) { source, name, format ->
            showExport = false
            pendingExport = source to format
            exporter.launch(exportFileName(name, format))
        }
    }
    browserDict?.let { target ->
        val isNetwork = target.sourceUrl.isNotBlank() || target.id.startsWith("sogou_") || target.id.startsWith("builtin_")
        val isLocal = !isNetwork
        Dialog(
            onDismissRequest = { browserDict = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
            ) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(target.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isLocal) "本地词库 · 可直接浏览与编辑保存" else "同步 / 下载词库 · 仅查看不可编辑",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { browserDict = null }) {
                            Icon(Icons.Default.Close, contentDescription = "关闭")
                        }
                    }

                    OutlinedTextField(
                        value = browserQuery,
                        onValueChange = { browserQuery = it },
                        placeholder = { Text("在词库文本中搜索词语或编码…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (browserQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { browserQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "清空")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("dict-text-search"),
                    )

                    if (isLocal && browserQuery.isBlank() && !editTruncated) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("词库名称") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        NumberedSearchableEditor(
                            text = editBodyText,
                            onTextChange = { editBodyText = it },
                            editable = true,
                            isYaml = false,
                            placeholderQuery = "搜索词条…",
                            modifier = Modifier.weight(1f).fillMaxWidth().testTag("dict-text-editor"),
                        )
                    } else {
                        Text(
                            if (browserLoading) "正在检索…"
                            else "匹配 $browserTotalMatches 条" +
                                (if (browserTotalMatches > browserLines.size) "（展示前 ${browserLines.size} 条）" else "") +
                                (if (isLocal && browserQuery.isNotBlank()) " · 清空搜索可编辑全文" else ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            if (browserLoading) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            } else if (browserLines.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("没有匹配的词条行", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(browserLines) { line ->
                                        Text(
                                            text = line,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily,
                                                fontSize = 12.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { browserDict = null }) {
                            Text(if (isLocal) "取消" else "关闭")
                        }
                        if (isLocal && browserQuery.isBlank() && !editTruncated) {
                            Spacer(Modifier.width(10.dp))
                            Button(onClick = {
                                model.saveLocalDictionaryFullText(target.id, editName, editBodyText)
                                browserDict = null
                            }) {
                                Text("保存")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The search box every tab starts with. */
@Composable
internal fun DictionarySearchField(value: String, onValueChange: (String) -> Unit, placeholder: String,
                                   modifier: Modifier = Modifier) {
    // 进页面不抢焦点、不弹键盘：手指按到搜索框才允许它拿焦点（11-03：从键盘菜单进词库时搜索框自己弹出键盘）。
    var touched by remember { mutableStateOf(false) }
    OutlinedTextField(value = value, onValueChange = onValueChange,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily),
        placeholder = { Text(placeholder) },
        singleLine = true, modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); touched = true }
            }
            .focusProperties { canFocus = touched })
}

/** A tab with nothing to list: one plain line in the middle. */
@Composable
internal fun DictionaryEmptyLine(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CustomPhraseTabContent(
    viewModel: CustomPhraseViewModel,
    uiState: CustomPhraseUiState,
) {
    val listState = rememberLazyListState()
    // 从文件导入短语（#298）：Gboard 导出的个人词库，或每行「短语 Tab 编码」的文本。
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::importPhrases) }
    LazyColumn(state = listState, modifier = Modifier.settingsGutterScroll(listState).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp)) {
        item {
            DictionarySearchField(uiState.searchQuery, viewModel::setSearchQuery, "搜索短语或编码",
                Modifier.fillMaxWidth().padding(bottom = 12.dp))
        }
        item(key = "phrase_import") {
            Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                TextButton(onClick = { importLauncher.launch(arrayOf("text/*")) },
                    modifier = Modifier.testTag("phrase-import")) { Text("从文件导入短语") }
                Text(uiState.importMessage ?: "Gboard 导出的个人词库，或每行「短语 Tab 编码」的文本",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when {
            uiState.isLoading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            uiState.entries.isEmpty() -> item { DictionaryEmptyLine("还没有短语，点 + 添加") }
            uiState.filteredEntries.isEmpty() -> item { DictionaryEmptyLine("没有找到") }
            else -> itemsIndexed(uiState.filteredEntries, key = { i, _ -> "cp_$i" }) { row, entry ->
                // filteredEntries is a view of entries; edit and delete act on the entry's own position.
                val index = uiState.entries.indexOf(entry)
                SettingsGroupRow(row, uiState.filteredEntries.size) {
                    val shownWord = com.kingzcheung.xime.settings.PhraseLineBreaks.shown(entry.word)
                    SettingsListRow(shownWord, entry.code,
                        Modifier.clickable { viewModel.setEditing(index, entry); viewModel.showEditDialog() }) {
                        IconButton(onClick = { viewModel.deleteEntry(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除$shownWord",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // 固定的词：长按候选「固定」「固定在第 N 位」的，和短语填了第几位的。同一份 cyime_pins.txt，在这里能取消。
        val pins = uiState.pins.filter { pin ->
            uiState.searchQuery.isEmpty() || pin.word.contains(uiState.searchQuery) ||
                pin.code.contains(uiState.searchQuery, ignoreCase = true)
        }
        if (!uiState.isLoading && pins.isNotEmpty()) {
            item(key = "pins_title") { SettingsGroupTitle("固定的词", Modifier.padding(top = 12.dp)) }
            itemsIndexed(pins, key = { _, pin -> "pin_${pin.code}_${pin.word}" }) { row, pin ->
                SettingsGroupRow(row, pins.size) {
                    SettingsListRow(com.kingzcheung.xime.settings.PhraseLineBreaks.shown(pin.word),
                        "编码 ${pin.code} · " + if (pin.place == 0) "排第一" else "第 ${pin.place} 位") {
                        TextButton(onClick = { viewModel.unpin(pin) }) { Text("取消固定") }
                    }
                }
            }
        }
    }

    if (uiState.showAddDialog) {
        PhraseEditDialog(
            title = "添加短语",
            word = uiState.editWord,
            code = uiState.editCode,
            weight = uiState.editWeight,
            place = uiState.editPlace,
            onWordChange = viewModel::setEditWord,
            onCodeChange = viewModel::setEditCode,
            onWeightChange = viewModel::setEditWeight,
            onPlaceChange = viewModel::setEditPlace,
            onConfirm = { viewModel.addEntry(uiState.editWord, uiState.editCode, uiState.editWeight.toIntOrNull(),
                phrasePlace(uiState.editPlace)); viewModel.hideAddDialog() },
            onDismiss = viewModel::hideAddDialog,
        )
    }
    if (uiState.showEditDialog) {
        PhraseEditDialog(
            title = "编辑短语",
            word = uiState.editWord,
            code = uiState.editCode,
            weight = uiState.editWeight,
            place = uiState.editPlace,
            onWordChange = viewModel::setEditWord,
            onCodeChange = viewModel::setEditCode,
            onWeightChange = viewModel::setEditWeight,
            onPlaceChange = viewModel::setEditPlace,
            onConfirm = { viewModel.updateEntry(uiState.editIndex, uiState.editWord, uiState.editCode,
                uiState.editWeight.toIntOrNull(), phrasePlace(uiState.editPlace)); viewModel.hideEditDialog() },
            onDismiss = viewModel::hideEditDialog,
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun PhraseEditDialog(
    title: String,
    word: String,
    code: String,
    weight: String,
    place: String,
    onWordChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onPlaceChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.windowInsetsPadding(SheetOuterInsets),
        sheetState = rememberModalBottomSheetState(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        contentWindowInsets = sheetContentInsets,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            // 短语可以多行（发票抬头、地址）：回车换行，粘贴多行原样保留。
            val codeFont = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily
            OutlinedTextField(value = word, onValueChange = onWordChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                label = { Text("短语") }, maxLines = 6, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = code, onValueChange = onCodeChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                label = { Text("编码，例如 dz") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = weight, onValueChange = onWeightChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                label = { Text("排序(可不填，数字大的在前)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            // 搜狗「zm,1=」那样指定第几位：锁在这个位置，别的词照常学习；各键盘按自己打出的编码固定。
            OutlinedTextField(value = place, onValueChange = onPlaceChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                label = { Text("固定在第几位(可不填，1–$MAX_PHRASE_PLACE)") }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                modifier = Modifier.fillMaxWidth())
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onConfirm, enabled = word.isNotBlank() && code.isNotBlank()) { Text("保存") }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * 词库 › 热字串：通过 Lua 脚本动态生成候选词（时间、日期、邮箱后缀、希腊字母、随机数等）。
 */
@Composable
private fun LuaHotstringsTabContent() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var enabled by remember { mutableStateOf(com.kingzcheung.xime.settings.LuaHotstrings.isEnabled(context)) }
    var digitInput by remember { mutableStateOf(com.kingzcheung.xime.settings.LuaHotstrings.isDigitInputEnabled(context)) }
    var scriptText by remember { mutableStateOf(com.kingzcheung.xime.settings.LuaHotstrings.loadScript(context)) }
    var savedScript by remember { mutableStateOf(scriptText) }
    var testInput by remember { mutableStateOf("now") }
    var statusMessage by remember { mutableStateOf("") }
    val testEval = remember(scriptText, testInput, digitInput) {
        val trimmed = testInput.trim()
        com.kingzcheung.xime.settings.LuaHotstrings.evaluateScript(
            script = scriptText,
            code = trimmed,
            primaryCandidate = trimmed,
            before = trimmed,
            digitInput = digitInput,
            useCache = false,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsSection(title = "热字串") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("启用热字串", style = MaterialTheme.typography.titleSmall)
                            Text("输入触发词时通过 Lua 动态生成候选（如 now、现在、sj、@、sigma、rand4）",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Switch(
                            checked = enabled,
                            modifier = Modifier.testTag("lua-hotstrings-enabled"),
                            onCheckedChange = {
                                enabled = it
                                com.kingzcheung.xime.settings.LuaHotstrings.setEnabled(context, it)
                            },
                        )
                    }
                    androidx.compose.material3.HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("数字输入开关", style = MaterialTheme.typography.titleSmall)
                            Text("开启后，含数字触发词（如 rand4）与数字输入态也会触发热字串候选",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Switch(
                            checked = digitInput,
                            enabled = enabled,
                            modifier = Modifier.testTag("lua-hotstrings-digit-input"),
                            onCheckedChange = {
                                digitInput = it
                                com.kingzcheung.xime.settings.LuaHotstrings.setDigitInputEnabled(context, it)
                            },
                        )
                    }
                }
            }
        }

        item {
            SettingsSection(title = "实时测试") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily),
                        label = { Text("输入测试词（如 now、现在、sj、@、sigma、rand4）") },
                        modifier = Modifier.fillMaxWidth().testTag("lua-hotstrings-test-input"),
                    )
                    if (testEval.error != null) {
                        Text("脚本错误：${testEval.error}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else if (testEval.candidates.isEmpty()) {
                        Text("无匹配候选", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(
                            text = testEval.candidates.joinToString("  ·  ") { c ->
                                if (c.comment.isNotEmpty()) "${c.text} (${c.comment})" else c.text
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("lua-hotstrings-test-output"),
                        )
                    }
                }
            }
        }

        item {
            SettingsSection(title = "Lua 脚本") {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberedSearchableEditor(
                        text = scriptText,
                        onTextChange = { scriptText = it; statusMessage = "" },
                        editable = true,
                        isYaml = false,
                        placeholderQuery = "搜索 Lua 脚本…",
                        modifier = Modifier.fillMaxWidth().height(280.dp).testTag("lua-hotstrings-script"),
                    )
                    var snippetMenuExpanded by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                com.kingzcheung.xime.settings.LuaHotstrings.saveScript(context, scriptText)
                                savedScript = scriptText
                                statusMessage = "已保存热字串脚本"
                            },
                            enabled = scriptText != savedScript && testEval.error == null,
                            modifier = Modifier.testTag("lua-hotstrings-save"),
                        ) { Text("保存脚本") }
                        Box {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { snippetMenuExpanded = true },
                                modifier = Modifier.testTag("lua-hotstrings-snippets"),
                            ) { Text("插入常用片段") }
                            androidx.compose.material3.DropdownMenu(
                                expanded = snippetMenuExpanded,
                                onDismissRequest = { snippetMenuExpanded = false },
                            ) {
                                com.kingzcheung.xime.settings.LuaHotstrings.SNIPPETS.forEach { snippet ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(snippet.title, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    snippet.triggerHint,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = {
                                            snippetMenuExpanded = false
                                            val (next, added) = com.kingzcheung.xime.settings.LuaHotstrings.insertSnippet(scriptText, snippet)
                                            scriptText = next
                                            statusMessage = if (added) {
                                                "已插入「${snippet.title}」，点击「保存脚本」生效"
                                            } else {
                                                "脚本中已包含「${snippet.title}」片段"
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                com.kingzcheung.xime.settings.LuaHotstrings.resetScript(context)
                                scriptText = com.kingzcheung.xime.settings.LuaHotstrings.DEFAULT_SCRIPT
                                savedScript = scriptText
                                statusMessage = "已恢复默认脚本"
                            },
                            modifier = Modifier.testTag("lua-hotstrings-reset"),
                        ) { Text("恢复默认") }
                    }
                    if (statusMessage.isNotEmpty()) {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
