package com.kingzcheung.xime.ui.keyboard

import com.kingzcheung.xime.ui.theme.KeyShapes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.kingzcheung.xime.keyboard.KeyboardInputPage
import com.kingzcheung.xime.settings.CustomFunctionKey
import com.kingzcheung.xime.settings.KeySymbolConfigCodec
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.NumberPanelKind
import com.kingzcheung.xime.settings.NumberPanelLayout
import com.kingzcheung.xime.settings.NumberPanelLayouts
import com.kingzcheung.xime.util.SubcharHelper
import com.kingzcheung.xime.settings.InputProfile
import com.kingzcheung.xime.settings.LayoutKind

/** A keypad's number page inherits the text page's geometry settings. */
internal fun numberKeyboardSpacingSection(profile: InputProfile, ascii: Boolean): String = when {
    !ascii && profile.layout.kind == LayoutKind.KANA_KEYPAD -> "japanese_kana"
    !ascii && profile.layout.kind == LayoutKind.T9 -> "t9"
    else -> "number"
}

/**
 * 数字键盘九个数字从上到下的三排（11-22 群里有人问能不能改数字位置，作者答应加）。默认 1 2 3 在上，和现在一样；
 * 设置「数字位置」选「7 8 9 在上」时整块上下翻过来，同电脑键盘右边的小键盘。0、小数点、左栏和右栏都不动。
 */
internal fun numberPadRows(top789: Boolean): List<List<String>> = if (top789) NUMBER_PAD_ROWS_789 else NUMBER_PAD_ROWS

private val NUMBER_PAD_ROWS = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
private val NUMBER_PAD_ROWS_789 = NUMBER_PAD_ROWS.reversed()

/** Numeric keypad; slot one opens symbols, slot two returns to the original text mode. */
@Composable
fun NumberKeyboardLayout(
    onKeyPress: (String) -> Unit,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    bubbleBackgroundColor: Color = keyBackgroundColor,
    keyboardBackgroundColor: Color = Color.Transparent,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    keyCornerRadius: Dp = 8.dp,
    keySpacingX: Dp? = null,
    keySpacingY: Dp? = null,
    modifier: Modifier = Modifier,
    onKeyPressDown: ((String) -> Unit)? = null,
    isFloatingMode: Boolean = false,
    specialKeyTextColor: Color = Color.White,
    isJapaneseKana: Boolean = false,
    /** 回车键动作名（换行、发送、搜索等），与主键盘同一来源，决定回车键图标。 */
    enterKeyText: String = "确定",
) {
    val context = LocalContext.current
    val inputPrefs = LocalKeyboardInputPreferences.current
    KeysConfigHelper.configVersion.collectAsState().value
    val activePanel = remember(inputPrefs.activeNumberPanelId, NumberPanelLayouts.revision) {
        NumberPanelLayouts.resolveActive(context, inputPrefs.activeNumberPanelId)
    }
    if (isJapaneseKana && activePanel.kind != NumberPanelKind.GRID) {
        CompositionLocalProvider(LocalKeyboardPunctuation provides LocalKeyboardPunctuation.current?.copy(numberPanel = true)) {
            JapaneseKanaKeyboardLayout(
                onKanaAction = { if (it is JapaneseKanaAction.Input) onKeyPress(it.romaji) },
                onKeyPress = onKeyPress,
                keyBackgroundColor = keyBackgroundColor,
                keyTextColor = keyTextColor,
                specialKeyBackgroundColor = specialKeyBackgroundColor,
                specialKeyTextColor = specialKeyTextColor,
                keyboardBackgroundColor = keyboardBackgroundColor,
                modifier = modifier,
                onKeyPressDown = onKeyPressDown,
                shadowEnabled = shadowEnabled,
                shadowElevation = shadowElevation,
                shadowShapeRadius = shadowShapeRadius,
                keyCornerRadius = keyCornerRadius,
                keySpacingX = keySpacingX,
                keySpacingY = keySpacingY,
                isFloatingMode = isFloatingMode,
                numberMode = true,
                enterKeyText = enterKeyText,
            )
        }
        return
    }
    val scopeColumns = if (activePanel.kind == NumberPanelKind.GRID) {
        activePanel.rows.maxOfOrNull { row -> row.sumOf { activePanel.widthOf(it).toDouble() }.toFloat() }
            ?.coerceAtLeast(3f) ?: 5f
    } else {
        5f * 3f / 3.4f
    }
    KeyboardKeySpacingScope(modifier, columns = scopeColumns,
        policy = KeyVisualPolicy.T9, allowShrink = isFloatingMode, applyGutter = true,
        growthSpacing = keySpacingX?.value to keySpacingY?.value) { bodyModifier ->

    val swipeBubble = rememberSwipeBubbleController()
    var keyboardBounds by remember { mutableStateOf(Rect(0f, 0f, 0f, 0f)) }
    val liveKeyboardBounds = remember { LiveBounds() }
    val longPressMenuKeyboard: () -> Rect = remember(liveKeyboardBounds) { { liveKeyboardBounds.current(keyboardBounds, "keyboard") } }

    val isDarkTheme = keyTextColor == Color(0xFFE8EAED)


    fun processSwipeState(state: SwipeState, bounds: Rect) {
        // 按键和键盘都按这一刻的位置算，见 [LiveBounds]。
        val origin = liveKeyboardBounds.current(keyboardBounds, "keyboard")
        val newState = if (state.isSwipeDown && state.swipeText != null) {
            state.copy(charInfos = SubcharHelper.parseSwipeDownText(state.swipeText))
        } else state
        swipeBubble.update(
            newState,
            Rect(
                left = bounds.left - origin.left,
                top = bounds.top - origin.top,
                right = bounds.right - origin.left,
                bottom = bounds.bottom - origin.top
            )
        )
    }

    // 键缝动效的光层（默认关，关着时是 null）。
    val gapLight = rememberKeyGapLight()

    CompositionLocalProvider(LocalKeyCornerRadius provides keyCornerRadius, LocalLongPressMenuKeyboard provides longPressMenuKeyboard,
        LocalKeyGapLight provides gapLight,
        LocalKeyboardPunctuation provides LocalKeyboardPunctuation.current?.copy(numberPanel = true)) {
    Box(
        modifier = bodyModifier
            .onGloballyPositioned { coordinates ->
                keyboardBounds = coordinates.boundsInRoot()
                liveKeyboardBounds.coordinates = coordinates
            }
    ) {
        // 键缝动效的光层：最先画 = 在所有键帽底下，只从键缝里露出来。
        KeyGapLightLayer(gapLight, Modifier.matchParentSize())
        KeyboardSwipeBubbleOverlay(swipeBubble, bubbleBackgroundColor, keyTextColor, specialKeyTextColor, keyboardBounds.width)
        run {
            CompositionLocalProvider(
                LocalKeyVisualPadding provides PaddingValues(
                    horizontal = keySpacingX ?: 2.dp,
                    vertical = keySpacingY ?: 2.dp,
                )
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(bottom = KeyboardGridBottomMargin),
            ) {
                if (activePanel.kind == NumberPanelKind.GRID) {
                    CustomNumberGridRows(
                        panel = activePanel,
                        onKeyPress = onKeyPress,
                        keyBackgroundColor = keyBackgroundColor,
                        keyTextColor = keyTextColor,
                        specialKeyBackgroundColor = specialKeyBackgroundColor,
                        shadowEnabled = shadowEnabled,
                        shadowElevation = shadowElevation,
                        shadowShapeRadius = shadowShapeRadius,
                        onKeyPressDown = onKeyPressDown,
                        specialKeyTextColor = specialKeyTextColor,
                        enterKeyText = enterKeyText,
                        onSwipeStateChange = ::processSwipeState,
                    )
                } else {
                    NumberRows(
                        top789 = activePanel.kind == NumberPanelKind.CLASSIC_789,
                        onKeyPress = onKeyPress,
                        keyBackgroundColor = keyBackgroundColor,
                        keyTextColor = keyTextColor,
                        specialKeyBackgroundColor = specialKeyBackgroundColor,
                        shadowEnabled = shadowEnabled,
                        shadowElevation = shadowElevation,
                        shadowShapeRadius = shadowShapeRadius,
                        onKeyPressDown = onKeyPressDown,
                        specialKeyTextColor = specialKeyTextColor,
                        enterKeyText = enterKeyText,
                        onSwipeStateChange = ::processSwipeState,
                    )
                }
            }
            }
        }

    }
    }
    }
}

internal fun dispatchNumberToken(token: String, onKeyPress: (String) -> Unit) {
    if (token.isEmpty()) return
    val actionId = KeySymbolConfigCodec.actionIdOf(token)
        ?: CustomFunctionKey.fromToken(token)?.actionId
        ?: token
    onKeyPress(actionId)
}

@Composable
private fun NumberExtensibleKeyButton(
    keyText: String,
    onKeyPress: (String) -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onPress: (() -> Unit)? = null,
    defaultSwipeUp: String? = null,
    defaultSwipeUpKeepOnLongPress: Boolean = false,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    onSwipeStateChange: ((SwipeState, Rect) -> Unit)? = null,
) {
    val inputPrefs = LocalKeyboardInputPreferences.current
    val fourWay = inputPrefs.mainTapGestureMode.let {
        it == MainTapGestureMode.LEFT_RIGHT || it == MainTapGestureMode.CROSS || it == MainTapGestureMode.OCTA
    }
    val ext = KeysConfigHelper.resolveNumberPanelKeyExtension(keyText, fourWay)
    val effectiveUp = ext.up ?: defaultSwipeUp
    val effectiveDown = ext.down
    val effectiveLeft = ext.left
    val effectiveRight = ext.right
    val effectiveExtras = ext.extras
    val followSwipeDir = if (ext.up == null && defaultSwipeUp != null) !defaultSwipeUpKeepOnLongPress else true
    val keepOnLong = if (ext.up == null && defaultSwipeUp != null) defaultSwipeUpKeepOnLongPress else false
    SwipeableKeyButton(
        text = keyText,
        onClick = { onKeyPress(keyText) },
        backgroundColor = backgroundColor,
        textColor = textColor,
        modifier = modifier,
        onPress = onPress,
        swipeText = effectiveUp,
        symbolInputText = effectiveUp,
        swipeDownText = effectiveDown,
        swipeDownKeyLabel = effectiveDown,
        symbolInputDownText = effectiveDown,
        swipeLeftText = effectiveLeft,
        swipeRightText = effectiveRight,
        customLongPressSymbols = effectiveExtras,
        onSwipe = effectiveUp?.let { tok -> { emitted -> dispatchNumberToken(emitted.ifEmpty { tok }, onKeyPress) } },
        onSwipeDown = effectiveDown?.let { tok -> { emitted -> dispatchNumberToken(emitted.ifEmpty { tok }, onKeyPress) } },
        onSwipeLeft = effectiveLeft?.let { tok -> { dispatchNumberToken(tok, onKeyPress) } },
        onSwipeRight = effectiveRight?.let { tok -> { dispatchNumberToken(tok, onKeyPress) } },
        onLongPressSelect = { chosen -> dispatchNumberToken(chosen, onKeyPress) },
        onSwipeStateChange = onSwipeStateChange,
        followSymbolSwipeDirection = followSwipeDir,
        keepSymbolSwipeOnLongPress = keepOnLong,
        shadowEnabled = shadowEnabled,
        shadowElevation = shadowElevation,
        shadowShapeRadius = shadowShapeRadius,
        fontSize = fontSize,
    )
}

@Composable
private fun CustomNumberGridRows(
    panel: NumberPanelLayout,
    onKeyPress: (String) -> Unit,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    onKeyPressDown: ((String) -> Unit)? = null,
    onSwipeStateChange: ((SwipeState, Rect) -> Unit)? = null,
    specialKeyTextColor: Color = Color.White,
    enterKeyText: String = "确定",
) {
    val keyFontSize = androidx.compose.ui.unit.TextUnit.Unspecified
    val ctrlFontSize = androidx.compose.ui.unit.TextUnit.Unspecified
    Column(Modifier.fillMaxSize().testTag("custom-number-panel:${panel.id}")) {
        panel.rows.forEachIndexed { rowIdx, row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                row.forEachIndexed { colIdx, token ->
                    val weight = panel.widthOf(token)
                    when (token) {
                        CustomFunctionKey.DELETE.token -> SwipeableIconKeyButton(
                            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Backspace),
                            onClick = { onKeyPress("delete") },
                            backgroundColor = specialKeyBackgroundColor,
                            iconColor = specialKeyTextColor,
                            modifier = Modifier.weight(weight).fillMaxHeight().testTag("number-delete-key"),
                            swipeText = "清空",
                            onSwipe = { onKeyPress("clear_composition") },
                            onLongClick = { onKeyPress("delete") },
                            onPress = { onKeyPressDown?.invoke("delete") },
                            followSymbolSwipeDirection = true,
                            upFeedback = KeyFlickFeedback.DELETE,
                            swipeUpLabel = "上滑清空",
                            downFeedback = KeyFlickFeedback.UNDO,
                            swipeDownLabel = "下滑撤回",
                            onSwipeUp = { onKeyPress("clear_all") },
                            onSwipeDown = { onKeyPress("undo_clear") },
                            distanceDelete = true,
                            onSwipeStateChange = onSwipeStateChange,
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        CustomFunctionKey.SPACE.token -> SpaceKeyButton(
                            schemaName = "空格",
                            onClick = { onKeyPress("space") },
                            backgroundColor = keyBackgroundColor,
                            textColor = keyTextColor,
                            modifier = Modifier.weight(weight).fillMaxHeight(),
                            onPress = { onKeyPressDown?.invoke("space") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                            fontSize = ctrlFontSize,
                        )
                        CustomFunctionKey.ENTER.token -> ActionKeyButton(
                            text = enterKeyText,
                            onClick = { onKeyPress("enter") },
                            backgroundColor = specialKeyBackgroundColor,
                            textColor = specialKeyTextColor,
                            modifier = Modifier.weight(weight).fillMaxHeight(),
                            onPress = { onKeyPressDown?.invoke("enter") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                            fontSize = ctrlFontSize,
                        )
                        CustomFunctionKey.SYMBOL.token -> {
                            val emojiIconPreset = LocalKeyboardInputPreferences.current.emojiSymbolIconPreset
                            val symbolIcon = rememberVectorPainter(
                                com.kingzcheung.xime.keyboard.emojiSymbolIconForPreset(emojiIconPreset),
                            )
                            KeyButton(
                                text = "!@#",
                                icon = symbolIcon,
                                iconSizeDp = 22f,
                                fontSize = 16.sp,
                                onClick = { onKeyPress("symbol") },
                                onPress = { onKeyPressDown?.invoke("mode_change") },
                                backgroundColor = specialKeyBackgroundColor,
                                textColor = specialKeyTextColor,
                                modifier = Modifier.weight(weight).fillMaxHeight().testTag("number-symbol-key"),
                                shadowEnabled = shadowEnabled,
                                shadowElevation = shadowElevation,
                                shadowShapeRadius = shadowShapeRadius,
                            )
                        }
                        CustomFunctionKey.BACK.token -> KeyButton(
                            text = "返回",
                            fontSize = 16.sp,
                            onClick = { onKeyPress("abc") },
                            onPress = { onKeyPressDown?.invoke("mode_change") },
                            backgroundColor = specialKeyBackgroundColor,
                            textColor = specialKeyTextColor,
                            modifier = Modifier.weight(weight).fillMaxHeight().testTag("number-back-key"),
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        else -> {
                            val fn = CustomFunctionKey.fromToken(token)
                            if (fn != null) {
                                KeyButton(
                                    text = fn.label,
                                    onClick = { onKeyPress(fn.actionId) },
                                    backgroundColor = specialKeyBackgroundColor,
                                    textColor = specialKeyTextColor,
                                    modifier = Modifier.weight(weight).fillMaxHeight().testTag("number-fn:${fn.actionId}:$rowIdx:$colIdx"),
                                    onPress = { onKeyPressDown?.invoke(fn.actionId) },
                                    shadowEnabled = shadowEnabled,
                                    shadowElevation = shadowElevation,
                                    shadowShapeRadius = shadowShapeRadius,
                                    fontSize = ctrlFontSize,
                                )
                            } else {
                                NumberExtensibleKeyButton(
                                    keyText = token,
                                    onKeyPress = onKeyPress,
                                    backgroundColor = keyBackgroundColor,
                                    textColor = keyTextColor,
                                    modifier = Modifier.weight(weight).fillMaxHeight().testTag(
                                        when (token) {
                                            "0" -> "number-zero"
                                            "." -> "number-dot-key"
                                            "@" -> "number-at-key"
                                            else -> if (token.length == 1 && token[0] in '1'..'9') "number-digit:$token"
                                            else "number-key:$token"
                                        },
                                    ),
                                    onPress = { onKeyPressDown?.invoke(token) },
                                    defaultSwipeUp = if (token == ".") NUMBER_DOT_ALTERNATE else null,
                                    defaultSwipeUpKeepOnLongPress = token == "." && LocalKeyboardInputPreferences.current.bottomPunctuationSwipeUp,
                                    shadowEnabled = shadowEnabled,
                                    shadowElevation = shadowElevation,
                                    shadowShapeRadius = shadowShapeRadius,
                                    fontSize = keyFontSize,
                                    onSwipeStateChange = onSwipeStateChange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberRows(
    top789: Boolean,
    onKeyPress: (String) -> Unit,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    shadowEnabled: Boolean = true,
    shadowElevation: Dp = 1.dp,
    shadowShapeRadius: Dp = 8.dp,
    onKeyPressDown: ((String) -> Unit)? = null,
    onSwipeStateChange: ((SwipeState, Rect) -> Unit)? = null,
    compactMode: Boolean = false,
    specialKeyTextColor: Color = Color.White,
    enterKeyText: String = "确定",
) {
    val modeWeight = NineGridFrame.BOTTOM_MODE
    // 左栏符号和数字键同一个字号（用户 11-18：符号和按键字号不一样）。
    val symFontSize = if (compactMode) 16.sp else KeyboardKeyMetrics.LabelSize
    val keyFontSize = if (compactMode) 16.sp else androidx.compose.ui.unit.TextUnit.Unspecified
    val ctrlFontSize = if (compactMode) 12.sp else androidx.compose.ui.unit.TextUnit.Unspecified
    // 左栏符号可在「按键符号 → 数字侧栏」改（用户 11-09）；没改过仍是 + - * /。四格一屏，多出的上下滑，末尾一格「编辑」。
    val symbols = SideSymbolTarget.NUMBER.resolve(LocalKeyboardInputPreferences.current.symbolsFor(SideSymbolTarget.NUMBER))
    val digitRows = numberPadRows(top789)
    Column(Modifier.fillMaxSize()) {
        // Numeric navigation uses the operator-column width, independent of the text row.
        Row(Modifier.fillMaxWidth().weight(3f)) {
            NumberSymbolRail(symbols = symbols, onKeyPress = onKeyPress, onKeyPressDown = onKeyPressDown,
                backgroundColor = keyBackgroundColor, textColor = keyTextColor, fontSize = symFontSize,
                shadowEnabled = shadowEnabled, shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius,
                modifier = Modifier.weight(NineGridFrame.SIDE).fillMaxHeight().testTag("number-operators")
                    .padding(scaledKeyVisualPadding())
                    // 键缝动效：左栏不是键，按它不画；登记位置是为了线能绕着它走。
                    .then(keyGapLightSource(GapLightKind.NONE)))
            Column(Modifier.weight(NineGridFrame.MAIN).fillMaxHeight()) {
                digitRows.forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        row.forEach { key ->
                            NumberExtensibleKeyButton(
                                keyText = key,
                                onKeyPress = onKeyPress,
                                backgroundColor = keyBackgroundColor,
                                textColor = keyTextColor,
                                onPress = { onKeyPressDown?.invoke(key) },
                                modifier = Modifier.weight(1f).testTag("number-digit:$key"),
                                shadowEnabled = shadowEnabled,
                                shadowElevation = shadowElevation,
                                shadowShapeRadius = shadowShapeRadius,
                                fontSize = keyFontSize,
                                onSwipeStateChange = onSwipeStateChange,
                            )
                        }
                    }
                }
            }
            Column(Modifier.weight(NineGridFrame.ACTION).fillMaxHeight().testTag("number-actions")) {
                SwipeableIconKeyButton(
                    icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Backspace),
                    onClick = { onKeyPress("delete") }, backgroundColor = specialKeyBackgroundColor,
                    iconColor = specialKeyTextColor, modifier = Modifier.weight(1f).testTag("number-delete-key"),
                    swipeText = "清空", onSwipe = { onKeyPress("clear_composition") },
                    onLongClick = { onKeyPress("delete") }, onPress = { onKeyPressDown?.invoke("delete") },
                    followSymbolSwipeDirection = true,
                    upFeedback = KeyFlickFeedback.DELETE,
                    swipeUpLabel = "上滑清空", downFeedback = KeyFlickFeedback.UNDO, swipeDownLabel = "下滑撤回",
                    onSwipeUp = { onKeyPress("clear_all") }, onSwipeDown = { onKeyPress("undo_clear") },
                    distanceDelete = true,
                    onSwipeStateChange = onSwipeStateChange,
                    shadowEnabled = shadowEnabled, shadowElevation = shadowElevation,
                    shadowShapeRadius = shadowShapeRadius)
                SpaceKeyButton(schemaName = "空格", onClick = { onKeyPress("space") },
                    backgroundColor = keyBackgroundColor, textColor = keyTextColor,
                    modifier = Modifier.weight(1f), onPress = { onKeyPressDown?.invoke("space") },
                    shadowEnabled = shadowEnabled, shadowElevation = shadowElevation,
                    shadowShapeRadius = shadowShapeRadius, fontSize = ctrlFontSize)
                // 表情在工具栏里已有入口；这里放邮箱、@人常用的 @，和小数点一样是直接上屏的字符键。
                NumberExtensibleKeyButton(
                    keyText = "@",
                    onKeyPress = onKeyPress,
                    backgroundColor = keyBackgroundColor,
                    textColor = keyTextColor,
                    modifier = Modifier.weight(1f).testTag("number-at-key"),
                    onPress = { onKeyPressDown?.invoke("@") },
                    shadowEnabled = shadowEnabled,
                    shadowElevation = shadowElevation,
                    shadowShapeRadius = shadowShapeRadius,
                    fontSize = keyFontSize,
                    onSwipeStateChange = onSwipeStateChange,
                )
            }
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            for (slot in com.kingzcheung.xime.keyboard.modeSlotOrder(LocalKeyboardInputPreferences.current.swapModeKeys))
                KeyboardModeKey(slot = slot, page = KeyboardInputPage.NUMBERS,
                onKeyPress = onKeyPress, backgroundColor = specialKeyBackgroundColor,
                textColor = specialKeyTextColor, modifier = Modifier.weight(modeWeight),
                onKeyPressDown = onKeyPressDown, shadowEnabled = shadowEnabled,
                shadowElevation = shadowElevation, shadowShapeRadius = shadowShapeRadius)
            NumberExtensibleKeyButton(
                keyText = "0",
                onKeyPress = onKeyPress,
                backgroundColor = keyBackgroundColor,
                textColor = keyTextColor,
                modifier = Modifier.weight(NineGridFrame.MAIN - 2 * modeWeight).testTag("number-zero"),
                onPress = { onKeyPressDown?.invoke("0") },
                shadowEnabled = shadowEnabled,
                shadowElevation = shadowElevation,
                shadowShapeRadius = shadowShapeRadius,
                fontSize = keyFontSize,
                onSwipeStateChange = onSwipeStateChange,
            )
            // 点键上角标「:」（用户 11-09：IP 后面接端口 192.168.1.1:8080）。和空格两侧标点键同一个「底排标点固定上滑」：
            // 开着时上滑或长按输入，不随「反转上下滑方向」变成下滑（键在屏幕底边，往下滑不出去）。
            val bottomSwipeUp = LocalKeyboardInputPreferences.current.bottomPunctuationSwipeUp
            NumberExtensibleKeyButton(
                keyText = ".",
                onKeyPress = onKeyPress,
                backgroundColor = keyBackgroundColor,
                textColor = keyTextColor,
                modifier = Modifier.weight(NineGridFrame.ACTION).testTag("number-dot-key"),
                onPress = { onKeyPressDown?.invoke(".") },
                defaultSwipeUp = NUMBER_DOT_ALTERNATE,
                defaultSwipeUpKeepOnLongPress = bottomSwipeUp,
                shadowEnabled = shadowEnabled,
                shadowElevation = shadowElevation,
                shadowShapeRadius = shadowShapeRadius,
                fontSize = keyFontSize,
                onSwipeStateChange = onSwipeStateChange,
            )
            ActionKeyButton(text = enterKeyText, onClick = { onKeyPress("enter") },
                backgroundColor = specialKeyBackgroundColor, textColor = specialKeyTextColor,
                modifier = Modifier.weight(NineGridFrame.ACTION), onPress = { onKeyPressDown?.invoke("enter") },
                shadowEnabled = shadowEnabled, shadowElevation = shadowElevation,
                shadowShapeRadius = shadowShapeRadius, fontSize = ctrlFontSize)
        }
    }
}

/** 数字键盘点键的上角标：IP 地址后接端口用。 */
internal const val NUMBER_DOT_ALTERNATE = ":"

/**
 * 数字键盘左栏：整列一个键帽（圆角、阴影画在外框上，和九键左栏一样），一屏四格，
 * 多出的上下滑（右缘滚动条滑动时出现），末尾一格「编辑」打开「按键符号 → 数字侧栏」。
 */
@Composable
private fun NumberSymbolRail(
    symbols: List<String>,
    onKeyPress: (String) -> Unit,
    onKeyPressDown: ((String) -> Unit)?,
    backgroundColor: Color,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    shadowEnabled: Boolean,
    shadowElevation: Dp,
    shadowShapeRadius: Dp,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val frostedGlass = LocalKeyboardInputPreferences.current.frostedGlass
    val shapes = KeyShapes.current
    val shadowModifier = remember(shadowEnabled, shadowElevation, shadowShapeRadius, shapes, density, backgroundColor, frostedGlass.enabled) {
        if (shadowEnabled && !frostedGlass.enabled) {
            val offsetPx = with(density) { shadowElevation.toPx() }
            val cornerPx = with(density) { shapes.radius(shadowShapeRadius).toPx() }
            val color = crispShadowColor(backgroundColor)
            Modifier.drawBehind {
                drawRoundRect(color = color, topLeft = Offset(0f, offsetPx), size = size, cornerRadius = CornerRadius(cornerPx))
            }
        } else Modifier
    }
    BoxWithConstraints(modifier
        .then(shadowModifier)
        .clip(RoundedCornerShape(LocalKeyCornerRadius.current))
        .background(frostedKeyColor(backgroundColor, textColor, frostedGlass))) {
        val rowHeight = maxHeight / NineGridFrame.SIDE_VISIBLE_SLOTS
        val railState = rememberLazyListState()
        LazyColumn(state = railState, modifier = Modifier.fillMaxSize().testTag("number-symbol-rail")
            .railScrollIndicator(railState, textColor.copy(alpha = 0.35f))) {
            itemsIndexed(symbols) { index, symbol ->
                NumberSymbolKey(text = symbol, onClick = { onKeyPress(symbol) },
                    onPress = { onKeyPressDown?.invoke(symbol) }, backgroundColor = backgroundColor,
                    textColor = textColor, fontSize = fontSize,
                    modifier = Modifier.fillMaxWidth().height(rowHeight).testTag("number-symbol:$index"))
            }
            item(key = "edit") {
                SideRailEditItem(SideSymbolTarget.NUMBER, textColor, backgroundColor,
                    iconSize = (fontSize.value * 1.1f).dp, onPress = { onKeyPressDown?.invoke("edit") },
                    modifier = Modifier.fillMaxWidth().height(rowHeight).testTag("number-symbols-edit"))
            }
        }
    }
}

/** 左栏里的一格：底色由整列画，这里只画按下态和字。 */
@Composable
private fun NumberSymbolKey(
    text: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onPress: (() -> Unit)? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = KeyboardKeyMetrics.LabelSize,
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnPress by rememberUpdatedState(onPress)
    // 和字母键一样松手也给「按键抬起震动」（用户 11-23：九键抬起震动无效）。
    val currentOnRelease by rememberUpdatedState(keyReleaseOrShared(null, onPress != null))
    val density = LocalDensity.current
    val frostedGlass = LocalKeyboardInputPreferences.current.frostedGlass
    BoxWithConstraints(
        modifier = modifier
            .background(if (isPressed) frostedKeyColor(backgroundColor, textColor, frostedGlass,
                legacyStateColor = backgroundColor.copy(alpha = 0.7f), pressed = true) else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    isPressed = true
                    currentOnPress?.invoke()
                    tryAwaitRelease()
                    isPressed = false
                    currentOnRelease?.invoke()
                }, onTap = { currentOnClick() })
            }, contentAlignment = Alignment.Center
    ) {
        val fittedSize = keyLabelSizeSp(text, fontSize.value, maxWidth.value, maxHeight.value - 4f, density.fontScale,
            LocalKeyboardInputPreferences.current.keyTextScale)
        Text(
            text = punctuationKeyLabel(text),
            color = textColor,
            fontSize = fittedSize.sp,
            lineHeight = (fittedSize * 1.2f).sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 2.dp),
            fontFamily = AppFonts.keyFontFamily
        )
    }
}
