package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ModeScoreEntity::class,
        CustomLevelEntity::class,
        ReplayEntity::class,
        AudioProfileEntity::class,
        CustomizationPresetEntity::class,
        AchievementStateEntity::class,
        MissionStateEntity::class,
        LeaderboardEntity::class,
        VaultBackupEntity::class,
        LocalProfileSlotEntity::class,
        RedeemedCodeEntity::class,
        RewardCodeEntity::class,
        CoinTransactionEntity::class,
        RunHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SGDataVaultDatabase : RoomDatabase() {
    abstract fun dao(): SGDataVaultDao

    companion object {
        @Volatile
        private var INSTANCE: SGDataVaultDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `local_profiles` (
                        `profileId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `profileJson` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `redeemed_codes` (
                        `profileId` TEXT NOT NULL,
                        `codeId` TEXT NOT NULL,
                        `coinsAwarded` INTEGER NOT NULL,
                        `redeemedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`, `codeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_codes` (
                        `codeId` TEXT NOT NULL,
                        `normalizedCode` TEXT NOT NULL,
                        `coinsReward` INTEGER NOT NULL,
                        `bannerMessage` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `createdAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`codeId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `coin_transactions` (
                        `id` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `deltaCoins` INTEGER NOT NULL,
                        `balanceAfter` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `run_history` (
                        `id` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `modeId` TEXT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `birdId` TEXT NOT NULL,
                        `dimensionId` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `distanceMeters` REAL NOT NULL,
                        `durationSec` REAL NOT NULL,
                        `coinsEarned` INTEGER NOT NULL,
                        `treasuresFound` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): SGDataVaultDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SGDataVaultDatabase::class.java,
                    "sg_datavault_flight56.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
