package com.example.spendcheck.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionType
import com.example.spendcheck.ui.theme.TransactionBadgeColors

/**
 * Picks an icon for a transaction row.
 *
 * Most SMS-parsed transactions never have [Transaction.category] set (the parser doesn't
 * infer one - see the comment on that field), so relying on category alone would leave
 * nearly every auto-imported transaction with a generic icon. Instead this "auto detect"
 * matches keywords in the category (if present), counterparty, note, and raw SMS body
 * against the same category vocabulary offered in the Add/Edit screen's quick-pick list
 * (see EXPENSE_CATEGORIES/EARNING_CATEGORIES), falling back to a plain up/down arrow
 * for the transaction's type when nothing matches.
 */
fun transactionIcon(transaction: Transaction): ImageVector {
    val haystack = buildString {
        append(transaction.category.orEmpty())
        append(' ')
        append(transaction.counterparty)
        append(' ')
        append(transaction.note.orEmpty())
        append(' ')
        append(transaction.rawSmsBody.orEmpty())
    }.lowercase()

    fun any(vararg keywords: String) = keywords.any { haystack.contains(it) }

    return when {
        any("food", "restaurant", "swiggy", "zomato", "cafe", "coffee", "dine", "eat", "grocer", "bigbasket", "blinkit", "zepto") ->
            Icons.Default.Fastfood
        any("shopping", "amazon", "flipkart", "myntra", "mall", "store", "retail", "shop") ->
            Icons.Default.ShoppingBag
        any("bill", "electricity", "recharge", "utility", "water bill", "broadband", "wifi", "dth", "gas bill") ->
            Icons.Default.Receipt
        any("travel", "uber", "ola", "flight", "irctc", "train", "cab", "taxi", "fuel", "petrol", "diesel", "metro") ->
            Icons.Default.DirectionsCar
        any("rent") ->
            Icons.Default.Home
        any("entertainment", "movie", "netflix", "prime video", "hotstar", "spotify", "bookmyshow") ->
            Icons.Default.Movie
        any("health", "hospital", "pharmacy", "medical", "doctor", "medicine", "clinic") ->
            Icons.Default.LocalHospital
        any("salary", "payroll") ->
            Icons.Default.Work
        any("relative", "family", "mom", "dad", "friend") ->
            Icons.Default.Groups
        any("side hustle", "freelance", "consulting") ->
            Icons.Default.Work
        any("gift") ->
            Icons.Default.CardGiftcard
        any("refund", "cashback", "reversal") ->
            Icons.Default.Replay
        any("interest") ->
            Icons.Default.Percent
        any("transfer", "upi", "neft", "imps", "rtgs") ->
            Icons.Default.SwapHoriz
        transaction.type == TransactionType.CREDIT ->
            Icons.Outlined.ArrowCircleUp
        else ->
            Icons.Outlined.ArrowCircleDown
    }
}

/**
 * Picks a color for the circle behind a transaction row's icon, from [TransactionBadgeColors].
 * Deterministic per transaction (hashed off [Transaction.id]) so a given row's badge color
 * stays the same across recompositions/scroll, but otherwise just an "avatar color" for
 * visual variety - it's not a category legend, so two transactions in the same category can
 * land on different colors.
 */
@Composable
fun transactionBadgeColor(transaction: Transaction): Color {
    val palette = TransactionBadgeColors.palette
    val index = Math.floorMod(transaction.id, palette.size.toLong()).toInt()
    return palette[index]
}
