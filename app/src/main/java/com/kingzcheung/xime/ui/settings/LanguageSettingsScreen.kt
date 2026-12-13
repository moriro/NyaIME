package com.kingzcheung.xime.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.twotone.Abc
import androidx.compose.material.icons.twotone.AspectRatio
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.Dialpad
import androidx.compose.material.icons.twotone.Download
import androidx.compose.material.icons.twotone.EmojiSymbols
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FolderOpen
import androidx.compose.material.icons.twotone.FormatListNumbered
import androidx.compose.material.icons.twotone.Inventory
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.material.icons.twotone.ViewModule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kingzcheung.xime.settings.*
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.toAlignment
import com.kingzcheung.xime.ui.menubar.dragOrderItem
import com.kingzcheung.xime.ui.menubar.rememberDragOrder
import com.kingzcheung.xime.ui.menubar.reorderOnDragHandle
import com.kingzcheung.xime.ui.theme.MaterialLevel
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.ui.theme.visualMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface LanguagePage {
    data object List : LanguagePage
    data object AddLanguage : LanguagePage
    data class Detail(
        val language: InputLanguage,
        val addedNow: Boolean = false,
        val previousSchemaId: String? = null,
    ) : LanguagePage
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSettingsContent(
    onOpenSchemaResources: () -> Unit = {},
    onOpenDoublePinyin: () -> Unit = {},
    onOpenChineseInput: () -> Unit = {},
    onOpenEnglishInput: () -> Unit = {},
    onImportSchema: () -> Unit = {},
    onOpenRimeFileBrowser: () -> Unit = {},
    onOpenLayout: (String) -> Unit = {},
    onOpenKeyExtensions: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var languages by remember { mutableStateOf(LanguagePreferences.enabled(context)) }
    var orderedLanguages by remember { mutableStateOf(InputModes.languageOrder(context)) }
    var saving by remember { mutableStateOf(false) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    var page by remember { mutableStateOf<LanguagePage>(LanguagePage.List) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val profilesModel: com.kingzcheung.xime.viewmodel.SchemaSettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val profilesState by profilesModel.uiState.collectAsState()
    var remembered by remember { mutableStateOf(InputModes.rememberedModes(context)) }
    var numberPanelEditor by remember { mutableStateOf<Pair<NumberPanelLayout, Boolean>?>(null) }
    NumberPanelLayouts.revision
    val customNumberPanels = remember(NumberPanelLayouts.revision) { NumberPanelLayouts.loadCustom(context) }

    val availableProfiles = InputModes.ordered(
        context,
        profilesState.allSchemas
            .filter { it.schemaId in profilesState.enabledSchemas }
            .map { it.toSchemaInfo() },
    )
    // 键盘里的方案面板用同一个 [SchemaPicking.offered]，两边列的方案一样（11-22）。
    val allProfiles = InputModes.ordered(
        context,
        profilesState.allSchemas.map { it.toSchemaInfo() },
    )
    val pickableProfiles = InputModes.ordered(
        context,
        SchemaPicking.pickableInSettings(profilesState.allSchemas.map { it.toSchemaInfo() }, profilesState.enabledSchemas),
    )
    val dragOrder = rememberDragOrder(orderedLanguages.map { it.id }) { ids ->
        InputModes.saveLanguageOrder(context, ids)
        orderedLanguages = InputModes.languageOrder(context)
    }

    fun reloadAll() {
        languages = LanguagePreferences.enabled(context)
        orderedLanguages = InputModes.languageOrder(context)
        profilesModel.refresh()
        remembered = InputModes.rememberedModes(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        reloadAll()
    }
    DisposableEffect(Unit) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == LanguagePreferences.SCHEMAS_READY_KEY ||
                key == com.kingzcheung.xime.rime.RimeConfigHelper.DEPLOYMENT_REVISION ||
                key == LanguagePreferences.KEY
            ) {
                reloadAll()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun applyProfileSelection(language: InputLanguage, entry: SchemaInfo) {
        InputModes.selectProfile(context, entry)
        remembered = remembered + (language to entry.schemaId)
        val current = SettingsPreferences.getCurrentSchema(context)
        val active = current.isNotBlank() &&
            !com.kingzcheung.xime.ui.keyboard.isHandwritingSchema(current) &&
            InputModes.languageOf(current, availableProfiles) == language
        if (entry.schemaId == InputModes.ENGLISH) {
            message = "已保存：${language.displayName} · ${entry.selectionLabel}，下次切换到该语言时使用"
        } else if (entry.schemaId in profilesState.enabledSchemas) {
            if (active) {
                SettingsPreferences.setCurrentSchema(context, entry.schemaId, language)
                ImeSchemaRequests.pick(entry.schemaId)
            }
            message = "已保存：${language.displayName} · ${entry.selectionLabel}，" +
                if (active) "键盘跟着换" else "下次切换到该语言时使用"
        } else if (!saving) {
            scope.launch {
                saving = true
                try {
                    withContext(Dispatchers.IO) { SchemaPicking.enable(context, entry.schemaId) }
                    profilesModel.refresh()
                    profilesModel.deploySchema {
                        if (active) {
                            SettingsPreferences.setCurrentSchema(context, entry.schemaId, language)
                            ImeSchemaRequests.pick(entry.schemaId)
                        }
                    }
                    message = "已打开：${language.displayName} · ${entry.selectionLabel}，" +
                        if (active) "几秒后键盘自动换上" else "下次切换到该语言时使用"
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    message = error.message ?: "打开方案失败，请稍后再试"
                } finally {
                    saving = false
                }
            }
        }
    }

    fun setLanguageEnabled(language: InputLanguage, enabled: Boolean, onDone: () -> Unit = {}) {
        if (saving || language == InputLanguage.ENGLISH && !enabled) return
        scope.launch {
            saving = true
            try {
                withContext(Dispatchers.IO) { LanguagePreferences.save(context, language, enabled) }
                reloadAll()
                message = if (enabled) "已添加${language.displayName}" else "已移除${language.displayName}，已下载词库保留"
                onDone()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                message = error.message ?: "保存失败，请稍后再试"
            } finally {
                saving = false
            }
        }
    }

    BackHandler(enabled = page !is LanguagePage.List) {
        page = LanguagePage.List
    }

    when (val current = page) {
        LanguagePage.List -> {
            KeyboardSettingsScaffold(
                title = "语言方案",
                onBack = onBack,
                preview = true,
                modifier = Modifier.testTag("language-settings"),
                actions = {
                    IconButton(
                        onClick = { editMode = !editMode },
                        modifier = Modifier.testTag("language-edit-toggle"),
                    ) {
                        Icon(
                            imageVector = if (editMode) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (editMode) "完成排序与管理" else "编辑语言顺序与移除",
                        )
                    }
                },
            ) { modifier ->
                SettingsSearchAutoScroll(dragOrder.list)
                // 只列当前真启用的语言，按拖动顺序排，避免 LazyColumn 重复 key。
                val enabledIds = (dragOrder.order + orderedLanguages.map { it.id })
                    .distinct()
                    .filter { id -> languages.any { it.id == id } }
                val customLayouts = remember(languages, profilesState.enabledSchemas) {
                    CustomKeyboardLayouts.load(context)
                }
                val inputPrefs = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences()
                val activeProfile = availableProfiles.firstOrNull { it.schemaId == profilesState.currentSchema }
                    ?: allProfiles.firstOrNull { it.schemaId == profilesState.currentSchema }
                val activeLayoutId = activeProfile?.profile?.layout?.id
                val activeCustomLayoutId = activeProfile?.profile?.layout?.id
                LazyColumn(
                    modifier = modifier
                        .settingsGutterScroll(dragOrder.list)
                        .testTag("language-settings-list")
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    state = dragOrder.list,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = keyboardPreviewContentPadding(),
                ) {
                    // 1. 我的输入法（语言 → 布局 → 方案）
                    item(key = "languages-header") {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "已启用键盘语言（语言 → 布局 → 方案）",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                if (editMode) "按住拖动调整顺序，点右侧图标可移除语言"
                                else "先选语言，再进入选定主面板布局与全拼 / 双拼 / 五笔等方案",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    items(enabledIds, key = { it }) { id ->
                        val language = InputLanguage.entries.first { it.id == id }
                        val selected = InputProfileSelection.preferred(
                            availableProfiles,
                            language,
                            remembered[language],
                            profilesState.currentSchema,
                        ) ?: InputProfileSelection.preferred(
                            allProfiles,
                            language,
                            remembered[language],
                            profilesState.currentSchema,
                        )
                        val canRemove = language != InputLanguage.ENGLISH && !saving
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("language-drag:${language.id}")
                                .then(dragOrderItem(dragOrder, id, editMode && enabledIds.size > 1 && !saving)),
                            shape = RoundedCornerShape(12.dp),
                            border = if (dragOrder.dragging == id) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            color = if (dragOrder.dragging == id) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("language-${language.id}")
                                    .visualMaterial(VisualStyles.current, 12.dp, level = MaterialLevel.RAISED)
                                    .heightIn(min = 68.dp)
                                    .clickable(enabled = !editMode) {
                                        page = LanguagePage.Detail(
                                            language = language,
                                            addedNow = false,
                                            previousSchemaId = selected?.schemaId,
                                        )
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(language.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        selected?.selectionLabel ?: "点开选择可用方案",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (editMode) {
                                    if (canRemove) {
                                        IconButton(
                                            onClick = { setLanguageEnabled(language, false) },
                                            modifier = Modifier.testTag("language-remove:${language.id}"),
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "移除${language.displayName}",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .reorderOnDragHandle(dragOrder, id, enabledIds.size > 1 && !saving),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.DragHandle,
                                            contentDescription = "拖动调整顺序",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "配置${language.displayName}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "add-keyboard-button") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    searchQuery = ""
                                    page = LanguagePage.AddLanguage
                                },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.testTag("language-add-button"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("添加键盘")
                            }
                        }
                    }

                    // 2. 主面板（26键 / 14键 / 9键 / 自定义面板）
                    item(key = "main-panel-section") {
                        SettingsSection(title = "主面板", searchKey = "主面板") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "主面板决定字母键位规格（26 键 / 14 键 / 9 键 / 自建面板）；各语言在下方数字面板与符号面板独立切换。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    LiveMainPanelCard(
                                        title = "26键",
                                        subtitle = "按键与手势设置",
                                        isSelected = activeLayoutId == InputLayout.QWERTY.id,
                                        rows = listOf(
                                            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
                                            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
                                            listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫"),
                                            listOf("123", "，", "␣", "。", "↵"),
                                        ),
                                        onClick = { onOpenLayout(LayoutInputCategory.Qwerty.route) },
                                    )
                                    LiveMainPanelCard(
                                        title = "14键",
                                        subtitle = "按键与合并键设置",
                                        isSelected = activeLayoutId == InputLayout.MERGED14.id,
                                        rows = listOf(
                                            listOf("QW", "ER", "TY", "UI", "OP"),
                                            listOf("AS", "DF", "GH", "JK", "L"),
                                            listOf("⇧", "ZX", "CV", "BN", "M", "⌫"),
                                            listOf("123", "，", "␣", "。", "↵"),
                                        ),
                                        onClick = { onOpenLayout(LayoutInputCategory.Nine.route) },
                                    )
                                    LiveMainPanelCard(
                                        title = "9键",
                                        subtitle = "九宫格按键与滑行",
                                        isSelected = activeLayoutId == InputLayout.T9.id,
                                        rows = listOf(
                                            listOf("ABC", "DEF", "GHI"),
                                            listOf("JKL", "MNO", "PQR"),
                                            listOf("⇧", "STU", "VWX", "YZ", "⌫"),
                                            listOf("123", "，", "␣", "。", "↵"),
                                        ),
                                        onClick = { onOpenLayout(LayoutInputCategory.Nine.route) },
                                    )
                                }
                                HorizontalDivider()
                                if (customLayouts.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        customLayouts.forEach { layout ->
                                            val previewRows = layout.rows.take(3).map { r ->
                                                r.filter { it != CustomKeyboardLayout.EMPTY_SLOT }.take(10).map { tok ->
                                                    CustomFunctionKey.fromToken(tok)?.label ?: tok.uppercase()
                                                }
                                            }.filter { it.isNotEmpty() }
                                            LiveMainPanelCard(
                                                title = layout.name,
                                                subtitle = if (layout.fullPanel) "全键盘面板" else "自定义面板",
                                                isSelected = activeCustomLayoutId == layout.id,
                                                rows = previewRows.ifEmpty { listOf(listOf("A", "B", "C")) },
                                                onClick = {
                                                    context.startActivity(
                                                        android.content.Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java)
                                                            .putExtra("layout_id", layout.id),
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(
                                            android.content.Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java)
                                                .putExtra("create_layout", true),
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("new-custom-panel"),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("新建面板")
                                }
                            }
                        }
                    }

                    // 3. 数字面板
                    item(key = "number-panel-section") {
                        var autoNumber by remember { mutableStateOf(SettingsPreferences.isAutoNumberKeyboardEnabled(context)) }
                        val activeNumberPanel = remember(inputPrefs.activeNumberPanelId, customNumberPanels) {
                            NumberPanelLayouts.resolveActive(context, inputPrefs.activeNumberPanelId)
                        }
                        SettingsSection(
                            title = "数字面板",
                            searchKey = "数字面板",
                            onReset = {
                                autoNumber = true
                                SettingsPreferences.setAutoNumberKeyboardEnabled(context, true)
                                SettingsPreferences.setNumberPadTop789(context, false)
                                SettingsPreferences.setActiveNumberPanelId(context, NumberPanelLayouts.ID_CLASSIC_123)
                                SettingsPreferences.setNumberRowEnabled(context, false)
                                SettingsPreferences.setNumberRowFullHeight(context, true)
                                message = "已重置数字面板设置"
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "选择数字面板预设或新建自定义数字面板（长按与滑动符号可在按键扩展中配置）。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier
                                        .settingsSearchAnchor("数字位置")
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("number-pad-order"),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    NumberPanelLayouts.builtinPresets.forEach { preset ->
                                        Box(Modifier.testTag("number-panel-card:${preset.id}")) {
                                            LiveNumberPanelCard(
                                                panel = preset,
                                                subtitle = preset.subtitle,
                                                isSelected = activeNumberPanel.id == preset.id,
                                                onClick = {
                                                    SettingsPreferences.setActiveNumberPanelId(context, preset.id)
                                                },
                                            )
                                        }
                                    }
                                }
                                if (customNumberPanels.isNotEmpty()) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        customNumberPanels.forEach { customPanel ->
                                            Box(Modifier.testTag("number-panel-card:${customPanel.id}")) {
                                                LiveNumberPanelCard(
                                                    panel = customPanel,
                                                    subtitle = "自定义 · 点按选用",
                                                    isSelected = activeNumberPanel.id == customPanel.id,
                                                    onClick = {
                                                        SettingsPreferences.setActiveNumberPanelId(context, customPanel.id)
                                                    },
                                                )
                                                IconButton(
                                                    onClick = { numberPanelEditor = customPanel to false },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(2.dp)
                                                        .size(28.dp)
                                                        .testTag("edit-number-panel:${customPanel.id}"),
                                                ) {
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = "编辑${customPanel.name}",
                                                        modifier = Modifier.size(16.dp),
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        numberPanelEditor = NumberPanelLayouts.freshCustom() to true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("new-custom-number-panel"),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("新建数字面板")
                                }
                                HorizontalDivider()
                                SettingsToggleItem(
                                    icon = Icons.TwoTone.Dialpad,
                                    title = "数字框自动数字面板",
                                    subtitle = "在号码、验证码等输入框里自动打开数字面板",
                                    checked = autoNumber,
                                    onCheckedChange = {
                                        autoNumber = it
                                        SettingsPreferences.setAutoNumberKeyboardEnabled(context, it)
                                    },
                                    searchKey = "数字框自动数字键盘",
                                )
                                HorizontalDivider()
                                SettingsItem(
                                    Icons.TwoTone.EmojiSymbols,
                                    "左栏符号",
                                    "数字面板左侧一列的符号",
                                    onClick = {
                                        com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor(
                                            context,
                                            com.kingzcheung.xime.ui.keyboard.SideSymbolTarget.NUMBER,
                                        )
                                    },
                                    showArrow = true,
                                    searchKey = "数字键盘左栏符号",
                                )
                                HorizontalDivider()
                                SettingsItem(
                                    Icons.TwoTone.DashboardCustomize,
                                    "数字面板按键扩展",
                                    "配置数字键与字符键的上下左右拂动及长按气泡符号",
                                    onClick = {
                                        com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor(
                                            context,
                                            com.kingzcheung.xime.ui.keyboard.SideSymbolTarget.NUMBER,
                                        )
                                    },
                                    showArrow = true,
                                )
                                HorizontalDivider()
                                SettingsToggleItem(
                                    icon = Icons.TwoTone.FormatListNumbered,
                                    title = "数字行",
                                    subtitle = "在 26 键、14 键字母上方加一排数字",
                                    checked = inputPrefs.numberRow,
                                    onCheckedChange = { SettingsPreferences.setNumberRowEnabled(context, it) },
                                    onClick = {
                                        com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor(
                                            context,
                                            com.kingzcheung.xime.ui.keyboard.SideSymbolTarget.NUMBER_ROW,
                                        )
                                    },
                                    showArrow = true,
                                )
                                HorizontalDivider()
                                var numberRowHeightPercent by remember(inputPrefs.numberRowHeightPercent) {
                                    mutableIntStateOf(inputPrefs.numberRowHeightPercent)
                                }
                                NumericSliderRow(
                                    title = "数字栏高度",
                                    value = numberRowHeightPercent.toFloat(),
                                    valueRange = 50f..120f,
                                    step = 5f,
                                    unit = "%",
                                    defaultValue = 100f,
                                    sliderTag = "number-row-height-percent-slider",
                                    onValueChange = { numberRowHeightPercent = (kotlin.math.round(it / 5f) * 5f).toInt().coerceIn(50, 120) },
                                    onValueChangeFinished = { SettingsPreferences.setNumberRowHeightPercent(context, numberRowHeightPercent) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).settingsSearchAnchor("数字栏高度"),
                                )
                            }
                        }
                    }

                    // 3. 符号面板（设置层级样式 #fg_ys_261209045119）
                    item(key = "symbol-panel-section") {
                        var tabAtBottom by remember { mutableStateOf(SettingsPreferences.isSymbolTabAtBottom(context)) }
                        var returnAfterPick by remember { mutableStateOf(SettingsPreferences.isSymbolReturnAfterPickEnabled(context)) }
                        var autoExpand by remember { mutableStateOf(SettingsPreferences.isSymbolAutoExpandEnabled(context)) }
                        var rememberExpandedHeight by remember {
                            mutableStateOf(SettingsPreferences.isSymbolRememberExpandedHeightEnabled(context))
                        }
                        SettingsSection(
                            title = "符号面板",
                            searchKey = "符号面板",
                            onReset = {
                                tabAtBottom = false
                                returnAfterPick = false
                                autoExpand = false
                                rememberExpandedHeight = false
                                SettingsPreferences.setSymbolTabAtBottom(context, false)
                                SettingsPreferences.setSymbolReturnAfterPickEnabled(context, false)
                                SettingsPreferences.setSymbolAutoExpandEnabled(context, false)
                                SettingsPreferences.setSymbolRememberExpandedHeightEnabled(context, false)
                                SettingsPreferences.setSymbolRememberedHeightDp(context, 0)
                                inputPrefs.copy(symbolPanelLongPressMs = 450).save(context)
                                message = "已重置符号面板设置"
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SymbolPanelPreviewCard(
                                    tabAtBottom = tabAtBottom,
                                )

                                SettingsSubGroupTitle("标签位置", searchKey = "标签位置")
                                HorizontalRadioRow(
                                    options = listOf(
                                        HorizontalRadioOption(false, "顶部", testTag = "symbol-tab-pos:top"),
                                        HorizontalRadioOption(true, "底部", testTag = "symbol-tab-pos:bottom"),
                                    ),
                                    selected = tabAtBottom,
                                    onSelect = { bottom ->
                                        tabAtBottom = bottom
                                        SettingsPreferences.setSymbolTabAtBottom(context, bottom)
                                    },
                                )

                                HorizontalDivider()

                                SettingsSubGroupTitle("交互与高度")
                                SettingsToggleItem(
                                    icon = Icons.TwoTone.AspectRatio,
                                    title = "记住展开高度",
                                    subtitle = "记住上次手动拖拽停驻的符号面板高度",
                                    checked = rememberExpandedHeight,
                                    onCheckedChange = {
                                        rememberExpandedHeight = it
                                        SettingsPreferences.setSymbolRememberExpandedHeightEnabled(context, it)
                                    },
                                    searchKey = "记住展开高度",
                                )
                                SettingsToggleItem(
                                    icon = Icons.TwoTone.AspectRatio,
                                    title = "打开符号面板自动展开",
                                    subtitle = "进入符号面板时自动展开完整区域",
                                    checked = autoExpand,
                                    onCheckedChange = {
                                        autoExpand = it
                                        SettingsPreferences.setSymbolAutoExpandEnabled(context, it)
                                    },
                                    searchKey = "打开符号面板自动展开",
                                )
                                SettingsToggleItem(
                                    icon = Icons.TwoTone.EmojiSymbols,
                                    title = "选完符号自动返回",
                                    subtitle = "点选符号后自动回到主键盘",
                                    checked = returnAfterPick,
                                    onCheckedChange = {
                                        returnAfterPick = it
                                        SettingsPreferences.setSymbolReturnAfterPickEnabled(context, it)
                                    },
                                    searchKey = "选完符号自动返回",
                                )
                                NumericSliderRow(
                                    title = "符号面板长按时长",
                                    value = inputPrefs.symbolPanelLongPressMs.toFloat(),
                                    valueRange = 200f..1000f,
                                    step = 50f,
                                    unit = "ms",
                                    defaultValue = 450f,
                                    onValueChange = { ms ->
                                        val snapped = com.kingzcheung.xime.ui.keyboard.normalizeSymbolPanelLongPressMs(ms.toInt())
                                        inputPrefs.copy(symbolPanelLongPressMs = snapped).save(context)
                                    },
                                    modifier = Modifier.settingsSearchAnchor("符号面板长按时长"),
                                )
                            }
                        }
                    }

                    // 5. 方案与配置
                    item(key = "scheme-config-section") {
                        SettingsSection(title = "方案与配置", searchKey = "方案与配置") {
                            SettingsItem(
                                Icons.TwoTone.Inventory,
                                "方案列表",
                                "导入、启用、停用和排序输入方案",
                                onClick = onOpenSchemaResources,
                                showArrow = true,
                            )
                            HorizontalDivider()
                            SettingsItem(
                                Icons.TwoTone.FolderOpen,
                                "配置文件",
                                "查看、编辑或管理 Rime 配置文件",
                                onClick = onOpenRimeFileBrowser,
                                showArrow = true,
                                searchKey = "RIME 配置文件",
                            )
                            HorizontalDivider()
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                Button(
                                    onClick = {
                                        if (!profilesState.isDeploying) {
                                            message = "正在重新部署..."
                                            profilesModel.deploySchema {
                                                reloadAll()
                                                message = "重新部署完成"
                                            }
                                        }
                                    },
                                    enabled = !profilesState.isDeploying,
                                    modifier = Modifier.fillMaxWidth().settingsSearchAnchor("重新部署"),
                                ) {
                                    Icon(Icons.TwoTone.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (profilesState.isDeploying) "正在重新部署..." else "重新部署")
                                }
                            }
                        }
                    }

                    item(key = "language-other-section") {
                        SettingsSection(title = "其它", searchKey = "语言方案-其它") {
                            SettingsItem(
                                Icons.TwoTone.ViewModule,
                                "双拼方案",
                                "按标签页切换、预览和自定义各种双拼方案",
                                onClick = onOpenDoublePinyin,
                                showArrow = true,
                            )
                            HorizontalDivider()
                            SettingsItem(
                                Icons.TwoTone.Extension,
                                "按键扩展",
                                "按主面板 / 新建面板 / 数字面板 / 符号面板分页配置按键扩展",
                                onClick = onOpenKeyExtensions,
                                showArrow = true,
                                searchKey = "按键扩展",
                            )
                        }
                    }

                    // 没写语言的导入方案（声笔等，GitHub #86）：在这里选一次语言，字母布局、语音、手写跟着走。
                    val unlabeled = profilesState.allSchemas.filter { it.languageAssignable }
                    if (unlabeled.isNotEmpty()) {
                        item(key = "imported-schema-language") {
                            var picking by remember { mutableStateOf<SchemaMeta?>(null) }
                            SettingsSection(title = "导入方案的语言") {
                                unlabeled.forEachIndexed { index, schema ->
                                    if (index > 0) HorizontalDivider()
                                    SettingsItem(
                                        Icons.TwoTone.Translate,
                                        schema.name,
                                        "方案没标语言，点开选择",
                                        onClick = { picking = schema },
                                        showArrow = true,
                                        status = if (schema.languageChosen || schema.language == InputLanguage.UNSPECIFIED) {
                                            schema.language.displayName
                                        } else {
                                            "${schema.language.displayName}(自动)"
                                        },
                                        searchKey = "导入方案的语言:${schema.schemaId}",
                                    )
                                }
                            }
                            picking?.let { target ->
                                SchemaLanguageDialog(
                                    target,
                                    onChosen = { language ->
                                        picking = null
                                        profilesModel.setSchemaLanguage(target.schemaId, language) {
                                            reloadAll()
                                            message = if (language == null) "已改回未标注语言"
                                            else "已设为${language.displayName}，切到这个方案时生效"
                                        }
                                    },
                                    onDismiss = { picking = null },
                                )
                            }
                        }
                    }

                    val reportText = profilesState.deployReport?.takeIf { it.isNotBlank() } ?: message
                    if (reportText.isNotEmpty()) {
                        item(key = "status-message") {
                            Text(
                                reportText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }

        LanguagePage.AddLanguage -> {
            KeyboardSettingsScaffold(
                title = "添加键盘",
                onBack = { page = LanguagePage.List },
                preview = false,
                modifier = Modifier.testTag("language-add-screen"),
            ) { modifier ->
                val trimmed = searchQuery.trim()
                val suggested = remember(languages) {
                    val priority = listOf(
                        InputLanguage.CHINESE,
                        InputLanguage.JAPANESE,
                        InputLanguage.KOREAN,
                        InputLanguage.ENGLISH,
                    )
                    val disabled = InputLanguage.supported.filter { it !in languages }
                    (priority.filter { it in disabled } + disabled).distinct().take(3)
                }
                val filtered = remember(trimmed) {
                    if (trimmed.isEmpty()) InputLanguage.supported
                    else InputLanguage.supported.filter {
                        it.displayName.contains(trimmed, ignoreCase = true) ||
                            it.id.contains(trimmed, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "search-bar") {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.fillMaxWidth().testTag("language-search-input"),
                            placeholder = { Text("搜索语言") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = if (searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "清除")
                                    }
                                }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(28.dp),
                        )
                    }

                    if (trimmed.isEmpty() && suggested.isNotEmpty()) {
                        item(key = "suggested-header") {
                            Text(
                                "建议的语言",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                            )
                        }
                        items(suggested, key = { "suggested:${it.id}" }) { language ->
                            AddLanguageRow(
                                language = language,
                                enabled = language in languages,
                                busy = saving,
                                onClick = {
                                    setLanguageEnabled(language, true) {
                                        page = LanguagePage.Detail(language, addedNow = true, previousSchemaId = null)
                                    }
                                },
                            )
                        }
                    }

                    item(key = "all-header") {
                        Text(
                            "所有语言",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }

                    items(filtered, key = { "all:${it.id}" }) { language ->
                        val alreadyEnabled = language in languages
                        AddLanguageRow(
                            language = language,
                            enabled = alreadyEnabled,
                            busy = saving,
                            onClick = {
                                if (alreadyEnabled) {
                                    page = LanguagePage.Detail(
                                        language = language,
                                        addedNow = false,
                                        previousSchemaId = remembered[language],
                                    )
                                } else {
                                    setLanguageEnabled(language, true) {
                                        page = LanguagePage.Detail(language, addedNow = true, previousSchemaId = null)
                                    }
                                }
                            },
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(key = "no-match") {
                            Text(
                                "没有找到匹配的语言",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }

        is LanguagePage.Detail -> {
            val language = current.language
            val hasEnabledForLang = availableProfiles.any { it.profile.language == language && it.profile.mode == InputMode.KEYBOARD }
            val effectivePickable = if (pickableProfiles.any { it.profile.language == language && it.profile.mode == InputMode.KEYBOARD }) {
                pickableProfiles
            } else {
                allProfiles
            }
            val selected = InputProfileSelection.preferred(
                availableProfiles,
                language,
                remembered[language],
                profilesState.currentSchema,
            ) ?: InputProfileSelection.preferred(
                effectivePickable,
                language,
                remembered[language],
                profilesState.currentSchema,
            )
            // 兜底：若已启用日语（如老版本升级或方案未写入 schema_list），自动补装日语方案文件并启用部署，避免永久转圈。
            LaunchedEffect(language, hasEnabledForLang) {
                if (language == InputLanguage.JAPANESE && !hasEnabledForLang && !com.kingzcheung.xime.BuildConfig.ELDER) {
                    withContext(Dispatchers.IO) {
                        val rimeDir = SchemaManager.getRimeDir(context)
                        if (JapaneseSchemas.ids.any { !java.io.File(rimeDir, "$it.schema.yaml").isFile }) {
                            runCatching { JapaneseSchemas.installAssets(context, rimeDir) }
                        }
                        val currentEnabled = SchemaManager.getEnabledSchemas(context)
                        val missing = JapaneseSchemas.ids.filterNot { it in currentEnabled }
                        if (missing.isNotEmpty()) {
                            SchemaManager.setEnabledSchemas(context, currentEnabled + missing)
                            SettingsPreferences.setDeploymentDone(context, false)
                        }
                    }
                    reloadAll()
                    scope.launch(Dispatchers.IO) {
                        runCatching { com.kingzcheung.xime.rime.RimeConfigHelper.prepareAutomatically(context.applicationContext) }
                        SettingsPreferences.getPrefsPublic(context).edit()
                            .putLong(LanguagePreferences.SCHEMAS_READY_KEY, System.currentTimeMillis()).apply()
                    }
                }
            }
            KeyboardSettingsScaffold(
                title = language.displayName,
                onBack = { page = LanguagePage.List },
                preview = true,
                modifier = Modifier.testTag("language-detail:${language.id}"),
            ) { modifier ->
                Column(modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = keyboardPreviewContentPadding(),
                    ) {
                        item(key = "profile-selector-card") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .visualMaterial(VisualStyles.current, 12.dp, level = MaterialLevel.RAISED)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        selected?.let { "${it.profile.layout.displayName} - ${it.schemeLabel}" } ?: "布局与方案",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    if (selected != null) {
                                        InputProfileSelectors(effectivePickable, selected) { entry ->
                                            applyProfileSelection(language, entry)
                                        }
                                    } else {
                                        var waitExpired by remember(language) { mutableStateOf(false) }
                                        LaunchedEffect(language) {
                                            waitExpired = false
                                            kotlinx.coroutines.delay(3500L)
                                            waitExpired = true
                                        }
                                        if (!waitExpired && (profilesState.isDeploying || !hasEnabledForLang)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                                Text(
                                                    "正在准备可用组合...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    "暂未检测到该语言的可用方案组合，可直接去方案列表启用或安装。",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(onClick = onOpenSchemaResources) {
                                                        Text("方案列表 ›")
                                                    }
                                                    if (language == InputLanguage.JAPANESE && !com.kingzcheung.xime.BuildConfig.ELDER) {
                                                        FilledTonalButton(
                                                            onClick = {
                                                                scope.launch {
                                                                    withContext(Dispatchers.IO) {
                                                                        val rimeDir = SchemaManager.getRimeDir(context)
                                                                        runCatching { JapaneseSchemas.installAssets(context, rimeDir) }
                                                                        val currentEnabled = SchemaManager.getEnabledSchemas(context)
                                                                        val missing = JapaneseSchemas.ids.filterNot { it in currentEnabled }
                                                                        if (missing.isNotEmpty()) {
                                                                            SchemaManager.setEnabledSchemas(context, currentEnabled + missing)
                                                                        }
                                                                    }
                                                                    reloadAll()
                                                                    profilesModel.deploySchema { reloadAll() }
                                                                }
                                                            },
                                                        ) { Text("安装日语方案") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (language == InputLanguage.JAPANESE) {
                                        JapanesePackStatus()
                                    }
                                    LetterLanguage.of(language)?.let {
                                        WordListStatus(it)
                                    }
                                }
                            }
                        }

                        item(key = "language-layout-common-settings") {
                            val detailInputPrefs = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences()
                            var numberRowHeightPercent by remember(detailInputPrefs.numberRowHeightPercent) {
                                mutableIntStateOf(detailInputPrefs.numberRowHeightPercent)
                            }
                            SettingsSection(
                                title = "常用设置",
                                searchKey = "当前语言设置",
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (language == InputLanguage.CHINESE) {
                                        SettingsToggleItem(
                                            icon = Icons.TwoTone.Translate,
                                            title = "繁体",
                                            subtitle = "候选和上屏都用繁体字",
                                            checked = detailInputPrefs.traditionalOutput,
                                            onCheckedChange = { detailInputPrefs.copy(traditionalOutput = it).save(context) },
                                            costItem = com.kingzcheung.xime.settings.PerformanceCosts.Item.TRADITIONAL,
                                        )
                                        HorizontalDivider()
                                    }
                                    if (language == InputLanguage.CHINESE || language.typesLettersDirectly) {
                                        val isChineseT9 = language == InputLanguage.CHINESE && selected?.profile?.layout == InputLayout.T9
                                        val glideChecked = when {
                                            isChineseT9 -> detailInputPrefs.t9GlideTyping
                                            language == InputLanguage.CHINESE -> detailInputPrefs.chineseGlideTyping
                                            else -> detailInputPrefs.glideTyping
                                        }
                                        val glideOption = com.kingzcheung.xime.ui.keyboard.InputGestureLock.Option.GLIDE_TYPING
                                        val glideLock = com.kingzcheung.xime.ui.keyboard.InputGestureLocks.lockFor(detailInputPrefs, glideOption, true)
                                        SettingsToggleItem(
                                            icon = Icons.TwoTone.Keyboard,
                                            title = "启用滑行输入",
                                            subtitle = if (language == InputLanguage.CHINESE) "划过键盘输入拼音词语" else "划过字母输入整个单词",
                                            checked = glideChecked,
                                            onCheckedChange = { on ->
                                                val base = when {
                                                    isChineseT9 -> detailInputPrefs.copy(t9GlideTyping = on)
                                                    language == InputLanguage.CHINESE -> detailInputPrefs.copy(chineseGlideTyping = on)
                                                    else -> detailInputPrefs.copy(glideTyping = on)
                                                }
                                                val updated = if (on) {
                                                    com.kingzcheung.xime.ui.keyboard.InputGestureLocks
                                                        .withSymbolInputMode(base, com.kingzcheung.xime.ui.keyboard.SymbolInputMode.LONG_PRESS)
                                                        .copy(cornerSymbolInput = true, crossFlickInput = false, octaFlickInput = false, letterLongPressMenu = false)
                                                } else base
                                                updated.save(context)
                                            },
                                            lockMessage = glideLock?.takeIf { !glideChecked }?.message,
                                        )
                                        HorizontalDivider()
                                    }
                                    SettingsToggleItem(
                                        icon = Icons.TwoTone.Dialpad,
                                        title = "显示数字栏",
                                        subtitle = "在主面板字母上方显示一行数字键",
                                        checked = detailInputPrefs.numberRow,
                                        onCheckedChange = { SettingsPreferences.setNumberRowEnabled(context, it) },
                                        searchKey = "显示数字栏",
                                    )
                                    HorizontalDivider()
                                    NumericSliderRow(
                                        title = "数字栏高度",
                                        value = numberRowHeightPercent.toFloat(),
                                        valueRange = 50f..120f,
                                        step = 5f,
                                        unit = "%",
                                        defaultValue = 100f,
                                        sliderTag = "number-row-height-percent-slider",
                                        onValueChange = { numberRowHeightPercent = (kotlin.math.round(it / 5f) * 5f).toInt().coerceIn(50, 120) },
                                        onValueChangeFinished = { SettingsPreferences.setNumberRowHeightPercent(context, numberRowHeightPercent) },
                                    )
                                }
                            }
                        }

                        if (language == InputLanguage.CHINESE) {
                            item(key = "chinese-language-settings") {
                                SettingsSection(title = "语言设置") {
                                    SettingsItem(
                                        Icons.TwoTone.Translate,
                                        "中文输入",
                                        "繁体、生僻字、拼音纠错、模糊音",
                                        onClick = onOpenChineseInput,
                                        showArrow = true,
                                    )
                                    HorizontalDivider()
                                    SettingsItem(
                                        Icons.TwoTone.ViewModule,
                                        "双拼方案",
                                        "选择双拼方案，或自建方案",
                                        onClick = onOpenDoublePinyin,
                                        showArrow = true,
                                    )
                                }
                            }
                        } else if (language == InputLanguage.ENGLISH) {
                            item(key = "english-input-entry") {
                                SettingsSection(title = "英文设置") {
                                    SettingsItem(
                                        Icons.TwoTone.Abc,
                                        "英文输入",
                                        "自动切英文、自动加空格、邮箱后缀",
                                        onClick = onOpenEnglishInput,
                                        showArrow = true,
                                    )
                                }
                            }
                        } else if (language == InputLanguage.JAPANESE) {
                            item(key = "japanese-layout-settings") {
                                val installedIds = remember(effectivePickable) { effectivePickable.map { it.schemaId }.toSet() }
                                val hasKana12 = "japanese_kana" in installedIds
                                val hasQwertyJa = "japanese" in installedIds || "jaroomaji" in installedIds
                                if (hasKana12 || hasQwertyJa) {
                                    var half12 by remember { mutableStateOf(SettingsPreferences.isJapaneseHalfWidthSpace(context, "12key")) }
                                    var swapStarHash by remember { mutableStateOf(SettingsPreferences.isJapaneseSwapStarHash(context)) }
                                    var halfQwerty by remember { mutableStateOf(SettingsPreferences.isJapaneseHalfWidthSpace(context, "qwerty")) }
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (hasKana12) {
                                            SettingsSection(title = "布局 - 12键假名") {
                                                SettingsToggleItem(
                                                    icon = Icons.TwoTone.Translate,
                                                    title = "使用半角空格",
                                                    subtitle = "12键假名下按空格输入半角空格",
                                                    checked = half12,
                                                    onCheckedChange = {
                                                        half12 = it
                                                        SettingsPreferences.setJapaneseHalfWidthSpace(context, "12key", it)
                                                    },
                                                    searchKey = "12键假名使用半角空格",
                                                )
                                                HorizontalDivider()
                                                SettingsToggleItem(
                                                    icon = Icons.TwoTone.ViewModule,
                                                    title = "*#互换",
                                                    subtitle = "交换 12键假名底排符号键位置",
                                                    checked = swapStarHash,
                                                    onCheckedChange = {
                                                        swapStarHash = it
                                                        SettingsPreferences.setJapaneseSwapStarHash(context, it)
                                                    },
                                                )
                                            }
                                        }
                                        if (hasQwertyJa) {
                                            SettingsSection(title = "布局 - 26键") {
                                                SettingsToggleItem(
                                                    icon = Icons.TwoTone.Translate,
                                                    title = "使用半角空格",
                                                    subtitle = "26键 日语下按空格输入半角空格",
                                                    checked = halfQwerty,
                                                    onCheckedChange = {
                                                        halfQwerty = it
                                                        SettingsPreferences.setJapaneseHalfWidthSpace(context, "qwerty", it)
                                                    },
                                                    searchKey = "26键日语使用半角空格",
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (language != InputLanguage.ENGLISH) {
                            item(key = "remove-language-action") {
                                OutlinedButton(
                                    onClick = {
                                        setLanguageEnabled(language, false) {
                                            page = LanguagePage.List
                                        }
                                    },
                                    enabled = !saving,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error,
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("language-detail-remove"),
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("移除此语言")
                                }
                            }
                        }

                        if (message.isNotEmpty()) {
                            item(key = "detail-message") {
                                Text(
                                    message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    numberPanelEditor?.let { (panel, isNew) ->
        NumberPanelEditorDialog(
            initialPanel = panel,
            isNew = isNew,
            onSaved = { saved ->
                numberPanelEditor = null
                message = "已保存并启用「${saved.name}」"
            },
            onDeleted = {
                numberPanelEditor = null
                message = "已删除自定义数字面板"
            },
            onDismiss = { numberPanelEditor = null },
        )
    }
}

@Composable
private fun AddLanguageRow(
    language: InputLanguage,
    enabled: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("language-add-item:${language.id}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .visualMaterial(VisualStyles.current, 12.dp, level = MaterialLevel.RAISED)
                .heightIn(min = 56.dp)
                .clickable(enabled = !busy, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                language.displayName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (enabled) {
                Text(
                    "已添加",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "添加${language.displayName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal const val MORE_LANGUAGES_ROW = "more-languages"

/** 收进「更多语言」的：没开启的字母类语言（西、德、法、意、俄、韩语）。开着的、中文、日语照常列出。 */
internal fun foldedLanguages(rows: List<String>, enabled: Set<InputLanguage>): List<String> =
    rows.filter { id -> enabled.none { it.id == id } && InputLanguage.fromId(id)?.let { LetterLanguage.of(it) } != null }

/** 实际列出的行：收起时只到「更多语言」那一行，展开时它下面接着列这些语言。 */
internal fun languageListRows(rows: List<String>, enabled: Set<InputLanguage>, moreOpen: Boolean): List<String> {
    val folded = foldedLanguages(rows, enabled)
    if (folded.isEmpty()) return rows
    return rows.filterNot { it in folded } + MORE_LANGUAGES_ROW + (if (moreOpen) folded else emptyList())
}

@Composable
private fun MoreLanguagesRow(folded: List<String>, open: Boolean, onToggle: () -> Unit) {
    val names = folded.mapNotNull { InputLanguage.fromId(it)?.displayName }.joinToString("、")
    Surface(modifier = Modifier.fillMaxWidth().testTag("language-more"), shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().visualMaterial(VisualStyles.current, 12.dp, level = MaterialLevel.RAISED)
            .heightIn(min = 72.dp).clickable(onClick = onToggle).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("更多语言", style = MaterialTheme.typography.titleMedium)
                Text(names, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (open) "收起更多语言" else "展开更多语言")
        }
    }
}

/** 语言卡片的顺序：启用的按拖动顺序，后面是没启用的；每种语言只出现一次（LazyColumn 的 key 不能重复）。 */
internal fun languageRows(enabledOrder: List<String>, enabled: Set<InputLanguage>): List<String> {
    val head = enabledOrder.distinct().filter { id -> enabled.any { it.id == id } }
    return head + InputLanguage.supported.map { it.id }.filterNot { it in head }
}

@Composable
private fun PreviewSymbolTabStrip(p: PreviewPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(p.text.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = p.text,
                modifier = Modifier.size(12.dp),
            )
        }
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.EmojiEmotions,
                contentDescription = null,
                tint = p.text.copy(alpha = 0.65f),
                modifier = Modifier.size(12.dp),
            )
        }
        listOf("^_^", "En", "Σ", "中").forEach { label ->
            Box(
                modifier = Modifier.padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = p.text.copy(alpha = 0.65f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(p.text.copy(alpha = 0.09f))
                .padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = p.text.copy(alpha = 0.72f),
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = "搜索",
                fontSize = 9.sp,
                color = p.text.copy(alpha = 0.65f),
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                tint = p.text.copy(alpha = 0.72f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun SymbolPanelPreviewCard(
    tabAtBottom: Boolean = false,
) {
    val p = rememberPreviewPalette()
    val keyShape = RoundedCornerShape((p.cornerDp * 0.55f).coerceAtLeast(3f).dp)
    val accentFg = accentForegroundFor(p.accent)
    val samples = listOf(
        "。" to true,
        "，" to true,
        "！" to true,
        "？" to true,
        "、" to false,
        "；" to false,
        "：" to false,
        "“”" to true,
        "（）" to true,
        "《》" to true,
        "【】" to true,
        "—" to false,
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 顶部拖动手柄指示条（同 UnifiedSymbolKeyboardLayout）
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(p.text.copy(alpha = 0.22f)),
                )
            }

            if (!tabAtBottom) PreviewSymbolTabStrip(p)

            // 符号区（分节标题 + 6 列网格 + 右侧滚动条轨道）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "符号",
                        fontSize = 9.sp,
                        color = p.text.copy(alpha = 0.52f),
                        maxLines = 1,
                    )
                    samples.chunked(6).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            row.forEach { (item, hasVariants) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = item,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.keyFontFamily,
                                        color = p.text,
                                        maxLines = 1,
                                    )
                                    if (hasVariants) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(2.dp)
                                                .size(2.5.dp)
                                                .clip(CircleShape)
                                                .background(p.text.copy(alpha = 0.35f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                // 右侧滚动条提示
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .clip(CircleShape)
                        .background(p.text.copy(alpha = 0.10f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .clip(CircleShape)
                            .background(p.text.copy(alpha = 0.35f)),
                    )
                }
            }

            if (tabAtBottom) PreviewSymbolTabStrip(p)

            // 底部功能栏：返回 / 123 / , / 空格 / . / ⌫ / ↵
            val bottomKeys = listOf(
                Triple("返回", 1.25f, true),
                Triple("123", 1.1f, true),
                Triple(",", 0.85f, false),
                Triple("␣", 2.7f, false),
                Triple(".", 0.85f, false),
                Triple("⌫", 1.15f, true),
                Triple("↵", 1.35f, true),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                bottomKeys.forEach { (label, weightVal, isFn) ->
                    val isEnter = label == "↵"
                    Box(
                        modifier = Modifier
                            .weight(weightVal)
                            .height(22.dp)
                            .clip(keyShape)
                            .background(
                                when {
                                    isEnter -> p.accent
                                    isFn -> p.special
                                    else -> p.key
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        PreviewKeyCapContent(
                            label = label,
                            fg = when {
                                isEnter -> accentFg
                                label == "␣" -> p.text.copy(alpha = 0.78f)
                                else -> p.text
                            },
                            iconSize = 11.dp,
                            fontSizeSp = 8.5f,
                            useSpaceIcon = true,
                        )
                    }
                }
            }
        }
    }
}
