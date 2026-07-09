package com.example.spendcheck.data

import kotlinx.coroutines.flow.Flow

/**
 * TransactionRepository sits between the UI/ViewModel layer and the Room DAO.
 *
 * Right now it's a thin wrapper that just delegates to [TransactionDao]. The point of
 * having it at all - even though it looks redundant today - is that it gives us ONE place
 * to later add logic that isn't pure SQL, e.g. "insert a parsed SMS transaction only if
 * an identical one doesn't already exist" (see [insertParsedIfNew]), without the UI layer
 * ever needing to know about those details.
 */
class TransactionRepository(private val dao: TransactionDao) {

    fun getAllTransactions(): Flow<List<Transaction>> = dao.getAllTransactions()

    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>> =
        dao.getTransactionsBetween(startMillis, endMillis)

    suspend fun getTransactionById(id: Long): Transaction? = dao.getTransactionById(id)

    suspend fun insert(transaction: Transaction): Long = dao.insert(transaction)

    suspend fun update(transaction: Transaction) = dao.update(transaction)

    suspend fun delete(transaction: Transaction) = dao.delete(transaction)

    suspend fun deleteAllTransactions() = dao.deleteAll()

    /**
     * Inserts a transaction parsed from an SMS, but only if we haven't already stored an
     * identical one (same raw SMS text + same timestamp). This protects against duplicate
     * entries if the real-time receiver and the backfill scanner ever overlap, or if the
     * backfill scan is re-run.
     */
    suspend fun insertParsedIfNew(transaction: Transaction): Boolean {
        val rawBody = transaction.rawSmsBody ?: return run {
            dao.insert(transaction)
            true
        }
        val alreadyExists = dao.countMatchingSms(rawBody, transaction.timestampMillis) > 0
        if (alreadyExists) return false
        dao.insert(transaction)
        return true
    }

    /** Bulk version of [insertParsedIfNew], used by the backfill scanner. */
    suspend fun insertAllParsed(transactions: List<Transaction>) {
        // We de-dupe one at a time rather than a single bulk statement so each SMS is
        // checked against what's already in the table (including earlier items in this
        // same batch would be handled correctly too, since each insert commits immediately).
        for (t in transactions) {
            insertParsedIfNew(t)
        }
    }
}
