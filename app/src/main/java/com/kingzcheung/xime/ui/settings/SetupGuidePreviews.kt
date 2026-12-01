package com.kingzcheung.xime.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.model.DoublePinyinChoice
import com.kingzcheung.xime.model.KeyboardWay
import com.kingzcheung.xime.model.SetupGuidePlanner
import com.kingzcheung.xime.model.TypingWay
import com.kingzcheung.xime.settings.CandidateRightKey
import com.kingzcheung.xime.settings.DoublePinyinSchemes
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.SymbolInputMode
import com.kingzcheung.xime.ui.keyboard.doublePinyinFinalLabel
import com.kingzcheung.xime.ui.keyboard.doublePinyinKeyHints
import com.kingzcheung.xime.ui.theme.CyMotion

/**
 * 「设置助手」角标、轮盘与气泡的 4 套交互样式预设。
 */
internal enum class CornerWheelPreset(
    val title: String,
    val subtitle: String,
) {
    UP_DOWN("上下拂动", "上/下拂输入角标符号"),
    CROSS("十字拂动", "四向轮盘 · 左上右下"),
    OCTA("米字拂动", "八向轮盘 · 9 点顺时针"),
    LONG_PRESS_BUBBLE("长按气泡", "长按弹出扩展符号气泡");

    companion object {
        fun of(prefs: KeyboardInputPreferences): CornerWheelPreset = when {
            prefs.octaFlickInput -> OCTA
            prefs.crossFlickInput -> CROSS
            prefs.symbolInputMode == SymbolInputMode.LONG_PRESS || prefs.letterLongPressMenu -> LONG_PRESS_BUBBLE
            else -> UP_DOWN
        }
    }
}

internal fun applyCornerWheelPreset(
    prefs: KeyboardInputPreferences,
    preset: CornerWheelPreset,
): KeyboardInputPreferences = when (preset) {
    CornerWheelPreset.UP_DOWN -> prefs.copy(
        symbolInputMode = SymbolInputMode.SWIPE_UP,
        cornerSymbolInput = true,
        crossFlickInput = false,
        octaFlickInput = false,
        letterLongPressMenu = false,
        crossCornerHints = false,
        octaCornerHints = false,
    )
    CornerWheelPreset.CROSS -> prefs.copy(
        symbolInputMode = SymbolInputMode.SWIPE_UP,
        cornerSymbolInput = true,
        crossFlickInput = true,
        octaFlickInput = false,
        letterLongPressMenu = false,
        flickDirectionDisc = true,
        crossCornerHints = true,
        octaCornerHints = false,
    )
    CornerWheelPreset.OCTA -> prefs.copy(
        symbolInputMode = SymbolInputMode.SWIPE_UP,
        cornerSymbolInput = true,
        crossFlickInput = false,
        octaFlickInput = true,
        letterLongPressMenu = false,
        octaFlickDisc = true,
        crossCornerHints = false,
        octaCornerHints = true,
    )
    CornerWheelPreset.LONG_PRESS_BUBBLE -> prefs.copy(
        symbolInputMode = SymbolInputMode.LONG_PRESS,
        cornerSymbolInput = true,
        crossFlickInput = false,
        octaFlickInput = false,
        letterLongPressMenu = true,
        showLongPressDot = true,
        crossCornerHints = false,
        octaCornerHints = false,
    )
}

/** 通用横向选项卡：用于设置助手里的方案、子方案、候选栏、角标轮盘气泡横向选择行。 */
@Composable
internal fun HorizontalChoiceChip(
    selected: Boolean,
    title: String,
    subtitle: String = "",
    tag: String = "",
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        tween(CyMotion.GUIDE, easing = CyMotion.Standard),
        label = "assistant-chip-bg",
    )
    val border by animateColorAsState(
        if (selected) colors.primary else colors.outlineVariant,
        tween(CyMotion.GUIDE, easing = CyMotion.Standard),
        label = "assistant-chip-border",
    )
    val fg by animateColorAsState(
        if (selected) colors.onPrimaryContainer else colors.onSurface,
        tween(CyMotion.GUIDE, easing = CyMotion.Standard),
        label = "assistant-chip-fg",
    )
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        modifier = Modifier
            .widthIn(min = 84.dp)
            .heightIn(min = if (subtitle.isEmpty()) 48.dp else 62.dp)
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/* ────────────────────── 1. 输入方案实时键盘预览 ────────────────────── */

@Composable
internal fun SchemePreviewCard(
    typing: TypingWay,
    typingName: String,
    doublePinyinId: String,
    doublePinyinChoices: List<DoublePinyinChoice>,
    wubiId: String,
    keyboard: KeyboardWay,
) {
    val schemeName = when (typing) {
        TypingWay.FULL_PINYIN -> "全拼"
        TypingWay.DOUBLE_PINYIN -> doublePinyinChoices.firstOrNull { it.id == doublePinyinId }?.name ?: "双拼"
        TypingWay.WUBI -> if (wubiId == SetupGuidePlanner.WUBI98) "五笔98" else "五笔86"
        TypingWay.KEEP -> typingName.ifBlank { "当前方案" }
    }
    val layoutLabel = when {
        typing == TypingWay.WUBI -> "26 键"
        keyboard == KeyboardWay.K14 -> "14 键"
        keyboard == KeyboardWay.T9 -> "九键"
        else -> "26 键"
    }
    val examplePair = when (typing) {
        TypingWay.FULL_PINYIN -> when (keyboard) {
            KeyboardWay.T9 -> "94664" to "中国 · 重 · 种"
            KeyboardWay.K14 -> "ZH ON G" to "中国 · 中文 · 中心"
            else -> "zhong'guo" to "中国 · 重过 · 忠国"
        }
        TypingWay.DOUBLE_PINYIN -> {
            val dpExample = doublePinyinChoices.firstOrNull { it.id == doublePinyinId }?.example ?: "ul'pb"
            "$dpExample" to "双拼 · 爽 · 霜"
        }
        TypingWay.WUBI -> if (wubiId == SetupGuidePlanner.WUBI98) "kh lg" to "中国 · 忠 · 围" else "kh lg" to "中国 · 贵 · 串"
        TypingWay.KEEP -> "保持当前" to "沿用现有输入方案与布局"
    }
    val dpHints = remember(typing, doublePinyinId) {
        if (typing == TypingWay.DOUBLE_PINYIN) {
            DoublePinyinSchemes.find(doublePinyinId)?.let { doublePinyinKeyHints(it) }
        } else null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().testTag("assistant-scheme-preview"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "$schemeName · $layoutLabel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        "${examplePair.first}  →  ${examplePair.second}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                typing != TypingWay.WUBI && keyboard == KeyboardWay.T9 -> MiniT9KeyboardPreview()
                typing != TypingWay.WUBI && keyboard == KeyboardWay.K14 -> Mini14KeyKeyboardPreview()
                else -> MiniQwertyKeyboardPreview(
                    dpHints = dpHints,
                    wubiZones = typing == TypingWay.WUBI,
                )
            }
        }
    }
}

@Composable
private fun MiniQwertyKeyboardPreview(
    dpHints: Map<Char, com.kingzcheung.xime.ui.keyboard.DoublePinyinKeyHint>?,
    wubiZones: Boolean,
) {
    val rows = listOf(
        listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'),
        listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'),
        listOf('z', 'x', 'c', 'v', 'b', 'n', 'm'),
    )
    // 五笔 5 个键区颜色（横/竖/撇/捺/折）
    val wubiColorMap = mapOf(
        'g' to Color(0xFF42A5F5), 'f' to Color(0xFF42A5F5), 'd' to Color(0xFF42A5F5), 's' to Color(0xFF42A5F5), 'a' to Color(0xFF42A5F5),
        'h' to Color(0xFF66BB6A), 'j' to Color(0xFF66BB6A), 'k' to Color(0xFF66BB6A), 'l' to Color(0xFF66BB6A), 'm' to Color(0xFF66BB6A),
        't' to Color(0xFFFFA726), 'r' to Color(0xFFFFA726), 'e' to Color(0xFFFFA726), 'w' to Color(0xFFFFA726), 'q' to Color(0xFFFFA726),
        'y' to Color(0xFFAB47BC), 'u' to Color(0xFFAB47BC), 'i' to Color(0xFFAB47BC), 'o' to Color(0xFFAB47BC), 'p' to Color(0xFFAB47BC),
        'n' to Color(0xFFEF5350), 'b' to Color(0xFFEF5350), 'v' to Color(0xFFEF5350), 'c' to Color(0xFFEF5350), 'x' to Color(0xFFEF5350),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEachIndexed { rowIdx, keys ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = when (rowIdx) { 1 -> 12.dp; 2 -> 28.dp; else -> 0.dp }),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                keys.forEach { ch ->
                    val hint = dpHints?.get(ch)
                    val zoneTint = if (wubiZones) wubiColorMap[ch]?.copy(alpha = 0.16f) else null
                    val keyBg = zoneTint ?: MaterialTheme.colorScheme.surface
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(keyBg)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                    ) {
                        if (hint?.initial != null) {
                            androidx.compose.material3.Text(
                                text = hint.initial,
                                fontSize = 7.sp,
                                lineHeight = 8.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp, top = 1.dp),
                                maxLines = 1,
                            )
                        }
                        androidx.compose.material3.Text(
                            text = ch.uppercase(),
                            fontSize = if (dpHints != null) 11.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.align(if (dpHints != null) Alignment.Center else Alignment.Center),
                        )
                        if (hint != null && hint.finals.isNotEmpty()) {
                            val label = hint.finals.take(2).joinToString(" ") { doublePinyinFinalLabel(it) }
                            androidx.compose.material3.Text(
                                text = label,
                                fontSize = 6.5.sp,
                                lineHeight = 7.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
            }
        }
        if (wubiZones) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf("一 横区" to Color(0xFF42A5F5), "丨 竖区" to Color(0xFF66BB6A),
                    "丿 撇区" to Color(0xFFFFA726), "丶 捺区" to Color(0xFFAB47BC), "乙 折区" to Color(0xFFEF5350))
                    .forEach { (label, color) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                            androidx.compose.material3.Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
            }
        }
    }
}

@Composable
private fun Mini14KeyKeyboardPreview() {
    val rows = listOf(
        listOf("Q W", "E R", "T Y", "U I", "O P"),
        listOf("A S", "D F", "G H", "J K", "L"),
        listOf("Z X", "C V", "B N", "M", "⌫"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Text(
                            key,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniT9KeyboardPreview() {
    val grid = listOf(
        listOf("，" to true, "1 符" to false, "2 ABC" to false, "3 DEF" to false),
        listOf("。" to true, "4 GHI" to false, "5 JKL" to false, "6 MNO" to false),
        listOf("？" to true, "7 PQRS" to false, "8 TUV" to false, "9 WXYZ" to false),
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        grid.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { (label, side) ->
                    Box(
                        modifier = Modifier
                            .weight(if (side) 0.55f else 1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (side) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Text(
                            label,
                            fontSize = if (side) 13.sp else 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/* ────────────────────── 2. 候选栏样式实时预览 ────────────────────── */

@Composable
internal fun CandidateStylePreviewSection(
    selectedMode: CandidateRightKey,
    onSelectMode: (CandidateRightKey) -> Unit,
    preeditStyle: String,
    onSelectPreeditStyle: (String) -> Unit,
) {
    val modeChoices = listOf(
        Triple(CandidateRightKey.EXPAND, candidateRightKeyName(CandidateRightKey.EXPAND), "适合三键导航"),
        Triple(CandidateRightKey.CLOSE, candidateRightKeyName(CandidateRightKey.CLOSE), "适合全面屏"),
        Triple(CandidateRightKey.HIDE, candidateRightKeyName(CandidateRightKey.HIDE), "右侧随时收起"),
    )
    val preeditChoices = listOf(
        SettingsPreferences.PREEDIT_STYLE_BUBBLE to "悬浮气泡",
        SettingsPreferences.PREEDIT_STYLE_LINE to "小标签",
        SettingsPreferences.PREEDIT_STYLE_STRIP to "顶部整行",
        SettingsPreferences.PREEDIT_STYLE_BLOCK to "贴边方块",
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            modeChoices.forEach { (mode, title, sub) ->
                HorizontalChoiceChip(
                    selected = selectedMode == mode,
                    title = title,
                    subtitle = sub,
                    tag = "candidate-right-key:${mode.name.lowercase()}",
                    onClick = { onSelectMode(mode) },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            preeditChoices.forEach { (styleId, label) ->
                HorizontalChoiceChip(
                    selected = preeditStyle == styleId,
                    title = "拼音：$label",
                    tag = "assistant-preedit:$styleId",
                    onClick = { onSelectPreeditStyle(styleId) },
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("assistant-candidate-preview"),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // 拼音位置示意
                when (preeditStyle) {
                    SettingsPreferences.PREEDIT_STYLE_STRIP -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        ) {
                            androidx.compose.material3.Text(
                                "ce'shi",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    SettingsPreferences.PREEDIT_STYLE_BLOCK -> {
                        Surface(
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            androidx.compose.material3.Text(
                                "ce'shi",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    SettingsPreferences.PREEDIT_STYLE_LINE -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            androidx.compose.material3.Text(
                                "ce'shi",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shadowElevation = 2.dp,
                        ) {
                            androidx.compose.material3.Text(
                                "ce'shi",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                when (selectedMode) {
                    CandidateRightKey.EXPAND -> {
                        CandidateBarSample(Icons.AutoMirrored.Filled.KeyboardArrowLeft, Icons.Filled.KeyboardArrowDown)
                        GlyphText(
                            "左边 ‹ 取消输入 · 右边 ▾ 展开更多候选",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CandidateRightKey.HIDE -> {
                        CandidateBarSample(Icons.AutoMirrored.Filled.KeyboardArrowLeft, Icons.Filled.KeyboardArrowDown)
                        GlyphText(
                            "左边 ‹ 取消输入 · 右边 ⌄ 随时收起键盘 · 左右拉展开更多",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CandidateRightKey.CLOSE -> {
                        CandidateBarSample(null, Icons.Filled.Close)
                        CandidateToolbarSample()
                        GlyphText(
                            "右边 × 关候选/再点收键盘 · 左右拉展开更多候选",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/* ────────────────────── 3. 角标、轮盘与气泡实时预览 ────────────────────── */

@Composable
internal fun CornerWheelBubblePreviewSection(
    selected: CornerWheelPreset,
    onSelect: (CornerWheelPreset) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CornerWheelPreset.entries.forEach { preset ->
                HorizontalChoiceChip(
                    selected = selected == preset,
                    title = preset.title,
                    subtitle = preset.subtitle,
                    tag = "assistant-corner:${preset.name.lowercase()}",
                    onClick = { onSelect(preset) },
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("assistant-corner-preview"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                // 左：放大键帽角标示意
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    KeycapCornerPreview(selected)
                    Text(
                        "键帽角标",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // 右：触发后的轮盘 / 气泡示意
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GestureOverlayPreview(selected)
                    Text(
                        when (selected) {
                            CornerWheelPreset.UP_DOWN -> "拂动效果"
                            CornerWheelPreset.CROSS -> "十字轮盘（左上右下）"
                            CornerWheelPreset.OCTA -> "米字轮盘（9点顺时针）"
                            CornerWheelPreset.LONG_PRESS_BUBBLE -> "长按扩展气泡"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun KeycapCornerPreview(preset: CornerWheelPreset) {
    val bg = MaterialTheme.colorScheme.surface
    val primary = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(width = 76.dp, height = 84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(5.dp),
    ) {
        androidx.compose.material3.Text(
            "j",
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.Center),
        )
        when (preset) {
            CornerWheelPreset.UP_DOWN -> {
                androidx.compose.material3.Text("+", fontSize = 12.sp, color = primary, modifier = Modifier.align(Alignment.TopEnd))
                androidx.compose.material3.Text("=", fontSize = 12.sp, color = muted, modifier = Modifier.align(Alignment.BottomStart))
            }
            CornerWheelPreset.CROSS -> {
                androidx.compose.material3.Text("+", fontSize = 10.sp, color = muted, modifier = Modifier.align(Alignment.CenterStart))
                androidx.compose.material3.Text("=", fontSize = 10.sp, color = primary, modifier = Modifier.align(Alignment.TopCenter))
                androidx.compose.material3.Text("×", fontSize = 10.sp, color = muted, modifier = Modifier.align(Alignment.CenterEnd))
                androidx.compose.material3.Text("÷", fontSize = 10.sp, color = muted, modifier = Modifier.align(Alignment.BottomCenter))
            }
            CornerWheelPreset.OCTA -> {
                androidx.compose.material3.Text("+", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.CenterStart))
                androidx.compose.material3.Text("±", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.TopStart))
                androidx.compose.material3.Text("=", fontSize = 9.sp, color = primary, modifier = Modifier.align(Alignment.TopCenter))
                androidx.compose.material3.Text("≠", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.TopEnd))
                androidx.compose.material3.Text("×", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.CenterEnd))
                androidx.compose.material3.Text("÷", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.BottomEnd))
                androidx.compose.material3.Text("<", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.BottomCenter))
                androidx.compose.material3.Text(">", fontSize = 9.sp, color = muted, modifier = Modifier.align(Alignment.BottomStart))
            }
            CornerWheelPreset.LONG_PRESS_BUBBLE -> {
                androidx.compose.material3.Text("+", fontSize = 12.sp, color = primary, modifier = Modifier.align(Alignment.TopEnd))
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.75f))
                        .align(Alignment.BottomEnd),
                )
            }
        }
    }
}

@Composable
private fun GestureOverlayPreview(preset: CornerWheelPreset) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val surface = MaterialTheme.colorScheme.surfaceContainerHighest
    val onSurface = MaterialTheme.colorScheme.onSurface
    when (preset) {
        CornerWheelPreset.UP_DOWN -> {
            Column(
                modifier = Modifier
                    .width(126.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("↑ 上拂 → +", style = MaterialTheme.typography.bodySmall, color = primary, fontWeight = FontWeight.Medium)
                Text("↓ 下拂 → =", style = MaterialTheme.typography.bodySmall, color = onSurface)
                Text("快速直观，不挡视线", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        CornerWheelPreset.CROSS -> {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(6.dp),
            ) {
                androidx.compose.material3.Text("j", fontSize = 14.sp, color = onSurface.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.Center))
                androidx.compose.material3.Text("+", fontSize = 13.sp, color = onSurface, modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(primary)
                        .align(Alignment.TopCenter),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Text("=", fontSize = 12.sp, color = onPrimary, fontWeight = FontWeight.Bold)
                }
                androidx.compose.material3.Text("×", fontSize = 13.sp, color = onSurface, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp))
                androidx.compose.material3.Text("÷", fontSize = 13.sp, color = onSurface, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
            }
        }
        CornerWheelPreset.OCTA -> {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .padding(7.dp),
            ) {
                androidx.compose.material3.Text("j", fontSize = 13.sp, color = onSurface.copy(alpha = 0.7f), modifier = Modifier.align(Alignment.Center))
                androidx.compose.material3.Text("+", fontSize = 11.sp, color = onSurface, modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp))
                androidx.compose.material3.Text("±", fontSize = 10.sp, color = onSurface, modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(primary)
                        .align(Alignment.TopCenter),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Text("=", fontSize = 11.sp, color = onPrimary, fontWeight = FontWeight.Bold)
                }
                androidx.compose.material3.Text("≠", fontSize = 10.sp, color = onSurface, modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 8.dp))
                androidx.compose.material3.Text("×", fontSize = 11.sp, color = onSurface, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 2.dp))
                androidx.compose.material3.Text("÷", fontSize = 10.sp, color = onSurface, modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 8.dp))
                androidx.compose.material3.Text("<", fontSize = 11.sp, color = onSurface, modifier = Modifier.align(Alignment.BottomCenter))
                androidx.compose.material3.Text(">", fontSize = 10.sp, color = onSurface, modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 8.dp))
            }
        }
        CornerWheelPreset.LONG_PRESS_BUBBLE -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = surface,
                    shadowElevation = 3.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("+" to true, "=" to false, "×" to false, "÷" to false).forEach { (sym, active) ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) primary else Color.Transparent),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.material3.Text(
                                    sym,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) onPrimary else onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                Text("长按滑选，不误触滑行", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
