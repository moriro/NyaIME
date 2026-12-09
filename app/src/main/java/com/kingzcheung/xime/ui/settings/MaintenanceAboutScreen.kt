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
import androidx.compose.material.icons.twotone.Backup
import androidx.compose.material.icons.twotone.Description
import androidx.compose.material.icons.twotone.Draw
import androidx.compose.material.icons.twotone.Gesture
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Policy
import androidx.compose.material.icons.twotone.Restore
import androidx.compose.material.icons.twotone.Speed
import androidx.compose.material.icons.twotone.Storage
import androidx.compose.material.icons.twotone.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.settings.CandidateBarLayoutConfig
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.KeyboardInputPreferences

/**
 * 「设置 / 维护与关于」：
 * - 设置导入、设置导出、恢复默认
 * - 分割线
 * - 性能分析、储存管理、日志
 * - 分割线
 * - 关于信息与入口
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceAboutScreen(
    onBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("维护与关于") },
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("maintenance-about-screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSection(title = "关于", searchKey = "关于") {
                SettingsItem(
                    Icons.TwoTone.Info,
                    "NyaIME v${AppInfo.versionName} (${AppInfo.releaseDate}) ↗",
                    "构建 ${AppInfo.gitHash} · 基于 CyIME 与 Rime 引擎的开源输入法",
                    onClick = { runCatching { uriHandler.openUri("https://github.com/moriro/NyaIME") } },
                    showArrow = false,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Description,
                    "隐私政策",
                    "查看隐私声明与本地数据处理说明",
                    onClick = { onNavigateToRoute(SettingsRoutes.Privacy) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Description,
                    "开源许可",
                    "GPLv3 协议与第三方开源组件许可",
                    onClick = { onNavigateToRoute(SettingsRoutes.Licenses) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.VolunteerActivism,
                    "致谢名单",
                    "查看上游项目与贡献者致谢",
                    onClick = { onNavigateToRoute(SettingsRoutes.Credits) },
                    showArrow = true,
                )
            }

            AppUpdateSection()

            HorizontalDivider()

            SettingsSection(title = "配置与重置", searchKey = "备份与恢复") {
                SettingsItem(
                    Icons.TwoTone.Backup,
                    "设置导入",
                    "从备份压缩包恢复 NyaIME 设置、自定义面板与词库",
                    onClick = { onNavigateToRoute(SettingsRoutes.Backup) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Backup,
                    "设置导出",
                    "将所有偏好配置、面板布局与个人词库打包导出",
                    onClick = { onNavigateToRoute(SettingsRoutes.Backup) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Restore,
                    "恢复默认",
                    "将常规设置、候选栏与外观偏好恢复为初始默认值（不删除词库与方案）",
                    onClick = { showResetDialog = true },
                    showArrow = false,
                )
            }

            HorizontalDivider()

            SettingsSection(title = "系统维护", searchKey = "性能与省电") {
                SettingsItem(
                    Icons.TwoTone.Speed,
                    "性能分析",
                    "各特性的性能与省电实测耗时分析",
                    onClick = { onNavigateToRoute(SettingsRoutes.Performance) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Storage,
                    "储存管理",
                    "查看并清理模型、词库与缓存空间",
                    onClick = { onNavigateToRoute(SettingsRoutes.StorageSpace) },
                    showArrow = true,
                    searchKey = "存储空间",
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Description,
                    "日志",
                    "查看或导出运行与崩溃诊断日志",
                    onClick = { onNavigateToRoute(SettingsRoutes.LogViewer) },
                    showArrow = true,
                    searchKey = "日志查看器",
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                AppLanguageItem()
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("恢复默认设置？") },
            text = { Text("将重置候选栏排序、输入手势、样式与音效偏好为默认值，您的词库与导入方案不会被删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        KeyboardInputPreferences().save(context)
                        CandidateBarLayoutConfig.reset(context)
                        SettingsPreferences.resetKeyboardBottomCalibration(context)
                        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "已恢复默认设置", android.widget.Toast.LENGTH_SHORT).show()
                    },
                ) { Text("确定恢复") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("取消") }
            },
        )
    }
}

/**
 * 「设置 / 贡献（词库、手写、语音）」统一入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContributeHubScreen(
    onBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("贡献（词库、手写、语音）") },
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("contribute-hub-screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSection(title = "参与数据与模型改进", searchKey = "贡献词库") {
                SettingsItem(
                    Icons.TwoTone.VolunteerActivism,
                    "词库贡献",
                    "脱敏整理并提交常见词组与频率，改进内置词库覆盖",
                    onClick = { onNavigateToRoute(SettingsRoutes.DictContribute) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Draw,
                    "手写贡献",
                    "书写并上传脱敏笔顺与手写识别样本",
                    onClick = { onNavigateToRoute(SettingsRoutes.HandwritingContribute) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.Gesture,
                    "滑行样本贡献",
                    "采集滑行轨迹以持续提升中英文滑行识别准确率",
                    onClick = { onNavigateToRoute(SettingsRoutes.GlideContribute) },
                    showArrow = true,
                )
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsItem(
                    Icons.TwoTone.GraphicEq,
                    "语音样本与反馈",
                    "前往语音设置调试模型，或到 GitHub 提交语音识别样本建议",
                    onClick = {
                        runCatching { uriHandler.openUri("https://github.com/moriro/NyaIME/issues") }
                            .onFailure { onNavigateToRoute(SettingsRoutes.SpeechToText) }
                    },
                    showArrow = true,
                )
            }
        }
    }
}
