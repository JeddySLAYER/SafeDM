package com.safedm.core.database.di

import android.content.Context
import androidx.room.Room
import com.safedm.core.database.AlertDao
import com.safedm.core.database.BulletinDao
import com.safedm.core.database.SafeDmDatabase
import com.safedm.core.security.SecretStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    /**
     * Base chiffrée par SQLCipher. La phrase de passe est aléatoire, elle-même chiffrée par une clé
     * de l'Android Keystore. Si elle est perdue (sauvegarde restaurée sur un autre téléphone),
     * l'ancienne base est illisible : on la supprime et l'historique repart vide.
     */
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context, secrets: SecretStore): SafeDmDatabase {
        System.loadLibrary("sqlcipher")
        val passphrase = secrets.databasePassphrase()
        fun open() = Room.databaseBuilder(context, SafeDmDatabase::class.java, SafeDmDatabase.NAME)
            // Copie : SQLCipher peut effacer le tableau après usage.
            .openHelperFactory(SupportOpenHelperFactory(passphrase.copyOf()))
            .addMigrations(SafeDmDatabase.MIGRATION_1_2, SafeDmDatabase.MIGRATION_2_3, SafeDmDatabase.MIGRATION_3_4)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()
        // Deux essais : une erreur passagère (stockage occupé) ne doit pas effacer l'historique.
        repeat(2) {
            val db = open()
            try {
                db.openHelper.writableDatabase
                return db
            } catch (_: Exception) {
                db.close()
            }
        }
        context.deleteDatabase(SafeDmDatabase.NAME)
        return open()
    }

    @Provides
    fun alertDao(db: SafeDmDatabase): AlertDao = db.alertDao()

    @Provides
    fun bulletinDao(db: SafeDmDatabase): BulletinDao = db.bulletinDao()
}
