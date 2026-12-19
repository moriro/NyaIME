package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kingzcheung.xime.ui.keyboard.preeditTabOutline
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.kingzcheung.xime.settings.SchemaInfo
import com.kingzcheung.xime.settings.BackgroundConfig
import com.kingzcheung.xime.ui.theme.XimeTheme
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.settings.KeyboardColorsConfig
import com.kingzcheung.xime.ui.theme.KeyboardColorScheme
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.ui.theme.keyboardBackground
import com.kingzcheung.xime.ui.theme.visualMaterial
import com.kingzcheung.xime.ui.theme.VisualStyles
import com.kingzcheung.xime.ui.keyboard.legibleForTheme

/**
 * 标准设置分组容器（设置层级样式 `#fg_ys_261209045119`）：
 * 1. `labelLarge` 主标题 + 右侧可选重置按钮；
 * 2. `surfaceContainerLow` 圆角卡片（16dp 内边距 / 12dp 垂直间距）；
 * 3. 卡片内部可用 [SettingsSubGroupTitle]（`titleSmall`）划分同组子项，以 `HorizontalDivider()` 分隔；
 *    控件按「预览图 → 胶囊单选/多选（可选 `expandedContent`）→ 开关 / 滑条 → 底部跳转链接」组织。
 */
@Composable
fun SettingsSection(
    title: String,
    /** 设置搜索跳转用的定位名；标题随界面语言翻译时传中文原名，搜索仍能找到这里。 */
    searchKey: String = title,
    /** 提供时在分组标题右侧显示「重置」图标按钮。 */
    onReset: (() -> Unit)? = null,
    resetContentDescription: String = "重置$title",
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            if (onReset != null) {
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.size(28.dp).testTag("section-reset:$searchKey"),
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = resetContentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 0.dp
        ) {
            Column(Modifier.settingsSearchAnchor(searchKey)
                .visualMaterial(VisualStyles.current, 12.dp, level = com.kingzcheung.xime.ui.theme.MaterialLevel.RAISED), content = content)
        }
    }
}

/** 卡片内子分组标题（遵循 `#fg_ys_261209045119` 层次标准：`titleSmall`）。 */
@Composable
internal fun SettingsSubGroupTitle(
    title: String,
    modifier: Modifier = Modifier,
    searchKey: String? = null,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        modifier = if (searchKey != null) modifier.settingsSearchAnchor(searchKey) else modifier,
    )
}

/**
 * 列表页（词库、布局管理、已安装的方案）的一行：和 [SettingsSection] 同一种底色和圆角。每行单独放进 LazyColumn，
 * 组里第一行圆上边、最后一行圆下边，中间用和首页一样的细分隔线，几行连起来就是一张卡片，长列表也不用一次排完。
 */
@Composable
internal fun SettingsGroupRow(index: Int, count: Int, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val radius = 12.dp
    val top = if (index == 0) radius else 0.dp
    val bottom = if (index >= count - 1) radius else 0.dp
    Column(modifier.fillMaxWidth()
        .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        if (index > 0) SettingsRowDivider()
        content()
    }
}

/** 卡片里两行之间的分隔线，和设置首页相同。 */
@Composable
internal fun SettingsRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier.padding(start = 16.dp), thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

/** 卡片上方的组名，和 [SettingsSection] 的标题同一个样子。 */
@Composable
internal fun SettingsGroupTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp, bottom = 8.dp))
}

/** 卡片下面的一句说明：小字、次要色。提醒色只留给真正的警告。[jumps] 里列出的「」指路点一下跳到那一项（见 [settingsJumpText]）。 */
@Composable
internal fun SettingsNote(text: String, modifier: Modifier = Modifier, jumps: List<String> = emptyList()) {
    Text(settingsJumpText(text, jumps, MaterialTheme.colorScheme.primary), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier.padding(horizontal = 4.dp, vertical = 4.dp))
}

/** 卡片里的一行：标题、灰色第二行，右边放这一行的开关或按钮。和 [SettingsItem] 同样的字号字重，只是不带图标。 */
@Composable
internal fun SettingsListRow(title: String, detail: String, modifier: Modifier = Modifier,
                             /** 灰字要提醒时换的颜色（如词库超出正常的代价）；不填是平常的灰字。 */
                             detailColor: Color = Color.Unspecified,
                             trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall,
                color = detailColor.takeOrElse { MaterialTheme.colorScheme.onSurfaceVariant })
        }
        trailing()
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    showArrow: Boolean = false,
    externalJump: Boolean = false,
    /** 右侧状态小字，如「已设置」「未连接」或当前主题名；[statusTone] 决定颜色。 */
    status: String? = null,
    statusTone: SettingsStatusTone = SettingsStatusTone.NEUTRAL,
    /** 搜索定位和测试标签用的名字，见 [SettingsSection]。 */
    searchKey: String = title,
    /** 与某项设置冲突时在下方显示可点击跳转的「与「...」冲突」。 */
    conflictWith: String? = null,
    conflictDetail: String? = null,
    /** 设置存在已知限制或注意事项时在下方显示小字说明。 */
    issueNote: String? = null,
) {
    Row(
        modifier = Modifier
            .settingsSearchAnchor(searchKey)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (conflictWith != null) SettingsConflictNote(conflictWith, conflictDetail)
            if (!issueNote.isNullOrBlank()) SettingsIssueNote(issueNote)
        }
        if (status != null) {
            Spacer(Modifier.width(12.dp))
            Text(status, style = MaterialTheme.typography.labelMedium, color = statusTone.color(),
                maxLines = 1, modifier = Modifier.testTag("settings-status:$searchKey"))
        }
        if (externalJump) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        } else if (showArrow) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsExpandableItem(
    title: String,
    subtitle: String = "",
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    searchKey: String = title,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth().settingsSearchAnchor(searchKey)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(16.dp)
                .testTag("settings-fold:$searchKey"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "收起" else "展开",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

enum class SettingsStatusTone { OK, WARNING, NEUTRAL }

/** 绿色和提醒色按页面底色深浅取不同明度，浅色、深色与半透明玻璃底上都看得清。 */
@Composable
private fun SettingsStatusTone.color(): Color {
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    return when (this) {
        SettingsStatusTone.OK -> if (dark) Color(0xFF81C995) else Color(0xFF1E8E3E)
        SettingsStatusTone.WARNING -> MaterialTheme.colorScheme.error
        SettingsStatusTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun SettingsToggleItem(
    icon: ImageVector? = null,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: (() -> Unit)? = null,
    showArrow: Boolean = false,
    /** 被别的设置锁住时的原因（如「已被『按键角标的符号和数字：长按输入』锁定」）：开关置灰不可点，并在说明下显示这句。 */
    lockMessage: String? = null,
    /** 搜索定位用的名字，见 [SettingsSection]。 */
    searchKey: String = title,
    /** 说明里可点的「」指路，见 [settingsJumpText]。 */
    subtitleJumps: List<String> = emptyList(),
    /** 耗性能的开关：说明下面多一行实测代价（没测过不显示），见 [PerformanceCostNote]。 */
    costItem: com.kingzcheung.xime.settings.PerformanceCosts.Item? = null,
    /** [costItem] 下面再加的代价行（如同一组模糊音在九键上的代价）。 */
    extraCost: (@Composable () -> Unit)? = null,
    /** 与某项设置冲突时置灰并显示「与「...」冲突」（点击跳过去）。 */
    conflictWith: String? = null,
    conflictDetail: String? = null,
    /** 设置存在已知问题或限制时在下方显示小字说明。 */
    issueNote: String? = null,
) {
    val locked = lockMessage != null || conflictWith != null
    Row(
        modifier = Modifier
            .settingsSearchAnchor(searchKey)
            .fillMaxWidth()
            .then(
                if (locked) Modifier
                else if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier.clickable { onCheckedChange(!checked) }
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            // 说明为空时不占一行（如「启用开屏广告」，用户 11-16 要求不写说明）。
            if (subtitle.isNotEmpty()) Text(
                text = settingsJumpText(subtitle, subtitleJumps, MaterialTheme.colorScheme.primary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (conflictWith != null) SettingsConflictNote(conflictWith, conflictDetail)
            if (lockMessage != null) SettingsLockNote(lockMessage)
            if (!issueNote.isNullOrBlank()) SettingsIssueNote(issueNote)
            costItem?.let { PerformanceCostNote(it) }
            extraCost?.invoke()
        }
        // 说明写满一行时也不能贴着开关：和其他“标题＋说明＋开关”的行一样留 12dp。
        Spacer(modifier = Modifier.width(12.dp))
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = !locked,
            colors = settingsSwitchColors()
        )
    }
}

/**
 * 设置里所有可能不能拨的开关（英文始终开启、被别的设置锁住、条件不满足、正在保存）都用这套颜色：
 * Material 默认「不能拨且开着」是灰底深色滑块，深色主题下看着像关着；「不能拨且关着」的底几乎透明，
 * 深色主题下是一块近黑的槽，和旁边能拨的关着开关不像一类（10-31 走查「右半边也放 G 键」）。
 * 这里两种都照能拨时的样子调淡：开着保留主题色，关着保留灰底、描边和滑块，一眼能分清开关状态，也能看出现在拨不动。
 */
@Composable
internal fun settingsSwitchColors(): SwitchColors {
    val scheme = MaterialTheme.colorScheme
    fun faded(color: Color) = color.copy(alpha = 0.55f).compositeOver(scheme.surface)
    return SwitchDefaults.colors(
        disabledCheckedThumbColor = scheme.onPrimary,
        disabledCheckedTrackColor = faded(scheme.primary),
        disabledCheckedIconColor = faded(scheme.primary),
        disabledCheckedBorderColor = Color.Transparent,
        disabledUncheckedThumbColor = faded(scheme.outline),
        disabledUncheckedTrackColor = faded(scheme.surfaceContainerHighest),
        disabledUncheckedIconColor = faded(scheme.surfaceContainerHighest),
        disabledUncheckedBorderColor = faded(scheme.outline),
    )
}

/** 被锁住的设置下面那一行「与…冲突 / 已被…锁定」，各页统一样式。「」里写的那项设置点一下跳过去，在那边关掉就解锁。 */
@Composable
fun SettingsLockNote(message: String, modifier: Modifier = Modifier) {
    Text(settingsJumpText(message, null, MaterialTheme.colorScheme.error), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error, modifier = modifier.padding(top = 2.dp).testTag("settings-lock:$message"))
}

/** 标准化冲突提示：「与「conflictTarget」冲突」，点击「conflictTarget」可跳转并高亮目标设置。 */
@Composable
fun SettingsConflictNote(
    conflictTarget: String,
    detail: String? = null,
    modifier: Modifier = Modifier,
) {
    val text = if (detail.isNullOrBlank()) "与「$conflictTarget」冲突" else "与「$conflictTarget」冲突：$detail"
    Text(
        text = settingsJumpText(text, null, MaterialTheme.colorScheme.error),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier.padding(top = 2.dp).testTag("settings-conflict:$conflictTarget"),
    )
}

/** 设置存在问题/已知局限或注意事项时的底下小字说明。 */
@Composable
fun SettingsIssueNote(
    message: String,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val tint = if (dark) Color(0xFFFFCA7A) else Color(0xFF9A5B00)
    Text(
        text = "⚠ $message",
        style = MaterialTheme.typography.bodySmall,
        color = tint,
        modifier = modifier.padding(top = 2.dp),
    )
}

internal data class HorizontalRadioOption<T>(
    val value: T,
    val label: String,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val testTag: String? = null,
    val searchAnchor: String? = null,
)

/**
 * 横向单选控件：选项横向流式排列并自动换行，选中项下方可直接在 [expandedContent] 中展开对应的细项设置（如透明度、强度等）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> HorizontalRadioRow(
    options: List<HorizontalRadioOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    expandedContent: (@Composable (T) -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { opt ->
                val isSelected = selected == opt.value
                val bg = when {
                    !opt.enabled -> MaterialTheme.colorScheme.surfaceContainerLowest
                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val borderColor = when {
                    isSelected -> primary
                    !opt.enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val fgColor = when {
                    !opt.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = bg,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .heightIn(min = if (opt.subtitle != null) 48.dp else 38.dp)
                        .clip(RoundedCornerShape(50))
                        .let { m -> if (opt.searchAnchor != null) m.settingsSearchAnchor(opt.searchAnchor) else m }
                        .selectable(
                            selected = isSelected,
                            enabled = opt.enabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(opt.value) },
                        )
                        .let { m -> if (opt.testTag != null) m.testTag(opt.testTag) else m },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = if (opt.subtitle == null) Alignment.CenterHorizontally else Alignment.Start,
                    ) {
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!opt.subtitle.isNullOrEmpty()) {
                            Text(
                                text = opt.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (opt.enabled) 0.85f else 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (opt.enabled) 1f else 0.55f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        if (expandedContent != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    expandedContent(selected)
                }
            }
        }
    }
}

internal data class HorizontalCheckboxOption<T>(
    val value: T,
    val label: String,
    val checked: Boolean,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val testTag: String? = null,
    val searchAnchor: String? = null,
)

/**
 * 横向多选控件：选项横向流式排列并自动换行，勾选后下方可直接在 [expandedContent] 中展开对应的细项设置。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> HorizontalCheckboxRow(
    options: List<HorizontalCheckboxOption<T>>,
    onToggle: (T, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    expandedContent: (@Composable () -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { opt ->
                val bg = when {
                    !opt.enabled -> MaterialTheme.colorScheme.surfaceContainerLowest
                    opt.checked -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val borderColor = when {
                    opt.checked -> primary
                    !opt.enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val fgColor = when {
                    !opt.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    opt.checked -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = bg,
                    border = BorderStroke(if (opt.checked) 1.5.dp else 1.dp, borderColor),
                    modifier = Modifier
                        .heightIn(min = if (opt.subtitle != null) 48.dp else 38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .let { m -> if (opt.searchAnchor != null) m.settingsSearchAnchor(opt.searchAnchor) else m }
                        .toggleable(
                            value = opt.checked,
                            enabled = opt.enabled,
                            role = Role.Checkbox,
                            onValueChange = { onToggle(opt.value, it) },
                        )
                        .let { m -> if (opt.testTag != null) m.testTag(opt.testTag) else m },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (opt.checked) FontWeight.SemiBold else FontWeight.Medium,
                                color = fgColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!opt.subtitle.isNullOrEmpty()) {
                                Text(
                                    text = opt.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (opt.checked) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = if (opt.enabled) 0.85f else 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (opt.enabled) 1f else 0.55f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (expandedContent != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    expandedContent()
                }
            }
        }
    }
}

@Composable
fun SchemaItem(
    schema: SchemaInfo,
    isSelected: Boolean,
    isDownloaded: Boolean,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    onDownload: () -> Unit,
    onUpdate: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isDownloaded && !isLoading, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = schema.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (!isDownloaded) MaterialTheme.colorScheme.outline
                else if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            if (schema.description.isNotEmpty()) {
                Text(
                    text = schema.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (schema.version.isNotEmpty()) {
                    Text(
                        text = "版本: ${schema.version}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                if (schema.author.isNotEmpty()) {
                    Text(
                        text = "作者: ${schema.author}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                if (!isDownloaded) {
                    Text(
                        text = "未下载",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        if (!isDownloaded) {
            OutlinedButton(
                onClick = onDownload,
                enabled = !isLoading,
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(if (isLoading) "下载中" else "下载")
            }
        } else {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "已选择",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            OutlinedButton(
                onClick = onUpdate,
                enabled = !isLoading,
                shape = RoundedCornerShape(50)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(if (isLoading) "更新中" else "更新")
            }
        }
    }
}

@Composable
fun SchemaSelectDialog(
    schemas: List<SchemaInfo>,
    currentSchema: String,
    onSchemaSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择输入方案") },
        text = {
            Column {
                schemas.forEach { schema ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (currentSchema != schema.schemaId) {
                                    onSchemaSelected(schema.schemaId)
                                    onDismiss()
                                } else {
                                    onDismiss()
                                }
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = schema.schemaId == currentSchema,
                            onClick = {
                                if (currentSchema != schema.schemaId) {
                                    onSchemaSelected(schema.schemaId)
                                    onDismiss()
                                } else {
                                    onDismiss()
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = schema.name, fontWeight = FontWeight.Medium)
                            Text(
                                text = schema.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("确定")
            }
        }
    )
}

@Composable
fun ThemeCard(
    title: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSystem: Boolean = false,
    accentColor: Color? = null,
    keyBgColor: Color? = null,
) {
    val backgroundColor = if (isDark) Color(0xFF202124) else Color(0xFFE8EAED)
    val keyColor = keyBgColor ?: if (isDark) Color(0xFF35363A) else Color(0xFFFFFFFF)
    val specialKeyColor = accentColor ?: if (isDark) Color(0xFF4A4A4A) else Color(0xFFD3E3FD)
    val textColor = if (isDark) Color(0xFFE8EAED) else Color(0xFF202124)
    val candidateBarColor = if (isDark) Color(0xFF2D2D2D) else Color(0xFFF8F9FA)

    Column(
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 0.dp,
            onClick = onClick
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp)
            ) {
                if (isSystem) {
                    // 跟随系统: 左半浅色 + 右半深色
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // 左半浅色
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                                    .background(Color(0xFFE8EAED))
                                    .padding(3.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFF8F9FA))
                                            .padding(horizontal = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(accentColor ?: Color(0xFF1A73E8))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color.White)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(1.dp))
                            // 右半深色
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                                    .background(Color(0xFF202124))
                                    .padding(3.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFF2D2D2D))
                                            .padding(horizontal = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(1.dp))
                                                .background(Color(0xFF8AB4F8))
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFF35363A))
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(backgroundColor)
                            .padding(4.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(candidateBarColor)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(16.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            accentColor ?: if (isDark) Color(0xFF8AB4F8) else Color(
                                                0xFF1A73E8
                                            )
                                        )
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            repeat(3) { rowIndex ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .padding(vertical = 1.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val keysInRow = if (rowIndex == 2) 3 else 10
                                    repeat(keysInRow) { keyIndex ->
                                        val isSpecialKey =
                                            (rowIndex == 2 && (keyIndex == 0 || keyIndex == 2))
                                        val isSpaceKey = (rowIndex == 2 && keyIndex == 1)
                                        Box(
                                            modifier = Modifier
                                                .weight(if (isSpaceKey) 4f else 1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (isSpecialKey) specialKeyColor else keyColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CodeDisplayCard(
    title: String,
    isSelected: Boolean,
    showCodeInInputBox: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val selectedBg = primary.copy(alpha = 0.15f)

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = primary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp,
                onClick = onClick
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    0.5.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (showCodeInInputBox) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "NyaIME shu ru fa",
                                        fontSize = 12.sp,
                                        color = onSurface,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.width(1.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(13.dp)
                                            .background(primary)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 0.dp)
                            ) {
                                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text(
                                        "shu ru fa",
                                        fontSize = 10.sp,
                                        lineHeight = 1.sp,
                                        color = onSurface.copy(alpha = 0.6f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(selectedBg)
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "输入法",
                                            fontSize = 13.sp,
                                            color = primary,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "力学",
                                        fontSize = 13.sp,
                                        color = onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) primary else onSurface
            )
        }
    }
}

/**
 * 「拼音位置」的图例卡（11-20 他要的「同样需要设置图例」，和上面「编码显示」两张卡同一种样子）：
 * 上面是应用的输入框，下面是键盘顶（候选栏和一排键），拼音画在各自的位置。
 * [style] 取 SettingsPreferences.PREEDIT_STYLE_*（气泡、圆角小签、贴边方块、顶上一行），[align] 取 PREEDIT_ALIGN_*。
 */
@Composable
fun PreeditStyleCard(
    title: String,
    style: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    align: String = com.kingzcheung.xime.settings.SettingsPreferences.PREEDIT_ALIGN_LEFT,
    testTag: String = "preedit-style:$style",
) {
    val palette = rememberPreviewPalette()
    val preeditBubbleOpacity = com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences().preeditBubbleOpacity
    val primary = palette.accent
    val onSurface = palette.text
    val app = MaterialTheme.colorScheme.surfaceVariant
    val keyboard = palette.surface
    val key = palette.key.copy(alpha = preeditBubbleOpacity.coerceIn(0.2f, 1f))
    val prefs = com.kingzcheung.xime.settings.SettingsPreferences
    val bubble = style == prefs.PREEDIT_STYLE_BUBBLE
    val strip = style == prefs.PREEDIT_STYLE_STRIP
    val block = style == prefs.PREEDIT_STYLE_BLOCK
    val left = align == prefs.PREEDIT_ALIGN_LEFT
    val right = align == prefs.PREEDIT_ALIGN_RIGHT
    // 贴在键盘上的靠边时，键盘那一角画成直角（实际键盘上那一角的圆角被补平）。
    // 整行是键盘自己多出来的一行（11-23），键盘照旧两角圆、整块加高，不另画一条。
    val keyboardCorner = 6.dp
    val keyboardShape = RoundedCornerShape(
        topStart = if (!strip && !bubble && left) 0.dp else keyboardCorner,
        topEnd = if (!strip && !bubble && right) 0.dp else keyboardCorner)
    Column(modifier = modifier.testTag(testTag)) {
        Box(Modifier.fillMaxWidth().weight(1f)
            .then(if (isSelected) Modifier.border(2.dp, primary, RoundedCornerShape(12.dp)) else Modifier)) {
            Surface(onClick = onClick, modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp) {
                Column(Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(6.dp))
                    .background(app)) {
                    // 应用的输入框
                    Box(Modifier.padding(5.dp).fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp)))
                    Spacer(Modifier.weight(1f))
                    // 键盘上方，按实际键盘的比例画（小签 26dp、方块 36dp、候选栏约 40dp）：
                    // 气泡隔开一点、圆角、按键色、带边框；小签贴着键盘、键盘同色、矮、只圆上两角（贴边那角直角）、宽度跟拼音走；
                    // 方块直角、高出小签一截、字大；顶上一行整行宽、和键盘连成一体。
                    val tabShape = when {
                        bubble -> RoundedCornerShape(4.dp)
                        strip -> RoundedCornerShape(topStart = keyboardCorner, topEnd = keyboardCorner)
                        block -> RoundedCornerShape(0.dp)
                        else -> RoundedCornerShape(topStart = if (left) 0.dp else 5.dp, topEnd = if (right) 0.dp else 5.dp)
                    }
                    val tabHeight = when {
                        bubble -> null
                        block -> 18.dp
                        else -> 12.dp
                    }
                    val horizontal = when {
                        strip -> Alignment.Start
                        left -> Alignment.Start
                        right -> Alignment.End
                        else -> Alignment.CenterHorizontally
                    }
                    if (!strip) Box(Modifier.align(horizontal)
                        .padding(start = if (bubble && left) 4.dp else 0.dp, end = if (bubble && right) 4.dp else 0.dp,
                            bottom = if (bubble) 4.dp else 0.dp)
                        .then(if (strip) Modifier.fillMaxWidth() else Modifier)
                        .then(if (tabHeight != null) Modifier.height(tabHeight) else Modifier)
                        .clip(tabShape)
                        .background(if (bubble) key else keyboard)
                        .then(if (bubble) Modifier.border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(4.dp))
                            // 和键盘上一样沿上边和两侧描细线（底边接键盘），形状一眼看得出。
                            else Modifier.preeditTabOutline(onSurface.copy(alpha = com.kingzcheung.xime.ui.keyboard.PREEDIT_TAB_OUTLINE_ALPHA),
                                if (strip) keyboardCorner else if (block || left) 0.dp else 5.dp,
                                if (strip) keyboardCorner else if (block || right) 0.dp else 5.dp))
                        .padding(horizontal = if (block) 7.dp else if (strip) 6.dp else 4.dp, vertical = if (bubble) 2.dp else 0.dp),
                        contentAlignment = when {
                            !strip || left -> Alignment.CenterStart
                            right -> Alignment.CenterEnd
                            else -> Alignment.Center
                        }) {
                        Text("shu'ru'fa", fontSize = if (block) 12.sp else if (bubble) 10.sp else 9.sp,
                            lineHeight = if (block) 13.sp else 11.sp, color = onSurface, maxLines = 1)
                    }
                    // 键盘：（整行时多一行拼音）+ 候选栏 + 一排键
                    Column(Modifier.fillMaxWidth().clip(keyboardShape).background(keyboard)
                        .padding(horizontal = 4.dp, vertical = 3.dp)) {
                        if (strip) Box(Modifier.fillMaxWidth().height(12.dp).padding(horizontal = 2.dp),
                            contentAlignment = when {
                                left -> Alignment.CenterStart
                                right -> Alignment.CenterEnd
                                else -> Alignment.Center
                            }) {
                            Text("shu'ru'fa", fontSize = 9.sp, lineHeight = 11.sp, color = onSurface, maxLines = 1)
                        }
                        Row(Modifier.fillMaxWidth().height(18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(primary.copy(alpha = 0.15f))
                                .padding(horizontal = 3.dp)) {
                                Text("输入法", fontSize = 11.sp, color = primary, fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("力学", fontSize = 11.sp, color = onSurface, maxLines = 1)
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(6) { Box(Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(2.dp)).background(key)) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) primary else onSurface, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1)
    }
}

// ========== Previews ==========

@Preview(name = "CodeDisplayCard - 选中+显示码")
@Composable
fun CodeDisplayCardPreview_SelectedWithCode() {
    XimeTheme {
        CodeDisplayCard(
            title = "NyaIME",
            isSelected = true,
            showCodeInInputBox = true,
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .height(160.dp)
        )
    }
}

@Preview(name = "CodeDisplayCard - 不显示码")
@Composable
fun CodeDisplayCardPreview_NotSelectedNoCode() {
    XimeTheme {
        CodeDisplayCard(
            title = "NyaIME",
            isSelected = true,
            showCodeInInputBox = false,
            onClick = {},
            modifier = Modifier
                .padding(16.dp)
                .height(160.dp)
        )
    }
}

@Composable
fun CommentDisplayCard(
    title: String,
    isSelected: Boolean,
    showComment: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(modifier = modifier) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onClick() }
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.dp,
                                color = primary,
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(primary.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "输入法",
                                        fontSize = 14.sp,
                                        color = primary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    if (showComment) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "ltif",
                                            fontSize = 9.sp,
                                            color = onSurface.copy(alpha = 0.5f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "力学",
                                fontSize = 14.sp,
                                color = onSurface,
                                maxLines = 1
                            )
                            if (showComment) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "lixue",
                                    fontSize = 9.sp,
                                    color = onSurface.copy(alpha = 0.5f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) primary else onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Preview(name = "CommentDisplayCard - 显示注释", heightDp = 120)
@Composable
fun CommentDisplayCardPreview_Show() {
    XimeTheme {
        CommentDisplayCard(
            title = "显示",
            isSelected = true,
            showComment = true,
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(10.dp)
        )
    }
}

@Preview(name = "CommentDisplayCard - 隐藏注释", heightDp = 120)
@Composable
fun CommentDisplayCardPreview_Hide() {
    XimeTheme {
        CommentDisplayCard(
            title = "隐藏",
            isSelected = false,
            showComment = false,
            onClick = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(10.dp)
        )
    }
}


@Composable
fun KeyboardThemeCard(
    theme: KeyboardColorScheme,
    glass: com.kingzcheung.xime.settings.FrostedGlassProfiles,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    previewDark: Boolean? = null,
    previewAspectRatio: Float = 1.75f,
) {
    val kbColors = KeysConfigHelper.getKeyboardColors()
    val selectionColor = MaterialTheme.colorScheme.primary
    val swatchColor = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) theme.accentDark else theme.accentLight
    val longToColor: (Long) -> Color = { if (it > 0xFFFFFF) Color(it) else Color(0xFF000000 or it) }
    val globalKeyBgLight = KeyboardThemes.getKeyBgColorOverride(theme.id, false)
        ?: longToColor(kbColors.keyBgColor)
    val globalKeyBgDark = KeyboardThemes.getKeyBgColorOverride(theme.id, true)
        ?: longToColor(kbColors.keyBgColorDark)
    Column(
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(previewAspectRatio)
                .then(
                    if (isSelected) {
                        Modifier.border(
                            width = 2.dp,
                            color = selectionColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 0.dp,
            onClick = onClick
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (previewDark != true) ThemeHalfPreview(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        glass = glass.light.legibleForTheme(theme.id, false),
                        keyboardBackground = theme.keyboardBackground,
                        isDark = false,
                        fallbackBg = theme.keyboardBgLight,
                        candidateBarColor = theme.candidateBarBgLight,
                        accentColor = theme.accentLight,
                        keyColor = globalKeyBgLight,
                        specialKeyColor = com.kingzcheung.xime.ui.theme.resolvedSpecialKeyColor(theme, false, kbColors.specialKeyBgColor?.let(longToColor)),
                        enterKeyColor = KeyboardThemes.getEnterKeyColor(theme.id, false),
                        isLeft = true,
                        single = previewDark != null,
                    )
                    if (previewDark != false) ThemeHalfPreview(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        glass = glass.dark.legibleForTheme(theme.id, true),
                        keyboardBackground = theme.keyboardBackground,
                        isDark = true,
                        fallbackBg = theme.keyboardBgDark,
                        candidateBarColor = theme.candidateBarBgDark,
                        accentColor = theme.accentDark,
                        keyColor = globalKeyBgDark,
                        specialKeyColor = com.kingzcheung.xime.ui.theme.resolvedSpecialKeyColor(theme, true, kbColors.specialKeyBgColorDark?.let(longToColor)),
                        enterKeyColor = KeyboardThemes.getEnterKeyColor(theme.id, true),
                        isLeft = false,
                        single = previewDark != null,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(swatchColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title ?: theme.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) selectionColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ThemeHalfPreview(
    modifier: Modifier = Modifier,
    glass: com.kingzcheung.xime.settings.FrostedGlassConfig,
    keyboardBackground: BackgroundConfig?,
    isDark: Boolean,
    fallbackBg: Color,
    candidateBarColor: Color,
    accentColor: Color,
    keyColor: Color,
    specialKeyColor: Color,
    enterKeyColor: Color,
    isLeft: Boolean,
    single: Boolean = false,
) {
    val shape = when {
        single -> RoundedCornerShape(8.dp)
        isLeft -> RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
        else -> RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
    }
    Box(
        modifier = modifier
            .clip(shape)
            // 玻璃预览透出同明暗的页面，而不是卡片本身的底色（与键盘实际效果一致）。
            .then(if (glass.enabled) Modifier.background(glassPreviewHost(isDark)) else Modifier)
            .keyboardBackground(keyboardBackground, isDark, fallbackBg, glass)
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .padding(horizontal = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLeft) {
                    Box(
                        modifier = Modifier
                            .width(16.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            repeat(3) { rowIndex ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    val keysInRow = if (rowIndex == 2) 2 else 5
                    repeat(keysInRow) { keyIndex ->
                        val isSpecial =
                            (isLeft && rowIndex == 2 && (keyIndex == 0)) || (!isLeft && rowIndex == 2 && keyIndex == 1)
                        val isSpace = (rowIndex == 2 && keyIndex == if (isLeft) 1 else 0)
                        Box(
                            modifier = Modifier
                                .weight(if (isSpace) 3f else 1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(com.kingzcheung.xime.ui.keyboard.frostedKeyColor(when {
                                    !isLeft && rowIndex == 2 && keyIndex == 1 -> enterKeyColor
                                    isSpecial -> specialKeyColor
                                    else -> keyColor
                                }, if (isDark) Color.White else Color.Black, glass))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CandidateTextSizeCard(
    candidateTextSize: Float,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(
                        "shu ru fa",
                        fontSize = 10.sp,
                        lineHeight = 1.sp,
                        color = onSurface.copy(alpha = 0.6f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(primary.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "输入法",
                            fontSize = candidateTextSize.sp,
                            color = primary,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "力学",
                        fontSize = candidateTextSize.sp,
                        color = onSurface,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Preview(name = "CandidateTextSizeCard - default")
@Composable
fun CandidateTextSizeCardPreview() {
    XimeTheme {
        CandidateTextSizeCard(
            candidateTextSize = 19f,
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        )
    }
}

internal data class FontStyleConfig(
    val choice: String = com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SYSTEM,
    val sizeScale: Float = 1f,
    val weight: Int = 400,
    val alpha: Float = 1f,
)

/**
 * 统一样式偏好的字体选择与样式（大小、粗细、透明度）编辑块。
 */
@Composable
internal fun FontStyleSelectorCard(
    title: String,
    value: FontStyleConfig,
    allowInheritMain: Boolean,
    importedFonts: List<String>,
    onValueChange: (FontStyleConfig) -> Unit,
    onImportFontClick: () -> Unit,
    onDeleteImportedFont: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    showStyleSliders: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val builtinOptions = buildList {
        if (allowInheritMain) add("inherit" to "与主字体一致")
        add(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SYSTEM to "系统默认")
        add(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SERIF to "衬线")
        add(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_SANS to "非衬线")
        add(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_MONOSPACE to "等宽")
        importedFonts.forEach { fileName ->
            val key = com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_CUSTOM_PREFIX + fileName
            add(key to com.kingzcheung.xime.ui.keyboard.AppFonts.customFontDisplayName(key))
        }
    }
    val currentLabel = builtinOptions.firstOrNull { it.first == value.choice }?.second
        ?: com.kingzcheung.xime.ui.keyboard.AppFonts.customFontDisplayName(value.choice).ifBlank { value.choice }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .settingsSearchAnchor(title, bleed = 16.dp, bleedVertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("font-picker:$title"),
                ) {
                    Text(currentLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    builtinOptions.forEach { (id, label) ->
                        val isImported = id.startsWith(com.kingzcheung.xime.ui.keyboard.AppFonts.FONT_CUSTOM_PREFIX)
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                expanded = false
                                onValueChange(value.copy(choice = id))
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (value.choice == id) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    if (isImported && onDeleteImportedFont != null) {
                                        IconButton(
                                            onClick = { onDeleteImportedFont(id) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "删除字体",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("+ 导入字体 (ttf/otf)", color = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            expanded = false
                            onImportFontClick()
                        },
                    )
                }
            }
        }
        val isInherited = allowInheritMain && value.choice == "inherit"
        if (showStyleSliders && !isInherited) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("大小", style = MaterialTheme.typography.bodySmall)
                    Text("${(value.sizeScale * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = value.sizeScale.coerceIn(0.7f, 1.5f),
                    onValueChange = { s ->
                        val snapped = (kotlin.math.round(s * 20f) / 20f).coerceIn(0.7f, 1.5f)
                        onValueChange(value.copy(sizeScale = snapped))
                    },
                    valueRange = 0.7f..1.5f,
                    steps = 15,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("粗细", style = MaterialTheme.typography.bodySmall)
                    Text("${value.weight}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = value.weight.coerceIn(100, 900).toFloat(),
                    onValueChange = { w ->
                        val snapped = ((kotlin.math.round(w / 100f) * 100f).toInt()).coerceIn(100, 900)
                        onValueChange(value.copy(weight = snapped))
                    },
                    valueRange = 100f..900f,
                    steps = 7,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("不透明度", style = MaterialTheme.typography.bodySmall)
                    Text("${(value.alpha * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = value.alpha.coerceIn(0.1f, 1f),
                    onValueChange = { a ->
                        val snapped = (kotlin.math.round(a * 20f) / 20f).coerceIn(0.1f, 1f)
                        onValueChange(value.copy(alpha = snapped))
                    },
                    valueRange = 0.1f..1f,
                    steps = 17,
                )
            }
        }
    }
}
