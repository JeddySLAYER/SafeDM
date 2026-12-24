package com.safedm.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AlertEntity::class, BulletinEntity::class], version = 4, exportSchema = true)
abstract class SafeDmDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao
    abstract fun bulletinDao(): BulletinDao

    companion object {
        const val NAME = "safedm.db"

        /** v2 : application d'origine (« Autres applications »). */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alerts ADD COLUMN source_package TEXT")
                db.execSQL("ALTER TABLE alerts ADD COLUMN source_label TEXT")
            }
        }

        /** v3 : informations pratiques du message (montants, numéros, codes…), en JSON. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alerts ADD COLUMN facts TEXT NOT NULL DEFAULT '[]'")
            }
        }

        /** v4 : actualités de sécurité, gardées hors ligne. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bulletins` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, " +
                        "`level` TEXT NOT NULL, `published_at` INTEGER NOT NULL, `category` TEXT, `action` TEXT, `source_name` TEXT, " +
                        "`source_url` TEXT, `expires_at` INTEGER, `read` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }
    }
}
