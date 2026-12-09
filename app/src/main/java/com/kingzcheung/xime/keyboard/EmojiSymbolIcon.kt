package com.kingzcheung.xime.keyboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 表情与符号键图标预设：
 * - [DIAGONAL_SLANT]：默认新图标，笑脸在左上、符号元素在右下，沿对角线平衡排布。
 * - [ENLARGED]：`#fg-icon-261207220916`，经典左下笑脸 + 放大加粗右上 `!#`。
 * - [CLASSIC]：`#fg-icon-261207223713`，原版左下笑脸半弧 + 右上 `!#`。
 */
enum class EmojiSymbolIconPreset(
    val id: String,
    val label: String,
    val tagCode: String,
) {
    DIAGONAL_SLANT("diagonal_slant", "对角斜放", "默认新绘"),
    ENLARGED("261207220916", "符号放大", "#fg-icon-261207220916"),
    CLASSIC("261207223713", "经典原版", "#fg-icon-261207223713"),
    ;

    companion object {
        fun fromId(id: String?): EmojiSymbolIconPreset =
            entries.firstOrNull { it.id == id } ?: DIAGONAL_SLANT
    }
}

fun emojiSymbolIconForPreset(id: String?): ImageVector = when (EmojiSymbolIconPreset.fromId(id)) {
    EmojiSymbolIconPreset.DIAGONAL_SLANT -> EmojiSymbolDiagonalIcon
    EmojiSymbolIconPreset.ENLARGED -> EmojiSymbolEnlargedIcon
    EmojiSymbolIconPreset.CLASSIC -> EmojiSymbolClassicIcon
}

/** 表情与符号结合的统一默认图标。 */
val EmojiSymbolCombinedIcon: ImageVector
    get() = EmojiSymbolDiagonalIcon

/** 默认对角斜放版：左上完整圆润笑脸 + 右下 Crisp `#!` 符号元素，对角对称、重心稳、辨识度高。 */
val EmojiSymbolDiagonalIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EmojiSymbolDiagonal",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        // 左上角圆润笑脸外圈
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.4f, 2.5f)
            arcTo(4.9f, 4.9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7.4f, 12.3f)
            arcTo(4.9f, 4.9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 7.4f, 2.5f)
        }
        // 左眼、右眼
        path(fill = fill) {
            moveTo(5.7f, 6.4f)
            moveToRelative(-0.8f, 0f)
            arcToRelative(0.8f, 0.8f, 0f, true, true, 1.6f, 0f)
            arcToRelative(0.8f, 0.8f, 0f, true, true, -1.6f, 0f)
        }
        path(fill = fill) {
            moveTo(9.1f, 6.4f)
            moveToRelative(-0.8f, 0f)
            arcToRelative(0.8f, 0.8f, 0f, true, true, 1.6f, 0f)
            arcToRelative(0.8f, 0.8f, 0f, true, true, -1.6f, 0f)
        }
        // 微笑弧线
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.45f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(5.4f, 8.8f)
            curveTo(6.1f, 10.1f, 8.7f, 10.1f, 9.4f, 8.8f)
        }
        // 中间微妙的斜分隔短撇，增强对角动感
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(13.6f, 9.4f)
            lineTo(9.8f, 14.8f)
        }
        // 右下角清晰微斜「#」号
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(15.3f, 13.0f)
            lineTo(14.1f, 21.0f)
            moveTo(19.0f, 13.0f)
            lineTo(17.8f, 21.0f)
            moveTo(12.6f, 15.6f)
            horizontalLineTo(20.9f)
            moveTo(12.2f, 18.6f)
            horizontalLineTo(20.5f)
        }
        // 右侧「!」强调点缀
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(21.8f, 12.2f)
            verticalLineTo(16.6f)
        }
        path(fill = fill) {
            moveTo(21.8f, 19.3f)
            moveToRelative(-0.85f, 0f)
            arcToRelative(0.85f, 0.85f, 0f, true, true, 1.7f, 0f)
            arcToRelative(0.85f, 0.85f, 0f, true, true, -1.7f, 0f)
        }
    }.build()
}

/** #fg-icon-261207220916 放大版：笑脸弧线保留左下，右上「!#」元素明显放大加粗。 */
val EmojiSymbolEnlargedIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EmojiSymbolEnlarged261207220916",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(10.0f, 5.4f)
            arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2.4f, 12.6f)
            arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.6f, 19.8f)
            arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15.6f, 16.9f)
        }
        path(fill = fill) {
            moveTo(6.8f, 11.2f)
            moveToRelative(-0.95f, 0f)
            arcToRelative(0.95f, 0.95f, 0f, true, true, 1.9f, 0f)
            arcToRelative(0.95f, 0.95f, 0f, true, true, -1.9f, 0f)
        }
        path(fill = fill) {
            moveTo(11.3f, 11.2f)
            moveToRelative(-0.95f, 0f)
            arcToRelative(0.95f, 0.95f, 0f, true, true, 1.9f, 0f)
            arcToRelative(0.95f, 0.95f, 0f, true, true, -1.9f, 0f)
        }
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.55f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(6.3f, 14.3f)
            curveTo(7.2f, 15.9f, 10.9f, 15.9f, 11.8f, 14.3f)
        }
        // 放大的「!」
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(13.9f, 2.3f)
            verticalLineTo(8.0f)
        }
        path(fill = fill) {
            moveTo(13.9f, 10.7f)
            moveToRelative(-1.05f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, 2.1f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, -2.1f, 0f)
        }
        // 放大的「#」
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(18.1f, 2.6f)
            lineTo(16.9f, 11.4f)
            moveTo(21.3f, 2.6f)
            lineTo(20.1f, 11.4f)
            moveTo(16.0f, 5.4f)
            horizontalLineTo(22.2f)
            moveTo(15.6f, 8.8f)
            horizontalLineTo(21.8f)
        }
    }.build()
}

/** #fg-icon-261207223713 经典原版：保留原有比例与笔画。 */
val EmojiSymbolClassicIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "EmojiSymbolCombined",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        val fill = SolidColor(Color.Black)
        // 左下方圆润笑脸半弧（右下让位给符号角标）
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(11.2f, 4.2f)
            arcTo(7.8f, 7.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 2.5f, 12.0f)
            arcTo(7.8f, 7.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.3f, 19.8f)
            arcTo(7.8f, 7.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.5f, 16.7f)
        }
        // 笑脸左眼
        path(fill = fill) {
            moveTo(7.3f, 10.5f)
            moveToRelative(-1.05f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, 2.1f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, -2.1f, 0f)
        }
        // 笑脸右眼
        path(fill = fill) {
            moveTo(12.3f, 10.5f)
            moveToRelative(-1.05f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, 2.1f, 0f)
            arcToRelative(1.05f, 1.05f, 0f, true, true, -2.1f, 0f)
        }
        // 微笑弧线
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(6.8f, 13.8f)
            curveTo(7.7f, 15.6f, 11.9f, 15.6f, 12.8f, 13.8f)
        }
        // 右上角「!」竖线与圆点
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(15.2f, 3.2f)
            verticalLineTo(7.6f)
        }
        path(fill = fill) {
            moveTo(15.2f, 9.8f)
            moveToRelative(-0.9f, 0f)
            arcToRelative(0.9f, 0.9f, 0f, true, true, 1.8f, 0f)
            arcToRelative(0.9f, 0.9f, 0f, true, true, -1.8f, 0f)
        }
        // 右侧「#」双竖双横符号
        path(
            fill = null,
            stroke = fill,
            strokeLineWidth = 1.45f,
            strokeLineCap = StrokeCap.Round,
        ) {
            moveTo(18.6f, 3.8f)
            lineTo(17.7f, 10.4f)
            moveTo(21.1f, 3.8f)
            lineTo(20.2f, 10.4f)
            moveTo(16.9f, 5.8f)
            horizontalLineTo(21.8f)
            moveTo(16.6f, 8.4f)
            horizontalLineTo(21.5f)
        }
    }.build()
}
