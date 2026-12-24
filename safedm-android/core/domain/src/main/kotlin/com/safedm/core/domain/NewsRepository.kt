package com.safedm.core.domain

import com.safedm.core.model.Bulletin
import kotlinx.coroutines.flow.Flow

/** Résultat d'une synchronisation. Une panne du serveur n'est pas une absence de connexion : l'app ne dit pas l'un pour l'autre. */
sealed interface NewsSync {
    /** [fresh] : les bulletins qui n'étaient pas encore sur le téléphone. */
    data class Done(val fresh: List<Bulletin>) : NewsSync
    data object Offline : NewsSync
    data object Failed : NewsSync
}

/** Actualités de sécurité : gardées hors ligne, synchronisées avec le serveur (qui fait foi). */
interface NewsRepository {
    fun observe(): Flow<List<Bulletin>>
    fun observe(id: Int): Flow<Bulletin?>

    suspend fun refresh(): NewsSync
    suspend fun markRead(id: Int)
}
