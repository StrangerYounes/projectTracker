package com.unes.projecttracker.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.SpendingBucket
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/** A "nice" axis maximum (1, 2, 2.5, 5 × 10ⁿ) at or above [value]. */
internal fun niceCeiling(value: Long): Long {
    if (value <= 0) return 1
    val exp = 10.0.pow(kotlin.math.floor(log10(value.toDouble())))
    val f = value / exp
    val nice = when {
        f <= 1 -> 1.0
        f <= 2 -> 2.0
        f <= 2.5 -> 2.5
        f <= 5 -> 5.0
        else -> 10.0
    }
    return ceil(nice * exp).toLong()
}

private fun bucketTitle(bucket: SpendingBucket, grouping: TimeGrouping): String = when (grouping) {
    TimeGrouping.DAY -> DateUtils.formatDayHeader(bucket.startDay)
    TimeGrouping.WEEK -> "Week of ${DateUtils.formatShortDate(bucket.startDay)}"
    TimeGrouping.MONTH -> DateUtils.formatMonthYear(bucket.startDay)
    TimeGrouping.YEAR -> DateUtils.year(bucket.startDay).toString()
}

private fun axisLabel(bucket: SpendingBucket, grouping: TimeGrouping): String = when (grouping) {
    TimeGrouping.DAY -> DateUtils.formatDayOfMonth(bucket.startDay)
    TimeGrouping.WEEK -> DateUtils.formatShortDate(bucket.startDay)
    TimeGrouping.MONTH -> DateUtils.formatShortMonth(bucket.startDay)
    TimeGrouping.YEAR -> DateUtils.year(bucket.startDay).toString()
}

/**
 * Single-series bar chart. Tapping a bar shows its period and amount in the readout
 * above the plot; the most recent bucket is selected initially.
 */
@Composable
fun SpendingBarChart(
    buckets: List<SpendingBucket>,
    grouping: TimeGrouping,
    currency: String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 180.dp
) {
    if (buckets.isEmpty()) return
    var selected by remember(buckets) { mutableIntStateOf(buckets.lastIndex) }
    val selectedBucket = buckets[selected.coerceIn(0, buckets.lastIndex)]
    val maxValue = remember(buckets) { niceCeiling(buckets.maxOf { it.totalSpent }) }

    val barColor = MaterialTheme.colorScheme.primary
    val dimBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.labelSmall.tabular.copy(color = labelColor)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val description = remember(buckets, currency) {
        "Spending by ${grouping.label.lowercase()}: " +
            buckets.takeLast(12).joinToString { "${bucketTitle(it, grouping)} ${MoneyUtils.formatAmount(it.totalSpent, currency)}" }
    }

    Column(modifier.semantics { contentDescription = description }) {
        // Readout for the selected bar.
        Text(bucketTitle(selectedBucket, grouping), style = MaterialTheme.typography.labelLarge, color = labelColor)
        Text(
            MoneyUtils.formatAmount(selectedBucket.totalSpent, currency),
            style = MaterialTheme.typography.headlineSmall.tabular
        )
        Spacer(Modifier.height(12.dp))

        Row {
            // Y axis labels: 0, half, max.
            Box(Modifier.width(44.dp).height(chartHeight + 20.dp)) {
                Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
                    listOf(0f, 0.5f, 1f).forEach { f ->
                        val value = (maxValue * f).toLong()
                        val text = MoneyUtils.formatCompact(value, currency)
                        val layout = measurer.measure(text, labelStyle)
                        val y = size.height * (1 - f) - layout.size.height / 2f
                        drawText(layout, topLeft = Offset(0f, y.coerceIn(0f, size.height - layout.size.height)))
                    }
                }
            }

            BoxWithConstraints(Modifier.weight(1f)) {
                val minSlot = when (grouping) {
                    TimeGrouping.DAY -> 18.dp
                    else -> 30.dp
                }
                val slot = max(maxWidth.value / buckets.size, minSlot.value).dp
                val totalWidth = slot * buckets.size
                val scroll = rememberScrollState()
                LaunchedEffect(buckets.size, totalWidth) { scroll.scrollTo(scroll.maxValue) }
                // Show at most ~6 axis labels to avoid collisions.
                val labelEvery = max(1, ceil(buckets.size / (maxWidth.value / 52f).coerceAtLeast(1f)).toInt())
                    .coerceAtLeast(if (slot >= 52.dp) 1 else ceil(52f / slot.value).toInt())

                Box(Modifier.horizontalScroll(scroll)) {
                    Canvas(
                        Modifier
                            .width(totalWidth)
                            .height(chartHeight + 20.dp)
                            .pointerInput(buckets) {
                                detectTapGestures { offset ->
                                    val slotPx = with(density) { slot.toPx() }
                                    selected = (offset.x / slotPx).toInt().coerceIn(0, buckets.lastIndex)
                                }
                            }
                    ) {
                        val plotH = with(density) { chartHeight.toPx() }
                        val slotPx = with(density) { slot.toPx() }
                        val gap = with(density) { 2.dp.toPx() }
                        val barW = (slotPx * 0.62f).coerceIn(4f, with(density) { 28.dp.toPx() })
                        val radius = with(density) { 4.dp.toPx() }

                        // Recessive gridlines at 0, 50%, 100%.
                        listOf(0f, 0.5f, 1f).forEach { f ->
                            val y = plotH * (1 - f)
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        }

                        buckets.forEachIndexed { i, b ->
                            val h = if (b.totalSpent <= 0) 0f else (plotH * b.totalSpent / maxValue.toFloat()).coerceAtLeast(gap * 2)
                            val left = i * slotPx + (slotPx - barW) / 2f
                            if (h > 0f) {
                                val path = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            left = left,
                                            top = plotH - h,
                                            right = left + barW,
                                            bottom = plotH,
                                            topLeftCornerRadius = CornerRadius(radius),
                                            topRightCornerRadius = CornerRadius(radius)
                                        )
                                    )
                                }
                                drawPath(path, if (i == selected) barColor else dimBarColor)
                            }
                            if (i % labelEvery == 0 || i == selected) {
                                val layout = measurer.measure(axisLabel(b, grouping), labelStyle)
                                val x = (i * slotPx + slotPx / 2f - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width)
                                drawText(layout, topLeft = Offset(x, plotH + 4f))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cumulative spending against the budget, with a dashed projection at the current pace.
 */
@Composable
fun BudgetBurnChart(
    insight: com.unes.projecttracker.ui.stats.BudgetInsight,
    currency: String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 150.dp
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val budgetColor = MaterialTheme.colorScheme.onSurfaceVariant
    val overColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val labelStyle = MaterialTheme.typography.labelSmall.tabular.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()

    val start = insight.firstDay
    val projectedEnd = insight.projectedBudgetDay
    // Show the projection, but don't let a far-off forecast squash today's data.
    val end = max(insight.today, projectedEnd?.coerceAtMost(insight.today + max(30, (insight.today - start))) ?: insight.today)
    val yMax = max(insight.budget, insight.spent) * 1.2f

    Canvas(
        modifier
            .fillMaxWidth()
            .height(chartHeight + 18.dp)
            .semantics {
                contentDescription = "Spent ${MoneyUtils.formatAmount(insight.spent, currency)} of a ${MoneyUtils.formatAmount(insight.budget, currency)} budget"
            }
    ) {
        val plotH = chartHeight.toPx()
        val span = (end - start).coerceAtLeast(1).toFloat()
        fun x(day: Long) = (day - start) / span * size.width
        fun y(value: Long) = plotH - (value / yMax) * plotH

        drawLine(gridColor, Offset(0f, plotH), Offset(size.width, plotH), strokeWidth = 1f)

        // Budget line + label.
        val by = y(insight.budget)
        drawLine(
            budgetColor, Offset(0f, by), Offset(size.width, by), strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))
        )
        val budgetLabel = measurer.measure("Budget ${MoneyUtils.formatCompact(insight.budget, currency)}", labelStyle)
        val labelGap = 4.dp.toPx()
        val labelY = if (by - budgetLabel.size.height - labelGap >= 0f) by - budgetLabel.size.height - labelGap else by + labelGap
        drawText(budgetLabel, topLeft = Offset(0f, labelY))

        // Cumulative step line.
        if (insight.cumulative.isNotEmpty()) {
            val line = Path()
            val area = Path()
            var lastX = 0f
            var lastY = plotH
            line.moveTo(0f, plotH)
            area.moveTo(0f, plotH)
            insight.cumulative.forEach { p ->
                val px = x(p.epochDay)
                line.lineTo(px, lastY); area.lineTo(px, lastY)
                val py = y(p.totalSpent)
                line.lineTo(px, py); area.lineTo(px, py)
                lastX = px; lastY = py
            }
            val todayX = x(insight.today)
            line.lineTo(todayX, lastY); area.lineTo(todayX, lastY)
            area.lineTo(todayX, plotH); area.close()
            drawPath(area, fillColor)
            drawPath(line, if (insight.spent > insight.budget) overColor else lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

            // Projection to the budget at the current pace.
            if (projectedEnd != null) {
                val endX = x(projectedEnd.coerceAtMost(end))
                val endValue = if (projectedEnd <= end) insight.budget
                else insight.spent + (insight.dailyPace * (end - insight.today)).toLong()
                drawLine(
                    lineColor.copy(alpha = 0.6f), Offset(todayX, lastY), Offset(endX, y(endValue)),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(todayX, lastY))
            drawCircle(if (insight.spent > insight.budget) overColor else lineColor, radius = 4.dp.toPx(), center = Offset(todayX, lastY))
        }

        // X labels: start and today.
        val startLabel = measurer.measure(DateUtils.formatShortDate(start), labelStyle)
        drawText(startLabel, topLeft = Offset(0f, plotH + 4f))
        val todayLabel = measurer.measure("Today", labelStyle)
        val tx = (x(insight.today) - todayLabel.size.width / 2f).coerceIn(startLabel.size.width + 8f, size.width - todayLabel.size.width)
        if (tx + todayLabel.size.width <= size.width) drawText(todayLabel, topLeft = Offset(tx, plotH + 4f))
    }
}

data class DonutSlice(val value: Long, val color: Color)

/** Donut with 2dp surface gaps between slices; identity is carried by the list beside it. */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    thickness: Dp = 26.dp,
    center: @Composable () -> Unit = {}
) {
    val total = slices.sumOf { it.value }.toFloat()
    val gapColor = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            if (total <= 0f) return@Canvas
            val stroke = thickness.toPx()
            val diameter = this.size.minDimension - stroke
            val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            var angle = -90f
            slices.forEach { s ->
                val sweep = s.value / total * 360f
                drawArc(s.color, angle, sweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
                angle += sweep
            }
            if (slices.size > 1) {
                // Thin separators in the surface color.
                angle = -90f
                val r = this.size.minDimension / 2f
                val inner = r - stroke
                slices.forEach { s ->
                    val rad = Math.toRadians(angle.toDouble())
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val dir = Offset(kotlin.math.cos(rad).toFloat(), kotlin.math.sin(rad).toFloat())
                    drawLine(gapColor, c + dir * (inner - 1f), c + dir * (r + 1f), strokeWidth = 2.dp.toPx())
                    angle += s.value / total * 360f
                }
            }
        }
        center()
    }
}

