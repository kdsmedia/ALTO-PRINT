package com.altomedia.altoprint.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PrintJobEntity::class, PrintHistoryEntity::class, PrintPresetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun printJobDao(): PrintJobDao
    abstract fun printHistoryDao(): PrintHistoryDao
    abstract fun printPresetDao(): PrintPresetDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "altoprint.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
