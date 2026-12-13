package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.*
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.MainTapGestureMode
import com.kingzcheung.xime.ui.keyboard.SideSymbolTarget
import com.kingzcheung.xime.ui.keyboard.formatCornerBadgeLabel
import com.kingzcheung.xime.ui.keyboard.isFullWidthDisplayChar
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.trailingFadeOut
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「按键扩展」：
 * - 完整展示面板所有按键（含数字行、字母/合并键、Shift、退格、!@#、123、逗号、空格、句号、语言切换、回车）；
 * - 支持中文、英文、日语及各字母语言的按键扩展与「预览方式」切换（上下 / 左右 / 十字 / 米字 / 长按气泡）；
 * - 强制以 `;` 分隔各个槽位，空位保持为空（不填充 `\imeNone`）；
 * - 编辑框下方提供「操作 ▽」「特殊 ▽」快捷插入与自动换行完整方向预览。
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun QwertySymbolEditor(onBack: () -> Unit, initialTarget: String? = null) {
    QwertySymbolEditorInternal(onBack = onBack, initialTarget = initialTarget, embedded = false)
}

@Composable
internal fun QwertyMainPanelExtensionEditor() {
    QwertySymbolEditorInternal(onBack = {}, initialTarget = null, embedded = true)
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun QwertySymbolEditorInternal(
    onBack: () -> Unit,
    initialTarget: String? = null,
    embedded: Boolean = false,
) {
    val context = LocalContext.current
    val inputSettings = rememberKeyboardInputPreferences()
    val reverseSwipe = inputSettings.effectiveSymbolSwipeReversed
    val scope = rememberCoroutineScope()
    var selectedLangId by rememberSaveable { mutableStateOf(InputLanguage.CHINESE.id) }
    val selectedLanguage = InputLanguage.fromId(selectedLangId) ?: InputLanguage.CHINESE
    val isZh = selectedLanguage == InputLanguage.CHINESE
    val english = selectedLanguage == InputLanguage.ENGLISH
    val isOtherLanguage = !isZh && !english
    var merged by rememberSaveable { mutableStateOf<String?>(null) }
    val fourteen = merged == FOURTEEN
    var customLayouts by remember { mutableStateOf<List<CustomKeyboardLayout>>(emptyList()) }
    val customLayout = customLayouts.firstOrNull { it.id == merged }
    val variant = CornerVariant.BOTH
    var previewMode by rememberSaveable { mutableStateOf(inputSettings.mainTapGestureMode) }
    var moreLanguagesExpanded by rememberSaveable { mutableStateOf(false) }
    var rowInput by remember { mutableStateOf(false) }
    var choosingPreset by remember { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var values by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var horizValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var longPressValues by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var charKeyValues by remember { mutableStateOf<Map<String, List<String>>>(emptyMap()) }
    var swipes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var originalOverrides by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var originalValues by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var symbolPanelTab by rememberSaveable { mutableStateOf(initialTarget == SYMBOL_PANEL_TARGET) }
    var isDraggingSymbolTab by remember { mutableStateOf(false) }
    var sideTarget by rememberSaveable { mutableStateOf(initialTarget?.let { key ->
        SideSymbolTarget.entries.firstOrNull { it.key == key }?.let { sideSymbolPage(it).key } }) }
    var reload by remember { mutableStateOf(0) }
    var userPresets by remember { mutableStateOf<List<CustomKeySymbols.UserPreset>>(emptyList()) }
    var savingNewPreset by remember { mutableStateOf(false) }
    var editingUserPreset by remember { mutableStateOf<CustomKeySymbols.UserPreset?>(null) }
    var sideReset by remember { mutableStateOf<(() -> Unit)?>(null) }
    var embeddedPanelSelected by rememberSaveable { mutableStateOf(false) }
    var enabledLanguages by remember { mutableStateOf<Set<InputLanguage>>(emptySet()) }

    val boardTag = when {
        fourteen -> "k14"
        customLayout != null -> "custom_${customLayout.id}"
        english -> "qwerty_en"
        isZh -> "qwerty_zh"
        else -> "lang_${selectedLanguage.id}"
    }

    fun back() { if (!busy) onBack() }
    if (!embedded) BackHandler { back() } else BackHandler(enabled = embeddedPanelSelected) { embeddedPanelSelected = false; editing = null; message = "" }

    LaunchedEffect(selectedLangId, merged, variant, reload) {
        swipes = if (merged == null && (isZh || english)) LetterSwipeBindings.load(context, english) else emptyMap()
        loaded = false
        val layouts = withContext(Dispatchers.IO) {
            KeysConfigHelper.loadConfig(context)
            enabledLanguages = LanguagePreferences.enabled(context)
            runCatching { CustomKeyboardLayouts.load(context).filter(CustomLayoutSymbols::editable) }.getOrDefault(emptyList())
        }
        customLayouts = layouts
        val custom = layouts.firstOrNull { it.id == merged }
        if (merged != null && merged != FOURTEEN && custom == null) { merged = null; return@LaunchedEffect }
        values = withContext(Dispatchers.IO) {
            when {
                merged == FOURTEEN -> KeysConfigHelper.fourteenSymbolEditorValues(context)
                custom != null -> KeysConfigHelper.customLayoutSymbolEditorValues(context, custom)
                isOtherLanguage -> KeysConfigHelper.languageSymbolEditorValues(context, selectedLanguage)
                else -> KeysConfigHelper.qwertySymbolEditorValues(context, english, variant)
            }
        }
        originalOverrides = when {
            merged == FOURTEEN -> FourteenKeySymbols.load(context)
            custom != null -> CustomLayoutSymbols.load(context, custom)
            isOtherLanguage -> CustomKeySymbols.loadLangUpDown(context, selectedLanguage.id)
            else -> QwertySwipeSymbols.load(context, english, variant)
        }
        longPressValues = withContext(Dispatchers.IO) {
            when {
                merged == FOURTEEN -> CustomKeySymbols.loadFourteenExtras(context)
                custom != null -> CustomKeySymbols.loadCustomLayoutExtras(context, custom)
                isOtherLanguage -> CustomKeySymbols.loadLangExtras(context, selectedLanguage.id)
                else -> CustomKeySymbols.loadQwertyExtras(context, english)
            }
        }
        horizValues = withContext(Dispatchers.IO) {
            when {
                merged == FOURTEEN -> {
                    // 14 键预设默认方案：合并双字母键默认左拂=左字母、右拂=右字母
                    val defaults = buildMap {
                        FourteenKeySymbols.keys.filter { it.length == 2 }.forEach { pair ->
                            put("left.$pair", pair[0].toString())
                            put("right.$pair", pair[1].toString())
                        }
                    }
                    defaults + CustomKeySymbols.loadFourteenHorizontal(context)
                }
                custom != null -> CustomKeySymbols.loadCustomLayoutHorizontal(context, custom)
                isOtherLanguage -> CustomKeySymbols.loadLangHorizontal(context, selectedLanguage.id)
                else -> CustomKeySymbols.loadQwertyHorizontal(context, english)
            }
        }
        charKeyValues = withContext(Dispatchers.IO) {
            if (isOtherLanguage && merged == null) CustomKeySymbols.loadLangCharKeys(context, selectedLanguage.id)
            else CustomKeySymbols.loadCharKeys(context, english)
        }
        userPresets = withContext(Dispatchers.IO) {
            CustomKeySymbols.loadUserPresets(context, boardTag)
        }
        val activeRows = when {
            merged == FOURTEEN -> FourteenKeySymbols.rows
            custom != null -> CustomLayoutSymbols.rows(custom)
            else -> KeysConfigHelper.languageBoardRows(selectedLanguage)
        }
        val boardKeys = activeRows.flatten().map(KeySymbolConfigCodec::normalizeKey) +
            CustomKeySymbols.numberRowDefaultKeys +
            CustomKeySymbols.bottomPunctuationKeys +
            CustomKeySymbols.functionBoardKeys +
            charKeyValues.keys
        if (editing !in boardKeys) editing = null
        originalValues = values
        loaded = true
    }

    fun changeTab(
        nextLangId: String,
        nextSide: String?,
        nextMerged: String? = null,
        nextSymbolPanel: Boolean = false,
    ) {
        if (nextLangId == selectedLangId && nextSide == sideTarget && nextMerged == merged && nextSymbolPanel == symbolPanelTab) return
        selectedLangId = nextLangId
        merged = nextMerged
        sideTarget = nextSide
        symbolPanelTab = nextSymbolPanel
        message = ""
        editing = null
    }

    fun persist(
        next: Map<String, String>,
        nextSwipes: Map<String, String>,
        done: String = "",
        nextLongPress: Map<String, List<String>> = longPressValues,
        nextCharKeys: Map<String, List<String>> = charKeyValues,
        nextHoriz: Map<String, String> = horizValues,
    ) {
        busy = true
        val snapshot = originalOverrides + next.filter { (key, value) -> originalValues[key] != value }
        val board = fourteen
        val custom = customLayout
        val en = english
        val lang = selectedLanguage
        val otherLang = isOtherLanguage
        val kind = variant
        val longChanged = nextLongPress != longPressValues
        val charChanged = nextCharKeys != charKeyValues
        val horizChanged = nextHoriz != horizValues
        values = next; swipes = nextSwipes
        longPressValues = nextLongPress; charKeyValues = nextCharKeys; horizValues = nextHoriz
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (board) {
                        if (longChanged) CustomKeySymbols.saveFourteenExtras(context, nextLongPress, reload = false)
                        if (horizChanged) CustomKeySymbols.saveFourteenHorizontal(context, nextHoriz, reload = false)
                        if (charChanged) CustomKeySymbols.saveCharKeys(context, false, nextCharKeys, reload = false)
                        FourteenKeySymbols.save(context, snapshot)
                    } else if (custom != null) {
                        if (longChanged) CustomKeySymbols.saveCustomLayoutExtras(context, custom, nextLongPress, reload = false)
                        if (horizChanged) CustomKeySymbols.saveCustomLayoutHorizontal(context, custom, nextHoriz, reload = false)
                        if (charChanged) CustomKeySymbols.saveCharKeys(context, false, nextCharKeys, reload = false)
                        CustomLayoutSymbols.save(context, custom, snapshot)
                    } else if (otherLang) {
                        if (longChanged) CustomKeySymbols.saveLangExtras(context, lang.id, nextLongPress, reload = false)
                        if (horizChanged) CustomKeySymbols.saveLangHorizontal(context, lang.id, nextHoriz, reload = false)
                        if (charChanged) CustomKeySymbols.saveLangCharKeys(context, lang.id, nextCharKeys, reload = false)
                        CustomKeySymbols.saveLangUpDown(context, lang.id, snapshot, reload = true)
                    } else {
                        if (longChanged) CustomKeySymbols.saveQwertyExtras(context, en, nextLongPress, reload = false)
                        if (horizChanged) CustomKeySymbols.saveQwertyHorizontal(context, en, nextHoriz, reload = false)
                        if (charChanged) CustomKeySymbols.saveCharKeys(context, en, nextCharKeys, reload = false)
                        QwertySwipeSymbols.save(context, en, snapshot, nextSwipes, kind, emptyMap())
                    }
                }
            }
                .onSuccess { originalOverrides = snapshot; originalValues = next; message = done }
                .onFailure { message = "保存失败：${it.message}" }
            busy = false
        }
    }

    fun resetLetters() {
        busy = true
        val board = fourteen
        val custom = customLayout
        val en = english
        val lang = selectedLanguage
        val otherLang = isOtherLanguage
        val kind = variant
        val preset = if (en || custom != null || otherLang) emptyMap() else buildMap {
            (if (board) FourteenKeySymbols.up else QwertySwipeSymbols.up(false, kind)).forEach { (k, v) -> put("up.$k", v) }
            (if (board) FourteenKeySymbols.down else QwertySwipeSymbols.down(false, kind)).forEach { (k, v) -> put("down.$k", v) }
        }
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (board) {
                        CustomKeySymbols.saveFourteenExtras(context, emptyMap(), reload = false)
                        CustomKeySymbols.saveFourteenHorizontal(context, emptyMap(), reload = false)
                        FourteenKeySymbols.save(context, preset)
                    } else if (custom != null) {
                        CustomKeySymbols.saveCustomLayoutExtras(context, custom, emptyMap(), reload = false)
                        CustomKeySymbols.saveCustomLayoutHorizontal(context, custom, emptyMap(), reload = false)
                        CustomLayoutSymbols.save(context, custom, preset)
                    } else if (otherLang) {
                        CustomKeySymbols.saveLangExtras(context, lang.id, emptyMap(), reload = false)
                        CustomKeySymbols.saveLangHorizontal(context, lang.id, emptyMap(), reload = false)
                        CustomKeySymbols.saveLangCharKeys(context, lang.id, emptyMap(), reload = false)
                        CustomKeySymbols.saveLangUpDown(context, lang.id, emptyMap(), reload = true)
                    } else {
                        CustomKeySymbols.saveQwertyExtras(context, en, emptyMap(), reload = false)
                        CustomKeySymbols.saveQwertyHorizontal(context, en, emptyMap(), reload = false)
                        CustomKeySymbols.saveCharKeys(context, en, emptyMap(), reload = false)
                        QwertySwipeSymbols.save(context, en, preset, emptyMap(), kind, emptyMap())
                    }
                }
            }
                .onSuccess { message = "已恢复 NyaIME 默认"; reload++ }
                .onFailure { message = "保存失败：${it.message}" }
            busy = false
        }
    }

    val sideTargets = SideSymbolTarget.entries.filter {
        sideSymbolPage(it) == it && it != SideSymbolTarget.NUMBER_ROW
    }
    val side = SideSymbolTarget.entries.firstOrNull { it.key == sideTarget }?.let(::sideSymbolPage)
        ?.takeUnless { it == SideSymbolTarget.NUMBER_ROW }
    val tabName = side?.let(::sideSymbolPageLabel) ?: customLayout?.name ?: when {
        fourteen -> "中文14键"
        english -> "英文26键"
        isZh -> "中文26键"
        else -> "${selectedLanguage.displayName}26键"
    }

    val boardRows = if (fourteen) FourteenKeySymbols.rows
        else customLayout?.let(CustomLayoutSymbols::rows)
        ?: KeysConfigHelper.languageBoardRows(selectedLanguage)

    fun exportCurrentBoardCode(): String = when {
        merged != null -> CustomKeySymbols.exportBoardCode(tabName, boardRows, values, longPressValues, horizValues, fourWay = true)
        isOtherLanguage -> CustomKeySymbols.exportLanguageBoardCode(tabName, boardRows, values, longPressValues, charKeyValues, horizValues, fourWay = true)
        else -> CustomKeySymbols.exportQwertyCode(tabName, values, longPressValues, charKeyValues, horizValues, fourWay = true)
    }

    fun applyParsedEntries(parsedEntries: Map<String, List<String>>, doneMessage: String) {
        if (merged == null && !isOtherLanguage) {
            val applied = CustomKeySymbols.applySchemeEntries(parsedEntries, values, fourWay = true)
            persist(applied.qwertyValues, swipes, doneMessage, applied.letterExtras, applied.charKeys, applied.horizValues)
        } else if (merged == null && isOtherLanguage) {
            val applied = CustomKeySymbols.applySchemeEntries(
                parsedEntries,
                values,
                fourWay = true,
                validLetterKeys = boardRows.flatten(),
            )
            persist(applied.qwertyValues, swipes, doneMessage, applied.letterExtras, applied.charKeys, applied.horizValues)
        } else {
            val validKeys = boardRows.flatten()
            val (nextVals, nextExtras, nextHoriz) = CustomKeySymbols.applyBoardSchemeEntries(parsedEntries, validKeys, values, fourWay = true)
            val validSet = validKeys.map(KeySymbolConfigCodec::normalizeKey).toSet()
            val extraChars = charKeyValues.toMutableMap()
            parsedEntries.forEach { (k, items) ->
                val norm = KeySymbolConfigCodec.normalizeKey(k)
                if (norm !in validSet && items.any { it.isNotEmpty() }) extraChars[norm] = items
            }
            persist(nextVals, swipes, doneMessage, nextExtras, extraChars, nextHoriz)
        }
    }

    val content: @Composable (Modifier) -> Unit = { containerMod ->
        Column(containerMod, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val tabLanguages = remember(enabledLanguages) {
                buildList {
                    add(InputLanguage.CHINESE)
                    add(InputLanguage.ENGLISH)
                    add(InputLanguage.JAPANESE)
                    enabledLanguages.filter { it !in setOf(InputLanguage.CHINESE, InputLanguage.ENGLISH, InputLanguage.JAPANESE) }
                        .forEach { add(it) }
                }
            }
            val sideIndex = if (symbolPanelTab) -1 else sideTargets.indexOf(side)
            val customIndex = if (symbolPanelTab) -1 else customLayouts.indexOfFirst { it.id == merged }
            val extraLangCount = (tabLanguages.size - 2).coerceAtLeast(0)
            val baseTabsCount = 3 + extraLangCount
            val symbolPanelIndex = baseTabsCount + customLayouts.size + sideTargets.size
            if (embedded) {
                if (embeddedPanelSelected) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) {
                                embeddedPanelSelected = false
                                editing = null
                                message = ""
                            }
                            .testTag("main-panel-ext-back"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "返回面板列表", modifier = Modifier.size(18.dp))
                            Text(
                                text = "${selectedLanguage.displayName} / $tabName",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text("切换面板", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else {
                val selectedTabIdx = when {
                    symbolPanelTab -> symbolPanelIndex
                    sideIndex >= 0 -> baseTabsCount + customLayouts.size + sideIndex
                    customIndex >= 0 -> baseTabsCount + customIndex
                    fourteen -> 2
                    isZh -> 0
                    english -> 1
                    else -> {
                        val pos = tabLanguages.indexOf(selectedLanguage)
                        if (pos >= 2) pos + 1 else 0
                    }
                }
                PrimaryScrollableTabRow(
                    selectedTabIndex = selectedTabIdx.coerceAtMost(symbolPanelIndex),
                    edgePadding = 0.dp,
                ) {
                    Tab(selected = !symbolPanelTab && sideTarget == null && isZh && merged == null, onClick = { changeTab(InputLanguage.CHINESE.id, null) }, enabled = !busy,
                        text = { Text("中文26键") })
                    Tab(selected = !symbolPanelTab && sideTarget == null && english && merged == null, onClick = { changeTab(InputLanguage.ENGLISH.id, null) }, enabled = !busy,
                        text = { Text("英文26键") })
                    Tab(selected = !symbolPanelTab && sideTarget == null && fourteen, onClick = { changeTab(InputLanguage.CHINESE.id, null, FOURTEEN) }, enabled = !busy,
                        text = { Text("中文14键") }, modifier = Modifier.testTag("symbol-target:k14"))
                    tabLanguages.drop(2).forEach { lang ->
                        Tab(
                            selected = !symbolPanelTab && sideTarget == null && selectedLanguage == lang && merged == null,
                            onClick = { changeTab(lang.id, null) },
                            enabled = !busy,
                            text = { Text("${lang.displayName}26键") },
                            modifier = Modifier.testTag("symbol-target:lang_${lang.id}"),
                        )
                    }
                    customLayouts.forEach { layout ->
                        Tab(selected = !symbolPanelTab && sideTarget == null && merged == layout.id, onClick = { changeTab(InputLanguage.CHINESE.id, null, layout.id) }, enabled = !busy,
                            text = { Text(layout.name) }, modifier = Modifier.testTag("symbol-target:${layout.id}"))
                    }
                    sideTargets.forEach { target ->
                        Tab(selected = !symbolPanelTab && side == target, onClick = { changeTab(selectedLangId, target.key, merged) }, enabled = !busy,
                            text = { Text(sideSymbolPageLabel(target)) }, modifier = Modifier.testTag("symbol-target:${target.key}"))
                    }
                    Tab(selected = symbolPanelTab, onClick = { changeTab(selectedLangId, null, merged, nextSymbolPanel = true) }, enabled = !busy,
                        text = { Text("符号面板") }, modifier = Modifier.testTag("symbol-target:symbol_panel"))
                }
            }

            if (embedded && !embeddedPanelSelected) {
                @Composable
                fun panelEntryRow(title: String, subtitle: String, tag: String, onSelect: () -> Unit) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy, onClick = onSelect)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag(tag),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, style = MaterialTheme.typography.bodyLarge)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                SettingsSection(title = "中文") {
                    panelEntryRow("26 键", "标准全键盘（字母、数字行、功能键）", "ext-panel:zh:26") {
                        changeTab(InputLanguage.CHINESE.id, null, null, false)
                        embeddedPanelSelected = true
                    }
                    HorizontalDivider()
                    panelEntryRow("14 键", "双字母大键扩展符号与左右滑", "ext-panel:zh:14") {
                        changeTab(InputLanguage.CHINESE.id, null, FOURTEEN, false)
                        embeddedPanelSelected = true
                    }
                    customLayouts.filter { it.targetLanguages.isEmpty() || "zh" in it.targetLanguages }.forEach { layout ->
                        HorizontalDivider()
                        panelEntryRow(layout.name, if (layout.fullPanel) "自建全键盘面板" else "自建面板", "ext-panel:zh:${layout.id}") {
                            changeTab(InputLanguage.CHINESE.id, null, layout.id, false)
                            embeddedPanelSelected = true
                        }
                    }
                }
                SettingsSection(title = "英文") {
                    panelEntryRow("26 键", "英文主键盘（字母、数字行、标点）", "ext-panel:en:26") {
                        changeTab(InputLanguage.ENGLISH.id, null, null, false)
                        embeddedPanelSelected = true
                    }
                    customLayouts.filter { it.targetLanguages.isEmpty() || "en" in it.targetLanguages }.forEach { layout ->
                        HorizontalDivider()
                        panelEntryRow(layout.name, if (layout.fullPanel) "自建全键盘面板" else "自建面板", "ext-panel:en:${layout.id}") {
                            changeTab(InputLanguage.ENGLISH.id, null, layout.id, false)
                            embeddedPanelSelected = true
                        }
                    }
                }
                SettingsSection(title = "日语") {
                    panelEntryRow("26 键罗马字", "日语罗马字主键盘（支持数字行、角标与长按扩展）", "ext-panel:ja:26") {
                        changeTab(InputLanguage.JAPANESE.id, null, null, false)
                        embeddedPanelSelected = true
                    }
                    customLayouts.filter { "ja" in it.targetLanguages }.forEach { layout ->
                        HorizontalDivider()
                        panelEntryRow(layout.name, if (layout.fullPanel) "自建全键盘面板" else "自建面板", "ext-panel:ja:${layout.id}") {
                            changeTab(InputLanguage.JAPANESE.id, null, layout.id, false)
                            embeddedPanelSelected = true
                        }
                    }
                }
                val otherSupportedLangs = remember(enabledLanguages) {
                    val list = InputLanguage.supported.filter {
                        it !in setOf(InputLanguage.CHINESE, InputLanguage.ENGLISH, InputLanguage.JAPANESE)
                    }
                    list.sortedByDescending { it in enabledLanguages }
                }
                if (otherSupportedLangs.isNotEmpty()) {
                    val activeOthers = otherSupportedLangs.filter { it in enabledLanguages }
                    val inactiveOthers = otherSupportedLangs.filter { it !in enabledLanguages }
                    SettingsSection(title = "其他语言") {
                        activeOthers.forEachIndexed { idx, lang ->
                            if (idx > 0) HorizontalDivider()
                            panelEntryRow("${lang.displayName} 26 键", "已启用 · 支持专属按键扩展与各向拂动", "ext-panel:${lang.id}:26") {
                                changeTab(lang.id, null, null, false)
                                embeddedPanelSelected = true
                            }
                        }
                        if (inactiveOthers.isNotEmpty()) {
                            if (activeOthers.isNotEmpty()) HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { moreLanguagesExpanded = !moreLanguagesExpanded }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("ext-panel:more-langs"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (moreLanguagesExpanded) "收起未启用语言 (${inactiveOthers.size})"
                                    else "展开更多语言 (${inactiveOthers.size} 种：韩语、俄语、法语等)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (moreLanguagesExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (moreLanguagesExpanded) {
                                inactiveOthers.forEach { lang ->
                                    HorizontalDivider()
                                    panelEntryRow("${lang.displayName} 26 键", "可提前配置该语言的专属扩展", "ext-panel:${lang.id}:26") {
                                        changeTab(lang.id, null, null, false)
                                        embeddedPanelSelected = true
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (symbolPanelTab) {
                SymbolPanelTabEditor(
                    showPanelToggles = false,
                    onDraggingChange = { isDraggingSymbolTab = it },
                )
            } else if (side != null) {
                SideSymbolEditor(side, onResetReady = { sideReset = it })
            } else {
                // 预览方式选择（上下 / 左右 / 十字 / 米字 / 长按气泡）
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("预览方式", style = MaterialTheme.typography.titleSmall)
                    val previewOptions = remember {
                        listOf(
                            MainTapGestureMode.UP_DOWN to "上下",
                            MainTapGestureMode.LEFT_RIGHT to "左右",
                            MainTapGestureMode.CROSS to "十字",
                            MainTapGestureMode.OCTA to "米字",
                            MainTapGestureMode.LONG_PRESS to "长按气泡",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        previewOptions.forEach { (mode, label) ->
                            FilterChip(
                                selected = previewMode == mode,
                                onClick = { previewMode = mode },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("symbol-preview-mode:${mode.name}"),
                            )
                        }
                    }
                }

                fun width(key: String): Double = com.kingzcheung.xime.ui.keyboard.letterKeySpan(
                    key, customLayout != null, inputSettings.evenMergedKeys,
                ).toDouble()
                val rowSlots = boardRows.maxOf { row -> row.sumOf(::width) }

                val previewPalette = rememberPreviewPalette()
                val editorKeyShape = RoundedCornerShape((previewPalette.cornerDp * 0.7f).coerceAtLeast(4f).dp)
                val borderStroke = if (previewPalette.borderAlpha > 0.01f) {
                    BorderStroke(0.7.dp, previewPalette.text.copy(alpha = previewPalette.borderAlpha * 0.6f))
                } else null
                val editorSubColor = previewPalette.text.copy(alpha = (0.62f * inputSettings.cornerHintOpacity).coerceIn(0.28f, 1f))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = previewPalette.bg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // 完整数字行（1~0，默认始终完整显示）
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        CustomKeySymbols.numberRowDefaultKeys.forEach { key ->
                            val configured = charKeyValues[key].orEmpty()
                            val isSelected = editing == key
                            Surface(
                                Modifier.weight(1f).height(44.dp).testTag("symbol-editor-key:$key")
                                    .clickable(enabled = loaded && !busy) { editing = key; message = "" },
                                shape = editorKeyShape,
                                color = if (isSelected) previewPalette.accent.copy(alpha = 0.24f) else previewPalette.key,
                                border = if (isSelected) BorderStroke(1.2.dp, previewPalette.accent) else borderStroke,
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    val firstHint = configured.firstOrNull { it.isNotEmpty() }
                                        ?.let { formatCornerBadgeLabel(KeySymbolConfigCodec.displayLabel(it), limitWidth = true, maxHalfWidthUnits = 2) }
                                        .orEmpty()
                                    val secondHint = configured.drop(1).firstOrNull { it.isNotEmpty() }
                                        ?.let { formatCornerBadgeLabel(KeySymbolConfigCodec.displayLabel(it), limitWidth = true, maxHalfWidthUnits = 2) }
                                        .orEmpty()
                                    Column(Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 1.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceEvenly) {
                                        if (firstHint.isNotEmpty()) {
                                            Text(firstHint, fontSize = 8.sp, lineHeight = 9.sp, maxLines = 1,
                                                softWrap = false, overflow = TextOverflow.Clip, color = editorSubColor)
                                        }
                                        Text(key, style = MaterialTheme.typography.labelLarge, maxLines = 1, color = previewPalette.text)
                                        if (previewMode != MainTapGestureMode.UP_DOWN && secondHint.isNotEmpty() && configured.getOrNull(1)?.isNotEmpty() == true) {
                                            Text(secondHint, fontSize = 8.sp, lineHeight = 9.sp, maxLines = 1,
                                                softWrap = false, overflow = TextOverflow.Clip, color = previewPalette.accent)
                                        }
                                    }
                                    if (configured.count { it.isNotEmpty() } > 1) {
                                        Box(Modifier.align(Alignment.BottomEnd).padding(3.dp).size(3.5.dp)
                                            .background(previewPalette.accent, CircleShape))
                                    }
                                }
                            }
                        }
                    }

                    // 字母 / 合并键三排（第 3 排含 Shift 与 退格）
                    boardRows.forEachIndexed { rowIdx, row ->
                        val isLastLetterRow = rowIdx == boardRows.lastIndex
                        val units = row.sumOf(::width)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (isLastLetterRow) {
                                FunctionPreviewKey(
                                    keyId = "shift",
                                    label = "⇧",
                                    configured = charKeyValues["shift"].orEmpty(),
                                    selected = editing == "shift",
                                    enabled = loaded && !busy,
                                    palette = previewPalette,
                                    keyShape = editorKeyShape,
                                    borderStroke = borderStroke,
                                    onClick = { editing = "shift"; message = "" },
                                    modifier = Modifier.weight(1.35f).height(64.dp),
                                )
                            } else if (units < rowSlots - 1e-3) {
                                Spacer(Modifier.weight(((rowSlots - units) / 2).toFloat()))
                            }

                            row.forEach { rawKey ->
                                val key = KeySymbolConfigCodec.normalizeKey(rawKey)
                                val (boundUp, boundDown) = if (merged == null && (isZh || english))
                                    LetterSwipeBindings.cornerLabels(swipes, key, reverseSwipe)
                                else null to null
                                val upText = boundUp ?: values["up.$key"]?.takeIf { it.isNotEmpty() }?.let(KeySymbolConfigCodec::displayLabel).orEmpty()
                                val downText = boundDown ?: values["down.$key"]?.takeIf { it.isNotEmpty() }?.let(KeySymbolConfigCodec::displayLabel).orEmpty()
                                val leftText = horizValues["left.$key"]?.takeIf { it.isNotEmpty() }?.let(KeySymbolConfigCodec::displayLabel).orEmpty()
                                val rightText = horizValues["right.$key"]?.takeIf { it.isNotEmpty() }?.let(KeySymbolConfigCodec::displayLabel).orEmpty()
                                val extras = longPressValues[key].orEmpty()
                                val hasExtra = extras.any { it.isNotEmpty() } || leftText.isNotEmpty() || rightText.isNotEmpty()
                                val isSelected = editing == key
                                Surface(
                                    modifier = Modifier.weight(width(key).toFloat()).height(64.dp).testTag("symbol-editor-key:$key")
                                        .clickable(enabled = loaded && !busy) { editing = key; message = "" },
                                    shape = editorKeyShape,
                                    color = if (isSelected) previewPalette.accent.copy(alpha = 0.24f) else previewPalette.key,
                                    border = if (isSelected) BorderStroke(1.2.dp, previewPalette.accent) else borderStroke,
                                ) {
                                    EditorKeyPreviewCell(
                                        keyLabel = rawKey.uppercase(),
                                        previewMode = previewMode,
                                        upText = upText,
                                        upBound = boundUp != null,
                                        downText = downText,
                                        downBound = boundDown != null,
                                        leftText = leftText,
                                        rightText = rightText,
                                        extras = extras,
                                        hasExtra = hasExtra,
                                        mainColor = previewPalette.text,
                                        subColor = editorSubColor,
                                        boundColor = previewPalette.accent,
                                        boxFullWidth = inputSettings.fullWidthCharBox,
                                        boxOpacity = inputSettings.fullWidthCharBoxOpacity,
                                    )
                                }
                            }

                            if (isLastLetterRow) {
                                FunctionPreviewKey(
                                    keyId = "delete",
                                    label = "⌫",
                                    configured = charKeyValues["delete"].orEmpty(),
                                    selected = editing == "delete",
                                    enabled = loaded && !busy,
                                    palette = previewPalette,
                                    keyShape = editorKeyShape,
                                    borderStroke = borderStroke,
                                    onClick = { editing = "delete"; message = "" },
                                    modifier = Modifier.weight(1.35f).height(64.dp),
                                )
                            } else if (units < rowSlots - 1e-3) {
                                Spacer(Modifier.weight(((rowSlots - units) / 2).toFloat()))
                            }
                        }
                    }

                    // 底行：仅逗号与句号可配置，其余功能键置灰不可配置
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        FunctionPreviewKey(
                            keyId = "symbol",
                            label = "!@#",
                            configured = emptyList(),
                            selected = false,
                            enabled = false,
                            configurable = false,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = {},
                            modifier = Modifier.weight(1.2f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = "number",
                            label = "123",
                            configured = emptyList(),
                            selected = false,
                            enabled = false,
                            configurable = false,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = {},
                            modifier = Modifier.weight(1.1f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = ",",
                            label = if (isZh) "，" else if (selectedLanguage == InputLanguage.JAPANESE) "、" else ",",
                            configured = charKeyValues[","].orEmpty(),
                            selected = editing == ",",
                            enabled = loaded && !busy,
                            configurable = true,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = { editing = ","; message = "" },
                            modifier = Modifier.weight(0.9f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = "space",
                            label = "空格",
                            configured = emptyList(),
                            selected = false,
                            enabled = false,
                            configurable = false,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = {},
                            modifier = Modifier.weight(3.1f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = ".",
                            label = if (isZh || selectedLanguage == InputLanguage.JAPANESE) "。" else ".",
                            configured = charKeyValues["."].orEmpty(),
                            selected = editing == ".",
                            enabled = loaded && !busy,
                            configurable = true,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = { editing = "."; message = "" },
                            modifier = Modifier.weight(0.9f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = "earth",
                            label = "🌐",
                            configured = emptyList(),
                            selected = false,
                            enabled = false,
                            configurable = false,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = {},
                            modifier = Modifier.weight(1.0f).height(46.dp),
                        )
                        FunctionPreviewKey(
                            keyId = "enter",
                            label = "↵",
                            configured = emptyList(),
                            selected = false,
                            enabled = false,
                            configurable = false,
                            palette = previewPalette,
                            keyShape = editorKeyShape,
                            borderStroke = borderStroke,
                            onClick = {},
                            modifier = Modifier.weight(1.5f).height(46.dp),
                        )
                    }
                }
                }

                // 「编辑」与「预设方案」
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    OutlinedButton(
                        onClick = { rowInput = true; message = "" },
                        enabled = loaded && !busy,
                        modifier = Modifier.testTag("symbol-row-input"),
                    ) { Text("编辑") }
                    OutlinedButton(
                        onClick = { choosingPreset = true; message = "" },
                        enabled = loaded && !busy,
                        modifier = Modifier.testTag("symbol-presets"),
                    ) { Text(if (embedded) "预设" else "预设方案") }
                }
            }

            if (message.isNotEmpty()) {
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (embedded) {
        content(Modifier.fillMaxWidth())
    } else {
        KeyboardSettingsScaffold("按键扩展", ::back, preview = true) { modifier ->
            content(modifier.settingsVerticalScroll(enabled = !isDraggingSymbolTab).padding(16.dp))
        }
    }

    // 单个按键编辑弹窗（强制 ; 分隔 + 空位留空 + 自动换行方向预览 + 操作/特殊下拉）
    editing?.takeIf { side == null && loaded }?.let { key ->
        val letterSet = boardRows.flatten().map(KeySymbolConfigCodec::normalizeKey).toSet()
        val isLetterBoardKey = key in letterSet
        val initialItems = if (isLetterBoardKey) {
            KeySymbolConfigCodec.fromSlots4(
                left = horizValues["left.$key"].orEmpty(),
                up = values["up.$key"].orEmpty(),
                right = horizValues["right.$key"].orEmpty(),
                down = values["down.$key"].orEmpty(),
                extras = longPressValues[key].orEmpty(),
            )
        } else {
            charKeyValues[key].orEmpty()
        }
        KeySymbolDialog(
            key = key,
            keyTitle = keyDisplayTitle(key, selectedLanguage),
            initialItems = initialItems,
            previewMode = previewMode,
            isFourWaySlotKey = isLetterBoardKey,
            onDismiss = { editing = null },
            onDone = { parsedItems ->
                editing = null
                if (isLetterBoardKey) {
                    val left = parsedItems.getOrNull(0).orEmpty()
                    val up = parsedItems.getOrNull(1).orEmpty()
                    val right = parsedItems.getOrNull(2).orEmpty()
                    val down = parsedItems.getOrNull(3).orEmpty()
                    val extras = parsedItems.drop(4).dropLastWhile { it.isEmpty() }
                    val nextValues = values + ("up.$key" to up) + ("down.$key" to down)
                    val nextHoriz = horizValues.toMutableMap().apply {
                        if (left.isEmpty()) remove("left.$key") else put("left.$key", left)
                        if (right.isEmpty()) remove("right.$key") else put("right.$key", right)
                    }
                    val nextLong = if (extras.none { it.isNotEmpty() }) longPressValues - key else longPressValues + (key to extras)
                    persist(nextValues, swipes, "", nextLong, charKeyValues, nextHoriz)
                } else {
                    val cleaned = parsedItems.dropLastWhile { it.isEmpty() }
                    val nextChars = if (cleaned.none { it.isNotEmpty() }) charKeyValues - key else charKeyValues + (key to cleaned)
                    if (nextChars != charKeyValues) {
                        persist(values, swipes, "", longPressValues, nextChars, horizValues)
                    }
                }
            },
        )
    }

    if (rowInput) {
        val initialSchemeCode = exportCurrentBoardCode()
        KeySymbolCodeDialog(
            title = tabName,
            initialCode = initialSchemeCode,
            onDismiss = { rowInput = false },
            onApply = { parsedEntries ->
                rowInput = false
                applyParsedEntries(parsedEntries, "已应用配置")
            },
        )
    }

    if (choosingPreset) {
        KeySymbolPresetDialog(
            showQwertyBuiltIns = merged == null && (isZh || english),
            userPresets = userPresets,
            onDismiss = { choosingPreset = false },
            onSelectDefault = {
                choosingPreset = false
                resetLetters()
            },
            onSaveCurrentAsNew = {
                choosingPreset = false
                savingNewPreset = true
            },
            onSelectBuiltIn = { preset ->
                choosingPreset = false
                if (preset.code == null) {
                    resetLetters()
                } else {
                    val parsed = KeySymbolConfigCodec.parseSchemeCode(preset.code)
                    val emptyBase = QwertySwipeSymbols.slotIds.associateWith { "" }
                    val applied = CustomKeySymbols.applySchemeEntries(parsed.entries, emptyBase, fourWay = preset.fourWay)
                    persist(applied.qwertyValues, swipes, "已应用「${preset.name}」", applied.letterExtras, applied.charKeys, applied.horizValues)
                }
            },
            onSelectUserPreset = { preset ->
                choosingPreset = false
                val parsed = KeySymbolConfigCodec.parseSchemeCode(preset.code)
                applyParsedEntries(parsed.entries, "已应用「${preset.name}」")
            },
            onEditUserPreset = { preset ->
                choosingPreset = false
                editingUserPreset = preset
            },
            onDeleteUserPreset = { preset ->
                CustomKeySymbols.deleteUserPreset(context, preset.id)
                userPresets = CustomKeySymbols.loadUserPresets(context, boardTag)
                message = "已删除方案「${preset.name}」"
            },
        )
    }

    if (savingNewPreset) {
        var presetName by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { savingNewPreset = false },
            title = { Text("保存当前为新方案") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("方案名称") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily),
                    modifier = Modifier.fillMaxWidth().testTag("symbol-new-preset-name"),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = presetName.trim().isNotEmpty(),
                    onClick = {
                        val clean = presetName.trim()
                        val created = CustomKeySymbols.UserPreset(
                            id = "user_${System.currentTimeMillis()}",
                            name = clean,
                            boardTag = boardTag,
                            code = exportCurrentBoardCode(),
                        )
                        CustomKeySymbols.saveUserPreset(context, created)
                        userPresets = CustomKeySymbols.loadUserPresets(context, boardTag)
                        savingNewPreset = false
                        message = "已保存方案「$clean」"
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { savingNewPreset = false }) { Text("取消") }
            },
        )
    }

    editingUserPreset?.let { preset ->
        var editName by remember(preset.id) { mutableStateOf(preset.name) }
        var editCode by remember(preset.id) { mutableStateOf(preset.code) }
        val parsed = remember(editCode) { KeySymbolConfigCodec.parseSchemeCode(editCode) }
        AlertDialog(
            onDismissRequest = { editingUserPreset = null },
            title = { Text("编辑方案") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("方案名称") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NumberedSearchableEditor(
                        text = editCode,
                        onTextChange = { editCode = it },
                        editable = true,
                        isYaml = false,
                        placeholderQuery = "搜索按键…",
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                    )
                    if (parsed.errors.isNotEmpty()) {
                        Text(parsed.errors.first(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editName.trim().isNotEmpty() && parsed.errors.isEmpty(),
                    onClick = {
                        val updated = preset.copy(name = editName.trim(), code = editCode)
                        CustomKeySymbols.saveUserPreset(context, updated)
                        userPresets = CustomKeySymbols.loadUserPresets(context, boardTag)
                        editingUserPreset = null
                        message = "已更新方案「${updated.name}」"
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editingUserPreset = null }) { Text("取消") }
            },
        )
    }
}

private val FOURTEEN = InputLayout.MERGED14.id
private const val SYMBOL_PANEL_TARGET = "symbol_panel"

private fun keyDisplayTitle(key: String, language: InputLanguage): String = when (key) {
    "shift" -> "Shift 键 (⇧)"
    "delete" -> "退格/删除键 (⌫)"
    "symbol" -> "符号键 (!@#)"
    "number" -> "数字键 (123)"
    "space" -> "空格键"
    "earth" -> "语言切换键 (🌐)"
    "enter" -> "回车键 (↵)"
    "," -> when (language) {
        InputLanguage.CHINESE -> "逗号键 (，)"
        InputLanguage.JAPANESE -> "顿号键 (、)"
        else -> "逗号键 (,)"
    }
    "." -> when (language) {
        InputLanguage.CHINESE, InputLanguage.JAPANESE -> "句号键 (。)"
        else -> "句号键 (.)"
    }
    else -> key.uppercase()
}

@Composable
private fun EditorCornerBadgeText(
    raw: String,
    color: Color,
    fontSizeSp: Float = 8f,
    maxHalfWidthUnits: Int = 2,
    boxFullWidth: Boolean = false,
    boxOpacity: Float = 1f,
) {
    val shown = formatCornerBadgeLabel(raw, limitWidth = true, maxHalfWidthUnits = maxHalfWidthUnits)
    if (shown.isEmpty()) return
    val wrapBox = boxFullWidth && isFullWidthDisplayChar(shown)
    val boxSideDp = (fontSizeSp * 1.32f).coerceIn(9f, 14.5f).dp
    if (wrapBox) {
        Box(
            modifier = Modifier
                .size(boxSideDp)
                .border(0.6.dp, color.copy(alpha = boxOpacity.coerceIn(0f, 1f)), RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = shown,
                fontSize = fontSizeSp.sp,
                lineHeight = fontSizeSp.sp,
                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                color = color,
            )
        }
    } else {
        Text(
            text = shown,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 1f).sp,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            color = color,
        )
    }
}

@Composable
private fun EditorKeyPreviewCell(
    keyLabel: String,
    previewMode: MainTapGestureMode,
    upText: String,
    upBound: Boolean,
    downText: String,
    downBound: Boolean,
    leftText: String,
    rightText: String,
    extras: List<String>,
    hasExtra: Boolean,
    mainColor: Color,
    subColor: Color,
    boundColor: Color,
    boxFullWidth: Boolean,
    boxOpacity: Float,
) {
    Box(Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 2.dp)) {
        when (previewMode) {
            MainTapGestureMode.NONE -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(keyLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = mainColor)
                }
            }
            MainTapGestureMode.UP_DOWN -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    EditorCornerBadgeText(
                        raw = upText,
                        color = if (upBound) boundColor else subColor,
                        fontSizeSp = 8.5f,
                        maxHalfWidthUnits = 4,
                        boxFullWidth = boxFullWidth,
                        boxOpacity = boxOpacity,
                    )
                    Text(keyLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = mainColor)
                    EditorCornerBadgeText(
                        raw = downText,
                        color = if (downBound) boundColor else subColor,
                        fontSizeSp = 8.5f,
                        maxHalfWidthUnits = 4,
                        boxFullWidth = boxFullWidth,
                        boxOpacity = boxOpacity,
                    )
                }
            }
            MainTapGestureMode.LEFT_RIGHT -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(keyLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = mainColor)
                    if (leftText.isNotEmpty() || rightText.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            EditorCornerBadgeText(leftText, subColor, 8f, 2, boxFullWidth, boxOpacity)
                            EditorCornerBadgeText(rightText, subColor, 8f, 2, boxFullWidth, boxOpacity)
                        }
                    }
                }
            }
            MainTapGestureMode.CROSS -> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(0.28f), contentAlignment = Alignment.Center) {
                        EditorCornerBadgeText(upText, if (upBound) boundColor else subColor, 7.5f, 4, boxFullWidth, boxOpacity)
                    }
                    Row(Modifier.fillMaxWidth().weight(0.44f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(0.26f), contentAlignment = Alignment.CenterStart) {
                            EditorCornerBadgeText(leftText, subColor, 7.5f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(0.48f), contentAlignment = Alignment.Center) {
                            Text(keyLabel, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, color = mainColor)
                        }
                        Box(Modifier.weight(0.26f), contentAlignment = Alignment.CenterEnd) {
                            EditorCornerBadgeText(rightText, subColor, 7.5f, 2, boxFullWidth, boxOpacity)
                        }
                    }
                    Box(Modifier.fillMaxWidth().weight(0.28f), contentAlignment = Alignment.Center) {
                        EditorCornerBadgeText(downText, if (downBound) boundColor else subColor, 7.5f, 4, boxFullWidth, boxOpacity)
                    }
                }
            }
            MainTapGestureMode.OCTA -> {
                val hasOctaExtras = extras.any { it.isNotEmpty() }
                val sLeft: String
                val sUpLeft: String
                val sUp: String
                val sUpRight: String
                val sRight: String
                val sDownRight: String
                val sDown: String
                val sDownLeft: String
                if (hasOctaExtras) {
                    val slots = listOf(leftText, upText, rightText, downText) + extras.map {
                        if (it.isEmpty()) "" else KeySymbolConfigCodec.displayLabel(it)
                    }
                    sLeft = slots.getOrNull(0).orEmpty()
                    sUpLeft = slots.getOrNull(1).orEmpty()
                    sUp = slots.getOrNull(2).orEmpty()
                    sUpRight = slots.getOrNull(3).orEmpty()
                    sRight = slots.getOrNull(4).orEmpty()
                    sDownRight = slots.getOrNull(5).orEmpty()
                    sDown = slots.getOrNull(6).orEmpty()
                    sDownLeft = slots.getOrNull(7).orEmpty()
                } else {
                    sLeft = leftText
                    sUpLeft = ""
                    sUp = upText
                    sUpRight = ""
                    sRight = rightText
                    sDownRight = ""
                    sDown = downText
                    sDownLeft = ""
                }
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().weight(0.28f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            EditorCornerBadgeText(sUpLeft, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            EditorCornerBadgeText(sUp, if (upBound) boundColor else subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            EditorCornerBadgeText(sUpRight, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                    }
                    Row(Modifier.fillMaxWidth().weight(0.44f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(0.26f), contentAlignment = Alignment.CenterStart) {
                            EditorCornerBadgeText(sLeft, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(0.48f), contentAlignment = Alignment.Center) {
                            Text(keyLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, color = mainColor)
                        }
                        Box(Modifier.weight(0.26f), contentAlignment = Alignment.CenterEnd) {
                            EditorCornerBadgeText(sRight, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                    }
                    Row(Modifier.fillMaxWidth().weight(0.28f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            EditorCornerBadgeText(sDownLeft, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            EditorCornerBadgeText(sDown, if (downBound) boundColor else subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            EditorCornerBadgeText(sDownRight, subColor, 6.8f, 2, boxFullWidth, boxOpacity)
                        }
                    }
                }
            }
            MainTapGestureMode.LONG_PRESS -> {
                val bubbleItems = buildList {
                    listOf(upText, downText, leftText, rightText).forEach { if (it.isNotEmpty() && it !in this) add(it) }
                    extras.forEach {
                        val lbl = KeySymbolConfigCodec.displayLabel(it)
                        if (lbl.isNotEmpty() && lbl !in this) add(lbl)
                    }
                }
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val bubbleLine = bubbleItems.take(3).joinToString(" ") {
                        formatCornerBadgeLabel(it, limitWidth = true, maxHalfWidthUnits = 2)
                    }
                    if (bubbleLine.isNotEmpty()) {
                        Text(
                            bubbleLine,
                            fontSize = 7.5.sp,
                            lineHeight = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            color = boundColor,
                        )
                    }
                    Text(keyLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, color = mainColor)
                }
            }
        }
        if (hasExtra && previewMode != MainTapGestureMode.OCTA) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(2.dp).size(3.5.dp)
                    .background(boundColor, CircleShape),
            )
        }
    }
}

@Composable
private fun FunctionPreviewKey(
    keyId: String,
    label: String,
    configured: List<String>,
    selected: Boolean,
    enabled: Boolean,
    palette: PreviewPalette,
    keyShape: RoundedCornerShape,
    borderStroke: BorderStroke?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    configurable: Boolean = true,
) {
    val isEnter = keyId == "enter"
    val bgColor = when {
        selected -> palette.accent.copy(alpha = 0.24f)
        isEnter -> palette.accent
        configurable -> palette.key
        else -> palette.special
    }
    val fgColor = when {
        isEnter -> accentForegroundFor(palette.accent)
        !configurable -> palette.text.copy(alpha = 0.72f)
        else -> palette.text
    }
    Surface(
        modifier = modifier
            .testTag("symbol-editor-key:$keyId")
            .alpha(if (configurable || isEnter) 1f else 0.72f)
            .clickable(enabled = enabled && configurable, onClick = onClick),
        shape = keyShape,
        color = bgColor,
        border = if (selected) BorderStroke(1.2.dp, palette.accent) else borderStroke,
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                PreviewKeyCapContent(
                    label = label,
                    fg = fgColor,
                    iconSize = 15.dp,
                    fontSizeSp = 12.5f,
                    fontWeight = FontWeight.Medium,
                )
                val hint = configured.firstOrNull { it.isNotEmpty() }
                    ?.let { formatCornerBadgeLabel(KeySymbolConfigCodec.displayLabel(it), limitWidth = true, maxHalfWidthUnits = 2) }
                if (!hint.isNullOrEmpty()) {
                    Text(
                        hint,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        color = palette.accent,
                    )
                }
            }
            if (configured.any { it.isNotEmpty() }) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(3.dp)
                        .size(3.5.dp)
                        .background(palette.accent, CircleShape),
                )
            }
        }
    }
}

/**
 * 统一按键扩展编辑弹窗：
 * - 前 4 项为上拂、下拂、左拂、右拂，空位为 `\cyNone`，第 5 项起为长按气泡；
 * - 按钮列表点击即插入转义/动作；
 * - 最下方完整预览：`上拂 a` `下拂 b` `左拂 \cyNone` `右拂 c` `d` `eve`。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KeySymbolDialog(
    key: String,
    keyTitle: String,
    initialItems: List<String>,
    previewMode: MainTapGestureMode = MainTapGestureMode.CROSS,
    isFourWaySlotKey: Boolean = true,
    onDismiss: () -> Unit,
    onDone: (List<String>) -> Unit,
) {
    val initialText = remember(key, initialItems) { KeySymbolConfigCodec.formatValue4(initialItems) }
    var configText by rememberSaveable(key) { mutableStateOf(initialText) }
    val parsed = remember(configText) { KeySymbolConfigCodec.parseValue(configText) }
    val changed = configText != initialText
    var leaving by remember(key) { mutableStateOf(false) }

    fun insertToken(token: String) {
        configText = when {
            configText.isEmpty() -> token
            configText.endsWith(";") -> configText + token
            else -> "$configText;$token"
        }
    }

    AlertDialog(
        onDismissRequest = { if (changed) leaving = true else onDismiss() },
        modifier = Modifier.testTag("symbol-editor-dialog"),
        title = { Text(keyTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val codeFont = com.kingzcheung.xime.ui.keyboard.AppFonts.codeFontFamily
                OutlinedTextField(
                    value = configText,
                    onValueChange = { configText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = codeFont),
                    label = { Text("扩展配置") },
                    placeholder = {
                        Text(
                            text = if (isFourWaySlotKey) ";a;;b;c;d" else "a;b;c",
                            fontFamily = codeFont,
                            fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                            maxLines = 1,
                        )
                    },
                    supportingText = {
                        Text("强制以 ; 分隔各槽位（空位留空如 ;a;;b），\\; 表示分号，\\ 转义。", style = MaterialTheme.typography.bodySmall)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("symbol-editor-long-press"),
                )

                // 两个下拉菜单按钮：操作 ▽ / 特殊 ▽
                val actionInserts = remember { KeySymbolConfigCodec.visibleActionEscapes }
                val specialCharInserts = remember {
                    listOf(
                        "半角空格 (␣)" to "\\s",
                        "全宽空格 (□)" to "\\w",
                        "制表缩进 (⇥)" to "\\t",
                        "换行 (↵)" to "\\n",
                        "分号 (;)" to "\\;",
                        "反斜杠 (\\)" to "\\\\",
                        "省略号 (…)" to "…",
                        "着重号 (·)" to "·",
                        "破折号 (—)" to "—",
                    )
                }
                var actionMenuOpen by remember { mutableStateOf(false) }
                var specialMenuOpen by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { actionMenuOpen = true },
                            modifier = Modifier.fillMaxWidth().testTag("symbol-insert-action-btn"),
                        ) {
                            Text("操作 ▽", maxLines = 1)
                        }
                        DropdownMenu(
                            expanded = actionMenuOpen,
                            onDismissRequest = { actionMenuOpen = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            actionInserts.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(entry.label)
                                            Spacer(Modifier.width(12.dp))
                                            Text(entry.token, fontFamily = codeFont, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        insertToken(entry.token)
                                        actionMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = { specialMenuOpen = true },
                            modifier = Modifier.fillMaxWidth().testTag("symbol-insert-special-btn"),
                        ) {
                            Text("特殊 ▽", maxLines = 1)
                        }
                        DropdownMenu(
                            expanded = specialMenuOpen,
                            onDismissRequest = { specialMenuOpen = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            specialCharInserts.forEach { (label, token) ->
                                DropdownMenuItem(
                                    text = {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(label)
                                            Spacer(Modifier.width(12.dp))
                                            Text(token, fontFamily = codeFont, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    },
                                    onClick = {
                                        insertToken(token)
                                        specialMenuOpen = false
                                    },
                                )
                            }
                        }
                    }
                }

                // 最下方完整预览（自动换行；完整 ←↖↑↗→↘↓↙；空位显示为柔和的「空」，不使用 \imeNone）
                if (parsed.isNotEmpty()) {
                    HorizontalDivider()
                    Text("预览", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val arrowPrefixes = when {
                        !isFourWaySlotKey -> listOf("↑\uFE0E", "↓\uFE0E")
                        previewMode == MainTapGestureMode.OCTA || parsed.size > 4 ->
                            listOf("←\uFE0E", "↖\uFE0E", "↑\uFE0E", "↗\uFE0E", "→\uFE0E", "↘\uFE0E", "↓\uFE0E", "↙\uFE0E")
                        else -> listOf("←\uFE0E", "↑\uFE0E", "→\uFE0E", "↓\uFE0E")
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val previewCount = maxOf(
                            parsed.size,
                            if (isFourWaySlotKey && (previewMode == MainTapGestureMode.OCTA || parsed.size > 4) && parsed.size > 4) 8
                            else if (isFourWaySlotKey && parsed.size > 2) 4
                            else parsed.size,
                        )
                        for (idx in 0 until previewCount) {
                            val rawSym = parsed.getOrNull(idx).orEmpty()
                            val isAction = KeySymbolConfigCodec.isActionToken(rawSym)
                            val shown = if (rawSym.isEmpty()) "空" else KeySymbolConfigCodec.displayLabel(rawSym)
                            val fadeLong = rawSym.isNotEmpty() && !isAction && shown.length > 4
                            val label = if (idx < arrowPrefixes.size) "${arrowPrefixes[idx]} $shown" else shown
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (rawSym.isEmpty()) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                    modifier = Modifier
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .then(
                                            if (fadeLong) Modifier.widthIn(max = 84.dp).trailingFadeOut() else Modifier
                                        ),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = codeFont),
                                    color = if (rawSym.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(parsed) }) { Text("完成") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
    if (leaving) UnsavedChangesDialog(
        onSave = { leaving = false; onDone(parsed) },
        onDiscard = { leaving = false; onDismiss() },
        onKeepEditing = { leaving = false },
    )
}

@Composable
private fun KeySymbolCodeDialog(
    title: String,
    initialCode: String,
    onDismiss: () -> Unit,
    onApply: (Map<String, List<String>>) -> Unit,
) {
    val context = LocalContext.current
    var code by rememberSaveable(title) { mutableStateOf(initialCode) }
    val parsed = remember(code) { KeySymbolConfigCodec.parseSchemeCode(code) }
    var copiedHint by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (code != initialCode) leaving = true else onDismiss() },
        modifier = Modifier.testTag("symbol-rows-dialog"),
        title = { Text("编辑") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("每行 key = value，# 为注释。前 4 项对应左/上/右/下拂动（空位直接留空，如 ;a;;b），其余为长按气泡。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                NumberedSearchableEditor(
                    text = code,
                    onTextChange = { code = it; copiedHint = false },
                    editable = true,
                    isYaml = false,
                    placeholderQuery = "搜索按键或符号…",
                    modifier = Modifier.fillMaxWidth().height(260.dp).testTag("symbol-code-input"),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("NyaIME Key Symbols", code))
                        copiedHint = true
                    }) { Text(if (copiedHint) "已复制" else "复制代码") }
                    Text(
                        if (parsed.errors.isEmpty()) "已识别 ${parsed.entries.size} 个按键"
                        else parsed.errors.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (parsed.errors.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = parsed.errors.isEmpty(), onClick = { onApply(parsed.entries) }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
    if (leaving) UnsavedChangesDialog(
        onSave = { leaving = false; if (parsed.errors.isEmpty()) onApply(parsed.entries) },
        onDiscard = { leaving = false; onDismiss() },
        onKeepEditing = { leaving = false },
    )
}

@Composable
private fun KeySymbolPresetDialog(
    showQwertyBuiltIns: Boolean,
    userPresets: List<CustomKeySymbols.UserPreset>,
    onDismiss: () -> Unit,
    onSelectDefault: () -> Unit,
    onSaveCurrentAsNew: () -> Unit,
    onSelectBuiltIn: (KeySymbolPresets.Preset) -> Unit,
    onSelectUserPreset: (CustomKeySymbols.UserPreset) -> Unit,
    onEditUserPreset: (CustomKeySymbols.UserPreset) -> Unit,
    onDeleteUserPreset: (CustomKeySymbols.UserPreset) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("symbol-presets-dialog"),
        title = { Text("预设方案") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().testTag("symbol-preset:cyime_default")
                        .clickable(onClick = onSelectDefault),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("NyaIME 默认", style = MaterialTheme.typography.titleSmall)
                        Text("恢复当前面板默认方案", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                OutlinedButton(
                    onClick = onSaveCurrentAsNew,
                    modifier = Modifier.fillMaxWidth().testTag("symbol-preset:save_current"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("保存当前为新方案")
                }

                if (userPresets.isNotEmpty()) {
                    Text("已保存的方案", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    userPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().testTag("symbol-user-preset:${preset.id}")
                                .clickable { onSelectUserPreset(preset) },
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onEditUserPreset(preset) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "编辑方案")
                                }
                                IconButton(onClick = { onDeleteUserPreset(preset) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "删除方案")
                                }
                            }
                        }
                    }
                }

                if (showQwertyBuiltIns) {
                    Text("内置方案", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    KeySymbolPresets.all.filter { it.code != null }.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().testTag("symbol-preset:${preset.id}")
                                .clickable { onSelectBuiltIn(preset) },
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                Text(preset.description, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
internal fun UnsavedChangesDialog(onSave: () -> Unit, onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        modifier = Modifier.testTag("symbol-unsaved-dialog"),
        title = { Text("改的还没保存") },
        text = { Text("要保存这次的修改吗？") },
        confirmButton = { TextButton(onClick = onSave, modifier = Modifier.testTag("symbol-unsaved-save")) { Text("保存") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard, modifier = Modifier.testTag("symbol-unsaved-discard")) { Text("不保存") }
                TextButton(onClick = onKeepEditing, modifier = Modifier.testTag("symbol-unsaved-keep")) { Text("接着改") }
            }
        },
    )
}

@Composable
private fun SymbolSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    tag: String,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled, colors = settingsSwitchColors())
    }
}
