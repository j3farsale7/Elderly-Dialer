package com.example.elderlydialer.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.elderlydialer.data.db.dao.BlockListDao
import com.example.elderlydialer.data.db.dao.CallStatDao
import com.example.elderlydialer.data.db.entity.BlockListEntity
import com.example.elderlydialer.data.db.entity.CallStatEntity

@Database(
    entities = [CallStatEntity::class, BlockListEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callStatDao(): CallStatDao
    abstract fun blockListDao(): BlockListDao
}