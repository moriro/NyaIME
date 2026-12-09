package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable

/** 菜单和方案共享的垂直滚动网格；保留等宽/列数自适应策略，编辑模式下卡片保持舒适高度不被挤压。 */
@Composable
internal fun <T> KeyboardPanelGrid(
    items: List<T>, isLandscape: Boolean, textColor: Color, pagerTag: String,
    modifier: Modifier = Modifier, compactCards: Boolean = false, preferSinglePage: Boolean = false,
    overrideRows: Int? = null,
    overrideColumns: Int? = null,
    content: @Composable (T, Modifier) -> Unit,
) {
    if (items.isEmpty()) return
    BoxWithConstraints(modifier.padding(horizontal = if (isLandscape) 16.dp else 12.dp, vertical = 8.dp)) {
        val twoRowModes = compactCards && items.size > 2 && maxHeight >= 240.dp
        val densityScale = LocalDensity.current.fontScale
        val minimumRowHeight = (if (compactCards) 72.dp else maxOf(54.dp, (36 + 18 * densityScale).dp))
        val lowWidePanel = maxWidth >= 560.dp && maxHeight < minimumRowHeight * 2 + 24.dp
        val menuColumns = overrideColumns?.coerceIn(2, 6) ?: ((maxWidth.value + 8f) / (64f * densityScale + 8f))
            .toInt().coerceIn(1, if (lowWidePanel) 8 else 4)
        val inlineEditor = LocalInlineQuickActionEditor.current
        val fixedEditGrid = (inlineEditor != null || overrideColumns != null || overrideRows != null) && !compactCards
        val columns = (if (twoRowModes) 2 else if (compactCards) 4 else menuColumns)
            .let { if (fixedEditGrid) it else minOf(items.size, it) }
        val spacing = 8.dp
        val preferredRows = if (overrideRows != null && !compactCards) overrideRows.coerceIn(1, 4)
            else if (twoRowModes) 2 else if ((fixedEditGrid || items.size > columns) &&
            maxHeight >= minimumRowHeight * 2 + spacing) 2 else 1
        val allRows = items.chunked(columns)
        val gridWidth = if (compactCards) minOf(maxWidth, 180.dp * columns + spacing * (columns - 1))
            else minOf(maxWidth, 144.dp * columns + spacing * (columns - 1))
        val targetRowHeight = if (compactCards) {
            minOf(maxHeight, maxOf(120.dp, minimumRowHeight) * preferredRows + spacing * (preferredRows - 1)) / preferredRows
        } else {
            val fitHeight = ((maxHeight - spacing * (preferredRows - 1)) / preferredRows).coerceAtMost(112.dp)
            maxOf(fitHeight, minimumRowHeight)
        }
        val scrollState = rememberScrollState()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .width(gridWidth)
                    .fillMaxHeight()
                    .verticalScroll(scrollState, enabled = inlineEditor?.dragging == null)
                    .testTag(pagerTag),
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                allRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(targetRowHeight),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        repeat(columns) { column ->
                            val cellModifier = Modifier.weight(1f).fillMaxHeight()
                            val item = rowItems.getOrNull(column)
                            if (item == null) Spacer(cellModifier) else content(item, cellModifier)
                        }
                    }
                }
            }
        }
    }
}
