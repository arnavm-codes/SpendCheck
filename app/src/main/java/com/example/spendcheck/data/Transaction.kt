package com.example.spendcheck.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * TransactionType distinguishes money coming IN (an "earning") from money going OUT
 * (an "expense"). Using an enum (instead of e.g. a raw Boolean or String) makes the code
 * self-documenting and lets Room store it safely as text in the database.
 *
 * NOTE: the enum constants themselves are kept as CREDIT/DEBIT even though the UI now
 * labels these "Earnings"/"Expenses" - Room persists enums by [name], so renaming these
 * constants would make every existing stored row unreadable (valueOf() would throw) with
 * no migration in place. Only the user-facing strings changed; see [TransactionColors].
 */
enum class TransactionType {
    CREDIT, // an earning: money received
    DEBIT   // an expense: money spent
}

/**
 * TransactionSource records how a transaction entered the database - this is useful later
 * if you want to e.g. only auto-delete SMS-parsed rows, or show a "manually added" badge.
 */
enum class TransactionSource {
    SMS_AUTO,   // parsed automatically from an SMS
    MANUAL      // typed in by the user via the Add/Edit screen
}

/**
 * Transaction is a Room "Entity" - this class maps 1:1 to a row in the "transactions"
 * table in the local SQLite database. Room generates the actual SQL for us based on
 * this class and the annotations below.
 *
 * Every field here is plain, simple data - there is no logic in this class. That's
 * intentional: entities should just describe the shape of stored data.
 */
@Entity(tableName = "transactions")
data class Transaction(
    // autoGenerate = true means Room/SQLite assigns a unique id automatically on insert.
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    // The transaction amount, always stored as a positive number.
    // Whether it's a gain or loss is determined by [type], not by the sign of this value.
    val amount: Double,

    val type: TransactionType,

    // Who the money went to/came from - e.g. a UPI handle, merchant name, or bank sender ID.
    val counterparty: String,

    // Optional free-form category (e.g. "Food", "Rent"). Null/blank means "Uncategorized".
    // Kept as a simple string (not its own table) to keep v1 simple - see SmsParser for
    // where this could later be inferred automatically.
    val category: String? = null,

    // When the transaction happened, stored as epoch milliseconds (UTC).
    // Storing a Long instead of a Date/Instant keeps Room's schema simple with no extra
    // TypeConverters required for the primary sort/filter field.
    val timestampMillis: Long,

    // Where this row came from - auto-parsed vs manually entered.
    val source: TransactionSource,

    // The raw SMS body this was parsed from, if any. Kept around so you can always go back
    // and see exactly what text produced this transaction (useful for debugging the parser,
    // or manually correcting a bad parse).
    val rawSmsBody: String? = null,

    // Free-form user note, editable in the Add/Edit screen.
    val note: String? = null
)
