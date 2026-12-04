package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.FormulaEngine
import com.example.model.ChartSpec
import com.example.model.ChartType
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartCoral
import com.example.ui.theme.ChartIndigo
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.ExcelDarkGreen
import com.example.ui.theme.ExcelGreen
import com.example.ui.theme.ExcelLightGreen
import com.example.ui.theme.FormulaBlue
import com.example.ui.theme.GridLineGray
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhite
import kotlin.math.abs
import kotlin.math.max

private val EXCEL_CHART_PALETTE = listOf(
    ExcelGreen,
    FormulaBlue,
    ChartTeal,
    ChartAmber,
    ChartIndigo,
    ChartCoral,
    ExcelLightGreen,
    ExcelDarkGreen
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChartCanvasCard(
    spec: ChartSpec,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, GridLineGray)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = spec.title,
                color = InkPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            if (spec.subtitle.isNotBlank()) {
                Text(
                    text = spec.subtitle,
                    color = InkSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                when (spec.chartType) {
                    ChartType.BAR -> BarChartCanvas(spec = spec, modifier = Modifier.fillMaxSize())
                    ChartType.LINE -> LineOrAreaChartCanvas(spec = spec, fillArea = false, modifier = Modifier.fillMaxSize())
                    ChartType.AREA -> LineOrAreaChartCanvas(spec = spec, fillArea = true, modifier = Modifier.fillMaxSize())
                    ChartType.PIE -> PieOrDoughnutChartCanvas(spec = spec, isDoughnut = false, modifier = Modifier.fillMaxSize())
                    ChartType.DOUGHNUT -> PieOrDoughnutChartCanvas(spec = spec, isDoughnut = true, modifier = Modifier.fillMaxSize())
                    ChartType.SCATTER -> ScatterChartCanvas(spec = spec, modifier = Modifier.fillMaxSize())
                }
            }

            Spacer(Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                spec.labels.forEachIndexed { idx, label ->
                    val value = spec.values.getOrElse(idx) { 0.0 }
                    val color = EXCEL_CHART_PALETTE[idx % EXCEL_CHART_PALETTE.size]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = "$label (${FormulaEngine.formatNumber(value)})",
                            color = InkPrimary,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BarChartCanvas(spec: ChartSpec, modifier: Modifier = Modifier) {
    val values = spec.values
    if (values.isEmpty()) return
    val maxVal = max(values.maxOf { abs(it) }, 1e-6)

    Canvas(modifier = modifier) {
        val chartHeight = size.height - 12.dp.toPx()
        val chartWidth = size.width
        for (i in 0..4) {
            val y = chartHeight * (i / 4f)
            drawLine(
                color = GridLineGray,
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx()
            )
        }
        val count = values.size
        val slotWidth = chartWidth / count
        val barWidth = (slotWidth * 0.56f).coerceAtMost(44.dp.toPx())
        values.forEachIndexed { idx, v ->
            val ratio = (abs(v) / maxVal).toFloat().coerceIn(0.04f, 1f)
            val barHeight = chartHeight * ratio
            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
            val top = chartHeight - barHeight
            val color = EXCEL_CHART_PALETTE[idx % EXCEL_CHART_PALETTE.size]
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(color, color.copy(alpha = 0.72f)),
                    startY = top,
                    endY = chartHeight
                ),
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
        }
    }
}

@Composable
private fun LineOrAreaChartCanvas(spec: ChartSpec, fillArea: Boolean, modifier: Modifier = Modifier) {
    val values = spec.values
    if (values.isEmpty()) return
    val minVal = values.minOrNull() ?: 0.0
    val maxVal = values.maxOrNull() ?: 1.0
    val span = (maxVal - minVal).takeIf { it > 1e-9 } ?: max(abs(maxVal), 1.0)

    Canvas(modifier = modifier) {
        val pad = 12.dp.toPx()
        val usableW = size.width - pad * 2
        val usableH = size.height - pad * 2
        for (i in 0..4) {
            val y = pad + usableH * (i / 4f)
            drawLine(color = GridLineGray, start = Offset(pad, y), end = Offset(size.width - pad, y), strokeWidth = 1.dp.toPx())
        }
        val points = values.mapIndexed { idx, v ->
            val x = if (values.size == 1) pad + usableW / 2f else pad + usableW * (idx.toFloat() / (values.size - 1))
            val norm = ((v - minVal) / span).toFloat().coerceIn(0f, 1f)
            Offset(x, pad + usableH * (1f - norm))
        }
        if (points.size >= 2) {
            val areaPath = Path().apply {
                moveTo(points.first().x, pad + usableH)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, pad + usableH)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ExcelGreen.copy(alpha = if (fillArea) 0.45f else 0.18f),
                        Color.Transparent
                    ),
                    startY = pad,
                    endY = pad + usableH
                )
            )
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            }
            drawPath(
                path = linePath,
                color = ExcelGreen,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        points.forEach { pt ->
            drawCircle(color = ExcelGreen, radius = 5.dp.toPx(), center = pt)
            drawCircle(color = PureWhite, radius = 2.4.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun PieOrDoughnutChartCanvas(spec: ChartSpec, isDoughnut: Boolean, modifier: Modifier = Modifier) {
    val positive = spec.values.map { abs(it) }
    val total = positive.sum()
    if (total <= 1e-9) return

    Canvas(modifier = modifier) {
        val diameter = minOf(size.width, size.height) * 0.86f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val strokeWidth = diameter * 0.28f
        var startAngle = -90f
        positive.forEachIndexed { idx, value ->
            val sweep = ((value / total) * 360.0).toFloat()
            val color = EXCEL_CHART_PALETTE[idx % EXCEL_CHART_PALETTE.size]
            if (isDoughnut) {
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
            } else {
                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = (sweep - 1f).coerceAtLeast(1f),
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
            }
            startAngle += sweep
        }
    }
}

@Composable
private fun ScatterChartCanvas(spec: ChartSpec, modifier: Modifier = Modifier) {
    val yVals = spec.values
    if (yVals.isEmpty()) return
    val xVals = if (spec.xValues.size == yVals.size) spec.xValues else yVals.indices.map { (it + 1).toDouble() }
    val minX = xVals.minOrNull() ?: 0.0
    val maxX = xVals.maxOrNull() ?: 1.0
    val spanX = (maxX - minX).takeIf { it > 1e-9 } ?: 1.0
    val minY = yVals.minOrNull() ?: 0.0
    val maxY = yVals.maxOrNull() ?: 1.0
    val spanY = (maxY - minY).takeIf { it > 1e-9 } ?: 1.0

    Canvas(modifier = modifier) {
        val pad = 16.dp.toPx()
        val usableW = size.width - pad * 2
        val usableH = size.height - pad * 2
        for (i in 0..4) {
            val y = pad + usableH * (i / 4f)
            val x = pad + usableW * (i / 4f)
            drawLine(color = GridLineGray, start = Offset(pad, y), end = Offset(size.width - pad, y), strokeWidth = 1.dp.toPx())
            drawLine(color = GridLineGray.copy(alpha = 0.6f), start = Offset(x, pad), end = Offset(x, size.height - pad), strokeWidth = 1.dp.toPx())
        }
        yVals.indices.forEach { idx ->
            val nx = ((xVals[idx] - minX) / spanX).toFloat().coerceIn(0f, 1f)
            val ny = ((yVals[idx] - minY) / spanY).toFloat().coerceIn(0f, 1f)
            val cx = pad + usableW * nx
            val cy = pad + usableH * (1f - ny)
            val color = EXCEL_CHART_PALETTE[idx % EXCEL_CHART_PALETTE.size]
            drawCircle(color = color.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(cx, cy))
            drawCircle(color = color, radius = 5.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}
