package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.twotone.Dialpad
import androidx.compose.material.icons.twotone.Gesture
import androidx.compose.material.icons.twotone.FormatListNumbered
import androidx.compose.material.icons.twotone.FormatColorFill
import androidx.compose.material.icons.twotone.AspectRatio
import androidx.compose.material.icons.twotone.DataObject
import androidx.compose.material.icons.twotone.RecordVoiceOver
import androidx.compose.material.icons.twotone.Spellcheck
import androidx.compose.material.icons.twotone.EmojiSymbols
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.ScreenRotation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.twotone.Send
import androidx.compose.material.icons.twotone.Straighten
import androidx.compose.material.icons.twotone.ViewWeek
import androidx.compose.material.icons.twotone.Reorder
import androidx.compose.material.icons.twotone.VerticalAlignBottom
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Lightbulb
import androidx.compose.material.icons.twotone.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.SettingsPreferences

/** 「键盘布局」里各布局一行的图标：26 键用键盘，九键与 14 键用拨号盘，滑行输入用手势。 */
private val LayoutInputCategory.icon: androidx.compose.ui.graphics.vector.ImageVector
    get() = when (this) {
        LayoutInputCategory.Qwerty -> Icons.TwoTone.Keyboard
        LayoutInputCategory.Nine -> Icons.TwoTone.Dialpad
        LayoutInputCategory.Glide -> Icons.TwoTone.Gesture
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutDisplaySettingsContent(
    onBack: () -> Unit,
    onOpenLayout: (String) -> Unit = {},
    /** 首页或设置搜索直接打开某个子页；返回回到进来的地方。 */
    initialPage: String? = null,
) {
    // One index page; each group opens as its own sub-page. Settings themselves are unchanged.
    var openPage by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(initialPage?.takeIf { p -> LayoutDisplayPages.any { it.first == p } })
    }
    // 首页直接进入的子页（候选词、按键与手势）返回首页，不经过「键盘布局」。
    val direct = initialPage != null
    SettingsSubPages(openPage, onBack = { if (direct) onBack() else openPage = null }, handleBack = !direct) { page ->
        LayoutDisplayPage(page, onBack, onOpenLayout, openPage = { openPage = it },
            closePage = { if (direct) onBack() else openPage = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayoutDisplayPage(
    page: String?,
    onBack: () -> Unit,
    onOpenLayout: (String) -> Unit,
    openPage: (String) -> Unit,
    closePage: () -> Unit,
) {
    val context = LocalContext.current
    val pageTitle = LayoutDisplayPages.firstOrNull { it.first == page }?.second
    // 「左右滑展开候选」放在这一层：「候选栏按钮」里开关它，「候选样式」里的「每页候选词数」跟着改说法（11-22 他：两个要配套）。
    var swipeExpand by remember { mutableStateOf(SettingsPreferences.isCandidateSwipeExpand(context)) }
    // 候选栏两种用法：默认（1.15.101）／经典（右边一格关）。存的还是两个旧开关，名字不改：经典 = 左右滑展开 + 关闭键放右边。
    // 11-24 加第三种「收键盘」（= 1.15.103）。
    var rightKey by remember { mutableStateOf(SettingsPreferences.candidateRightKey(context)) }
    val rightKeyCloses = rightKey == com.kingzcheung.xime.settings.CandidateRightKey.CLOSE

    KeyboardSettingsScaffold(pageTitle ?: "布局与手势", { if (page != null) closePage() else onBack() },
        preview = true, example = if (page == "candidates") com.kingzcheung.xime.keyboard.KeyboardPanelLaunch.Example.Candidates
            else com.kingzcheung.xime.keyboard.KeyboardPanelLaunch.Example.Keyboard) { modifier ->
        val listState = rememberSettingsSearchListState()
        LazyColumn(
            state = listState,
            modifier = modifier.settingsGutterScroll(listState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = keyboardPreviewContentPadding()
        ) {
            if (page == "keyboard_layouts") item {
                SettingsSection(title = "键盘布局", content = {
                    val japanese = com.kingzcheung.xime.settings.LanguagePreferences.japaneseOn(context)
                    listOf(LayoutInputCategory.Qwerty, LayoutInputCategory.Nine).forEachIndexed { index, category ->
                        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        SettingsItem(category.icon, category.title, category.description(japanese),
                            onClick = { onOpenLayout(category.route) }, showArrow = true)
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsItem(Icons.TwoTone.DashboardCustomize, "布局管理", "选择切换栏里的布局，编辑自定义布局",
                        onClick = { context.startActivity(android.content.Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java)) },
                        showArrow = true)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsItem(Icons.TwoTone.Keyboard, "物理键盘", "实体键盘快捷键、候选跟随与游戏直通",
                        onClick = { onOpenLayout(SettingsRoutes.HardwareKeyboard) }, showArrow = true)
                })
            }
            if (page == "bottom_gap") item {
                FixedBottomCalibrationSettings()
            }
            if (page == null) item {
                SettingsSection(title = "布局与滑行", content = {
                    SettingsItem(Icons.TwoTone.Keyboard, "键盘布局", "26 键、九键与 14 键、布局管理与物理键盘",
                        onClick = { openPage("keyboard_layouts") }, showArrow = true)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsItem(Icons.TwoTone.Gesture, LayoutInputCategory.Glide.title, LayoutInputCategory.Glide.description,
                        onClick = { onOpenLayout(LayoutInputCategory.Glide.route) }, showArrow = true)
                })
            }
            if (page == null) item {
                InputExperienceSettings(setOf(InputExperiencePart.SYMBOLS, InputExperiencePart.FLICK_DISC), "手势")
            }
            if (page == null) item {
                SettingsSection(title = "布局", content = {
                    var perOrientation by remember {
                        mutableStateOf(com.kingzcheung.xime.settings.OrientationLayouts.isEnabled(context))
                    }
                    SettingsToggleItem(Icons.TwoTone.ScreenRotation, "横竖屏分开记布局",
                        "横屏、竖屏和折叠屏的两块屏各用各的布局",
                        checked = perOrientation, onCheckedChange = {
                            perOrientation = it; com.kingzcheung.xime.settings.OrientationLayouts.setEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var punctuationCandidate by remember {
                        mutableStateOf(SettingsPreferences.isPunctuationCommitsCandidateEnabled(context))
                    }
                    SettingsToggleItem(Icons.TwoTone.Spellcheck, "标点上屏首选",
                        "打字时点标点，先上屏首选再接标点",
                        checked = punctuationCandidate, onCheckedChange = {
                            punctuationCandidate = it; SettingsPreferences.setPunctuationCommitsCandidateEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var pairedSymbols by remember { mutableStateOf(SettingsPreferences.isPairedSymbolsEnabled(context)) }
                    SettingsToggleItem(Icons.TwoTone.DataObject, "输入成对符号",
                        "输入左括号、左引号时自动补上右半边",
                        checked = pairedSymbols, onCheckedChange = {
                            pairedSymbols = it; SettingsPreferences.setPairedSymbolsEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var digitSmartPunctuation by remember { mutableStateOf(SettingsPreferences.isDigitSmartPunctuationEnabled(context)) }
                    SettingsToggleItem(Icons.TwoTone.Dialpad, "数字后标点自动半角",
                        "数字后输入「。」「，」「、」先上半角，后续非数字再转全角；关闭则原样上屏，退格一次可转半角",
                        checked = digitSmartPunctuation, onCheckedChange = {
                            digitSmartPunctuation = it; SettingsPreferences.setDigitSmartPunctuationEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var enterSends by remember { mutableStateOf(SettingsPreferences.isEnterSendsEnabled(context)) }
                    SettingsToggleItem(Icons.AutoMirrored.TwoTone.Send, "回车发送",
                        "应用支持时，回车直接发送消息，长按回车换行",
                        checked = enterSends, onCheckedChange = {
                            enterSends = it; SettingsPreferences.setEnterSendsEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val split = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().splitKeyboardEnabled
                    SettingsToggleItem(SplitKeyboardIcon, "分体键盘",
                        "26 键和 14 键分成左右两半，屏幕窄时不分",
                        checked = split, onCheckedChange = { SettingsPreferences.setSplitKeyboardEnabled(context, it) })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val rightG = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().splitRightG
                    SettingsToggleItem(Icons.TwoTone.Keyboard, "右半边也放 G 键",
                        "分体时右半边也有一个 G 键",
                        checked = rightG, onCheckedChange = { SettingsPreferences.setSplitRightGEnabled(context, it) },
                        lockMessage = if (split) null else "打开上面的「分体键盘」后可用")
                    if (split) SplitRightGLegend(rightG)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val filled = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().fillBlankAreas
                    SettingsToggleItem(Icons.TwoTone.FormatColorFill, "填满留空处",
                        "用键盘背景填满分体中缝和两侧空白",
                        checked = filled, onCheckedChange = { SettingsPreferences.setKeyboardBlankFilled(context, it) })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val wideKeys = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().wideKeys
                    SettingsToggleItem(Icons.TwoTone.Straighten, "加宽按键",
                        "缩小边距和键缝，按键更宽",
                        checked = wideKeys, onCheckedChange = { SettingsPreferences.setWideKeysEnabled(context, it) })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val evenMerged = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().evenMergedKeys
                    SettingsToggleItem(Icons.TwoTone.ViewWeek, "14键均匀排布",
                        "14 键等合并键布局里，各键宽度更均匀",
                        checked = evenMerged, onCheckedChange = { SettingsPreferences.setEvenMergedKeysEnabled(context, it) },
                        lockMessage = if (split) "关闭「分体键盘」后可用" else null,
                        searchKey = "合并键均匀排布")
                    if (!split) EvenMergedKeysLegend(evenMerged)
                })
            }
            if (page == null) item {
                SettingsSection(title = "数字面板", content = {
                    var autoNumberKeyboard by remember {
                        mutableStateOf(SettingsPreferences.isAutoNumberKeyboardEnabled(context))
                    }
                    Row(
                        modifier = Modifier.settingsSearchAnchor("数字框自动数字键盘")
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "数字框自动数字面板",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "在号码、验证码等输入框里自动打开数字面板",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoNumberKeyboard,
                            onCheckedChange = { newValue ->
                                autoNumberKeyboard = newValue
                                SettingsPreferences.setAutoNumberKeyboardEnabled(context, newValue)
                            }
                        )
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    NumberPadOrderChoice()
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsItem(Icons.TwoTone.EmojiSymbols, "左栏符号",
                        "数字面板左侧一列的符号",
                        onClick = { com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor(context,
                            com.kingzcheung.xime.ui.keyboard.SideSymbolTarget.NUMBER) },
                        showArrow = true, searchKey = "数字键盘左栏符号")
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    val numberRowPrefs = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences()
                    val numberRow = numberRowPrefs.numberRow
                    SettingsToggleItem(Icons.TwoTone.FormatListNumbered, "数字行",
                        "在 26 键、14 键字母上方加一排数字",
                        checked = numberRow, onCheckedChange = { SettingsPreferences.setNumberRowEnabled(context, it) },
                        onClick = { com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor(context,
                            com.kingzcheung.xime.ui.keyboard.SideSymbolTarget.NUMBER_ROW) },
                        showArrow = true)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsToggleItem(Icons.TwoTone.FormatListNumbered, "数字行和字母一样高",
                        "关着时数字行矮一点。键盘总高不变",
                        checked = numberRowPrefs.numberRowFullHeight,
                        onCheckedChange = { SettingsPreferences.setNumberRowFullHeight(context, it) })
                })
            }
            if (page == null) item {
                SettingsSection(title = "短语", content = {
                    var digitPhrases by remember { mutableStateOf(com.kingzcheung.xime.service.DigitPhrases.isEnabled(context)) }
                    SettingsToggleItem(Icons.TwoTone.Dialpad, "数字出短语",
                        "打数字时，候选里给出编码相符的「我的短语」",
                        checked = digitPhrases, onCheckedChange = {
                            digitPhrases = it
                            com.kingzcheung.xime.service.DigitPhrases.setEnabled(context, it)
                        },
                        costItem = com.kingzcheung.xime.settings.PerformanceCosts.Item.DIGIT_PHRASES)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var englishPhrases by remember { mutableStateOf(com.kingzcheung.xime.service.EnglishPhrases.isEnabled(context)) }
                    SettingsToggleItem(Icons.TwoTone.Dialpad, "英文出短语",
                        "英文打出短语编码时，候选里给出「我的短语」",
                        checked = englishPhrases, onCheckedChange = {
                            englishPhrases = it
                            com.kingzcheung.xime.service.EnglishPhrases.setEnabled(context, it)
                        })
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    var numberHistory by remember { mutableStateOf(com.kingzcheung.xime.service.NumberHistory.isEnabled(context)) }
                    SettingsToggleItem(Icons.TwoTone.Dialpad, "联想常用数字",
                        "打过的常用长数字，打开头时直接给出",
                        checked = numberHistory, onCheckedChange = {
                            numberHistory = it
                            com.kingzcheung.xime.service.NumberHistory.setEnabled(context, it)
                        })
                })
            }
            if (page == "candidates") item {
                // 11-22 他：「拼音位置这么重要的东西还是放最后?」候选词页按常用程度排：拼音显示 → 候选样式 → 候选栏按钮 → 注释；
                // 各组里也是常用的在前。只换位置，键和默认值都没动。
                SettingsSection(title = "拼音显示", content = {
                    var inputTextLocation by remember {
                        mutableStateOf(SettingsPreferences.getInputTextLocation(context))
                    }

                    Column(Modifier.settingsSearchAnchor("编码显示")) {
                        Text(
                            text = "编码显示",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                        )
                        Text(
                            text = "未上屏的编码显示在哪里",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, bottom = 12.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CodeDisplayCard(
                                title = "显示在输入框",
                                isSelected = inputTextLocation == SettingsPreferences.INPUT_TEXT_INPUT_BOX,
                                showCodeInInputBox = true,
                                onClick = {
                                    inputTextLocation = SettingsPreferences.INPUT_TEXT_INPUT_BOX
                                    SettingsPreferences.setInputTextLocation(context, SettingsPreferences.INPUT_TEXT_INPUT_BOX)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            CodeDisplayCard(
                                title = "显示在候选栏",
                                isSelected = inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR,
                                showCodeInInputBox = false,
                                onClick = {
                                    inputTextLocation = SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR
                                    SettingsPreferences.setInputTextLocation(context, SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (inputTextLocation == SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR) {
                        var showPreview by remember { mutableStateOf(SettingsPreferences.showPreeditPreview(context)) }
                        SettingsToggleItem(Icons.TwoTone.DataObject, "显示拼音编辑栏", "打字时显示拼音，部分方案可点按修改",
                            showPreview, { showPreview = it; SettingsPreferences.setShowPreeditPreview(context, it) })
                        if (showPreview) {
                            // 拼音位置三选一（11-19）：默认照旧浮在键盘上方的气泡；「紧贴候选上方」是贴在键盘边框上的小签（11-20 他按微信那张图定的）；
                            // 「候选栏左侧」11-20 他要求去掉，存过的（含老开关「拼音放在键盘内」）按小签读。两张图例卡，和上面「编码显示」一个样（11-20「同样需要设置图例」）。
                            // 11-21 他：「总共是 4 种样式，每种都能调整位置，左中右」——四张样式卡（两行），下面三张靠哪边的卡。
                            var preeditStyle by remember { mutableStateOf(SettingsPreferences.preeditStyle(context)) }
                            var preeditAlign by remember { mutableStateOf(SettingsPreferences.preeditAlign(context)) }
                            val styles = listOf(
                                Triple(SettingsPreferences.PREEDIT_STYLE_BUBBLE, "气泡", "浮在键盘上方，会挡住一点输入框"),
                                Triple(SettingsPreferences.PREEDIT_STYLE_LINE, "小标签", "贴着键盘上边，和拼音一样宽，不挡输入框"),
                                Triple(SettingsPreferences.PREEDIT_STYLE_BLOCK, "方块", "比小标签更高、字更大，不挡输入框"),
                                Triple(SettingsPreferences.PREEDIT_STYLE_STRIP, "整行", "键盘加高一行放拼音，和键盘连成一块。"),
                            )
                            val aligns = listOf(
                                SettingsPreferences.PREEDIT_ALIGN_LEFT to "靠左",
                                SettingsPreferences.PREEDIT_ALIGN_CENTER to "居中",
                                SettingsPreferences.PREEDIT_ALIGN_RIGHT to "靠右",
                            )
                            Column(Modifier.fillMaxWidth().settingsSearchAnchor("拼音位置", bleed = 16.dp, bleedVertical = 6.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("拼音位置", style = MaterialTheme.typography.titleSmall)
                                styles.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        pair.forEach { (style, label, _) ->
                                            PreeditStyleCard(title = label, style = style, isSelected = preeditStyle == style,
                                                onClick = { preeditStyle = style; SettingsPreferences.setPreeditStyle(context, style) },
                                                modifier = Modifier.weight(1f), align = preeditAlign)
                                        }
                                    }
                                }
                                styles.firstOrNull { it.first == preeditStyle }?.let { (_, _, description) ->
                                    Text(description, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                            Column(Modifier.fillMaxWidth().settingsSearchAnchor("拼音靠哪边", bleed = 16.dp, bleedVertical = 6.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("拼音靠哪边", style = MaterialTheme.typography.titleSmall)
                                // 140dp：贴边方块比小签高一截（11-21 图例按实际比例画），130dp 时方块会把键盘挤出卡片。
                                Row(Modifier.fillMaxWidth().height(140.dp).padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    aligns.forEach { (align, label) ->
                                        PreeditStyleCard(title = label, style = preeditStyle, isSelected = preeditAlign == align,
                                            onClick = { preeditAlign = align; SettingsPreferences.setPreeditAlign(context, align) },
                                            modifier = Modifier.weight(1f), align = align, testTag = "preedit-align:$align")
                                    }
                                }
                            }
                            // 拼音大小与拼音气泡不透明度紧跟拼音样式放一起，方便就地微调。
                            var preeditScale by remember { mutableStateOf(SettingsPreferences.preeditTextScale(context)) }
                            var bubbleOpacity by remember { mutableStateOf(SettingsPreferences.preeditBubbleOpacity(context)) }
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                NumericSliderRow(
                                    title = "拼音大小",
                                    subtitle = "调节拼音小标签/整行/气泡字号（75%~140%）",
                                    value = preeditScale,
                                    valueRange = 0.75f..1.40f,
                                    step = 0.05f,
                                    displayScale = 100f,
                                    unit = "%",
                                    defaultValue = 1.0f,
                                    sliderTag = "preedit-text-scale-slider",
                                    onValueChange = { preeditScale = SettingsPreferences.normalizePreeditTextScale(it) },
                                    onValueChangeFinished = { SettingsPreferences.setPreeditTextScale(context, preeditScale) },
                                    modifier = Modifier.settingsSearchAnchor("拼音大小", bleed = 16.dp, bleedVertical = 6.dp),
                                )
                                NumericSliderRow(
                                    title = "拼音气泡不透明度",
                                    subtitle = "调低更透明（0~100%，间隔 5%）",
                                    value = bubbleOpacity,
                                    valueRange = 0f..1f,
                                    step = 0.05f,
                                    displayScale = 100f,
                                    unit = "%",
                                    defaultValue = 0.85f,
                                    sliderTag = "preedit-bubble-opacity-slider",
                                    onValueChange = { bubbleOpacity = SettingsPreferences.normalizePreeditBubbleOpacity(it) },
                                    onValueChangeFinished = { SettingsPreferences.setPreeditBubbleOpacity(context, bubbleOpacity) },
                                    modifier = Modifier.settingsSearchAnchor("拼音气泡不透明度", bleed = 16.dp, bleedVertical = 6.dp),
                                )
                            }
                            // 贴边拼音显示纠正读音（#586，默认开 = 原来的样子）：只在小标签、方块、整行时显示，气泡本来就照打的字母。
                            if (preeditStyle != SettingsPreferences.PREEDIT_STYLE_BUBBLE) {
                                var lineCorrected by remember { mutableStateOf(SettingsPreferences.preeditLineCorrected(context)) }
                                SettingsToggleItem(Icons.TwoTone.Spellcheck, "拼音显示改正后的读音",
                                    "首选是纠错来的词时，拼音换成改正后的读音，改动的字母标红。关掉时照打的字母显示",
                                    lineCorrected, { lineCorrected = it; SettingsPreferences.setPreeditLineCorrected(context, it) })
                            }
                            // 拼音标调（用户 11-20「能不能在拼音上显示声调」）：只改气泡／小签里的显示，默认关。
                            var preeditTones by remember { mutableStateOf(SettingsPreferences.preeditTones(context)) }
                            SettingsToggleItem(Icons.TwoTone.RecordVoiceOver, "拼音显示声调",
                                "按首选字标调，如 jiù'shì'zhè'yàng，只改显示",
                                preeditTones, { preeditTones = it; SettingsPreferences.setPreeditTones(context, it) })
                        }
                    }
                    // 不常改的两项放在这一组最后（11-22 他：按常用程度排）。
                    DoublePinyinRawPreeditToggle()
                    var showCorrectionMarks by remember { mutableStateOf(SettingsPreferences.showCorrectionMarks(context)) }
                    SettingsToggleItem(Icons.TwoTone.Spellcheck, "显示纠错标记",
                        "在纠错候选旁显示改正后的拼音",
                        showCorrectionMarks, { showCorrectionMarks = it; SettingsPreferences.setShowCorrectionMarks(context, it) })
                })
            }
            if (page == "candidates") item {
                SettingsSection(title = "候选样式", content = {
                    var wideCandidateSpacing by remember {
                        mutableStateOf(SettingsPreferences.isWideCandidateSpacing(context))
                    }
                    Row(
                        modifier = Modifier.settingsSearchAnchor("候选词间距加宽")
                            .fillMaxWidth()
                            .testTag("wide-candidate-spacing-setting")
                            .toggleable(
                                value = wideCandidateSpacing,
                                role = Role.Switch,
                                onValueChange = {
                                    wideCandidateSpacing = it
                                    SettingsPreferences.setWideCandidateSpacing(context, it)
                                },
                            )
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("候选词间距加宽", style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium)
                            Text("候选之间留宽一些，用竖线隔开",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = wideCandidateSpacing, onCheckedChange = null)
                    }
                    CandidateSpacingLegend(wideCandidateSpacing)
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    // 开了「左右滑展开候选」：候选栏只排一屏，露全最后半截那个再往左拉就展开全部，用不上这个数（11-22 他：
                    // 「一个屏幕就是一页」）。存的数不动，关掉开关后照旧按它。
                    val pageSizePref = SettingsPreferences.getPageSize(context)
                    val effectiveValue = if (pageSizePref == 0) 20f else pageSizePref.toFloat()
                    var pageSizeSlider by remember(effectiveValue) {
                        mutableStateOf(effectiveValue)
                    }

                    Column(
                        modifier = Modifier.settingsSearchAnchor("每页候选词数").padding(16.dp)
                    ) {
                        NumericSliderRow(
                            title = "每页候选词数",
                            subtitle = if (swipeExpand) "已开「左右滑展开候选」：候选栏显示多少就是一页，关掉后按这里的数"
                                else "下次打字时生效",
                            value = pageSizeSlider,
                            valueRange = 20f..50f,
                            step = 1f,
                            unit = "个",
                            defaultValue = 20f,
                            enabled = !swipeExpand,
                            onValueChange = { pageSizeSlider = it },
                            onValueChangeFinished = {
                                SettingsPreferences.setPageSize(context, pageSizeSlider.toInt())
                            },
                        )
                    }
                })
            }
            // 候选栏左右的按钮（11-02 整理：原来 11 行挤在一张「候选词」卡片里，按用途拆成四组）。
            // 11-24 他：「当时不是让你这样做的吗，为什么做出来不一样」——照 11-23 他认可的效果图做（cand-mode-picker-1123/mock.png）：
            // 卡片里一行名字＋标签＋圆点，下面是真样子的候选栏和说明；卡片下面三个开关没有图标。
            // 和效果图不同的只有他后来自己要改的：名字「默认」「经典」、去掉小标题、开关叫「左右滑展开候选」、锁住时能点过去、
            // 去掉「按压高亮」、两边都能拉（「左右拉」），以及第三张卡「收键盘」（= 1.15.103，同一个样子）。
            if (page == "candidates") item {
                CandidateBarOrderEditorSection()
            }
            if (page == "candidates") item {
                Column {
                SettingsSection(title = "候选栏按钮", content = {
                    // 锚点名「候选栏右边的键」留着不显示，给搜索和「左右滑展开候选」锁定说明里的跳转用。
                    Column(Modifier.settingsSearchAnchor("候选栏右边的键").fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 11-25 他：「顺序不对」——默认、经典在前，后加的「右侧收起」放最后。
                        for (mode in listOf(com.kingzcheung.xime.settings.CandidateRightKey.EXPAND,
                            com.kingzcheung.xime.settings.CandidateRightKey.CLOSE,
                            com.kingzcheung.xime.settings.CandidateRightKey.HIDE)) {
                            CandidateModeCard(mode, candidateRightKeyName(mode), rightKey == mode, onClick = {
                                // 「收键盘」「经典」右边不放 ▾/▴，展开只能靠滑，所以一并打开左右滑；选回「默认」时恢复成原来的样子。
                                SettingsPreferences.setCandidateRightKey(context, mode)
                                rightKey = SettingsPreferences.candidateRightKey(context)
                                swipeExpand = SettingsPreferences.isCandidateSwipeExpand(context)
                            })
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    // 11-23 他选：左右滑单独一个开关，「默认」也能滑（▾/▴ 照旧在）；默认关。「收键盘」「经典」靠它展开，锁成开着。
                    CandidateSwitchRow("左右滑展开候选", "滑到头再往外拉就展开，左右划都能收起", swipeExpand, {
                        swipeExpand = it
                        SettingsPreferences.setCandidateSwipeExpand(context, it)
                    // 锁住时说清是谁锁的，「」里点一下跳到上面那张卡并高亮（11-24 他：找不着在哪改、也跳不过去）。
                    }, lockMessage = if (rightKey != com.kingzcheung.xime.settings.CandidateRightKey.EXPAND)
                        "选了「${candidateRightKeyName(rightKey)}」时只能靠滑展开候选，所以一直开着；点「${candidateRightKeyName(rightKey)}」去改回「默认」就能关" else null)
                    // 首选上拖选改局部（11-24 他：默认打开，只给长句；11-26 门槛从超过 6 个字放到 5 个字）；按住不拖、关着时长按首选照旧出固定、删除的卡片。
                    var sentenceDragEdit by remember { mutableStateOf(SettingsPreferences.isSentenceDragEdit(context)) }
                    CandidateSwitchRow("长句拖选改局部", "首选有 5 个字以上时，按住拖过一段就只改这一段；按住不拖照旧出固定、删除",
                        sentenceDragEdit, {
                            sentenceDragEdit = it
                            SettingsPreferences.setSentenceDragEdit(context, it)
                        }, tag = "sentence-drag-edit-setting")
                    // 这两个只管左边的键；「经典」时取消在右边，不显示。两个各管各的（11-24 用户反馈：取消键关了联想就没法关）：
                    // 「显示 ‹ 取消键」只管打字时的「‹」，「关联想用 ⊗」开着时联想左边就是 ⊗，不看取消键开没开。存的键名不变。
                    if (!rightKeyCloses) {
                        var showCandidateCancel by remember {
                            mutableStateOf(SettingsPreferences.shouldShowCandidateCancelButton(context))
                        }
                        var associationCancelCross by remember {
                            mutableStateOf(SettingsPreferences.isAssociationCancelCross(context))
                        }
                        CandidateSwitchRow("显示 ‹ 取消键", "", showCandidateCancel, {
                            showCandidateCancel = it
                            SettingsPreferences.setShowCandidateCancelButton(context, it)
                        }, tag = "candidate-cancel-setting")
                        CandidateSwitchRow("关联想用 ⊗", "联想时左边放 ⊗，点它关掉联想；取消键关着也有", associationCancelCross, {
                            associationCancelCross = it
                            SettingsPreferences.setAssociationCancelCross(context, it)
                        }, tag = "association-cancel-cross-setting")
                    }
                    Spacer(Modifier.height(4.dp))
                    // 「候选栏按钮按压高亮」去掉（11-24 他：关着按下去也亮，有没有都一样）。按下时照旧有默认的高亮。
                })
                // 效果图卡片下面那一行小字。选了「收键盘」「经典」时开关上已经写着为什么锁住，不再重复。
                if (rightKey == com.kingzcheung.xime.settings.CandidateRightKey.EXPAND) {
                    GlyphText("左右滑展开候选默认关，开了也保留右边 ▾", Modifier.padding(start = 4.dp, top = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                }
            }
            if (page == "candidates") item {
                SettingsSection(title = "注释", content = {
                    var commentMode by remember { mutableStateOf(SettingsPreferences.candidateCommentMode(context)) }
                    Column(Modifier.settingsSearchAnchor("候选注释")) {
                        Text("候选注释", style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
                        Text("自动：宽时显示，窄时隐藏",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp))
                        val modeOrder = listOf(
                            com.kingzcheung.xime.settings.CandidateCommentMode.AUTO to "自动",
                            com.kingzcheung.xime.settings.CandidateCommentMode.HIDE to "隐藏",
                            com.kingzcheung.xime.settings.CandidateCommentMode.SHOW to "显示",
                        )
                        Row(Modifier.fillMaxWidth().choiceCardRowHeight(136.dp).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            modeOrder.forEach { (mode, label) ->
                                IllustratedChoiceCard(label, commentMode == mode,
                                    onClick = {
                                        commentMode = mode
                                        SettingsPreferences.setCandidateCommentMode(context, mode)
                                        com.kingzcheung.xime.gloss.CandidateGlossary.prepare(context)
                                    },
                                    modifier = Modifier.weight(1f), tag = "candidate-comments:${mode.name}") {
                                    CandidateCommentIllustration(mode)
                                }
                            }
                        }
                    }

                    // 注释隐藏时内容选项无意义：整段不显示，也不会触发释义词典下载。
                    if (commentMode != com.kingzcheung.xime.settings.CandidateCommentMode.HIDE) {
                        var commentContent by remember { mutableStateOf(SettingsPreferences.candidateCommentContent(context)) }
                        Column(Modifier.settingsSearchAnchor("候选注释内容")) {
                            Text("候选注释内容", style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
                            Text("拼音、五笔编码，或当前语言⇌英文释义",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp))
                            var glossDownloadRequest by remember { mutableStateOf(0) }
                            if (commentContent == com.kingzcheung.xime.settings.CandidateCommentContent.GLOSS) {
                                GlossDictionaryStatus(glossDownloadRequest)
                            }
                            Row(Modifier.fillMaxWidth().choiceCardRowHeight(136.dp).padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                com.kingzcheung.xime.settings.CandidateCommentContent.entries.forEach { content ->
                                    IllustratedChoiceCard(when (content) {
                                        com.kingzcheung.xime.settings.CandidateCommentContent.PINYIN -> "拼音"
                                        com.kingzcheung.xime.settings.CandidateCommentContent.WUBI -> "五笔"
                                        com.kingzcheung.xime.settings.CandidateCommentContent.GLOSS -> "当前语言⇌英文"
                                    }, commentContent == content,
                                        onClick = {
                                            // 刚选当前语言⇌英文且词典没下载：直接开始下载，不让用户去商店找。
                                            if (content == com.kingzcheung.xime.settings.CandidateCommentContent.GLOSS &&
                                                commentContent != content) glossDownloadRequest++
                                            // 「自动」在手机竖屏（候选栏不到 480dp）不显示注释，选了释义时切到显示。
                                            if (content == com.kingzcheung.xime.settings.CandidateCommentContent.GLOSS &&
                                                commentMode == com.kingzcheung.xime.settings.CandidateCommentMode.AUTO) {
                                                commentMode = com.kingzcheung.xime.settings.CandidateCommentMode.SHOW
                                                SettingsPreferences.setCandidateCommentMode(context, commentMode)
                                            }
                                            commentContent = content
                                            SettingsPreferences.setCandidateCommentContent(context, content)
                                            com.kingzcheung.xime.gloss.CandidateGlossary.prepare(context)
                                        },
                                        modifier = Modifier.weight(1f), tag = "candidate-comment-content:${content.name}", titleMaxLines = 2) {
                                        CandidateCommentContentIllustration(content)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                })
            }

            if (page == "key_tips") item { KeyTipsSettings() }
            if (page == "gestures") item {
                InputExperienceSettings(setOf(InputExperiencePart.SYMBOLS), "角标与长按")
            }
            if (page == "gestures") item { InputExperienceSettings(setOf(InputExperiencePart.DELETE), "删除键") }
            if (page == "gestures") item { InputExperienceSettings(setOf(InputExperiencePart.CURSOR), "光标与空格") }
            if (page == "gestures") item { InputExperienceSettings(setOf(InputExperiencePart.EDGE), "屏幕边缘") }
            // 大多数人不会去调的时长、距离滑条收在一起，默认收起（用户 10-31）；设置搜索点中会自动展开。
            if (page == "gestures") item {
                InputExperienceSettings(setOf(InputExperiencePart.TIMING), "时长与距离",
                    collapsedSummary = "长按时长、光标灵敏度")
            }
            // 隐藏操作的说明（用户 10-31）：这一页最下面一行，点进去是「按键技巧」；它不是设置，不占上面的位置。
            if (page == "gestures") item {
                SettingsSection(title = "说明", searchKey = "按键技巧入口", content = {
                    SettingsItem(Icons.TwoTone.Lightbulb, "按键技巧",
                        "Shift、Ctrl、空格、删除键的小技巧", showArrow = true,
                        onClick = { onOpenLayout("${SettingsRoutes.LayoutDisplay}?page=key_tips") })
                })
            }
        }
    }
}

/** 普通 Activity 中的校准入口，底边手势被系统拦走时仍可点按。 */
@Composable
private fun FixedBottomCalibrationSettings() {
    val context = LocalContext.current
    var bottomPosition by remember(context) { mutableStateOf(SettingsPreferences.keyboardBottomPosition(context)) }
    var adjustment by remember(context) { mutableIntStateOf(SettingsPreferences.getKeyboardBottomAdjustmentDp(context)) }
    var diagnostic by remember(context) { mutableStateOf(SettingsPreferences.getKeyboardBottomDiagnostic(context)) }
    DisposableEffect(context) {
        val prefs = SettingsPreferences.getPrefsPublic(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == SettingsPreferences.KEY_KEYBOARD_BOTTOM_POSITION || key == SettingsPreferences.KEY_KEYBOARD_BOTTOM_DIAGNOSTIC ||
                SettingsPreferences.isBottomCalibrationKey(key)) {
                bottomPosition = SettingsPreferences.keyboardBottomPosition(context)
                adjustment = SettingsPreferences.getKeyboardBottomAdjustmentDp(context)
                diagnostic = SettingsPreferences.getKeyboardBottomDiagnostic(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // 三档都从所选位置往下调（键盘那边到 0 为止）、往上抬，只存一套（11-19：原来跟着隐藏的贴底开关换存储，切档时数值会变）。
    val lowest = -80
    val value = adjustment.coerceAtLeast(lowest)
    val reference = "「${bottomPosition.label}」的位置"
    val position = when {
        value == 0 -> "底部留白 0 dp"
        value > 0 -> "从${reference}抬高 ${value} dp"
        else -> "从${reference}调低 ${-value} dp"
    }
    SettingsSection("固定键盘") {
        // 「底部位置」三选一（11-08）：原「手势导航时键盘贴底」开关并进来，下面的留白在所选位置上微调。
        Column(Modifier.fillMaxWidth().settingsSearchAnchor("底部位置", bleed = 16.dp, bleedVertical = 6.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("底部位置", style = MaterialTheme.typography.titleSmall)
            SettingsPreferences.KeyboardBottomPosition.entries.forEach { option ->
                Row(Modifier.fillMaxWidth().clickable { SettingsPreferences.setKeyboardBottomPosition(context, option) }
                    .testTag("bottom-position:${option.name}").padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = bottomPosition == option, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(option.label, style = MaterialTheme.typography.bodyLarge)
                        Text(option.description, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(position, style = MaterialTheme.typography.titleSmall)
            Text("底下空太多就调低，底排被挡住就抬高",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { SettingsPreferences.setKeyboardBottomAdjustmentDp(context, (value - 2).coerceAtLeast(lowest)) },
                    enabled = value > lowest) { Text("调低") }
                OutlinedButton(onClick = { SettingsPreferences.setKeyboardBottomAdjustmentDp(context, (value + 2).coerceAtMost(80)) },
                    enabled = value < 80) { Text("抬高") }
            }
            TextButton(onClick = { SettingsPreferences.resetKeyboardBottomCalibration(context) },
                modifier = Modifier.testTag("bottom-calibration-reset"),
                enabled = bottomPosition != SettingsPreferences.KeyboardBottomPosition.AUTO || adjustment != 0) { Text("恢复默认") }
        }
        // 底部诊断（11-19）：反馈「被挡住」「底下有缝」时把这一行一起发来，就知道是哪种手机、系统报了什么、按哪一步判断的。
        diagnostic?.let { line ->
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Column(Modifier.fillMaxWidth().settingsSearchAnchor("底部诊断").padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("底部诊断", style = MaterialTheme.typography.titleSmall)
                Text("底部被挡住或有缝时，复制这一行发给作者",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(line, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("bottom-diagnostic"))
                }
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                OutlinedButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(line)) }) { Text("复制") }
            }
        }
    }
}

/** 「键盘布局」之外直接从首页进入的两页：route, title, one-line description. */
internal val LayoutDisplayPages = listOf(
    Triple("keyboard_layouts", "键盘布局", "26 键、九键与 14 键、布局管理"),
    Triple("bottom_gap", "底部留白校准", "调整键盘底排的高度"),
    Triple("candidates", "候选词", "字号、注释、按钮、编码显示"),
    Triple("gestures", "键盘手势", "角标手势、删除键、空格、光标"),
    // 不在首页列出，从「按键与手势」最下面进入。
    Triple("key_tips", "按键技巧", "Shift、Ctrl、空格、删除键的小技巧"),
)

/** 手写：停顿识别、公式标记；放在「语音与手写」。 */
@Composable
internal fun HandwritingSettings() {
    InputExperienceSettings(setOf(InputExperiencePart.HANDWRITING), "手写")
}

/**
 * 「候选栏按钮」下面三个开关的一行，照效果图：没有图标，名字和说明里的 ‹ ⊗ 画成候选栏上的图标。
 * 被锁住（[lockMessage]）时开关拨不动，说明下面写原因，「」里点一下跳过去。
 */
@Composable
private fun CandidateSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String? = null,
    lockMessage: String? = null,
) {
    val locked = lockMessage != null
    Row(
        Modifier.settingsSearchAnchor(title).fillMaxWidth()
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .then(if (locked) Modifier else Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            GlyphText(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium)
            if (subtitle.isNotEmpty()) GlyphText(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
            if (lockMessage != null) SettingsLockNote(lockMessage)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = !locked, colors = settingsSwitchColors())
    }
}

/** 候选栏三种用法的卡片名（11-24 他定默认、经典；11-25 他嫌「收键盘」蠢，改「右侧收起」）。 */
internal fun candidateRightKeyName(mode: com.kingzcheung.xime.settings.CandidateRightKey): String = when (mode) {
    com.kingzcheung.xime.settings.CandidateRightKey.EXPAND -> "默认"
    com.kingzcheung.xime.settings.CandidateRightKey.HIDE -> "右侧收起"
    com.kingzcheung.xime.settings.CandidateRightKey.CLOSE -> "经典"
}

/**
 * 候选栏五大槽位可视化排序编辑器：
 * `{菜单icon} {编码icon} {候选词icon} {展开/收起icon} {关候选/关键盘icon}`
 */
@Composable
private fun CandidateBarOrderEditorSection() {
    val context = LocalContext.current
    var config by remember { mutableStateOf(com.kingzcheung.xime.settings.CandidateBarLayoutConfig.read(context)) }
    var selected by remember { mutableStateOf(com.kingzcheung.xime.settings.CandidateBarSlot.MENU) }

    fun apply(next: com.kingzcheung.xime.settings.CandidateBarLayoutConfig) {
        config = next
        com.kingzcheung.xime.settings.CandidateBarLayoutConfig.save(context, next)
    }

    SettingsSection(title = "候选栏样式顺序") {
        Column(
            modifier = Modifier
                .settingsSearchAnchor("候选栏样式顺序", bleed = 16.dp, bleedVertical = 6.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = config.customEnabled, role = Role.Switch) { on ->
                        apply(config.copy(customEnabled = on))
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("启用自定义候选栏顺序", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        "点选下方预览条中的图标后可左移、右移或切换显隐",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = config.customEnabled, onCheckedChange = null, colors = settingsSwitchColors())
            }

            // 一键预设模板（整合「完整 5 项 / 默认 / 经典 / 右侧收起」）
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                com.kingzcheung.xime.settings.CandidateBarPreset.entries.forEach { preset ->
                    val presetCfg = preset.toConfig()
                    val matched = config.customEnabled && config.order == presetCfg.order && config.hidden == presetCfg.hidden
                    androidx.compose.material3.FilterChip(
                        selected = matched,
                        onClick = {
                            apply(presetCfg)
                            preset.rightKey?.let { SettingsPreferences.setCandidateRightKey(context, it) }
                        },
                        label = { Text(preset.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("candidate-bar-preset:${preset.name}"),
                    )
                }
            }

            // 实时可视化候选栏预览条
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("candidate-bar-order-preview"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    config.order.forEach { slot ->
                        val isHidden = slot in config.hidden && slot.optional
                        val isSelected = selected == slot
                        val slotBg = when {
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            isHidden -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val slotBorder = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isHidden) 0.4f else 0.8f)
                        val slotFg = when {
                            isHidden -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        androidx.compose.material3.Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                            color = slotBg,
                            border = androidx.compose.foundation.BorderStroke(if (isSelected) 1.5.dp else 1.dp, slotBorder),
                            modifier = (if (slot == com.kingzcheung.xime.settings.CandidateBarSlot.CANDIDATES)
                                Modifier.weight(1f) else Modifier)
                                .height(36.dp)
                                .testTag("candidate-slot-chip:${slot.id}")
                                .clickable { selected = slot },
                        ) {
                            androidx.compose.foundation.layout.Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                when (slot) {
                                    com.kingzcheung.xime.settings.CandidateBarSlot.MENU -> Icon(
                                        painter = androidx.compose.ui.res.painterResource(com.kingzcheung.xime.R.drawable.cyime_toolbar_mark),
                                        contentDescription = slot.label,
                                        tint = slotFg,
                                        modifier = Modifier.height(18.dp).width(18.dp),
                                    )
                                    com.kingzcheung.xime.settings.CandidateBarSlot.COMPOSING -> Text(
                                        text = "abc",
                                        color = slotFg,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                    com.kingzcheung.xime.settings.CandidateBarSlot.CANDIDATES -> Text(
                                        text = "你好  世界",
                                        color = slotFg,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                    )
                                    com.kingzcheung.xime.settings.CandidateBarSlot.EXPAND -> Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = slot.label,
                                        tint = slotFg,
                                        modifier = Modifier.height(20.dp).width(20.dp),
                                    )
                                    com.kingzcheung.xime.settings.CandidateBarSlot.CLOSE -> Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = slot.label,
                                        tint = slotFg,
                                        modifier = Modifier.height(18.dp).width(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 当前选中槽位操作条
            val selIdx = config.order.indexOf(selected)
            val selHidden = selected in config.hidden && selected.optional
            Text(
                text = "当前选中：${selected.label}" + if (selHidden) "（已隐藏）" else "",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { apply(config.move(selected, -1)) },
                    enabled = selIdx > 0,
                    modifier = Modifier.testTag("candidate-slot-move-left"),
                ) { Text("← 左移") }
                OutlinedButton(
                    onClick = { apply(config.move(selected, 1)) },
                    enabled = selIdx in 0 until config.order.lastIndex,
                    modifier = Modifier.testTag("candidate-slot-move-right"),
                ) { Text("右移 →") }
                if (selected.optional) {
                    OutlinedButton(
                        onClick = { apply(config.toggleVisibility(selected)) },
                        modifier = Modifier.testTag("candidate-slot-toggle-visible"),
                    ) { Text(if (selHidden) "显示" else "隐藏") }
                }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { config = com.kingzcheung.xime.settings.CandidateBarLayoutConfig.reset(context) },
                    enabled = config.customEnabled || config.order != com.kingzcheung.xime.settings.CandidateBarSlot.DEFAULT_ORDER || config.hidden.isNotEmpty(),
                ) { Text("默认") }
            }
        }
    }
}
