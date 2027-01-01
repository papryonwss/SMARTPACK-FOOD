package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProductEntity::class, AnalysisEntity::class, CalibrationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SmartPackDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun analysisDao(): AnalysisDao
    abstract fun calibrationDao(): CalibrationDao

    companion object {
        @Volatile
        private var INSTANCE: SmartPackDatabase? = null

        fun getInstance(context: Context): SmartPackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartPackDatabase::class.java,
                    "smartpack_food.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
