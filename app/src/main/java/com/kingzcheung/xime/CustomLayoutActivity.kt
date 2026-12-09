package com.kingzcheung.xime

import android.os.Bundle
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.kingzcheung.xime.ui.settings.settingsSwitchColors
import kotlin.math.roundToInt
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import com.kingzcheung.xime.ui.settings.DictionaryEmptyLine
import com.kingzcheung.xime.ui.settings.HorizontalCheckboxOption
import com.kingzcheung.xime.ui.settings.HorizontalCheckboxRow
import com.kingzcheung.xime.ui.settings.SettingsIssueNote
import com.kingzcheung.xime.ui.settings.SettingsListRow
import com.kingzcheung.xime.ui.settings.SettingsNote
import com.kingzcheung.xime.ui.settings.SettingsRowDivider
import com.kingzcheung.xime.ui.settings.SettingsSection
import com.kingzcheung.xime.ui.settings.settingsVerticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.*
import com.kingzcheung.xime.ui.keyboard.customLayoutKeyColors
import com.kingzcheung.xime.ui.theme.XimeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CustomLayoutActivity : ComponentActivity() {
    companion object { const val EXTRA_LANGUAGE = "layout_menu_language" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { com.kingzcheung.xime.ui.i18n.ProvideUiTranslations {
            var darkMode by remember { mutableIntStateOf(SettingsPreferences.getDarkMode(this)) }
            var themeId by remember { mutableStateOf(SettingsPreferences.getKeyboardTheme(this)) }
            DisposableEffect(Unit) {
                val prefs = SettingsPreferences.getPrefsPublic(this@CustomLayoutActivity)
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                    darkMode = SettingsPreferences.getDarkMode(this@CustomLayoutActivity)
                    themeId = SettingsPreferences.getKeyboardTheme(this@CustomLayoutActivity)
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }
            val dark = when (darkMode) { 0 -> false; 1 -> true; else -> isSystemInDarkTheme() }
            SideEffect {
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            // Match MainActivity and the IME: do not fall back to the YAML dark-theme ID.
            XimeTheme(darkTheme = dark, themeId = themeId) {
                Surface(Modifier.fillMaxSize()) { com.kingzcheung.xime.ui.settings.SettingsWidthLimit {
                    CustomLayoutManager(themeId, dark,
                        initialLanguage = intent.getStringExtra(EXTRA_LANGUAGE)?.let(InputLanguage::fromId),
                        initialLayoutId = intent.getStringExtra("layout_id"),
                        editSymbols = intent.getBooleanExtra("edit_symbols", false),
                        symbolTarget = intent.getStringExtra("symbol_target"),
                        createNew = savedInstanceState == null && intent.getBooleanExtra("create_layout", false)) { finish() }
                } }
            }
        }}
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomLayoutManager(themeId: String, dark: Boolean, createNew: Boolean = false,
    editSymbols: Boolean = false, symbolTarget: String? = null, initialLanguage: InputLanguage? = null,
    initialLayoutId: String? = null, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var layouts by remember { mutableStateOf<List<CustomKeyboardLayout>>(emptyList()) }
    var id by rememberSaveable { mutableStateOf<String?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var rowText by rememberSaveable { mutableStateOf("") }
    var fullPanel by rememberSaveable { mutableStateOf(false) }
    var numberRowJson by rememberSaveable { mutableStateOf("") }
    var bottomRowJson by rememberSaveable { mutableStateOf("") }
    var targetLanguagesText by rememberSaveable { mutableStateOf("") }
    var widthText by rememberSaveable { mutableStateOf("") }
    var red by rememberSaveable { mutableStateOf(false) }
    var redMoved by rememberSaveable { mutableStateOf(true) }
    var selected by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var deleteId by remember { mutableStateOf<String?>(null) }
    var discard by remember { mutableStateOf(false) }
    var showAddKeyDialog by remember { mutableStateOf(false) }
    var editingKeyTarget by remember { mutableStateOf<String?>(null) }
    var addKeyRow by remember { mutableIntStateOf(1) }
    var addKeyInput by remember { mutableStateOf("") }
    var symbols by rememberSaveable { mutableStateOf(editSymbols) }
    if (symbols) {
        com.kingzcheung.xime.ui.settings.KeyExtensionsScreen(
            onBack = { if (editSymbols) close() else symbols = false },
            initialTarget = symbolTarget,
        )
        return
    }
    fun encodeRowJson(row: List<String>?): String =
        if (row == null) "" else org.json.JSONArray(row).toString()
    fun decodeRowJson(raw: String): List<String>? = if (raw.isBlank()) null else runCatching {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).map { arr.getString(it) }
    }.getOrNull()
    fun encodeTargetLanguages(langs: Set<String>): String = langs.sorted().joinToString(",")
    fun decodeTargetLanguages(raw: String): Set<String> =
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun edit(layout: CustomKeyboardLayout) {
        val prepared = if (layout.fullPanel) layout else layout.withSpareSlot()
        id = prepared.id
        name = prepared.name
        rowText = prepared.rows.joinToString("/") { it.joinToString(",") }
        fullPanel = prepared.fullPanel
        numberRowJson = encodeRowJson(prepared.numberRow)
        bottomRowJson = encodeRowJson(prepared.bottomRow)
        targetLanguagesText = encodeTargetLanguages(prepared.targetLanguages)
        widthText = encodeWidths(prepared.widths)
        red = prepared.redVowels; redMoved = prepared.redMoved; selected = null; message = ""
    }
    fun draft() = CustomKeyboardLayout(
        id = id.orEmpty(),
        name = name.trim(),
        rows = rowText.split('/').map { it.split(',') },
        redVowels = red,
        redMoved = redMoved,
        widths = decodeWidths(widthText),
        fullPanel = fullPanel,
        numberRow = if (fullPanel) decodeRowJson(numberRowJson) else null,
        bottomRow = if (fullPanel) decodeRowJson(bottomRowJson) else null,
        targetLanguages = decodeTargetLanguages(targetLanguagesText),
    )
    fun update(layout: CustomKeyboardLayout) {
        rowText = layout.rows.joinToString("/") { it.joinToString(",") }
        fullPanel = layout.fullPanel
        numberRowJson = encodeRowJson(layout.numberRow)
        bottomRowJson = encodeRowJson(layout.bottomRow)
        targetLanguagesText = encodeTargetLanguages(layout.targetLanguages)
        widthText = encodeWidths(layout.widths)
    }
    fun back() { if (id != null) discard = true else close() }
    BackHandler { back() }
    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { CustomKeyboardLayouts.load(context) } }
            .onSuccess {
                layouts = it
                when {
                    createNew -> edit(CustomKeyboardLayout.freshFullPanel())
                    !initialLayoutId.isNullOrBlank() -> it.firstOrNull { item -> item.id == initialLayoutId }?.let(::edit)
                }
            }
            .onFailure { message = "无法读取布局：${it.message}" }
    }
    DisposableEffect(context) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == CustomKeyboardLayouts.STATUS) message = prefs.getString(key, "").orEmpty()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(if (id == null) "布局管理" else "编辑布局") },
                navigationIcon = {
                    IconButton(onClick = { back() }, enabled = !busy) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface)
            )
        },
        floatingActionButton = {
            if (id == null) FloatingActionButton(onClick = { if (!busy) edit(CustomKeyboardLayout.freshFullPanel()) },
                containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Default.Add, contentDescription = "新建布局", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { paddingValues ->
    val page = Modifier.fillMaxSize().padding(paddingValues).imePadding()
    if (id == null) {
        com.kingzcheung.xime.ui.settings.LayoutMenuManagement(initialLanguage, message, page) {
            SettingsSection(title = "按键扩展") {
                SettingsListRow("26键", "固定字母排列 · 各输入方案共用扩展符号") {
                    TextButton(onClick = { symbols = true }) { Text("编辑扩展") }
                }
            }
            SettingsSection(title = "我的布局") {
                if (layouts.isEmpty()) DictionaryEmptyLine("还没有自定义布局，点 + 新建")
                layouts.forEachIndexed { index, layout ->
                    if (index > 0) SettingsRowDivider()
                    CustomLayoutRow(layout, enabled = !busy, onEdit = { edit(layout) },
                        onCopy = { edit(layout.copy(id = CustomKeyboardLayout.fresh().id, name = (layout.name.take(27) + " 副本"))) },
                        onDelete = { deleteId = layout.id })
                }
            }
            SettingsNote("按键布局：调整字母排列，保留词库和功能键；中文启用的字母布局，英文和日文罗马字也能选。")
            if (message.isNotBlank()) SettingsNote(message)
        }
    } else {
        Column(page.settingsVerticalScroll().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SettingsSection(title = "布局名称") {
                OutlinedTextField(value = name, onValueChange = { name = it.take(32) }, label = { Text("布局名称") },
                    modifier = Modifier.fillMaxWidth().padding(16.dp), singleLine = true, enabled = !busy)
            }
            val layout = draft()
            SettingsSection(title = "应用语言") {
                val chosenLangs = layout.targetLanguages
                val allSelected = chosenLangs.isEmpty()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.kingzcheung.xime.ui.settings.HorizontalRadioRow(
                        options = listOf(
                            com.kingzcheung.xime.ui.settings.HorizontalRadioOption(true, "所有语言"),
                            com.kingzcheung.xime.ui.settings.HorizontalRadioOption(false, "指定语言（多选）"),
                        ),
                        selected = allSelected,
                        onSelect = { useAll ->
                            if (useAll) targetLanguagesText = ""
                            else if (targetLanguagesText.isBlank()) targetLanguagesText = InputLanguage.CHINESE.id
                        },
                        expandedContent = { useAll ->
                            if (useAll) {
                                Text("适用于所有支持字母/拼音排列的语言。", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                HorizontalCheckboxRow(
                                    options = InputLanguage.supported.map { lang ->
                                        HorizontalCheckboxOption(lang.id, lang.displayName, lang.id in chosenLangs || lang.name in chosenLangs)
                                    },
                                    onToggle = { langId, checked ->
                                        val next = chosenLangs.toMutableSet()
                                        if (checked) next += langId else next -= langId
                                        targetLanguagesText = encodeTargetLanguages(next)
                                    },
                                )
                            }
                        },
                    )
                }
            }
            SettingsSection(title = "按键排列") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("长按0.3秒，拖到另一按键后松手交换；点选任意按键可修改、调整宽度、增减或跨排移动。", style = MaterialTheme.typography.bodySmall)
            if (layout.mergedGroups.isNotEmpty()) Text("左滑输入合并键的前一个字母，右滑输入后一个字母，可在「按键与手势」里关闭。",
                style = MaterialTheme.typography.bodySmall)
            HorizontalCheckboxRow(
                options = buildList {
                    if (!layout.honeycomb) add(HorizontalCheckboxOption("fullPanel", "全键盘编辑（含数字行/Shift/退格/底栏）", layout.fullPanel, testTag = "custom-layout-full-panel"))
                    if (layout.fullPanel) add(HorizontalCheckboxOption("numberRow", "数字行 (1~0)", !layout.numberRow.isNullOrEmpty(), testTag = "custom-layout-number-row"))
                    if (!layout.fullPanel && !layout.honeycomb) add(HorizontalCheckboxOption("semicolon", "独立分号键", layout.hasSemicolon(), testTag = "custom-layout-semicolon"))
                },
                onToggle = { key, checked ->
                    when (key) {
                        "fullPanel" -> { update(layout.withFullPanel(checked)); selected = null }
                        "numberRow" -> { update(layout.withNumberRowEnabled(checked)); selected = null }
                        "semicolon" -> { update(layout.setSemicolonEnabled(checked)); selected = null }
                    }
                },
            )
            CustomLayoutGrid(layout, selected, !busy, themeId, dark, { selected = it }, { from, to ->
                val changed = layout.swap(from, to)
                if (changed == layout && from != to) message = "跨行交换需要相同宽度；请先拆分合并键。"
                update(changed)
            })
            val editableRows = layout.allEditableRows()
            val selectedVisualRow = selected?.let { layout.visualRowOf(it) } ?: -1
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        editingKeyTarget = null
                        addKeyRow = selectedVisualRow.takeIf { it in editableRows.indices }
                            ?: editableRows.indexOfFirst { it.first == "第 2 排" }.coerceAtLeast(0)
                        addKeyInput = ""
                        showAddKeyDialog = true
                    },
                    enabled = !busy && !layout.honeycomb,
                ) { Text("增加按键") }
                OutlinedButton(
                    onClick = {
                        selected?.takeIf { it != CustomKeyboardLayout.EMPTY_SLOT }?.let { key ->
                            editingKeyTarget = key
                            addKeyRow = layout.visualRowOf(key).coerceIn(0, editableRows.lastIndex.coerceAtLeast(0))
                            addKeyInput = CustomKeyboardLayout.displayLabel(key, uppercaseLetters = false)
                            showAddKeyDialog = true
                        }
                    },
                    enabled = !busy && !layout.honeycomb && selected != null && selected != CustomKeyboardLayout.EMPTY_SLOT,
                ) { Text("编辑按键") }
                OutlinedButton(
                    onClick = {
                        selected?.let { key ->
                            val next = layout.removeKey(key)
                            if (next != layout) {
                                update(next)
                                selected = null
                            }
                        }
                    },
                    enabled = !busy && selected != null && layout.canRemoveKey(selected!!),
                ) { Text("减少按键") }
                OutlinedButton(onClick = { selected?.let { update(layout.merge(it)) }; selected = null },
                    enabled = !busy && selected != null && layout.merge(selected!!) != layout) { Text("合并右侧") }
                OutlinedButton(onClick = { selected?.let { update(layout.split(it)) }; selected = null },
                    enabled = !busy && selected != null && CustomKeyboardLayout.isLetterKey(selected!!) && selected!!.length == 2) { Text("拆分") }
                OutlinedButton(
                    onClick = { selected?.let { update(layout.moveToVisualRow(it, selectedVisualRow - 1)) } },
                    enabled = !busy && selected != null && selectedVisualRow > 0 && layout.moveToVisualRow(selected!!, selectedVisualRow - 1) != layout,
                ) { Text("移至上排") }
                OutlinedButton(
                    onClick = { selected?.let { update(layout.moveToVisualRow(it, selectedVisualRow + 1)) } },
                    enabled = !busy && selected != null && selectedVisualRow in 0 until editableRows.lastIndex && layout.moveToVisualRow(selected!!, selectedVisualRow + 1) != layout,
                ) { Text("移至下排") }
                TextButton(
                    onClick = {
                        val restored = if (layout.fullPanel) {
                            CustomKeyboardLayout.freshFullPanel(includeNumberRow = layout.numberRow != null).copy(
                                id = layout.id, name = layout.name, redVowels = layout.redVowels, redMoved = layout.redMoved,
                            )
                        } else {
                            layout.copy(rows = listOf("qwertyuiop", "asdfghjkl_", "zxcvbnm").map { it.map(Char::toString) }, widths = emptyMap())
                        }
                        update(restored)
                        selected = null
                    },
                    enabled = !busy,
                ) { Text("恢复原位") }
            }
            SettingsIssueNote("删减字母或功能键后可能影响对应拼音或控制操作，可随时点选「增加按键」或「恢复原位」找回。")
            val adjusting = selected?.takeIf { key -> key != CustomKeyboardLayout.EMPTY_SLOT && key in layout.allKeys() }
            if (adjusting != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("「${CustomKeyboardLayout.displayLabel(adjusting)}」键宽", modifier = Modifier.weight(1f))
                    Text("${"%.1f".format(layout.widthOf(adjusting))} 格", style = MaterialTheme.typography.labelLarge)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("窄", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = layout.widthOf(adjusting).coerceIn(CustomKeyboardLayout.MIN_WIDTH, CustomKeyboardLayout.MAX_WIDTH),
                        onValueChange = { update(layout.withWidth(adjusting, it)) },
                        valueRange = CustomKeyboardLayout.MIN_WIDTH..CustomKeyboardLayout.MAX_WIDTH,
                        steps = 44, enabled = !busy,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    Text("宽", style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = { update(layout.withWidth(adjusting, layout.nominalSpan(adjusting))) },
                        enabled = !busy && layout.widthOf(adjusting) != layout.nominalSpan(adjusting)) { Text("默认") }
                }
            }
            }
            }
            SettingsSection(title = "按键强调") {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("强调元音 A E I O U", modifier = Modifier.weight(1f))
                Switch(checked = red, onCheckedChange = { red = it }, enabled = !busy, colors = settingsSwitchColors())
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("强调改位字母", modifier = Modifier.weight(1f))
                Switch(checked = redMoved, onCheckedChange = { redMoved = it }, enabled = !busy, colors = settingsSwitchColors())
            }
            Text("开启后，对应字母的文字和按键底色随主题强调；两个选项均关闭时使用普通按键颜色。备用空位不显示在键盘中。只有开启“独立分号键”才增加分号按键。", style = MaterialTheme.typography.bodySmall)
            }
            }
            Button(modifier = Modifier.fillMaxWidth(), enabled = !busy && layout.valid(), onClick = {
                busy = true; message = "正在保存布局…"
                scope.launch {
                    runCatching { withContext(Dispatchers.IO) { CustomKeyboardLayouts.save(context, layout); CustomKeyboardLayouts.load(context) } }
                        .onSuccess { layouts = it; id = null; message = SettingsPreferences.getPrefsPublic(context).getString(CustomKeyboardLayouts.STATUS, "已保存").orEmpty() }
                        .onFailure { message = "保存失败：${it.message}" }
                    busy = false
                }
            }) { Text(if (busy) "保存中…" else "保存布局") }
            if (message.isNotBlank()) SettingsNote(message)
        }
    }
    }
    if (showAddKeyDialog && id != null) {
        val currentLayout = draft()
        val isEditing = editingKeyTarget != null
        val editableRowLabels = currentLayout.allEditableRows().map { it.first }
        val used = currentLayout.allKeys().toSet()
        val fnPresets = com.kingzcheung.xime.settings.CustomFunctionKey.entries
            .filter { it.token !in used || it.token == editingKeyTarget }
        val letterPresets = ('a'..'z').map(Char::toString)
            .filter { it !in used || it == editingKeyTarget }
        val digitPresets = ('0'..'9').map(Char::toString)
            .filter { it !in used || it == editingKeyTarget }
        val symbolPresets = listOf("'", ";", ",", ".", "-", "/", "?", "!", ":", "@", "#", "~", "(", ")", "[", "]", "_", "+")
            .filter { it !in used || it == editingKeyTarget }
        AlertDialog(
            onDismissRequest = { showAddKeyDialog = false; editingKeyTarget = null },
            title = { Text(if (isEditing) "编辑按键" else "增加按键") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isEditing) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            editableRowLabels.forEachIndexed { idx, label ->
                                FilterChip(
                                    selected = addKeyRow == idx,
                                    onClick = { addKeyRow = idx },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = addKeyInput,
                        onValueChange = { addKeyInput = it.take(12) },
                        label = { Text("输入字母、数字、功能键（如 shift / space / tab）或符号") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (fnPresets.isNotEmpty()) {
                        var fnExpanded by remember { mutableStateOf(false) }
                        val fnScrollState = rememberScrollState()
                        Text("功能键", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val selectedFnLabel = fnPresets.firstOrNull { it.token == addKeyInput.trim() }?.label ?: "选择功能键…"
                            OutlinedButton(
                                onClick = { fnExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(selectedFnLabel, modifier = Modifier.weight(1f))
                                Text("▾")
                            }
                            DropdownMenu(
                                expanded = fnExpanded,
                                onDismissRequest = { fnExpanded = false },
                                modifier = Modifier.width(240.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 220.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 8.dp)
                                            .verticalScroll(fnScrollState),
                                    ) {
                                        fnPresets.forEach { fn ->
                                            DropdownMenuItem(
                                                text = { Text("${fn.label} (${fn.token})") },
                                                onClick = {
                                                    addKeyInput = fn.token
                                                    fnExpanded = false
                                                },
                                            )
                                        }
                                    }
                                    if (fnScrollState.maxValue > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .width(4.dp)
                                                .fillMaxHeight()
                                                .padding(vertical = 6.dp)
                                                .drawBehind {
                                                    val total = fnScrollState.maxValue.toFloat() + size.height
                                                    val thumbH = (size.height * (size.height / total.coerceAtLeast(1f))).coerceAtLeast(24f)
                                                    val maxOffset = (size.height - thumbH).coerceAtLeast(0f)
                                                    val frac = (fnScrollState.value.toFloat() / fnScrollState.maxValue.toFloat()).coerceIn(0f, 1f)
                                                    drawRoundRect(
                                                        color = androidx.compose.ui.graphics.Color.Gray.copy(alpha = 0.55f),
                                                        topLeft = Offset(0f, maxOffset * frac),
                                                        size = androidx.compose.ui.geometry.Size(size.width, thumbH),
                                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f),
                                                    )
                                                },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (digitPresets.isNotEmpty()) {
                        Text("数字键", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            digitPresets.forEach { d ->
                                AssistChip(
                                    onClick = { addKeyInput = d },
                                    label = { Text(d) },
                                )
                            }
                        }
                    }
                    if (letterPresets.isNotEmpty()) {
                        Text("字母键", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            letterPresets.forEach { ch ->
                                AssistChip(
                                    onClick = { addKeyInput = ch },
                                    label = { Text(ch.uppercase()) },
                                )
                            }
                        }
                    }
                    if (symbolPresets.isNotEmpty()) {
                        Text("常用符号", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            symbolPresets.forEach { preset ->
                                AssistChip(
                                    onClick = { addKeyInput = preset },
                                    label = { Text(preset) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                val targetEdit = editingKeyTarget
                val normalized = CustomKeyboardLayout.normalizeKeyToken(addKeyInput)
                val candidate = if (targetEdit != null) {
                    currentLayout.replaceKey(targetEdit, addKeyInput)
                } else {
                    currentLayout.addKeyInVisualRow(addKeyRow.coerceIn(0, editableRowLabels.lastIndex), addKeyInput, selected)
                }
                TextButton(
                    enabled = candidate != currentLayout && normalized != null,
                    onClick = {
                        update(candidate)
                        selected = normalized
                        showAddKeyDialog = false
                        editingKeyTarget = null
                    },
                ) { Text(if (isEditing) "确定" else "添加") }
            },
            dismissButton = {
                TextButton(onClick = { showAddKeyDialog = false; editingKeyTarget = null }) { Text("取消") }
            },
        )
    }
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text("放弃未保存的修改？") },
        confirmButton = { TextButton(onClick = { discard = false; id = null }) { Text("放弃") } },
        dismissButton = { TextButton(onClick = { discard = false }) { Text("继续编辑") } })
    deleteId?.let { target -> AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("删除自定义布局？") },
        text = { Text("只删除这个布局，不删除词库和学习记录。当前正在使用它时会切回中文26键。") },
        confirmButton = { TextButton(onClick = {
            deleteId = null; busy = true
            scope.launch {
                runCatching { withContext(Dispatchers.IO) { CustomKeyboardLayouts.delete(context, target); CustomKeyboardLayouts.load(context) } }
                    .onSuccess { layouts = it; message = "布局已删除" }.onFailure { message = "删除失败：${it.message}" }
                busy = false
            }
        }) { Text("删除") } }, dismissButton = { TextButton(onClick = { deleteId = null }) { Text("取消") } }) }
}

/** 布局管理里的一个布局：点整行编辑，复制和删除在「更多」里，和词库页的一行一样。 */
@Composable
private fun CustomLayoutRow(layout: CustomKeyboardLayout, enabled: Boolean,
    onEdit: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val scopeLabel = if (layout.targetLanguages.isEmpty()) "所有语言" else {
        InputLanguage.entries.filter { it.id in layout.targetLanguages || it.name in layout.targetLanguages }
            .joinToString("、") { it.displayName }.ifEmpty { "指定语言" }
    }
    SettingsListRow(layout.name, "$scopeLabel · ${layout.allKeys().count { it != CustomKeyboardLayout.EMPTY_SLOT }}个按键 · ${layout.movedLetters().size}个字母改位",
        Modifier.clickable(enabled = enabled, onClick = onEdit)) {
        Box {
            IconButton(onClick = { menu = true }, enabled = enabled) { Icon(Icons.Default.MoreVert, "更多") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("编辑") }, onClick = { menu = false; onEdit() })
                DropdownMenuItem(text = { Text("复制") }, onClick = { menu = false; onCopy() })
                DropdownMenuItem(text = { Text("删除", color = MaterialTheme.colorScheme.error) },
                    onClick = { menu = false; onDelete() })
            }
        }
    }
}

// 编辑器里一个按键的位置和实际宽度；单独调过宽度的键在网格里也是那个宽窄。
private data class LayoutKeyPlacement(val key: String, val x: Dp, val y: Dp, val width: Dp)

@Composable
private fun CustomLayoutGrid(layout: CustomKeyboardLayout, selected: String?, enabled: Boolean, theme: String, dark: Boolean,
    onSelect: (String) -> Unit, onSwap: (String, String) -> Unit) {
    val accent = com.kingzcheung.xime.ui.theme.KeyboardThemes.getPrimaryColor(theme, dark)
    val keyBackground = com.kingzcheung.xime.ui.theme.KeyboardThemes.getKeyBackgroundColor(theme, dark)
    val keyForeground = com.kingzcheung.xime.ui.theme.KeyboardThemes.getKeyTextColor(theme, dark)
    val bounds = remember { mutableMapOf<String, Rect>() }
    var dragging by remember { mutableStateOf<String?>(null) }
    var target by remember { mutableStateOf<String?>(null) }
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var anchor by remember { mutableStateOf(Offset.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val currentSwap by rememberUpdatedState(onSwap)
    val config = LocalViewConfiguration.current
    val density = LocalDensity.current
    val dragConfig = remember(config) { object : ViewConfiguration by config { override val longPressTimeoutMillis = 300L } }
    val visualRows = layout.allEditableRows().map { it.second }
    val allGridKeys = visualRows.flatten()
    val keyHeight = if (visualRows.size >= 5) 48.dp else 58.dp
    val rowStep = keyHeight + 6.dp
    val gridHeight = rowStep * visualRows.size.coerceAtLeast(1) - 6.dp
    CompositionLocalProvider(LocalViewConfiguration provides dragConfig) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(gridHeight).onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
                val maxUnits = maxOf(10f, visualRows.maxOfOrNull { r -> r.sumOf { layout.nominalSpan(it).toDouble() }.toFloat() } ?: 10f)
                val gap = 3.dp
                val slot = (maxWidth - gap * (maxUnits - 1f)) / maxUnits
                val positions = visualRows.flatMapIndexed { rowIndex, row ->
                    val widths = layout.rowWidths(row)
                    val rowSpan = widths.sum()
                    var column = (maxUnits - rowSpan) / 2f
                    row.mapIndexed { index, key ->
                        val span = widths[index]
                        val x = (slot + gap) * column
                        column += span
                        LayoutKeyPlacement(key, x, rowStep * rowIndex,
                            (slot * span + gap * (span - 1f)).coerceAtLeast(slot * 0.5f))
                    }
                }
                positions.forEachIndexed { flatIndex, placement ->
                    val letter = placement.key
                    val slotKey = "$flatIndex:$letter"
                    val isFn = CustomKeyboardLayout.isFunctionKey(letter)
                    key(slotKey) {
                        val isDragging = dragging == slotKey
                        val position by animateOffsetAsState(
                            if (isDragging) pointer - origin - anchor else with(density) { Offset(placement.x.toPx(), placement.y.toPx()) },
                            animationSpec = if (isDragging) snap() else tween(180), label = "layout-key-position")
                        val scale by animateFloatAsState(if (isDragging) 1.06f else 1f, tween(120), label = "layout-key-lift")
                        val emptyOutline = if (target == slotKey || selected == letter) accent else MaterialTheme.colorScheme.outlineVariant
                        val colors = if (isFn) {
                            MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
                        } else {
                            customLayoutKeyColors(layout, letter, keyBackground, keyForeground, accent)
                        }
                        Surface(color = if (letter == CustomKeyboardLayout.EMPTY_SLOT) androidx.compose.ui.graphics.Color.Transparent else colors.first, contentColor = colors.second, shape = RoundedCornerShape(9.dp),
                            shadowElevation = if (isDragging) 6.dp else 0.dp,
                            border = if (letter == CustomKeyboardLayout.EMPTY_SLOT) null else BorderStroke(if (target == slotKey || selected == letter) 2.dp else 1.dp,
                                if (target == slotKey || selected == letter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.offset { IntOffset(position.x.roundToInt(), position.y.roundToInt()) }
                                .drawBehind {
                                    if (letter == CustomKeyboardLayout.EMPTY_SLOT) drawRoundRect(emptyOutline,
                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(9.dp.toPx()),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(),
                                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
                                }
                                .width(placement.width).height(keyHeight)
                                .zIndex(if (isDragging) 1f else 0f).graphicsLayer { scaleX = scale; scaleY = scale }
                                .semantics { contentDescription = if (letter == CustomKeyboardLayout.EMPTY_SLOT) "备用空位，长按拖动" else "按键${CustomKeyboardLayout.displayLabel(letter)}，长按拖动" }
                                .onGloballyPositioned { bounds[slotKey] = it.boundsInRoot() }
                                .clickable(enabled) { onSelect(letter) }
                                .pointerInput(slotKey, enabled, allGridKeys) {
                                    if (enabled) detectDragGesturesAfterLongPress(
                                        onDragStart = { local -> anchor = local; pointer = (bounds[slotKey]?.topLeft ?: Offset.Zero) + local; dragging = slotKey },
                                        onDragEnd = {
                                            val dstKey = target?.substringAfter(':')
                                            if (dstKey != null) currentSwap(letter, dstKey)
                                            dragging = null; target = null
                                        },
                                        onDragCancel = { dragging = null; target = null },
                                        onDrag = { change, delta -> change.consume(); pointer += delta
                                            target = bounds.entries.firstOrNull { it.key != slotKey && it.key.substringAfter(':') in allGridKeys && it.value.contains(pointer) }?.key })
                                }) {
                            Box(contentAlignment = Alignment.Center) {
                                val shownCap = CustomKeyboardLayout.displayLabel(letter)
                                Text(com.kingzcheung.xime.ui.keyboard.customLayoutLabel(layout, shownCap, colors.first, accent, keyForeground),
                                    fontSize = when {
                                        shownCap.length <= 1 -> if (visualRows.size >= 5) 16.sp else 19.sp
                                        shownCap.length == 2 -> 14.sp
                                        else -> 11.sp
                                    }, modifier = Modifier.padding(2.dp), maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (dragging != null) Text("${CustomKeyboardLayout.displayLabel(dragging!!.substringAfter(':'))} → ${target?.let { CustomKeyboardLayout.displayLabel(it.substringAfter(':')) } ?: "拖到目标按键"}", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** 编辑器里的键宽明细：以 `键=格数` 用分号连接，能直接放进 rememberSaveable。 */
private fun encodeWidths(widths: Map<String, Float>): String =
    widths.entries.joinToString(";") { "${it.key}=${it.value}" }

private fun decodeWidths(text: String): Map<String, Float> = buildMap {
    text.split(';').forEach { entry ->
        val at = entry.indexOf('=')
        if (at <= 0) return@forEach
        entry.substring(at + 1).toFloatOrNull()?.let { put(entry.substring(0, at), it) }
    }
}
