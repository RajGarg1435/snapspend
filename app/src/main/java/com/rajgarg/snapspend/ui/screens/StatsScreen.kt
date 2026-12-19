package com.rajgarg.snapspend.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rajgarg.snapspend.R
import com.rajgarg.snapspend.ui.components.formatMoney
import com.rajgarg.snapspend.ui.viewmodels.CategoryTotal
import com.rajgarg.snapspend.ui.viewmodels.MonthTotal
import com.rajgarg.snapspend.ui.viewmodels.StatsContent
import com.rajgarg.snapspend.ui.viewmodels.StatsRange
import com.rajgarg.snapspend.ui.viewmodels.StatsUiState
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

private val PieSize = 220.dp
private val PieStrokeWidth = 36.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    uiState: StatsUiState,
    onRangeSelected: (StatsRange) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.screen_stats),
            style = MaterialTheme.typography.headlineSmall
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsRange.entries.forEach { range ->
                FilterChip(
                    selected = range == uiState.range,
                    onClick = { onRangeSelected(range) },
                    label = {
                        Text(
                            text = if (range.months == 1) {
                                stringResource(R.string.stats_range_this_month)
                            } else {
                                stringResource(R.string.stats_range_months, range.months)
                            }
                        )
                    }
                )
            }
        }

        when (val content = uiState.content) {
            StatsContent.Loading -> CenteredMessage { CircularProgressIndicator() }
            StatsContent.Empty -> CenteredMessage {
                Text(text = stringResource(R.string.stats_empty))
            }
            StatsContent.Error -> CenteredMessage {
                Text(text = stringResource(R.string.stats_error))
            }
            is StatsContent.Success -> StatsContentView(content)
        }
    }
}

@Composable
private fun CenteredMessage(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun StatsContentView(content: StatsContent.Success) {
    // One month: a pie of categories. More months: a bar chart per month plus an average.
    val multiMonth = content.months.size > 1

    // Which category is selected in the pie (null = none). Reset when the data changes.
    var selectedIndex by rememberSaveable(content.categories) { mutableStateOf<Int?>(null) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SummaryBlock(
            label = stringResource(R.string.stats_total),
            value = formatMoney(content.periodTotalMinor, "INR"),
            modifier = Modifier.weight(1f)
        )
        if (multiMonth) {
            SummaryBlock(
                label = stringResource(R.string.stats_average),
                value = formatMoney(content.averagePerMonthMinor, "INR"),
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (multiMonth) {
        MonthlyBarChart(months = content.months)
    } else {
        CategoryPieChart(
            categories = content.categories,
            totalMinor = content.periodTotalMinor,
            selectedIndex = selectedIndex,
            onSelect = { selectedIndex = it }
        )
    }

    Text(
        text = stringResource(R.string.stats_by_category),
        style = MaterialTheme.typography.titleMedium
    )
    content.categories.forEachIndexed { index, category ->
        CategoryRow(
            category = category,
            selected = !multiMonth && index == selectedIndex,
            clickable = !multiMonth,
            onClick = { selectedIndex = if (selectedIndex == index) null else index }
        )
    }
}

@Composable
private fun SummaryBlock(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(text = value, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun MonthlyBarChart(months: List<MonthTotal>, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.primary
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    // Tallest bar fills the chart; coerceAtLeast(1) avoids dividing by zero.
    val maxTotal = (months.maxOfOrNull { it.totalMinor } ?: 0L).coerceAtLeast(1L)
    val chartDescription = stringResource(R.string.stats_chart_description)

    Column(modifier = modifier.semantics { contentDescription = chartDescription }) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val slotWidth = size.width / months.size
            val barWidth = slotWidth * 0.6f
            months.forEachIndexed { index, month ->
                val barHeight = size.height * (month.totalMinor.toFloat() / maxTotal)
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
            drawLine(
                color = baselineColor,
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            months.forEach { month ->
                Text(
                    text = shortMonthLabel(month.month),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun shortMonthLabel(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())

@Composable
private fun CategoryPieChart(
    categories: List<CategoryTotal>,
    totalMinor: Long,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val chartDescription = stringResource(R.string.stats_pie_description)
    val selected = selectedIndex?.let { categories.getOrNull(it) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .size(PieSize)
                    .semantics { contentDescription = chartDescription }
                    .pointerInput(categories, selectedIndex) {
                        detectTapGestures { tap ->
                            val dx = tap.x - size.width / 2f
                            val dy = tap.y - size.height / 2f
                            val distance = hypot(dx, dy)
                            val outerRadius = minOf(size.width, size.height) / 2f
                            val innerRadius = outerRadius - PieStrokeWidth.toPx()
                            // Tap on the hole or outside the ring clears the selection.
                            if (distance < innerRadius || distance > outerRadius) {
                                onSelect(null)
                                return@detectTapGestures
                            }
                            // Angle measured clockwise from 12 o'clock, 0..360.
                            var angle = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() + 90f
                            if (angle < 0f) angle += 360f
                            var cumulative = 0f
                            var hit: Int? = null
                            categories.forEachIndexed { index, category ->
                                cumulative += category.share * 360f
                                if (hit == null && angle < cumulative) hit = index
                            }
                            onSelect(if (hit == selectedIndex) null else hit)
                        }
                    }
            ) {
                val strokeWidth = PieStrokeWidth.toPx()
                // The ring is drawn centred on its edge, so shrink the square by one stroke width.
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)

                var startAngle = -90f // start at 12 o'clock
                categories.forEachIndexed { index, category ->
                    val sweep = category.share * 360f
                    // When a slice is selected, the others fade.
                    val alpha = if (selectedIndex == null || selectedIndex == index) 1f else 0.3f
                    drawArc(
                        color = Color(category.colour).copy(alpha = alpha),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = strokeWidth)
                    )
                    startAngle += sweep
                }
            }

            // Text inside the hole: the selected category, or the total.
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (selected != null) {
                    Text(
                        text = selected.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                    Text(
                        text = formatMoney(selected.totalMinor, "INR"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.stats_percent,
                            (selected.share * 100).roundToInt()
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text(
                        text = stringResource(R.string.stats_total),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = formatMoney(totalMinor, "INR"),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: CategoryTotal,
    selected: Boolean,
    clickable: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(Color(category.colour), CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatMoney(category.totalMinor, "INR"),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.stats_percent, (category.share * 100).roundToInt()),
                style = MaterialTheme.typography.bodySmall
            )
        }
        LinearProgressIndicator(
            progress = { category.share },
            color = Color(category.colour),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
    }
}