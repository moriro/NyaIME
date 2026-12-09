package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.keyboard.CtrlShortcuts
import com.kingzcheung.xime.settings.FrostedGlassConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 符号键按住当 Ctrl / 123 数字面板键按住当 Alt；轻点直接打开对应面板。
 */
internal fun Modifier.modifierHoldKeyGesture(
    targets: ShiftSlideTargets,
    holdMillis: Long,
    isAlt: Boolean,
    latchOnHold: Boolean = false,
    onPressDown: () -> Unit,
    onOpenPanel: () -> Unit,
    onShortcut: (Char) -> Unit,
    onPressedChange: (Boolean) -> Unit,
): Modifier = composed {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val dragSpace = LocalKeyDragSpace.current
    val hold by rememberUpdatedState(holdMillis)
    val enableLatch by rememberUpdatedState(latchOnHold)
    val down by rememberUpdatedState(onPressDown)
    val open by rememberUpdatedState(onOpenPanel)
    val shortcut by rememberUpdatedState(onShortcut)
    val pressed by rememberUpdatedState(onPressedChange)
    val scope = rememberCoroutineScope()
    onGloballyPositioned { bounds = Rect(dragSpace.point(it), it.size.toSize()) }.pointerInput(targets, isAlt) {
        awaitEachGesture {
            // 先于键帽自己的手势拿到按下（Initial），键帽只负责画。
            val first = awaitFirstDown(pass = PointerEventPass.Initial)
            first.consume()
            pressed(true)
            down()
            val wasLatched = if (isAlt) targets.altLatched else targets.ctrlLatched
            if (isAlt) targets.beginAlt { shortcut(it) } else targets.beginCtrl { shortcut(it) }
            val faces = scope.launch {
                delay(hold)
                if (isAlt) targets.showAltFaces() else targets.showCtrlFaces()
            }
            var dragged = false
            var tap = false
            var cancelLatch = false
            var shouldLatch = false
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == first.id } ?: break
                    change.consume()
                    val pointer = bounds.topLeft + change.position
                    dragged = dragged || !bounds.contains(pointer) ||
                        (change.position - first.position).getDistance() > viewConfiguration.touchSlop
                    val target = if (dragged) targets.move(bounds, pointer) else null
                    if (!change.pressed) {
                        if (dragged) {
                            target?.ctrl?.let { shortcut(it) }
                            if (wasLatched) cancelLatch = true
                        } else {
                            val used = if (isAlt) targets.altUsed else targets.ctrlUsed
                            val elapsed = change.uptimeMillis - first.uptimeMillis
                            if (wasLatched && !used) {
                                cancelLatch = true
                            } else if (!used && elapsed >= hold && enableLatch) {
                                shouldLatch = true
                            } else {
                                tap = !used && elapsed < hold
                            }
                        }
                        break
                    }
                }
            } finally {
                faces.cancel()
                when {
                    cancelLatch -> if (isAlt) targets.clearAltLatch() else targets.clearCtrlLatch()
                    shouldLatch -> if (isAlt) targets.latchAlt(shortcut) else targets.latchCtrl(shortcut)
                }
                targets.finish()
                pressed(false)
            }
            if (tap) open()
        }
    }
}

/** 快捷键键面渐变出来的时长；松手不渐变，立刻换回字母。 */
internal const val CTRL_FACE_FADE_MS = 250

/**
 * Ctrl 键面：中间写用途，左上角小字母（九键写数字，[cornerLabel]）；没有常用用途的字母只淡淡写字母，
 * 拖上去照样发 Ctrl+字母。
 */
@Composable
internal fun BoxScope.CtrlShortcutFace(
    letter: Char,
    textColor: Color,
    frostedGlass: FrostedGlassConfig,
    labelSp: Float,
    hintSize: TextUnit,
    hintsVisible: Boolean,
    keyWidthDp: Float,
    fontFamily: FontFamily?,
    cornerLabel: String = letter.uppercase(),
    isAlt: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale
    if (isAlt) {
        val altLabel = "Alt+${letter.uppercase()}"
        val altSp = minOf(labelSp * 0.56f, keyWidthDp * 0.34f / fontScale)
        Text(altLabel, Modifier.align(Alignment.Center), color = textColor, fontSize = altSp.sp,
            lineHeight = (altSp * 1.2f).sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
        if (hintsVisible) Text(cornerLabel, Modifier.align(Alignment.TopStart).padding(start = 5.dp, top = 2.dp),
            color = keyHintColor(textColor, frostedGlass, 0.6f), fontSize = hintSize,
            lineHeight = (hintSize.value * 1.2f).sp, maxLines = 1, fontFamily = fontFamily)
        return
    }
    val action = CtrlShortcuts.label(letter)
    if (action == null) {
        Text(letter.uppercase(), Modifier.align(Alignment.Center), color = keyHintColor(textColor, frostedGlass, 0.45f),
            fontSize = labelSp.sp, maxLines = 1, textAlign = TextAlign.Center, fontFamily = fontFamily)
        return
    }
    // 两个汉字占两倍字号宽，留出键帽左右的边。
    val actionSp = minOf(labelSp * 0.62f, keyWidthDp * 0.4f / fontScale)
    Text(action, Modifier.align(Alignment.Center), color = textColor, fontSize = actionSp.sp,
        lineHeight = (actionSp * 1.2f).sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
    if (hintsVisible) Text(cornerLabel, Modifier.align(Alignment.TopStart).padding(start = 5.dp, top = 2.dp),
        color = keyHintColor(textColor, frostedGlass, 0.6f), fontSize = hintSize,
        lineHeight = (hintSize.value * 1.2f).sp, maxLines = 1, fontFamily = fontFamily)
}

/** [KeyboardModeKey] 里的符号键：按住当 Ctrl。 */
@Composable
internal fun CtrlSymbolKeyButton(
    text: String,
    targets: ShiftSlideTargets,
    holdMillis: Long,
    onOpenSymbols: () -> Unit,
    onShortcut: (Char) -> Unit,
    onPressDown: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier,
    shadowEnabled: Boolean,
    shadowElevation: androidx.compose.ui.unit.Dp,
    shadowShapeRadius: androidx.compose.ui.unit.Dp,
    latchOnHold: Boolean = LocalKeyboardInputPreferences.current.longPressModifierLatch,
) {
    var pressed by remember { mutableStateOf(false) }
    // 键帽的 KeyButton 不接手势（由 modifierHoldKeyGesture 接），松手的「按键抬起震动」在这里给（用户 11-23）。
    val release by rememberUpdatedState(keyReleaseOrShared(null, hasPressFeedback = true))
    val showCtrlText = targets.ctrlFaces || targets.ctrlLatched
    val emojiIconPreset = LocalKeyboardInputPreferences.current.emojiSymbolIconPreset
    val iconPainter = if (!showCtrlText && text == "!@#") {
        androidx.compose.ui.graphics.vector.rememberVectorPainter(com.kingzcheung.xime.keyboard.emojiSymbolIconForPreset(emojiIconPreset))
    } else null
    KeyButton(
        text = if (showCtrlText) "Ctrl" else text,
        icon = iconPainter,
        iconSizeDp = 22f,
        fontSize = 16.sp,
        onClick = {},
        backgroundColor = backgroundColor,
        textColor = textColor,
        isHighlighted = targets.ctrlLatched,
        modifier = modifier
            .then(if (iconPainter != null) Modifier.semantics { this.text = androidx.compose.ui.text.AnnotatedString(text) } else Modifier)
            .modifierHoldKeyGesture(targets, holdMillis, isAlt = false, latchOnHold = latchOnHold, onPressDown, onOpenSymbols, onShortcut,
                onPressedChange = { pressed = it; if (!it) release?.invoke() }),
        shadowEnabled = shadowEnabled,
        shadowElevation = shadowElevation,
        shadowShapeRadius = shadowShapeRadius,
        externalPressed = pressed || targets.ctrlLatched,
    )
}

/** [KeyboardModeKey] 里的 123 数字面板键：按住当 Alt。 */
@Composable
internal fun AltNumberKeyButton(
    text: String,
    targets: ShiftSlideTargets,
    holdMillis: Long,
    onOpenNumbers: () -> Unit,
    onShortcut: (Char) -> Unit,
    onPressDown: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier,
    shadowEnabled: Boolean,
    shadowElevation: androidx.compose.ui.unit.Dp,
    shadowShapeRadius: androidx.compose.ui.unit.Dp,
    latchOnHold: Boolean = LocalKeyboardInputPreferences.current.longPressModifierLatch,
) {
    var pressed by remember { mutableStateOf(false) }
    val release by rememberUpdatedState(keyReleaseOrShared(null, hasPressFeedback = true))
    KeyButton(
        text = if (targets.altFaces || targets.altLatched) "Alt" else text,
        fontSize = 16.sp,
        onClick = {},
        backgroundColor = backgroundColor,
        textColor = textColor,
        isHighlighted = targets.altLatched,
        modifier = modifier.modifierHoldKeyGesture(targets, holdMillis, isAlt = true, latchOnHold = latchOnHold, onPressDown, onOpenNumbers, onShortcut,
            onPressedChange = { pressed = it; if (!it) release?.invoke() }),
        shadowEnabled = shadowEnabled,
        shadowElevation = shadowElevation,
        shadowShapeRadius = shadowShapeRadius,
        externalPressed = pressed || targets.altLatched,
    )
}
