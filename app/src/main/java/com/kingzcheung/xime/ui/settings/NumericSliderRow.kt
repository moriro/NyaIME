package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.AppFonts
import kotlin.math.abs
import kotlin.math.round

/**
 * 带直接数值输入框与左侧默认复位图标的通用滑块行：
 * - 右侧提供收窄的等宽数值输入框（支持直接键入数值并自动按区间与步长吸附）；
 * - 输入框左侧提供「恢复默认」图标按钮（当传入 [defaultValue] 时启用）；
 * - 拖动滑块时实时更新，松手或输入框确认后回调 [onValueChangeFinished]。
 */
@Composable
internal fun NumericSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    unit: String = "",
    step: Float = 1f,
    decimals: Int = 0,
    enabled: Boolean = true,
    steps: Int = run {
        if (step <= 0f) 0
        else (round((valueRange.endInclusive - valueRange.start) / step).toInt() - 1).coerceIn(0, 200)
    },
    displayScale: Float = 1f,
    defaultValue: Float? = null,
    sliderTag: String? = null,
    onValueChangeFinished: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    fun formatDisplay(v: Float): String {
        val scaled = v * displayScale
        return if (decimals <= 0) round(scaled).toInt().toString()
        else "%.${decimals}f".format(scaled).trimEnd('0').trimEnd('.')
    }
    var text by remember { mutableStateOf(formatDisplay(value)) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(value, focused) {
        if (!focused) text = formatDisplay(value)
    }

    fun commitText() {
        val parsed = text.trim().toFloatOrNull()
        if (parsed != null && parsed.isFinite() && displayScale != 0f) {
            val raw = (parsed / displayScale).coerceIn(valueRange.start, valueRange.endInclusive)
            val snapped = if (step > 0f) {
                (valueRange.start + round((raw - valueRange.start) / step) * step)
                    .coerceIn(valueRange.start, valueRange.endInclusive)
            } else raw
            onValueChange(snapped)
            onValueChangeFinished?.invoke()
            text = formatDisplay(snapped)
        } else {
            text = formatDisplay(value)
        }
    }

    val isModified = defaultValue != null && abs(value - defaultValue) > maxOf(step * 0.25f, 1e-4f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailingAction?.invoke()
            if (defaultValue != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = enabled && isModified,
                            role = Role.Button,
                            onClick = {
                                val target = defaultValue.coerceIn(valueRange.start, valueRange.endInclusive)
                                onValueChange(target)
                                onValueChangeFinished?.invoke()
                                text = formatDisplay(target)
                            },
                        )
                        .then(if (sliderTag != null) Modifier.testTag("$sliderTag-reset") else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = "恢复默认",
                        modifier = Modifier.size(17.dp),
                        tint = if (enabled && isModified) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(
                    width = if (focused) 1.5.dp else 1.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicTextField(
                        value = text,
                        onValueChange = { next ->
                            if (next.length <= 6 && next.all { it.isDigit() || (decimals > 0 && it == '.') }) {
                                text = next
                            }
                        },
                        enabled = enabled,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = MaterialTheme.typography.bodySmall.fontSize,
                            fontFamily = AppFonts.codeFontFamily,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.End,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (decimals > 0) KeyboardType.Decimal else KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            commitText()
                            focusManager.clearFocus()
                        }),
                        modifier = Modifier
                            .widthIn(min = 24.dp, max = 38.dp)
                            .onFocusChanged { state ->
                                val wasFocused = focused
                                focused = state.isFocused
                                if (wasFocused && !state.isFocused) commitText()
                            },
                    )
                    if (unit.isNotEmpty()) {
                        Spacer(Modifier.width(2.dp))
                        Text(
                            unit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { raw ->
                val snapped = if (step > 0f) {
                    (valueRange.start + round((raw - valueRange.start) / step) * step)
                        .coerceIn(valueRange.start, valueRange.endInclusive)
                } else raw
                onValueChange(snapped)
            },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = if (steps in 1..40) steps else 0,
            enabled = enabled,
            modifier = if (sliderTag != null) Modifier.fillMaxWidth().testTag(sliderTag) else Modifier.fillMaxWidth(),
        )
    }
}
