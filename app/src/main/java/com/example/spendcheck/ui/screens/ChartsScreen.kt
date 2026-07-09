package com.example.spendcheck.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.theme.CategoryColors
import com.example.spendcheck.ui.theme.TransactionColors
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.Locale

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
                Spacer()
                Text("Top Senders / Merchants (expenses)", style = MaterialTheme.typography.titleMedium)
                Spacer()
                TopCounterpartiesList(transactions)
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

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryStat(
                    label = "Earnings",
                    value = formatCurrency(totalEarnings),
                    color = TransactionColors.earning
                )
                SummaryStat(
                    label = "Expenses",
                    value = formatCurrency(totalExpenses),
                    color = TransactionColors.expense
                )
            }
            Spacer()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryStat(
                    label = "Net",
                    value = (if (net >= 0) "+" else "") + formatCurrency(net),
                    color = if (net >= 0) TransactionColors.earning else TransactionColors.expense
                )
                SummaryStat(
                    label = "% of earnings spent",
                    value = "%.1f%%".format(spentPercentOfEarnings),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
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

/**
 * A minimal grouped bar chart: one green (earning) + one red (expense) bar per month,
 * drawn directly with Canvas. Heights are scaled relative to the largest single value
 * across all months so bars are comparable at a glance.
 */
@Composable
private fun MonthlyBarChart(transactions: List<Transaction>) {
    val totals = remember(transactions) { monthlyTotals(transactions) }
    val earningColor = TransactionColors.earning
    val expenseColor = TransactionColors.expense
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall

    val maxValue = remember(totals) {
        totals.maxOfOrNull { maxOf(it.earning, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
    }

    Canvas(modifier = Modifier.fillMaxWidth().height(220.dp)) {
        if (totals.isEmpty()) return@Canvas

        val labelReservedHeight = 32.dp.toPx()
        val chartHeight = size.height - labelReservedHeight
        val groupWidth = size.width / totals.size
        val barWidth = groupWidth * 0.3f
        val gapBetweenBars = groupWidth * 0.08f

        totals.forEachIndexed { index, month ->
            val groupStartX = index * groupWidth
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
            start = Offset(0f, chartHeight),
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
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(220.dp)) {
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
