package com.safedm.core.data.repository

import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/** Résultat d'un appel réseau, sans exception qui remonte vers l'interface. */
internal sealed interface Call<out T> {
    data class Ok<T>(val value: T) : Call<T>
    data class Http(val code: Int) : Call<Nothing>
    data object Offline : Call<Nothing>
    data object Broken : Call<Nothing>
}

internal suspend fun <T> call(block: suspend () -> T): Call<T> = try {
    Call.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Call.Http(e.code())
} catch (_: IOException) {
    Call.Offline
} catch (_: Exception) {
    // Réponse illisible (sérialisation) ou erreur inattendue : jamais de plantage pour un appel facultatif.
    Call.Broken
}
