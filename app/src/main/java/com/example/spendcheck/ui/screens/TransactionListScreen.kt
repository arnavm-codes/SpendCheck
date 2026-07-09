package com.example.spendcheck.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.theme.AccentOrangeGradientEnd
import com.example.spendcheck.ui.theme.AccentOrangeGradientStart
import com.example.spendcheck.ui.theme.TransactionColors
import com.example.spendcheck.ui.viewmodel.TransactionViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * The main/home screen - a dashboard with a headline, a "money left this month" summary
 * card, and a color-coded, date-grouped list of transactions below it.
 * Green = earning (money in), Red = expense (money out) - per the app's core requirement.
 *
 * Only "Today" and "Yesterday" date groups are shown for now (older transactions are still
 * in the database and show up once "View All" is expanded within those two groups - grouping
 * by earlier dates, e.g. "This Week"/"Earlier", is a follow-up).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    viewModel: TransactionViewModel,
    onTransactionClick: (Long) -> Unit
) {
    // collectAsStateWithLifecycle observes the ViewModel's StateFlow and automatically
    // recomposes this screen whenever the transaction list changes (new SMS parsed,
    // manual edit, etc.) - no manual refresh logic needed anywhere.
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()

    // Collapsed by default: only a non-scrolling preview of today/yesterday is shown.
    // "View All" swaps the list portion for a scrollable LazyColumn of the same groups.
    var isExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "SpendCheck Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        if (transactions.isEmpty()) {
            EmptyState(modifier = Modifier.padding(innerPadding))
        } else {
            val groups = remember(transactions) { groupByRecentDay(transactions) }

            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                DashboardHeader(transactions = transactions)

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { isExpanded = !isExpanded }) {
                        Text(if (isExpanded) "Show Less" else "View All")
                    }
                }

                if (isExpanded) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 16.dp,
                            start = 12.dp,
                            end = 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groups.forEach { (label, txns) ->
                            item(key = label) { DateSectionHeader(label) }
                            items(txns, key = { it.id }) { transaction ->
                                TransactionRow(
                                    transaction = transaction,
                                    onClick = { onTransactionClick(transaction.id) }
                                )
                            }
                        }
                    }
                } else {
                    // Collapsed preview: only the 3 most recent transactions per section -
                    // "View All" (isExpanded = true above) is what reveals the rest.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Spacer(Modifier.height(4.dp))
                        groups.forEach { (label, txns) ->
                            DateSectionHeader(label)
                            txns.take(COLLAPSED_PREVIEW_COUNT).forEach { transaction ->
                                TransactionRow(
                                    transaction = transaction,
                                    onClick = { onTransactionClick(transaction.id) }
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

/** How many transactions to show per date section when the list is collapsed. */
private const val COLLAPSED_PREVIEW_COUNT = 3

@Composable
private fun DashboardHeader(transactions: List<Transaction>) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        MonthlyLeftCard(transactions)
    }
}

/**
 * A rounded, orange-gradient "money left this month" summary card - earnings minus
 * expenses for the current calendar month. The orange gradient is a fixed brand accent
 * (see AccentOrangeGradientStart/End) rather than a themed color, so it looks the same in
 * both light and dark mode - only the screen background around it changes.
 */
@Composable
private fun MonthlyLeftCard(transactions: List<Transaction>) {
    val monthlyLeft = remember(transactions) {
        val thisMonthTxns = transactions.filter { isInCurrentMonth(it.timestampMillis) }
        val earnings = thisMonthTxns.filter { it.type == TransactionType.CREDIT }.sumOf { it.amount }
        val expenses = thisMonthTxns.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount }
        earnings - expenses
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(listOf(AccentOrangeGradientStart, AccentOrangeGradientEnd))
            )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Text(
                text = "Funds left this month",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatCurrency(monthlyLeft),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "INR",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun DateSectionHeader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

/**
 * Splits [transactions] (already sorted newest-first) into "Today"/"Yesterday" groups,
 * dropping anything older. Grouping by earlier date ranges (e.g. "This Week", "Earlier")
 * is intentionally left out for now - see the [TransactionListScreen] doc comment.
 */
private fun groupByRecentDay(transactions: List<Transaction>): List<Pair<String, List<Transaction>>> {
    val today = transactions.filter { isSameDay(it.timestampMillis, System.currentTimeMillis()) }
    val yesterdayMillis = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
    val yesterday = transactions.filter { isSameDay(it.timestampMillis, yesterdayMillis) }

    return buildList {
        if (today.isNotEmpty()) add("Today" to today)
        if (yesterday.isNotEmpty()) add("Yesterday" to yesterday)
    }
}

private fun isSameDay(millisA: Long, millisB: Long): Boolean {
    val calA = Calendar.getInstance().apply { timeInMillis = millisA }
    val calB = Calendar.getInstance().apply { timeInMillis = millisB }
    return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
        calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
}

private fun isInCurrentMonth(millis: Long): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val now = Calendar.getInstance()
    return cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.MONTH) == now.get(Calendar.MONTH)
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "No transactions yet",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "New SMS transactions will appear here automatically,\nor tap + to add one manually.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, onClick: () -> Unit) {
    val isEarning = transaction.type == TransactionType.CREDIT
    val amountColor = if (isEarning) TransactionColors.earning else TransactionColors.expense

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(transactionBadgeColor(transaction)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = transactionIcon(transaction),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.counterparty,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatDate(transaction.timestampMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = (if (isEarning) "+ " else "- ") + formatCurrency(transaction.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

private val currencyFormat: NumberFormat =
    NumberFormat.getCurrencyInstance(Locale("en", "IN"))

private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

fun formatCurrency(amount: Double): String = currencyFormat.format(amount)

fun formatDate(timestampMillis: Long): String = dateFormat.format(Date(timestampMillis))
