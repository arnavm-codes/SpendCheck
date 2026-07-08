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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.spendcheck.ui.theme.TransactionColors
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Summary/charts screen: shows spend vs income per month (last 6 months) as a bar chart,
 * plus a breakdown of total spend per counterparty (merchant/sender).
 *
 * All aggregation happens locally on-device from the same Room data the list screen uses -
 * nothing here reaches out to the network.
 *
 * NOTE ON CHARTING LIBRARY: the original plan was to use Vico for this screen. Vico's
 * Cartesian-chart API changed multiple times across its 2.0.0 alpha releases, and pinning
 * this project to the wrong alpha's exact API would risk a build that doesn't compile with
 * no easy way to verify locally. Rather than guess, this screen instead uses a small,
 * dependency-free bar chart built directly with Compose's Canvas - it's simple enough to
 * read/modify, and there's no external API to get subtly wrong. Vico (or another chart
 * library) can be dropped in later by adding the dependency back and replacing just the
 * body of [MonthlyBarChart].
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
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
                Text("Monthly Income vs Spend", style = MaterialTheme.typography.titleMedium)
                Spacer()
                MonthlyBarChart(transactions)
                Spacer()
                LegendRow()
                Spacer()
                Text("Top Senders / Merchants (spend)", style = MaterialTheme.typography.titleMedium)
                Spacer()
                TopCounterpartiesList(transactions)
            }
        }
    }
}

@Composable
private fun Spacer() = androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))

/** Groups transactions by "yyyy-MM" and sums credit/debit totals per month. */
private data class MonthTotals(val label: String, val credit: Double, val debit: Double)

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
                credit = txns.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount },
                debit = txns.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
            )
        }
}

/**
 * A minimal grouped bar chart: one green (credit) + one red (debit) bar per month,
 * drawn directly with Canvas. Heights are scaled relative to the largest single value
 * across all months so bars are comparable at a glance.
 */
@Composable
private fun MonthlyBarChart(transactions: List<Transaction>) {
    val totals = remember(transactions) { monthlyTotals(transactions) }
    val creditColor = TransactionColors.credit
    val debitColor = TransactionColors.debit
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall

    val maxValue = remember(totals) {
        totals.maxOfOrNull { maxOf(it.credit, it.debit) }?.coerceAtLeast(1.0) ?: 1.0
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
            val creditBarHeight = (month.credit / maxValue * chartHeight).toFloat()
            val debitBarHeight = (month.debit / maxValue * chartHeight).toFloat()

            val creditX = groupStartX + groupWidth / 2f - barWidth - gapBetweenBars / 2f
            val debitX = groupStartX + groupWidth / 2f + gapBetweenBars / 2f

            drawRect(
                color = creditColor,
                topLeft = Offset(creditX, chartHeight - creditBarHeight),
                size = Size(barWidth, creditBarHeight)
            )
            drawRect(
                color = debitColor,
                topLeft = Offset(debitX, chartHeight - debitBarHeight),
                size = Size(barWidth, debitBarHeight)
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
        LegendItem(color = TransactionColors.credit, label = "Credit (received)")
        LegendItem(color = TransactionColors.debit, label = "Debit (spent)")
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Canvas must be given BOTH dimensions via .size() - drawRect() paints a fixed
        // 12x12dp square regardless of the composable's actual layout size, so if the
        // layout only reserves height (no width), the square renders with zero reserved
        // space and visually overlaps whatever comes next in the Row. .size(12.dp) makes
        // the reserved layout space match what's actually drawn.
        Canvas(modifier = Modifier.size(12.dp)) {
            // drawScope.size here is the Canvas's actual layout size (12x12dp in px),
            // fixed by the .size(12.dp) modifier above.
            drawRect(color = color, size = this.size)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 6.dp)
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(totals) { (name, total) ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        formatCurrency(total),
                        fontWeight = FontWeight.Bold,
                        color = TransactionColors.debit
                    )
                }
            }
        }
    }
}
