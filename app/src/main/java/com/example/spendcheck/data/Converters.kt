package com.example.spendcheck.data

import androidx.room.TypeConverter

/**
 * Room can only store primitive types (Int, Long, String, etc.) as columns directly.
 * These TypeConverters teach Room how to turn our enums into a String for storage,
 * and back into an enum when reading a row out.
 */
class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun fromTransactionSource(value: TransactionSource): String = value.name

    @TypeConverter
    fun toTransactionSource(value: String): TransactionSource = TransactionSource.valueOf(value)
}
