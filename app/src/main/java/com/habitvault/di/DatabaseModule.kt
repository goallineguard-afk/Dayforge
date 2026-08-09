package com.habitvault.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.habitvault.data.local.db.HabitVaultDatabase
import com.habitvault.data.local.db.dao.CompletionDao
import com.habitvault.data.local.db.dao.GoalDao
import com.habitvault.data.local.db.dao.HabitDao
import com.habitvault.data.local.db.dao.JournalDao
import com.habitvault.data.local.db.dao.EnergyDao
import com.habitvault.data.local.db.dao.SleepDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val cursor = db.query("PRAGMA table_info(habits)")
            val existingColumns = mutableSetOf<String>()
            cursor.use { c ->
                val nameIndex = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIndex != -1) {
                        existingColumns.add(c.getString(nameIndex))
                    }
                }
            }

            if (!existingColumns.contains("paused")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN paused INTEGER NOT NULL DEFAULT 0")
            }
            if (!existingColumns.contains("reminder_enabled")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN reminder_enabled INTEGER NOT NULL DEFAULT 0")
            }
            if (!existingColumns.contains("reminder_time")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN reminder_time TEXT DEFAULT NULL")
            }
            if (!existingColumns.contains("order_index")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN order_index INTEGER NOT NULL DEFAULT 0")
            }
            if (!existingColumns.contains("archived")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            val habitCols = getTableColumns(db, "habits")
            if (!habitCols.contains("category")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN category TEXT NOT NULL DEFAULT 'OTHER'")
            }
            if (!habitCols.contains("stacked_after_habit_id")) {
                db.execSQL("ALTER TABLE habits ADD COLUMN stacked_after_habit_id TEXT DEFAULT NULL")
            }
            
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS daily_energy (
                    id TEXT NOT NULL PRIMARY KEY,
                    date TEXT NOT NULL,
                    level INTEGER NOT NULL
                )
            """)
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_energy_date ON daily_energy(date)")
            
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS sleep_logs (
                    id TEXT NOT NULL PRIMARY KEY,
                    date TEXT NOT NULL,
                    bedtime TEXT,
                    wake_time TEXT,
                    duration_minutes INTEGER,
                    quality INTEGER
                )
            """)
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sleep_logs_date ON sleep_logs(date)")
        }
        
        private fun getTableColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
            val cols = mutableSetOf<String>()
            val cursor = db.query("PRAGMA table_info($tableName)")
            cursor.use { c ->
                val nameIdx = c.getColumnIndex("name")
                while (c.moveToNext()) {
                    if (nameIdx != -1) cols.add(c.getString(nameIdx))
                }
            }
            return cols
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HabitVaultDatabase {
        return Room.databaseBuilder(
            context,
            HabitVaultDatabase::class.java,
            HabitVaultDatabase.DATABASE_NAME
        )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .build()
    }

    @Provides
    fun provideHabitDao(database: HabitVaultDatabase): HabitDao = database.habitDao()

    @Provides
    fun provideCompletionDao(database: HabitVaultDatabase): CompletionDao = database.completionDao()

    @Provides
    fun provideGoalDao(database: HabitVaultDatabase): GoalDao = database.goalDao()

    @Provides
    fun provideJournalDao(database: HabitVaultDatabase): JournalDao = database.journalDao()

    @Provides
    fun provideEnergyDao(database: HabitVaultDatabase): EnergyDao = database.energyDao()

    @Provides
    fun provideSleepDao(database: HabitVaultDatabase): SleepDao = database.sleepDao()
}
