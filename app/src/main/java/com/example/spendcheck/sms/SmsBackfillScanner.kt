package com.example.spendcheck.sms

import android.content.Context
import android.provider.Telephony
import com.example.spendcheck.data.Transaction
import com.example.spendcheck.data.TransactionRepository
import com.example.spendcheck.data.TransactionSource
import com.example.spendcheck.parser.SmsParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * SmsBackfillScanner performs a ONE-TIME read of the device's existing SMS inbox
 * (content://sms/inbox) so transactions from before the app was installed show up too.
 *
 * This is deliberately NOT a background job/service - it's a plain suspend function that
 * MainActivity calls once, the first time the app is opened (see the "has the backfill
 * already run" flag in AppPreferences). After that first run it never runs again, so
 * there's no ongoing scanning/polling of the SMS inbox.
 */
object SmsBackfillScanner {

    /**
     * Reads every message from the SMS inbox dated on or after [sinceMillis], runs each
     * through [SmsParser], and inserts any recognized transactions into the database via
     * [repository].
     *
     * [sinceMillis] is normally the start of the calendar month the app was installed in
     * (see MainActivity.installTimeMillis) - we deliberately don't import messages from
     * before that month, since those are outside the window the user is tracking.
     *
     * Runs on Dispatchers.IO since it involves a ContentResolver query and DB writes -
     * callers should invoke this from a coroutine (it will not block the calling thread).
     */
    suspend fun scanAndImport(context: Context, repository: TransactionRepository, sinceMillis: Long): Int =
        withContext(Dispatchers.IO) {
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )

            val parsedTransactions = mutableListOf<Transaction>()

            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(sinceMillis.toString()),
                // Oldest first, so if two identical-looking messages exist the first one
                // in wins as the "canonical" one and later duplicates get skipped.
                "${Telephony.Sms.DATE} ASC"
            )?.use { cursor ->
                val bodyIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)

                while (cursor.moveToNext()) {
                    val body = cursor.getString(bodyIndex) ?: continue
                    val timestamp = cursor.getLong(dateIndex)

                    val parsed = SmsParser.parse(body, timestamp) ?: continue
                    parsedTransactions.add(
                        Transaction(
                            amount = parsed.amount,
                            type = parsed.type,
                            counterparty = parsed.counterparty,
                            timestampMillis = parsed.timestampMillis,
                            source = TransactionSource.SMS_AUTO,
                            rawSmsBody = parsed.rawSmsBody
                        )
                    )
                }
            }

            repository.insertAllParsed(parsedTransactions)
            parsedTransactions.size
        }
}
