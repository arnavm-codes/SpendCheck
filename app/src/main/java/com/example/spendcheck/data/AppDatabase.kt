package com.example.spendcheck.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * AppDatabase is the single Room database for the whole app.
 *
 * We only ever want ONE instance of this open at a time (opening a SQLite database is
 * relatively expensive), so this class is wired up as a manual singleton via
 * [getInstance] below - no dependency-injection framework needed for something this small.
 */
@Database(
    entities = [Transaction::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao

    companion object {
        // @Volatile ensures writes to this field are immediately visible to other threads -
        // important since the database can be first accessed from a background thread
        // (e.g. the SMS receiver) as well as the UI thread.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            // Double-checked locking: cheap on the common path (INSTANCE already set),
            // only synchronizes the one time we actually need to build the database.
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "spendcheck.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
