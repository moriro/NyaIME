package com.kingzcheung.xime.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.twotone.DashboardCustomize
import androidx.compose.material.icons.twotone.Dialpad
import androidx.compose.material.icons.twotone.EmojiSymbols
import androidx.compose.material.icons.twotone.FormatListNumbered
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import com.kingzcheung.xime.CustomLayoutActivity
import com.kingzcheung.xime.settings.CustomKeyboardLayouts
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.SideSymbolTarget
import com.kingzcheung.xime.ui.keyboard.openSideSymbolEditor

/**
 * 「设置 / 语言方案 › 按键扩展」多标签页：
 * tab 主面板... / 新建面板... / 数字面板 / 符号面板
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeyExtensionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val customLayouts = remember(context) { CustomKeyboardLayouts.load(context) }
    val tabs = remember(customLayouts) {
        buildList {
            add("main" to "主面板")
            customLayouts.forEach { layout ->
                add("custom:${layout.id}" to layout.name)
            }
            add("number" to "数字面板")
            add("symbol" to "符号面板")
        }
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val safeTab = selectedTab.coerceIn(0, tabs.lastIndex)
    var showCustomSymbolTabs by remember { mutableStateOf(false) }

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
            ScrollableTabRow(
                selectedTabIndex = safeTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                tabs.forEachIndexed { idx, (_, title) ->
                    Tab(
                        selected = idx == safeTab,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                    )
                }
            }
            val currentKey = tabs[safeTab].first
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when {
                    currentKey == "main" -> {
                        SettingsSection(title = "26 键 / 14 键 / 9 键按键扩展") {
                            SettingsItem(
                                Icons.TwoTone.Keyboard,
                                "26 键按键符号与拂动",
                                "自定义 26 键每个字母及功能键的上下滑、长按和扩展符号",
                                onClick = {
                                    context.startActivity(
                                        Intent(context, CustomLayoutActivity::class.java).putExtra("edit_symbols", true),
                                    )
                                },
                                showArrow = true,
                            )
                            HorizontalDivider(Modifier.padding(start = 56.dp))
                            SettingsItem(
                                Icons.TwoTone.Dialpad,
                                "九键左栏 / 右栏符号",
                                "自定义九键与笔画面板两侧固定符号列",
                                onClick = { openSideSymbolEditor(context, SideSymbolTarget.T9) },
                                showArrow = true,
                            )
                            HorizontalDivider(Modifier.padding(start = 56.dp))
                            SettingsItem(
                                Icons.TwoTone.FormatListNumbered,
                                "数字行键位扩展",
                                "自定义 26 键、14 键顶部数字行各键字符与长按",
                                onClick = { openSideSymbolEditor(context, SideSymbolTarget.NUMBER_ROW) },
                                showArrow = true,
                            )
                        }
                    }
                    currentKey.startsWith("custom:") -> {
                        val layoutId = currentKey.removePrefix("custom:")
                        val layout = customLayouts.firstOrNull { it.id == layoutId }
                        SettingsSection(title = layout?.name ?: "自定义面板") {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "可编辑该自建面板中所有按键（包括功能键与字符键）的点击、角标及长按扩展。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        context.startActivity(
                                            Intent(context, CustomLayoutActivity::class.java)
                                                .putExtra("layout_id", layoutId)
                                                .putExtra("edit_symbols", true),
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.TwoTone.DashboardCustomize, contentDescription = null)
                                    Text("  打开「${layout?.name ?: "面板"}」按键编辑器")
                                }
                            }
                        }
                    }
                    currentKey == "number" -> {
                        SettingsSection(title = "数字面板扩展") {
                            SettingsItem(
                                Icons.TwoTone.Dialpad,
                                "数字面板左栏符号",
                                "编辑数字面板左侧一列的常用符号与运算键",
                                onClick = { openSideSymbolEditor(context, SideSymbolTarget.NUMBER) },
                                showArrow = true,
                            )
                            HorizontalDivider(Modifier.padding(start = 56.dp))
                            SettingsItem(
                                Icons.TwoTone.FormatListNumbered,
                                "主键盘数字行",
                                "自定义 26 键和 14 键上方数字行的 10 个键位",
                                onClick = { openSideSymbolEditor(context, SideSymbolTarget.NUMBER_ROW) },
                                showArrow = true,
                            )
                        }
                    }
                    currentKey == "symbol" -> {
                        SettingsSection(title = "符号面板扩展") {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    "管理自定义符号标签页、每页常用符号列表与排序。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { showCustomSymbolTabs = true },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.TwoTone.EmojiSymbols, contentDescription = null)
                                    Text("  管理自定义符号标签")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomSymbolTabs) {
        CustomSymbolTabsSettingsDialog(onDismiss = { showCustomSymbolTabs = false })
    }
}
