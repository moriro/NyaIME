package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.twotone.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.twotone.AspectRatio
import androidx.compose.material.icons.twotone.DataObject
import androidx.compose.material.icons.twotone.Dialpad
import androidx.compose.material.icons.twotone.Extension
import androidx.compose.material.icons.twotone.FormatColorFill
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Lock
import androidx.compose.material.icons.twotone.ScreenRotation
import androidx.compose.material.icons.twotone.Spellcheck
import androidx.compose.material.icons.twotone.Straighten
import androidx.compose.material.icons.twotone.ViewWeek
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.R
import com.kingzcheung.xime.keyboard.QuickActionLayout
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.plugin.ExtensionManager
import com.kingzcheung.xime.settings.CandidateBarLayoutConfig
import com.kingzcheung.xime.settings.CandidateBarSlot
import com.kingzcheung.xime.settings.CandidateCommentContent
import com.kingzcheung.xime.settings.CandidateCommentMode
import com.kingzcheung.xime.settings.OrientationLayouts
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.settings.SpellingPatches
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.CursorChoices
import com.kingzcheung.xime.ui.keyboard.InputGestureLocks
import com.kingzcheung.xime.ui.keyboard.SpaceHoldAction
import com.kingzcheung.xime.ui.keyboard.SymbolInputMode
import com.kingzcheung.xime.ui.keyboard.normalizeCursorSwipeLines
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolKeyHoldSeconds
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolLongPressSeconds
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolSwipeDistance
import com.kingzcheung.xime.ui.keyboard.rememberFloatingGeometryLocked
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 「设置 / 常规设置」：
 * - 主面板输入方式
 * - 键盘
 * - 工具栏（直显编辑）
 * - 候选栏（含 6 槽位 + 编码拖动目标 + 样式条件展开）
 * - 其它
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeneralSettingsContent(
    onBack: () -> Unit,
    onOpenResize: () -> Unit = {},
    onOpenHardwareKeyboard: () -> Unit = {},
    onOpenPluginsTools: () -> Unit = {},
    onNavigateToRoute: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = rememberKeyboardInputPreferences()

    KeyboardSettingsScaffold(
        title = "常规设置",
        onBack = onBack,
        preview = true,
        example = com.kingzcheung.xime.keyboard.KeyboardPanelLaunch.Example.Candidates,
        modifier = Modifier.testTag("general-settings-screen"),
    ) { modifier ->
        val listState = rememberSettingsSearchListState()
        LazyColumn(
            state = listState,
            modifier = modifier
                .settingsGutterScroll(listState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = keyboardPreviewContentPadding(),
        ) {
            // 1. 主面板输入方式
            item(key = "sec-main-input-method") {
                SettingsSection(
                    title = "主面板输入方式",
                    searchKey = "主面板输入方式",
                    onReset = {
                        InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.SWIPE_UP).copy(
                            cornerSymbolInput = true,
                            leftRightFlickInput = false,
                            crossFlickInput = false,
                            octaFlickInput = false,
                            glideTyping = false,
                            chineseGlideTyping = false,
                            t9GlideTyping = false,
                            symbolSwipeDp = 50f,
                            symbolLongPressSeconds = 0.5f,
                        ).save(context)
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .settingsSearchAnchor("使用点击输入时"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "主面板外全为长按气泡",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val glideActive = prefs.glideTyping || prefs.chineseGlideTyping
                        val tapMode = when {
                            glideActive || prefs.symbolInputMode == SymbolInputMode.LONG_PRESS -> 4
                            prefs.octaFlickInput -> 3
                            prefs.crossFlickInput -> 2
                            prefs.leftRightFlickInput -> 1
                            else -> 0
                        }
                        LiveInputModeCard(tapMode = tapMode, glideActive = glideActive)

                        Text("使用点击输入时", style = MaterialTheme.typography.titleSmall)
                        val tapModes = listOf(
                            0 to "上下拂动",
                            1 to "左右拂动",
                            2 to "十字拂动",
                            3 to "米字拂动",
                            4 to "长按气泡",
                        )
                        HorizontalRadioRow(
                            options = tapModes.map { (id, label) ->
                                HorizontalRadioOption(id, label, testTag = "main-tap-mode:$id")
                            },
                            selected = tapMode,
                            onSelect = { id ->
                                val next = when (id) {
                                    0 -> InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.SWIPE_UP).copy(
                                        cornerSymbolInput = true,
                                        leftRightFlickInput = false,
                                        crossFlickInput = false,
                                        octaFlickInput = false,
                                        glideTyping = false,
                                        chineseGlideTyping = false,
                                    )
                                    1 -> InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.SWIPE_UP).copy(
                                        cornerSymbolInput = true,
                                        leftRightFlickInput = true,
                                        crossFlickInput = false,
                                        octaFlickInput = false,
                                        glideTyping = false,
                                        chineseGlideTyping = false,
                                    )
                                    2 -> InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.SWIPE_UP).copy(
                                        cornerSymbolInput = true,
                                        leftRightFlickInput = false,
                                        crossFlickInput = true,
                                        octaFlickInput = false,
                                        flickDirectionDisc = true,
                                        glideTyping = false,
                                        chineseGlideTyping = false,
                                    )
                                    3 -> InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.SWIPE_UP).copy(
                                        cornerSymbolInput = true,
                                        leftRightFlickInput = false,
                                        crossFlickInput = false,
                                        octaFlickInput = true,
                                        octaFlickDisc = true,
                                        glideTyping = false,
                                        chineseGlideTyping = false,
                                    )
                                    else -> InputGestureLocks.withSymbolInputMode(prefs, SymbolInputMode.LONG_PRESS).copy(
                                        cornerSymbolInput = true,
                                        leftRightFlickInput = false,
                                        crossFlickInput = false,
                                        octaFlickInput = false,
                                    )
                                }
                                next.save(context)
                            },
                            expandedContent = { id ->
                                val desc = when (id) {
                                    0 -> "在按键上上下拂动输入上下角标符号"
                                    1 -> "左右拂动触发扩展符号或快捷操作"
                                    2 -> "从 9 点钟顺时针四向拂动，显示十字轮盘"
                                    3 -> "八向放射拂动，展示米字轮盘"
                                    else -> "长按弹出气泡选择扩展字符与角标"
                                }
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (glideActive && id != 4) {
                                    SettingsConflictNote("滑行输入", "开启滑行时默认使用「长按气泡」，切换拂动将关闭滑行")
                                }
                            },
                        )

                        HorizontalDivider()

                        Text("使用点击+滑行输入时", style = MaterialTheme.typography.titleSmall)
                        HorizontalCheckboxRow(
                            options = listOf(
                                HorizontalCheckboxOption("zh", "中文滑行", checked = prefs.chineseGlideTyping, searchAnchor = "中文滑行"),
                                HorizontalCheckboxOption("en", "英文滑行", checked = prefs.glideTyping, searchAnchor = "英文滑行"),
                                HorizontalCheckboxOption("t9", "九键滑行", checked = prefs.t9GlideTyping, searchAnchor = "九键滑行"),
                            ),
                            onToggle = { which, on ->
                                val base = when (which) {
                                    "zh" -> prefs.copy(chineseGlideTyping = on)
                                    "en" -> prefs.copy(glideTyping = on)
                                    "t9" -> prefs.copy(t9GlideTyping = on)
                                    else -> prefs
                                }
                                val updated = if (on) {
                                    InputGestureLocks
                                        .withSymbolInputMode(base, SymbolInputMode.LONG_PRESS)
                                        .copy(
                                            cornerSymbolInput = true,
                                            crossFlickInput = false,
                                            octaFlickInput = false,
                                            letterLongPressMenu = false,
                                        )
                                } else {
                                    base
                                }
                                updated.save(context)
                            },
                            expandedContent = if (glideActive || prefs.t9GlideTyping) {
                                {
                                    Text(
                                        "当前滑行启用中：自动锁定为「长按气泡」模式以防误触。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalCheckboxRow(
                                        options = listOf(
                                            HorizontalCheckboxOption("live", "滑行时实时显示词", checked = prefs.glidePreview, searchAnchor = "滑行时实时显示词"),
                                            HorizontalCheckboxOption("del", "逐字删除中文滑行", checked = prefs.deleteChineseGlideCharacter, searchAnchor = "逐字删除中文滑行"),
                                        ),
                                        onToggle = { key, checked ->
                                            when (key) {
                                                "live" -> prefs.copy(glidePreview = checked).save(context)
                                                "del" -> prefs.copy(deleteChineseGlideCharacter = checked).save(context)
                                            }
                                        },
                                    )
                                }
                            } else null,
                        )

                        HorizontalDivider()

                        var flickDp by remember(prefs.symbolSwipeDp) { mutableFloatStateOf(prefs.symbolSwipeDp) }
                        NumericSliderRow(
                            title = "拂动灵敏度",
                            subtitle = "上下滑触发距离：${flickDp.toInt()} dp（越小越灵敏）",
                            value = flickDp,
                            valueRange = 20f..80f,
                            step = 4f,
                            unit = "dp",
                            defaultValue = 50f,
                            onValueChange = { flickDp = normalizeSymbolSwipeDistance(it) },
                            onValueChangeFinished = { prefs.copy(symbolSwipeDp = flickDp).save(context) },
                            modifier = Modifier.settingsSearchAnchor("拂动灵敏度"),
                        )

                        var longPressSec by remember(prefs.symbolLongPressSeconds) { mutableFloatStateOf(prefs.symbolLongPressSeconds) }
                        NumericSliderRow(
                            title = "长按时长",
                            subtitle = "长按气泡触发时长",
                            value = longPressSec,
                            valueRange = 0.05f..1.0f,
                            step = 0.05f,
                            decimals = 2,
                            unit = "秒",
                            defaultValue = 0.5f,
                            onValueChange = { longPressSec = normalizeSymbolLongPressSeconds(it) },
                            onValueChangeFinished = { prefs.copy(symbolLongPressSeconds = longPressSec).save(context) },
                            modifier = Modifier.settingsSearchAnchor("长按时长"),
                        )

                        SettingsNote(
                            "字体、轮盘与气泡样式请前往「样式偏好 › 角标、轮盘、气泡」",
                            jumps = listOf("样式偏好 › 角标、轮盘、气泡"),
                        )
                    }
                }
            }

            // 2. 键盘
            item(key = "sec-keyboard") {
                var showShapeDetails by rememberSaveable { mutableStateOf(false) }
                var showBottomGapDetails by rememberSaveable { mutableStateOf(false) }
                val floatingLocked = rememberFloatingGeometryLocked()
                SettingsSection(
                    title = "键盘",
                    searchKey = "键盘",
                    onReset = {
                        SettingsPreferences.setFloatingGeometryLocked(context, false)
                        SettingsPreferences.resetKeyboardBottomCalibration(context)
                        SettingsPreferences.setSplitKeyboardEnabled(context, false)
                        SettingsPreferences.setSplitRightGEnabled(context, false)
                        SettingsPreferences.setKeyboardBlankFilled(context, false)
                        SettingsPreferences.setWideKeysEnabled(context, false)
                        SettingsPreferences.setEvenMergedKeysEnabled(context, false)
                        SettingsPreferences.setRoundedKeyboardTop(context, true)
                        SettingsPreferences.setGlassSoftTopEdge(context, false)
                        SettingsPreferences.setRoundedKeyboardBottom(context, false)
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiveKeyboardOutlineCard(split = prefs.splitKeyboardEnabled, wideKeys = prefs.wideKeys)
                        SettingsItem(
                            Icons.TwoTone.AspectRatio,
                            "调节尺寸与位置 ↗",
                            "进入键盘界面直接拖动调整高度、宽度与悬浮位置",
                            onClick = onOpenResize,
                            showArrow = true,
                            searchKey = "调节键盘尺寸位置 ↗",
                        )
                        HorizontalDivider()
                        SettingsItem(
                            Icons.TwoTone.Keyboard,
                            "键盘外形样式",
                            if (showShapeDetails) "收起顶部/底部圆角与分体/加宽设置" else "顶部样式、底部圆角、分体键盘、加宽与 14 键均匀排布",
                            onClick = { showShapeDetails = !showShapeDetails },
                            showArrow = true,
                        )
                        if (showShapeDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                KeyboardTopAndBottomStyleSection()
                                SettingsSection(title = "分体与宽度") {
                                    SettingsToggleItem(
                                        SplitKeyboardIcon,
                                        "分体键盘",
                                        "26 键和 14 键分成左右两半，屏幕窄时不分",
                                        checked = prefs.splitKeyboardEnabled,
                                        onCheckedChange = { SettingsPreferences.setSplitKeyboardEnabled(context, it) },
                                    )
                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                    SettingsToggleItem(
                                        Icons.TwoTone.Keyboard,
                                        "右半边也放 G 键",
                                        "分体时右半边也有一个 G 键",
                                        checked = prefs.splitRightG,
                                        onCheckedChange = { SettingsPreferences.setSplitRightGEnabled(context, it) },
                                        lockMessage = if (prefs.splitKeyboardEnabled) null else "打开上面的「分体键盘」后可用",
                                    )
                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                    SettingsToggleItem(
                                        Icons.TwoTone.FormatColorFill,
                                        "填满留空处",
                                        "用键盘背景填满分体中缝和两侧空白",
                                        checked = prefs.fillBlankAreas,
                                        onCheckedChange = { SettingsPreferences.setKeyboardBlankFilled(context, it) },
                                    )
                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                    SettingsToggleItem(
                                        Icons.TwoTone.Straighten,
                                        "加宽按键",
                                        "缩小边距和键缝，按键更宽",
                                        checked = prefs.wideKeys,
                                        onCheckedChange = { SettingsPreferences.setWideKeysEnabled(context, it) },
                                    )
                                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                                    SettingsToggleItem(
                                        Icons.TwoTone.ViewWeek,
                                        "14键均匀排布",
                                        "14 键等合并键布局里，各键宽度更均匀",
                                        checked = prefs.evenMergedKeys,
                                        onCheckedChange = { SettingsPreferences.setEvenMergedKeysEnabled(context, it) },
                                        conflictWith = if (prefs.splitKeyboardEnabled) "分体键盘" else null,
                                        conflictDetail = "请先关闭分体键盘",
                                    )
                                }
                            }
                        }
                        HorizontalDivider()
                        SettingsToggleItem(
                            Icons.TwoTone.Lock,
                            "锁定悬浮键盘位置和大小",
                            "锁定后不能移动或缩放，长按底部横条解锁",
                            checked = floatingLocked,
                            onCheckedChange = { SettingsPreferences.setFloatingGeometryLocked(context, it) },
                        )
                        HorizontalDivider()
                        SettingsItem(
                            Icons.TwoTone.Keyboard,
                            "底部留白校准",
                            if (showBottomGapDetails) "点击收起底部高度微调" else "调节手势导航栏底部留白与高度位置",
                            onClick = { showBottomGapDetails = !showBottomGapDetails },
                            showArrow = true,
                        )
                        if (showBottomGapDetails) {
                            FixedBottomCalibrationSettings()
                        }
                        SettingsNote(
                            "主题配色与材质透明度请前往「样式偏好 › 主题配色」",
                            jumps = listOf("样式偏好 › 主题配色"),
                        )
                    }
                }
            }

            // 3. 工具栏（同键盘界面点铅笔一样的设置方式，直接在此显示）
            item(key = "sec-toolbar") {
                var layoutRevision by remember { mutableIntStateOf(0) }
                SettingsSection(
                    title = "工具栏",
                    searchKey = "工具栏",
                    onReset = {
                        val defBar = ToolbarButton.DEFAULT_VISIBLE.map { it.id }
                        SettingsPreferences.setQuickActions(
                            context,
                            QuickActionLayout(defBar, QuickActionLayout.defaultMenu(defBar)),
                        )
                        layoutRevision++
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InlineToolbarSettingsEditor(
                            revision = layoutRevision,
                            onChanged = { layoutRevision++ },
                        )
                        SettingsNote(
                            "更多工具插件与扩展入口见「插件 › 工具」",
                            jumps = listOf("插件 › 工具"),
                        )
                    }
                }
            }

            // 4. 候选栏
            item(key = "sec-candidate-bar") {
                var barConfig by remember { mutableStateOf(CandidateBarLayoutConfig.read(context)) }
                var inputTextLocation by remember { mutableStateOf(SettingsPreferences.getInputTextLocation(context)) }
                var preeditAlign by remember { mutableStateOf(SettingsPreferences.preeditAlign(context)) }
                var preeditStyle by remember { mutableStateOf(SettingsPreferences.preeditStyle(context)) }
                var swipeExpand by remember { mutableStateOf(SettingsPreferences.isCandidateSwipeExpand(context)) }
                var bubbleOpacity by remember { mutableFloatStateOf(SettingsPreferences.preeditBubbleOpacity(context)) }
                var dragDistancePercent by remember { mutableFloatStateOf(SettingsPreferences.candidatePullThresholdDp(context)) }

                fun saveBar(next: CandidateBarLayoutConfig) {
                    barConfig = next
                    CandidateBarLayoutConfig.save(context, next)
                }

                SettingsSection(
                    title = "候选栏",
                    searchKey = "候选栏",
                    onReset = {
                        saveBar(CandidateBarLayoutConfig.reset(context))
                        inputTextLocation = SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR
                        SettingsPreferences.setInputTextLocation(context, inputTextLocation)
                        preeditAlign = SettingsPreferences.PREEDIT_ALIGN_LEFT
                        SettingsPreferences.setPreeditAlign(context, preeditAlign)
                        preeditStyle = SettingsPreferences.PREEDIT_STYLE_BUBBLE
                        SettingsPreferences.setPreeditStyle(context, preeditStyle)
                        swipeExpand = false
                        SettingsPreferences.setCandidateSwipeExpand(context, false)
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CandidateBarDropEditor(
                            config = barConfig,
                            inputTextLocation = inputTextLocation,
                            preeditAlign = preeditAlign,
                            onConfigChange = ::saveBar,
                            onPlaceComposing = { location, align ->
                                inputTextLocation = location
                                SettingsPreferences.setInputTextLocation(context, location)
                                if (align != null) {
                                    preeditAlign = align
                                    SettingsPreferences.setPreeditAlign(context, align)
                                    SettingsPreferences.setShowPreeditPreview(context, true)
                                }
                            },
                        )

                        Text(
                            "点击显示/隐藏，长按拖动排序；编码可拖动或点选至「输入框」或「左 / 中 / 右」",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalCheckboxRow(
                            options = listOf(
                                HorizontalCheckboxOption(
                                    value = "merge",
                                    label = "关闭候选、展开收起候选、收起键盘 使用同一个按钮",
                                    checked = barConfig.mergeRightButtons,
                                    testTag = "candidate-merge-right-checkbox",
                                ),
                                HorizontalCheckboxOption(
                                    value = "swipe",
                                    label = "滑动展开",
                                    checked = swipeExpand,
                                    testTag = "candidate-swipe-expand-general",
                                ),
                            ),
                            onToggle = { id, on ->
                                when (id) {
                                    "merge" -> saveBar(barConfig.copy(customEnabled = true, mergeRightButtons = on))
                                    "swipe" -> {
                                        swipeExpand = on
                                        SettingsPreferences.setCandidateSwipeExpand(context, on)
                                    }
                                }
                            },
                            expandedContent = if (swipeExpand) {
                                {
                                    NumericSliderRow(
                                        title = "灵敏度（左滑展开触发阈值）",
                                        value = dragDistancePercent,
                                        valueRange = SettingsPreferences.MIN_CANDIDATE_PULL_THRESHOLD_DP..SettingsPreferences.MAX_CANDIDATE_PULL_THRESHOLD_DP,
                                        step = 4f,
                                        unit = "dp",
                                        defaultValue = SettingsPreferences.DEFAULT_CANDIDATE_PULL_THRESHOLD_DP,
                                        onValueChange = { dragDistancePercent = it },
                                        onValueChangeFinished = { SettingsPreferences.setCandidatePullThresholdDp(context, dragDistancePercent) },
                                    )
                                }
                            } else null,
                        )

                        // 当编码在左/中/右时出现：气泡 / 小标签 / 方块 / 整行
                        if (inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR) {
                            HorizontalDivider()
                            Text("编码显示样式（左 / 中 / 右）", style = MaterialTheme.typography.titleSmall)
                            val styles = listOf(
                                SettingsPreferences.PREEDIT_STYLE_BUBBLE to "气泡",
                                SettingsPreferences.PREEDIT_STYLE_LINE to "小标签",
                                SettingsPreferences.PREEDIT_STYLE_BLOCK to "方块",
                                SettingsPreferences.PREEDIT_STYLE_STRIP to "整行",
                            )
                            HorizontalRadioRow(
                                options = styles.map { (id, label) ->
                                    HorizontalRadioOption(id, label, testTag = "general-preedit-style:$id")
                                },
                                selected = preeditStyle,
                                onSelect = { s ->
                                    preeditStyle = s
                                    SettingsPreferences.setPreeditStyle(context, s)
                                },
                                expandedContent = { s ->
                                    PreeditStyleCard(
                                        title = styles.first { it.first == s }.second,
                                        style = s,
                                        isSelected = true,
                                        onClick = {},
                                        modifier = Modifier.fillMaxWidth().height(92.dp),
                                        align = preeditAlign,
                                    )
                                    if (s == SettingsPreferences.PREEDIT_STYLE_BUBBLE) {
                                        NumericSliderRow(
                                            title = "气泡不透明度",
                                            value = bubbleOpacity,
                                            valueRange = 0f..1f,
                                            step = 0.05f,
                                            displayScale = 100f,
                                            unit = "%",
                                            defaultValue = 0.8f,
                                            onValueChange = { bubbleOpacity = SettingsPreferences.normalizePreeditBubbleOpacity(it) },
                                            onValueChangeFinished = { SettingsPreferences.setPreeditBubbleOpacity(context, bubbleOpacity) },
                                        )
                                    }
                                },
                            )
                        }

                        HorizontalDivider()

                        DoublePinyinRawPreeditToggle()

                        HorizontalDivider()

                        // 长按操作 & 候选辅助设置
                        var sentenceDragEdit by remember { mutableStateOf(SettingsPreferences.isSentenceDragEdit(context)) }
                        SettingsToggleItem(
                            icon = Icons.TwoTone.Keyboard,
                            title = "长按操作（首选拖选局部改词 / 长按调频删词）",
                            subtitle = "开启时按住较长首选可拖选局部修改；关闭时直接弹出调频、固定与删词卡片",
                            checked = sentenceDragEdit,
                            onCheckedChange = {
                                sentenceDragEdit = it
                                SettingsPreferences.setSentenceDragEdit(context, it)
                            },
                            searchKey = "长按操作",
                        )

                        var commentMode by remember { mutableStateOf(SettingsPreferences.candidateCommentMode(context)) }
                        var commentContent by remember { mutableStateOf(SettingsPreferences.candidateCommentContent(context)) }
                        var glossDownloadRequest by remember { mutableIntStateOf(0) }
                        HorizontalRadioRow(
                            options = listOf(
                                HorizontalRadioOption(CandidateCommentMode.AUTO, "注释自动"),
                                HorizontalRadioOption(CandidateCommentMode.HIDE, "注释隐藏"),
                                HorizontalRadioOption(CandidateCommentMode.SHOW, "注释显示"),
                            ),
                            selected = commentMode,
                            onSelect = { m ->
                                commentMode = m
                                SettingsPreferences.setCandidateCommentMode(context, m)
                                com.kingzcheung.xime.gloss.CandidateGlossary.prepare(context)
                            },
                            expandedContent = if (commentMode != CandidateCommentMode.HIDE) {
                                {
                                    HorizontalRadioRow(
                                        options = CandidateCommentContent.entries.map { c ->
                                            val label = when (c) {
                                                CandidateCommentContent.PINYIN -> "拼音"
                                                CandidateCommentContent.WUBI -> "五笔"
                                                CandidateCommentContent.GLOSS -> "释义"
                                            }
                                            HorizontalRadioOption(c, label)
                                        },
                                        selected = commentContent,
                                        onSelect = { c ->
                                            if (c == CandidateCommentContent.GLOSS && commentContent != c) {
                                                glossDownloadRequest++
                                            }
                                            if (c == CandidateCommentContent.GLOSS && commentMode == CandidateCommentMode.AUTO) {
                                                commentMode = CandidateCommentMode.SHOW
                                                SettingsPreferences.setCandidateCommentMode(context, commentMode)
                                            }
                                            commentContent = c
                                            SettingsPreferences.setCandidateCommentContent(context, c)
                                            com.kingzcheung.xime.gloss.CandidateGlossary.prepare(context)
                                        },
                                        expandedContent = when (commentContent) {
                                            CandidateCommentContent.GLOSS -> {
                                                {
                                                    GlossDictionaryStatus(glossDownloadRequest)
                                                    if (com.kingzcheung.xime.gloss.CandidateGlossary.isInstalled(context)) {
                                                        Text(
                                                            "已启用中英释义词典（按住 Shift 可中英对调上屏）",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                            CandidateCommentContent.WUBI -> {
                                                {
                                                    Text(
                                                        "手写及支持五笔反查的方案显示五笔编码提示",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            CandidateCommentContent.PINYIN -> null
                                        },
                                    )
                                }
                            } else null,
                        )

                        SettingsNote(
                            "编码字体、候选字体与字号见「样式偏好 › 候选栏」",
                            jumps = listOf("样式偏好 › 候选栏"),
                        )
                    }
                }
            }

            // 5. 其它
            item(key = "sec-general-other") {
                SettingsSection(
                    title = "其它",
                    searchKey = "常规设置-其它",
                    onReset = {
                        prefs.withSpaceHold(SpaceHoldAction.CURSOR).copy(
                            cursorHoldSeconds = 0.2f,
                            cursorStepDp = 10f,
                            cursorSwipeLines = 1f,
                            symbolKeyHoldSeconds = 1f,
                            edgeGestureExclusion = false,
                        ).save(context)
                        SettingsPreferences.setPunctuationCommitsCandidateEnabled(context, false)
                        SettingsPreferences.setPairedSymbolsEnabled(context, false)
                        SettingsPreferences.setDigitSmartPunctuationEnabled(context, false)
                        SettingsPreferences.setEnterSendsEnabled(context, false)
                    },
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val currentSpaceMode = if (CursorChoices.spaceHold(prefs) == SpaceHoldAction.VOICE_TOGGLE) {
                            SpaceHoldAction.VOICE_TOGGLE
                        } else {
                            SpaceHoldAction.CURSOR
                        }
                        Text("空格功能", style = MaterialTheme.typography.titleSmall)
                        HorizontalRadioRow(
                            options = listOf(
                                HorizontalRadioOption(SpaceHoldAction.CURSOR, "移动光标", subtitle = "默认", testTag = "space-fn:cursor"),
                                HorizontalRadioOption(SpaceHoldAction.VOICE_TOGGLE, "语音", testTag = "space-fn:voice"),
                            ),
                            selected = currentSpaceMode,
                            onSelect = { mode ->
                                CursorChoices.withSpaceHold(prefs, mode).save(context)
                            },
                            expandedContent = { mode ->
                                var holdSec by remember(prefs.cursorHoldSeconds) { mutableFloatStateOf(prefs.cursorHoldSeconds) }
                                var swipeLines by remember(prefs.cursorSwipeLines) { mutableFloatStateOf(prefs.cursorSwipeLines) }
                                if (mode == SpaceHoldAction.CURSOR) {
                                    NumericSliderRow(
                                        title = "灵敏度（单次滑行行数）",
                                        value = swipeLines,
                                        valueRange = 0.5f..3f,
                                        step = 0.25f,
                                        decimals = 2,
                                        unit = "行",
                                        defaultValue = 1f,
                                        onValueChange = { swipeLines = normalizeCursorSwipeLines(it) },
                                        onValueChangeFinished = { prefs.copy(cursorSwipeLines = swipeLines).save(context) },
                                    )
                                } else {
                                    Text(
                                        "按住空格开始听写，松手结束并上屏。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                NumericSliderRow(
                                    title = "长按时长",
                                    value = holdSec,
                                    valueRange = 0.05f..1.0f,
                                    step = 0.05f,
                                    decimals = 2,
                                    unit = "秒",
                                    defaultValue = 0.2f,
                                    onValueChange = { holdSec = it },
                                    onValueChangeFinished = { prefs.copy(cursorHoldSeconds = holdSec).save(context) },
                                )
                            },
                        )

                        HorizontalDivider()

                        var ctrlHoldSec by remember(prefs.symbolKeyHoldSeconds) { mutableFloatStateOf(prefs.symbolKeyHoldSeconds) }
                        Text("符号面板键长按触发 ctrl", style = MaterialTheme.typography.titleSmall)
                        NumericSliderRow(
                            title = "长按时长",
                            subtitle = "按住符号键超过该时长后作为 Ctrl 组合键使用",
                            value = ctrlHoldSec,
                            valueRange = 0.2f..2.0f,
                            step = 0.1f,
                            decimals = 1,
                            unit = "秒",
                            defaultValue = 1.0f,
                            onValueChange = { ctrlHoldSec = normalizeSymbolKeyHoldSeconds(it) },
                            onValueChangeFinished = { prefs.copy(symbolKeyHoldSeconds = ctrlHoldSec).save(context) },
                        )

                        HorizontalDivider()

                        var perOrientation by remember { mutableStateOf(OrientationLayouts.isEnabled(context)) }
                        SettingsToggleItem(
                            Icons.TwoTone.ScreenRotation,
                            "横竖屏分开记布局",
                            "横屏、竖屏和折叠屏分别记住上次布局",
                            checked = perOrientation,
                            onCheckedChange = {
                                perOrientation = it
                                OrientationLayouts.setEnabled(context, it)
                            },
                        )
                        HorizontalDivider()
                        var punctuationCandidate by remember {
                            mutableStateOf(SettingsPreferences.isPunctuationCommitsCandidateEnabled(context))
                        }
                        SettingsToggleItem(
                            Icons.TwoTone.Spellcheck,
                            "标点上屏首选",
                            "打字时点标点，先上屏首选再接标点",
                            checked = punctuationCandidate,
                            onCheckedChange = {
                                punctuationCandidate = it
                                SettingsPreferences.setPunctuationCommitsCandidateEnabled(context, it)
                            },
                        )
                        HorizontalDivider()
                        var pairedSymbols by remember { mutableStateOf(SettingsPreferences.isPairedSymbolsEnabled(context)) }
                        SettingsToggleItem(
                            Icons.TwoTone.DataObject,
                            "输入成对符号",
                            "输入左括号、左引号时自动补全右半边",
                            checked = pairedSymbols,
                            onCheckedChange = {
                                pairedSymbols = it
                                SettingsPreferences.setPairedSymbolsEnabled(context, it)
                            },
                        )
                        HorizontalDivider()
                        var digitSmartPunctuation by remember {
                            mutableStateOf(SettingsPreferences.isDigitSmartPunctuationEnabled(context))
                        }
                        SettingsToggleItem(
                            Icons.TwoTone.Dialpad,
                            "数字后标点自动半角",
                            "数字后输入标点先出半角，后续非数字再转全角",
                            checked = digitSmartPunctuation,
                            onCheckedChange = {
                                digitSmartPunctuation = it
                                SettingsPreferences.setDigitSmartPunctuationEnabled(context, it)
                            },
                        )
                        HorizontalDivider()
                        var enterSends by remember { mutableStateOf(SettingsPreferences.isEnterSendsEnabled(context)) }
                        SettingsToggleItem(
                            Icons.AutoMirrored.TwoTone.Send,
                            "回车发送",
                            "应用支持时回车直接发送，长按回车换行",
                            checked = enterSends,
                            onCheckedChange = {
                                enterSends = it
                                SettingsPreferences.setEnterSendsEnabled(context, it)
                            },
                            issueNote = if (enterSends) "部分应用未声明发送动作时仍会换行" else null,
                        )
                        HorizontalDivider()
                        SettingsItem(
                            Icons.TwoTone.Keyboard,
                            "物理键盘",
                            "实体键盘快捷键、候选跟随与游戏直通",
                            onClick = onOpenHardwareKeyboard,
                            showArrow = true,
                        )
                    }
                }
            }

            item(key = "sec-delete-experience") {
                InputExperienceSettings(setOf(InputExperiencePart.DELETE, InputExperiencePart.EDGE), "删除与边缘手势")
            }
        }
    }
}

/**
 * 与键盘铅笔编辑一致的直接可视化工具栏/菜单编辑器（无需「点此保存弹窗」，实时落盘）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InlineToolbarSettingsEditor(
    revision: Int,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val plugins = remember(context, revision) {
        ExtensionManager.getAllInstalledPlugins()
            .filter { SettingsPreferences.isPluginEnabled(context, it.id) }
            .flatMap { info -> info.toolbarButtons.map { it.id to it.label.ifBlank { it.id } } }
    }
    val allIds = remember(plugins) {
        (ToolbarButton.CUSTOMIZABLE.map { it.id } + plugins.map { it.first }).distinct()
    }
    var toolbar by remember(revision) { mutableStateOf(SettingsPreferences.getToolbarButtons(context).distinct()) }
    var menu by remember(revision) { mutableStateOf(SettingsPreferences.getMenuButtons(context).filter { it !in toolbar }.distinct()) }
    val unused = remember(toolbar, menu, allIds) { allIds.filter { it !in toolbar && it !in menu } }

    fun persist(newToolbar: List<String>, newMenu: List<String>) {
        val norm = QuickActionLayout.normalize(newToolbar, newMenu)
        toolbar = norm.toolbar
        menu = norm.menu
        SettingsPreferences.setQuickActions(context, norm)
        onChanged()
    }

    fun labelOf(id: String): String =
        ToolbarButton.fromId(id)?.label
            ?: plugins.firstOrNull { it.first == id }?.second
            ?: id

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("工具栏（点击移至菜单，左右箭头排序）", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (toolbar.isEmpty()) {
                    Text("工具栏为空，点击下方按钮加入", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                toolbar.forEachIndexed { idx, id ->
                    val btn = ToolbarButton.fromId(id)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        ) {
                            if (idx > 0) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "左移",
                                    modifier = Modifier.size(16.dp).clickable {
                                        val m = toolbar.toMutableList()
                                        m.add(idx - 1, m.removeAt(idx))
                                        persist(m, menu)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clickable { persist(toolbar - id, menu + id) }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (btn != null) {
                                    Icon(btn.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Text(labelOf(id), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            if (idx < toolbar.lastIndex) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "右移",
                                    modifier = Modifier.size(16.dp).clickable {
                                        val m = toolbar.toMutableList()
                                        m.add(idx + 1, m.removeAt(idx))
                                        persist(m, menu)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        Text("菜单（点按加入工具栏，右下移除到未使用）", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            menu.forEach { id ->
                val pinned = id in QuickActionLayout.PINNED_IDS
                FilterChip(
                    selected = true,
                    onClick = { persist(toolbar + id, menu - id) },
                    label = { Text(labelOf(id)) },
                    trailingIcon = if (!pinned) {
                        {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "隐藏到未使用",
                                modifier = Modifier.size(15.dp).clickable {
                                    persist(toolbar, menu - id)
                                },
                            )
                        }
                    } else null,
                )
            }
        }

        if (unused.isNotEmpty()) {
            Text("未使用（点击恢复到工具栏）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                unused.forEach { id ->
                    FilterChip(
                        selected = false,
                        onClick = { persist(toolbar + id, menu) },
                        label = { Text("+ ${labelOf(id)}") },
                    )
                }
            }
        }
    }
}

/**
 * 候选栏交互式排布区：
 * - 上方「输入框」及「左 / 中 / 右」位置：点击或将「编码icon」拖到此处切换编码归属
 * - 下方 6 槽位 `[菜单] [编码] [候选词] [关闭候选] [展开收起] [收起键盘]`：点击显隐，长按拖动排序
 */
@Composable
private fun CandidateBarDropEditor(
    config: CandidateBarLayoutConfig,
    inputTextLocation: String,
    preeditAlign: String,
    onConfigChange: (CandidateBarLayoutConfig) -> Unit,
    onPlaceComposing: (location: String, align: String?) -> Unit,
) {
    var selectedSlot by remember { mutableStateOf(CandidateBarSlot.COMPOSING) }
    var draggingSlot by remember { mutableStateOf<CandidateBarSlot?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var inputBoxBounds by remember { mutableStateOf(Rect.Zero) }
    val alignBounds = remember { mutableMapOf<String, Rect>() }
    val slotBounds = remember { mutableMapOf<CandidateBarSlot, Rect>() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. 输入框放置目标
        val inInputBox = inputTextLocation == SettingsPreferences.INPUT_TEXT_INPUT_BOX
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (inInputBox) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                if (inInputBox) 1.5.dp else 1.dp,
                if (inInputBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { inputBoxBounds = it.boundsInRoot() }
                .clickable { onPlaceComposing(SettingsPreferences.INPUT_TEXT_INPUT_BOX, null) }
                .testTag("drop-target:input-box"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("输入框", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    if (inInputBox) "编码正在输入框内显示 ✓" else "点此或拖入「编码」",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (inInputBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2. 左 / 中 / 右 位置目标
        val aligns = listOf(
            SettingsPreferences.PREEDIT_ALIGN_LEFT to "左",
            SettingsPreferences.PREEDIT_ALIGN_CENTER to "中",
            SettingsPreferences.PREEDIT_ALIGN_RIGHT to "右",
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            aligns.forEach { (alignId, alignLabel) ->
                val active = inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR && preeditAlign == alignId
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { alignBounds[alignId] = it.boundsInRoot() }
                        .clickable { onPlaceComposing(SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR, alignId) }
                        .testTag("drop-target:align-$alignId"),
                ) {
                    Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (active) "$alignLabel ✓" else alignLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 3. 候选栏 6 槽位可视化条
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                config.order.forEach { slot ->
                    val hidden = slot in config.hidden && slot.optional
                    val isSelected = selectedSlot == slot || draggingSlot == slot
                    val bg = when {
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        hidden -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    val fg = when {
                        hidden -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = bg,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (hidden) 0.35f else 0.8f),
                        ),
                        modifier = (if (slot == CandidateBarSlot.CANDIDATES) Modifier.weight(1f) else Modifier)
                            .height(36.dp)
                            .onGloballyPositioned { slotBounds[slot] = it.boundsInRoot() }
                            .pointerInput(slot, config.order) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { localOffset ->
                                        draggingSlot = slot
                                        selectedSlot = slot
                                        val b = slotBounds[slot]
                                        if (b != null) dragPointerRoot = b.topLeft + localOffset
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragPointerRoot += dragAmount
                                        val hoveredSlot = slotBounds.entries.firstOrNull { (other, rect) ->
                                            other != slot && dragPointerRoot.x in rect.left..rect.right &&
                                                dragPointerRoot.y in rect.top..rect.bottom
                                        }?.key
                                        if (hoveredSlot != null) {
                                            val targetIdx = config.order.indexOf(hoveredSlot)
                                            if (targetIdx >= 0) onConfigChange(config.moveToIndex(slot, targetIdx))
                                        }
                                    },
                                    onDragEnd = {
                                        if (slot == CandidateBarSlot.COMPOSING) {
                                            when {
                                                inputBoxBounds.contains(dragPointerRoot) ->
                                                    onPlaceComposing(SettingsPreferences.INPUT_TEXT_INPUT_BOX, null)
                                                else -> {
                                                    val alignTarget = alignBounds.entries.firstOrNull { it.value.contains(dragPointerRoot) }?.key
                                                    if (alignTarget != null) {
                                                        onPlaceComposing(SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR, alignTarget)
                                                    }
                                                }
                                            }
                                        }
                                        draggingSlot = null
                                    },
                                    onDragCancel = { draggingSlot = null },
                                )
                            }
                            .clickable {
                                selectedSlot = slot
                                if (slot.optional) {
                                    onConfigChange(config.toggleVisibility(slot))
                                }
                            }
                            .testTag("general-candidate-slot:${slot.id}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            when (slot) {
                                CandidateBarSlot.MENU -> Icon(
                                    painterResource(R.drawable.cyime_toolbar_mark),
                                    contentDescription = slot.label,
                                    tint = fg,
                                    modifier = Modifier.size(16.dp),
                                )
                                CandidateBarSlot.COMPOSING -> Text("编码", color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                CandidateBarSlot.CANDIDATES -> Text("候选词", color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                CandidateBarSlot.CLOSE -> Icon(Icons.Default.Close, contentDescription = slot.label, tint = fg, modifier = Modifier.size(16.dp))
                                CandidateBarSlot.EXPAND -> Icon(Icons.Default.KeyboardArrowDown, contentDescription = slot.label, tint = fg, modifier = Modifier.size(18.dp))
                                CandidateBarSlot.HIDE_KEYBOARD -> Icon(Icons.Default.KeyboardArrowDown, contentDescription = slot.label, tint = fg, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
