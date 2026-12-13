package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.SwapVert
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
import androidx.compose.material.icons.twotone.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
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
import com.kingzcheung.xime.ui.keyboard.GlideGestureMode
import com.kingzcheung.xime.ui.keyboard.InputGestureLocks
import com.kingzcheung.xime.ui.keyboard.KeyboardTopStyle
import com.kingzcheung.xime.ui.keyboard.MainTapGestureMode
import com.kingzcheung.xime.ui.keyboard.SpaceHoldAction
import com.kingzcheung.xime.ui.keyboard.SymbolInputMode
import com.kingzcheung.xime.ui.keyboard.normalizeCursorSwipeLines
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolKeyHoldSeconds
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolLongPressSeconds
import com.kingzcheung.xime.ui.keyboard.normalizeSymbolSwipeDistance
import com.kingzcheung.xime.ui.keyboard.rememberFloatingGeometryLocked
import com.kingzcheung.xime.ui.keyboard.rememberGlassSoftTopEdge
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.rememberRoundedKeyboardTop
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
            // 1. 主面板手势
            // 1. 主面板手势（设置层级样式 #fg_ys_261209045119）
            item(key = "sec-main-input-method") {
                SettingsSection(
                    title = "主面板手势",
                    searchKey = "主面板手势",
                    onReset = {
                        prefs.copy(
                            glideTyping = false,
                            chineseGlideTyping = false,
                            t9GlideTyping = false,
                            cornerSymbolInput = true,
                            reverseSymbolSwipe = false,
                        ).withMainTapGestureMode(MainTapGestureMode.CROSS)
                            .withGlideGestureMode(GlideGestureMode.LONG_PRESS)
                            .save(context)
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
                            "主面板外全为长按气泡；工具栏切换滑行输入时，将在以下两种预设间自动切换",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val glideActive = prefs.glideTyping || prefs.chineseGlideTyping
                        LiveMainGestureDiagramCard(
                            tapMode = prefs.mainTapGestureMode,
                            glideMode = prefs.glideGestureMode,
                            glideActive = glideActive,
                        )

                        SettingsSubGroupTitle("禁用滑行输入时")
                        HorizontalRadioRow(
                            options = MainTapGestureMode.entries.map { mode ->
                                HorizontalRadioOption(
                                    mode,
                                    mode.label,
                                    testTag = "main-tap-mode:${mode.name}",
                                )
                            },
                            selected = prefs.mainTapGestureMode,
                            onSelect = { mode ->
                                prefs.withMainTapGestureMode(mode).save(context)
                            },
                        )

                        HorizontalDivider()

                        SettingsSubGroupTitle("启用滑行输入时")
                        HorizontalRadioRow(
                            options = GlideGestureMode.entries.map { mode ->
                                HorizontalRadioOption(
                                    mode,
                                    mode.label,
                                    testTag = "glide-gesture-mode:${mode.name}",
                                )
                            },
                            selected = prefs.glideGestureMode,
                            onSelect = { mode ->
                                prefs.withGlideGestureMode(mode).save(context)
                            },
                        )

                        HorizontalDivider()

                        SettingsToggleItem(
                            icon = Icons.Outlined.SwapVert,
                            title = "拂动反向",
                            subtitle = "开启后对调上滑与下滑、左滑与右滑的输入方向",
                            checked = prefs.reverseSymbolSwipe,
                            onCheckedChange = { prefs.copy(reverseSymbolSwipe = it).save(context) },
                            searchKey = "拂动反向",
                        )

                        SettingsJumpText(
                            text = "跳转至「样式偏好 › 角标、轮盘、气泡」",
                            jumps = listOf("样式偏好 › 角标、轮盘、气泡"),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            // 2. 键盘
            item(key = "sec-keyboard") {
                var showTopStyleDetails by rememberSaveable { mutableStateOf(false) }
                var showBottomStyleDetails by rememberSaveable { mutableStateOf(false) }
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
                            "键盘调节 ↗",
                            "调节高度、宽度与悬浮位置",
                            onClick = onOpenResize,
                            showArrow = true,
                            searchKey = "调节键盘尺寸位置 ↗",
                        )
                        HorizontalDivider()
                        val roundedTop = rememberRoundedKeyboardTop()
                        val softTopEdge = rememberGlassSoftTopEdge()
                        val glassOn = prefs.frostedGlass.enabled
                        val topStyle = KeyboardTopStyle.of(roundedTop, softTopEdge, glassOn)
                        SettingsItem(
                            Icons.TwoTone.Keyboard,
                            "键盘顶部样式",
                            "当前：${topStyle.label}",
                            onClick = { showTopStyleDetails = !showTopStyleDetails },
                            showArrow = true,
                            searchKey = "键盘顶部样式",
                        )
                        if (showTopStyleDetails) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalRadioRow(
                                    options = KeyboardTopStyle.entries.map { style ->
                                        val enabled = style != KeyboardTopStyle.SOFT || glassOn
                                        HorizontalRadioOption(style, style.label, enabled = enabled, testTag = "keyboard-top-style:${style.name}")
                                    },
                                    selected = topStyle,
                                    onSelect = { style ->
                                        SettingsPreferences.setRoundedKeyboardTop(context, style.roundedTop)
                                        SettingsPreferences.setGlassSoftTopEdge(context, style.softTopEdge)
                                    },
                                )
                                if (!glassOn) SettingsConflictNote("玻璃效果", "选择「柔化」需先开启")
                            }
                        }
                        HorizontalDivider()
                        var roundedBottom by remember { mutableStateOf(SettingsPreferences.roundedKeyboardBottom(context)) }
                        SettingsItem(
                            Icons.TwoTone.Keyboard,
                            "键盘底部样式",
                            if (roundedBottom) "底部圆角，导航栏透明" else "底部直角，导航栏同色",
                            onClick = { showBottomStyleDetails = !showBottomStyleDetails },
                            showArrow = true,
                        )
                        if (showBottomStyleDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingsToggleItem(
                                    Icons.TwoTone.Keyboard,
                                    "底部圆角与透明导航栏",
                                    if (roundedBottom) "底部圆角，导航栏透明" else "底部直角，导航栏跟键盘同色",
                                    checked = roundedBottom,
                                    onCheckedChange = {
                                        roundedBottom = it
                                        SettingsPreferences.setRoundedKeyboardBottom(context, it)
                                    },
                                )
                                SettingsToggleItem(
                                    SplitKeyboardIcon,
                                    "分体键盘",
                                    "26 键和 14 键分成左右两半",
                                    checked = prefs.splitKeyboardEnabled,
                                    onCheckedChange = { SettingsPreferences.setSplitKeyboardEnabled(context, it) },
                                )
                                SettingsToggleItem(
                                    Icons.TwoTone.Keyboard,
                                    "右半边也放 G 键",
                                    "分体时右半边也有一个 G 键",
                                    checked = prefs.splitRightG,
                                    onCheckedChange = { SettingsPreferences.setSplitRightGEnabled(context, it) },
                                    lockMessage = if (prefs.splitKeyboardEnabled) null else "打开「分体键盘」后可用",
                                )
                                SettingsToggleItem(
                                    Icons.TwoTone.FormatColorFill,
                                    "填满留空处",
                                    "填满分体中缝和两侧空白",
                                    checked = prefs.fillBlankAreas,
                                    onCheckedChange = { SettingsPreferences.setKeyboardBlankFilled(context, it) },
                                )
                                SettingsToggleItem(
                                    Icons.TwoTone.Straighten,
                                    "加宽按键",
                                    "缩小边距和键缝",
                                    checked = prefs.wideKeys,
                                    onCheckedChange = { SettingsPreferences.setWideKeysEnabled(context, it) },
                                )
                                SettingsToggleItem(
                                    Icons.TwoTone.ViewWeek,
                                    "14键均匀排布",
                                    "合并键宽度更均匀",
                                    checked = prefs.evenMergedKeys,
                                    onCheckedChange = { SettingsPreferences.setEvenMergedKeysEnabled(context, it) },
                                    conflictWith = if (prefs.splitKeyboardEnabled) "分体键盘" else null,
                                    conflictDetail = "请先关闭分体键盘",
                                )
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
                    }
                }
            }

            // 3. 候选栏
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
                        // 子组 1：栏位排布
                        SettingsSubGroupTitle("栏位排布")
                        CandidateBarDropEditor(
                            config = barConfig,
                            inputTextLocation = inputTextLocation,
                            preeditAlign = preeditAlign,
                            preeditStyle = preeditStyle,
                            bubbleOpacity = bubbleOpacity,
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
                            "直接按住并拖动「编码」至上方「输入框」、中间「左 / 中 / 右」或下方候选栏任意槽位；点击可切换显隐或位置",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalCheckboxRow(
                            options = listOf(
                                HorizontalCheckboxOption(
                                    value = "merge",
                                    label = "合并右侧收起按钮",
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

                        HorizontalDivider()

                        // 子组 2：编码显示
                        SettingsSubGroupTitle("编码显示")
                        if (inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR) {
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
                        DoublePinyinRawPreeditToggle()

                        HorizontalDivider()

                        // 子组 3：候选交互
                        SettingsSubGroupTitle("候选交互")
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

                        HorizontalDivider()

                        // 子组 4：候选注释
                        SettingsSubGroupTitle("候选注释")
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

                        SettingsJumpText(
                            text = "跳转至「样式偏好 › 候选栏字体样式」",
                            jumps = listOf("样式偏好 › 候选栏字体样式"),
                            style = MaterialTheme.typography.bodySmall,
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
                            longPressModifierLatch = false,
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
                                HorizontalRadioOption(SpaceHoldAction.CURSOR, "移动光标", testTag = "space-fn:cursor"),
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

                        var modifierLatch by remember(prefs.longPressModifierLatch) { mutableStateOf(prefs.longPressModifierLatch) }
                        var ctrlHoldSec by remember(prefs.symbolKeyHoldSeconds) { mutableFloatStateOf(prefs.symbolKeyHoldSeconds) }
                        SettingsToggleItem(
                            icon = Icons.TwoTone.Keyboard,
                            title = "长按触发按住修饰键(shift, ctrl, alt)",
                            subtitle = "shift 为 shift，符号面板键为 ctrl，数字面板键为 alt，使用一次后恢复",
                            checked = modifierLatch,
                            onCheckedChange = {
                                modifierLatch = it
                                prefs.copy(longPressModifierLatch = it).save(context)
                            },
                            searchKey = "长按触发按住修饰键",
                        )
                        NumericSliderRow(
                            title = "长按时长",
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
 * 候选栏交互式排布区：
 * - 上方「输入框」及「左 / 中 / 右」位置：点击或将「编码icon」拖到此处切换编码归属
 * - 下方 6 槽位 `[菜单] [编码] [候选词] [关闭候选] [展开收起] [收起键盘]`：点击显隐，长按拖动排序
 */
@Composable
private fun CandidateBarDropEditor(
    config: CandidateBarLayoutConfig,
    inputTextLocation: String,
    preeditAlign: String,
    preeditStyle: String,
    bubbleOpacity: Float,
    onConfigChange: (CandidateBarLayoutConfig) -> Unit,
    onPlaceComposing: (location: String, align: String?) -> Unit,
) {
    val density = LocalDensity.current
    var selectedSlot by remember { mutableStateOf(CandidateBarSlot.COMPOSING) }
    var draggingSlot by remember { mutableStateOf<CandidateBarSlot?>(null) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var containerRootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var inputBoxBounds by remember { mutableStateOf(Rect.Zero) }
    val alignBounds = remember { mutableMapOf<String, Rect>() }
    var barRowBounds by remember { mutableStateOf(Rect.Zero) }
    val slotBounds = remember { mutableMapOf<CandidateBarSlot, Rect>() }
    val latestConfig by rememberUpdatedState(config)
    val latestOnConfigChange by rememberUpdatedState(onConfigChange)
    val latestOnPlaceComposing by rememberUpdatedState(onPlaceComposing)

    fun finishComposingDrop(dropPoint: Offset) {
        when {
            inputBoxBounds.contains(dropPoint) ->
                latestOnPlaceComposing(SettingsPreferences.INPUT_TEXT_INPUT_BOX, null)
            else -> {
                val alignTarget = alignBounds.entries.firstOrNull { it.value.contains(dropPoint) }?.key
                if (alignTarget != null) {
                    latestOnPlaceComposing(SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR, alignTarget)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { containerRootTopLeft = it.boundsInRoot().topLeft },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 1. 模拟输入框放置目标（当编码在输入框内时直接展示可拖动的「编码」胶囊）
            val inInputBox = inputTextLocation == SettingsPreferences.INPUT_TEXT_INPUT_BOX
            val hoverInputBox = draggingSlot == CandidateBarSlot.COMPOSING && inputBoxBounds.contains(dragPointerRoot)
            var inputPillBounds by remember { mutableStateOf(Rect.Zero) }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    hoverInputBox -> MaterialTheme.colorScheme.primaryContainer
                    inInputBox -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    if (inInputBox || hoverInputBox) 1.5.dp else 1.dp,
                    if (inInputBox || hoverInputBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("输入框", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (inInputBox) {
                            DraggableComposingBadge(
                                label = "编码 ni'hao",
                                preeditStyle = SettingsPreferences.PREEDIT_STYLE_BLOCK,
                                bubbleOpacity = 1f,
                                onBoundsChanged = { inputPillBounds = it },
                                onDragStart = { localOffset ->
                                    draggingSlot = CandidateBarSlot.COMPOSING
                                    selectedSlot = CandidateBarSlot.COMPOSING
                                    dragPointerRoot = inputPillBounds.topLeft + localOffset
                                },
                                onDrag = { delta -> dragPointerRoot += delta },
                                onDragEnd = {
                                    finishComposingDrop(dragPointerRoot)
                                    draggingSlot = null
                                },
                                onDragCancel = { draggingSlot = null },
                                modifier = Modifier.testTag("draggable-composing:input"),
                            )
                        }
                    }
                    Text(
                        if (hoverInputBox) "松手放入输入框" else if (inInputBox) "可拖至下方左/中/右" else "点此或拖入「编码」",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (inInputBox || hoverInputBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. 候选栏编码位置（左 / 中 / 右）：当前激活格内嵌可自由拖动的「编码」预览胶囊
            val aligns = listOf(
                SettingsPreferences.PREEDIT_ALIGN_LEFT to "左",
                SettingsPreferences.PREEDIT_ALIGN_CENTER to "中",
                SettingsPreferences.PREEDIT_ALIGN_RIGHT to "右",
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                aligns.forEach { (alignId, alignLabel) ->
                    val active = inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR && preeditAlign == alignId
                    val hovered = draggingSlot == CandidateBarSlot.COMPOSING &&
                        alignBounds[alignId]?.contains(dragPointerRoot) == true
                    var badgeBounds by remember { mutableStateOf(Rect.Zero) }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            hovered -> MaterialTheme.colorScheme.primaryContainer
                            active -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            if (active || hovered) 1.5.dp else 1.dp,
                            if (active || hovered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { alignBounds[alignId] = it.boundsInRoot() }
                            .clickable { onPlaceComposing(SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR, alignId) }
                            .testTag("drop-target:align-$alignId"),
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                DraggableComposingBadge(
                                    label = "$alignLabel · 编码",
                                    preeditStyle = preeditStyle,
                                    bubbleOpacity = bubbleOpacity,
                                    onBoundsChanged = { badgeBounds = it },
                                    onDragStart = { localOffset ->
                                        draggingSlot = CandidateBarSlot.COMPOSING
                                        selectedSlot = CandidateBarSlot.COMPOSING
                                        dragPointerRoot = badgeBounds.topLeft + localOffset
                                    },
                                    onDrag = { delta -> dragPointerRoot += delta },
                                    onDragEnd = {
                                        finishComposingDrop(dragPointerRoot)
                                        draggingSlot = null
                                    },
                                    onDragCancel = { draggingSlot = null },
                                    modifier = Modifier.testTag("draggable-composing:align-$alignId"),
                                )
                            } else {
                                Text(
                                    text = if (hovered) "放至$alignLabel" else alignLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (hovered) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (hovered) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 3. 候选栏 6 槽位可视化条（「编码」直接拖动，「其他槽位」长按拖动）
            val rightMergedSlots = config.order.filter {
                it !in config.hidden && (it == CandidateBarSlot.CLOSE || it == CandidateBarSlot.EXPAND || it == CandidateBarSlot.HIDE_KEYBOARD)
            }
            val firstMergedRightSlot = if (config.mergeRightButtons) rightMergedSlots.firstOrNull() else null
            var mergedCycleIndex by remember { mutableIntStateOf(0) }
            LaunchedEffect(config.mergeRightButtons, rightMergedSlots) {
                if (config.mergeRightButtons && rightMergedSlots.size > 1) {
                    while (true) {
                        kotlinx.coroutines.delay(1200L)
                        mergedCycleIndex = (mergedCycleIndex + 1) % rightMergedSlots.size
                    }
                } else {
                    mergedCycleIndex = 0
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { barRowBounds = it.boundsInRoot() },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    config.order.forEach { slot ->
                        key(slot) {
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
                            fun onSlotDragStart(localOffset: Offset) {
                                draggingSlot = slot
                                selectedSlot = slot
                                val b = slotBounds[slot]
                                if (b != null) dragPointerRoot = b.topLeft + localOffset
                            }
                            fun onSlotDrag(dragAmount: Offset) {
                                dragPointerRoot += dragAmount
                                // 「编码」往上拖出候选栏行时专注切换上方/输入框归属，不误改候选栏槽位顺序
                                if (slot == CandidateBarSlot.COMPOSING &&
                                    barRowBounds.height > 0f &&
                                    dragPointerRoot.y < barRowBounds.top - with(density) { 8.dp.toPx() }
                                ) {
                                    return
                                }
                                val hoveredSlot = slotBounds.entries.firstOrNull { (other, rect) ->
                                    other != slot && dragPointerRoot.x in rect.left..rect.right &&
                                        dragPointerRoot.y in rect.top..rect.bottom
                                }?.key
                                if (hoveredSlot != null) {
                                    val currentOrder = latestConfig.order
                                    val targetIdx = currentOrder.indexOf(hoveredSlot)
                                    if (targetIdx >= 0) {
                                        latestOnConfigChange(latestConfig.moveToIndex(slot, targetIdx))
                                    }
                                }
                            }
                            fun onSlotDragEnd() {
                                if (slot == CandidateBarSlot.COMPOSING) {
                                    finishComposingDrop(dragPointerRoot)
                                }
                                draggingSlot = null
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
                                    .pointerInput(slot) {
                                        if (slot == CandidateBarSlot.COMPOSING) {
                                            detectDragGestures(
                                                onDragStart = ::onSlotDragStart,
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    onSlotDrag(amount)
                                                },
                                                onDragEnd = ::onSlotDragEnd,
                                                onDragCancel = { draggingSlot = null },
                                            )
                                        } else {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = ::onSlotDragStart,
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    onSlotDrag(amount)
                                                },
                                                onDragEnd = ::onSlotDragEnd,
                                                onDragCancel = { draggingSlot = null },
                                            )
                                        }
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
                                    val showCyclingMerged = config.mergeRightButtons &&
                                        slot == firstMergedRightSlot &&
                                        rightMergedSlots.size > 1
                                    if (showCyclingMerged) {
                                        val cycleSlot = rightMergedSlots[mergedCycleIndex % rightMergedSlots.size]
                                        Crossfade(targetState = cycleSlot, label = "merged-right-slot-icon") { iconSlot ->
                                            CandidateBarSlotIcon(iconSlot, fg)
                                        }
                                    } else {
                                        CandidateBarSlotIcon(slot, fg)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 实时跟手浮动幽灵卡片
        draggingSlot?.let { activeDrag ->
            val relOffset = dragPointerRoot - containerRootTopLeft
            val pillHalfW = with(density) { 28.dp.toPx() }
            val pillHalfH = with(density) { 16.dp.toPx() }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .zIndex(20f)
                    .offset {
                        IntOffset(
                            (relOffset.x - pillHalfW).roundToInt(),
                            (relOffset.y - pillHalfH).roundToInt(),
                        )
                    }
                    .shadow(6.dp, RoundedCornerShape(10.dp)),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    CandidateBarSlotIcon(activeDrag, MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun DraggableComposingBadge(
    label: String,
    preeditStyle: String,
    bubbleOpacity: Float,
    onBoundsChanged: (Rect) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = when (preeditStyle) {
        SettingsPreferences.PREEDIT_STYLE_LINE -> RoundedCornerShape(4.dp)
        SettingsPreferences.PREEDIT_STYLE_STRIP -> RoundedCornerShape(6.dp)
        SettingsPreferences.PREEDIT_STYLE_BLOCK -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(999.dp)
    }
    val fillAlpha = if (preeditStyle == SettingsPreferences.PREEDIT_STYLE_BUBBLE) {
        bubbleOpacity.coerceIn(0.25f, 1f)
    } else 1f
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = fillAlpha),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)),
        modifier = modifier
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { latestOnDragStart(it) },
                    onDrag = { change, amount ->
                        change.consume()
                        latestOnDrag(amount)
                    },
                    onDragEnd = { latestOnDragEnd() },
                    onDragCancel = { latestOnDragCancel() },
                )
            },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CandidateBarSlotIcon(slot: CandidateBarSlot, fg: Color) {
    val inputPrefs = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences()
    when (slot) {
        CandidateBarSlot.MENU -> Icon(
            painterResource(R.drawable.cyime_toolbar_mark),
            contentDescription = slot.label,
            tint = fg,
            modifier = Modifier.size(16.dp),
        )
        CandidateBarSlot.COMPOSING -> Text("编码", color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        CandidateBarSlot.CANDIDATES -> Text("候选词", color = fg, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        CandidateBarSlot.CLOSE -> Icon(
            com.kingzcheung.xime.keyboard.candidateCloseIconForPreset(inputPrefs.candidateBarIconPreset),
            contentDescription = slot.label,
            tint = fg,
            modifier = Modifier.size(16.dp),
        )
        CandidateBarSlot.EXPAND -> Icon(
            com.kingzcheung.xime.keyboard.candidateExpandIconForPreset(inputPrefs.candidateBarIconPreset),
            contentDescription = slot.label,
            tint = fg,
            modifier = Modifier.size(18.dp),
        )
        CandidateBarSlot.HIDE_KEYBOARD -> Icon(
            com.kingzcheung.xime.keyboard.hideKeyboardIconForPreset(inputPrefs.hideKeyboardIconPreset),
            contentDescription = slot.label,
            tint = fg,
            modifier = Modifier.size(16.dp),
        )
    }
}
