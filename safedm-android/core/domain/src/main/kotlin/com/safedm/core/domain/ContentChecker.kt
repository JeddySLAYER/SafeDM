package com.safedm.core.domain

import com.safedm.core.model.CheckOutcome
import com.safedm.core.model.CheckStep
import kotlinx.coroutines.flow.Flow

/** Progression d'une vérification manuelle : étapes en cours, puis résultat. */
sealed interface CheckProgress {
    data class Running(val step: CheckStep) : CheckProgress
    data class Finished(val outcome: CheckOutcome) : CheckProgress
}

/** Vérifie un contenu fourni par l'utilisateur. Implémenté par le moteur local (étape 5). */
interface ContentChecker {
    fun check(content: String): Flow<CheckProgress>
}
