package com.safedm.core.domain

import com.safedm.core.model.Bulletin
import kotlinx.coroutines.flow.Flow

/** Actualités de sécurité : gardées hors ligne, synchronisées avec le serveur (qui fait foi). */
interface NewsRepository {
    fun observe(): Flow<List<Bulletin>>
    fun observe(id: Int): Flow<Bulletin?>

    /** Synchronise ; renvoie les bulletins qui n'étaient pas encore sur le téléphone, ou null hors ligne. */
    suspend fun refresh(): List<Bulletin>?
    suspend fun markRead(id: Int)
}
