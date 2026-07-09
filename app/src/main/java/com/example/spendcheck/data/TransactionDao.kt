package com.example.spendcheck.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * TransactionDao (Data Access Object) is where we declare every SQL query the app can run
 * against the "transactions" table. Room reads these annotations at compile time and
 * generates the actual JDBC/SQLite code for us - we never write raw SQL glue code.
 *
 * Functions returning Flow<...> are "reactive": Room automatically re-emits a new list
 * whenever the underlying table changes, so the UI updates itself with no manual refresh.
 */
@Dao
interface TransactionDao {

    // All transactions, most recent first. This backs the main list screen.
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    // A single transaction by id - used by the Add/Edit screen when editing.
    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    // Used by the charts screen to aggregate spend/income between two dates.
    @Query("SELECT * FROM transactions WHERE timestampMillis BETWEEN :startMillis AND :endMillis ORDER BY timestampMillis DESC")
    fun getTransactionsBetween(startMillis: Long, endMillis: Long): Flow<List<Transaction>>

    // Used by the SMS backfill scanner to avoid inserting the same SMS twice if the scan
    // is ever re-run (e.g. if the user reinstalls the app).
    @Query("SELECT COUNT(*) FROM transactions WHERE rawSmsBody = :rawSmsBody AND timestampMillis = :timestampMillis")
    suspend fun countMatchingSms(rawSmsBody: String, timestampMillis: Long): Int

    // insert() returns the new row's generated id - handy when we need to navigate straight
    // to editing the row we just created.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: Transaction): Long

    // Bulk insert used by the one-time backfill scan for efficiency.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(transactions: List<Transaction>)

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    // Used by the "Delete records" action in Settings to wipe all gathered/entered
    // transaction data while leaving SharedPreferences-backed user settings untouched.
    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
