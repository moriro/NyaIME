package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.keyboard.PreviewEnterIcon
import com.kingzcheung.xime.keyboard.PreviewShiftIcon
import android.content.SharedPreferences
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kingzcheung.xime.settings.CandidateBarLayoutConfig
import com.kingzcheung.xime.settings.CandidateBarSlot
import com.kingzcheung.xime.settings.CustomFunctionKey
import com.kingzcheung.xime.settings.NumberPanelKind
import com.kingzcheung.xime.settings.NumberPanelLayout
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.AppFonts
import com.kingzcheung.xime.ui.keyboard.FlickVisualEffect
import com.kingzcheung.xime.ui.keyboard.GlideGestureMode
import com.kingzcheung.xime.ui.keyboard.KeyBorderColorMode
import com.kingzcheung.xime.ui.keyboard.MainTapGestureMode
import com.kingzcheung.xime.ui.keyboard.NineGridFrame
import com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition
import com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle
import com.kingzcheung.xime.ui.keyboard.frostedKeyColor
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.keyboard.toAlignment
import com.kingzcheung.xime.ui.theme.KeyShapes
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.ui.theme.resolveKeyboardPalette
import com.kingzcheung.xime.ui.theme.visualMaterial

@Composable
internal fun rememberPreviewPalette(): PreviewPalette {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sharedPrefs = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var rev by remember { mutableIntStateOf(0) }
    DisposableEffect(sharedPrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null ||
                key == "dark_mode" ||
                key == "keyboard_theme" ||
                key == "cyime_visual_style" ||
                key == "key_shape" ||
                key.startsWith("cyime_") ||
                key.startsWith("custom_theme") ||
                key.startsWith("keyboard_") ||
                key.startsWith("frosted_") ||
                key.startsWith("theme_")
            ) {
                rev++
            }
        }
        sharedPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { sharedPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val schemeId = remember(rev) { SettingsPreferences.getKeyboardTheme(context) }
    val darkMode = remember(rev) { SettingsPreferences.getDarkMode(context) }
    val systemDark = isSystemInDarkTheme()
    val dark = when (darkMode) {
        1 -> true
        0 -> false
        else -> systemDark
    }
    val inputPrefs = rememberKeyboardInputPreferences()
    val glass = inputPrefs.frostedGlass
    val cornerDp = KeyShapes.current.radius(inputPrefs.keyCornerRadiusDp.dp).value.coerceIn(0f, 16f)
    return remember(schemeId, dark, glass, cornerDp, inputPrefs.keyBorderOpacity) {
        val pal = resolveKeyboardPalette(schemeId, dark)
        val resolvedKey = frostedKeyColor(pal.key, pal.text, glass)
        val resolvedSpecial = frostedKeyColor(pal.function, pal.functionText, glass)
        PreviewPalette(
            bg = pal.background,
            surface = pal.surface,
            key = resolvedKey,
            special = resolvedSpecial,
            accent = pal.accent,
            text = pal.text,
            bar = pal.surface,
            cornerDp = cornerDp,
            borderAlpha = inputPrefs.keyBorderOpacity,
            dark = dark,
        )
    }
}

internal data class PreviewPalette(
    val bg: Color,
    val surface: Color,
    val key: Color,
    val special: Color,
    val accent: Color,
    val text: Color,
    val bar: Color,
    val cornerDp: Float,
    val borderAlpha: Float,
    val dark: Boolean,
)

internal fun accentForegroundFor(accent: Color): Color =
    if (accent.luminance() > 0.55f) Color(0xFF1A1C1E) else Color.White

@Composable
internal fun PreviewKeyCapContent(
    label: String,
    fg: Color,
    iconSize: Dp,
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Medium,
    fontFamily: FontFamily? = null,
    useSpaceIcon: Boolean = false,
) {
    when {
        label == "↵" -> Icon(
            imageVector = PreviewEnterIcon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
        label == "⇧" -> Icon(
            imageVector = PreviewShiftIcon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
        label == "⌫" -> Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize * 0.92f),
        )
        label == "🌐" -> Icon(
            imageVector = Icons.Default.Language,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize * 0.95f),
        )
        label == "␣" && useSpaceIcon -> Icon(
            imageVector = Icons.Default.SpaceBar,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(iconSize),
        )
        else -> androidx.compose.material3.Text(
            text = label,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 1f).sp,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            color = fg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** 语言方案 › 主面板：真实的微缩键帽键盘卡片。 */
@Composable
internal fun LiveMainPanelCard(
    title: String,
    subtitle: String,
    rows: List<List<String>>,
    isSelected: Boolean = false,
    onClick: () -> Unit,
) {
    val p = rememberPreviewPalette()
    val borderStroke = if (p.borderAlpha > 0.01f) BorderStroke(0.6.dp, p.text.copy(alpha = p.borderAlpha * 0.6f)) else null
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = p.bg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            row.forEach { label ->
                                val isFn = label in setOf("⇧", "⌫", "123", "␣", "↵", "!@#", "返回")
                                val accentFg = accentForegroundFor(p.accent)
                                Surface(
                                    shape = RoundedCornerShape((p.cornerDp * 0.45f).coerceAtLeast(2f).dp),
                                    color = if (label == "↵") p.accent else if (isFn) p.special else p.key,
                                    border = borderStroke,
                                    modifier = Modifier
                                        .weight(if (label == "␣") 2.6f else if (isFn) 1.25f else 1f)
                                        .height(17.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        PreviewKeyCapContent(
                                            label = label,
                                            fg = if (label == "↵") accentFg else p.text,
                                            iconSize = 10.dp,
                                            fontSizeSp = 7f,
                                            useSpaceIcon = true,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** 语言方案 › 数字面板：按真实 NumberKeyboardLayout 几何与配色绘制的微缩数字面板卡片。 */
@Composable
internal fun LiveNumberPanelCard(
    panel: NumberPanelLayout,
    subtitle: String = panel.subtitle,
    isSelected: Boolean = false,
    onClick: () -> Unit,
) {
    val p = rememberPreviewPalette()
    val borderStroke = if (p.borderAlpha > 0.01f) BorderStroke(0.6.dp, p.text.copy(alpha = p.borderAlpha * 0.6f)) else null
    val keyRadius = (p.cornerDp * 0.45f).coerceAtLeast(2f).dp
    val accentFg = accentForegroundFor(p.accent)

    @Composable
    fun PreviewKeyCap(
        label: String,
        bg: Color,
        fg: Color,
        modifier: Modifier,
        fontSizeSp: Float = 7.sp.value,
    ) {
        Surface(
            shape = RoundedCornerShape(keyRadius),
            color = bg,
            border = borderStroke,
            modifier = modifier,
        ) {
            Box(contentAlignment = Alignment.Center) {
                PreviewKeyCapContent(
                    label = label,
                    fg = fg,
                    iconSize = (fontSizeSp * 1.4f).coerceAtLeast(10f).dp,
                    fontSizeSp = fontSizeSp,
                    useSpaceIcon = true,
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f) else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        ),
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = p.bg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (panel.kind == NumberPanelKind.CLASSIC_123 || panel.kind == NumberPanelKind.CLASSIC_789) {
                        val digitRows = if (panel.kind == NumberPanelKind.CLASSIC_789) {
                            listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"))
                        } else {
                            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                        }
                        // 上方 3 行：左栏符号(+ - * /) + 中间九宫格 + 右栏(⌫ ␣ @)，严格使用 NineGridFrame 比例
                        val topHeight = 17.dp * 3 + 3.dp * 2
                        Row(
                            modifier = Modifier.fillMaxWidth().height(topHeight),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            // 左侧符号条（4 格）
                            Surface(
                                shape = RoundedCornerShape(keyRadius),
                                color = p.key,
                                border = borderStroke,
                                modifier = Modifier.weight(NineGridFrame.SIDE).fillMaxSize(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.SpaceEvenly,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    listOf("+", "-", "*", "/").forEach { sym ->
                                        androidx.compose.material3.Text(
                                            text = sym,
                                            fontSize = 6.5.sp,
                                            lineHeight = 7.sp,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                            color = p.text,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            // 中间 3x3 数字格
                            Column(
                                modifier = Modifier.weight(NineGridFrame.MAIN).fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                digitRows.forEach { dRow ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        dRow.forEach { d ->
                                            PreviewKeyCap(d, p.key, p.text, Modifier.weight(1f).fillMaxSize())
                                        }
                                    }
                                }
                            }
                            // 右栏等宽 3 键：⌫ / ␣ / @
                            Column(
                                modifier = Modifier.weight(NineGridFrame.ACTION).fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                PreviewKeyCap("⌫", p.special, p.text, Modifier.fillMaxWidth().weight(1f))
                                PreviewKeyCap("␣", p.key, p.text, Modifier.fillMaxWidth().weight(1f))
                                PreviewKeyCap("@", p.key, p.text, Modifier.fillMaxWidth().weight(1f))
                            }
                        }
                        // 底行：!@# + 返回 + 0 + . + ↵
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            PreviewKeyCap("!@#", p.special, p.text, Modifier.weight(NineGridFrame.BOTTOM_MODE).height(17.dp), 6.2f)
                            PreviewKeyCap("返回", p.special, p.text, Modifier.weight(NineGridFrame.BOTTOM_MODE).height(17.dp), 5.8f)
                            PreviewKeyCap("0", p.key, p.text, Modifier.weight(NineGridFrame.MAIN - 2 * NineGridFrame.BOTTOM_MODE).height(17.dp))
                            PreviewKeyCap(".", p.key, p.text, Modifier.weight(NineGridFrame.ACTION).height(17.dp))
                            PreviewKeyCap("↵", p.accent, accentFg, Modifier.weight(NineGridFrame.ACTION).height(17.dp))
                        }
                    } else {
                        panel.rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                row.forEach { token ->
                                    val label = NumberPanelLayout.displayToken(token)
                                    val isEnter = token == CustomFunctionKey.ENTER.token
                                    val isFn = token.startsWith("#") || CustomFunctionKey.fromToken(token) != null
                                    val bg = when {
                                        isEnter -> p.accent
                                        isFn -> p.special
                                        else -> p.key
                                    }
                                    val fg = if (isEnter) accentFg else p.text
                                    val w = panel.widthOf(token).coerceAtLeast(0.4f)
                                    PreviewKeyCap(label, bg, fg, Modifier.weight(w).height(17.dp), if (label.length >= 2) 5.8f else 7f)
                                }
                            }
                        }
                    }
                }
            }
            Text(titleOrName(panel.name), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private fun titleOrName(name: String): String = name.ifBlank { "数字面板" }

/** 常规设置 › 主面板手势：3×3 按键方向图实时示意。 */
@Composable
internal fun LiveMainGestureDiagramCard(
    tapMode: MainTapGestureMode,
    glideMode: GlideGestureMode,
    glideActive: Boolean,
) {
    val p = rememberPreviewPalette()
    val corner = (p.cornerDp * 0.85f).coerceIn(4f, 14f).dp
    val activeSlots: Set<Int> = if (glideActive) {
        if (glideMode == GlideGestureMode.LONG_PRESS) setOf(2, 3, 4, 5, 6, 7, 8, 9) else emptySet()
    } else {
        when (tapMode) {
            MainTapGestureMode.NONE -> emptySet()
            MainTapGestureMode.UP_DOWN -> setOf(4, 8)
            MainTapGestureMode.LEFT_RIGHT -> setOf(2, 6)
            MainTapGestureMode.CROSS -> setOf(2, 4, 6, 8)
            MainTapGestureMode.OCTA, MainTapGestureMode.LONG_PRESS -> setOf(2, 3, 4, 5, 6, 7, 8, 9)
        }
    }
    val showBubble = if (glideActive) glideMode == GlideGestureMode.LONG_PRESS else tapMode == MainTapGestureMode.LONG_PRESS
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(72.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = p.key,
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(60.dp),
                ) {
                    val gridRows = listOf(
                        listOf(3, 4, 5),
                        listOf(2, 0, 6),
                        listOf(9, 8, 7),
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        gridRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                row.forEach { slot ->
                                    if (slot == 0) {
                                        androidx.compose.material3.Text(
                                            text = "A",
                                            fontSize = 14.sp,
                                            lineHeight = 15.sp,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = AppFonts.keyFontFamily,
                                            color = p.text,
                                        )
                                    } else {
                                        val hit = slot in activeSlots
                                        androidx.compose.material3.Text(
                                            text = slot.toString(),
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                            fontWeight = if (hit) FontWeight.Bold else FontWeight.Normal,
                                            color = if (hit) p.accent else p.text.copy(alpha = 0.22f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (glideActive) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val path = Path().apply {
                            moveTo(size.width * 0.14f, size.height * 0.72f)
                            quadraticTo(size.width * 0.45f, size.height * 0.15f, size.width * 0.86f, size.height * 0.45f)
                        }
                        drawPath(path, p.accent.copy(alpha = 0.75f), style = Stroke(width = 4f, cap = StrokeCap.Round))
                    }
                }
                if (showBubble) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = p.key,
                        border = BorderStroke(0.8.dp, p.text.copy(alpha = (p.borderAlpha * 0.6f).coerceAtLeast(0.18f))),
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-10).dp),
                    ) {
                        androidx.compose.material3.Text(
                            "2 3 4 …",
                            fontSize = 8.sp,
                            fontFamily = AppFonts.keyLabelFontFamily,
                            color = p.text,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (glideActive) "点击+滑行：${glideMode.label}" else "点击输入：${tapMode.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = p.text,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when {
                        glideActive && glideMode == GlideGestureMode.NONE -> "仅滑行轨迹输入，长按不触发气泡"
                        glideActive -> "手指滑行输入，长按弹出气泡选择角标与扩展符号"
                        tapMode == MainTapGestureMode.NONE -> "仅点击主字符，不触发拂动与长按角标"
                        tapMode == MainTapGestureMode.UP_DOWN -> "A + 上下拂动 (4 / 8)"
                        tapMode == MainTapGestureMode.LEFT_RIGHT -> "A + 左右拂动 (2 / 6)"
                        tapMode == MainTapGestureMode.CROSS -> "A + 十字四向拂动 (2 / 4 / 6 / 8)"
                        tapMode == MainTapGestureMode.OCTA -> "A + 米字八向拂动 (2~9)"
                        else -> "A + 长按弹出扩展气泡 (2~9)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.text.copy(alpha = 0.75f),
                )
            }
        }
    }
}

/** 常规设置 › 主面板输入方式：按键微缩交互示意卡片。 */
@Composable
internal fun LiveInputModeCard(tapMode: Int, glideActive: Boolean) {
    val p = rememberPreviewPalette()
    val corner = (p.cornerDp * 0.85f).coerceIn(4f, 14f).dp
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = p.key,
                    border = BorderStroke(1.dp, p.accent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!glideActive) {
                            when (tapMode) {
                                0 -> {
                                    androidx.compose.material3.Text("↑1", fontSize = 8.sp, color = p.accent, modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.dp))
                                    androidx.compose.material3.Text("↓?", fontSize = 8.sp, color = p.text.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp))
                                }
                                1 -> {
                                    androidx.compose.material3.Text("←q", fontSize = 8.sp, color = p.accent, modifier = Modifier.align(Alignment.CenterStart).padding(start = 3.dp))
                                    androidx.compose.material3.Text("→e", fontSize = 8.sp, color = p.text.copy(alpha = 0.6f), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp))
                                }
                                2 -> {
                                    androidx.compose.material3.Text("+", fontSize = 9.sp, color = p.accent, modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
                                    androidx.compose.material3.Text("×", fontSize = 9.sp, color = p.accent, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
                                    androidx.compose.material3.Text("(", fontSize = 8.sp, color = p.text.copy(alpha = 0.65f), modifier = Modifier.align(Alignment.CenterStart).padding(start = 3.dp))
                                    androidx.compose.material3.Text(")", fontSize = 8.sp, color = p.text.copy(alpha = 0.65f), modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp))
                                }
                                3 -> {
                                    androidx.compose.material3.Text("✦", fontSize = 9.sp, color = p.accent, modifier = Modifier.align(Alignment.TopEnd).padding(3.dp))
                                    androidx.compose.material3.Text("✴", fontSize = 9.sp, color = p.accent, modifier = Modifier.align(Alignment.BottomStart).padding(3.dp))
                                }
                            }
                        }
                        androidx.compose.material3.Text(
                            "A",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = AppFonts.keyFontFamily,
                            color = p.text,
                        )
                    }
                }
                if (glideActive) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val path = Path().apply {
                            moveTo(size.width * 0.14f, size.height * 0.72f)
                            quadraticTo(size.width * 0.45f, size.height * 0.15f, size.width * 0.86f, size.height * 0.45f)
                        }
                        drawPath(path, p.accent, style = Stroke(width = 5f, cap = StrokeCap.Round))
                    }
                } else if (tapMode == 4) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = p.key,
                        border = BorderStroke(0.8.dp, p.text.copy(alpha = (p.borderAlpha * 0.6f).coerceAtLeast(0.18f))),
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp),
                    ) {
                        androidx.compose.material3.Text(
                            "2 3 4 …",
                            fontSize = 9.sp,
                            fontFamily = AppFonts.keyLabelFontFamily,
                            color = p.text,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    when {
                        glideActive -> "点击 + 滑行轨迹"
                        tapMode == 0 -> "上下拂动扩展"
                        tapMode == 1 -> "左右拂动扩展"
                        tapMode == 2 -> "十字四向轮盘"
                        tapMode == 3 -> "米字八向轮盘"
                        else -> "长按弹出气泡菜单"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = p.text,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when {
                        glideActive -> "手指划过字母串联成词，长按弹出扩展气泡"
                        tapMode == 0 -> "上划输入主符号，下划输入辅符号"
                        tapMode == 1 -> "支持左滑、右滑分别映射不同符号或动作"
                        tapMode == 2 -> "按住向四个正方向滑动选择扩展字符"
                        tapMode == 3 -> "按住向八个方位精确拂动选择扩展字符"
                        else -> "长按按键顶部悬浮条选词或符号，误触最少"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = p.text.copy(alpha = 0.75f),
                )
            }
        }
    }
}

/** 常规设置 › 键盘：按实际分体 / 加宽 / 主题圆角实时绘制的键盘轮廓。 */
@Composable
internal fun LiveKeyboardOutlineCard(split: Boolean, wideKeys: Boolean) {
    val p = rememberPreviewPalette()
    val r = (p.cornerDp * 0.55f).coerceAtLeast(3f).dp
    val borderStroke = if (p.borderAlpha > 0.01f) BorderStroke(0.8.dp, p.text.copy(alpha = p.borderAlpha * 0.7f)) else null
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (wideKeys) 6.dp else 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val topRows = listOf(listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"), listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"))
            topRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (split) 12.dp else 3.dp),
                ) {
                    if (split) {
                        val half = (row.size + 1) / 2
                        listOf(row.take(half), row.drop(half)).forEach { chunk ->
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                chunk.forEach { k ->
                                    Surface(shape = RoundedCornerShape(r), color = p.key, border = borderStroke, modifier = Modifier.weight(1f).height(20.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            androidx.compose.material3.Text(k, fontSize = 8.sp, color = p.text)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        row.forEach { k ->
                            Surface(shape = RoundedCornerShape(r), color = p.key, border = borderStroke, modifier = Modifier.weight(1f).height(20.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    androidx.compose.material3.Text(k, fontSize = 8.sp, color = p.text)
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (split) 12.dp else 4.dp)) {
                Surface(shape = RoundedCornerShape(r), color = p.special, border = borderStroke, modifier = Modifier.weight(1.2f).height(20.dp)) {
                    Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Text("123", fontSize = 8.sp, color = p.text) }
                }
                Surface(shape = RoundedCornerShape(r), color = p.key, border = borderStroke, modifier = Modifier.weight(3.8f).height(20.dp)) {
                    Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Text("空格", fontSize = 8.sp, color = p.text.copy(alpha = 0.7f)) }
                }
                Surface(shape = RoundedCornerShape(r), color = p.accent, modifier = Modifier.weight(1.4f).height(20.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        PreviewKeyCapContent(
                            label = "↵",
                            fg = accentForegroundFor(p.accent),
                            iconSize = 12.dp,
                            fontSizeSp = 9f,
                        )
                    }
                }
            }
        }
    }
}

/** 样式偏好 › 字体：真实展示当前主字体与 UI 字体渲染效果。 */
@Composable
internal fun LiveFontStyleCard(mainSpec: AppFonts.FontStyleSpec, modifier: Modifier = Modifier) {
    val p = rememberPreviewPalette()
    val sizeSp = (16f * mainSpec.sizeScale).coerceIn(11f, 26f).sp
    val weight = FontWeight(mainSpec.weight.coerceIn(100, 900))
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(8.dp), color = p.bar, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Text(
                        "你好",
                        fontFamily = AppFonts.candidateFontFamily,
                        fontSize = sizeSp,
                        fontWeight = weight,
                        color = p.accent,
                    )
                    androidx.compose.material3.Text(
                        "NyaIME",
                        fontFamily = AppFonts.keyFontFamily,
                        fontSize = sizeSp,
                        fontWeight = weight,
                        color = p.text.copy(alpha = mainSpec.alpha),
                    )
                    androidx.compose.material3.Text(
                        "123 Aa",
                        fontFamily = AppFonts.keyFontFamily,
                        fontSize = (13f * mainSpec.sizeScale).coerceIn(10f, 22f).sp,
                        fontWeight = weight,
                        color = p.text.copy(alpha = mainSpec.alpha * 0.8f),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("A", "中", "S", "1").forEach { lbl ->
                    Surface(
                        shape = RoundedCornerShape(p.cornerDp.dp),
                        color = p.key,
                        modifier = Modifier.weight(1f).height(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Text(
                                lbl,
                                fontFamily = AppFonts.keyFontFamily,
                                fontSize = sizeSp,
                                fontWeight = weight,
                                color = p.text.copy(alpha = mainSpec.alpha),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 样式偏好 › 按键：实时显示按键圆角、边框不透明度/颜色、炫光与动效效果。 */
@Composable
internal fun LiveKeyStyleCard(
    cornerRadiusDp: Float,
    borderOpacity: Float,
    borderColorMode: KeyBorderColorMode,
    glowEnabled: Boolean,
    animationEnabled: Boolean,
    gapLightEnabled: Boolean,
) {
    val p = rememberPreviewPalette()
    val borderColor = if (borderColorMode == KeyBorderColorMode.ACCENT) p.accent else p.text
    val effectiveRadius = KeyShapes.current.radius(cornerRadiusDp.dp)
    val keySpec = AppFonts.effectiveStyleSpec(AppFonts.FontTarget.KEY)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(
            if (gapLightEnabled) 1.5.dp else 1.dp,
            if (gapLightEnabled) p.accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Q", "W", "E", "↵").forEachIndexed { idx, k ->
                val active = idx == 1 && (glowEnabled || animationEnabled)
                val shape = RoundedCornerShape(effectiveRadius)
                val bgBrush = if (active && glowEnabled) {
                    Brush.radialGradient(listOf(p.accent.copy(alpha = 0.32f), p.key))
                } else null
                val boxBg = if (idx == 3) p.accent else p.key
                val keyFg = if (idx == 3) accentForegroundFor(p.accent) else p.text
                Box(
                    modifier = Modifier
                        .weight(if (idx == 3) 1.35f else 1f)
                        .height(42.dp)
                        .clip(shape)
                        .then(if (bgBrush != null) Modifier.background(bgBrush) else Modifier.background(boxBg))
                        .visualMaterial(VisualStyles.current, effectiveRadius)
                        .then(
                            if (borderOpacity > 0.005f) {
                                Modifier.border(1.2.dp, borderColor.copy(alpha = borderOpacity), shape)
                            } else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    PreviewKeyCapContent(
                        label = k,
                        fg = keyFg.copy(alpha = keySpec.alpha),
                        iconSize = (17f * keySpec.sizeScale).coerceIn(12f, 24f).dp,
                        fontSizeSp = (15f * keySpec.sizeScale).coerceIn(10f, 24f),
                        fontWeight = AppFonts.targetFontWeight(keySpec, if (active) FontWeight.Bold else FontWeight.Medium),
                        fontFamily = AppFonts.keyFontFamily,
                    )
                }
            }
        }
    }
}

/** 样式偏好 › 角标、轮盘、气泡：实时展示角标包裹方块、扇形/渐出拂动和气泡圆角。 */
@Composable
internal fun LiveCornerWheelBubbleCard(
    cornerOpacity: Float,
    fullWidthBox: Boolean,
    fullWidthBoxOpacity: Float,
    flickEffect: FlickVisualEffect,
    pressBubbleCornerDp: Float,
    cornerBadgeEnabled: Boolean = true,
    badgeStyle: SymbolBadgeStyle = SymbolBadgeStyle.DOT,
    badgePositions: Set<SymbolBadgePosition> = setOf(SymbolBadgePosition.BOTTOM_RIGHT),
    wheelOpacity: Float = 1.0f,
    bubbleOpacity: Float = 1.0f,
) {
    val p = rememberPreviewPalette()
    val cornerSpec = AppFonts.effectiveStyleSpec(AppFonts.FontTarget.CORNER)
    val keySpec = AppFonts.effectiveStyleSpec(AppFonts.FontTarget.KEY)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1. 键帽 + 角标 & 全角包裹方块
            Surface(
                shape = RoundedCornerShape(p.cornerDp.dp),
                color = p.key,
                modifier = Modifier.size(58.dp),
            ) {
                Box(Modifier.fillMaxWidth().padding(4.dp)) {
                    val cornerTextColor = p.text.copy(alpha = (cornerOpacity * cornerSpec.alpha).coerceIn(0f, 1f))
                    val cornerGlyphSp = (8.5f * cornerSpec.sizeScale).coerceIn(6.5f, 13f)
                    val cornerBoxSide = (cornerGlyphSp * 1.45f).coerceIn(11f, 18f).dp
                    val boxAlpha = (cornerTextColor.alpha * fullWidthBoxOpacity).coerceIn(0f, 1f)
                    if (cornerBadgeEnabled) {
                        val contentGlyphs = listOf("。", "(", "№", "*", "?", "!", "~", "§")
                        badgePositions.forEachIndexed { idx, pos ->
                            val align = pos.toAlignment()
                            when (badgeStyle) {
                                SymbolBadgeStyle.DOT -> Box(
                                    modifier = Modifier
                                        .align(align)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(cornerTextColor),
                                )
                                SymbolBadgeStyle.ELLIPSIS -> androidx.compose.material3.Text(
                                    "…",
                                    fontSize = 8.sp,
                                    color = cornerTextColor,
                                    modifier = Modifier.align(align),
                                )
                                SymbolBadgeStyle.CONTENT, SymbolBadgeStyle.CUSTOM -> {
                                    val glyph = contentGlyphs[idx % contentGlyphs.size]
                                    if (idx == 0 && fullWidthBox) {
                                        Box(
                                            modifier = Modifier
                                                .align(align)
                                                .size(cornerBoxSide)
                                                .border(0.7.dp, cornerTextColor.copy(alpha = boxAlpha), RoundedCornerShape(2.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            androidx.compose.material3.Text(
                                                glyph,
                                                fontSize = cornerGlyphSp.sp,
                                                lineHeight = cornerGlyphSp.sp,
                                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                                                fontFamily = AppFonts.keyLabelFontFamily,
                                                color = cornerTextColor,
                                            )
                                        }
                                    } else {
                                        androidx.compose.material3.Text(
                                            glyph,
                                            fontSize = cornerGlyphSp.sp,
                                            fontFamily = AppFonts.keyLabelFontFamily,
                                            color = cornerTextColor,
                                            modifier = Modifier.align(align),
                                        )
                                    }
                                }
                                SymbolBadgeStyle.NONE -> Unit
                            }
                        }
                    }
                    androidx.compose.material3.Text(
                        "K",
                        fontSize = (16f * keySpec.sizeScale).coerceIn(11f, 24f).sp,
                        fontWeight = AppFonts.targetFontWeight(keySpec, FontWeight.Bold),
                        fontFamily = AppFonts.keyFontFamily,
                        color = p.text.copy(alpha = keySpec.alpha),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            // 2. 拂动效果示意（无 / 扇形 / 渐出）
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    if (flickEffect == FlickVisualEffect.SECTOR) {
                        Canvas(modifier = Modifier.size(54.dp)) {
                            drawArc(
                                color = p.accent.copy(alpha = (0.28f * wheelOpacity).coerceIn(0f, 1f)),
                                startAngle = -135f,
                                sweepAngle = 90f,
                                useCenter = true,
                            )
                        }
                    } else if (flickEffect == FlickVisualEffect.CHAR_FADE) {
                        Surface(shape = CircleShape, color = p.accent.copy(alpha = (0.18f * wheelOpacity).coerceIn(0f, 1f)), modifier = Modifier.size(38.dp)) {}
                    }
                    androidx.compose.material3.Text("!", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.accent)
                }
                androidx.compose.material3.Text(flickEffect.label, fontSize = 10.sp, color = p.text.copy(alpha = 0.78f))
            }

            // 3. 长按气泡圆角预览
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(pressBubbleCornerDp.dp),
                    color = p.key.copy(alpha = (p.key.alpha * bubbleOpacity).coerceIn(0f, 1f)),
                    border = BorderStroke(0.8.dp, p.text.copy(alpha = (p.borderAlpha * 0.6f).coerceAtLeast(0.18f))),
                ) {
                    androidx.compose.material3.Text(
                        "① ② ③",
                        fontSize = 12.sp,
                        fontFamily = AppFonts.keyLabelFontFamily,
                        color = p.text,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                androidx.compose.material3.Text("气泡圆角 ${pressBubbleCornerDp.toInt()}dp", fontSize = 10.sp, color = p.text.copy(alpha = 0.78f))
            }
        }
    }
}

/** 样式偏好 › 候选栏：实时显示编码字体与候选字号效果。 */
@Composable
internal fun LiveCandidateBarStyleCard(candidateTextSizeSp: Float) {
    val p = rememberPreviewPalette()
    val composingSpec = AppFonts.effectiveStyleSpec(AppFonts.FontTarget.COMPOSING)
    val candidateSpec = AppFonts.effectiveStyleSpec(AppFonts.FontTarget.CANDIDATE)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.bar,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = p.key,
            ) {
                androidx.compose.material3.Text(
                    text = "ni'hao",
                    fontFamily = AppFonts.composingFontFamily,
                    fontSize = (12f * composingSpec.sizeScale).coerceIn(9f, 20f).sp,
                    fontWeight = AppFonts.targetFontWeight(composingSpec),
                    color = p.accent.copy(alpha = composingSpec.alpha),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("你好", "拟好", "泥嚎", "你").forEachIndexed { i, word ->
                    androidx.compose.material3.Text(
                        text = word,
                        fontFamily = AppFonts.candidateFontFamily,
                        fontSize = (candidateTextSizeSp * candidateSpec.sizeScale).coerceIn(12f, 28f).sp,
                        fontWeight = AppFonts.targetFontWeight(candidateSpec, if (i == 0) FontWeight.SemiBold else FontWeight.Normal),
                        color = (if (i == 0) p.accent else p.text).copy(alpha = candidateSpec.alpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
