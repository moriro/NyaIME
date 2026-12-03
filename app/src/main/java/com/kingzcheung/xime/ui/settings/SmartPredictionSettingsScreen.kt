package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.twotone.Backspace
import androidx.compose.material.icons.automirrored.twotone.Undo
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.twotone.FiberManualRecord
import androidx.compose.material.icons.twotone.Lock
import androidx.compose.material.icons.twotone.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.viewmodel.SmartPredictionSettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartPredictionSettingsContent(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: SmartPredictionSettingsViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var pendingImport by remember { mutableStateOf<android.net.Uri?>(null) }
    val exportFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportLearningData) }
    val importFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri -> pendingImport = uri }
    pendingImport?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("导入学习文件或文字") },
            text = { Text("新增：保留已学的，加入文件里的内容。\n替换：用文件内容替换已学的。\n也可以选普通文字文件，当作打过一遍来学。") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pendingImport = null; viewModel.importLearningData(uri, merge = false) }) { Text("替换") }
                    Button(onClick = { pendingImport = null; viewModel.importLearningData(uri, merge = true) }) { Text("新增") }
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { pendingImport = null }) { Text("取消") } }
        )
    }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { message ->
            viewModel.showToast(message)
            viewModel.clearToast()
        }
    }

    var showLlmApiDialog by remember { mutableStateOf(false) }
    var llmProvider by remember { mutableStateOf(SettingsPreferences.getLlmApiProvider(context)) }
    var llmApiUrl by remember { mutableStateOf(SettingsPreferences.getLlmApiUrl(context)) }
    var llmApiKey by remember { mutableStateOf(SettingsPreferences.getLlmApiKey(context)) }
    var llmModel by remember { mutableStateOf(SettingsPreferences.getLlmModel(context)) }
    var llmHeaders by remember { mutableStateOf(SettingsPreferences.getLlmApiHeaders(context)) }

    if (showLlmApiDialog) {
        LlmApiConfigSubPage(
            provider = llmProvider,
            apiUrl = llmApiUrl,
            apiKey = llmApiKey,
            model = llmModel,
            customHeaders = llmHeaders,
            onProviderChange = {
                llmProvider = it
                SettingsPreferences.setLlmApiProvider(context, it)
            },
            onApiUrlChange = {
                llmApiUrl = it
                SettingsPreferences.setLlmApiUrl(context, it)
            },
            onApiKeyChange = {
                llmApiKey = it
                SettingsPreferences.setLlmApiKey(context, it)
            },
            onModelChange = {
                llmModel = it
                SettingsPreferences.setLlmModel(context, it)
            },
            onHeadersChange = {
                llmHeaders = it
                SettingsPreferences.setLlmApiHeaders(context, it)
            },
            onBack = { showLlmApiDialog = false },
        )
        return
    }

    KeyboardSettingsScaffold("智能与隐私", onBack, preview = pendingImport == null && !showLlmApiDialog,
        example = if (uiState.isEnabled) com.kingzcheung.xime.keyboard.KeyboardPanelLaunch.Example.Associations
            else com.kingzcheung.xime.keyboard.KeyboardPanelLaunch.Example.Keyboard) { modifier ->
        val listState = rememberSettingsSearchListState()
        LazyColumn(
            state = listState,
            modifier = modifier.settingsGutterScroll(listState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = keyboardPreviewContentPadding(top = 8.dp, bottom = 8.dp)
        ) {
            // # 隐私
            item {
                val toggles = com.kingzcheung.xime.ui.keyboard.rememberQuickToggleStates()
                var unlearnRejected by remember { mutableStateOf(SettingsPreferences.isUnlearnRejectedCommit(context)) }
                var minLearnEnabled by remember { mutableStateOf(SettingsPreferences.isMinLearnCountEnabled(context)) }
                var minLearnCount by remember { mutableStateOf(SettingsPreferences.getMinLearnCount(context)) }
                var lockWordOrder by remember { mutableStateOf(SettingsPreferences.isLockWordOrder(context)) }
                var showLearnedMark by remember { mutableStateOf(SettingsPreferences.showLearnedMark(context)) }

                SettingsSection(title = "隐私", content = {
                    SettingsToggleItem(
                        icon = Icons.TwoTone.VisibilityOff,
                        title = "无痕模式",
                        subtitle = "不学习打过的词，不记录剪贴板",
                        checked = toggles.incognito,
                        onCheckedChange = { SettingsPreferences.setIncognito(context, it) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsToggleItem(
                        icon = Icons.AutoMirrored.TwoTone.Backspace,
                        title = "删掉刚打的词不学习",
                        subtitle = "刚上屏就删掉的词不记进词库",
                        checked = unlearnRejected,
                        onCheckedChange = {
                            unlearnRejected = it
                            SettingsPreferences.setUnlearnRejectedCommit(context, it)
                        },
                        conflictWith = if (toggles.incognito) "无痕模式" else null,
                        conflictDetail = "开启后已不记录输入轨迹",
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsToggleItem(
                        icon = Icons.TwoTone.Lock,
                        title = "输入少于 ${minLearnCount} 次的不学习",
                        searchKey = "输入少于x次的不学习",
                        subtitle = "同一词条至少输入 $minLearnCount 次后才记入自学习",
                        checked = minLearnEnabled,
                        onCheckedChange = {
                            minLearnEnabled = it
                            SettingsPreferences.setMinLearnCountEnabled(context, it)
                        },
                        conflictWith = if (toggles.incognito) "无痕模式" else null,
                        conflictDetail = "开启后不记录任何新词",
                    )
                    if (minLearnEnabled && !toggles.incognito) {
                        NumericSliderRow(
                            title = "最少输入次数",
                            value = minLearnCount.toFloat(),
                            valueRange = 2f..10f,
                            step = 1f,
                            unit = "次",
                            defaultValue = SettingsPreferences.DEFAULT_MIN_LEARN_COUNT.toFloat(),
                            onValueChange = { minLearnCount = kotlin.math.round(it).toInt().coerceIn(2, 10) },
                            onValueChangeFinished = { SettingsPreferences.setMinLearnCount(context, minLearnCount) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsToggleItem(
                        icon = Icons.TwoTone.Lock,
                        title = "固定词序",
                        searchKey = "固定词序",
                        subtitle = "候选顺序固定，不随使用改变，也不记新词",
                        checked = lockWordOrder,
                        onCheckedChange = {
                            lockWordOrder = it
                            SettingsPreferences.setLockWordOrder(context, it)
                        },
                        conflictWith = if (toggles.incognito) "无痕模式" else null,
                        conflictDetail = "开启后不会调整词序或记新词",
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsToggleItem(
                        icon = Icons.TwoTone.FiberManualRecord,
                        title = "显示自学习角标",
                        searchKey = "显示自学习角标",
                        subtitle = "学到的词在候选右上角显示小圆点",
                        checked = showLearnedMark,
                        onCheckedChange = {
                            showLearnedMark = it
                            SettingsPreferences.setShowLearnedMark(context, it)
                        },
                    )
                })
            }

            // # 非LLM联想
            item {
                var spaceCommitEnabled by remember {
                    mutableStateOf(SettingsPreferences.isSpaceCommitAssociationEnabled(context))
                }
                var singleMode by remember {
                    mutableStateOf(SettingsPreferences.isSingleAssociationMode(context))
                }
                var smartRanking by remember {
                    mutableStateOf(SettingsPreferences.isSmartCandidateRankingEnabled(context))
                }
                Column {
                    SettingsSection(title = "非LLM联想", content = {
                        Row(
                            modifier = Modifier.settingsSearchAnchor("智能联想")
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "智能联想",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "上屏后接着给出下一个词；英文直接输入时补全单词",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PerformanceCostNote(com.kingzcheung.xime.settings.PerformanceCosts.Item.PREDICTION)
                            }
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Switch(
                                    checked = uiState.isEnabled,
                                    onCheckedChange = { viewModel.setEnabled(it) },
                                    colors = SwitchDefaults.colors()
                                )
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        SettingsToggleItem(
                            icon = Icons.TwoTone.AutoAwesome,
                            title = "单次联想",
                            subtitle = "选一个联想词就停，下次打字再出",
                            checked = uiState.isEnabled && singleMode,
                            onCheckedChange = { on ->
                                singleMode = on
                                SettingsPreferences.setAssociationSingleMode(context, on)
                            },
                            lockMessage = if (!uiState.isEnabled) "需先开启「智能联想」" else null,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        SettingsToggleItem(
                            icon = Icons.TwoTone.AutoAwesome,
                            title = "连续联想",
                            subtitle = "选了联想词后接着出下一批，接不上时自动停",
                            checked = uiState.isEnabled && !singleMode,
                            onCheckedChange = { on ->
                                singleMode = !on
                                SettingsPreferences.setAssociationSingleMode(context, !on)
                            },
                            lockMessage = if (!uiState.isEnabled) "需先开启「智能联想」" else null,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        SettingsToggleItem(
                            icon = Icons.TwoTone.AutoAwesome,
                            title = "空格上屏联想候选",
                            subtitle = "有联想词时，按空格上屏第一个",
                            checked = spaceCommitEnabled,
                            onCheckedChange = {
                                spaceCommitEnabled = it
                                SettingsPreferences.setSpaceCommitAssociationEnabled(context, it)
                            },
                            lockMessage = if (!uiState.isEnabled) "需先开启「智能联想」" else null,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        SettingsToggleItem(
                            icon = Icons.TwoTone.AutoAwesome,
                            title = "候选词智能排序",
                            subtitle = "按上下文与常用搭配动态优化候选词与联想排序",
                            checked = smartRanking,
                            onCheckedChange = {
                                smartRanking = it
                                SettingsPreferences.setSmartCandidateRankingEnabled(context, it)
                            },
                        )
                    })
                    SettingsNote("退格直接删字、删字后给同音字在「键盘手势 › 删除键」。", jumps = listOf("键盘手势 › 删除键"))
                }
            }

            // # LLM
            item {
                val configured = llmApiUrl.isNotBlank() && llmApiKey.isNotBlank()
                SettingsSection(title = "LLM", content = {
                    SettingsItem(
                        icon = Icons.TwoTone.AutoAwesome,
                        title = "API配置",
                        searchKey = "API配置",
                        subtitle = if (configured) {
                            listOf(llmModel.ifBlank { "默认模型" }, llmApiUrl).joinToString(" · ")
                        } else {
                            "配置接口地址、API Key 与模型名称"
                        },
                        status = if (configured) "已配置" else "未配置",
                        onClick = { showLlmApiDialog = true },
                        showArrow = true,
                    )
                })
            }

            item {
                LearningDataControls(
                    unique = uiState.cacheSize, observations = uiState.observations,
                    profileSize = uiState.profileSize, busy = uiState.isSaving,
                    status = uiState.learningStatus,
                    onSave = viewModel::saveUserData, onRefresh = viewModel::refreshCacheSize,
                    onExport = { exportFile.launch("NyaIME-personal-learning.json") },
                    // 不按类型筛：md、srt 等在很多手机上没有 text/plain 类型，选了再看内容是不是文字（用户 11-15：md 都选不了）
                    onImport = { importFile.launch(arrayOf("*/*")) }
                )
            }
        }
    }
}

@Composable
private fun AssociationModeRow(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.settingsSearchAnchor(title)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioButton(selected = isSelected, onClick = onClick)
    }
}

@Composable
internal fun LearningDataControls(
    unique: Int, observations: Long, profileSize: Int, busy: Boolean, status: String,
    onSave: () -> Unit, onRefresh: () -> Unit, onExport: () -> Unit, onImport: () -> Unit,
) {
    SettingsSection(title = "用户学习数据") {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("本机学习：$unique 种组合 · 累计 $observations 次")
            Text("个人语料方案：$profileSize 条联想", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("打字时自动学习，可导入导出。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Stack actions so large fonts and narrow keyboards cannot clip labels.
            Button(onClick = onExport, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("导出文件") }
            OutlinedButton(onClick = onImport, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("导入学习文件") }
            if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private data class LlmProviderPreset(
    val name: String,
    val baseUrl: String,
    val defaultModel: String,
    val hint: String,
)

private val LlmProviderPresets = listOf(
    LlmProviderPreset("自定义兼容接口", "", "", "讯飞星火 X2 对应 spark-api-open.xf-yun.com。"),
    LlmProviderPreset("DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat", "DeepSeek 官方 OpenAI 兼容接口。"),
    LlmProviderPreset("硅基流动 (SiliconFlow)", "https://api.siliconflow.cn/v1", "Qwen/Qwen2.5-7B-Instruct", "硅基流动 OpenAI 兼容接口。"),
    LlmProviderPreset("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini", "OpenAI 官方接口。"),
    LlmProviderPreset("Gemini (OpenAI 兼容)", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash", "Google Gemini OpenAI 兼容接口。"),
    LlmProviderPreset("讯飞星火 X2", "https://spark-api-open.xf-yun.com/v1", "4.0Ultra", "讯飞星火 OpenAI 兼容接口。"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LlmApiConfigSubPage(
    provider: String,
    apiUrl: String,
    apiKey: String,
    model: String,
    customHeaders: String,
    onProviderChange: (String) -> Unit,
    onApiUrlChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onHeadersChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)
    val context = LocalContext.current
    val codeFont = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf(com.kingzcheung.xime.settings.LlmApiProfiles.loadAll(context)) }
    var activeProfileId by remember { mutableStateOf(com.kingzcheung.xime.settings.LlmApiProfiles.getActiveId(context)) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var profileNameDraft by remember { mutableStateOf("") }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var fetchingModels by remember { mutableStateOf(false) }
    var modelList by remember { mutableStateOf<List<String>>(emptyList()) }
    var modelPickerExpanded by remember { mutableStateOf(false) }
    var modelsMessage by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val selectedPreset = LlmProviderPresets.firstOrNull { it.name == provider } ?: LlmProviderPresets.first()

    androidx.compose.material3.Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text("API配置") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = onBack) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        ) {
            item {
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("已保存配置方案", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                Text(
                                    "保存多组 API（如 DeepSeek、Gemini、本地 Ollama）并一键切换",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val active = profiles.firstOrNull { it.id == activeProfileId }
                                    profileNameDraft = active?.name
                                        ?: listOf(provider, model).filter { it.isNotBlank() }.joinToString(" · ").take(24)
                                    showSaveProfileDialog = true
                                },
                            ) {
                                Text("存为方案")
                            }
                        }
                        if (profiles.isEmpty()) {
                            Text(
                                "尚未保存方案。填好下方参数后点击「存为方案」即可收藏。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                profiles.forEach { profile ->
                                    val selected = profile.id == activeProfileId
                                    androidx.compose.material3.Surface(
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                            .clickable {
                                                com.kingzcheung.xime.settings.LlmApiProfiles.applyToSettings(context, profile)
                                                activeProfileId = profile.id
                                                onProviderChange(profile.provider)
                                                onApiUrlChange(profile.apiUrl)
                                                onApiKeyChange(profile.apiKey)
                                                onModelChange(profile.model)
                                                onHeadersChange(profile.customHeaders)
                                                testResult = null
                                                modelsMessage = null
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    text = profile.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val meta = listOf(profile.provider, profile.model).filter { it.isNotBlank() }.joinToString(" · ")
                                                if (meta.isNotEmpty()) {
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "当前方案",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            androidx.compose.material3.TextButton(
                                                onClick = {
                                                    val next = com.kingzcheung.xime.settings.LlmApiProfiles.delete(profiles, profile.id)
                                                    profiles = next
                                                    com.kingzcheung.xime.settings.LlmApiProfiles.saveAll(context, next)
                                                    if (activeProfileId == profile.id) {
                                                        activeProfileId = null
                                                        com.kingzcheung.xime.settings.LlmApiProfiles.setActiveId(context, null)
                                                    }
                                                },
                                            ) {
                                                Text("删除", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // 服务商下拉框
                        androidx.compose.material3.ExposedDropdownMenuBox(
                            expanded = providerMenuExpanded,
                            onExpandedChange = { providerMenuExpanded = !providerMenuExpanded },
                        ) {
                            androidx.compose.material3.OutlinedTextField(
                                value = provider,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("服务商") },
                                trailingIcon = {
                                    androidx.compose.material3.ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuExpanded)
                                },
                                supportingText = { Text(selectedPreset.hint) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable),
                            )
                            ExposedDropdownMenu(
                                expanded = providerMenuExpanded,
                                onDismissRequest = { providerMenuExpanded = false },
                            ) {
                                LlmProviderPresets.forEach { preset ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = { Text(preset.name) },
                                        onClick = {
                                            providerMenuExpanded = false
                                            onProviderChange(preset.name)
                                            if (preset.baseUrl.isNotEmpty()) onApiUrlChange(preset.baseUrl)
                                            if (preset.defaultModel.isNotEmpty() && model.isBlank()) onModelChange(preset.defaultModel)
                                        },
                                    )
                                }
                            }
                        }

                        // API 密钥
                        androidx.compose.material3.OutlinedTextField(
                            value = apiKey,
                            onValueChange = onApiKeyChange,
                            label = { Text("API 密钥") },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                            singleLine = true,
                            visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None
                                else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            trailingIcon = {
                                androidx.compose.material3.IconButton(onClick = { showKey = !showKey }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = if (showKey) Icons.TwoTone.VisibilityOff else androidx.compose.material.icons.Icons.Default.Visibility,
                                        contentDescription = if (showKey) "隐藏密钥" else "显示密钥",
                                    )
                                }
                            },
                            supportingText = { Text("只存在这台手机里，不进备份，只发给下面的接口地址") },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // 接口地址
                        androidx.compose.material3.OutlinedTextField(
                            value = apiUrl,
                            onValueChange = onApiUrlChange,
                            label = { Text("接口地址") },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                            singleLine = true,
                            supportingText = {
                                Text("OpenAI 兼容接口，到 /v1 为止。例：https://api.deepseek.com/v1、https://api.siliconflow.cn/v1")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // 模型 + 获取模型列表按钮
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
                                androidx.compose.material3.OutlinedTextField(
                                    value = model,
                                    onValueChange = onModelChange,
                                    label = { Text("模型") },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                                    singleLine = true,
                                    supportingText = { Text("例：gpt-4o-mini、deepseek-chat、Qwen/Qwen2.5-7B-Instruct") },
                                    trailingIcon = if (modelList.isNotEmpty()) {
                                        {
                                            androidx.compose.material3.IconButton(onClick = { modelPickerExpanded = true }) {
                                                androidx.compose.material3.Icon(
                                                    imageVector = androidx.compose.material.icons.Icons.Default.ArrowDropDown,
                                                    contentDescription = "选择模型",
                                                )
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                androidx.compose.material3.DropdownMenu(
                                    expanded = modelPickerExpanded && modelList.isNotEmpty(),
                                    onDismissRequest = { modelPickerExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.85f),
                                ) {
                                    modelList.forEach { item ->
                                        androidx.compose.material3.DropdownMenuItem(
                                            text = { Text(item, fontFamily = codeFont, style = MaterialTheme.typography.bodySmall) },
                                            onClick = {
                                                onModelChange(item)
                                                modelPickerExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    fetchingModels = true
                                    modelsMessage = null
                                    scope.launch {
                                        val (models, err) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            fetchLlmModels(apiUrl, apiKey, customHeaders)
                                        }
                                        fetchingModels = false
                                        if (err != null) {
                                            modelsMessage = err
                                        } else if (models.isEmpty()) {
                                            modelsMessage = "接口未返回可用模型列表"
                                        } else {
                                            modelList = models
                                            modelsMessage = "已获取 ${models.size} 个模型，点击下方或下拉选择"
                                            modelPickerExpanded = true
                                        }
                                    }
                                },
                                enabled = !fetchingModels && apiUrl.isNotBlank(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (fetchingModels) "正在获取模型列表…" else "获取模型列表")
                            }
                            if (!modelsMessage.isNullOrBlank()) {
                                Text(
                                    text = modelsMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (modelList.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        // 自定义请求头
                        androidx.compose.material3.OutlinedTextField(
                            value = customHeaders,
                            onValueChange = onHeadersChange,
                            label = { Text("自定义请求头") },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                            minLines = 2,
                            maxLines = 5,
                            supportingText = {
                                Text("可不填。每行一个「名字: 值」；和默认的同名就替换（如 Authorization），值留空就不发这个头")
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        // 测试接口
                        Button(
                            onClick = {
                                testing = true
                                testResult = null
                                scope.launch {
                                    testResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        testLlmApiConnection(apiUrl, apiKey, model, customHeaders)
                                    }
                                    testing = false
                                }
                            },
                            enabled = !testing && apiUrl.isNotBlank(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(if (testing) "正在测试接口…" else "测试接口")
                        }
                        testResult?.let { (ok, msg) ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveProfileDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            title = { Text("保存为配置方案") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = profileNameDraft,
                    onValueChange = { profileNameDraft = it },
                    label = { Text("方案名称（同名会覆盖）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val (next, saved) = com.kingzcheung.xime.settings.LlmApiProfiles.upsert(
                            existing = profiles,
                            name = profileNameDraft,
                            provider = provider,
                            apiUrl = apiUrl,
                            apiKey = apiKey,
                            model = model,
                            customHeaders = customHeaders,
                        )
                        profiles = next
                        activeProfileId = saved.id
                        com.kingzcheung.xime.settings.LlmApiProfiles.saveAll(context, next)
                        com.kingzcheung.xime.settings.LlmApiProfiles.setActiveId(context, saved.id)
                        showSaveProfileDialog = false
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showSaveProfileDialog = false }) { Text("取消") }
            },
        )
    }
}

private fun parseCustomHeaders(raw: String): LinkedHashMap<String, String> {
    val map = LinkedHashMap<String, String>()
    raw.lines().forEach { line ->
        val idx = line.indexOf(':')
        if (idx <= 0) return@forEach
        val name = line.substring(0, idx).trim()
        val value = line.substring(idx + 1).trim()
        if (name.isNotEmpty()) map[name] = value
    }
    return map
}

private fun applyLlmHeaders(conn: java.net.HttpURLConnection, apiKey: String, customHeadersRaw: String) {
    val merged = LinkedHashMap<String, String>()
    if (apiKey.isNotBlank()) merged["Authorization"] = "Bearer ${apiKey.trim()}"
    merged["Accept"] = "application/json"
    val custom = parseCustomHeaders(customHeadersRaw)
    for ((name, value) in custom) {
        val existingKey = merged.keys.firstOrNull { it.equals(name, ignoreCase = true) }
        if (existingKey != null) merged.remove(existingKey)
        if (value.isNotEmpty()) merged[name] = value
    }
    merged.forEach { (k, v) -> conn.setRequestProperty(k, v) }
}

private fun fetchLlmModels(baseUrlRaw: String, apiKey: String, customHeadersRaw: String): Pair<List<String>, String?> {
    val base = baseUrlRaw.trim().trimEnd('/')
    if (base.isEmpty()) return emptyList<String>() to "请先填写接口地址"
    val endpoint = if (base.endsWith("/models")) base else "$base/models"
    return runCatching {
        val conn = (java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            applyLlmHeaders(this, apiKey, customHeadersRaw)
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                return emptyList<String>() to "获取失败（HTTP $code）：${body.take(120)}"
            }
            val models = LinkedHashSet<String>()
            val trimmed = body.trim()
            if (trimmed.startsWith("{")) {
                val root = org.json.JSONObject(trimmed)
                val data = root.optJSONArray("data") ?: root.optJSONArray("models")
                if (data != null) {
                    for (i in 0 until data.length()) {
                        val entry = data.opt(i)
                        val id = when (entry) {
                            is org.json.JSONObject -> entry.optString("id").ifEmpty { entry.optString("name").removePrefix("models/") }
                            is String -> entry
                            else -> ""
                        }.trim()
                        if (id.isNotEmpty()) models += id
                    }
                }
            } else if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val entry = arr.opt(i)
                    val id = when (entry) {
                        is org.json.JSONObject -> entry.optString("id").ifEmpty { entry.optString("name") }
                        is String -> entry
                        else -> ""
                    }.trim()
                    if (id.isNotEmpty()) models += id
                }
            }
            models.sorted() to null
        } finally {
            conn.disconnect()
        }
    }.getOrElse { e ->
        emptyList<String>() to "请求异常：${e.message ?: e.javaClass.simpleName}"
    }
}

private fun testLlmApiConnection(baseUrlRaw: String, apiKey: String, model: String, customHeadersRaw: String): Pair<Boolean, String> {
    val base = baseUrlRaw.trim().trimEnd('/')
    if (base.isEmpty()) return false to "请先填写接口地址"
    // 填了模型时走最小 chat/completions 探测；未填模型时测 /models。
    if (model.isBlank()) {
        val (models, err) = fetchLlmModels(base, apiKey, customHeadersRaw)
        return if (err != null) false to err else true to "连接成功（发现 ${models.size} 个模型）"
    }
    val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
    return runCatching {
        val conn = (java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10_000
            readTimeout = 20_000
            setRequestProperty("Content-Type", "application/json")
            applyLlmHeaders(this, apiKey, customHeadersRaw)
        }
        try {
            val payload = org.json.JSONObject().apply {
                put("model", model.trim())
                put("max_tokens", 1)
                put("messages", org.json.JSONArray().put(org.json.JSONObject().apply {
                    put("role", "user")
                    put("content", "hi")
                }))
            }.toString()
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code in 200..299) true to "接口可用（HTTP $code）"
            else false to "测试失败（HTTP $code）：${body.take(140)}"
        } finally {
            conn.disconnect()
        }
    }.getOrElse { e ->
        false to "连接失败：${e.message ?: e.javaClass.simpleName}"
    }
}
