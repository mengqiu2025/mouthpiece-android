package com.mouthpiece.app.ui.components.base

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * 给任意 [Shape] 描一条渐变边。
 *
 * Compose 1.8 没有 `drawOutline` 扩展，这里把 `Outline` 统一转成 `Path` 再描边，
 * 让圆角矩形、胶囊、圆形（返回圆钮）都能复用同一套边缘光逻辑。
 */
internal fun DrawScope.drawShapeStroke(
    shape: Shape,
    brush: Brush,
    width: Float,
) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = when (outline) {
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
    }
    drawPath(path = path, brush = brush, style = Stroke(width = width))
}
