package com.kingzcheung.xime.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.twotone.CropSquare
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
import androidx.compose.material.icons.twotone.Vibration
import androidx.compose.material.icons.twotone.ViewAgenda
import androidx.compose.material.icons.twotone.ViewQuilt
import androidx.compose.material.icons.twotone.VolumeUp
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
            keys.any { it in setOf("显示模式", "材质效果", "玻璃效果", "液态玻璃", "液态玻璃强度", "不透明度与模糊", "配色方案", "背景图片", "自定义图片", "用自己的图片", "浅色遮罩", "深色遮罩", "动态背景", "轮播图片", "键盘不透明度", "不透明度") } -> {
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
            keys.any { it in setOf("显示右上角标", "显示左下角标", "显示十字轮盘角标", "显示米字轮盘角标", "显示右下角圆点角标", "显示 中文-双拼 角标", "显示 日语-假名 角标", "角标显示至多1个全角/2个半角字符", "角标不透明度", "十字拂动轮盘显示", "米字拂动轮盘显示", "拂动效果", "拂动轮盘大小", "轮盘不透明度", "气泡不透明度", "点按气泡", "点按弹出气泡", "角标轮盘与气泡的全角字符显示包裹方块", "全角包裹方块不透明度", "角标", "轮盘", "气泡", "角标轮盘与气泡") } -> {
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

    KeyboardSettingsScaffold(
        title = "样式偏好",
        onBack = onBack,
        preview = true,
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
        fun deleteImportedFont(choiceKey: String) {
            val ok = com.kingzcheung.xime.ui.keyboard.AppFonts.deleteImportedFont(context, choiceKey)
            if (ok) {
                importedFonts = com.kingzcheung.xime.ui.keyboard.AppFonts.listImportedFonts(context)
                onThemeChanged()
                com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已删除字体", android.widget.Toast.LENGTH_SHORT).show()
            }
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
                        val activeScheme = schemes.firstOrNull { it.id == schemeId }
                            ?: com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(schemeId)
                        val previewToggle = LocalKeyboardPreviewToggle.current
                        val previewActive = LocalKeyboardPreviewActive.current
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (previewActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(
                                if (previewActive) 1.5.dp else 1.dp,
                                if (previewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = previewToggle != null) { previewToggle?.invoke() }
                                .testTag("theme-real-preview-trigger"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.TwoTone.Keyboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (previewActive) "真实键盘预览中" else "Preview · 真实键盘预览",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        if (previewActive) "当前配色：${activeScheme.name}（点击收起）" else "当前配色：${activeScheme.name}（点击唤起真实键盘）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    if (previewActive) "收起" else "预览",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }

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
                                .settingsSearchAnchor("不透明度与模糊", bleed = 16.dp, bleedVertical = 6.dp)
                                .settingsSearchAnchor("玻璃效果", bleed = 16.dp, bleedVertical = 6.dp)
                                .settingsSearchAnchor("液态玻璃", bleed = 16.dp, bleedVertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("材质", style = MaterialTheme.typography.titleSmall)
                            val liquidOn = glass.dark.enabled && com.kingzcheung.xime.ui.theme.LiquidGlass.enabled(context)
                            val currentMaterial = when {
                                liquidOn -> "liquid_glass"
                                glass.dark.enabled -> "glass"
                                else -> "none"
                            }
                            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
                            var glassEditDark by remember(uiState.darkMode, systemDark) {
                                mutableStateOf(
                                    when (uiState.darkMode) {
                                        1 -> true
                                        0 -> false
                                        else -> systemDark
                                    },
                                )
                            }
                            HorizontalRadioRow(
                                options = listOf(
                                    HorizontalRadioOption("none", "无", testTag = "material-mode:none"),
                                    HorizontalRadioOption("glass", "玻璃", testTag = "material-mode:glass"),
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
                                        Text("不透明度与模糊", style = MaterialTheme.typography.titleSmall)
                                        HorizontalRadioRow(
                                            options = listOf(
                                                HorizontalRadioOption(false, "浅色", testTag = "glass-profile:light"),
                                                HorizontalRadioOption(true, "深色", testTag = "glass-profile:dark"),
                                            ),
                                            selected = glassEditDark,
                                            onSelect = { glassEditDark = it },
                                        )
                                        val activeGlass = if (glassEditDark) glass.dark else glass.light
                                        FrostedThemeControls(
                                            config = activeGlass,
                                            isDark = glassEditDark,
                                            compact = true,
                                            themeId = uiState.colorTheme,
                                            onChange = { updated ->
                                                changeAppearance(context, onThemeChanged) {
                                                    val nextProfiles = if (glassEditDark) glass.copy(dark = updated) else glass.copy(light = updated)
                                                    FrostedGlassPreferences.saveProfiles(context, nextProfiles)
                                                }
                                            },
                                        )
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
                                            onClick = {
                                                changeAppearance(context, onThemeChanged) {
                                                    applyScheme(theme)
                                                }
                                            },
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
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
                            title = "按键边框不透明度",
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
                            cornerBadgeEnabled = true,
                            doublePinyinKeyHints = false,
                            kanaDirectionHints = false,
                            symbolBadgeStyle = com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.DOT,
                            symbolBadgePositions = setOf(com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_RIGHT),
                            fullWidthCharBox = false,
                            fullWidthCharBoxOpacity = 1.0f,
                            wheelOpacity = 1.0f,
                            bubbleOpacity = 1.0f,
                            cornerHintOpacity = 1.0f,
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
                            cornerBadgeEnabled = keyPrefs.cornerBadgeEnabled,
                            badgeStyle = keyPrefs.symbolBadgeStyle,
                            badgePositions = keyPrefs.symbolBadgePositions,
                            wheelOpacity = keyPrefs.wheelOpacity,
                            bubbleOpacity = keyPrefs.bubbleOpacity,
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
                        )
                        CornersWheelsAndBubblesSection()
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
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
                            onDeleteImportedFont = { deleteImportedFont(it) },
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
                                    SettingsToggleItem(
                                        icon = Icons.TwoTone.Vibration,
                                        title = "按键抬起时振动",
                                        subtitle = "松开按键时再触发一次微弱触觉反馈",
                                        checked = effectState.hapticOnKeyUp,
                                        onCheckedChange = { effectViewModel.setHapticOnKeyUp(it) },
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
                            .settingsSearchAnchor("启用按键音")
                            .settingsSearchAnchor("音量大小")
                            .settingsSearchAnchor("按键音色"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SettingsToggleItem(
                            icon = Icons.TwoTone.VolumeUp,
                            title = "开启按键音效",
                            subtitle = "按下按键时播放键盘音效",
                            checked = effectState.soundEnabled,
                            onCheckedChange = { effectViewModel.setSoundEnabled(it) },
                        )
                        if (effectState.soundEnabled) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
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
                        }
                    }
                }
            }

            // 7b. 灵敏度与长按
            item(key = "style-sensitivity-hold") {
                SettingsSection(
                    title = "灵敏度与长按",
                    searchKey = "灵敏度与长按",
                    onReset = {
                        com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                            .copy(symbolSwipeDp = 50f, symbolLongPressSeconds = 0.5f)
                            .save(context)
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        var flickDp by remember(keyPrefs.symbolSwipeDp) { mutableStateOf(keyPrefs.symbolSwipeDp) }
                        NumericSliderRow(
                            title = "拂动灵敏度",
                            subtitle = "上下滑触发距离：${flickDp.toInt()} dp（越小越灵敏）",
                            value = flickDp,
                            valueRange = 20f..80f,
                            step = 4f,
                            unit = "dp",
                            defaultValue = 50f,
                            onValueChange = { flickDp = com.kingzcheung.xime.ui.keyboard.normalizeSymbolSwipeDistance(it) },
                            onValueChangeFinished = {
                                com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                    .copy(symbolSwipeDp = flickDp).save(context)
                            },
                            modifier = Modifier.settingsSearchAnchor("拂动灵敏度"),
                        )

                        var longPressSec by remember(keyPrefs.symbolLongPressSeconds) { mutableStateOf(keyPrefs.symbolLongPressSeconds) }
                        NumericSliderRow(
                            title = "长按时长",
                            subtitle = "长按气泡触发时长",
                            value = longPressSec,
                            valueRange = 0.05f..1.0f,
                            step = 0.05f,
                            decimals = 2,
                            unit = "秒",
                            defaultValue = 0.5f,
                            onValueChange = { longPressSec = com.kingzcheung.xime.ui.keyboard.normalizeSymbolLongPressSeconds(it) },
                            onValueChangeFinished = {
                                com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                    .copy(symbolLongPressSeconds = longPressSec).save(context)
                            },
                            modifier = Modifier.settingsSearchAnchor("长按时长"),
                        )

                        Text(
                            text = "（Shift、符号面板/Ctrl、数字面板键/Alt 长按可触发按住 Shift、Ctrl、Alt）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 8. 其它（应用图标 & 表情符号键图标）
            item(key = "style-other") {
                var appIconExpanded by remember { mutableStateOf(true) }
                var emojiIconExpanded by remember { mutableStateOf(true) }
                var hideKbIconExpanded by remember { mutableStateOf(true) }
                var candBarIconExpanded by remember { mutableStateOf(true) }
                SettingsSection(
                    title = "其它",
                    searchKey = "应用图标",
                    onReset = {
                        changeAppearance(context, onThemeChanged) {
                            com.kingzcheung.xime.ui.theme.IconAppearance.setPreset(
                                context,
                                com.kingzcheung.xime.ui.theme.NyaIconPreset.NYA_BOARD_1,
                            )
                            com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                .copy(
                                    emojiSymbolIconPreset = com.kingzcheung.xime.keyboard.EmojiSymbolIconPreset.DIAGONAL_SLANT.id,
                                    hideKeyboardIconPreset = com.kingzcheung.xime.keyboard.HideKeyboardIconPreset.MINIMAL_KEYBOARD_DOWN.id,
                                    candidateBarIconPreset = com.kingzcheung.xime.keyboard.CandidateBarIconPreset.ROUNDED_LINE.id,
                                )
                                .save(context)
                        }
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { appIconExpanded = !appIconExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("应用图标", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (appIconExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (appIconExpanded) {
                            NyaIconPresetGrid(
                                selected = com.kingzcheung.xime.ui.theme.IconAppearance.selectedPreset,
                                onSelect = { preset ->
                                    changeAppearance(context, onThemeChanged) {
                                        com.kingzcheung.xime.ui.theme.IconAppearance.setPreset(context, preset)
                                    }
                                },
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsSearchAnchor("表情符号键图标")
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { emojiIconExpanded = !emojiIconExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("表情符号键图标", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (emojiIconExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (emojiIconExpanded) {
                            val activeEmojiPreset = com.kingzcheung.xime.keyboard.EmojiSymbolIconPreset.fromId(keyPrefs.emojiSymbolIconPreset)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.kingzcheung.xime.keyboard.EmojiSymbolIconPreset.entries.forEach { preset ->
                                    val selected = preset == activeEmojiPreset
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                changeAppearance(context, onThemeChanged) {
                                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                                        .copy(emojiSymbolIconPreset = preset.id).save(context)
                                                }
                                            }
                                            .testTag("emoji-symbol-icon:${preset.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = com.kingzcheung.xime.keyboard.emojiSymbolIconForPreset(preset.id),
                                                contentDescription = preset.label,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(28.dp),
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = preset.tagCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsSearchAnchor("收起键盘图标")
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { hideKbIconExpanded = !hideKbIconExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("收起键盘图标", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (hideKbIconExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (hideKbIconExpanded) {
                            val activeHidePreset = com.kingzcheung.xime.keyboard.HideKeyboardIconPreset.fromId(keyPrefs.hideKeyboardIconPreset)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.kingzcheung.xime.keyboard.HideKeyboardIconPreset.entries.forEach { preset ->
                                    val selected = preset == activeHidePreset
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                changeAppearance(context, onThemeChanged) {
                                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                                        .copy(hideKeyboardIconPreset = preset.id).save(context)
                                                }
                                            }
                                            .testTag("hide-keyboard-icon:${preset.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = com.kingzcheung.xime.keyboard.hideKeyboardIconForPreset(preset.id),
                                                contentDescription = preset.label,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(26.dp),
                                            )
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = preset.tagCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsSearchAnchor("候选栏辅助图标")
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { candBarIconExpanded = !candBarIconExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("候选栏辅助图标", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (candBarIconExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (candBarIconExpanded) {
                            val activeCandPreset = com.kingzcheung.xime.keyboard.CandidateBarIconPreset.fromId(keyPrefs.candidateBarIconPreset)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                com.kingzcheung.xime.keyboard.CandidateBarIconPreset.entries.forEach { preset ->
                                    val selected = preset == activeCandPreset
                                    val iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                changeAppearance(context, onThemeChanged) {
                                                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                                        .copy(candidateBarIconPreset = preset.id).save(context)
                                                }
                                            }
                                            .testTag("candidate-bar-icon:${preset.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = com.kingzcheung.xime.keyboard.candidateBackIconForPreset(preset.id),
                                                    contentDescription = null,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Icon(
                                                    imageVector = com.kingzcheung.xime.keyboard.candidateExpandIconForPreset(preset.id),
                                                    contentDescription = null,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Icon(
                                                    imageVector = com.kingzcheung.xime.keyboard.candidateCloseIconForPreset(preset.id),
                                                    contentDescription = null,
                                                    tint = iconTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = preset.tagCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
private fun CollapsibleCornerGroup(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
            }
        }
    }
}

private enum class CornerBadgeOption(val id: String, val label: String) {
    NONE("none", "无"),
    DOUBLE_PINYIN("double_pinyin", "方案双拼角标"),
    KANA("kana", "方案假名角标"),
    CONTENT("content", "字符"),
    DOT("dot", "单点"),
    ELLIPSIS("ellipsis", "省略号"),
}

private fun applyBadgePositionsToPrefs(
    context: android.content.Context,
    base: com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences,
    positions: Set<com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition>,
    style: com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle,
): com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences {
    val hasCardinal = anyCardinalPosition(positions)
    val hasDiagonal = anyDiagonalPosition(positions)
    val upOn = hasCardinal ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_RIGHT in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_LEFT in positions
    val downOn = hasCardinal || com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_LEFT in positions
    val dotOn = com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_RIGHT in positions
    SettingsPreferences.setSwipeUpHintsEnabled(context, upOn)
    SettingsPreferences.setSwipeDownHintsEnabled(context, downOn)
    return base.copy(
        cornerBadgeEnabled = true,
        symbolBadgeStyle = style,
        symbolBadgePositions = positions,
        doublePinyinKeyHints = false,
        doublePinyinKeyHintsWithCorners = false,
        kanaDirectionHints = false,
        crossCornerHints = hasCardinal && !hasDiagonal,
        octaCornerHints = hasCardinal && hasDiagonal,
        showLongPressDot = dotOn,
    )
}

private fun anyCardinalPosition(positions: Set<com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition>): Boolean =
    com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_CENTER in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_CENTER in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.CENTER_LEFT in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.CENTER_RIGHT in positions

private fun anyDiagonalPosition(positions: Set<com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition>): Boolean =
    com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_LEFT in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_RIGHT in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_LEFT in positions ||
        com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_RIGHT in positions

/**
 * 样式偏好 › 角标、轮盘、气泡：
 * - 角标 ᐯ：单选 (无 / 方案双拼角标 / 方案假名角标 / 字符 / 单点 / 省略号) + 3×3 多选位置 + 字符长度限制 + 角标不透明度
 * - 轮盘 ᐯ：效果 + 轮盘大小 + 轮盘不透明度
 * - 气泡 ᐯ：开关 + 气泡圆角 + 气泡不透明度
 * - 全角包裹方块
 */
@Composable
internal fun CornersWheelsAndBubblesSection() {
    val context = LocalContext.current
    val keyPrefs = rememberKeyboardInputPreferences()
    var cornerExpanded by remember { mutableStateOf(true) }
    var wheelExpanded by remember { mutableStateOf(true) }
    var bubbleExpanded by remember { mutableStateOf(true) }

    val selectedCornerOption = when {
        !keyPrefs.cornerBadgeEnabled && !keyPrefs.doublePinyinKeyHints && !keyPrefs.kanaDirectionHints -> CornerBadgeOption.NONE
        keyPrefs.doublePinyinKeyHints -> CornerBadgeOption.DOUBLE_PINYIN
        keyPrefs.kanaDirectionHints -> CornerBadgeOption.KANA
        else -> when (keyPrefs.symbolBadgeStyle) {
            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.CONTENT -> CornerBadgeOption.CONTENT
            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.DOT -> CornerBadgeOption.DOT
            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.ELLIPSIS -> CornerBadgeOption.ELLIPSIS
            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.NONE -> CornerBadgeOption.NONE
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CollapsibleCornerGroup(
            title = "角标",
            expanded = cornerExpanded,
            onToggle = { cornerExpanded = !cornerExpanded },
            modifier = Modifier
                .settingsSearchAnchor("角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("角标不透明度", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示 中文-双拼 角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示 日语-假名 角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示右上角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示左下角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示十字轮盘角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示米字轮盘角标", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("显示右下角圆点角标", bleed = 16.dp, bleedVertical = 6.dp),
        ) {
            val showPositionGrid = selectedCornerOption == CornerBadgeOption.CONTENT ||
                selectedCornerOption == CornerBadgeOption.DOT ||
                selectedCornerOption == CornerBadgeOption.ELLIPSIS
            HorizontalRadioRow(
                options = CornerBadgeOption.entries.map { opt ->
                    HorizontalRadioOption(opt, opt.label, testTag = "corner-badge-mode:${opt.id}")
                },
                selected = selectedCornerOption,
                onSelect = { opt ->
                    val latest = com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                    when (opt) {
                        CornerBadgeOption.NONE -> {
                            SettingsPreferences.setSwipeUpHintsEnabled(context, false)
                            SettingsPreferences.setSwipeDownHintsEnabled(context, false)
                            latest.copy(
                                cornerBadgeEnabled = false,
                                symbolBadgeStyle = com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.NONE,
                                doublePinyinKeyHints = false,
                                kanaDirectionHints = false,
                                crossCornerHints = false,
                                octaCornerHints = false,
                                showLongPressDot = false,
                            ).save(context)
                        }
                        CornerBadgeOption.DOUBLE_PINYIN -> {
                            SettingsPreferences.setSwipeUpHintsEnabled(context, false)
                            SettingsPreferences.setSwipeDownHintsEnabled(context, false)
                            latest.copy(
                                cornerBadgeEnabled = true,
                                doublePinyinKeyHints = true,
                                doublePinyinKeyHintsWithCorners = false,
                                kanaDirectionHints = false,
                                crossCornerHints = false,
                                octaCornerHints = false,
                            ).save(context)
                        }
                        CornerBadgeOption.KANA -> latest.copy(
                            cornerBadgeEnabled = true,
                            kanaDirectionHints = true,
                            doublePinyinKeyHints = false,
                        ).save(context)
                        CornerBadgeOption.CONTENT -> applyBadgePositionsToPrefs(
                            context,
                            latest,
                            latest.symbolBadgePositions.ifEmpty { com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.DEFAULT_MAIN_SET },
                            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.CONTENT,
                        ).save(context)
                        CornerBadgeOption.DOT -> applyBadgePositionsToPrefs(
                            context,
                            latest,
                            latest.symbolBadgePositions.ifEmpty { com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.DEFAULT_MAIN_SET },
                            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.DOT,
                        ).save(context)
                        CornerBadgeOption.ELLIPSIS -> applyBadgePositionsToPrefs(
                            context,
                            latest,
                            latest.symbolBadgePositions.ifEmpty { com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.DEFAULT_MAIN_SET },
                            com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.ELLIPSIS,
                        ).save(context)
                    }
                },
                expandedContent = if (showPositionGrid) {
                    {
                        val posGrid = listOf(
                            listOf(
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_LEFT,
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_CENTER,
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.TOP_RIGHT,
                            ),
                            listOf(
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.CENTER_LEFT,
                                null,
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.CENTER_RIGHT,
                            ),
                            listOf(
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_LEFT,
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_CENTER,
                                com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition.BOTTOM_RIGHT,
                            ),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.width(156.dp),
                        ) {
                            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                posGrid.forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        row.forEach { pos ->
                                            if (pos == null) {
                                                Box(
                                                    Modifier.weight(1f).height(30.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text("A", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                }
                                            } else {
                                                val active = pos in keyPrefs.symbolBadgePositions
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(30.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            val latest = com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                                            val next = (if (pos in latest.symbolBadgePositions) {
                                                                latest.symbolBadgePositions - pos
                                                            } else {
                                                                latest.symbolBadgePositions + pos
                                                            }).ifEmpty { setOf(pos) }
                                                            applyBadgePositionsToPrefs(
                                                                context,
                                                                latest,
                                                                next,
                                                                latest.symbolBadgeStyle.takeUnless {
                                                                    it == com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.NONE
                                                                } ?: com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle.CONTENT,
                                                            ).save(context)
                                                        }
                                                        .testTag("badge-pos:${pos.name}"),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            pos.slotDigit.toString(),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedCornerOption == CornerBadgeOption.DOUBLE_PINYIN) {
                    {
                        PerformanceCostNote(com.kingzcheung.xime.settings.PerformanceCosts.Item.DOUBLE_PINYIN_KEY_HINTS)
                    }
                } else null,
            )

            Row(
                modifier = Modifier
                    .settingsSearchAnchor("角标显示至多1个全角/2个半角字符")
                    .fillMaxWidth()
                    .testTag("corner-badge-limit-width")
                    .toggleable(value = keyPrefs.cornerBadgeLimitWidth, role = Role.Switch) { on ->
                        com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                            .copy(cornerBadgeLimitWidth = on).save(context)
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("角标显示至多1个全角/2个半角字符", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "仅上下显示时可显示3个全角字符",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = keyPrefs.cornerBadgeLimitWidth, onCheckedChange = null)
            }

            var cornerOpacity by remember(keyPrefs.cornerHintOpacity) { mutableStateOf(keyPrefs.cornerHintOpacity) }
            NumericSliderRow(
                title = "角标不透明度",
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

        CollapsibleCornerGroup(
            title = "轮盘",
            expanded = wheelExpanded,
            onToggle = { wheelExpanded = !wheelExpanded },
            modifier = Modifier
                .settingsSearchAnchor("轮盘", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("拂动效果", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("拂动轮盘大小", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("轮盘不透明度", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("十字拂动轮盘显示", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("米字拂动轮盘显示", bleed = 16.dp, bleedVertical = 6.dp),
        ) {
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
                title = "轮盘大小",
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
            var wheelOpacity by remember(keyPrefs.wheelOpacity) { mutableStateOf(keyPrefs.wheelOpacity) }
            NumericSliderRow(
                title = "轮盘不透明度",
                value = wheelOpacity,
                valueRange = 0f..1f,
                step = 0.05f,
                displayScale = 100f,
                unit = "%",
                defaultValue = 1.0f,
                sliderTag = "wheel-opacity-slider",
                onValueChange = { wheelOpacity = com.kingzcheung.xime.ui.keyboard.normalizeWheelBubbleOpacity(it) },
                onValueChangeFinished = {
                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                        .copy(wheelOpacity = wheelOpacity).save(context)
                },
            )
        }

        CollapsibleCornerGroup(
            title = "气泡",
            expanded = bubbleExpanded,
            onToggle = { bubbleExpanded = !bubbleExpanded },
            modifier = Modifier
                .settingsSearchAnchor("气泡", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("点按气泡", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("点按弹出气泡", bleed = 16.dp, bleedVertical = 6.dp)
                .settingsSearchAnchor("气泡不透明度", bleed = 16.dp, bleedVertical = 6.dp),
        ) {
            HorizontalRadioRow(
                options = listOf(
                    HorizontalRadioOption(false, "无", testTag = "press-bubble:off"),
                    HorizontalRadioOption(true, "点按气泡", testTag = "press-bubble:on"),
                ),
                selected = keyPrefs.showPressBubble,
                onSelect = { on -> SettingsPreferences.setShowPressBubble(context, on) },
            )
            var bubbleRadius by remember(keyPrefs.pressBubbleCornerRadiusDp) {
                mutableStateOf(keyPrefs.pressBubbleCornerRadiusDp)
            }
            NumericSliderRow(
                title = "气泡圆角",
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
            var bubbleOpacity by remember(keyPrefs.bubbleOpacity) { mutableStateOf(keyPrefs.bubbleOpacity) }
            NumericSliderRow(
                title = "气泡不透明度",
                value = bubbleOpacity,
                valueRange = 0f..1f,
                step = 0.05f,
                displayScale = 100f,
                unit = "%",
                defaultValue = 1.0f,
                sliderTag = "bubble-opacity-slider",
                onValueChange = { bubbleOpacity = com.kingzcheung.xime.ui.keyboard.normalizeWheelBubbleOpacity(it) },
                onValueChangeFinished = {
                    com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                        .copy(bubbleOpacity = bubbleOpacity).save(context)
                },
            )
            if (keyPrefs.showPressBubble) {
                PerformanceCostNote(com.kingzcheung.xime.settings.PerformanceCosts.Item.PRESS_BUBBLE)
            }
        }

        SettingsSection(title = "全角字符区分") {
            Column(
                modifier = Modifier
                    .settingsSearchAnchor("角标轮盘与气泡的全角字符显示包裹方块", bleed = 16.dp, bleedVertical = 6.dp)
                    .settingsSearchAnchor("全角包裹方块不透明度", bleed = 16.dp, bleedVertical = 6.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsToggleItem(
                    icon = Icons.TwoTone.CropSquare,
                    title = "全角包裹方块",
                    subtitle = "区分全角与半角标点符号",
                    checked = keyPrefs.fullWidthCharBox,
                    onCheckedChange = { on ->
                        com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                            .copy(fullWidthCharBox = on).save(context)
                    },
                    searchKey = "全角包裹方块",
                )
                if (keyPrefs.fullWidthCharBox) {
                    var boxOpacity by remember(keyPrefs.fullWidthCharBoxOpacity) {
                        mutableStateOf(keyPrefs.fullWidthCharBoxOpacity)
                    }
                    NumericSliderRow(
                        title = "全角包裹方块不透明度",
                        value = boxOpacity,
                        valueRange = 0f..1f,
                        step = 0.05f,
                        displayScale = 100f,
                        unit = "%",
                        defaultValue = 1.0f,
                        sliderTag = "full-width-char-box-opacity-slider",
                        onValueChange = { boxOpacity = (kotlin.math.round(it * 20f) / 20f).coerceIn(0f, 1f) },
                        onValueChangeFinished = {
                            com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences.read(context)
                                .copy(fullWidthCharBoxOpacity = boxOpacity).save(context)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    )
                }
            }
        }

        SettingsJumpText(
            text = "跳转至「常规设置 › 主面板手势」",
            jumps = listOf("常规设置 › 主面板手势"),
            style = MaterialTheme.typography.bodySmall,
        )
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

    SettingsSection(title = "不透明度") {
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
