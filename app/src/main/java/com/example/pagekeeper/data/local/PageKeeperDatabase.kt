package com.example.pagekeeper.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [BookEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PageKeeperDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
}
