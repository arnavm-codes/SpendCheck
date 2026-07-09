package com.example.spendcheck.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.theme.CategoryColors
import com.example.spendcheck.ui.theme.NetBlue
import com.example.spendcheck.ui.theme.TransactionColors
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil

/**
 * Summary/charts screen: an overview of total earnings/expenses (in figures and as a
 * percentage split), spend vs income per month (last 6 months) as a bar chart, a
 * category-wise expense breakdown as a donut chart, and a breakdown of total spend per
 * counterparty (merchant/sender).
 *
 * All aggregation happens locally on-device from the same Room data the list screen uses -
 * nothing here reaches out to the network.
 *
 * NOTE ON CHARTING LIBRARY: the original plan was to use Vico for this screen. Vico's
 * Cartesian-chart API changed multiple times across its 2.0.0 alpha releases, and pinning
 * this project to the wrong alpha's exact API would risk a build that doesn't compile with
 * no easy way to verify locally. Rather than guess, this screen instead uses small,
 * dependency-free charts built directly with Compose's Canvas - they're simple enough to
 * read/modify, and there's no external API to get subtly wrong. Vico (or another chart
 * library) can be dropped in later by adding the dependency back and replacing just the
 * bodies of [MonthlyBarChart]/[CategoryDonutChart].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartsScreen(viewModel: TransactionViewModel, onBack: () -> Unit) {
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Charts & Summary") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Add some transactions to see charts here.")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text("Overview", style = MaterialTheme.typography.titleMedium)
                Spacer()
                OverviewSummary(transactions)
                Spacer()
                Text("Monthly Earnings vs Expenses", style = MaterialTheme.typography.titleMedium)
                Spacer()
                MonthlyBarChart(transactions)
                Spacer()
                LegendRow()
                Spacer()
                Text("Expense Breakdown by Category", style = MaterialTheme.typography.titleMedium)
                Spacer()
                CategoryBreakdown(transactions)
                // Top Senders/Merchants section - temporarily disabled, not ready to ship yet.
                // Spacer()
                // Text("Top Senders / Merchants (expenses)", style = MaterialTheme.typography.titleMedium)
                // Spacer()
                // TopCounterpartiesList(transactions)
            }
        }
    }
}

/**
 * Total earnings, total expenses, net balance and what percentage of earnings were spent -
 * the "figures and percentages" at-a-glance summary shown at the top of the charts screen.
 */
@Composable
private fun OverviewSummary(transactions: List<Transaction>) {
    val totalEarnings = remember(transactions) {
        transactions.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
    }
    val totalExpenses = remember(transactions) {
        transactions.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
    }
    val net = totalEarnings - totalExpenses
    // What share of earnings has been spent, e.g. "72% of earnings spent".
    val spentPercentOfEarnings = if (totalEarnings > 0) (totalExpenses / totalEarnings * 100) else 0.0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = "Earnings",
                value = formatCurrency(totalEarnings),
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                accentColor = TransactionColors.earning
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "Expenses",
                value = formatCurrency(totalExpenses),
                icon = Icons.AutoMirrored.Filled.TrendingDown,
                accentColor = TransactionColors.expense
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                label = "Net",
                value = (if (net >= 0) "+" else "") + formatCurrency(net),
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = NetBlue
            )
            StatCard(
                modifier = Modifier.weight(1f),
                label = "% of earnings spent",
                value = "%.1f%%".format(spentPercentOfEarnings),
                icon = Icons.Default.PieChart,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * One tile of the 2x2 overview grid - a label, a circular icon badge, and a bold value,
 * all tinted with [accentColor] against a subtly-tinted version of the same color as the
 * card background (rather than a neutral surface), so each figure reads as its own
 * highlight rather than four rows in one plain card.
 */
@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.14f)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun Spacer() = androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))

/** Groups transactions by "yyyy-MM" and sums earning/expense totals per month. */
private data class MonthTotals(val label: String, val earning: Double, val expense: Double)

private fun monthlyTotals(transactions: List<Transaction>): List<MonthTotals> {
    val monthFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
    val labelFormat = SimpleDateFormat("MMM yy", Locale.getDefault())

    val grouped = transactions.groupBy { monthFormat.format(java.util.Date(it.timestampMillis)) }

    // Sort chronologically and keep only the most recent 6 months of data.
    return grouped.entries
        .sortedBy { it.key }
        .takeLast(6)
        .map { (key, txns) ->
            val date = monthFormat.parse(key)
            MonthTotals(
                label = if (date != null) labelFormat.format(date) else key,
                earning = txns.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount },
                expense = txns.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
            )
        }
}

/** ₹2,000 gridline spacing on the bar chart's y-axis (see [MonthlyBarChart]). */
private const val Y_AXIS_STEP = 2000.0

private val yAxisLabelFormat = DecimalFormat("#,###")

/** Formats a y-axis gridline value, e.g. 4000.0 -> "₹4,000". */
private fun formatAxisValue(value: Double): String = "₹" + yAxisLabelFormat.format(value)

/**
 * A minimal grouped bar chart: one green (earning) + one red (expense) bar per month,
 * drawn directly with Canvas. Heights are scaled relative to the largest single value
 * across all months so bars are comparable at a glance. A y-axis on the left marks every
 * ₹2,000 with a gridline; if that would pack labels too close together to read (large
 * totals produce a lot of ₹2,000 steps), only every Nth label is drawn while the gridlines
 * themselves stay at the full ₹2,000 spacing.
 */
@Composable
private fun MonthlyBarChart(transactions: List<Transaction>) {
    val totals = remember(transactions) { monthlyTotals(transactions) }
    val earningColor = TransactionColors.earning
    val expenseColor = TransactionColors.expense
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridlineColor = axisColor.copy(alpha = 0.2f)
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall

    val rawMaxValue = remember(totals) {
        totals.maxOfOrNull { maxOf(it.earning, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
    }
    // Round up to the next ₹2,000 step so the top gridline lands exactly on the axis max.
    val maxValue = remember(rawMaxValue) { ceil(rawMaxValue / Y_AXIS_STEP) * Y_AXIS_STEP }
    val stepCount = (maxValue / Y_AXIS_STEP).toInt().coerceAtLeast(1)

    Canvas(modifier = Modifier.fillMaxWidth().height(240.dp)) {
        if (totals.isEmpty()) return@Canvas

        val labelReservedHeight = 32.dp.toPx()
        val yAxisLabelResult = textMeasurer.measure(formatAxisValue(maxValue), style = labelStyle)
        val yAxisWidth = yAxisLabelResult.size.width + 8.dp.toPx()

        val chartHeight = size.height - labelReservedHeight
        val chartLeft = yAxisWidth
        val chartWidth = size.width - yAxisWidth
        val groupWidth = chartWidth / totals.size
        val barWidth = groupWidth * 0.3f
        val gapBetweenBars = groupWidth * 0.08f

        // Skip labels (but not gridlines) when ₹2,000 steps would draw them closer together
        // than one label's height - e.g. large totals with many steps in a fixed 240dp chart.
        val minLabelGapPx = yAxisLabelResult.size.height * 1.6f
        val stepPx = chartHeight / stepCount
        val labelStride = ceil(minLabelGapPx / stepPx).toInt().coerceAtLeast(1)

        // Gridlines are drawn at the same stride as labels - a gridline with no label to
        // anchor it to is just visual noise, and at ₹2,000 steps a large total (e.g.
        // ₹80,000+) would otherwise pack dozens of lines into a 240dp-tall chart.
        for (step in 0..stepCount step labelStride) {
            val value = step * Y_AXIS_STEP
            val y = chartHeight - (value / maxValue * chartHeight).toFloat()

            drawLine(
                color = gridlineColor,
                start = Offset(chartLeft, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )

            val labelResult = textMeasurer.measure(formatAxisValue(value), style = labelStyle)
            drawText(
                textLayoutResult = labelResult,
                topLeft = Offset(
                    chartLeft - labelResult.size.width - 8.dp.toPx(),
                    (y - labelResult.size.height / 2f).coerceIn(0f, chartHeight - labelResult.size.height)
                ),
                color = axisColor
            )
        }

        totals.forEachIndexed { index, month ->
            val groupStartX = chartLeft + index * groupWidth
            val earningBarHeight = (month.earning / maxValue * chartHeight).toFloat()
            val expenseBarHeight = (month.expense / maxValue * chartHeight).toFloat()

            val earningX = groupStartX + groupWidth / 2f - barWidth - gapBetweenBars / 2f
            val expenseX = groupStartX + groupWidth / 2f + gapBetweenBars / 2f

            drawRect(
                color = earningColor,
                topLeft = Offset(earningX, chartHeight - earningBarHeight),
                size = Size(barWidth, earningBarHeight)
            )
            drawRect(
                color = expenseColor,
                topLeft = Offset(expenseX, chartHeight - expenseBarHeight),
                size = Size(barWidth, expenseBarHeight)
            )

            val labelResult = textMeasurer.measure(month.label, style = labelStyle)
            drawText(
                textLayoutResult = labelResult,
                topLeft = Offset(
                    groupStartX + groupWidth / 2f - labelResult.size.width / 2f,
                    chartHeight + 8.dp.toPx()
                ),
                color = axisColor
            )
        }

        // Baseline (x-axis) line.
        drawLine(
            color = axisColor,
            start = Offset(chartLeft, chartHeight),
            end = Offset(size.width, chartHeight),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun LegendRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendItem(color = TransactionColors.earning, label = "Earning (received)")
        LegendItem(color = TransactionColors.expense, label = "Expense (spent)")
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Canvas must be given BOTH dimensions via .size() - drawRect() paints a fixed
        // square regardless of the composable's actual layout size, so if the layout only
        // reserves height (no width), the square renders with zero reserved space and
        // visually overlaps whatever comes next in the Row. .size(16.dp) makes the
        // reserved layout space match what's actually drawn.
        Canvas(modifier = Modifier.size(16.dp)) {
            // drawScope.size here is the Canvas's actual layout size (16x16dp in px),
            // fixed by the .size(16.dp) modifier above.
            drawRect(color = color, size = this.size)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun TopCounterpartiesList(transactions: List<Transaction>) {
    val totals = remember(transactions) {
        transactions
            .filter { it.type == TransactionType.DEBIT }
            .groupBy { it.counterparty }
            .mapValues { (_, txns) -> txns.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(10)
    }

    // A plain Column (not LazyColumn) - this whole screen is already inside a
    // verticalScroll Column, and nesting an independently-scrollable LazyColumn inside
    // another vertically-scrolling container crashes with "vertically scrollable component
    // was measured with infinite height constraints". The row count here is capped at 10
    // anyway, so lazy layout buys nothing.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        totals.forEach { (name, total) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        formatCurrency(total),
                        fontWeight = FontWeight.Bold,
                        color = TransactionColors.expense
                    )
                }
            }
        }
    }
}

/** A slice of the category-wise expense donut, with its share as a percentage. */
private data class CategorySlice(val label: String, val total: Double, val percent: Double)

private fun categoryBreakdown(transactions: List<Transaction>): List<CategorySlice> {
    val expenses = transactions.filter { it.type == TransactionType.DEBIT }
    val grandTotal = expenses.sumOf { it.amount }
    if (grandTotal <= 0.0) return emptyList()

    val byCategory = expenses
        .groupBy { it.category?.ifBlank { null } ?: "Uncategorized" }
        .mapValues { (_, txns) -> txns.sumOf { it.amount } }
        .entries
        .sortedByDescending { it.value }

    // Keep the categorical palette's 7 fixed slots distinct; anything past that folds
    // into a single "Other" slice rather than generating a new, unplaced hue.
    val topSlots = byCategory.take(7)
    val rest = byCategory.drop(7).sumOf { it.value }

    val slices = topSlots.map { (name, total) ->
        CategorySlice(label = name, total = total, percent = total / grandTotal * 100)
    }
    return if (rest > 0.0) {
        slices + CategorySlice(label = "Other", total = rest, percent = rest / grandTotal * 100)
    } else {
        slices
    }
}

/**
 * Category-wise expense breakdown: a donut chart (Canvas, drawn as stroked arcs) plus a
 * legend that direct-labels each slice with its figure AND percentage - since several of
 * the categorical palette's slots read under 3:1 contrast on a light surface, the direct
 * labels (not color alone) are what makes each slice identifiable.
 */
@Composable
private fun CategoryBreakdown(transactions: List<Transaction>) {
    val slices = remember(transactions) { categoryBreakdown(transactions) }

    if (slices.isEmpty()) {
        Text(
            "No expenses recorded yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val palette = CategoryColors.slots
    val otherColor = CategoryColors.other
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sliceColors = slices.mapIndexed { index, slice ->
        if (slice.label == "Other") otherColor else palette[index % palette.size]
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Scale the donut with the available width (clamped to a sensible range) so it
            // neither overflows narrow phones nor looks tiny on large-screen devices/tablets.
            val chartSize = (maxWidth * 0.55f).coerceIn(160.dp, 260.dp)
            Canvas(modifier = Modifier.size(chartSize)) {
                val strokeWidth = size.minDimension * 0.28f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f

                slices.forEachIndexed { index, slice ->
                    val sweep = (slice.percent / 100 * 360).toFloat()
                    drawArc(
                        color = sliceColors[index],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
                    )
                    startAngle += sweep
                }

                // A thin gap ring between the donut and its hole keeps adjacent slices from
                // visually bleeding into each other at the center.
                drawCircle(color = trackColor, radius = strokeWidth * 0.14f)
            }
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            slices.forEachIndexed { index, slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawRect(color = sliceColors[index], size = this.size)
                    }
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(
                            slice.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "${formatCurrency(slice.total)}  (${"%.1f".format(slice.percent)}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
