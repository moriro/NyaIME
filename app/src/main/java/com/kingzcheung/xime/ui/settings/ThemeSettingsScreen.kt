package com.kingzcheung.xime.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.twotone.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.BlurOn
import androidx.compose.material.icons.twotone.BubbleChart
import androidx.compose.material.icons.twotone.FormatSize
import androidx.compose.material.icons.twotone.Image
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Lock
import androidx.compose.material.icons.twotone.Opacity
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Straighten
import androidx.compose.material.icons.twotone.Style
import androidx.compose.material.icons.twotone.Tune
import androidx.compose.material.icons.twotone.VerticalAlignBottom
import androidx.compose.material.icons.twotone.ViewAgenda
import androidx.compose.material.icons.twotone.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kingzcheung.xime.settings.FrostedGlassPreferences
import com.kingzcheung.xime.settings.FrostedGlassProfiles
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.theme.KeyboardColorScheme
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.viewmodel.KeyEffectSettingsViewModel
import com.kingzcheung.xime.viewmodel.ThemeSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsContent(
    onBack: () -> Unit,
    onThemeChanged: () -> Unit = {},
    onOpenCandidateStyle: () -> Unit = {},
    onOpenResize: () -> Unit = {},
    onOpenToolbarArrange: () -> Unit = {},
    onOpenBottomGap: () -> Unit = {},
) {
    var openIcons by rememberSaveable { mutableStateOf(false) }
    var expandedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    val searchRequest = SettingsSearchFocus.request
    LaunchedEffect(searchRequest) {
        if (searchRequest == null) return@LaunchedEffect
        val keys = searchRequest.keys
        when {
            keys.any { it in setOf("应用图标", "图标设置") } -> openIcons = true
            keys.any { it in setOf("显示模式", "材质效果", "玻璃效果", "液态玻璃", "液态玻璃强度", "透明度与模糊", "配色方案", "背景图片", "自定义图片", "用自己的图片", "浅色遮罩", "深色遮罩", "动态背景", "轮播图片", "键盘不透明度", "透明度") } -> {
                openIcons = false; expandedGroup = "material_color"
            }
            keys.any { it in setOf("视觉样式", "按键形状", "按键边框不透明度", "按键边框颜色", "键帽字母大小写", "功能键不显示提示字") } -> {
                openIcons = false; expandedGroup = "key_style"
            }
            keys.any { it in setOf("按键动效", "键内炫光", "键缝动效") } -> {
                openIcons = false; expandedGroup = "key_visual"
            }
            keys.any { it in setOf("键盘字体", "按键字号", "候选字大小", "字体与字号") } -> {
                openIcons = false; expandedGroup = "font_style"
            }
            keys.any { it in setOf("显示右上角标", "显示左下角标", "显示十字轮盘角标", "显示米字轮盘角标", "显示右下角圆点角标", "显示 中文-双拼 角标", "显示 日语-假名 角标", "角标不透明度", "十字拂动轮盘显示", "米字拂动轮盘显示", "拂动效果", "拂动轮盘大小", "点按气泡", "点按弹出气泡", "角标轮盘与气泡的全角字符显示包裹方块", "全角包裹方块不透明度", "角标", "轮盘", "气泡", "角标轮盘与气泡") } -> {
                openIcons = false; expandedGroup = "corners_wheels_bubbles"
            }
            keys.any { it in setOf("键盘顶部样式", "键盘底部样式", "底部圆角与透明导航栏", "调节键盘尺寸位置 ↗", "编辑工具栏 ↗", "键盘尺寸编辑", "工具栏编辑", "锁定悬浮键盘位置和大小", "底部留白校准") } -> {
                openIcons = false; expandedGroup = "keyboard_shape"
            }
        }
    }
    SettingsSubPages(if (openIcons) "icons" else null, onBack = { openIcons = false }) { shown ->
        if (shown == "icons") {
            IconSettingsContent(onBack = { openIcons = false }, onChanged = onThemeChanged)
        } else {
            ThemeSettingsPage(
                expandedGroup = expandedGroup,
                onToggleGroup = { id -> expandedGroup = if (expandedGroup == id) null else id },
                onBack = onBack,
                onThemeChanged = onThemeChanged,
                onOpenIcons = { openIcons = true },
                onOpenCandidateStyle = onOpenCandidateStyle,
                onOpenResize = onOpenResize,
                onOpenToolbarArrange = onOpenToolbarArrange,
                onOpenBottomGap = onOpenBottomGap,
            )
        }
    }
}

@Composable
private fun AppearanceGroupHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (expanded) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSettingsPage(
    expandedGroup: String?,
    onToggleGroup: (String) -> Unit,
    onBack: () -> Unit,
    onThemeChanged: () -> Unit,
    onOpenIcons: () -> Unit,
    onOpenCandidateStyle: () -> Unit,
    onOpenResize: () -> Unit,
    onOpenToolbarArrange: () -> Unit,
    onOpenBottomGap: () -> Unit,
) {
    val viewModel: ThemeSettingsViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val glass = FrostedGlassProfiles(
        rememberKeyboardInputPreferences(false).frostedGlass,
        rememberKeyboardInputPreferences(true).frostedGlass,
    )

    var previewTheme by remember { mutableStateOf<KeyboardColorScheme?>(null) }
    var showGlassSettings by remember { mutableStateOf(false) }

    val imageOn = uiState.colorTheme == com.kingzcheung.xime.ui.theme.CustomImageTheme.ID
    val schemeId = if (imageOn) com.kingzcheung.xime.ui.theme.CustomImageTheme.baseFor(context, uiState.colorTheme)
    else com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(uiState.colorTheme).id
    val schemes = uiState.colorThemes.filter { it.id != com.kingzcheung.xime.ui.theme.CustomImageTheme.ID }
    fun applyScheme(theme: KeyboardColorScheme) {
        if (imageOn && com.kingzcheung.xime.ui.theme.CustomImageTheme.canUnderlay(theme)) {
            com.kingzcheung.xime.ui.theme.CustomImageTheme.setBase(context, theme.id)
            com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
            viewModel.refreshThemes()
            viewModel.setColorTheme(com.kingzcheung.xime.ui.theme.CustomImageTheme.ID)
        } else viewModel.setColorTheme(theme.id)
    }

    KeyboardSettingsScaffold(
        title = "样式偏好",
        onBack = onBack,
        preview = previewTheme == null && !showGlassSettings,
    ) { modifier ->
        val listState = rememberSettingsSearchListState()
        val keyPrefs = rememberKeyboardInputPreferences()
        val effectViewModel: KeyEffectSettingsViewModel = viewModel()
        val effectState by effectViewModel.uiState.collectAsStateWithLifecycle()
        val fontScope = rememberCoroutineScope()
        var importedFonts by remember { mutableStateOf(com.kingzcheung.xime.ui.keyboard.AppFonts.listImportedFonts(context)) }
        var fontImportTarget by remember { mutableStateOf(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN) }
        val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            fontScope.launch {
                val res = withContext(Dispatchers.IO) {
                    com.kingzcheung.xime.ui.keyboard.AppFonts.importUserFont(context, uri)
                }
                res.onSuccess { name ->
                    importedFonts = com.kingzcheung.xime.ui.keyboard.AppFonts.listImportedFonts(context)
                    val chosen = SettingsPreferences.getKeyboardFontChoice(context)
                    val cur = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(context, fontImportTarget)
                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(context, fontImportTarget, cur.copy(choice = chosen))
                    onThemeChanged()
                    com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已导入字体：$name", android.widget.Toast.LENGTH_SHORT).show()
                }.onFailure {
                    com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "字体读取失败，请选择 TTF/OTF 字体", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
        fun launchFontImport(target: com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget) {
            fontImportTarget = target
            fontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*"))
        }

        LazyColumn(
            state = listState,
            modifier = modifier.settingsGutterScroll(listState).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = keyboardPreviewContentPadding(top = 8.dp, bottom = 16.dp),
        ) {
            // 1. 主题配色
            item(key = "style-theme-colors") {
                SettingsSection(
                    title = "主题配色",
                    searchKey = "主题配色",
                    onReset = {
                        changeAppearance(context, onThemeChanged) {
                            viewModel.setDarkMode(2)
                            FrostedGlassPreferences.saveProfiles(context, glass.withEnabled(false))
                            SettingsPreferences.setGlassLiquid(context, false)
                            keyPrefs.copy(materialMode = "none").save(context)
                            SettingsPreferences.setKeyboardOpacity(context, 1f)
                        }
                    },
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val activeScheme = schemes.firstOrNull { it.id == schemeId }
                            ?: com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(schemeId)
                        KeyboardThemeCard(
                            theme = activeScheme,
                            glass = glass,
                            isSelected = true,
                            onClick = { previewTheme = activeScheme },
                            title = activeScheme.name,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Column(Modifier.settingsSearchAnchor("显示模式", bleed = 16.dp, bleedVertical = 6.dp)) {
                            Text("显示模式", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            HorizontalRadioRow(
                                options = listOf(
                                    HorizontalRadioOption(2, "跟随系统", testTag = "dark-mode:system"),
                                    HorizontalRadioOption(0, "浅色", testTag = "dark-mode:light"),
                                    HorizontalRadioOption(1, "深色", testTag = "dark-mode:dark"),
                                ),
                                selected = uiState.darkMode,
                                onSelect = { mode -> changeAppearance(context, onThemeChanged) { viewModel.setDarkMode(mode) } },
                            )
                        }

                        HorizontalDivider()

                        Column(
                            Modifier
                                .settingsSearchAnchor("液态玻璃强度", bleed = 16.dp, bleedVertical = 6.dp)
                                .settingsSearchAnchor("透明度与模糊", bleed = 16.dp, bleedVertical = 6.dp)
                                .settingsSearchAnchor("玻璃效果", bleed = 16.dp, bleedVertical = 6.dp)
                                .settingsSearchAnchor("液态玻璃", bleed = 16.dp, bleedVertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("材质", style = MaterialTheme.typography.titleSmall)
                            val liquidOn = glass.dark.enabled && com.kingzcheung.xime.ui.theme.LiquidGlass.enabled(context)
                            val currentMaterial = when {
                                keyPrefs.materialMode == "acrylic" && glass.dark.enabled -> "acrylic"
                                liquidOn -> "liquid_glass"
                                glass.dark.enabled -> "glass"
                                else -> "none"
                            }
                            HorizontalRadioRow(
                                options = listOf(
                                    HorizontalRadioOption("none", "无", testTag = "material-mode:none"),
                                    HorizontalRadioOption("glass", "玻璃", testTag = "material-mode:glass"),
                                    HorizontalRadioOption("acrylic", "亚克力", testTag = "material-mode:acrylic"),
                                    HorizontalRadioOption("liquid_glass", "液态玻璃", testTag = "material-mode:liquid"),
                                ),
                                selected = currentMaterial,
                                onSelect = { mode ->
                                    changeAppearance(context, onThemeChanged) {
                                        when (mode) {
                                            "none" -> {
                                                FrostedGlassPreferences.saveProfiles(context, glass.withEnabled(false))
                                                SettingsPreferences.setGlassLiquid(context, false)
                                            }
                                            "glass" -> {
                                                FrostedGlassPreferences.saveProfiles(context, glass.withEnabled(true))
                                                SettingsPreferences.setGlassLiquid(context, false)
                                            }
                                            "acrylic" -> {
                                                FrostedGlassPreferences.saveProfiles(context, glass.withEnabled(true))
                                                SettingsPreferences.setGlassLiquid(context, false)
                                            }
                                            "liquid_glass" -> {
                                                FrostedGlassPreferences.saveProfiles(context, glass.withEnabled(true))
                                                SettingsPreferences.setGlassLiquid(context, true)
                                            }
                                        }
                                        keyPrefs.copy(materialMode = mode).save(context)
                                    }
                                },
                                expandedContent = if (currentMaterial != "none") {
                                    {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { showGlassSettings = true }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text("透明度与模糊", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                Text("分开调节浅色/深色背景模糊和按键透明度", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            androidx.compose.material3.TextButton(onClick = { showGlassSettings = true }) { Text("调整") }
                                        }
                                        if (currentMaterial == "liquid_glass") {
                                            val liquidStrength = com.kingzcheung.xime.ui.theme.LiquidGlass.strength(context)
                                            HorizontalDivider()
                                            Text("液态玻璃强度", style = MaterialTheme.typography.labelLarge)
                                            HorizontalRadioRow(
                                                options = com.kingzcheung.xime.ui.theme.LiquidGlassStrength.entries.map { level ->
                                                    HorizontalRadioOption(level, level.label, testTag = "liquid-glass-strength:${level.id}")
                                                },
                                                selected = liquidStrength,
                                                onSelect = { level ->
                                                    changeAppearance(context, onThemeChanged) {
                                                        SettingsPreferences.setGlassLiquidStrength(context, level.id)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                } else null,
                            )
                        }

                        HorizontalDivider()

                        Column(Modifier.settingsSearchAnchor("配色方案", bleed = 16.dp, bleedVertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("配色方案", style = MaterialTheme.typography.titleSmall)
                            schemes.chunked(3).forEach { rowThemes ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rowThemes.forEach { theme ->
                                        KeyboardThemeCard(
                                            theme = theme,
                                            glass = glass,
                                            isSelected = schemeId == theme.id,
                                            onClick = { previewTheme = theme },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    repeat(3 - rowThemes.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }

                        HorizontalDivider()

                        val imageTheme = (uiState.colorThemes.firstOrNull { it.id == uiState.colorTheme }
                            ?: com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(uiState.colorTheme))
                            .keyboardBackground?.type == "image"
                        CustomImageThemeSection(
                            currentThemeId = uiState.colorTheme,
                            imageTheme = imageTheme,
                            onUseImage = { on ->
                                changeAppearance(context, onThemeChanged) {
                                    if (on) {
                                        schemes.firstOrNull { it.id == schemeId }
                                            ?.takeIf(com.kingzcheung.xime.ui.theme.CustomImageTheme::canUnderlay)
                                            ?.let { com.kingzcheung.xime.ui.theme.CustomImageTheme.setBase(context, it.id) }
                                        com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
                                        viewModel.refreshThemes()
                                        viewModel.setColorTheme(com.kingzcheung.xime.ui.theme.CustomImageTheme.ID)
                                    } else viewModel.setColorTheme(schemeId)
                                }
                            },
                            onSaved = {
                                viewModel.refreshThemes()
                                changeAppearance(context, onThemeChanged) {
                                    viewModel.setColorTheme(com.kingzcheung.xime.ui.theme.CustomImageTheme.ID)
                                }
                            },
                            onDeleted = { baseThemeId ->
                                viewModel.refreshThemes()
                                if (uiState.colorTheme == com.kingzcheung.xime.ui.theme.CustomImageTheme.ID) {
                                    changeAppearance(context, onThemeChanged) { viewModel.setColorTheme(baseThemeId) }
                                } else onThemeChanged()
                            },
                            onImageChanged = {
                                viewModel.refreshThemes()
                                onThemeChanged()
                            },
                        )

                        OpacitySettingsSection(onChanged = onThemeChanged)
                    }
                }
            }

            // 2. 字体
            item(key = "style-fonts") {
                var mainFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN,
                        ),
                    )
                }
                var uiFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.UI,
                        ),
                    )
                }
                SettingsSection(
                    title = "字体",
                    searchKey = "字体与字号",
                    onReset = {
                        com.kingzcheung.xime.ui.keyboard.AppFonts.resetTargetStyles(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.UI,
                        )
                        mainFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN,
                        )
                        uiFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.UI,
                        )
                        onThemeChanged()
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LiveFontStyleCard(
                            mainSpec = mainFontSpec,
                            modifier = Modifier.settingsSearchAnchor("键盘字体"),
                        )
                        FontStyleSelectorCard(
                            title = "主字体",
                            value = FontStyleConfig(mainFontSpec.choice, mainFontSpec.sizeScale, mainFontSpec.weight, mainFontSpec.alpha),
                            allowInheritMain = false,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                mainFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN,
                                        mainFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.MAIN) },
                        )
                        HorizontalDivider()
                        FontStyleSelectorCard(
                            title = "界面字体",
                            value = FontStyleConfig(uiFontSpec.choice, uiFontSpec.sizeScale, uiFontSpec.weight, uiFontSpec.alpha),
                            allowInheritMain = true,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                uiFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.UI,
                                        uiFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.UI) },
                        )
                    }
                }
            }

            // 3. 按键
            item(key = "style-keys") {
                var keyFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.KEY,
                        ),
                    )
                }
                var borderOpacity by remember(keyPrefs.keyBorderOpacity) { mutableStateOf(keyPrefs.keyBorderOpacity) }
                var keyRadiusDp by remember(keyPrefs.keyCornerRadiusDp) { mutableStateOf(keyPrefs.keyCornerRadiusDp) }
                var keyTextScale by remember(keyPrefs.keyTextScale) { mutableStateOf(keyPrefs.keyTextScale) }
                SettingsSection(
                    title = "按键",
                    searchKey = "按键样式",
                    onReset = {
                        com.kingzcheung.xime.ui.keyboard.AppFonts.resetTargetStyles(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.KEY,
                        )
                        keyFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.KEY,
                        )
                        keyPrefs.copy(keyBorderOpacity = 0f, keyCornerRadiusDp = 8f, keyTextScale = 1.2f).save(context)
                        effectViewModel.setKeyAnimationEnabled(false)
                        effectViewModel.setKeyGlowEnabled(false)
                        effectViewModel.setGapLightEnabled(false)
                    },
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .settingsSearchAnchor("按键边框不透明度")
                            .settingsSearchAnchor("按键字号"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LiveKeyStyleCard(
                            cornerRadiusDp = keyRadiusDp,
                            borderOpacity = borderOpacity,
                            borderColorMode = keyPrefs.keyBorderColorMode,
                            glowEnabled = effectState.keyGlowEnabled,
                            animationEnabled = effectState.keyAnimationEnabled,
                            gapLightEnabled = effectState.gapLight.enabled,
                        )
                        FontStyleSelectorCard(
                            title = "按键字体",
                            value = FontStyleConfig(keyFontSpec.choice, keyFontSpec.sizeScale, keyFontSpec.weight, keyFontSpec.alpha),
                            allowInheritMain = true,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                keyFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.KEY,
                                        keyFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.KEY) },
                        )
                        NumericSliderRow(
                            title = "按键字号",
                            value = keyTextScale,
                            valueRange = 0.8f..1.6f,
                            step = 0.05f,
                            displayScale = 100f,
                            unit = "%",
                            defaultValue = 1.2f,
                            sliderTag = "key-text-scale-slider",
                            onValueChange = { keyTextScale = kotlin.math.round(it * 20f) / 20f },
                            onValueChangeFinished = { keyPrefs.copy(keyTextScale = keyTextScale).save(context) },
                        )
                        NumericSliderRow(
                            title = "按键圆角",
                            value = keyRadiusDp,
                            valueRange = 0f..20f,
                            step = 1f,
                            unit = "dp",
                            defaultValue = 8f,
                            sliderTag = "key-corner-radius-slider",
                            onValueChange = { keyRadiusDp = com.kingzcheung.xime.ui.keyboard.normalizeKeyCornerRadiusDp(it) },
                            onValueChangeFinished = { keyPrefs.copy(keyCornerRadiusDp = keyRadiusDp).save(context) },
                        )
                        NumericSliderRow(
                            title = "按键边框透明度",
                            subtitle = "0% 为不额外绘制边框（默认 0%）",
                            value = borderOpacity,
                            valueRange = 0f..1f,
                            step = 0.05f,
                            displayScale = 100f,
                            unit = "%",
                            defaultValue = 0f,
                            sliderTag = "key-border-opacity-slider",
                            onValueChange = { borderOpacity = com.kingzcheung.xime.ui.keyboard.normalizeKeyBorderOpacity(it) },
                            onValueChangeFinished = { keyPrefs.copy(keyBorderOpacity = borderOpacity).save(context) },
                        )
                        if (borderOpacity > 0.001f) {
                            HorizontalRadioRow(
                                options = com.kingzcheung.xime.ui.keyboard.KeyBorderColorMode.entries.map { mode ->
                                    HorizontalRadioOption(mode, mode.label, testTag = "key-border-color:${mode.name}")
                                },
                                selected = keyPrefs.keyBorderColorMode,
                                onSelect = { mode -> keyPrefs.copy(keyBorderColorMode = mode).save(context) },
                            )
                        }
                        HorizontalDivider()
                        KeyVisualEffectSettings(
                            glowEnabled = effectState.keyGlowEnabled,
                            animationEnabled = effectState.keyAnimationEnabled,
                            onGlowChange = effectViewModel::setKeyGlowEnabled,
                            onAnimationChange = effectViewModel::setKeyAnimationEnabled,
                            gapLight = effectState.gapLight,
                            onGapLightChange = effectViewModel::setGapLightEnabled,
                            onGapLightConfigChange = effectViewModel::setGapLight,
                        )
                    }
                }
            }

            // 4. 角标、轮盘、气泡
            item(key = "style-corners-wheels-bubbles") {
                var cornerFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CORNER,
                        ),
                    )
                }
                SettingsSection(
                    title = "角标、轮盘、气泡",
                    searchKey = "角标轮盘与气泡",
                    onReset = {
                        com.kingzcheung.xime.ui.keyboard.AppFonts.resetTargetStyles(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CORNER,
                        )
                        cornerFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CORNER,
                        )
                        keyPrefs.copy(
                            fullWidthCharBox = false,
                            fullWidthCharBoxOpacity = 0.55f,
                            flickVisualEffect = com.kingzcheung.xime.ui.keyboard.FlickVisualEffect.SECTOR,
                            flickWheelScale = 1f,
                            pressBubbleCornerRadiusDp = 12f,
                        ).save(context)
                        SettingsPreferences.setShowPressBubble(context, false)
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        LiveCornerWheelBubbleCard(
                            cornerOpacity = keyPrefs.cornerHintOpacity,
                            fullWidthBox = keyPrefs.fullWidthCharBox,
                            fullWidthBoxOpacity = keyPrefs.fullWidthCharBoxOpacity,
                            flickEffect = keyPrefs.flickVisualEffect,
                            pressBubbleCornerDp = keyPrefs.pressBubbleCornerRadiusDp,
                        )
                        FontStyleSelectorCard(
                            title = "角标、轮盘、气泡字体",
                            value = FontStyleConfig(cornerFontSpec.choice, cornerFontSpec.sizeScale, cornerFontSpec.weight, cornerFontSpec.alpha),
                            allowInheritMain = true,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                cornerFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CORNER,
                                        cornerFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CORNER) },
                        )
                        CornersWheelsAndBubblesSection()
                        SettingsNote(
                            "点击与滑行拂动规则见「常规设置 › 主面板输入方式」",
                            jumps = listOf("常规设置 › 主面板输入方式"),
                        )
                    }
                }
            }

            // 5. 候选栏
            item(key = "style-candidate-bar") {
                var composingFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.COMPOSING,
                        ),
                    )
                }
                var candidateFontSpec by remember {
                    mutableStateOf(
                        com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CANDIDATE,
                        ),
                    )
                }
                var candidateTextSize by remember {
                    mutableStateOf(SettingsPreferences.getCandidateTextSize(context).toFloat())
                }
                SettingsSection(
                    title = "候选栏",
                    searchKey = "样式偏好-候选栏",
                    onReset = {
                        com.kingzcheung.xime.ui.keyboard.AppFonts.resetTargetStyles(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.COMPOSING,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CANDIDATE,
                        )
                        composingFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.COMPOSING,
                        )
                        candidateFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.readTargetStyle(
                            context,
                            com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CANDIDATE,
                        )
                        SettingsPreferences.setCandidateTextSize(context, SettingsPreferences.DEFAULT_CANDIDATE_TEXT_SIZE)
                        candidateTextSize = SettingsPreferences.DEFAULT_CANDIDATE_TEXT_SIZE.toFloat()
                    },
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .settingsSearchAnchor("候选字大小"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LiveCandidateBarStyleCard(candidateTextSizeSp = candidateTextSize)
                        CandidateTextSizeCard(candidateTextSize = candidateTextSize, modifier = Modifier.fillMaxWidth())
                        FontStyleSelectorCard(
                            title = "编码字体",
                            value = FontStyleConfig(composingFontSpec.choice, composingFontSpec.sizeScale, composingFontSpec.weight, composingFontSpec.alpha),
                            allowInheritMain = true,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                composingFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.COMPOSING,
                                        composingFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.COMPOSING) },
                        )
                        HorizontalDivider()
                        FontStyleSelectorCard(
                            title = "候选字体",
                            value = FontStyleConfig(candidateFontSpec.choice, candidateFontSpec.sizeScale, candidateFontSpec.weight, candidateFontSpec.alpha),
                            allowInheritMain = true,
                            importedFonts = importedFonts,
                            onValueChange = { next ->
                                candidateFontSpec = com.kingzcheung.xime.ui.keyboard.AppFonts.FontStyleSpec(next.choice, next.sizeScale, next.weight, next.alpha)
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.keyboard.AppFonts.saveTargetStyle(
                                        context,
                                        com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CANDIDATE,
                                        candidateFontSpec,
                                    )
                                }
                            },
                            onImportFontClick = { launchFontImport(com.kingzcheung.xime.ui.keyboard.AppFonts.FontTarget.CANDIDATE) },
                        )
                        NumericSliderRow(
                            title = "候选字大小",
                            subtitle = "超过 22 时候选栏会变高",
                            value = candidateTextSize,
                            valueRange = com.kingzcheung.xime.ui.keyboard.CANDIDATE_TEXT_SIZE_MIN_SP.toFloat()..
                                com.kingzcheung.xime.ui.keyboard.CANDIDATE_TEXT_SIZE_MAX_SP.toFloat(),
                            step = 1f,
                            unit = "sp",
                            defaultValue = SettingsPreferences.DEFAULT_CANDIDATE_TEXT_SIZE.toFloat(),
                            sliderTag = "candidate-text-size-slider",
                            onValueChange = { candidateTextSize = it },
                            onValueChangeFinished = {
                                SettingsPreferences.setCandidateTextSize(context, kotlin.math.round(candidateTextSize).toInt())
                            },
                        )
                        SettingsNote(
                            "候选栏槽位顺序与按钮开关见「常规设置 › 候选栏」",
                            jumps = listOf("常规设置 › 候选栏"),
                        )
                    }
                }
            }

            // 6. 振动
            item(key = "style-vibration") {
                SettingsSection(
                    title = "振动",
                    searchKey = "振动反馈",
                    onReset = {
                        effectViewModel.setHapticMode("following_system")
                        effectViewModel.setHapticOnKeyUp(false)
                        effectViewModel.setPressDuration(0)
                        effectViewModel.setLongPressDuration(0)
                        effectViewModel.setPressAmplitude(0)
                        effectViewModel.setLongPressAmplitude(0)
                    },
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .settingsSearchAnchor("触觉反馈模式")
                            .settingsSearchAnchor("按键抬起振动")
                            .settingsSearchAnchor("按键振动振幅"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("振动反馈", style = MaterialTheme.typography.titleSmall)
                        HorizontalRadioRow(
                            options = listOf(
                                HorizontalRadioOption("following_system", "跟随系统", testTag = "haptic-mode:following_system"),
                                HorizontalRadioOption("enabled", "开", testTag = "haptic-mode:enabled"),
                                HorizontalRadioOption("disabled", "关", testTag = "haptic-mode:disabled"),
                            ),
                            selected = effectState.hapticMode,
                            onSelect = { effectViewModel.setHapticMode(it) },
                            expandedContent = { mode ->
                                if (mode != "disabled") {
                                    HorizontalCheckboxRow(
                                        options = listOf(
                                            HorizontalCheckboxOption("keyup", "按键抬起时振动", checked = effectState.hapticOnKeyUp),
                                        ),
                                        onToggle = { _, on -> effectViewModel.setHapticOnKeyUp(on) },
                                    )
                                    if (mode == "enabled") {
                                        NumericSliderRow(
                                            title = "按键振动振幅",
                                            subtitle = if (effectState.pressAmplitude == 0) "当前：系统默认" else "范围 0~255",
                                            value = effectState.pressAmplitude.toFloat(),
                                            valueRange = 0f..255f,
                                            step = 5f,
                                            defaultValue = 0f,
                                            onValueChange = { effectViewModel.setPressAmplitude(it.toInt()) },
                                        )
                                        NumericSliderRow(
                                            title = "按键振动时长",
                                            subtitle = if (effectState.pressDuration == 0) "当前：系统默认" else "单位 ms",
                                            value = effectState.pressDuration.toFloat(),
                                            valueRange = 0f..100f,
                                            step = 10f,
                                            unit = "ms",
                                            defaultValue = 0f,
                                            onValueChange = { effectViewModel.setPressDuration(it.toInt()) },
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }

            // 7. 音效
            item(key = "style-sound") {
                SettingsSection(
                    title = "音效",
                    searchKey = "按键音效",
                    onReset = {
                        effectViewModel.setSoundEnabled(false)
                        effectViewModel.setSoundVolume(50)
                    },
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .settingsSearchAnchor("启用按键音")
                            .settingsSearchAnchor("音量大小")
                            .settingsSearchAnchor("按键音色"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HorizontalCheckboxRow(
                            options = listOf(
                                HorizontalCheckboxOption("sound", "开启按键音效", checked = effectState.soundEnabled),
                            ),
                            onToggle = { _, on -> effectViewModel.setSoundEnabled(on) },
                            expandedContent = if (effectState.soundEnabled) {
                                {
                                    KeySoundStyleSetting()
                                    NumericSliderRow(
                                        title = "音量",
                                        value = effectState.soundVolume.toFloat(),
                                        valueRange = 0f..100f,
                                        step = 5f,
                                        unit = "%",
                                        defaultValue = 50f,
                                        onValueChange = { effectViewModel.setSoundVolume(it.toInt()) },
                                    )
                                    KeySoundCapturableSetting()
                                }
                            } else null,
                        )
                    }
                }
            }

            // 8. 其它（应用图标 & 背景）
            item(key = "style-other") {
                SettingsSection(
                    title = "其它",
                    searchKey = "应用图标",
                    onReset = {
                        changeAppearance(context, onThemeChanged) {
                            com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                context,
                                com.kingzcheung.xime.ui.theme.DesktopIconChoice.CUSTOM,
                            )
                            com.kingzcheung.xime.ui.theme.IconAppearance.setIconStyle(
                                context,
                                com.kingzcheung.xime.ui.theme.VisualStyle.ORIGINAL,
                            )
                            com.kingzcheung.xime.ui.theme.IconAppearance.setFramed(context, true)
                            keyPrefs.copy(appIconBackground = "default").save(context)
                        }
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("应用图标", style = MaterialTheme.typography.titleSmall)
                        val iconOption = when {
                            com.kingzcheung.xime.ui.theme.IconAppearance.followTheme -> "theme"
                            com.kingzcheung.xime.ui.theme.IconAppearance.linked -> "visual"
                            com.kingzcheung.xime.ui.theme.IconAppearance.effective == com.kingzcheung.xime.ui.theme.VisualStyle.GLASS -> "glass"
                            com.kingzcheung.xime.ui.theme.IconAppearance.effective == com.kingzcheung.xime.ui.theme.VisualStyle.NEON -> "neon"
                            else -> "default"
                        }
                        HorizontalRadioRow(
                            options = listOf(
                                HorizontalRadioOption("default", "默认"),
                                HorizontalRadioOption("theme", "跟随主题色"),
                                HorizontalRadioOption("visual", "跟随视觉样式"),
                                HorizontalRadioOption("glass", "流光玻璃"),
                                HorizontalRadioOption("neon", "霓光描边"),
                            ),
                            selected = iconOption,
                            onSelect = { opt ->
                                changeAppearance(context, onThemeChanged) {
                                    when (opt) {
                                        "theme" -> com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                            context,
                                            com.kingzcheung.xime.ui.theme.DesktopIconChoice.THEME,
                                        )
                                        "visual" -> com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                            context,
                                            com.kingzcheung.xime.ui.theme.DesktopIconChoice.VISUAL_STYLE,
                                        )
                                        "glass" -> {
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                                context,
                                                com.kingzcheung.xime.ui.theme.DesktopIconChoice.CUSTOM,
                                            )
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setIconStyle(
                                                context,
                                                com.kingzcheung.xime.ui.theme.VisualStyle.GLASS,
                                            )
                                        }
                                        "neon" -> {
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                                context,
                                                com.kingzcheung.xime.ui.theme.DesktopIconChoice.CUSTOM,
                                            )
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setIconStyle(
                                                context,
                                                com.kingzcheung.xime.ui.theme.VisualStyle.NEON,
                                            )
                                        }
                                        else -> {
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setChoice(
                                                context,
                                                com.kingzcheung.xime.ui.theme.DesktopIconChoice.CUSTOM,
                                            )
                                            com.kingzcheung.xime.ui.theme.IconAppearance.setIconStyle(
                                                context,
                                                com.kingzcheung.xime.ui.theme.VisualStyle.ORIGINAL,
                                            )
                                        }
                                    }
                                }
                            },
                        )

                        Text("应用图标背景", style = MaterialTheme.typography.titleSmall)
                        HorizontalRadioRow(
                            options = listOf(
                                HorizontalRadioOption("default", "默认(有背景)"),
                                HorizontalRadioOption("none", "无背景"),
                            ),
                            selected = if (com.kingzcheung.xime.ui.theme.IconAppearance.framed) "default" else "none",
                            onSelect = { bg ->
                                changeAppearance(context, onThemeChanged) {
                                    com.kingzcheung.xime.ui.theme.IconAppearance.setFramed(context, bg == "default")
                                    keyPrefs.copy(appIconBackground = bg).save(context)
                                }
                            },
                        )
                        HorizontalDivider()
                        InputExperienceSettings(setOf(InputExperiencePart.KEY_TEXT), "键帽字母大小写")
                    }
                }
            }
        }

        previewTheme?.let { theme ->
            ThemePreviewSheet(
                theme = theme,
                onApply = {
                    changeAppearance(context, onThemeChanged) {
                        applyScheme(theme)
                        previewTheme = null
                    }
                },
                onDismiss = { previewTheme = null },
            )
        }
        if (showGlassSettings) {
            FrostedGlassSettingsSheet(
                theme = uiState.colorThemes.firstOrNull { it.id == uiState.colorTheme }
                    ?: com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(uiState.colorTheme),
                onApply = { draftGlass ->
                    changeAppearance(context, onThemeChanged) {
                        FrostedGlassPreferences.saveProfiles(context, draftGlass)
                        showGlassSettings = false
                    }
                },
                onDismiss = { showGlassSettings = false },
            )
        }
    }
}

/**
 * 主题与外观 › 角标轮盘与气泡：
 * - # 角标：右上角标显示 / 左下角标显示 / 双拼键位显示（与角标互斥）
 * - # 轮盘：十字拂动轮盘显示 / 米字拂动轮盘显示
 * - # 气泡：点按气泡
 */
@Composable
internal fun CornersWheelsAndBubblesSection() {
    val context = LocalContext.current
    val keyPrefs = rememberKeyboardInputPreferences()
    val hints = com.kingzcheung.xime.ui.keyboard.rememberSwipeHintsEnabled()
    val dpOn = keyPrefs.doublePinyinKeyHints
    val upOn = hints.up && !dpOn
    val downOn = hints.down && !dpOn
    val crossHintsOn = keyPrefs.crossCornerHints && !dpOn
    val octaHintsOn = keyPrefs.octaCornerHints && !dpOn
    val anyCornerOn = upOn || downOn || crossHintsOn || octaHintsOn || keyPrefs.showLongPressDot || dpOn || keyPrefs.kanaDirectionHints

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSection(title = "角标") {
            Column(
                modifier = Modifier
                    .settingsSearchAnchor("角标不透明度", bleed = 16.dp, bleedVertical = 6.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalCheckboxRow(
                    options = listOf(
                        HorizontalCheckboxOption("up", "右上角标", checked = upOn, searchAnchor = "显示右上角标", testTag = "corner-hint-top-right"),
                        HorizontalCheckboxOption("down", "左下角标", checked = downOn, searchAnchor = "显示左下角标", testTag = "corner-hint-bottom-left"),
                        HorizontalCheckboxOption("cross", "十字角标", checked = crossHintsOn, searchAnchor = "显示十字轮盘角标", testTag = "corner-hint-cross"),
                        HorizontalCheckboxOption("octa", "米字角标", checked = octaHintsOn, searchAnchor = "显示米字轮盘角标", testTag = "corner-hint-octa"),
                        HorizontalCheckboxOption("dot", "右下角圆点", checked = keyPrefs.showLongPressDot, searchAnchor = "显示右下角圆点角标", testTag = "corner-hint-long-press-dot"),
                        HorizontalCheckboxOption("dp", "中文-双拼角标", checked = dpOn, searchAnchor = "显示 中文-双拼 角标", testTag = "double-pinyin-key-hints"),
                        HorizontalCheckboxOption("kana", "日语-假名角标", checked = keyPrefs.kanaDirectionHints, searchAnchor = "显示 日语-假名 角标", testTag = "kana-direction-hints"),
                    ),
                    onToggle = { id, on ->
                        when (id) {
                            "up" -> {
                                if (on && dpOn) keyPrefs.copy(doublePinyinKeyHints = false).save(context)
                                SettingsPreferences.setSwipeUpHintsEnabled(context, on)
                            }
                            "down" -> {
                                if (on && dpOn) keyPrefs.copy(doublePinyinKeyHints = false).save(context)
                                SettingsPreferences.setSwipeDownHintsEnabled(context, on)
                            }
                            "cross" -> keyPrefs.copy(
                                crossCornerHints = on,
                                octaCornerHints = if (on) false else keyPrefs.octaCornerHints,
                                doublePinyinKeyHints = if (on) false else keyPrefs.doublePinyinKeyHints,
                            ).save(context)
                            "octa" -> keyPrefs.copy(
                                octaCornerHints = on,
                                crossCornerHints = if (on) false else keyPrefs.crossCornerHints,
                                doublePinyinKeyHints = if (on) false else keyPrefs.doublePinyinKeyHints,
                            ).save(context)
                            "dot" -> keyPrefs.copy(showLongPressDot = on).save(context)
                            "dp" -> {
                                if (on) {
                                    SettingsPreferences.setSwipeUpHintsEnabled(context, false)
                                    SettingsPreferences.setSwipeDownHintsEnabled(context, false)
                                }
                                keyPrefs.copy(
                                    doublePinyinKeyHints = on,
                                    doublePinyinKeyHintsWithCorners = false,
                                    crossCornerHints = if (on) false else keyPrefs.crossCornerHints,
                                    octaCornerHints = if (on) false else keyPrefs.octaCornerHints,
                                ).save(context)
                            }
                            "kana" -> keyPrefs.copy(kanaDirectionHints = on).save(context)
                        }
                    },
                    expandedContent = if (anyCornerOn) {
                        {
                            if (dpOn) {
                                SettingsConflictNote("显示右上角标", "开启双拼角标时会暂时隐藏扩展符号角标")
                                PerformanceCostNote(com.kingzcheung.xime.settings.PerformanceCosts.Item.DOUBLE_PINYIN_KEY_HINTS)
                            }
                            var cornerOpacity by remember(keyPrefs.cornerHintOpacity) { mutableStateOf(keyPrefs.cornerHintOpacity) }
                            NumericSliderRow(
                                title = "角标不透明度",
                                subtitle = "调节所有键帽角标的透明度（0~100%，间隔 5%）",
                                value = cornerOpacity,
                                valueRange = 0f..1f,
                                step = 0.05f,
                                displayScale = 100f,
                                unit = "%",
                                defaultValue = 1f,
                                sliderTag = "corner-hint-opacity",
                                onValueChange = { cornerOpacity = com.kingzcheung.xime.ui.keyboard.normalizeCornerHintOpacity(it) },
                                onValueChangeFinished = {
                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                        .copy(cornerHintOpacity = cornerOpacity).save(context)
                                },
                            )
                        }
                    } else null,
                )
            }
        }

        SettingsSection(title = "轮盘") {
            val anyWheel = keyPrefs.flickDirectionDisc || keyPrefs.octaFlickDisc
            Column(
                modifier = Modifier
                    .settingsSearchAnchor("拂动效果", bleed = 16.dp, bleedVertical = 6.dp)
                    .settingsSearchAnchor("拂动轮盘大小", bleed = 16.dp, bleedVertical = 6.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalCheckboxRow(
                    options = listOf(
                        HorizontalCheckboxOption("cross", "十字拂动轮盘", checked = keyPrefs.flickDirectionDisc, searchAnchor = "十字拂动轮盘显示", testTag = "cross-flick-disc-toggle"),
                        HorizontalCheckboxOption("octa", "米字拂动轮盘", checked = keyPrefs.octaFlickDisc, searchAnchor = "米字拂动轮盘显示", testTag = "octa-flick-disc-toggle"),
                    ),
                    onToggle = { id, on ->
                        when (id) {
                            "cross" -> keyPrefs.copy(flickDirectionDisc = on).save(context)
                            "octa" -> keyPrefs.copy(octaFlickDisc = on).save(context)
                        }
                    },
                    expandedContent = if (anyWheel) {
                        {
                            Text("拂动效果", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            HorizontalRadioRow(
                                options = com.kingzcheung.xime.ui.keyboard.FlickVisualEffect.entries.map { effect ->
                                    HorizontalRadioOption(effect, effect.label, testTag = "flick-visual-effect:${effect.name}")
                                },
                                selected = keyPrefs.flickVisualEffect,
                                onSelect = { effect ->
                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                        .copy(flickVisualEffect = effect).save(context)
                                },
                            )
                            var wheelScale by remember(keyPrefs.flickWheelScale) { mutableStateOf(keyPrefs.flickWheelScale) }
                            NumericSliderRow(
                                title = "拂动轮盘大小",
                                subtitle = "缩放十字/米字与假名拂动方向轮盘（80%~130%，间隔 5%）",
                                value = wheelScale,
                                valueRange = 0.8f..1.3f,
                                step = 0.05f,
                                displayScale = 100f,
                                unit = "%",
                                defaultValue = 1.0f,
                                sliderTag = "flick-wheel-scale-slider",
                                onValueChange = { wheelScale = com.kingzcheung.xime.ui.keyboard.normalizeFlickWheelScale(it) },
                                onValueChangeFinished = {
                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                        .copy(flickWheelScale = wheelScale).save(context)
                                },
                            )
                        }
                    } else null,
                )
            }
        }

        SettingsSection(title = "长按效果") {
            Column(
                modifier = Modifier
                    .settingsSearchAnchor("点按气泡")
                    .settingsSearchAnchor("点按弹出气泡")
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalRadioRow(
                    options = listOf(
                        HorizontalRadioOption(false, "无", testTag = "press-bubble:off"),
                        HorizontalRadioOption(true, "气泡", testTag = "press-bubble:on"),
                    ),
                    selected = keyPrefs.showPressBubble,
                    onSelect = { on -> SettingsPreferences.setShowPressBubble(context, on) },
                    expandedContent = { on ->
                        if (on) {
                            var bubbleRadius by remember(keyPrefs.pressBubbleCornerRadiusDp) {
                                mutableStateOf(keyPrefs.pressBubbleCornerRadiusDp)
                            }
                            NumericSliderRow(
                                title = "气泡圆角",
                                subtitle = "0~24 dp，默认 12 dp",
                                value = bubbleRadius,
                                valueRange = 0f..24f,
                                step = 1f,
                                unit = "dp",
                                defaultValue = 12f,
                                sliderTag = "press-bubble-radius-slider",
                                onValueChange = {
                                    bubbleRadius = com.kingzcheung.xime.ui.keyboard.normalizePressBubbleCornerRadiusDp(it)
                                },
                                onValueChangeFinished = {
                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                        .copy(pressBubbleCornerRadiusDp = bubbleRadius).save(context)
                                },
                            )
                            PerformanceCostNote(com.kingzcheung.xime.settings.PerformanceCosts.Item.PRESS_BUBBLE)
                        } else {
                            Text(
                                "按下按键时不弹出放大字符气泡",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            }
        }

        SettingsSection(title = "全角字符区分") {
            Column(
                modifier = Modifier
                    .settingsSearchAnchor("角标轮盘与气泡的全角字符显示包裹方块", bleed = 16.dp, bleedVertical = 6.dp)
                    .settingsSearchAnchor("全角包裹方块不透明度", bleed = 16.dp, bleedVertical = 6.dp)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HorizontalCheckboxRow(
                    options = listOf(
                        HorizontalCheckboxOption("box", "全角包裹方块", subtitle = "区分全角与半角标点符号", checked = keyPrefs.fullWidthCharBox, testTag = "full-width-char-box-toggle"),
                    ),
                    onToggle = { _, on ->
                        com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                            .copy(fullWidthCharBox = on).save(context)
                    },
                    expandedContent = if (keyPrefs.fullWidthCharBox) {
                        {
                            var boxOpacity by remember(keyPrefs.fullWidthCharBoxOpacity) {
                                mutableStateOf(keyPrefs.fullWidthCharBoxOpacity)
                            }
                            NumericSliderRow(
                                title = "全角包裹方块不透明度",
                                subtitle = "0~100%，间隔 5%",
                                value = boxOpacity,
                                valueRange = 0f..1f,
                                step = 0.05f,
                                displayScale = 100f,
                                unit = "%",
                                defaultValue = 0.55f,
                                sliderTag = "full-width-char-box-opacity-slider",
                                onValueChange = { boxOpacity = (kotlin.math.round(it * 20f) / 20f).coerceIn(0f, 1f) },
                                onValueChangeFinished = {
                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                        .copy(fullWidthCharBoxOpacity = boxOpacity).save(context)
                                },
                            )
                        }
                    } else null,
                )
            }
        }
    }
}

@Composable
internal fun KeyboardTopAndBottomStyleSection() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsSection(title = "键盘顶部样式") {
            val roundedTop = com.kingzcheung.xime.ui.keyboard.rememberRoundedKeyboardTop()
            val softTopEdge = com.kingzcheung.xime.ui.keyboard.rememberGlassSoftTopEdge()
            val glassOn = rememberKeyboardInputPreferences().frostedGlass.enabled
            val topStyle = com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.of(roundedTop, softTopEdge, glassOn)
            Column(
                Modifier.settingsSearchAnchor("键盘顶部样式").fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HorizontalRadioRow(
                    options = com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.entries.map { style ->
                        val enabled = style != com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.SOFT || glassOn
                        HorizontalRadioOption(style, style.label, enabled = enabled, testTag = "keyboard-top-style:${style.name}")
                    },
                    selected = topStyle,
                    onSelect = { style ->
                        SettingsPreferences.setRoundedKeyboardTop(context, style.roundedTop)
                        SettingsPreferences.setGlassSoftTopEdge(context, style.softTopEdge)
                    },
                    expandedContent = { style ->
                        Text(
                            when (style) {
                                com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.ROUNDED -> "固定键盘顶部两角是圆角。"
                                com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.SQUARE -> "固定键盘顶部是直角。"
                                com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle.SOFT -> "固定键盘上沿渐变过渡。"
                            } + "悬浮键盘不受影响。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!glassOn) SettingsConflictNote("玻璃效果", "选择「柔化」需先开启")
                    },
                )
            }
        }
        SettingsSection(title = "键盘底部样式") {
            var rounded by remember { mutableStateOf(SettingsPreferences.roundedKeyboardBottom(context)) }
            Row(
                Modifier.settingsSearchAnchor("底部圆角与透明导航栏")
                    .fillMaxWidth()
                    .testTag("rounded-keyboard-bottom-setting")
                    .toggleable(value = rounded, role = Role.Switch, onValueChange = {
                        rounded = it
                        SettingsPreferences.setRoundedKeyboardBottom(context, it)
                    })
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("底部圆角与透明导航栏", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (rounded) "底部圆角，导航栏透明" else "底部直角，导航栏跟键盘同色",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(checked = rounded, onCheckedChange = null)
            }
        }
    }
}

/**
 * 自定义图片遮罩：统一 0~100%，间隔 5%，带直接输入框。
 */
@Composable
private fun CustomImageVeilSlider(dark: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val title = if (dark) "深色遮罩" else "浅色遮罩"
    var veil by remember { mutableStateOf(com.kingzcheung.xime.ui.theme.CustomImageTheme.veil(context, dark)) }
    NumericSliderRow(
        title = title,
        value = veil,
        valueRange = 0f..1f,
        step = 0.05f,
        displayScale = 100f,
        unit = "%",
        defaultValue = if (dark) 0.55f else 0.45f,
        onValueChange = { veil = (kotlin.math.round(it * 20f) / 20f).coerceIn(0f, 1f) },
        onValueChangeFinished = {
            changeAppearance(context, onChanged) {
                com.kingzcheung.xime.ui.theme.CustomImageTheme.setVeil(context, dark, veil)
                com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
            }
        },
        sliderTag = if (dark) "custom-image-veil-dark" else "custom-image-veil-light",
        modifier = Modifier.settingsSearchAnchor(title).padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun CustomImageThemeSection(
    currentThemeId: String,
    imageTheme: Boolean,
    onUseImage: (Boolean) -> Unit,
    onSaved: () -> Unit,
    onDeleted: (String) -> Unit,
    onImageChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasImage by remember { mutableStateOf(com.kingzcheung.xime.ui.theme.CustomImageTheme.hasImage(context)) }
    var editing by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingSlide by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val motion = com.kingzcheung.xime.ui.theme.rememberBackgroundMotionSettings()
    val slides = remember(motion.slides) { com.kingzcheung.xime.ui.theme.CustomImageTheme.slides(context, motion.slides) }
    val imageOn = currentThemeId == com.kingzcheung.xime.ui.theme.CustomImageTheme.ID
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val base = com.kingzcheung.xime.ui.theme.CustomImageTheme.baseFor(context, currentThemeId)
        scope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching { com.kingzcheung.xime.ui.theme.CustomImageTheme.importImage(context, uri) }
            }
            imported.onSuccess { editing = it to base }.onFailure {
                com.kingzcheung.xime.util.FileLogger.e("Appearance", "Custom background failed", it)
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "这张图片读不出来，换一张试试", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
    val slidePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(com.kingzcheung.xime.settings.BackgroundMotionPreferences.MAX_SLIDES),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val added = withContext(Dispatchers.IO) { com.kingzcheung.xime.ui.theme.CustomImageTheme.addSlides(context, uris) }
            if (added < uris.size) com.kingzcheung.xime.ui.i18n.UiToast.makeText(
                context,
                if (added == 0 && slides.size >= com.kingzcheung.xime.settings.BackgroundMotionPreferences.MAX_SLIDES) {
                    "最多 ${com.kingzcheung.xime.settings.BackgroundMotionPreferences.MAX_SLIDES + 1} 张"
                } else "有 ${uris.size - added} 张没有加上",
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }
    fun pickOne() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    SettingsSection(title = "背景图片") {
        val main = if (hasImage) com.kingzcheung.xime.ui.theme.CustomImageTheme.imageSource(context) else null
        if (main == null) {
            SettingsItem(
                icon = Icons.TwoTone.Image,
                title = "自定义图片",
                subtitle = "用相册里的图片做键盘背景",
                onClick = { pickOne() },
                showArrow = true,
            )
        } else {
            SettingsToggleItem(
                icon = Icons.TwoTone.Image,
                title = "自定义图片",
                subtitle = if (imageOn) "换配色时保留背景图片" else "关着时用配色的底色",
                checked = imageOn,
                onCheckedChange = onUseImage,
            )
            BackgroundImageStrip(
                main = main,
                slides = slides,
                imageOn = imageOn,
                motionOn = motion.enabled,
                onAdjust = {
                    editing = main to com.kingzcheung.xime.ui.theme.CustomImageTheme.baseFor(
                        context,
                        com.kingzcheung.xime.ui.theme.CustomImageTheme.ID,
                    )
                },
                onReplace = { pickOne() },
                onRemoveMain = {
                    if (slides.isEmpty()) confirmDelete = true
                    else scope.launch {
                        val promoted = withContext(Dispatchers.IO) {
                            runCatching { com.kingzcheung.xime.ui.theme.CustomImageTheme.promoteNextSlide(context) }
                        }
                        promoted.onSuccess { moved ->
                            if (!moved) { confirmDelete = true; return@onSuccess }
                            com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
                            onImageChanged()
                        }.onFailure {
                            com.kingzcheung.xime.util.FileLogger.e("Appearance", "Custom background promote failed", it)
                            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "没有删除成功，请重试", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                },
                onAdd = { slidePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                onRemoveSlide = { src -> scope.launch(Dispatchers.IO) { com.kingzcheung.xime.ui.theme.CustomImageTheme.removeSlide(context, src) } },
                onAdjustSlide = { src -> editingSlide = src },
                onApplySlideToOthers = { src ->
                    scope.launch(Dispatchers.IO) {
                        val placement = com.kingzcheung.xime.ui.theme.CustomImageTheme.slidePlacement(context, src)
                        runCatching {
                            slides.filter { it != src }.forEach {
                                com.kingzcheung.xime.settings.BackgroundMotionPreferences.setSlidePlacement(context, it, placement)
                            }
                        }.onFailure { com.kingzcheung.xime.util.FileLogger.e("Appearance", "Slide placement save failed", it) }
                    }
                },
            )
            if (imageOn) {
                Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
                    Text("遮罩", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp))
                    Text(
                        "越高图片越淡、字越清楚（0~100%，间隔 5%）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    CustomImageVeilSlider(dark = false, onChanged = onImageChanged)
                    CustomImageVeilSlider(dark = true, onChanged = onImageChanged)
                }
            }
        }
        if (imageTheme) BackgroundMotionSettingsItems()
    }
    editing?.let { (src, base) ->
        val existing = src == com.kingzcheung.xime.ui.theme.CustomImageTheme.imageSource(context)
        CustomImageEditorSheet(
            src = src,
            baseThemeId = base,
            initial = if (existing) com.kingzcheung.xime.ui.theme.CustomImageTheme.placement(context)
            else com.kingzcheung.xime.ui.theme.ThemeImagePlacement.DEFAULT,
            onConfirm = { placement ->
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        runCatching { com.kingzcheung.xime.ui.theme.CustomImageTheme.commit(context, src, base, placement) }
                    }
                    saved.onSuccess {
                        com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
                        hasImage = true
                        editing = null
                        onSaved()
                    }.onFailure {
                        com.kingzcheung.xime.util.FileLogger.e("Appearance", "Custom background save failed", it)
                        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "图片没有保存成功，请重试", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = {
                editing = null
                scope.launch(Dispatchers.IO) { com.kingzcheung.xime.ui.theme.CustomImageTheme.discard(context, src) }
            },
        )
    }
    editingSlide?.let { src ->
        CustomImageEditorSheet(
            src = src,
            baseThemeId = com.kingzcheung.xime.ui.theme.CustomImageTheme.baseFor(context, com.kingzcheung.xime.ui.theme.CustomImageTheme.ID),
            initial = remember(src) { com.kingzcheung.xime.ui.theme.CustomImageTheme.slidePlacement(context, src) },
            onConfirm = { placement ->
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        runCatching { com.kingzcheung.xime.settings.BackgroundMotionPreferences.setSlidePlacement(context, src, placement) }
                    }
                    saved.onSuccess { editingSlide = null }.onFailure {
                        com.kingzcheung.xime.util.FileLogger.e("Appearance", "Slide placement save failed", it)
                        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "没有保存成功，请重试", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            },
            onDismiss = { editingSlide = null },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除图片") },
            text = { Text("这是最后一张，删掉后就没有背景图片了。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    scope.launch {
                        val deleted = withContext(Dispatchers.IO) {
                            runCatching { com.kingzcheung.xime.ui.theme.CustomImageTheme.delete(context) }
                        }
                        deleted.onSuccess { base ->
                            com.kingzcheung.xime.ui.theme.KeyboardThemes.reload(context)
                            hasImage = false
                            onDeleted(base)
                        }.onFailure {
                            com.kingzcheung.xime.util.FileLogger.e("Appearance", "Custom background delete failed", it)
                            com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "没有删除成功，请重试", android.widget.Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("删除") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}

/**
 * 主题与外观 › 字体样式：键盘字体、导入字体与各项字号（均带数值输入框）。
 */
@Composable
private fun FontAndSizeSettingsSection(onChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fontChoice by remember { mutableStateOf(SettingsPreferences.getKeyboardFontChoice(context)) }
    val savedPrefs = rememberKeyboardInputPreferences()
    var keyTextScale by remember(savedPrefs.keyTextScale) { mutableStateOf(savedPrefs.keyTextScale) }
    val candidateDefaultSp = SettingsPreferences.DEFAULT_CANDIDATE_TEXT_SIZE
    var candidateTextSize by remember { mutableStateOf(SettingsPreferences.getCandidateTextSize(context).toFloat()) }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                com.kingzcheung.xime.ui.keyboard.AppFonts.importUserFont(context, uri)
            }
            res.onSuccess { name ->
                fontChoice = SettingsPreferences.getKeyboardFontChoice(context)
                onChanged()
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已应用字体：$name", android.widget.Toast.LENGTH_SHORT).show()
            }.onFailure {
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "字体读取失败，请选择有效的 TTF/OTF 字体", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    SettingsSection(title = "字体与字号") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.settingsSearchAnchor("键盘字体", bleed = 16.dp, bleedVertical = 6.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("键盘字体", style = MaterialTheme.typography.titleSmall)
                val presets = listOf(
                    com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SYSTEM to "系统默认",
                    com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SANS to "无衬线",
                    com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SERIF to "衬线",
                    com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_MONOSPACE to "等宽",
                )
                HorizontalRadioRow(
                    options = presets.map { (id, label) ->
                        HorizontalRadioOption(id, label, testTag = "font-choice:$id")
                    },
                    selected = fontChoice,
                    onSelect = { id ->
                        fontChoice = id
                        changeAppearance(context, onChanged) {
                            SettingsPreferences.setKeyboardFontChoice(context, id)
                            com.kingzcheung.xime.ui.keyboard.AppFonts.applyUserFont(context)
                        }
                    },
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { fontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) },
                        modifier = Modifier.testTag("font-import-button"),
                    ) {
                        Text("导入自定义字体 (.ttf / .otf)")
                    }
                    if (fontChoice.startsWith(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_CUSTOM_PREFIX)) {
                        Text(
                            text = com.kingzcheung.xime.ui.keyboard.AppFonts.customFontDisplayName(fontChoice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            HorizontalDivider()

            Column(
                Modifier.settingsSearchAnchor("按键字号", bleed = 16.dp, bleedVertical = 6.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                androidx.compose.material3.Text(
                    text = "a b c  A B C  拼音",
                    fontSize = (16f * keyTextScale).let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) },
                    fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.keyFontFamily,
                )
                NumericSliderRow(
                    title = "按键字号",
                    value = keyTextScale,
                    valueRange = 0.8f..1.6f,
                    step = 0.05f,
                    displayScale = 100f,
                    unit = "%",
                    defaultValue = 1.0f,
                    sliderTag = "key-text-scale-slider",
                    onValueChange = { keyTextScale = kotlin.math.round(it * 20) / 20f },
                    onValueChangeFinished = {
                        val snapped = kotlin.math.round(keyTextScale * 20) / 20f
                        keyTextScale = snapped
                        com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                            .copy(keyTextScale = snapped).save(context)
                    },
                )
            }

            HorizontalDivider()

            NumericSliderRow(
                title = "候选字大小",
                subtitle = "超过 22 时候选栏会变高",
                value = candidateTextSize,
                valueRange = com.kingzcheung.xime.ui.keyboard.CANDIDATE_TEXT_SIZE_MIN_SP.toFloat()..
                    com.kingzcheung.xime.ui.keyboard.CANDIDATE_TEXT_SIZE_MAX_SP.toFloat(),
                step = 1f,
                unit = "sp",
                defaultValue = candidateDefaultSp.toFloat(),
                sliderTag = "candidate-text-size-slider",
                onValueChange = { candidateTextSize = it },
                onValueChangeFinished = {
                    SettingsPreferences.setCandidateTextSize(context, kotlin.math.round(candidateTextSize).toInt())
                },
                modifier = Modifier.settingsSearchAnchor("候选字大小", bleed = 16.dp, bleedVertical = 6.dp),
            )
        }
    }
}

/**
 * 主题与外观 › 材质配色 › 透明度（键盘不透明度；角标不透明度与全角包裹方块已归入「角标轮盘与气泡」，拼音气泡不透明度与拼音大小已归入「候选框样式」）。
 */
@Composable
private fun OpacitySettingsSection(onChanged: () -> Unit) {
    val context = LocalContext.current
    var keyboardOpacity by remember { mutableStateOf(SettingsPreferences.getKeyboardOpacity(context)) }

    SettingsSection(title = "透明度") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NumericSliderRow(
                title = "键盘不透明度",
                subtitle = "调低后键盘整体更透明（0~100%，间隔 5%）",
                value = keyboardOpacity,
                valueRange = 0f..1f,
                step = 0.05f,
                displayScale = 100f,
                unit = "%",
                defaultValue = 1.0f,
                sliderTag = "keyboard-opacity-slider",
                onValueChange = { keyboardOpacity = (kotlin.math.round(it * 20f) / 20f).coerceIn(0f, 1f) },
                onValueChangeFinished = {
                    changeAppearance(context, onChanged) {
                        SettingsPreferences.setKeyboardOpacity(context, keyboardOpacity)
                    }
                },
                modifier = Modifier.settingsSearchAnchor("键盘不透明度", bleed = 16.dp, bleedVertical = 6.dp),
            )
        }
    }
}
