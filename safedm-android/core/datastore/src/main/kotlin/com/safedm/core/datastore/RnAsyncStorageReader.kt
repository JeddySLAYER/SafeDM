package com.safedm.core.datastore

import android.content.Context
import android.database.sqlite.SQLiteDatabase

/**
 * Lit l'AsyncStorage de l'app RN (base SQLite « RKStorage », table catalystLocalStorage).
 * Elle n'existe que si la nouvelle app remplace l'ancienne (même applicationId, build release).
 */
internal object RnAsyncStorageReader {
    fun read(context: Context, keys: List<String>): Map<String, String> {
        val file = context.getDatabasePath("RKStorage")
        if (!file.exists()) return emptyMap()
        return try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val args = keys.toTypedArray()
                val marks = keys.joinToString(",") { "?" }
                db.rawQuery("SELECT key, value FROM catalystLocalStorage WHERE key IN ($marks)", args).use { c ->
                    buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) }
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
