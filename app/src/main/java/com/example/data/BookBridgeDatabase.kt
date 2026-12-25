package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        BookEntity::class,
        WishlistEntity::class,
        ReadingHistoryEntity::class,
        ExchangeListingEntity::class,
        ExchangeRequestEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BookBridgeDatabase : RoomDatabase() {
    abstract fun dao(): BookBridgeDao

    companion object {
        @Volatile
        private var INSTANCE: BookBridgeDatabase? = null

        fun getInstance(context: Context): BookBridgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BookBridgeDatabase::class.java,
                    "bookbridge.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
