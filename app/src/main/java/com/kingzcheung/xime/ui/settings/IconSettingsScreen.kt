package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.theme.IconAppearance
import com.kingzcheung.xime.ui.theme.LauncherIconPreview
import com.kingzcheung.xime.ui.theme.NyaIconPreset
import com.kingzcheung.xime.util.FileLogger

internal fun changeAppearance(context: Context, onChanged: () -> Unit, change: () -> Unit) {
    try {
        change()
        onChanged()
    } catch (e: RuntimeException) {
        FileLogger.e("Appearance", "Appearance change failed", e)
        com.kingzcheung.xime.ui.i18n.UiToast.makeText(context, "图标切换失败，未保存此次选择，请重试", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IconSettingsContent(onBack: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("应用图标") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).settingsVerticalScroll().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SettingsSection(title = "应用图标") {
                Column(
                    Modifier.padding(16.dp).settingsSearchAnchor("应用图标"),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NyaIconPresetGrid(
                        selected = IconAppearance.selectedPreset,
                        onSelect = { preset ->
                            changeAppearance(context, onChanged) {
                                IconAppearance.setPreset(context, preset)
                            }
                        },
                    )
                    Text(
                        "桌面图标可能稍后才更新，位置可能会变。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (com.kingzcheung.xime.ui.caption.CaptionPlugin.isActive(context)) {
                        SettingsNote(
                            "字幕图标设置跳转至「字幕 › 桌面显示“字幕”图标」",
                            jumps = listOf("字幕 › 桌面显示“字幕”图标"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun NyaIconPresetGrid(
    selected: NyaIconPreset,
    onSelect: (NyaIconPreset) -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NyaIconPreset.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { preset ->
                    val isSelected = selected == preset
                    Column(
                        Modifier
                            .weight(1f)
                            .testTag("icon-preset-${preset.id}")
                            .semantics { this.selected = isSelected }
                            .background(
                                if (isSelected) palette.primaryContainer.copy(alpha = 0.45f)
                                else palette.surfaceContainerHigh,
                                shape,
                            )
                            .border(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) palette.primary else palette.outlineVariant,
                                shape,
                            )
                            .clickable { onSelect(preset) }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LauncherIconPreview(preset, Modifier.size(64.dp))
                        Text(
                            preset.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.onSurface,
                        )
                        Text(
                            if (isSelected) "${preset.subtitle} · 已选" else preset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
