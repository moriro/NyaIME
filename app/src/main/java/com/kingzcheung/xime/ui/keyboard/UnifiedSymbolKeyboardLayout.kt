package com.kingzcheung.xime.ui.keyboard

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kingzcheung.xime.clipboard.ClipboardManager
import com.kingzcheung.xime.data.CustomSymbolTab
import com.kingzcheung.xime.data.CustomSymbolTabs
import com.kingzcheung.xime.data.EmojiCategory
import com.kingzcheung.xime.data.EmojiData
import com.kingzcheung.xime.data.EmojiSearchIndex
import com.kingzcheung.xime.data.KaomojiData
import com.kingzcheung.xime.data.RecentUsageStore
import com.kingzcheung.xime.data.SymbolEntry
import com.kingzcheung.xime.data.SymbolSection
import com.kingzcheung.xime.data.UnifiedSymbolCatalog
import com.kingzcheung.xime.data.UnifiedSymbolTab
import com.kingzcheung.xime.data.UnifiedTabKind
import com.kingzcheung.xime.keyboard.KeyboardDimensions
import com.kingzcheung.xime.keyboard.modeSlotOrder
import com.kingzcheung.xime.plugin.ExtensionManager
import com.kingzcheung.xime.settings.KeySymbolConfigCodec
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.common.CompactMenuStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 统一的符号与表情面板（Gboard 风格）：
 * - 底行与主键盘保持相同布局与键位，仅将 `!@#` 改为「返回」、语言切换键改为「退格」；
 * - 默认打开「最近」标签（Emoji / 颜文字 / 符号各最多 4 行）；
 * - 颜文字固定每行 4 个；
 * - 长按带变体的符号/Emoji 弹出点按气泡，点选气泡项上屏；
 * - 设置齿轮左侧提供 Emoji 搜索入口（支持英文、中文、shortcode、Unicode 码点）；
 * - 齿轮设置内可切换标签位置、选完符号自动返回、自动展开符号面板与记住展开高度；
 * - 长按顶部/底部标签栏中的标签并左右拖动可实时调整标签顺序。
 */
internal fun reorderVisibleTabIds(allTabIds: List<String>, visibleNewOrder: List<String>): List<String> {
    if (visibleNewOrder.isEmpty()) return allTabIds
    val visibleSet = visibleNewOrder.toSet()
    val queue = ArrayDeque(visibleNewOrder)
    val result = allTabIds.map { id ->
        if (id in visibleSet && queue.isNotEmpty()) queue.removeFirst() else id
    }.toMutableList()
    while (queue.isNotEmpty()) {
        val extra = queue.removeFirst()
        if (extra !in result) result.add(extra)
    }
    return result
}

/**
 * 根据可见标签的实时偏移判断是否应与左右邻居换位：
 * 要求目标邻居当前仍在预期方向（右邻 offset > 当前 offset，左邻 offset < 当前 offset），
 * 防止高刷触摸事件在重组布局前用旧坐标把已换位的标签再次换回来。
 */
internal fun resolveHorizontalTabSwap(
    order: List<String>,
    draggingId: String,
    pointerX: Float,
    visibleItems: Map<String, Pair<Int, Int>>,
): List<String>? {
    val from = order.indexOf(draggingId)
    if (from < 0) return null
    val current = visibleItems[draggingId] ?: return null
    if (from < order.lastIndex) {
        val nextId = order[from + 1]
        val next = visibleItems[nextId]
        if (next != null && next.first > current.first && pointerX >= next.first + next.second * 0.5f) {
            return order.toMutableList().apply { add(from + 1, removeAt(from)) }
        }
    }
    if (from > 0) {
        val prevId = order[from - 1]
        val prev = visibleItems[prevId]
        if (prev != null && prev.first < current.first && pointerX <= prev.first + prev.second * 0.5f) {
            return order.toMutableList().apply { add(from - 1, removeAt(from)) }
        }
    }
    return null
}

@Stable
internal class HorizontalTabDragState(
    val list: LazyListState,
    initial: List<String>,
    private val onSave: (List<String>) -> Unit,
    private val onSwapHaptic: () -> Unit,
) {
    var order by mutableStateOf(initial)
    var dragging by mutableStateOf<String?>(null)
        private set
    private var original = initial
    var hasMoved = false
        private set
    private var leadingX by mutableFloatStateOf(0f)
    private var grabOffset = 0f
    private var lastPointerX = 0f

    val translationX: Float
        get() = leadingX - (list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == dragging }?.offset?.toFloat() ?: leadingX)

    fun start(id: String, pointerX: Float): Boolean {
        val item = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id } ?: return false
        original = order.toList()
        hasMoved = false
        dragging = id
        leadingX = item.offset.toFloat()
        grabOffset = (pointerX - item.offset).coerceIn(0f, item.size.toFloat())
        lastPointerX = pointerX
        return true
    }

    fun dragTo(pointerX: Float) {
        if (kotlin.math.abs(pointerX - lastPointerX) > 0.5f) {
            hasMoved = true
        }
        leadingX = pointerX - grabOffset
        lastPointerX = pointerX
        moveAcrossTabs()
    }

    private fun moveAcrossTabs() {
        val id = dragging ?: return
        val visibleMap = HashMap<String, Pair<Int, Int>>(list.layoutInfo.visibleItemsInfo.size)
        for (info in list.layoutInfo.visibleItemsInfo) {
            val k = info.key as? String ?: continue
            visibleMap[k] = info.offset to info.size
        }
        val swapped = resolveHorizontalTabSwap(order, id, leadingX + grabOffset, visibleMap)
        if (swapped != null) {
            order = swapped
            hasMoved = true
            onSwapHaptic()
        }
    }

    fun edgeSpeed(edgePx: Float): Float {
        if (dragging == null || !hasMoved || edgePx <= 0f) return 0f
        val info = list.layoutInfo
        val pointer = leadingX + grabOffset
        val start = info.viewportStartOffset.toFloat()
        val end = info.viewportEndOffset.toFloat()
        return when {
            pointer < start + edgePx && canScrollToward(first = true) ->
                -((start + edgePx - pointer) / edgePx).coerceIn(0f, 1f)
            pointer > end - edgePx && canScrollToward(first = false) ->
                ((pointer - end + edgePx) / edgePx).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    private fun canScrollToward(first: Boolean): Boolean {
        val key = (if (first) order.firstOrNull() else order.lastOrNull()) ?: return false
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return true
        return if (first) item.offset < info.viewportStartOffset
        else item.offset + item.size > info.viewportEndOffset
    }

    suspend fun scroll(pixels: Float) {
        list.scrollBy(pixels)
        moveAcrossTabs()
    }

    fun finish() {
        if (dragging == null) return
        val finalOrder = order.toList()
        val changed = finalOrder != original
        dragging = null
        if (changed) onSave(finalOrder)
    }

    fun cancel() {
        if (dragging == null) return
        val finalOrder = order.toList()
        val shouldCommit = hasMoved && finalOrder != original
        dragging = null
        if (shouldCommit) onSave(finalOrder) else order = original
    }

    fun syncExternal(ids: List<String>) {
        if (dragging == null) {
            order = ids
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun UnifiedSymbolKeyboardLayout(
    onSelect: (String) -> Unit,
    onSelectExact: (String) -> Unit,
    onImageEmojiSelect: ((String) -> Unit)? = null,
    onBack: () -> Unit,
    onEnter: () -> Unit = { onSelect("enter") },
    onSwitchNumber: () -> Unit = { onSelect("number") },
    onOpenEmojiSearch: (() -> Unit)? = null,
    onOpenSymbolSettings: (() -> Unit)? = null,
    onKeyPressDown: ((String) -> Unit)? = null,
    onKeyRelease: ((String) -> Unit)? = null,
    onDeleteFace: ((String?) -> String?)? = null,
    pickedKaomoji: ArrayDeque<String> = remember { ArrayDeque() },
    initialTabId: String = UnifiedSymbolCatalog.TAB_RECENT,
    isAsciiMode: Boolean = false,
    enterKeyText: String = "",
    keyBackgroundColor: Color = Color.Unspecified,
    specialKeyBackgroundColor: Color = Color.Unspecified,
    backgroundColor: Color,
    textColor: Color,
    accentColor: Color,
    bottomPaddingDp: Int = 0,
    modifier: Modifier = Modifier,
    onHapticFeedback: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val enterColors = LocalEnterKeyColors.current
    val functionColors = LocalFunctionKeyColors.current
    val expansion = LocalClipboardPanelExpansion.current

    val tabsRevision = CustomSymbolTabs.revision
    var customTabs by remember { mutableStateOf(CustomSymbolTabs.load(context)) }
    var tabOrder by remember { mutableStateOf(CustomSymbolTabs.loadTabOrder(context)) }
    var hiddenTabs by remember { mutableStateOf(CustomSymbolTabs.loadHiddenTabs(context)) }
    LaunchedEffect(tabsRevision) {
        customTabs = CustomSymbolTabs.load(context)
        tabOrder = CustomSymbolTabs.loadTabOrder(context)
        hiddenTabs = CustomSymbolTabs.loadHiddenTabs(context)
    }
    var tabAtBottom by remember { mutableStateOf(SettingsPreferences.isSymbolTabAtBottom(context)) }
    var returnAfterPick by remember { mutableStateOf(SettingsPreferences.isSymbolReturnAfterPickEnabled(context)) }
    var autoExpand by remember { mutableStateOf(SettingsPreferences.isSymbolAutoExpandEnabled(context)) }
    var rememberExpandedHeight by remember {
        mutableStateOf(SettingsPreferences.isSymbolRememberExpandedHeightEnabled(context))
    }

    var recentSymbols by remember {
        mutableStateOf(RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_SYMBOLS))
    }
    var recentEmojis by remember {
        mutableStateOf(RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_EMOJIS))
    }
    var recentKaomoji by remember {
        mutableStateOf(RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_KAOMOJI))
    }

    LaunchedEffect(autoExpand, rememberExpandedHeight, expansion) {
        val exp = expansion ?: return@LaunchedEffect
        if (!exp.canExpand) return@LaunchedEffect
        if (rememberExpandedHeight) {
            val savedDp = SettingsPreferences.getSymbolRememberedHeightDp(context)
            if (savedDp > exp.collapsedHeight) {
                exp.setHeightDp(savedDp)
                return@LaunchedEffect
            }
        }
        if (autoExpand) {
            exp.setExpanded(true)
        }
    }

    val tabs = remember(customTabs, tabOrder, hiddenTabs) {
        val all = UnifiedSymbolCatalog.allTabs(customTabs, tabOrder)
        val visible = all.filterNot { it.id in hiddenTabs }
        visible.ifEmpty { all.take(1) }
    }
    val initialIndex = remember(initialTabId, tabs) {
        tabs.indexOfFirst { it.id == initialTabId }.takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
        pageCount = { tabs.size },
    )
    val tabRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(initialTabId) {
        val idx = tabs.indexOfFirst { it.id == initialTabId }
        if (idx >= 0 && pagerState.currentPage != idx) {
            pagerState.scrollToPage(idx)
        }
    }

    val bubbleController = rememberSwipeBubbleController()
    val longPressHolding by remember(bubbleController) { derivedStateOf { bubbleController.state.isLongPress } }
    var activeLongPressSession by remember { mutableStateOf<SymbolLongPressSession?>(null) }
    var showTabManager by remember { mutableStateOf(false) }
    var inlineSearchOpen by remember { mutableStateOf(false) }
    var inlineSearchQuery by remember { mutableStateOf("") }
    val panelCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    var measuredWidthDp by remember { mutableIntStateOf(360) }
    val refHeightDp = bubbleReferenceHeightDp()

    LaunchedEffect(pagerState.currentPage, tabs.size) {
        activeLongPressSession = null
        bubbleController.update(SwipeState(), Rect.Zero)
        val target = pagerState.currentPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
        if (tabRowState.layoutInfo.visibleItemsInfo.isNotEmpty() &&
            tabRowState.layoutInfo.visibleItemsInfo.none { it.index == target }
        ) {
            tabRowState.animateScrollToItem(target)
        }
    }

    val onRecentPage = tabs.getOrNull(pagerState.settledPage)?.kind == UnifiedTabKind.RECENT
    LaunchedEffect(onRecentPage) {
        if (!onRecentPage) {
            recentSymbols = RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_SYMBOLS)
            recentEmojis = RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_EMOJIS)
            recentKaomoji = RecentUsageStore.get(context, RecentUsageStore.KEY_RECENT_KAOMOJI)
        }
    }

    val currentTab = tabs.getOrNull(pagerState.currentPage)

    fun commitSymbol(symbol: String, preserveWidth: Boolean) {
        val actionId = KeySymbolConfigCodec.actionIdOf(symbol)
        if (actionId != null) {
            onHapticFeedback?.invoke()
            onSelect(actionId)
            return
        }
        if (onKeyPressDown != null) onKeyPressDown(symbol) else onHapticFeedback?.invoke()
        val updated = RecentUsageStore.record(context, RecentUsageStore.KEY_RECENT_SYMBOLS, symbol)
        if (!onRecentPage) recentSymbols = updated
        if (preserveWidth || isAsciiMode) onSelectExact(symbol) else onSelect(symbol)
        if (returnAfterPick) onBack()
    }

    fun commitEmoji(emoji: String) {
        if (onKeyPressDown != null) onKeyPressDown(emoji) else onHapticFeedback?.invoke()
        val updated = RecentUsageStore.record(context, RecentUsageStore.KEY_RECENT_EMOJIS, emoji)
        if (!onRecentPage) recentEmojis = updated
        onSelectExact(emoji)
        if (returnAfterPick) onBack()
    }

    fun commitKaomoji(face: String) {
        if (onKeyPressDown != null) onKeyPressDown(face) else onHapticFeedback?.invoke()
        val updated = RecentUsageStore.record(context, RecentUsageStore.KEY_RECENT_KAOMOJI, face)
        if (!onRecentPage) recentKaomoji = updated
        if (pickedKaomoji.size >= 32) pickedKaomoji.removeFirst()
        pickedKaomoji.addLast(face)
        onSelectExact(face)
        if (returnAfterPick) onBack()
    }

    val longPressHandler = remember(context, density, refHeightDp, isAsciiMode, returnAfterPick, onRecentPage) {
        object : SymbolLongPressHandler {
            override fun start(
                variants: List<String>,
                isEmoji: Boolean,
                preserveWidth: Boolean,
                cell: LayoutCoordinates,
                downPosInCell: Offset,
            ): SymbolLongPressSession? {
                val panel = panelCoords[0]
                if (panel == null || !panel.isAttached || !cell.isAttached || variants.size <= 1) return null
                val cellBounds = panel.localBoundingBoxOf(cell, false)
                val panelWidthPx = measuredWidthDp * density.density
                val contentScale = adaptiveKeyContentScale(cellBounds.height / density.density, refHeightDp)
                val bubbleScale = adaptiveBubbleScale(contentScale)
                val gapPx = with(density) { 6.dp.toPx() } * bubbleScale
                val marginPx = with(density) { KeyboardKeyMetrics.LongPressMenuMargin.toPx() }
                val gridCols = KeyboardKeyMetrics.longPressGridColumns(variants.size)
                val cellWidth: Float
                val rowHeightPx: Float
                val leftInKey: Float
                val topInKey: Float
                if (gridCols > 0) {
                    val cells = KeyboardKeyMetrics.longPressGridCells(
                        cellBounds.left, cellBounds.width, variants, gridCols,
                        panelWidthPx, marginPx, density.density,
                    )
                    val rows = (variants.size + gridCols - 1) / gridCols
                    cellWidth = cells.cellWidth
                    rowHeightPx = with(density) { 44.dp.toPx() } * bubbleScale
                    leftInKey = cells.left - cellBounds.left
                    topInKey = -(rowHeightPx * rows) - gapPx
                } else {
                    val cells = KeyboardKeyMetrics.longPressTextMenuCells(
                        cellBounds.left, cellBounds.width, variants, 0,
                        panelWidthPx, marginPx, density.density,
                    )
                    cellWidth = cells.cellWidth
                    rowHeightPx = with(density) { KeyboardDimensions.BubbleHeightDown.toPx() } * bubbleScale
                    leftInKey = cells.left - cellBounds.left
                    topInKey = -rowHeightPx - gapPx
                }
                val initialIndex = KeyboardKeyMetrics.longPressNearestIndex(
                    downPosInCell.x, downPosInCell.y,
                    leftInKey, topInKey, cellWidth, rowHeightPx,
                    gridCols, variants.size,
                )
                onHapticFeedback?.invoke()
                val session = SymbolLongPressSession(
                    variants = variants,
                    cellBounds = cellBounds,
                    isEmoji = isEmoji,
                    preserveWidth = preserveWidth,
                    gridCols = gridCols,
                    leftInKey = leftInKey,
                    topInKey = topInKey,
                    cellWidth = cellWidth,
                    rowHeightPx = rowHeightPx,
                    selectedIndex = initialIndex,
                )
                activeLongPressSession = session
                bubbleController.update(session.toSwipeState(), cellBounds)
                return session
            }

            override fun move(session: SymbolLongPressSession, posInCell: Offset) {
                val nextIdx = KeyboardKeyMetrics.longPressNearestIndex(
                    posInCell.x, posInCell.y,
                    session.leftInKey, session.topInKey, session.cellWidth, session.rowHeightPx,
                    session.gridCols, session.variants.size,
                )
                if (nextIdx != session.selectedIndex) {
                    session.selectedIndex = nextIdx
                    onHapticFeedback?.invoke()
                    bubbleController.update(session.toSwipeState(), session.cellBounds)
                }
            }

            override fun finish(session: SymbolLongPressSession, commit: Boolean) {
                if (activeLongPressSession === session) {
                    activeLongPressSession = null
                }
                bubbleController.update(SwipeState(), Rect.Zero)
                if (commit) {
                    val chosen = session.variants.getOrNull(session.selectedIndex) ?: return
                    if (session.isEmoji) commitEmoji(chosen)
                    else commitSymbol(chosen, preserveWidth = session.preserveWidth)
                }
            }
        }
    }

    val inheritBackground = modifier.inheritsKeyboardBackground()
    val canExpand = expansion?.canExpand == true

    val tabBar: @Composable () -> Unit = {
        UnifiedSymbolTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            tabRowState = tabRowState,
            textColor = textColor,
            accentColor = accentColor,
            showTopPill = canExpand && !tabAtBottom,
            onSelectTab = { index ->
                onHapticFeedback?.invoke()
                scope.launch { pagerState.animateScrollToPage(index) }
            },
            onReorderTabs = { visibleNewOrder ->
                val currentId = tabs.getOrNull(pagerState.currentPage)?.id
                val fullOrder = reorderVisibleTabIds(
                    UnifiedSymbolCatalog.allTabs(customTabs, tabOrder).map { it.id },
                    visibleNewOrder,
                )
                tabOrder = fullOrder
                CustomSymbolTabs.saveTabOrder(context, fullOrder)
                if (currentId != null) {
                    val newVisible = UnifiedSymbolCatalog.allTabs(customTabs, fullOrder)
                        .filterNot { it.id in hiddenTabs }
                    val newIdx = newVisible.indexOfFirst { it.id == currentId }
                    if (newIdx >= 0 && newIdx != pagerState.currentPage) {
                        scope.launch { pagerState.scrollToPage(newIdx) }
                    }
                }
            },
            onOpenSearch = {
                onHapticFeedback?.invoke()
                if (onOpenEmojiSearch != null) {
                    onOpenEmojiSearch()
                } else {
                    inlineSearchOpen = !inlineSearchOpen
                }
            },
            onOpenSettings = {
                onHapticFeedback?.invoke()
                showTabManager = true
            },
            onHapticFeedback = onHapticFeedback,
        )
    }

    val resolvedKeyBg = if (keyBackgroundColor != Color.Unspecified) keyBackgroundColor else textColor.copy(alpha = 0.08f)

    CompositionLocalProvider(LocalSymbolLongPressHandler provides longPressHandler) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .inheritKeyboardBackground(inheritBackground)
            .keyboardPanelBackground(backgroundColor)
            .padding(bottom = bottomPaddingDp.dp)
            .onPlaced { panelCoords[0] = it }
            .onSizeChanged { size ->
                val wDp = (size.width / density.density).roundToInt().coerceAtLeast(180)
                if (wDp != measuredWidthDp) measuredWidthDp = wDp
            }
            .testTag("unified-symbol-panel"),
    ) {
        Column(Modifier.fillMaxSize()) {
            if (!tabAtBottom) {
                tabBar()
            } else if (canExpand) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clipboardPanelExpandGesture()
                        .testTag("unified-symbol-drag-handle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .width(32.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(textColor.copy(alpha = 0.22f)),
                    )
                }
            }

            val panelWidthDp = measuredWidthDp.toFloat()
            val columns = CustomSymbolTabs.DEFAULT_PER_LINE
            val cellHeightDp = 42f
            val symbolFontSize = keyLabelSizeSp(
                "中",
                KeyboardKeyMetrics.LabelSize.value,
                panelWidthDp / columns,
                cellHeightDp,
                density.fontScale,
                LocalKeyboardInputPreferences.current.keyTextScale,
            ).sp

            if (inlineSearchOpen) {
                InlineEmojiSearchPanel(
                    query = inlineSearchQuery,
                    onQueryChange = { inlineSearchQuery = it },
                    onClose = { inlineSearchOpen = false; inlineSearchQuery = "" },
                    columns = columns,
                    cellHeightDp = cellHeightDp,
                    textColor = textColor,
                    accentColor = accentColor,
                    onEmojiClick = { commitEmoji(it) },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 0,
                    userScrollEnabled = !longPressHolding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("unified-symbol-pages"),
                ) { page ->
                    val tab = tabs.getOrNull(page) ?: return@HorizontalPager
                    val listState = rememberLazyListState()
                    val collapseModifier = Modifier.clipboardPanelCollapseGesture(
                        enabled = !longPressHolding && !showTabManager,
                    ) { !listState.canScrollBackward }

                    when {
                        tab.kind == UnifiedTabKind.RECENT -> RecentUnifiedPage(
                            pinnedSections = tab.sections,
                            recentEmojis = recentEmojis,
                            recentKaomoji = recentKaomoji,
                            recentSymbols = recentSymbols,
                            columns = if (tab.perLine > 0) tab.perLine.coerceIn(1, 12) else columns,
                            cellHeightDp = cellHeightDp,
                            symbolFontSize = symbolFontSize,
                            textColor = textColor,
                            listState = listState,
                            modifier = collapseModifier,
                            onSymbolClick = { commitSymbol(it, preserveWidth = false) },
                            onEmojiClick = { commitEmoji(it) },
                            onKaomojiClick = { commitKaomoji(it) },
                        )

                        tab.kind == UnifiedTabKind.EMOJI && tab.sections.isEmpty() -> EmojiUnifiedPage(
                            columns = if (tab.perLine > 0) tab.perLine.coerceIn(1, 12) else columns,
                            cellHeightDp = cellHeightDp,
                            backgroundColor = backgroundColor,
                            textColor = textColor,
                            onEmojiClick = { commitEmoji(it) },
                            onImageEmojiSelect = onImageEmojiSelect,
                            listState = listState,
                            modifier = collapseModifier,
                        )

                        tab.kind == UnifiedTabKind.KAOMOJI && tab.sections.isEmpty() -> KaomojiUnifiedPage(
                            textColor = textColor,
                            listState = listState,
                            modifier = collapseModifier,
                            onKaomojiClick = { commitKaomoji(it) },
                        )

                        else -> SectionsSymbolPage(
                            tabId = tab.id,
                            sections = tab.sections,
                            columns = if (tab.perLine > 0) tab.perLine.coerceIn(1, 12) else columns,
                            perLineOverride = tab.perLine,
                            panelWidthDp = panelWidthDp,
                            cellHeightDp = cellHeightDp,
                            symbolFontSize = symbolFontSize,
                            preserveWidth = tab.preserveWidth,
                            textColor = textColor,
                            listState = listState,
                            modifier = collapseModifier,
                            onSymbolClick = { commitSymbol(it, preserveWidth = tab.preserveWidth) },
                        )
                    }
                }
            }

            if (tabAtBottom) {
                tabBar()
            }

            val resolvedSpecialBg = if (specialKeyBackgroundColor != Color.Unspecified) specialKeyBackgroundColor
                else functionColors?.background ?: textColor.copy(alpha = 0.12f)
            val resolvedSpecialFg = functionColors?.foreground ?: textColor

            // 底行与主键盘保持相同布局与位置：仅 !@# 改为「返回」，语言切换键改为「退格」
            UnifiedSymbolBottomBar(
                isAsciiMode = isAsciiMode,
                enterKeyText = enterKeyText,
                keyBackground = resolvedKeyBg,
                specialKeyBackground = resolvedSpecialBg,
                specialKeyForeground = resolvedSpecialFg,
                textColor = textColor,
                enterBackground = enterColors?.background ?: accentColor,
                enterForeground = enterColors?.foreground ?: textColor,
                onBack = {
                    onHapticFeedback?.invoke()
                    onBack()
                },
                onSwitchNumber = {
                    onHapticFeedback?.invoke()
                    onSwitchNumber()
                },
                onComma = { commitSymbol(",", preserveWidth = true) },
                onSpace = {
                    onHapticFeedback?.invoke()
                    onSelectExact(" ")
                },
                onSpacePress = {
                    if (onKeyPressDown != null) onKeyPressDown("space") else onHapticFeedback?.invoke()
                },
                onSpaceRelease = { onKeyRelease?.invoke("space") },
                onPeriod = { commitSymbol(".", preserveWidth = true) },
                onDeletePress = {
                    if (onKeyPressDown != null) onKeyPressDown("delete") else onHapticFeedback?.invoke()
                },
                onDeleteRelease = { onKeyRelease?.invoke("delete") },
                onDeleteTick = {
                    if (currentTab?.kind == UnifiedTabKind.KAOMOJI && onDeleteFace != null && pickedKaomoji.isNotEmpty()) {
                        val last = pickedKaomoji.lastOrNull()
                        val removed = onDeleteFace(last)
                        if (last != null && removed == last) pickedKaomoji.removeLast() else pickedKaomoji.clear()
                    } else {
                        pickedKaomoji.clear()
                        onSelect("delete")
                    }
                },
                onEnter = {
                    onHapticFeedback?.invoke()
                    onEnter()
                },
            )
        }

        val bubbleResolvedBg = frostedKeyColor(
            resolvedKeyBg, textColor, LocalKeyboardInputPreferences.current.frostedGlass,
            legacyStateColor = resolvedKeyBg,
            opacityScale = glassFunctionKeyScale(resolvedKeyBg),
            functionDepth = glassFunctionKeyDepth(resolvedKeyBg),
        )
        KeyboardSwipeBubbleOverlay(
            controller = bubbleController,
            background = bubbleResolvedBg,
            text = textColor,
            accent = accentColor,
            keyboardWidth = measuredWidthDp * density.density,
        )

        if (showTabManager) {
            SymbolPanelSettingsOverlay(
                tabAtBottom = tabAtBottom,
                returnAfterPick = returnAfterPick,
                autoExpand = autoExpand,
                rememberExpandedHeight = rememberExpandedHeight,
                accentColor = accentColor,
                onToggleTabPosition = {
                    val next = !tabAtBottom
                    tabAtBottom = next
                    SettingsPreferences.setSymbolTabAtBottom(context, next)
                },
                onToggleReturnAfterPick = {
                    val next = !returnAfterPick
                    returnAfterPick = next
                    SettingsPreferences.setSymbolReturnAfterPickEnabled(context, next)
                },
                onToggleAutoExpand = {
                    val next = !autoExpand
                    autoExpand = next
                    SettingsPreferences.setSymbolAutoExpandEnabled(context, next)
                    if (expansion?.canExpand == true) {
                        expansion.setExpanded(next)
                    }
                },
                onToggleRememberExpandedHeight = {
                    val next = !rememberExpandedHeight
                    rememberExpandedHeight = next
                    SettingsPreferences.setSymbolRememberExpandedHeightEnabled(context, next)
                },
                onOpenFullEditor = onOpenSymbolSettings?.let { open ->
                    {
                        showTabManager = false
                        open()
                    }
                },
                onDismiss = { showTabManager = false },
            )
        }
    }
    }
}

@Composable
private fun UnifiedSymbolTabBar(
    tabs: List<UnifiedSymbolTab>,
    selectedIndex: Int,
    tabRowState: androidx.compose.foundation.lazy.LazyListState,
    textColor: Color,
    accentColor: Color,
    showTopPill: Boolean,
    onSelectTab: (Int) -> Unit,
    onReorderTabs: (List<String>) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onHapticFeedback: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val selectedId = tabs.getOrNull(selectedIndex)?.id
    val tabsById = remember(tabs) { tabs.associateBy { it.id } }
    val latestTabs by rememberUpdatedState(tabs)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestOnReorderTabs by rememberUpdatedState(onReorderTabs)
    val latestOnHaptic by rememberUpdatedState(onHapticFeedback)

    val dragState = remember(tabRowState) {
        HorizontalTabDragState(
            list = tabRowState,
            initial = tabs.map { it.id },
            onSave = { latestOnReorderTabs(it) },
            onSwapHaptic = { latestOnHaptic?.invoke() },
        )
    }
    LaunchedEffect(tabs) {
        dragState.syncExternal(tabs.map { it.id })
    }
    val edgePx = with(density) { 28.dp.toPx() }
    val edgeSpeedPxPerSec = with(density) { 360.dp.toPx() }
    LaunchedEffect(dragState.dragging, edgePx) {
        if (dragState.dragging == null) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (dragState.dragging != null) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1e9f).coerceAtMost(0.05f)
            previous = now
            val dir = dragState.edgeSpeed(edgePx)
            if (dir != 0f) {
                dragState.scroll(dir * edgeSpeedPxPerSec * seconds)
            }
        }
    }
    val orderedTabs = remember(tabsById, dragState.order, tabs) {
        val base = dragState.order.mapNotNull { tabsById[it] }
        val extra = tabs.filter { it.id !in dragState.order }
        base + extra
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unified-symbol-tab-bar"),
    ) {
        if (showTopPill) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipboardPanelExpandGesture()
                    .padding(top = 4.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(32.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(textColor.copy(alpha = 0.22f)),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LazyRow(
                state = tabRowState,
                userScrollEnabled = dragState.dragging == null,
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(tabRowState) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val beforePad = tabRowState.layoutInfo.beforeContentPadding.toFloat()
                            val downViewportX = down.position.x - beforePad
                            val hitItem = tabRowState.layoutInfo.visibleItemsInfo.firstOrNull {
                                downViewportX >= it.offset && downViewportX <= it.offset + it.size
                            }
                            val hitId = hitItem?.key as? String ?: return@awaitEachGesture
                            val touchSlop = viewConfiguration.touchSlop
                            val longPressMs = viewConfiguration.longPressTimeoutMillis.coerceAtMost(350L)
                            var lastPos = down.position
                            val earlyResult = withTimeoutOrNull(longPressMs) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                    lastPos = change.position
                                    if (!change.pressed) return@withTimeoutOrNull false
                                    if ((change.position - down.position).getDistance() > touchSlop) {
                                        return@withTimeoutOrNull false
                                    }
                                }
                                false
                            }
                            if (earlyResult != null) return@awaitEachGesture

                            val curPad = tabRowState.layoutInfo.beforeContentPadding.toFloat()
                            if (!dragState.start(hitId, lastPos.x - curPad)) return@awaitEachGesture
                            latestOnHaptic?.invoke()

                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    val movePad = tabRowState.layoutInfo.beforeContentPadding.toFloat()
                                    if (!change.pressed) {
                                        change.consume()
                                        dragState.finish()
                                        break
                                    }
                                    change.consume()
                                    dragState.dragTo(change.position.x - movePad)
                                }
                            } finally {
                                if (dragState.dragging != null) {
                                    dragState.cancel()
                                }
                            }
                        }
                    }
                    .testTag("unified-symbol-tabs"),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                itemsIndexed(orderedTabs, key = { _, tab -> tab.id }) { _, tab ->
                    val chosen = tab.id == selectedId
                    val isDragging = dragState.dragging == tab.id
                    val chipShape = if (tab.label.length <= 2) CircleShape else RoundedCornerShape(16.dp)
                    // 外层 LazyRow 项保持稳定不平移；视觉跟随在内层 graphicsLayer 中按视口实时 Offset 计算
                    Box(
                        modifier = Modifier
                            .zIndex(if (isDragging) 1f else 0f)
                            .clickable(enabled = dragState.dragging == null) {
                                val idx = latestTabs.indexOfFirst { it.id == tab.id }
                                if (idx >= 0) latestOnSelectTab(idx)
                            }
                            .semantics {
                                role = Role.Tab
                                selected = chosen
                                contentDescription = tab.title
                                onClick {
                                    val idx = latestTabs.indexOfFirst { it.id == tab.id }
                                    if (idx >= 0) latestOnSelectTab(idx)
                                    true
                                }
                            }
                            .testTag("unified-tab:${tab.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = if (dragState.dragging == tab.id) dragState.translationX else 0f
                                    val s = if (isDragging) 1.06f else 1f
                                    scaleX = s
                                    scaleY = s
                                }
                                .height(32.dp)
                                .widthIn(min = 34.dp)
                                .clip(chipShape)
                                .background(
                                    if (isDragging) accentColor.copy(alpha = 0.36f)
                                    else if (chosen) accentColor.copy(alpha = 0.26f)
                                    else Color.Transparent,
                                )
                                .border(
                                    width = if (isDragging) 1.dp else 0.dp,
                                    color = if (isDragging) accentColor else Color.Transparent,
                                    shape = chipShape,
                                )
                                .padding(horizontal = if (tab.label.length <= 1) 0.dp else 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val contentTint = if (chosen) textColor else textColor.copy(alpha = 0.65f)
                            when (tab.kind) {
                                UnifiedTabKind.RECENT -> Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = tab.title,
                                    tint = contentTint,
                                    modifier = Modifier.size(18.dp),
                                )
                                UnifiedTabKind.EMOJI -> Icon(
                                    imageVector = Icons.Outlined.EmojiEmotions,
                                    contentDescription = tab.title,
                                    tint = contentTint,
                                    modifier = Modifier.size(18.dp),
                                )
                                else -> Text(
                                    text = tab.label,
                                    color = contentTint,
                                    fontSize = if (tab.label.length >= 3) 12.sp else 14.sp,
                                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // Emoji 搜索框入口（位于设置齿轮左侧）
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(textColor.copy(alpha = 0.08f))
                    .tolerantClick(onClick = onOpenSearch)
                    .padding(horizontal = 8.dp)
                    .semantics { contentDescription = "搜索 Emoji" }
                    .testTag("unified-symbol-search"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "搜索",
                    color = textColor.copy(alpha = 0.64f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }

            // 面板设置入口（齿轮图标）
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .tolerantClick(onClick = onOpenSettings)
                    .semantics { contentDescription = "符号面板设置" }
                    .testTag("unified-symbol-manage"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = textColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineEmojiSearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    columns: Int,
    cellHeightDp: Float,
    textColor: Color,
    accentColor: Color,
    onEmojiClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = remember(query) { EmojiSearchIndex.search(query) }
    val rows = remember(results, columns) { results.chunked(columns) }
    Column(modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = textColor, fontFamily = AppFonts.codeFontFamily),
                placeholder = { Text("英文 / 中文 / 代码，如 笑、smile、1f600", fontSize = 12.sp, fontFamily = AppFonts.codeFontFamily) },
                modifier = Modifier.weight(1f).testTag("inline-emoji-search-input"),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "关闭搜索", tint = textColor)
            }
        }
        if (query.isBlank()) {
            PanelEmptyHint("输入关键词搜索 Emoji", textColor, Modifier.fillMaxSize())
        } else if (rows.isEmpty()) {
            PanelEmptyHint("暂无匹配 Emoji", textColor, Modifier.fillMaxSize())
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                itemsIndexed(rows, key = { idx, _ -> "es_$idx" }, contentType = { _, _ -> "emoji_row" }) { _, row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { emoji ->
                            val hasVariants = UnifiedSymbolCatalog.hasVariants(emoji)
                            BorderlessEmojiCell(
                                emoji = emoji,
                                cellHeightDp = cellHeightDp,
                                textColor = textColor,
                                hasVariants = hasVariants,
                                onClick = { onEmojiClick(emoji) },
                                modifier = Modifier.weight(1f).height(cellHeightDp.dp),
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/**
 * 符号面板底行：与主键盘底行位置、权重完全一致，仅将 `!@#` 替换为「返回」、语言切换键替换为「退格」。
 */
@Composable
private fun UnifiedSymbolBottomBar(
    isAsciiMode: Boolean,
    enterKeyText: String,
    keyBackground: Color,
    specialKeyBackground: Color,
    specialKeyForeground: Color,
    textColor: Color,
    enterBackground: Color,
    enterForeground: Color,
    onBack: () -> Unit,
    onSwitchNumber: () -> Unit,
    onComma: () -> Unit,
    onSpace: () -> Unit,
    onSpacePress: () -> Unit,
    onSpaceRelease: () -> Unit,
    onPeriod: () -> Unit,
    onDeletePress: () -> Unit,
    onDeleteRelease: () -> Unit,
    onDeleteTick: () -> Unit,
    onEnter: () -> Unit,
) {
    val prefs = LocalKeyboardInputPreferences.current
    val bottom = QwertyBottomRowWeights.Standard
    val cornerRadius = LocalKeyCornerRadius.current
    val keyPadding = scaledKeyVisualPadding()
    val keyShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val keyFontFamily = AppFonts.keyFontFamily
    val resolvedKeyBg = frostedKeyColor(
        keyBackground, textColor, prefs.frostedGlass,
        legacyStateColor = keyBackground,
        opacityScale = glassFunctionKeyScale(keyBackground),
        functionDepth = glassFunctionKeyDepth(keyBackground),
    )
    val resolvedSpecialBg = frostedKeyColor(
        specialKeyBackground, textColor, prefs.frostedGlass,
        legacyStateColor = specialKeyBackground,
        opacityScale = glassFunctionKeyScale(specialKeyBackground),
        functionDepth = glassFunctionKeyDepth(specialKeyBackground),
    )
    val resolvedEnterBg = frostedKeyColor(
        enterBackground, enterForeground, prefs.frostedGlass,
        legacyStateColor = enterBackground,
        opacityScale = glassFunctionKeyScale(enterBackground),
        functionDepth = glassFunctionKeyDepth(enterBackground),
    )
    val showComma = prefs.qwertyCommaKey
    val showPeriod = prefs.qwertyPeriodKey
    val spaceWeight = bottom.space +
        (if (!showComma) bottom.punctuation else 0f) +
        (if (!showPeriod) bottom.punctuation else 0f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .padding(bottom = KeyboardGridBottomMargin)
            .testTag("unified-symbol-bottom-bar"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 与主键盘底排 modeSlotOrder 一致（1 = !@#，2 = 123）：slot 1 改为「返回」，slot 2 保持 123
        for (slot in modeSlotOrder(prefs.swapModeKeys)) {
            val isSymbolSlot = slot == 1
            Box(
                modifier = Modifier
                    .weight(bottom.mode)
                    .fillMaxHeight()
                    .padding(keyPadding)
                    .clip(keyShape)
                    .background(resolvedSpecialBg)
                    .tolerantClick(onClick = if (isSymbolSlot) onBack else onSwitchNumber)
                    .semantics { contentDescription = if (isSymbolSlot) "返回键盘" else "数字面板" }
                    .testTag(if (isSymbolSlot) "unified-symbol-back" else "unified-symbol-number"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isSymbolSlot) "返回" else "123",
                    color = specialKeyForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = keyFontFamily,
                    maxLines = 1,
                )
            }
        }

        val longPressMs = prefs.symbolPanelLongPressMs.toLong()
        val longPressHandler = LocalSymbolLongPressHandler.current

        if (showComma) {
            val commaVariants = remember(isAsciiMode) {
                val custom = KeysConfigHelper.getCharKeySymbols(",", isAsciiMode).filter { it.isNotEmpty() }
                UnifiedSymbolCatalog.variantsFor(",", custom)
            }
            val commaCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
            val hasCommaVariants = commaVariants.size > 1 && longPressHandler != null
            Box(
                modifier = Modifier
                    .weight(bottom.punctuation)
                    .fillMaxHeight()
                    .padding(keyPadding)
                    .onPlaced { commaCoords[0] = it }
                    .clip(keyShape)
                    .background(resolvedKeyBg)
                    .then(
                        if (hasCommaVariants) {
                            Modifier.symbolTapOrLongPress(
                                longPressMs = longPressMs,
                                variants = commaVariants,
                                isEmoji = false,
                                preserveWidth = true,
                                cellCoordsProvider = { commaCoords[0] },
                                handler = longPressHandler,
                                onClick = onComma,
                            )
                        } else {
                            Modifier.tolerantClick(onClick = onComma)
                        },
                    )
                    .semantics { contentDescription = "逗号" }
                    .testTag("unified-symbol-comma"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ",",
                    color = textColor,
                    fontSize = 18.sp,
                    fontFamily = keyFontFamily,
                    maxLines = 1,
                )
                if (hasCommaVariants) {
                    SymbolVariantBadge(textColor = textColor, firstVariant = commaVariants.getOrNull(1))
                }
            }
        }

        // 空格（复用 SpaceKeyButton：支持长按左右 + 上下移动光标）
        Box(
            modifier = Modifier
                .weight(spaceWeight)
                .fillMaxHeight()
                .padding(keyPadding)
                .semantics { contentDescription = "空格" }
                .testTag("unified-symbol-space"),
        ) {
            SpaceKeyButton(
                onClick = onSpace,
                backgroundColor = keyBackground,
                textColor = textColor,
                schemaName = "",
                modifier = Modifier.fillMaxSize(),
                onPress = onSpacePress,
                onRelease = onSpaceRelease,
                shadowEnabled = false,
            )
        }

        if (showPeriod) {
            val periodVariants = remember(isAsciiMode) {
                val custom = KeysConfigHelper.getCharKeySymbols(".", isAsciiMode).filter { it.isNotEmpty() }
                UnifiedSymbolCatalog.variantsFor(".", custom)
            }
            val periodCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
            val hasPeriodVariants = periodVariants.size > 1 && longPressHandler != null
            Box(
                modifier = Modifier
                    .weight(bottom.punctuation)
                    .fillMaxHeight()
                    .padding(keyPadding)
                    .onPlaced { periodCoords[0] = it }
                    .clip(keyShape)
                    .background(resolvedKeyBg)
                    .then(
                        if (hasPeriodVariants) {
                            Modifier.symbolTapOrLongPress(
                                longPressMs = longPressMs,
                                variants = periodVariants,
                                isEmoji = false,
                                preserveWidth = true,
                                cellCoordsProvider = { periodCoords[0] },
                                handler = longPressHandler,
                                onClick = onPeriod,
                            )
                        } else {
                            Modifier.tolerantClick(onClick = onPeriod)
                        },
                    )
                    .semantics { contentDescription = "句号" }
                    .testTag("unified-symbol-period"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ".",
                    color = textColor,
                    fontSize = 18.sp,
                    fontFamily = keyFontFamily,
                    maxLines = 1,
                )
                if (hasPeriodVariants) {
                    SymbolVariantBadge(textColor = textColor, firstVariant = periodVariants.getOrNull(1))
                }
            }
        }

        // 原语言切换键位置改为退格
        RepeatingDeleteButton(
            backgroundColor = resolvedSpecialBg,
            iconColor = specialKeyForeground,
            keyShape = keyShape,
            onPress = onDeletePress,
            onRelease = onDeleteRelease,
            onTick = onDeleteTick,
            modifier = Modifier
                .weight(bottom.language)
                .fillMaxHeight()
                .padding(keyPadding),
        )

        // 右下角回车键保持原位
        Box(
            modifier = Modifier
                .weight(bottom.enter)
                .fillMaxHeight()
                .padding(keyPadding)
                .clip(keyShape)
                .background(resolvedEnterBg)
                .tolerantClick(onClick = onEnter)
                .semantics { contentDescription = "回车" }
                .testTag("unified-symbol-enter"),
            contentAlignment = Alignment.Center,
        ) {
            if (enterKeyText.isNotEmpty() && enterKeyText != "换行") {
                Text(
                    text = enterKeyText,
                    color = enterForeground,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = keyFontFamily,
                    maxLines = 1,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardReturn,
                    contentDescription = null,
                    tint = enterForeground,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun RepeatingDeleteButton(
    backgroundColor: Color,
    iconColor: Color,
    keyShape: RoundedCornerShape,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    onTick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .clip(keyShape)
            .background(if (pressed) backgroundColor.copy(alpha = (backgroundColor.alpha + 0.14f).coerceAtMost(1f)) else backgroundColor)
            .pointerInput(onTick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onPress()
                        onTick()
                        val repeatJob = scope.launch {
                            delay(420L)
                            while (true) {
                                onPress()
                                onTick()
                                delay(65L)
                            }
                        }
                        tryAwaitRelease()
                        repeatJob.cancel()
                        pressed = false
                        onRelease()
                    },
                )
            }
            .semantics { contentDescription = "删除" }
            .testTag("unified-symbol-delete"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SectionHeader(title: String, textColor: Color) {
    if (title.isBlank()) return
    Text(
        text = title,
        color = textColor.copy(alpha = 0.52f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun RecentUnifiedPage(
    pinnedSections: List<SymbolSection> = emptyList(),
    recentEmojis: List<String>,
    recentKaomoji: List<String>,
    recentSymbols: List<String>,
    columns: Int,
    cellHeightDp: Float,
    symbolFontSize: TextUnit,
    textColor: Color,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
    onSymbolClick: (String) -> Unit,
    onEmojiClick: (String) -> Unit,
    onKaomojiClick: (String) -> Unit,
) {
    if (pinnedSections.isEmpty() && recentEmojis.isEmpty() && recentKaomoji.isEmpty() && recentSymbols.isEmpty()) {
        PanelEmptyHint("暂无最近使用", textColor, Modifier.fillMaxSize())
        return
    }
    // 顺序：置顶符号（如有编辑）→ Emoji（最多 4 行）→ 颜文字（最多 4 行，每行固定 4 个）→ 符号（最多 4 行）
    val pinnedRows = remember(pinnedSections, columns) {
        pinnedSections.filter { it.items.isNotEmpty() }.map { sec -> sec.title to sec.items.chunked(columns) }
    }
    val emojiRows = remember(recentEmojis, columns) { recentEmojis.take(columns * 4).chunked(columns) }
    val kaoRows = remember(recentKaomoji) { recentKaomoji.take(16).chunked(4) }
    val symRows = remember(recentSymbols, columns) { recentSymbols.take(columns * 4).chunked(columns) }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("unified-grid:recent"),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
    ) {
        pinnedRows.forEachIndexed { secIdx, (secTitle, rows) ->
            item(key = "hdr_pin_$secIdx", contentType = "hdr") { SectionHeader(secTitle, textColor) }
            itemsIndexed(rows, key = { rIdx, _ -> "rp_${secIdx}_$rIdx" }, contentType = { _, _ -> "sym_row" }) { _, row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { entry ->
                        val variants = UnifiedSymbolCatalog.variantsFor(entry.primary, entry.variants)
                        BorderlessSymbolCell(
                            label = KeySymbolConfigCodec.displayLabel(entry.primary),
                            fontSize = symbolFontSize,
                            textColor = textColor,
                            variants = variants,
                            preserveWidth = false,
                            onClick = { onSymbolClick(entry.primary) },
                            modifier = Modifier.weight(1f).height(cellHeightDp.dp),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (emojiRows.isNotEmpty()) {
            item(key = "hdr_emoji", contentType = "hdr") { SectionHeader("Emoji", textColor) }
            itemsIndexed(emojiRows, key = { idx, _ -> "re_$idx" }, contentType = { _, _ -> "emoji_row" }) { _, row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { emoji ->
                        val hasVariants = UnifiedSymbolCatalog.hasVariants(emoji)
                        BorderlessEmojiCell(
                            emoji = emoji,
                            cellHeightDp = cellHeightDp,
                            textColor = textColor,
                            hasVariants = hasVariants,
                            onClick = { onEmojiClick(emoji) },
                            modifier = Modifier.weight(1f).height(cellHeightDp.dp),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (kaoRows.isNotEmpty()) {
            item(key = "hdr_kao", contentType = "hdr") { SectionHeader("颜文字", textColor) }
            itemsIndexed(kaoRows, key = { idx, _ -> "rk_$idx" }, contentType = { _, _ -> "kao_row" }) { _, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    row.forEach { face ->
                        WideSymbolChip(
                            text = face,
                            textColor = textColor,
                            onClick = { onKaomojiClick(face) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (symRows.isNotEmpty()) {
            item(key = "hdr_sym", contentType = "hdr") { SectionHeader("符号", textColor) }
            itemsIndexed(symRows, key = { idx, _ -> "rs_$idx" }, contentType = { _, _ -> "sym_row" }) { _, row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { sym ->
                        val variants = UnifiedSymbolCatalog.variantsFor(sym)
                        BorderlessSymbolCell(
                            label = KeySymbolConfigCodec.displayLabel(sym),
                            fontSize = symbolFontSize,
                            textColor = textColor,
                            variants = variants,
                            preserveWidth = false,
                            onClick = { onSymbolClick(sym) },
                            modifier = Modifier.weight(1f).height(cellHeightDp.dp),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private data class PreparedEmojiCategory(
    val category: EmojiCategory,
    val emojiRows: List<List<String>>,
    val pluginRows: List<List<com.kingzcheung.xime.plugin.core.api.PluginResultItem>>,
    val pluginCols: Int,
    val pluginItemHeight: Int,
)

@Composable
private fun EmojiUnifiedPage(
    columns: Int,
    cellHeightDp: Float,
    backgroundColor: Color,
    textColor: Color,
    onEmojiClick: (String) -> Unit,
    onImageEmojiSelect: ((String) -> Unit)?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val flowCategories by ExtensionManager.emojiCategoriesFlow.collectAsStateWithLifecycle()
    val categories = remember(flowCategories) {
        if (flowCategories.isNotEmpty()) flowCategories else EmojiData.drawableCategoriesFast()
    }
    val prepared = remember(categories, columns) {
        val ordered = categories.filter { !it.isPlugin } + categories.filter { it.isPlugin }
        ordered.map { cat ->
            val pluginItems = cat.emojiItems
            if (cat.isPlugin && pluginItems != null && pluginItems.isNotEmpty()) {
                val hasImages = pluginItems.any { it.imageUrl != null }
                val cols = if (cat.layoutColumns > 0) cat.layoutColumns
                else if (hasImages) (columns / 2).coerceAtLeast(3) else columns
                val itemHeight = if (cat.layoutItemHeightDp > 0) cat.layoutItemHeightDp
                else if (hasImages) 58 else 40
                PreparedEmojiCategory(cat, emptyList(), pluginItems.chunked(cols), cols, itemHeight)
            } else {
                PreparedEmojiCategory(cat, cat.emojis.chunked(columns), emptyList(), columns, 40)
            }
        }
    }
    if (prepared.isEmpty()) {
        PanelEmptyHint("暂无表情", textColor, Modifier.fillMaxSize())
        return
    }
    val sectionHeaders = remember(prepared) {
        buildList {
            var idx = 0
            prepared.forEach { item ->
                if (item.pluginRows.isNotEmpty()) {
                    add(item.category.name to idx)
                    idx += 1 + item.pluginRows.size
                } else if (item.emojiRows.isNotEmpty()) {
                    add(item.category.name to idx)
                    idx += 1 + item.emojiRows.size
                }
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("unified-grid:emoji"),
            contentPadding = PaddingValues(start = 4.dp, top = 2.dp, end = if (sectionHeaders.size >= 2) 16.dp else 4.dp, bottom = 2.dp),
        ) {
            prepared.forEachIndexed { catIdx, item ->
                val category = item.category
                if (item.pluginRows.isNotEmpty()) {
                    item(key = "plugin_hdr_$catIdx", contentType = "hdr") { SectionHeader(category.name, textColor) }
                    items(
                        item.pluginRows,
                        key = { "p_${catIdx}_${it.firstOrNull()?.id ?: it.hashCode()}" },
                        contentType = { "plugin_row" },
                    ) { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            row.forEach { pluginItem ->
                                PluginEmojiButton(
                                    emojiItem = pluginItem,
                                    onClick = {
                                        val imageUrl = pluginItem.imageUrl
                                        when {
                                            imageUrl != null && onImageEmojiSelect != null -> onImageEmojiSelect(imageUrl)
                                            imageUrl != null -> {
                                                val ok = ClipboardManager.getInstance(context)
                                                    .copyImageToSystemClipboard(imageUrl, pluginItem.text)
                                                Toast.makeText(
                                                    context,
                                                    if (ok) "已复制表情，可粘贴发送" else "复制失败",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                            else -> onEmojiClick(pluginItem.insertText ?: pluginItem.text)
                                        }
                                    },
                                    defaultHeightDp = item.pluginItemHeight,
                                    backgroundColor = backgroundColor,
                                    textColor = textColor,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(item.pluginCols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else if (item.emojiRows.isNotEmpty()) {
                    item(key = "emoji_hdr_$catIdx", contentType = "hdr") { SectionHeader(category.name, textColor) }
                    itemsIndexed(item.emojiRows, key = { rIdx, _ -> "e_${catIdx}_$rIdx" }, contentType = { _, _ -> "emoji_row" }) { _, row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { emoji ->
                                val hasVariants = UnifiedSymbolCatalog.hasVariants(emoji)
                                BorderlessEmojiCell(
                                    emoji = emoji,
                                    cellHeightDp = cellHeightDp,
                                    textColor = textColor,
                                    hasVariants = hasVariants,
                                    onClick = { onEmojiClick(emoji) },
                                    modifier = Modifier.weight(1f).height(cellHeightDp.dp),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        if (sectionHeaders.size >= 2) {
            SymbolSectionScrollbar(
                sectionHeaders = sectionHeaders,
                listState = listState,
                textColor = textColor,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
private fun KaomojiUnifiedPage(
    textColor: Color,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
    onKaomojiClick: (String) -> Unit,
) {
    val cols = 4
    val prepared = remember {
        KaomojiData.categories.map { category ->
            category.name to category.faces.chunked(cols)
        }
    }
    val sectionHeaders = remember(prepared) {
        buildList {
            var idx = 0
            prepared.forEach { (name, rows) ->
                add(name to idx)
                idx += 1 + rows.size
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("unified-grid:kaomoji"),
            contentPadding = PaddingValues(start = 4.dp, top = 2.dp, end = if (sectionHeaders.size >= 2) 16.dp else 4.dp, bottom = 2.dp),
        ) {
            prepared.forEachIndexed { catIdx, (name, rows) ->
                item(key = "kao_hdr_$catIdx", contentType = "hdr") { SectionHeader(name, textColor) }
                itemsIndexed(rows, key = { rIdx, _ -> "k_${catIdx}_$rIdx" }, contentType = { _, _ -> "kao_row" }) { _, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        row.forEach { face ->
                            WideSymbolChip(
                                text = face,
                                textColor = textColor,
                                onClick = { onKaomojiClick(face) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(cols - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (sectionHeaders.size >= 2) {
            SymbolSectionScrollbar(
                sectionHeaders = sectionHeaders,
                listState = listState,
                textColor = textColor,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

private data class PreparedSymbolSection(
    val title: String,
    val wide: Boolean,
    val wideRows: List<List<Pair<SymbolEntry, Int>>>,
    val gridRows: List<List<SymbolEntry>>,
)

@Composable
private fun SectionsSymbolPage(
    tabId: String,
    sections: List<SymbolSection>,
    columns: Int,
    perLineOverride: Int,
    panelWidthDp: Float,
    cellHeightDp: Float,
    symbolFontSize: TextUnit,
    preserveWidth: Boolean,
    textColor: Color,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
    onSymbolClick: (String) -> Unit,
) {
    val wideCols = if (perLineOverride > 0) perLineOverride.coerceIn(1, 12)
        else (panelWidthDp / 86f).toInt().coerceIn(4, 6)
    val prepared = remember(sections, columns, wideCols, perLineOverride) {
        sections.filter { it.items.isNotEmpty() }.map { section ->
            val useWide = perLineOverride == 0 && section.wide
            PreparedSymbolSection(
                title = section.title,
                wide = useWide,
                wideRows = if (useWide) packWideEntries(section.items, wideCols) else emptyList(),
                gridRows = if (useWide) emptyList() else section.items.chunked(columns),
            )
        }
    }
    val sectionHeaders = remember(prepared) {
        buildList {
            var idx = 0
            prepared.forEach { section ->
                add(section.title to idx)
                val rowCount = if (section.wide) section.wideRows.size else section.gridRows.size
                idx += 1 + rowCount
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("unified-grid:$tabId"),
            contentPadding = PaddingValues(start = 4.dp, top = 2.dp, end = if (sectionHeaders.size >= 2) 16.dp else 4.dp, bottom = 2.dp),
        ) {
            prepared.forEachIndexed { secIdx, section ->
                item(key = "sec_hdr_${tabId}_$secIdx", contentType = "hdr") { SectionHeader(section.title, textColor) }
                if (section.wide) {
                    itemsIndexed(section.wideRows, key = { rIdx, _ -> "w_${tabId}_${secIdx}_$rIdx" }, contentType = { _, _ -> "wide_row" }) { _, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 1.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            var used = 0
                            row.forEach { (entry, span) ->
                                used += span
                                val variants = UnifiedSymbolCatalog.variantsFor(entry.primary, entry.variants)
                                WideSymbolChip(
                                    text = KeySymbolConfigCodec.displayLabel(entry.primary),
                                    textColor = textColor,
                                    variants = variants,
                                    preserveWidth = preserveWidth,
                                    onClick = { onSymbolClick(entry.primary) },
                                    modifier = Modifier.weight(span.toFloat()),
                                )
                            }
                            if (used < wideCols) Spacer(Modifier.weight((wideCols - used).toFloat()))
                        }
                    }
                } else {
                    itemsIndexed(section.gridRows, key = { rIdx, _ -> "s_${tabId}_${secIdx}_$rIdx" }, contentType = { _, _ -> "sym_row" }) { _, row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { entry ->
                                val variants = UnifiedSymbolCatalog.variantsFor(entry.primary, entry.variants)
                                val rawLabel = KeySymbolConfigCodec.displayLabel(entry.primary)
                                val display = if (preserveWidth || rawLabel != entry.primary) rawLabel
                                    else punctuationKeyLabel(entry.primary)
                                BorderlessSymbolCell(
                                    label = display,
                                    fontSize = symbolFontSize,
                                    textColor = textColor,
                                    variants = variants,
                                    preserveWidth = preserveWidth,
                                    onClick = { onSymbolClick(entry.primary) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(cellHeightDp.dp)
                                        .testTag("unified-symbol:${entry.primary}"),
                                )
                            }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        if (sectionHeaders.size >= 2) {
            SymbolSectionScrollbar(
                sectionHeaders = sectionHeaders,
                listState = listState,
                textColor = textColor,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

/** 右侧分节快速滚动条：支持点击或上下拖动直接跳转至对应分节标题处，拖动时显示当前节名气泡。 */
@Composable
private fun SymbolSectionScrollbar(
    sectionHeaders: List<Pair<String, Int>>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var trackHeightPx by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val totalItems by remember(listState) {
        derivedStateOf { listState.layoutInfo.totalItemsCount.coerceAtLeast(1) }
    }
    val scrollFraction by remember(listState, totalItems) {
        derivedStateOf {
            val firstIdx = listState.firstVisibleItemIndex
            val visibleCount = listState.layoutInfo.visibleItemsInfo.size
            val denom = (totalItems - visibleCount).coerceAtLeast(1)
            (firstIdx.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
        }
    }
    val activeSectionIndex by remember(sectionHeaders) {
        derivedStateOf {
            if (dragging) {
                (dragFraction * (sectionHeaders.size - 1)).roundToInt().coerceIn(0, sectionHeaders.lastIndex)
            } else {
                val firstIdx = listState.firstVisibleItemIndex
                sectionHeaders.indexOfLast { it.second <= firstIdx }.coerceAtLeast(0)
            }
        }
    }
    fun jumpToY(yPx: Float) {
        val h = trackHeightPx.toFloat().coerceAtLeast(1f)
        val fraction = (yPx / h).coerceIn(0f, 1f)
        dragFraction = fraction
        val targetSecIdx = (fraction * (sectionHeaders.size - 1)).roundToInt().coerceIn(0, sectionHeaders.lastIndex)
        val itemIdx = sectionHeaders[targetSecIdx].second
        scope.launch { listState.scrollToItem(itemIdx) }
    }
    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dragging) {
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(textColor.copy(alpha = 0.86f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = sectionHeaders[activeSectionIndex].first,
                    color = if (textColor.luminance() > 0.5f) Color.Black else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
                .onSizeChanged { trackHeightPx = it.height }
                .pointerInput(sectionHeaders) {
                    detectTapGestures { offset -> jumpToY(offset.y) }
                }
                .pointerInput(sectionHeaders) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            jumpToY(offset.y)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            jumpToY(change.position.y)
                        },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    )
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            val thumbHeight = 28.dp
            val thumbTravel = (maxHeight - thumbHeight).coerceAtLeast(0.dp)
            val fraction = if (dragging) dragFraction else scrollFraction
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(textColor.copy(alpha = 0.08f)),
            )
            Box(
                modifier = Modifier
                    .padding(top = thumbTravel * fraction)
                    .width(if (dragging) 5.dp else 3.5.dp)
                    .height(thumbHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(textColor.copy(alpha = if (dragging) 0.72f else 0.34f)),
            )
        }
    }
}

private class SymbolLongPressSession(
    val variants: List<String>,
    val cellBounds: Rect,
    val isEmoji: Boolean,
    val preserveWidth: Boolean,
    val gridCols: Int,
    val leftInKey: Float,
    val topInKey: Float,
    val cellWidth: Float,
    val rowHeightPx: Float,
    var selectedIndex: Int = 0,
) {
    fun toSwipeState(): SwipeState = SwipeState(
        isPressed = true,
        isLongPress = true,
        longPressItems = variants,
        selectedLongPressIndex = selectedIndex,
        longPressGridColumns = gridCols,
    )
}

private interface SymbolLongPressHandler {
    fun start(
        variants: List<String>,
        isEmoji: Boolean,
        preserveWidth: Boolean,
        cell: LayoutCoordinates,
        downPosInCell: Offset,
    ): SymbolLongPressSession?

    fun move(session: SymbolLongPressSession, posInCell: Offset)

    fun finish(session: SymbolLongPressSession, commit: Boolean)
}

private val LocalSymbolLongPressHandler = compositionLocalOf<SymbolLongPressHandler?> { null }

/**
 * 符号面板长按手势（与主面板一致）：
 * 按可配置的 [longPressMs] 弹出气泡后，保持按住可滑动切换高亮，松手直接上屏选中变体；
 * 未满长按时长前若手指滑动超过 touchSlop，则让位给左右切标签或上下滚屏。
 */
@Composable
private fun Modifier.symbolTapOrLongPress(
    longPressMs: Long,
    variants: List<String>,
    isEmoji: Boolean,
    preserveWidth: Boolean,
    cellCoordsProvider: () -> LayoutCoordinates?,
    handler: SymbolLongPressHandler?,
    onClick: () -> Unit,
): Modifier {
    val latestVariants by rememberUpdatedState(variants)
    val latestHandler by rememberUpdatedState(handler)
    val latestOnClick by rememberUpdatedState(onClick)
    return pointerInput(longPressMs, isEmoji, preserveWidth) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val downPos = down.position
            val outcome = withTimeoutOrNull(longPressMs) {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull "cancelled"
                    if (change.isConsumed) return@withTimeoutOrNull "cancelled"
                    if (!change.pressed) return@withTimeoutOrNull "tap"
                    if ((change.position - downPos).getDistance() > touchSlop) return@withTimeoutOrNull "moved"
                }
            }
            when (outcome) {
                null -> {
                    val cell = cellCoordsProvider()
                    val activeHandler = latestHandler
                    val list = latestVariants
                    val session = if (cell != null && activeHandler != null && list.size > 1) {
                        activeHandler.start(list, isEmoji, preserveWidth, cell, downPos)
                    } else null
                    var committed = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (session != null && activeHandler != null) {
                                activeHandler.move(session, change.position)
                            }
                            if (!change.pressed) {
                                if (session != null && activeHandler != null) {
                                    activeHandler.finish(session, commit = true)
                                    committed = true
                                }
                                break
                            }
                        }
                    } finally {
                        if (!committed && session != null && activeHandler != null) {
                            activeHandler.finish(session, commit = false)
                        }
                    }
                }
                "tap" -> latestOnClick()
                else -> Unit
            }
        }
    }
}

@Composable
private fun BorderlessSymbolCell(
    label: String,
    fontSize: TextUnit,
    textColor: Color,
    variants: List<String>,
    preserveWidth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasVariants = variants.size > 1
    val adjustedFontSize = if (label.length >= 3) 13.sp else fontSize
    val longPressMs = LocalKeyboardInputPreferences.current.symbolPanelLongPressMs.toLong()
    val handler = LocalSymbolLongPressHandler.current
    val cellMod = if (hasVariants && handler != null) {
        val cellCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        modifier
            .onPlaced { cellCoords[0] = it }
            .clip(RoundedCornerShape(8.dp))
            .symbolTapOrLongPress(
                longPressMs = longPressMs,
                variants = variants,
                isEmoji = false,
                preserveWidth = preserveWidth,
                cellCoordsProvider = { cellCoords[0] },
                handler = handler,
                onClick = onClick,
            )
    } else {
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    }
    Box(modifier = cellMod, contentAlignment = Alignment.Center) {
        Text(
            text = label,
            fontSize = adjustedFontSize,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            fontFamily = AppFonts.keyFontFamily,
        )
        if (hasVariants) {
            SymbolVariantBadge(textColor = textColor, firstVariant = variants.getOrNull(1))
        }
    }
}

@Composable
private fun BorderlessEmojiCell(
    emoji: String,
    cellHeightDp: Float,
    textColor: Color,
    hasVariants: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val variants = remember(emoji, hasVariants) {
        if (hasVariants) UnifiedSymbolCatalog.variantsFor(emoji) else emptyList()
    }
    val longPressMs = LocalKeyboardInputPreferences.current.symbolPanelLongPressMs.toLong()
    val handler = LocalSymbolLongPressHandler.current
    val cellMod = if (variants.size > 1 && handler != null) {
        val cellCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        modifier
            .onPlaced { cellCoords[0] = it }
            .clip(RoundedCornerShape(8.dp))
            .symbolTapOrLongPress(
                longPressMs = longPressMs,
                variants = variants,
                isEmoji = true,
                preserveWidth = true,
                cellCoordsProvider = { cellCoords[0] },
                handler = handler,
                onClick = onClick,
            )
    } else {
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    }
    Box(modifier = cellMod, contentAlignment = Alignment.Center) {
        Text(
            text = emoji,
            fontSize = (cellHeightDp * 0.50f).coerceIn(21f, 30f).sp,
            textAlign = TextAlign.Center,
        )
        if (hasVariants) {
            SymbolVariantBadge(textColor = textColor, firstVariant = variants.getOrNull(1))
        }
    }
}

@Composable
private fun WideSymbolChip(
    text: String,
    textColor: Color,
    variants: List<String> = emptyList(),
    preserveWidth: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasVariants = variants.size > 1
    val chipFontSize = when {
        text.length <= 5 -> 13.sp
        text.length <= 8 -> 11.5.sp
        text.length <= 12 -> 10.sp
        else -> 9.sp
    }
    val longPressMs = LocalKeyboardInputPreferences.current.symbolPanelLongPressMs.toLong()
    val handler = LocalSymbolLongPressHandler.current
    val cellMod = if (hasVariants && handler != null) {
        val cellCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
        modifier
            .height(34.dp)
            .onPlaced { cellCoords[0] = it }
            .clip(RoundedCornerShape(6.dp))
            .background(textColor.copy(alpha = 0.06f))
            .symbolTapOrLongPress(
                longPressMs = longPressMs,
                variants = variants,
                isEmoji = false,
                preserveWidth = preserveWidth,
                cellCoordsProvider = { cellCoords[0] },
                handler = handler,
                onClick = onClick,
            )
            .padding(horizontal = 3.dp, vertical = 2.dp)
    } else {
        modifier
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(textColor.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 2.dp)
    }
    Box(modifier = cellMod, contentAlignment = Alignment.Center) {
        Text(
            text = text,
            color = textColor,
            fontSize = chipFontSize,
            lineHeight = 16.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (hasVariants) {
            SymbolVariantBadge(textColor = textColor, compact = true, firstVariant = variants.getOrNull(1))
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.SymbolVariantBadge(
    textColor: Color,
    compact: Boolean = false,
    @Suppress("UNUSED_PARAMETER") firstVariant: String? = null,
) {
    if (!LocalKeyboardInputPreferences.current.cornerBadgeEnabled) return
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .then(if (compact) Modifier else Modifier.padding(end = 5.dp, bottom = 5.dp))
            .size(3.dp)
            .clip(CircleShape)
            .background(textColor.copy(alpha = 0.28f)),
    )
}

@Composable
private fun SymbolPanelSettingsOverlay(
    tabAtBottom: Boolean,
    returnAfterPick: Boolean,
    autoExpand: Boolean,
    rememberExpandedHeight: Boolean,
    accentColor: Color,
    onToggleTabPosition: () -> Unit,
    onToggleReturnAfterPick: () -> Unit,
    onToggleAutoExpand: () -> Unit,
    onToggleRememberExpandedHeight: () -> Unit,
    onOpenFullEditor: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = keyboardCardColors()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .padding(10.dp)
            .testTag("unified-tab-manager"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(CompactMenuStyle.Elevation, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(colors.card)
                .border(0.5.dp, colors.text.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "符号面板设置",
                    color = colors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenFullEditor != null) {
                        Text(
                            text = "详细编辑",
                            color = accentColor,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onOpenFullEditor() }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "关闭",
                        color = accentColor,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDismiss() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ManagerActionChip(
                    icon = Icons.Outlined.SwapVert,
                    label = if (tabAtBottom) "标签：底部" else "标签：顶部",
                    textColor = colors.text,
                    accentColor = accentColor,
                    highlighted = tabAtBottom,
                    onClick = onToggleTabPosition,
                    modifier = Modifier.weight(1f),
                )
                ManagerActionChip(
                    icon = Icons.AutoMirrored.Outlined.KeyboardReturn,
                    label = "选完符号自动返回",
                    textColor = colors.text,
                    accentColor = accentColor,
                    highlighted = returnAfterPick,
                    onClick = onToggleReturnAfterPick,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ManagerActionChip(
                    icon = Icons.Outlined.OpenInFull,
                    label = "自动展开面板",
                    textColor = colors.text,
                    accentColor = accentColor,
                    highlighted = autoExpand,
                    onClick = onToggleAutoExpand,
                    modifier = Modifier.weight(1f),
                )
                ManagerActionChip(
                    icon = Icons.Outlined.SwapVert,
                    label = "记住展开高度",
                    textColor = colors.text,
                    accentColor = accentColor,
                    highlighted = rememberExpandedHeight,
                    onClick = onToggleRememberExpandedHeight,
                    modifier = Modifier.weight(1f),
                )
            }

            // 独立调节符号面板长按气泡时长（避免与左右滑切换标签冲突）
            run {
                val ctx = LocalContext.current
                val prefs = LocalKeyboardInputPreferences.current
                val currentMs = prefs.symbolPanelLongPressMs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.text.copy(alpha = 0.06f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "长按气泡时长：${currentMs}ms",
                        color = colors.text,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "－",
                        color = if (currentMs > 200) accentColor else colors.text.copy(alpha = 0.3f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = currentMs > 200) {
                                KeyboardInputPreferences.read(ctx)
                                    .copy(symbolPanelLongPressMs = normalizeSymbolPanelLongPressMs(currentMs - 50))
                                    .save(ctx)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Text(
                        text = "＋",
                        color = if (currentMs < 1000) accentColor else colors.text.copy(alpha = 0.3f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = currentMs < 1000) {
                                KeyboardInputPreferences.read(ctx)
                                    .copy(symbolPanelLongPressMs = normalizeSymbolPanelLongPressMs(currentMs + 50))
                                    .save(ctx)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagerActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    textColor: Color,
    accentColor: Color,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (highlighted) accentColor.copy(alpha = 0.22f) else textColor.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) accentColor else textColor.copy(alpha = 0.8f),
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun estimateWideSpan(text: String, maxCols: Int): Int {
    val span = ceil(text.length / 9.0).toInt().coerceAtLeast(1)
    return span.coerceAtMost(maxCols)
}

private fun packWideEntries(items: List<SymbolEntry>, maxCols: Int): List<List<Pair<SymbolEntry, Int>>> {
    val rows = mutableListOf<List<Pair<SymbolEntry, Int>>>()
    var current = mutableListOf<Pair<SymbolEntry, Int>>()
    var used = 0
    for (item in items) {
        val span = estimateWideSpan(item.primary, maxCols)
        if (used + span > maxCols && current.isNotEmpty()) {
            rows += current
            current = mutableListOf()
            used = 0
        }
        current += item to span
        used += span
    }
    if (current.isNotEmpty()) rows += current
    return rows
}
