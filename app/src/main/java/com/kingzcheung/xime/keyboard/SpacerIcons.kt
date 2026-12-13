package com.kingzcheung.xime.keyboard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun PathBuilder.dashedRoundedSquareOutline() {
    // 四个圆角转角
    moveTo(4f, 6.2f); lineTo(4f, 5.2f); quadTo(4f, 4f, 5.2f, 4f); lineTo(6.2f, 4f)
    moveTo(17.8f, 4f); lineTo(18.8f, 4f); quadTo(20f, 4f, 20f, 5.2f); lineTo(20f, 6.2f)
    moveTo(20f, 17.8f); lineTo(20f, 18.8f); quadTo(20f, 20f, 18.8f, 20f); lineTo(17.8f, 20f)
    moveTo(6.2f, 20f); lineTo(5.2f, 20f); quadTo(4f, 20f, 4f, 18.8f); lineTo(4f, 17.8f)

    // 顶部虚线
    moveTo(8.5f, 4f); horizontalLineTo(11f)
    moveTo(13f, 4f); horizontalLineTo(15.5f)
    // 底部虚线
    moveTo(8.5f, 20f); horizontalLineTo(11f)
    moveTo(13f, 20f); horizontalLineTo(15.5f)
    // 左侧虚线
    moveTo(4f, 8.5f); verticalLineTo(11f)
    moveTo(4f, 13f); verticalLineTo(15.5f)
    // 右侧虚线
    moveTo(20f, 8.5f); verticalLineTo(11f)
    moveTo(20f, 13f); verticalLineTo(15.5f)
}

/** 占位图标：空白（虚线圆角方框）。 */
val SpacerBlankIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SpacerBlank",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            dashedRoundedSquareOutline()
        }
    }.build()
}

/** 占位图标：自适应空白（虚线圆角方框内居中 `[ ]`）。 */
val SpacerFlexIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SpacerFlex",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            dashedRoundedSquareOutline()
        }
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            // 左中括号 [
            moveTo(10.2f, 8.5f)
            lineTo(8.6f, 8.5f)
            lineTo(8.6f, 15.5f)
            lineTo(10.2f, 15.5f)
            // 右中括号 ]
            moveTo(13.8f, 8.5f)
            lineTo(15.4f, 8.5f)
            lineTo(15.4f, 15.5f)
            lineTo(13.8f, 15.5f)
        }
    }.build()
}

/** 占位图标：面板宽度空间（虚线圆角方框内居中竖分矩形）。 */
val SpacerPanelWidthIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SpacerPanelWidth",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.65f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            dashedRoundedSquareOutline()
        }
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.55f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(7.8f, 8.5f)
            horizontalLineTo(16.2f)
            verticalLineTo(15.5f)
            horizontalLineTo(7.8f)
            close()
            moveTo(10.6f, 8.5f)
            verticalLineTo(15.5f)
        }
    }.build()
}
