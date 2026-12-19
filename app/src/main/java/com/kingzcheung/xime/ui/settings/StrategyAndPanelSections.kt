package com.kingzcheung.xime.ui.settings

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.CustomLayoutActivity
import com.kingzcheung.xime.settings.CustomFunctionKey
import com.kingzcheung.xime.settings.CustomKeyboardLayout
import com.kingzcheung.xime.settings.InputLanguage
import com.kingzcheung.xime.settings.InputModes
import com.kingzcheung.xime.settings.InputStrategy
import com.kingzcheung.xime.settings.InputStrategyStore
import com.kingzcheung.xime.settings.InputStrategyVariant
import com.kingzcheung.xime.settings.LayoutKind
import com.kingzcheung.xime.settings.PanelDefinition
import com.kingzcheung.xime.settings.PanelLibrary
import com.kingzcheung.xime.settings.SchemaInfo
import com.kingzcheung.xime.settings.StrategySchemeCatalog

@Composable
internal fun InputStrategySection(
    strategies: List<InputStrategy>,
    explicitEnabled: Boolean,
    activeStrategyId: String?,
    availableSchemas: List<SchemaInfo>,
    onUpdateStrategies: (List<InputStrategy>) -> Unit,
    onSelectActiveStrategy: (InputStrategy) -> Unit,
    onEditStrategy: (InputStrategy, Boolean) -> Unit,
    onLoadSampleStrategies: () -> Unit,
    onResetStrategies: () -> Unit,
) {
    val context = LocalContext.current
    SettingsSection(
        title = "输入策略（面板 × 语言 × 方案）",
        searchKey = "输入策略",
        onReset = onResetStrategies,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("strategy-section"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (explicitEnabled) {
                    "已启用多策略模式：键盘切换语言将在下列已启用的策略之间按顺序切换。"
                } else {
                    "当前按「已启用语言」兼容派生；点击「新建策略」或「加载示例策略」可同一语言绑定多套面板与方案。"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            strategies.forEachIndexed { index, strategy ->
                val isActive = strategy.id == activeStrategyId
                val label = strategy.displayLabel(context, availableSchemas = availableSchemas)
                val subtitle = strategy.subtitleLabel(context, availableSchemas = availableSchemas)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    border = if (isActive) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("strategy-row:${strategy.id}"),
                    onClick = { onSelectActiveStrategy(strategy) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (explicitEnabled) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = strategies.toMutableList()
                                        mutable[index] = mutable[index - 1].also { mutable[index - 1] = mutable[index] }
                                        onUpdateStrategies(mutable)
                                    }
                                },
                                enabled = index > 0,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "上移", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (index < strategies.lastIndex) {
                                        val mutable = strategies.toMutableList()
                                        mutable[index] = mutable[index + 1].also { mutable[index + 1] = mutable[index] }
                                        onUpdateStrategies(mutable)
                                    }
                                },
                                enabled = index < strategies.lastIndex,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "下移", modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(
                            onClick = { onEditStrategy(strategy, false) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("edit-strategy:${strategy.id}"),
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "编辑策略", modifier = Modifier.size(16.dp))
                        }
                        if (explicitEnabled) {
                            IconButton(
                                onClick = {
                                    onUpdateStrategies(strategies.filterNot { it.id == strategy.id })
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("delete-strategy:${strategy.id}"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "删除策略", modifier = Modifier.size(16.dp))
                            }
                        }
                        Switch(
                            checked = strategy.enabled,
                            onCheckedChange = { checked ->
                                val base = if (explicitEnabled) strategies else strategies.map { it.copy() }
                                onUpdateStrategies(base.map { if (it.id == strategy.id) it.copy(enabled = checked) else it })
                            },
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onEditStrategy(InputStrategyStore.freshStrategy(), true) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add-strategy-button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("新建策略")
                }
                OutlinedButton(
                    onClick = onLoadSampleStrategies,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("load-sample-strategies-button"),
                ) {
                    Text("加载多策略示例")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StrategyEditorDialog(
    initial: InputStrategy,
    isNew: Boolean,
    panels: List<PanelDefinition>,
    availableSchemas: List<SchemaInfo>,
    onDismiss: () -> Unit,
    onSave: (InputStrategy) -> Unit,
) {
    val context = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial.name) }
    var panelId by remember(initial) { mutableStateOf(initial.panelId) }
    var languageId by remember(initial) { mutableStateOf(initial.languageId) }
    var schemeId by remember(initial) { mutableStateOf(initial.schemeId) }
    var variant by remember(initial) { mutableStateOf(initial.variant) }
    var showAllLanguageSchemes by remember(initial) { mutableStateOf(false) }

    val selectedPanel = remember(panelId, panels) {
        panels.firstOrNull { it.id == panelId } ?: panels.first()
    }
    val selectedLang = remember(languageId) {
        InputLanguage.fromId(languageId) ?: InputLanguage.CHINESE
    }
    val nativeOptions = remember(selectedPanel, selectedLang, availableSchemas) {
        StrategySchemeCatalog.optionsFor(selectedPanel, selectedLang, availableSchemas)
    }
    val allLangOptions = remember(selectedLang, availableSchemas) {
        StrategySchemeCatalog.allSchemesForLanguage(selectedLang, availableSchemas)
    }
    val displayedOptions = if (showAllLanguageSchemes) allLangOptions else nativeOptions

    fun syncSchemeToContext(targetPanel: PanelDefinition, targetLang: InputLanguage) {
        val nextNative = StrategySchemeCatalog.optionsFor(targetPanel, targetLang, availableSchemas)
        val hasCurrent = nextNative.any { it.schemeId == schemeId && it.variant == variant }
        if (!hasCurrent) {
            val preferred = nextNative.firstOrNull { it.nativeMatch } ?: nextNative.firstOrNull()
            if (preferred != null) {
                schemeId = preferred.schemeId
                variant = preferred.variant
            } else {
                schemeId = ""
                variant = InputStrategyVariant.DEFAULT
            }
        }
    }

    val previewStrategy = InputStrategy(
        id = initial.id,
        name = name.trim(),
        panelId = panelId,
        languageId = languageId,
        schemeId = schemeId,
        variant = variant,
        enabled = initial.enabled,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "新建输入策略" else "编辑输入策略") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("策略名称（留空自动生成）") },
                    placeholder = {
                        Text(previewStrategy.copy(name = "").displayLabel(context, availableSchemas = availableSchemas))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    "1. 选择布局 y（面板库）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    panels.forEach { panel ->
                        FilterChip(
                            selected = panelId == panel.id,
                            onClick = {
                                if (panelId != panel.id) {
                                    panelId = panel.id
                                    syncSchemeToContext(panel, selectedLang)
                                }
                            },
                            label = { Text(panel.displayName(), maxLines = 1) },
                        )
                    }
                }

                Text(
                    "2. 选择语言 x",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    InputLanguage.supported.forEach { lang ->
                        FilterChip(
                            selected = languageId == lang.id,
                            onClick = {
                                if (languageId != lang.id) {
                                    languageId = lang.id
                                    showAllLanguageSchemes = false
                                    syncSchemeToContext(selectedPanel, lang)
                                }
                            },
                            label = { Text(lang.displayName, maxLines = 1) },
                        )
                    }
                }

                Text(
                    "3. 选择方案 xy（${selectedPanel.displayName()} × ${selectedLang.displayName}）",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                val selectedOption = displayedOptions.firstOrNull { it.schemeId == schemeId && it.variant == variant }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    displayedOptions.forEach { option ->
                        FilterChip(
                            selected = schemeId == option.schemeId && variant == option.variant,
                            onClick = {
                                schemeId = option.schemeId
                                variant = option.variant
                            },
                            label = { Text(option.displayName, maxLines = 1) },
                        )
                    }
                }
                selectedOption?.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = { showAllLanguageSchemes = !showAllLanguageSchemes },
                    modifier = Modifier.padding(0.dp),
                ) {
                    Text(
                        if (showAllLanguageSchemes) "仅看匹配「${selectedPanel.displayName()}」的方案"
                        else "显示${selectedLang.displayName}全部方案（跨面板搭配）",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(previewStrategy) }) {
                Text("保存")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
internal fun PanelLibrarySection(
    panels: List<PanelDefinition>,
    activePanelId: String?,
    onOpenCategory: (LayoutInputCategory) -> Unit,
) {
    val context = LocalContext.current
    SettingsSection(title = "主面板库（不区分语言）", searchKey = "主面板") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("panel-library-section"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "所有主面板（26键、26键带分号、14键、9键、Gboard ClearFlow、26键仓颉、12键假名等）均脱离语言独立管理，可在上方「输入策略」中任意搭配各语言。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                panels.forEach { panel ->
                    val rows = remember(panel) { panelPreviewRows(panel) }
                    val subtitle = buildString {
                        if (panel.metadata.version.isNotBlank()) append("v${panel.metadata.version}")
                        if (panel.hasSemicolon) {
                            if (isNotEmpty()) append(" · ")
                            append("带分号")
                        }
                        if (!panel.builtIn) {
                            if (isNotEmpty()) append(" · ")
                            append("自定义")
                        }
                        if (isEmpty()) append("点按调手势与键帽")
                    }
                    Box(Modifier.testTag("panel-card:${panel.id}")) {
                        LiveMainPanelCard(
                            title = panel.displayName(),
                            subtitle = subtitle,
                            isSelected = activePanelId == panel.id ||
                                (activePanelId == null && panel.id == PanelLibrary.ID_26KEY),
                            rows = rows,
                            onClick = {
                                when {
                                    panel.id.startsWith("custom_") -> {
                                        context.startActivity(
                                            Intent(context, CustomLayoutActivity::class.java)
                                                .putExtra("layout_id", panel.id),
                                        )
                                    }
                                    panel.kind == LayoutKind.T9 || panel.kind == LayoutKind.MERGED ||
                                        panel.kind == LayoutKind.KANA_KEYPAD -> onOpenCategory(LayoutInputCategory.Nine)
                                    else -> onOpenCategory(LayoutInputCategory.Qwerty)
                                }
                            },
                        )
                    }
                }
            }

            HorizontalDivider()
            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(context, CustomLayoutActivity::class.java)
                            .putExtra("create_layout", true),
                    )
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new-custom-panel"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("新建面板")
            }
        }
    }
}

private fun panelPreviewRows(panel: PanelDefinition): List<List<String>> {
    if (panel.rows.isNotEmpty()) {
        return panel.rows.take(4).map { r ->
            r.filter { it != CustomKeyboardLayout.EMPTY_SLOT }.take(10).map { tok ->
                CustomFunctionKey.fromToken(tok)?.label ?: tok.uppercase()
            }
        }.filter { it.isNotEmpty() }.ifEmpty { listOf(listOf("Q", "W", "E")) }
    }
    return when (panel.kind) {
        LayoutKind.T9 -> listOf(
            listOf("ABC", "DEF", "GHI"),
            listOf("JKL", "MNO", "PQR"),
            listOf("STU", "VWX", "YZ"),
        )
        LayoutKind.KANA_KEYPAD -> listOf(
            listOf("あ", "か", "さ"),
            listOf("た", "な", "は"),
            listOf("ま", "や", "ら"),
        )
        else -> listOf(
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
            listOf("Z", "X", "C", "V", "B", "N", "M"),
        )
    }
}
