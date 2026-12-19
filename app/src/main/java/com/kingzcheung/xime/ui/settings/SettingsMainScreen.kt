package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.twotone.AppSettingsAlt
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.Build
import androidx.compose.material.icons.twotone.CloudDownload
import androidx.compose.material.icons.twotone.ContentCopy
import androidx.compose.material.icons.twotone.ContentPaste
import androidx.compose.material.icons.twotone.DataObject
import androidx.compose.material.icons.twotone.Draw
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FileDownload
import androidx.compose.material.icons.twotone.FileUpload
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.Language
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.QueryStats
import androidx.compose.material.icons.twotone.ToggleOn
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.repeatOnLifecycle
import com.kingzcheung.xime.R
import com.kingzcheung.xime.settings.BackupCategory
import com.kingzcheung.xime.settings.BackupManager
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.settings.SettingsYamlConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.i18n.UiToast
import com.kingzcheung.xime.ui.theme.IconAppearance
import com.kingzcheung.xime.ui.theme.LauncherIconPreview

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SettingsMainContent(
    onNavigateToSchema: () -> Unit,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToTheme: () -> Unit,
    onNavigateToKeyEffect: () -> Unit,
    onNavigateToLayoutDisplay: () -> Unit,
    onNavigateToDictionary: () -> Unit,
    onNavigateToPlugins: () -> Unit,
    onNavigateToModelLocal: () -> Unit = {},
    onNavigateToHandwritingTraining: () -> Unit = {},
    onNavigateToSmartPrediction: () -> Unit,
    onNavigateToSpeechToText: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToClipboard: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToHardwareKeyboard: () -> Unit = {},
    onNavigateToLanguages: () -> Unit = {},
    onNavigateToRoute: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var entryStatus by remember { mutableStateOf(readMainEntryStatus(context)) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        // 系统输入法选择框关闭、插拔键盘都不一定触发 resume，停留在本页时定时刷新。
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            while (true) { entryStatus = readMainEntryStatus(context); kotlinx.coroutines.delay(500) }
        }
    }
    val waitingModelBytes by com.kingzcheung.xime.model.DefaultModelInstaller.waitingForWifiBytes.collectAsState()
    val updateState by com.kingzcheung.xime.update.AppUpdater.state.collectAsState()
    LaunchedEffect(Unit) { com.kingzcheung.xime.update.AppUpdater.checkIfDue(context) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeBottomDp = with(density) { imeBottomPx.toDp() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var showYamlConfigDialog by remember { mutableStateOf(false) }

    if (showYamlConfigDialog) {
        SettingsYamlConfigDialog(onDismiss = { showYamlConfigDialog = false })
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            MediumTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LauncherIconPreview(
                            preset = IconAppearance.selectedPreset,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = "NyaIME",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                            Text(
                                text = "v${AppInfo.versionName}",
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = "(${AppInfo.releaseDate})",
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    TypingStatsTitleEntry { onNavigateToRoute(SettingsRoutes.TypingStats) }
                    IconButton(onClick = { showYamlConfigDialog = true }) {
                        Icon(
                            imageVector = Icons.TwoTone.DataObject,
                            contentDescription = "设置配置文件",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    navigationIconContentColor = Color.Unspecified,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = Color.Unspecified
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.settingsGutterScroll(listState, scrollBehavior.nestedScrollConnection)
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = maxOf(innerPadding.calculateBottomPadding(), imeBottomDp),
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { SettingsSearchField(searchQuery, { searchQuery = it }) }
            if (waitingModelBytes > 0) item {
                SettingsSection(title = stringResource(R.string.section_model_download), searchKey = "模型下载", content = {
                    SettingsItem(
                        icon = Icons.TwoTone.CloudDownload,
                        title = stringResource(R.string.item_wait_wifi_title), searchKey = "等连上 Wi-Fi 再下载模型",
                        subtitle = stringResource(R.string.item_wait_wifi_summary, formatModelMegabytes(waitingModelBytes)),
                        status = stringResource(R.string.status_wait_wifi),
                        statusTone = SettingsStatusTone.WARNING,
                        onClick = { com.kingzcheung.xime.model.DefaultModelInstaller.allowMeteredDownload(context) }
                    )
                })
            }
            pendingUpdate(updateState)?.let { release -> item { AppUpdateHomeNotice(release, onNavigateToAbout) } }
            if (searchQuery.isNotBlank()) item {
                SettingsSearchResults(searchQuery) { entry ->
                    when (entry.target) {
                        SEARCH_TARGET_CUSTOM_LAYOUT -> context.startActivity(Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java))
                        else -> onNavigateToRoute(entry.target)
                    }
                }
            }

            // 1. 这里开始
            item {
                SettingsSection(title = "这里开始", searchKey = "这里开始", content = {
                    SettingsItem(
                        icon = Icons.TwoTone.AutoAwesome,
                        title = "快速设置", searchKey = "快速设置",
                        subtitle = "启用选用、语言与布局方案、手写/语音与音效振动",
                        onClick = { onNavigateToRoute(SettingsRoutes.SetupWizard) },
                        showArrow = true,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.AppSettingsAlt,
                        title = "启用输入法", searchKey = "启用输入法",
                        subtitle = stringResource(R.string.item_enable_ime_summary),
                        status = if (entryStatus.imeEnabled) stringResource(R.string.status_set) else stringResource(R.string.status_not_set),
                        statusTone = if (entryStatus.imeEnabled) SettingsStatusTone.OK else SettingsStatusTone.WARNING,
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.ToggleOn,
                        title = "选择输入法", searchKey = "选择输入法",
                        subtitle = stringResource(R.string.item_select_ime_summary),
                        status = if (entryStatus.imeSelected) stringResource(R.string.status_set) else stringResource(R.string.status_not_set),
                        statusTone = if (entryStatus.imeSelected) SettingsStatusTone.OK else SettingsStatusTone.WARNING,
                        onClick = {
                            val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                            imm.showInputMethodPicker()
                        }
                    )
                })
            }

            // 2. 基本
            item {
                SettingsSection(title = "基本", searchKey = "基本", content = {
                    SettingsItem(
                        icon = Icons.TwoTone.Language,
                        title = "语言方案", searchKey = "语言方案",
                        subtitle = "主面板、数字/符号面板、方案与配置、双拼与按键扩展",
                        onClick = onNavigateToLanguages,
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.Tune,
                        title = "常规设置", searchKey = "常规设置",
                        subtitle = "主面板手势、键盘尺寸外形、候选栏与空格手势",
                        onClick = { onNavigateToRoute(SettingsRoutes.General) },
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.Palette,
                        title = "样式偏好", searchKey = "样式偏好",
                        subtitle = "主题配色、字体、按键样式、角标轮盘气泡、候选栏与音画振动",
                        status = entryStatus.themeName,
                        onClick = { onNavigateToRoute(SettingsRoutes.StylePreferences) },
                        showArrow = true
                    )
                })
            }

            // 3. 辅助
            item {
                SettingsSection(title = "辅助", searchKey = "辅助", content = {
                    SettingsItem(
                        icon = Icons.AutoMirrored.TwoTone.MenuBook,
                        title = "词库", searchKey = "词库",
                        subtitle = "自学习管理、自定义词库导入导出与查词",
                        onClick = onNavigateToDictionary,
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.ContentPaste,
                        title = "剪贴板", searchKey = "剪贴板",
                        subtitle = stringResource(R.string.item_clipboard_summary),
                        onClick = onNavigateToClipboard,
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.AutoAwesome,
                        title = "LLM", searchKey = "LLM",
                        subtitle = "LLM 接口配置、智能补全、联想与改写规则",
                        onClick = onNavigateToSmartPrediction,
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.Draw,
                        title = "手写", searchKey = "手写",
                        subtitle = stringResource(R.string.item_handwriting_summary),
                        onClick = { onNavigateToRoute(SettingsRoutes.Handwriting) },
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    var sttEnabled by remember(entryStatus.sttEnabled) { mutableStateOf(entryStatus.sttEnabled) }
                    SettingsToggleItem(
                        icon = Icons.TwoTone.GraphicEq,
                        title = "语音", searchKey = "语音",
                        subtitle = stringResource(R.string.item_speech_summary),
                        checked = sttEnabled,
                        showArrow = true,
                        onClick = onNavigateToSpeechToText,
                        onCheckedChange = { enabled ->
                            sttEnabled = enabled
                            SettingsPreferences.setSttEnabled(context, enabled)
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    TypingStatsSmartRow { onNavigateToRoute(SettingsRoutes.TypingStats) }
                })
            }

            // 4. 相关
            item {
                SettingsSection(title = "相关", searchKey = "相关", content = {
                    SettingsItem(
                        icon = Icons.TwoTone.Extension,
                        title = "插件", searchKey = "插件",
                        subtitle = "词库、工具扩展与模型市场",
                        onClick = onNavigateToMarket,
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.VolunteerActivism,
                        title = "贡献（词库、手写、语音）", searchKey = "贡献（词库、手写、语音）",
                        subtitle = "词库、手写笔画、滑行轨迹与语音样本贡献",
                        onClick = { onNavigateToRoute(SettingsRoutes.ContributeHub) },
                        showArrow = true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SettingsItem(
                        icon = Icons.TwoTone.Build,
                        title = "维护与关于", searchKey = "维护与关于",
                        subtitle = "设置导入导出、恢复默认、性能、储存、日志与版本信息",
                        onClick = { onNavigateToRoute(SettingsRoutes.MaintenanceAbout) },
                        showArrow = true
                    )
                })
            }
        }
    }
}

/** 首页入口右侧的状态：输入法启用/选中、实体键盘连接、当前主题。 */
internal data class MainEntryStatus(
    val imeEnabled: Boolean = false,
    val imeSelected: Boolean = false,
    val keyboardConnected: Boolean = false,
    val themeName: String = "",
    val sttEnabled: Boolean = false,
)

internal fun readMainEntryStatus(context: android.content.Context): MainEntryStatus {
    val input = context.getSystemService(android.content.Context.INPUT_SERVICE) as? android.hardware.input.InputManager
    val devices: List<android.view.InputDevice> =
        input?.let { manager -> manager.inputDeviceIds.map { id -> manager.getInputDevice(id) }.filterNotNull() }.orEmpty()
    val theme = com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(SettingsPreferences.getKeyboardTheme(context)).name
    val glass = com.kingzcheung.xime.settings.FrostedGlassPreferences.read(context).enabled
    return MainEntryStatus(
        imeEnabled = isCyimeEnabled(context),
        imeSelected = isCyimeSelected(context),
        keyboardConnected = com.kingzcheung.xime.service.hasPhysicalTextKeyboard(
            devices,
            com.kingzcheung.xime.settings.HardwareKeyboardPreferences.typedKeyboards(context),
        ),
        themeName = if (glass) context.getString(R.string.status_glass_suffix, theme) else theme,
        sttEnabled = SettingsPreferences.isSttEnabled(context),
    )
}

/** 下载提示里的大小：和模型管理里写的 MB 一样按 1024 × 1024 字节算，取整。 */
internal fun formatModelMegabytes(bytes: Long): String = "${(bytes + 524_288) / 1_048_576} MB"

private val typingStatsSwitched = androidx.compose.runtime.mutableIntStateOf(0)

@androidx.compose.runtime.Composable
private fun TypingStatsSmartRow(onClick: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var enabled by remember { mutableStateOf(com.kingzcheung.xime.stats.TypingStats.isEnabled(context)) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            enabled = com.kingzcheung.xime.stats.TypingStats.isEnabled(context)
        }
    }
    SettingsToggleItem(
        icon = Icons.TwoTone.QueryStats,
        title = "统计", searchKey = "打字统计",
        subtitle = "只在本机记字数、速度和码长，不记内容",
        checked = enabled,
        showArrow = true,
        onClick = onClick,
        onCheckedChange = {
            enabled = it
            com.kingzcheung.xime.stats.TypingStats.setEnabled(context, it)
            typingStatsSwitched.intValue++
        },
        costItem = com.kingzcheung.xime.settings.PerformanceCosts.Item.TYPING_STATS,
    )
}

@androidx.compose.runtime.Composable
private fun TypingStatsTitleEntry(onClick: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    var summary by remember { mutableStateOf<com.kingzcheung.xime.stats.TypingStatsData?>(null) }
    LaunchedEffect(lifecycle, typingStatsSwitched.intValue) {
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            summary = if (!com.kingzcheung.xime.stats.TypingStats.isEnabled(context)) null
            else withContext(Dispatchers.IO) { com.kingzcheung.xime.stats.TypingStats.snapshot(context) }
        }
    }
    val stats = summary ?: return
    val today = com.kingzcheung.xime.stats.TypingStats.today()
    TextButton(onClick = onClick) {
        Text(
            "今天 ${com.kingzcheung.xime.stats.TypingStatsText.count(stats.chars(today))} 字",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsYamlConfigDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var yamlText by remember { mutableStateOf(SettingsYamlConfig.exportYaml(context)) }
    var selectedCategories by remember { mutableStateOf(BackupCategory.DEFAULT_EXPORT) }
    val pureYamlOnly = selectedCategories == setOf(BackupCategory.SETTINGS)

    val exportYamlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/yaml")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(yamlText.toByteArray(Charsets.UTF_8))
            }
            UiToast.makeText(context, "已导出设置 YAML", Toast.LENGTH_SHORT).show()
        }.onFailure {
            UiToast.makeText(context, "导出失败: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }
    val exportZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val cats = selectedCategories
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                BackupManager.exportSelectiveTo(context, uri, cats)
            }
            res.onSuccess {
                UiToast.makeText(context, "已导出所选配置 (${cats.joinToString("、") { it.label }})", Toast.LENGTH_SHORT).show()
            }.onFailure {
                UiToast.makeText(context, "导出失败: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val cats = selectedCategories
        scope.launch {
            val bytesResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                }
            }
            bytesResult.onSuccess { bytes ->
                val isZip = bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
                if (isZip) {
                    val res = withContext(Dispatchers.IO) {
                        BackupManager.importSelectiveBackup(context, bytes, cats)
                    }
                    res.onSuccess {
                        yamlText = SettingsYamlConfig.exportYaml(context)
                        com.kingzcheung.xime.ui.theme.IconAppearance.reload(context)
                        com.kingzcheung.xime.ui.theme.VisualStyles.current = SettingsPreferences.getVisualStyle(context)
                        com.kingzcheung.xime.ui.theme.KeyShapes.current = SettingsPreferences.getKeyShape(context)
                        com.kingzcheung.xime.ui.keyboard.AppFonts.reload(context)
                        UiToast.makeText(context, "已导入所选配置", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        UiToast.makeText(context, "导入失败: ${it.message}", Toast.LENGTH_LONG).show()
                    }
                } else {
                    val content = bytes.toString(Charsets.UTF_8)
                    yamlText = content
                    UiToast.makeText(context, "已读取，请核对后点“应用”", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                UiToast.makeText(context, "读取失败: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.94f),
        title = { Text("配置与导入导出") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "下方编辑器仅读写纯设置配置，不含面板、方案、扩展字符与词库。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    BackupCategory.entries.forEach { cat ->
                        val checked = cat in selectedCategories
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable {
                                    val next = if (checked) selectedCategories - cat else selectedCategories + cat
                                    selectedCategories = next.ifEmpty { setOf(cat) }
                                }
                                .padding(end = 6.dp),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    val next = if (on) selectedCategories + cat else selectedCategories - cat
                                    selectedCategories = next.ifEmpty { setOf(cat) }
                                },
                                modifier = Modifier.size(32.dp),
                            )
                            Text(cat.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("NyaIME settings YAML", yamlText))
                            UiToast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.TwoTone.ContentCopy, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("复制")
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) yamlText = clip
                            else UiToast.makeText(context, "剪贴板为空", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.TwoTone.ContentPaste, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("粘贴")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("text/*", "application/x-yaml", "application/zip", "*/*")) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.TwoTone.FileDownload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("导入")
                    }
                    OutlinedButton(
                        onClick = {
                            if (pureYamlOnly) {
                                exportYamlLauncher.launch("NyaIME-settings.yaml")
                            } else {
                                exportZipLauncher.launch("NyaIME-export.zip")
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.TwoTone.FileUpload, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("导出")
                    }
                }
                NumberedSearchableEditor(
                    text = yamlText,
                    onTextChange = { yamlText = it },
                    isYaml = true,
                    placeholderQuery = "搜索设置键…",
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    val count = SettingsYamlConfig.importYaml(context, yamlText)
                    com.kingzcheung.xime.ui.theme.IconAppearance.reload(context)
                    com.kingzcheung.xime.ui.theme.VisualStyles.current = SettingsPreferences.getVisualStyle(context)
                    com.kingzcheung.xime.ui.theme.KeyShapes.current = SettingsPreferences.getKeyShape(context)
                    com.kingzcheung.xime.ui.keyboard.AppFonts.reload(context)
                    UiToast.makeText(context, "已应用 $count 项设置", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }.onFailure {
                    UiToast.makeText(context, "配置解析失败: ${it.message}", Toast.LENGTH_LONG).show()
                }
            }) {
                Text("应用")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
    )
}
