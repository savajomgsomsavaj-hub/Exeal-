package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelLightGreen
import com.example.ui.theme.PureWhite

/**
 * Original GRIDMIND G + Spreadsheet Grid Logo rendered cleanly in vector Canvas.
 * Used across Splash, Login, Home Dashboard, Spreadsheet Toolbar, and Loading states.
 */
@Composable
fun GridmindLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showGlow: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.22f

        if (showGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ExcelLightGreen.copy(alpha = 0.55f),
                        ExcelGreen.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w / 2f, h / 2f)
            )
        }

        // Rounded Excel-Green card backdrop
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(ExcelLightGreen, ExcelGreen, ExcelDarkGreen),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius)
        )

        // Subtle inner spreadsheet grid inside the right/bottom quadrant
        val gridLeft = w * 0.36f
        val gridTop = h * 0.38f
        val gridRight = w * 0.80f
        val gridBottom = h * 0.80f
        val gridW = gridRight - gridLeft
        val gridH = gridBottom - gridTop
        val cellStroke = (w * 0.032f).coerceAtLeast(1.2f)

        drawRoundRect(
            color = PureWhite.copy(alpha = 0.22f),
            topLeft = Offset(gridLeft, gridTop),
            size = Size(gridW, gridH),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = PureWhite.copy(alpha = 0.85f),
            topLeft = Offset(gridLeft, gridTop),
            size = Size(gridW, gridH),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            style = Stroke(width = cellStroke)
        )
        // 3x3 inner grid lines
        for (i in 1..2) {
            val x = gridLeft + gridW * (i / 3f)
            drawLine(
                color = PureWhite.copy(alpha = 0.75f),
                start = Offset(x, gridTop),
                end = Offset(x, gridBottom),
                strokeWidth = cellStroke * 0.8f
            )
            val y = gridTop + gridH * (i / 3f)
            drawLine(
                color = PureWhite.copy(alpha = 0.75f),
                start = Offset(gridLeft, y),
                end = Offset(gridRight, y),
                strokeWidth = cellStroke * 0.8f
            )
        }

        // Bold geometric 'G' wrapping around the grid
        val gStroke = (w * 0.115f).coerceAtLeast(3f)
        val gPath = Path().apply {
            moveTo(w * 0.76f, h * 0.27f)
            lineTo(w * 0.33f, h * 0.27f)
            quadraticTo(w * 0.21f, h * 0.27f, w * 0.21f, h * 0.39f)
            lineTo(w * 0.21f, h * 0.67f)
            quadraticTo(w * 0.21f, h * 0.79f, w * 0.33f, h * 0.79f)
            lineTo(w * 0.72f, h * 0.79f)
            quadraticTo(w * 0.80f, h * 0.79f, w * 0.80f, h * 0.68f)
            lineTo(w * 0.80f, h * 0.54f)
            lineTo(w * 0.56f, h * 0.54f)
        }
        drawPath(
            path = gPath,
            color = PureWhite,
            style = Stroke(width = gStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
