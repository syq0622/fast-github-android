package com.fastgithub.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 自己画的「下载」图标。
 *
 * 底部导航原先用的是 KeyboardArrowDown（一个向下的折角箭头），看着像「收起面板/展开更多」，
 * 跟「下载」这件事没有任何关系。material-icons-core 里没有 Download，extended 又会把包撑大，
 * 所以这里用矢量路径画一个：一条向下的箭头落进托盘。
 */
val IconDownload: ImageVector by lazy {
    ImageVector.Builder(
        name = "Download",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        val stroke = SolidColor(Color.Black)
        // 箭头杆
        path(
            stroke = stroke,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3.5f)
            lineTo(12f, 14.5f)
        }
        // 箭头尖
        path(
            stroke = stroke,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7.5f, 10f)
            lineTo(12f, 14.5f)
            lineTo(16.5f, 10f)
        }
        // 托盘
        path(
            stroke = stroke,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4.5f, 16.5f)
            lineTo(4.5f, 19f)
            lineTo(19.5f, 19f)
            lineTo(19.5f, 16.5f)
        }
    }.build()
}
