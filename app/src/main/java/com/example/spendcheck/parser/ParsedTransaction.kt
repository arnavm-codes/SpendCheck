package com.example.spendcheck.parser

import com.example.spendcheck.data.TransactionType

/**
 * ParsedTransaction is the output of the SMS parser - a plain data holder, deliberately
 * NOT the same class as the Room [com.example.spendcheck.data.Transaction] entity.
 *
 * Keeping these separate means the parser module knows nothing about Room/the database,
 * and the database module knows nothing about SMS/regex. Whoever calls the parser
 * (SmsReceiver, SmsBackfillScanner) is responsible for converting a ParsedTransaction into
 * a database Transaction. This separation is what makes it easy to add new SMS formats
 * later without touching the database code at all.
 */
data class ParsedTransaction(
    val amount: Double,
    val type: TransactionType,
    val counterparty: String,
    val timestampMillis: Long,
    val rawSmsBody: String
)
