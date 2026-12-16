package com.example.elderlydialer.di

import android.content.Context
import androidx.room.Room
import com.example.elderlydialer.data.db.AppDatabase
import com.example.elderlydialer.data.db.dao.BlockListDao
import com.example.elderlydialer.data.db.dao.CallStatDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "elderly_dialer.db"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideCallStatDao(database: AppDatabase): CallStatDao {
        return database.callStatDao()
    }

    @Provides
    fun provideBlockListDao(database: AppDatabase): BlockListDao {
        return database.blockListDao()
    }
}