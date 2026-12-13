package com.kingzcheung.xime.ui.keyboard

import com.kingzcheung.xime.keyboard.QuickActionLayout
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.ui.theme.visualMaterial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.WidthFull
import androidx.compose.material.icons.twotone.WidthNormal
import androidx.compose.material.icons.twotone.BrightnessAuto
import androidx.compose.material.icons.twotone.DarkMode
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.LightMode
import androidx.compose.material.icons.twotone.Padding
import androidx.compose.material.icons.twotone.Quickreply
import androidx.compose.material.icons.twotone.Rotate90DegreesCcw
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.SettingsOverscan
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.Mic
import androidx.compose.material.icons.twotone.Storage
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import com.kingzcheung.xime.ui.settings.SettingsRoutes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.luminance
import com.kingzcheung.xime.keyboard.ToolbarAction
import com.kingzcheung.xime.keyboard.ToolbarButton
import com.kingzcheung.xime.keyboard.ToolbarButtonItem
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.viewmodel.SchemaSwitchUiState

internal fun menuAppearanceLabel(mode: Int): String = when (mode) {
    0 -> "浅色模式"
    1 -> "深色模式"
    else -> "跟随系统"
}

data class MenuItem(
    val icon: Painter? = null,
    val label: String,
    val action: () -> Unit,
    val textIcon: String? = null,
    val currentState: String? = null,
    val id: String = label,
    /** 非空即开关项：开启时反色填充。 */
    val selected: Boolean? = null,
    val toolbarItem: ToolbarButtonItem? = null,
    /** 长按打开设置里的对应项；没有对应设置时为 null，长按不响应。 */
    val onLongClick: (() -> Unit)? = null,
    val hidden: Boolean = false,
    val enabled: Boolean = true,
)

data class MenuBarState(
    val isVisible: Boolean,
    val isDarkTheme: Boolean,
    val darkMode: Int = 2,
    val backgroundColor: Color,
    val keyBgColor: Color = Color.White,
    val keyTextColor: Color = Color(0xFF202124),
    val isFloatingMode: Boolean = false,
    val schemaSwitches: List<SchemaSwitchUiState> = emptyList(),
    /** 英文（ASCII）模式下标点固定半角，全角／半角入口不适用。 */
    val isAsciiMode: Boolean = false,
    val languageCode: String = "",
)

/** 菜单与工具栏共用一组快捷入口；开关项开启时反色填充，点一下即切换且菜单保持打开。 */
@Composable
fun MenuBar(
    state: MenuBarState,
    actions: List<ToolbarAction>,
    modifier: Modifier = Modifier,
    hiddenActions: List<ToolbarAction> = emptyList(),
    onInstallMore: (() -> Unit)? = null,
) {
    if (!state.isVisible) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val textColor = state.keyTextColor
    val configuration = LocalConfiguration.current
    val isLandscape = !state.isFloatingMode && configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val inlineEditor = LocalInlineQuickActionEditor.current
    val editing = inlineEditor?.active == true
    var menuRows by remember { mutableIntStateOf(com.kingzcheung.xime.settings.SettingsPreferences.getMenuGridRows(context)) }
    var menuCols by remember { mutableIntStateOf(com.kingzcheung.xime.settings.SettingsPreferences.getMenuGridCols(context)) }
    var showTitles by remember { mutableStateOf(com.kingzcheung.xime.settings.SettingsPreferences.isMenuShowTitles(context)) }
    fun toMenuItem(action: ToolbarAction, hidden: Boolean): MenuItem {
        val toggle = (action.item as? ToolbarButtonItem.Builtin)?.button in ToolbarButton.TOGGLES
        return MenuItem(
            label = action.item.stateLabel(action.active, state.languageCode),
            action = action.onClick,
            id = action.item.id,
            currentState = if (toggle) (if (action.active) "已开启" else "已关闭") else null,
            selected = if (toggle) action.active else null,
            toolbarItem = action.item,
            onLongClick = action.onLongClick,
            hidden = hidden,
            enabled = action.enabled,
        )
    }
    val visibleMenuItems = actions.map { toMenuItem(it, hidden = false) } +
        if (actions.isEmpty() && editing) listOf(MenuItem(label = "拖动到这里", id = "#empty-menu", action = {})) else emptyList()
    val hiddenMenuItems = if (editing) hiddenActions.map { toMenuItem(it, hidden = true) } else emptyList()
    if (visibleMenuItems.isEmpty() && hiddenMenuItems.isEmpty()) {
        Box(modifier.fillMaxSize().keyboardPanelBackground(state.backgroundColor))
        return
    }
    Column(modifier.fillMaxSize().keyboardPanelBackground(state.backgroundColor)) {
        if (LocalClipboardPanelExpansion.current?.canExpand == true) {
            PanelDragHandlePill(
                tint = textColor,
                touchHeight = 14.dp,
                modifier = Modifier.testTag("menu-drag-handle"),
            )
        }
        if (editing) {
            MenuEditControlStrip(
                rows = menuRows,
                cols = menuCols,
                showTitles = showTitles,
                textColor = textColor,
                chipBg = state.keyBgColor,
                onReset = { inlineEditor?.reset() },
                onRowsChange = { r ->
                    menuRows = r
                    com.kingzcheung.xime.settings.SettingsPreferences.setMenuGridRows(context, r)
                },
                onColsChange = { c ->
                    menuCols = c
                    com.kingzcheung.xime.settings.SettingsPreferences.setMenuGridCols(context, c)
                },
                onShowTitlesChange = { show ->
                    showTitles = show
                    com.kingzcheung.xime.settings.SettingsPreferences.setMenuShowTitles(context, show)
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { inlineEditor?.reset() }
                        .testTag("menu-shown-reset"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "重置工具栏和菜单",
                        tint = textColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = "显示",
                    color = textColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "长按拖动排序",
                    color = textColor.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                )
            }
        } else {
            inlineEditor?.unusedArea = androidx.compose.ui.geometry.Rect.Zero
        }
        KeyboardPanelGrid(
            items = visibleMenuItems,
            isLandscape = isLandscape,
            textColor = textColor,
            pagerTag = "menu-pages",
            modifier = Modifier.fillMaxWidth().weight(1f).onGloballyPositioned {
                inlineEditor?.menuArea = it.boundsInRoot()
            },
            preferSinglePage = true,
            overrideRows = menuRows,
            overrideColumns = menuCols,
            isFullWidthItem = { item ->
                !editing && (item.toolbarItem as? ToolbarButtonItem.Builtin)?.button == ToolbarButton.SPACER_PANEL
            },
            stableRowHeightOnExpand = true,
        ) { item, cellModifier ->
            MenuItemButton(
                item = item,
                bgColor = state.keyBgColor,
                textColor = textColor,
                modifier = cellModifier.testTag("menu-item:${item.id}"),
                isLandscape = isLandscape,
                showTitle = showTitles,
            )
        }
        if (editing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#隐藏",
                    color = textColor.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (onInstallMore != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(state.keyBgColor.copy(alpha = 0.72f))
                            .clickable(onClick = onInstallMore)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("menu-install-more"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "安装更多 ↗",
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .onGloballyPositioned { inlineEditor?.unusedArea = it.boundsInRoot() },
            ) {
                if (hiddenMenuItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(state.keyBgColor.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "拖动到这里隐藏",
                            color = textColor.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                        )
                    }
                } else {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("menu-hidden-row"),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(hiddenMenuItems, key = { it.id }) { item ->
                            MenuItemButton(
                                item = item,
                                bgColor = state.keyBgColor,
                                textColor = textColor,
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(54.dp)
                                    .testTag("menu-item:${item.id}"),
                                isLandscape = isLandscape,
                                showTitle = showTitles,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuEditControlStrip(
    rows: Int,
    cols: Int,
    showTitles: Boolean,
    textColor: Color,
    chipBg: Color,
    onReset: () -> Unit,
    onRowsChange: (Int) -> Unit,
    onColsChange: (Int) -> Unit,
    onShowTitlesChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("menu-edit-controls"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MenuStepperPill("行", rows, 1..4, textColor, chipBg, onRowsChange)
        MenuStepperPill("列", cols, 2..6, textColor, chipBg, onColsChange)
        Spacer(Modifier.weight(1f))
        val pillBg = if (showTitles) textColor else chipBg.copy(alpha = 0.72f)
        val pillFg = if (showTitles) (if (textColor.luminance() > 0.5f) Color.Black else Color.White) else textColor
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(pillBg)
                .clickable { onShowTitlesChange(!showTitles) }
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("menu-show-titles-toggle"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (showTitles) "显示标题" else "隐藏标题",
                color = pillFg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MenuStepperPill(
    label: String,
    value: Int,
    range: IntRange,
    textColor: Color,
    chipBg: Color,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(chipBg.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, color = textColor.copy(alpha = 0.78f), fontSize = 11.sp, maxLines = 1)
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(enabled = value > range.first) { onChange((value - 1).coerceIn(range)) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Remove, contentDescription = "减少$label", tint = textColor.copy(alpha = if (value > range.first) 0.9f else 0.3f), modifier = Modifier.size(14.dp))
        }
        Text("$value", color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(enabled = value < range.last) { onChange((value + 1).coerceIn(range)) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Add, contentDescription = "增加$label", tint = textColor.copy(alpha = if (value < range.last) 0.9f else 0.3f), modifier = Modifier.size(14.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MenuItemButton(
    item: MenuItem,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false,
    showTitle: Boolean = true,
) {
    val inlineEditor = LocalInlineQuickActionEditor.current
    val isSpacer = (item.toolbarItem as? ToolbarButtonItem.Builtin)?.button in ToolbarButton.SPACERS
    if (isSpacer && inlineEditor?.active != true) {
        Box(modifier.fillMaxSize().testTag("menu-spacer:${item.id}"))
        return
    }
    val on = item.selected == true
    // 开了玻璃，格子和按键是同一种玻璃键帽（同一个透明度，透出后面）；原来一直是不透明的键色，
    // 玻璃键盘上一整块实心格子（用户 11-09）。
    // 开启的开关用文字色作底、取反色作字，任何主题下都能一眼看出；玻璃上也留一点透。
    val glass = LocalKeyboardInputPreferences.current.frostedGlass
    val fill = when {
        on -> if (glass.enabled) textColor.copy(alpha = MENU_ON_GLASS_ALPHA) else textColor
        else -> frostedKeyColor(bgColor, textColor, glass)
    }
    val content = if (on) (if (textColor.luminance() > .5f) Color.Black else Color.White) else textColor
    Box(modifier.onGloballyPositioned { inlineEditor?.registerMenuSize(it.boundsInRoot()) }
        .then(if (item.toolbarItem != null) Modifier.inlineQuickActionTarget(item.id) else Modifier)
        .combinedClickable(
            enabled = item.enabled && inlineEditor?.active != true,
            onLongClick = if (item.enabled) item.onLongClick else null,
        ) { if (item.enabled) item.action() }
        .semantics {
            item.currentState?.let { stateDescription = it }
            item.selected?.let { selected = it }
        }) {
    Box(Modifier.fillMaxSize()
            .then(if (item.toolbarItem != null) Modifier.inlineQuickActionMotion(item.id) else Modifier)
            .testTag("menu-visual:${item.id}")
            .graphicsLayer { alpha = if (inlineEditor?.dragging == item.id) 0f else 1f }) {
    Column(
        modifier = Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = when {
                    !item.enabled -> 0.38f
                    item.hidden -> 0.58f
                    else -> 1f
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .visualMaterial(VisualStyles.current, 12.dp, level = com.kingzcheung.xime.ui.theme.MaterialLevel.RAISED)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (item.toolbarItem != null) {
            ToolbarButtonIcon(item = item.toolbarItem, tint = content.copy(alpha = if (on) 1f else 0.7f),
                modifier = Modifier.size(26.dp), active = on)
        } else if (item.textIcon != null) {
            Text(
                text = item.textIcon,
                color = content.copy(alpha = 0.7f),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        } else if (item.icon != null) {
            Icon(
                painter = item.icon,
                contentDescription = item.label,
                tint = content.copy(alpha = 0.7f),
                modifier = Modifier.size(26.dp)
            )
        }
        if (showTitle) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.label,
                color = content,
                fontSize = 12.sp,
                lineHeight = if (isLandscape) 13.sp else 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    if (inlineEditor?.active == true && item.toolbarItem != null && (item.hidden || item.id != QuickActionLayout.PINNED)) {
        val label = if (item.hidden) "添加${item.label}" else "隐藏${item.label}"
        Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8).dp).size(40.dp)
            .clickable(enabled = inlineEditor.dragging == null, onClickLabel = label) {
                inlineEditor.toggleVisibility(item.id)
            }.semantics { contentDescription = label }.testTag("quick-action-visibility:${item.id}"),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(15.dp).clip(CircleShape)
                .background(if (item.hidden) Color(0xFF2478F8) else Color(0xFFF83C3C))
                .border(1.25.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (item.hidden) Icons.Default.Add else Icons.Default.Remove,
                    contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
            }
        }
    }
    }
    }
}

/** 玻璃上开启的格子：反色底留一点透，白字黑字对它都在 10:1 以上。 */
internal const val MENU_ON_GLASS_ALPHA = .86f
