package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PeriodRecordEntity::class,
        DailyCheckInEntity::class,
        CheckInSymptomEntity::class,
        HealthArticleEntity::class,
        HealthDocumentEntity::class,
        EmergencyContactEntity::class,
        UserSettingEntity::class,
        AdminSettingEntity::class,
        ReminderConfigEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun periodDao(): PeriodDao
    abstract fun dailyCheckInDao(): DailyCheckInDao
    abstract fun healthArticleDao(): HealthArticleDao
    abstract fun healthDocumentDao(): HealthDocumentDao
    abstract fun emergencyContactDao(): EmergencyContactDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        const val DATABASE_NAME = "cycle_and_care.db"

        /**
         * Explicit forward-migration slot ready for future schema versions so user records
         * are never dropped via destructive migration.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.execSQL("PRAGMA foreign_keys = ON;")
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
