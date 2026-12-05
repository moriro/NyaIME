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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.CandidateBarLayoutConfig
import com.kingzcheung.xime.settings.CandidateBarSlot
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.AppFonts
import com.kingzcheung.xime.ui.keyboard.FlickVisualEffect
import com.kingzcheung.xime.ui.keyboard.KeyBorderColorMode
import com.kingzcheung.xime.ui.keyboard.SymbolBadgePosition
import com.kingzcheung.xime.ui.keyboard.SymbolBadgeStyle
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.theme.KeyboardColorScheme
import com.kingzcheung.xime.ui.theme.KeyboardThemes

@Composable
private fun rememberPreviewPalette(): PreviewPalette {
    val context = androidx.compose.ui.platform.LocalContext.current
    val schemeId = SettingsPreferences.getKeyboardTheme(context)
    val darkMode = SettingsPreferences.getDarkMode(context)
    val dark = when (darkMode) {
        1 -> true
        0 -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = KeyboardThemes.getThemeById(schemeId)
    val inputPrefs = rememberKeyboardInputPreferences()
    return PreviewPalette(
        bg = if (dark) scheme.keyboardBgDark else scheme.keyboardBgLight,
        key = if (dark) scheme.keyBgDark else scheme.keyBgLight,
        special = if (dark) scheme.specialKeyDark else scheme.specialKeyLight,
        accent = if (dark) scheme.accentDark else scheme.accentLight,
        text = if (dark) scheme.keyTextColorDark else scheme.keyTextColorLight,
        bar = if (dark) scheme.candidateBarBgDark else scheme.candidateBarBgLight,
        cornerDp = inputPrefs.keyCornerRadiusDp.coerceIn(0f, 16f),
        borderAlpha = inputPrefs.keyBorderOpacity,
        scheme = scheme,
        dark = dark,
    )
}

private data class PreviewPalette(
    val bg: Color,
    val key: Color,
    val special: Color,
    val accent: Color,
    val text: Color,
    val bar: Color,
    val cornerDp: Float,
    val borderAlpha: Float,
    val scheme: KeyboardColorScheme,
    val dark: Boolean,
)

/** 语言方案 › 主面板：真实的微缩键帽键盘卡片。 */
@Composable
internal fun LiveMainPanelCard(
    title: String,
    subtitle: String,
    rows: List<List<String>>,
    onClick: () -> Unit,
) {
    val p = rememberPreviewPalette()
    val borderStroke = if (p.borderAlpha > 0.01f) BorderStroke(0.6.dp, p.text.copy(alpha = p.borderAlpha * 0.6f)) else null
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier
            .width(152.dp)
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
                                val isFn = label in setOf("⇧", "⌫", "123", "␣", "↵")
                                Surface(
                                    shape = RoundedCornerShape((p.cornerDp * 0.45f).coerceAtLeast(2f).dp),
                                    color = if (label == "↵") p.accent else if (isFn) p.special else p.key,
                                    border = borderStroke,
                                    modifier = Modifier
                                        .weight(if (label == "␣") 2.6f else if (isFn) 1.25f else 1f)
                                        .height(14.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        androidx.compose.material3.Text(
                                            text = label,
                                            fontSize = 6.5.sp,
                                            color = if (label == "↵") Color.White else p.text,
                                            maxLines = 1,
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
                        androidx.compose.material3.Text("A", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text)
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
                        color = p.accent,
                        modifier = Modifier.align(Alignment.TopCenter).offset(y = (-6).dp),
                    ) {
                        androidx.compose.material3.Text(
                            "! @ #",
                            fontSize = 9.sp,
                            color = Color.White,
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
                    Box(contentAlignment = Alignment.Center) { androidx.compose.material3.Text("↵", fontSize = 9.sp, color = Color.White) }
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
                val shape = RoundedCornerShape(cornerRadiusDp.dp)
                val bgBrush = if (active && glowEnabled) {
                    Brush.radialGradient(listOf(p.accent.copy(alpha = 0.32f), p.key))
                } else null
                val boxBg = if (idx == 3) p.accent else p.key
                Box(
                    modifier = Modifier
                        .weight(if (idx == 3) 1.35f else 1f)
                        .height(42.dp)
                        .clip(shape)
                        .then(if (bgBrush != null) Modifier.background(bgBrush) else Modifier.background(boxBg))
                        .then(
                            if (borderOpacity > 0.005f) {
                                Modifier.border(1.2.dp, borderColor.copy(alpha = borderOpacity), shape)
                            } else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Text(
                        text = k,
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (idx == 3) Color.White else p.text,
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
) {
    val p = rememberPreviewPalette()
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
                    val cornerBoxMod = if (fullWidthBox) {
                        Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(p.accent.copy(alpha = (fullWidthBoxOpacity * 0.25f).coerceIn(0.08f, 0.55f)))
                            .border(0.6.dp, p.accent.copy(alpha = fullWidthBoxOpacity), RoundedCornerShape(3.dp))
                            .padding(horizontal = 3.dp)
                    } else Modifier
                    androidx.compose.material3.Text(
                        "。",
                        fontSize = 9.sp,
                        color = p.text.copy(alpha = cornerOpacity),
                        modifier = Modifier.align(Alignment.TopEnd).then(cornerBoxMod),
                    )
                    androidx.compose.material3.Text("K", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.align(Alignment.Center))
                    androidx.compose.material3.Text("(", fontSize = 8.sp, color = p.text.copy(alpha = cornerOpacity), modifier = Modifier.align(Alignment.BottomStart))
                }
            }

            // 2. 拂动效果示意（无 / 扇形 / 渐出）
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    if (flickEffect == FlickVisualEffect.SECTOR) {
                        Canvas(modifier = Modifier.size(54.dp)) {
                            drawArc(
                                color = p.accent.copy(alpha = 0.28f),
                                startAngle = -135f,
                                sweepAngle = 90f,
                                useCenter = true,
                            )
                        }
                    } else if (flickEffect == FlickVisualEffect.CHAR_FADE) {
                        Surface(shape = CircleShape, color = p.accent.copy(alpha = 0.18f), modifier = Modifier.size(38.dp)) {}
                    }
                    androidx.compose.material3.Text("!", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.accent)
                }
                androidx.compose.material3.Text(flickEffect.label, fontSize = 10.sp, color = p.text.copy(alpha = 0.78f))
            }

            // 3. 长按气泡圆角预览
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(pressBubbleCornerDp.dp),
                    color = p.accent,
                ) {
                    androidx.compose.material3.Text(
                        "① ② ③",
                        fontSize = 12.sp,
                        color = Color.White,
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
                    fontFamily = AppFonts.commentFontFamily,
                    fontSize = 12.sp,
                    color = p.accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("你好", "拟好", "泥嚎", "你").forEachIndexed { i, word ->
                    androidx.compose.material3.Text(
                        text = word,
                        fontFamily = AppFonts.candidateFontFamily,
                        fontSize = candidateTextSizeSp.coerceIn(14f, 24f).sp,
                        fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (i == 0) p.accent else p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
