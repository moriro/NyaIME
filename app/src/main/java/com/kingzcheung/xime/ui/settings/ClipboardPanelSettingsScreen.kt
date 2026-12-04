package com.kingzcheung.xime.ui.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.twotone.ContentPaste
import androidx.compose.material.icons.twotone.Folder
import androidx.compose.material.icons.twotone.PhotoLibrary
import androidx.compose.material.icons.twotone.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kingzcheung.xime.clipboard.ClipboardGroupStore
import com.kingzcheung.xime.clipboard.ClipboardImages
import com.kingzcheung.xime.clipboard.ImageAccessActivity
import com.kingzcheung.xime.settings.PerformanceCosts
import com.kingzcheung.xime.clipboard.CLIPBOARD_IMAGE_HEIGHT_KEY
import com.kingzcheung.xime.clipboard.CLIPBOARD_SHOW_IN_BAR_KEY
import com.kingzcheung.xime.clipboard.clipboardShowsInCandidateBar
import com.kingzcheung.xime.clipboard.ClipboardImageHeight
import com.kingzcheung.xime.clipboard.clipboardImageHeight
import com.kingzcheung.xime.clipboard.CLIPBOARD_RECENT_IMAGE_COUNT_KEY
import com.kingzcheung.xime.clipboard.ClipboardRecentImageCounts
import com.kingzcheung.xime.clipboard.clipboardRecentImageCount
import com.kingzcheung.xime.ui.menubar.CLIPBOARD_CARD_MAX_LINES_KEY
import com.kingzcheung.xime.ui.menubar.CLIPBOARD_CLOSE_AFTER_PASTE_KEY
import com.kingzcheung.xime.ui.menubar.CLIPBOARD_PASTE_TO_TOP_KEY
import com.kingzcheung.xime.ui.menubar.clipboardCardMaxLines
import com.kingzcheung.xime.ui.menubar.clipboardClosesAfterPaste

/**
 * 剪贴板面板 (用户 11-03：剪贴板的几个小菜单要有一个实体的设置页)：⋯ 菜单里的两个开关 (最近截图、
 * 上屏后自动关闭剪贴板)、分组，和原来在「剪贴板与同步」里的卡片行数、历史记录放在一页。
 * 和面板菜单是同一个值，哪边改都一样。多选、新增、添加图片、拍照识别、同步、清空未固定是对眼前记录的操作，留在菜单里。
 *
 * 用户 11-15：这页改名「剪贴板」，从设置首页直接进；验证码、敏感内容、导出导入从原「剪贴板与同步」挪来，
 * 同步本身是插件，这里只放一个跳到「剪贴板同步」的入口。设置项名字和值都没变。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipboardPanelSettingsContent(onBack: () -> Unit, onNavigateToGroups: () -> Unit, onNavigateToSync: () -> Unit = {}) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text("剪贴板") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).settingsVerticalScroll(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ClipboardPanelDisplaySettings(onNavigateToGroups)
            ClipboardPasteSettings()
            ClipboardHistoryLimitsSetting()
            // 下面几项原来在「剪贴板与同步」页，原样挪来。
            VerificationCodeSettings()
            ClipboardSensitiveSetting()
            SettingsSection(title = "同步", content = {
                SettingsItem(
                    icon = Icons.TwoTone.Sync,
                    title = "剪贴板同步",
                    subtitle = "扫码连接电脑，和其他手机、平板互相同步",
                    onClick = onNavigateToSync,
                    showArrow = true,
                )
            })
            ClipboardExportSetting()
            ClipboardImportSetting()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ClipboardPanelDisplaySettings(onNavigateToGroups: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("clipboard_board", Context.MODE_PRIVATE) }
    var lines by remember { mutableStateOf(clipboardCardMaxLines(prefs.getInt(CLIPBOARD_CARD_MAX_LINES_KEY, 4))) }
    var textPercent by remember { mutableStateOf(com.kingzcheung.xime.ui.menubar.clipboardCardTextPercent(
        prefs.getInt(com.kingzcheung.xime.ui.menubar.CLIPBOARD_CARD_TEXT_SIZE_KEY, 100))) }
    var imageHeight by remember { mutableStateOf(clipboardImageHeight(prefs.getString(CLIPBOARD_IMAGE_HEIGHT_KEY, null))) }
    var imageCount by remember { mutableStateOf(clipboardRecentImageCount(prefs.getInt(CLIPBOARD_RECENT_IMAGE_COUNT_KEY, 4))) }
    val groups by remember(context) { ClipboardGroupStore.getInstance(context) }.state.collectAsState()
    val images = remember(context) { ClipboardImages.getInstance(context) }
    // Same value as 启用/关闭最近截图 in the clipboard's ⋯ menu; the permission answer comes back on resume.
    val screenshotsOn by images.photoAccess.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { images.refresh() }
    SettingsSection(title = "显示", content = {
        SettingsItem(
            icon = Icons.TwoTone.Folder,
            title = "剪贴板分组",
            subtitle = "分类和自建分组",
            onClick = onNavigateToGroups,
            showArrow = true,
            status = groups.groups.size.takeIf { it > 0 }?.let { "$it 个" },
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NumericSliderRow(
                title = "卡片显示行数",
                subtitle = "每条记录最多显示几行文字",
                value = lines.toFloat(),
                valueRange = 1f..12f,
                step = 1f,
                unit = "行",
                defaultValue = 4f,
                sliderTag = "clipboard-card-lines-slider",
                onValueChange = {
                    val next = kotlin.math.round(it).toInt().coerceIn(1, 12)
                    lines = next
                    prefs.edit().putInt(CLIPBOARD_CARD_MAX_LINES_KEY, next).apply()
                },
                onValueChangeFinished = {
                    prefs.edit().putInt(CLIPBOARD_CARD_MAX_LINES_KEY, lines).apply()
                },
                modifier = Modifier.settingsSearchAnchor("卡片显示行数"),
            )
            androidx.compose.material3.HorizontalDivider()
            NumericSliderRow(
                title = "卡片文字大小",
                subtitle = "只改剪贴板记录里的字，候选和按键不变",
                value = textPercent.toFloat(),
                valueRange = 80f..160f,
                step = 5f,
                unit = "%",
                defaultValue = 100f,
                sliderTag = "clipboard-card-text-slider",
                onValueChange = { textPercent = (kotlin.math.round(it / 5f) * 5).toInt().coerceIn(80, 160) },
                onValueChangeFinished = {
                    prefs.edit().putInt(com.kingzcheung.xime.ui.menubar.CLIPBOARD_CARD_TEXT_SIZE_KEY, textPercent).apply()
                },
                modifier = Modifier.settingsSearchAnchor("卡片文字大小"),
            )
            androidx.compose.material3.HorizontalDivider()
            val heightOrder = remember {
                listOf(
                    ClipboardImageHeight.LOW,
                    ClipboardImageHeight.RATIO,
                    ClipboardImageHeight.STANDARD,
                    ClipboardImageHeight.FULL,
                )
            }
            var heightIndex by remember(imageHeight) {
                mutableStateOf(heightOrder.indexOf(imageHeight).coerceAtLeast(0))
            }
            val currentHeightOption = heightOrder[heightIndex]
            NumericSliderRow(
                title = "图片高度",
                subtitle = "${currentHeightOption.label} · ${currentHeightOption.caption}",
                value = (heightIndex + 1).toFloat(),
                valueRange = 1f..4f,
                step = 1f,
                unit = "档",
                defaultValue = 4f,
                sliderTag = "clipboard-image-height-slider",
                onValueChange = {
                    val idx = (kotlin.math.round(it).toInt() - 1).coerceIn(0, heightOrder.lastIndex)
                    heightIndex = idx
                    imageHeight = heightOrder[idx]
                },
                onValueChangeFinished = {
                    prefs.edit().putString(CLIPBOARD_IMAGE_HEIGHT_KEY, heightOrder[heightIndex].key).apply()
                },
                modifier = Modifier.settingsSearchAnchor("图片高度"),
            )
            androidx.compose.material3.HorizontalDivider()
            NumericSliderRow(
                title = "显示几张图片",
                subtitle = if (imageCount == 0) "不限（「全部」显示所有最近图片）" else "「全部」里显示 $imageCount 张，0 为不限",
                value = imageCount.toFloat(),
                valueRange = 0f..20f,
                step = 1f,
                unit = "张",
                defaultValue = 4f,
                sliderTag = "clipboard-image-count-slider",
                onValueChange = { imageCount = kotlin.math.round(it).toInt().coerceIn(0, 20) },
                onValueChangeFinished = {
                    prefs.edit().putInt(CLIPBOARD_RECENT_IMAGE_COUNT_KEY, imageCount).apply()
                },
                modifier = Modifier.settingsSearchAnchor("显示几张图片"),
            )
        }
        SettingsToggleItem(
            icon = Icons.TwoTone.PhotoLibrary,
            title = "最近截图",
            subtitle = "在剪贴板里显示最近的截图",
            checked = screenshotsOn,
            onCheckedChange = { on ->
                if (!on) images.enableRecentScreenshots(false)
                else if (images.hasPhotoAccess()) images.enableRecentScreenshots(true)
                // Same permission screen as the menu; it turns the switch on when access is granted.
                else context.startActivity(Intent(context, ImageAccessActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            costItem = PerformanceCosts.Item.RECENT_SCREENSHOTS,
        )
        // 用户 11-14：不只截图，相册最近几张也要。默认关：别人用键盘时不突然露出自己的照片。
        var photosToo by remember { mutableStateOf(images.recentPhotosWanted()) }
        SettingsToggleItem(
            icon = Icons.TwoTone.PhotoLibrary,
            title = "也显示相册照片",
            subtitle = "也显示相册里最新的照片",
            checked = photosToo && screenshotsOn,
            onCheckedChange = { on ->
                photosToo = on
                images.includeRecentPhotos(on)
            },
            lockMessage = if (screenshotsOn) null else "先打开「最近截图」",
        )
    })
}

@Composable
private fun ClipboardPasteSettings() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("clipboard_board", Context.MODE_PRIVATE) }
    // Same switch as the clipboard's own ⋯ menu (same preference).
    var closeAfterPaste by remember { mutableStateOf(clipboardClosesAfterPaste(prefs)) }
    var showInBar by remember { mutableStateOf(clipboardShowsInCandidateBar(context)) }
    var pasteToTop by remember { mutableStateOf(prefs.getBoolean(CLIPBOARD_PASTE_TO_TOP_KEY, false)) }
    SettingsSection(title = "粘贴", content = {
        // 用户 11-20 转来的反馈：最新复制的内容要能选不显示。默认开，和以前一样。
        SettingsToggleItem(
            icon = Icons.TwoTone.ContentPaste,
            title = "候选栏显示刚复制的内容",
            subtitle = "复制后打开键盘，候选栏先给出刚复制的内容",
            checked = showInBar,
            onCheckedChange = {
                showInBar = it
                prefs.edit().putBoolean(CLIPBOARD_SHOW_IN_BAR_KEY, it).apply()
            },
        )
        SettingsToggleItem(
            icon = Icons.TwoTone.ContentPaste,
            title = "上屏后自动关闭剪贴板",
            subtitle = "关掉后可以连续粘贴多条",
            checked = closeAfterPaste,
            onCheckedChange = {
                closeAfterPaste = it
                prefs.edit().putBoolean(CLIPBOARD_CLOSE_AFTER_PASTE_KEY, it).apply()
            },
        )
        // #299：点选上屏后这条排回最前。默认关，顺序照复制时间。
        SettingsToggleItem(
            icon = Icons.TwoTone.ContentPaste,
            title = "粘贴后移到最前",
            subtitle = "点一条记录上屏后，这条排到最前面",
            checked = pasteToTop,
            onCheckedChange = {
                pasteToTop = it
                prefs.edit().putBoolean(CLIPBOARD_PASTE_TO_TOP_KEY, it).apply()
            },
        )
    })
}
