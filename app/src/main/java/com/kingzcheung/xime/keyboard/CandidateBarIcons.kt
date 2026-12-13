package com.kingzcheung.xime.keyboard

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 收起键盘图标预设（参考 #fg-icon-261207220916 的圆润均匀描边语言）：
 * - [MINIMAL_KEYBOARD_DOWN]：圆角线框小键盘 + 下方圆润短箭头（默认）。
 * - [CLEAN_CHEVRON]：双段圆润下折角 + 底部横条，极简轻盈。
 * - [DOUBLE_CHEVRON]：双层居中圆润下折角。
 * - [CLASSIC]：Material 原版实心样式。
 */
enum class HideKeyboardIconPreset(
    val id: String,
    val label: String,
    val tagCode: String,
) {
    MINIMAL_KEYBOARD_DOWN("minimal_kb_down", "极简键盘", "默认新绘"),
    CLEAN_CHEVRON("clean_chevron", "极简下箭", "轻盈箭头"),
    DOUBLE_CHEVRON("double_chevron", "双层收起", "双下箭头"),
    CLASSIC("classic", "经典默认", "原版样式"),
    ;

    companion object {
        fun fromId(id: String?): HideKeyboardIconPreset =
            entries.firstOrNull { it.id == id } ?: MINIMAL_KEYBOARD_DOWN
    }
}

/**
 * 候选栏辅助图标预设（展开/收起、关闭、返回，统一描边粗细与圆角语言）：
 * - [ROUNDED_LINE]：参考 `#fg-icon-261207220916` 的 `1.85f` 圆润均线风格（默认）。
 * - [BOLD_CAPSULE]：`2.35f` 加粗醒目圆润描边。
 * - [CLASSIC]：Material 原版样式。
 */
enum class CandidateBarIconPreset(
    val id: String,
    val label: String,
    val tagCode: String,
) {
    ROUNDED_LINE("rounded_line", "圆润线绘", "默认新绘"),
    BOLD_CAPSULE("bold_capsule", "加粗醒目", "高辨识度"),
    CLASSIC("classic", "经典默认", "原版样式"),
    ;

    companion object {
        fun fromId(id: String?): CandidateBarIconPreset =
            entries.firstOrNull { it.id == id } ?: ROUNDED_LINE
    }
}

fun hideKeyboardIconForPreset(id: String?): ImageVector = when (HideKeyboardIconPreset.fromId(id)) {
    HideKeyboardIconPreset.MINIMAL_KEYBOARD_DOWN -> HideKeyboardMinimalIcon
    HideKeyboardIconPreset.CLEAN_CHEVRON -> HideKeyboardCleanChevronIcon
    HideKeyboardIconPreset.DOUBLE_CHEVRON -> HideKeyboardDoubleChevronIcon
    HideKeyboardIconPreset.CLASSIC -> Icons.Default.KeyboardHide
}

fun candidateExpandIconForPreset(id: String?): ImageVector = when (CandidateBarIconPreset.fromId(id)) {
    CandidateBarIconPreset.ROUNDED_LINE -> CandidateExpandRoundedIcon
    CandidateBarIconPreset.BOLD_CAPSULE -> CandidateExpandBoldIcon
    CandidateBarIconPreset.CLASSIC -> Icons.Default.KeyboardArrowDown
}

fun candidateCloseIconForPreset(id: String?): ImageVector = when (CandidateBarIconPreset.fromId(id)) {
    CandidateBarIconPreset.ROUNDED_LINE -> CandidateCloseRoundedIcon
    CandidateBarIconPreset.BOLD_CAPSULE -> CandidateCloseBoldIcon
    CandidateBarIconPreset.CLASSIC -> Icons.Default.Close
}

fun candidateBackIconForPreset(id: String?): ImageVector = when (CandidateBarIconPreset.fromId(id)) {
    CandidateBarIconPreset.ROUNDED_LINE -> CandidateBackRoundedIcon
    CandidateBarIconPreset.BOLD_CAPSULE -> CandidateBackBoldIcon
    CandidateBarIconPreset.CLASSIC -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
}

/** 参考 #fg-icon-261207220916：圆角矩形小键盘外框 + 顶部三点 + 空格条 + 下方居中向下折角。 */
val HideKeyboardMinimalIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "HideKeyboardMinimal",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(5.2f, 4.0f)
            horizontalLineTo(18.8f)
            curveTo(20.0f, 4.0f, 20.8f, 4.8f, 20.8f, 6.0f)
            verticalLineTo(12.2f)
            curveTo(20.8f, 13.4f, 20.0f, 14.2f, 18.8f, 14.2f)
            horizontalLineTo(5.2f)
            curveTo(4.0f, 14.2f, 3.2f, 13.4f, 3.2f, 12.2f)
            verticalLineTo(6.0f)
            curveTo(3.2f, 4.8f, 4.0f, 4.0f, 5.2f, 4.0f)
            close()
        }
        // 键盘点阵（第一行 4 键点 + 底部空格短线）
        for (x in listOf(6.8f, 10.25f, 13.75f, 17.2f)) {
            path(fill = fill) {
                moveTo(x, 7.6f)
                moveToRelative(-0.9f, 0f)
                arcToRelative(0.9f, 0.9f, 0f, true, true, 1.8f, 0f)
                arcToRelative(0.9f, 0.9f, 0f, true, true, -1.8f, 0f)
            }
        }
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(8.0f, 11.2f)
            horizontalLineTo(16.0f)
        }
        // 下方圆润收起箭头
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(8.5f, 17.3f)
            lineTo(12.0f, 20.6f)
            lineTo(15.5f, 17.3f)
        }
    }.build()
}

val HideKeyboardCleanChevronIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "HideKeyboardCleanChevron",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6.5f, 7.2f)
            lineTo(12.0f, 13.0f)
            lineTo(17.5f, 7.2f)
            moveTo(6.2f, 17.8f)
            horizontalLineTo(17.8f)
        }
    }.build()
}

val HideKeyboardDoubleChevronIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "HideKeyboardDoubleChevron",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.95f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6.8f, 6.8f)
            lineTo(12.0f, 11.8f)
            lineTo(17.2f, 6.8f)
            moveTo(6.8f, 12.6f)
            lineTo(12.0f, 17.6f)
            lineTo(17.2f, 12.6f)
        }
    }.build()
}

val CandidateExpandRoundedIcon: ImageVector by lazy {
    buildChevronDownIcon("CandidateExpandRounded", strokeWidth = 1.95f)
}

val CandidateExpandBoldIcon: ImageVector by lazy {
    buildChevronDownIcon("CandidateExpandBold", strokeWidth = 2.45f)
}

val CandidateCloseRoundedIcon: ImageVector by lazy {
    buildCloseIcon("CandidateCloseRounded", strokeWidth = 1.95f)
}

val CandidateCloseBoldIcon: ImageVector by lazy {
    buildCloseIcon("CandidateCloseBold", strokeWidth = 2.45f)
}

val CandidateBackRoundedIcon: ImageVector by lazy {
    buildBackIcon("CandidateBackRounded", strokeWidth = 1.95f)
}

val CandidateBackBoldIcon: ImageVector by lazy {
    buildBackIcon("CandidateBackBold", strokeWidth = 2.45f)
}

/** 预览卡片专用的清晰 Shift 箭头矢量图标（替代低辨识度 Unicode `⇧`）。 */
val PreviewShiftIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PreviewShift",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(12.0f, 4.2f)
            lineTo(4.6f, 12.2f)
            horizontalLineTo(8.8f)
            verticalLineTo(19.2f)
            horizontalLineTo(15.2f)
            verticalLineTo(12.2f)
            horizontalLineTo(19.4f)
            close()
        }
    }.build()
}

/** 预览卡片专用的清晰回车折线箭头图标（替代过细/低对比度 Unicode `↵`）。 */
val PreviewEnterIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "PreviewEnter",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(18.5f, 6.0f)
            verticalLineTo(12.2f)
            curveTo(18.5f, 13.6f, 17.5f, 14.5f, 16.0f, 14.5f)
            horizontalLineTo(6.2f)
            moveTo(9.8f, 10.6f)
            lineTo(5.6f, 14.5f)
            lineTo(9.8f, 18.4f)
        }
    }.build()
}

private fun buildChevronDownIcon(name: String, strokeWidth: Float): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6.6f, 9.4f)
            lineTo(12.0f, 15.0f)
            lineTo(17.4f, 9.4f)
        }
    }.build()

private fun buildCloseIcon(name: String, strokeWidth: Float): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.0f, 7.0f)
            lineTo(17.0f, 17.0f)
            moveTo(17.0f, 7.0f)
            lineTo(7.0f, 17.0f)
        }
    }.build()

private fun buildBackIcon(name: String, strokeWidth: Float): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(14.8f, 6.6f)
            lineTo(9.2f, 12.0f)
            lineTo(14.8f, 17.4f)
        }
    }.build()
