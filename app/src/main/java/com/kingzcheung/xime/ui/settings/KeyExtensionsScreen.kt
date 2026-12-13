package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.SideSymbolTarget

/**
 * 「设置 / 语言方案 › 按键扩展」三标签页：
 * - tab 主面板：完整全键盘面板设置，按按键本身统一应用于所有主面板（26/14/9及自建面板1/2）
 * - tab 数字面板：直接展示数字面板与左侧符号格，点按即改
 * - tab 符号面板：面板实时预览 + 编辑框 + 符号tab（[编辑] [显示] [排序拖动]）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyExtensionsScreen(
    onBack: () -> Unit,
    initialTarget: String? = null,
) {
    val context = LocalContext.current
    val tabs = remember { listOf("主面板", "数字面板", "符号面板") }
    var selectedTab by rememberSaveable(initialTarget) {
        mutableIntStateOf(
            when (initialTarget) {
                "symbol_panel" -> 2
                SideSymbolTarget.NUMBER.key -> 1
                else -> 0
            },
        )
    }
    val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)
    var resetNumberPanelExt by remember { mutableStateOf<(() -> Unit)?>(null) }
    var resetNumberPanel by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isDraggingSymbolTab by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("按键扩展") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (safeTab == 1 && (resetNumberPanelExt != null || resetNumberPanel != null)) {
                        TextButton(onClick = {
                            resetNumberPanelExt?.invoke()
                            resetNumberPanel?.invoke()
                        }) {
                            Text("重置")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("key-extensions-screen"),
        ) {
            PrimaryTabRow(
                selectedTabIndex = safeTab,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = idx == safeTab,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState, enabled = !isDraggingSymbolTab)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (safeTab) {
                    0 -> {
                        SettingsNote(
                            "在此配置完整主面板中任意按键的扩展（如 `a = q;w;e`），将统一应用于所有主面板（26键、14键、9键与自建面板 1 / 2）。",
                        )
                        QwertyMainPanelExtensionEditor()
                    }
                    1 -> {
                        SettingsSection(title = "数字面板按键扩展") {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                NumberPanelExtensionEditor(
                                    onResetReady = { resetNumberPanelExt = it },
                                )
                            }
                        }
                        SettingsSection(title = "经典数字面板左栏符号") {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "点击经典数字面板左侧符号格可直接修改字符、调整顺序或删除；修改实时生效。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SideSymbolEditor(
                                    target = SideSymbolTarget.NUMBER,
                                    onResetReady = { resetNumberPanel = it },
                                )
                            }
                        }
                    }
                    2 -> {
                        SymbolPanelTabEditor(
                            showPanelToggles = true,
                            onDraggingChange = { isDraggingSymbolTab = it },
                        )
                    }
                }
            }
        }
    }
}
