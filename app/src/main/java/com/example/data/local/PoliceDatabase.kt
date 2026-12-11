package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        RecentSearchEntity::class,
        UserAccountEntity::class,
        GplOverrideEntity::class,
        SetTransferEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PoliceDatabase : RoomDatabase() {
    abstract fun policeDao(): PoliceDao

    companion object {
        @Volatile
        private var INSTANCE: PoliceDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_accounts` (
                        `username` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `passwordSalt` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`username`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gpl_overrides` (
                        `recordId` TEXT NOT NULL,
                        `slNo` INTEGER NOT NULL,
                        `pdfPage` TEXT NOT NULL,
                        `location` TEXT,
                        `stMobSetNX3720` TEXT,
                        `zeroDbGp` TEXT,
                        `threeDbGp` TEXT,
                        `zeroDbMagnetic` TEXT,
                        `whipAntenna` TEXT,
                        `powerSupply` TEXT,
                        `battery12V` TEXT,
                        `tMast` TEXT,
                        `giPole` TEXT,
                        `pneumaticMast` TEXT,
                        `hhSetNX3220` TEXT,
                        `suBattsCharger` TEXT,
                        `paSystem` TEXT,
                        `remarks` TEXT,
                        `equipmentCodesJson` TEXT NOT NULL,
                        `aniRecordsJson` TEXT NOT NULL,
                        `distanceFromDcr` TEXT,
                        `antennaHeightFeet` TEXT,
                        `isCustomRecord` INTEGER NOT NULL,
                        `updatedBy` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `set_transfers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `setCode` TEXT NOT NULL,
                        `aniNumber` TEXT,
                        `fromRecordId` TEXT NOT NULL,
                        `fromLocation` TEXT NOT NULL,
                        `toRecordId` TEXT NOT NULL,
                        `toLocation` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `transferredBy` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): PoliceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PoliceDatabase::class.java,
                    "hathras_police_gpl.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
