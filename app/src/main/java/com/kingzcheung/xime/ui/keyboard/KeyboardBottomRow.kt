package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kingzcheung.xime.keyboard.QuickActionLayout
import com.kingzcheung.xime.keyboard.ToolbarAction
import com.kingzcheung.xime.speech.RecognitionState
import com.kingzcheung.xime.viewmodel.KeyboardUiState

/**
 * 下工具栏行：按钮和上工具栏同一套（[ToolbarActionButton]），
 * 按下、开启底色和玻璃字色处理完全一致；支持长按两秒原地拖动换位，或在行内排列编辑器中与上工具栏/菜单自由互拖。
 */
@Composable
internal fun KeyboardBottomButtonRow(
    actions: List<ToolbarAction>,
    visuals: CandidateBarVisuals,
    voiceAmplitude: Float,
    voiceState: RecognitionState,
    onReorder: ((List<String>) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val glass = LocalKeyboardInputPreferences.current.frostedGlass
    val glassEnabled = glass.enabled
    val themeSurface = com.kingzcheung.xime.ui.theme.LocalMaterialPalette.current?.surface
        ?: visuals.preeditBackgroundColor.takeUnless { it == Color.Unspecified || it.alpha == 0f }
        ?: if (visuals.isDarkTheme) Color(0xFF202020) else Color(0xFFF2F2F2)
    val themeKey = com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.key ?: themeSurface
    val shadowRadius = with(LocalDensity.current) { 1.dp.toPx() }
    val glassNormalized = glass.normalized()
    val panelOpacity = com.kingzcheung.xime.ui.theme.LocalSharedKeyboardBackdrop.current?.opacity
        ?: glassNormalized.backgroundOpacity
    val stripBoost = if (glassEnabled && !glass.lightPanelCustom) glassStripBoostAlpha(panelOpacity, glassNormalized.keyOpacity) else 0f
    val stripGlass = if (stripBoost > 0f)
        glass.copy(backgroundOpacity = maxOf(panelOpacity, glassNormalized.keyOpacity)) else glass
    val textSurface = remember(stripGlass, themeSurface, themeKey, shadowRadius, visuals.textColor, visuals.selectedTextColor, visuals.accentColor) {
        if (glassEnabled) resolveFrostedTextSurface(
            themeSurface, visuals.textColor, visuals.selectedTextColor, visuals.accentColor, stripGlass, themeKey, shadowRadius,
        ) else null
    }
    val protectedVisuals = visuals.withTextSurface(textSurface)
    val inlineEditor = LocalInlineQuickActionEditor.current
    Box(
        modifier
            .glassTextHalo(textSurface?.halo)
            .onGloballyPositioned { inlineEditor?.bottomArea = it.boundsInRoot() }
            .testTag("keyboard-bottom-row"),
        contentAlignment = Alignment.Center,
    ) {
        if (actions.isEmpty() && inlineEditor?.active == true) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .widthIn(min = 120.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(protectedVisuals.textColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("拖动到这里放入下工具栏", color = protectedVisuals.textColor.copy(alpha = 0.6f), fontSize = 11.sp)
            }
        } else {
            ReorderableToolbar(actions, protectedVisuals.accentColor, onReorder, Modifier.fillMaxWidth()) { action ->
                ToolbarActionButton(
                    action = action,
                    visuals = protectedVisuals,
                    tint = protectedVisuals.textColor,
                    amplitude = voiceAmplitude,
                    voiceState = voiceState,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 独立宿主函数，避免把下工具栏逻辑塞进 KeyboardView 大 lambda 增加寄存器压力。 */
@Composable
internal fun KeyboardBottomRowHost(
    state: KeyboardUiState,
    inlineEditor: InlineQuickActionEditor,
    actions: List<ToolbarAction>,
    candidateTextColor: Color,
    dividerColor: Color,
    accentColor: Color,
    candidateSelectedTextColor: Color,
    keyBgColor: Color,
    voiceAmplitudeState: androidx.compose.runtime.State<Float>,
    onUpdateQuickActions: ((QuickActionLayout) -> Unit)?,
    keyboardBgColor: Color,
    isShownForArrange: (String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val editingInline = inlineEditor.active
    val heightDp = if (state.bottomRowDp > 0) state.bottomRowDp else if (editingInline) BOTTOM_BUTTON_ROW_DP else 0
    if (heightDp <= 0) return
    val bottomLayout = QuickActionLayout(state.toolbarButtons, state.menuButtons, state.bottomButtons)
    val hiddenButtons = (state.bottomButtons).filterNot { it in QuickActionLayout.PINNED_IDS || isShownForArrange(it) }.toSet()
    val visuals = CandidateBarVisuals(
        backgroundColor = keyboardBgColor,
        textColor = candidateTextColor,
        dividerColor = dividerColor,
        accentColor = accentColor,
        selectedTextColor = candidateSelectedTextColor,
        isDarkTheme = state.isDarkTheme,
        preeditBackgroundColor = keyBgColor,
    )
    KeyboardBottomButtonRow(
        actions = actions,
        visuals = visuals,
        voiceAmplitude = voiceAmplitudeState.value,
        voiceState = state.voiceRecognitionState,
        onReorder = if (editingInline) null else onUpdateQuickActions?.let { save ->
            { ids: List<String> ->
                save(QuickActionLayout.restoreHidden(
                    QuickActionLayout(bottomLayout.toolbar, bottomLayout.menu, ids),
                    bottomLayout,
                    hiddenButtons,
                ))
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .zIndex(12f),
    )
}
