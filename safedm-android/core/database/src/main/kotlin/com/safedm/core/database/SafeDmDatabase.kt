package com.safedm.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AlertEntity::class], version = 3, exportSchema = true)
abstract class SafeDmDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao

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
    }
}
