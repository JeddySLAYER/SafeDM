package com.safedm.core.model

/**
 * Gravité affichée à l'utilisateur. Toujours accompagnée d'un libellé (jamais la couleur seule).
 * La confiance du moteur est mesurée à part : une confiance basse donne [UNCERTAIN], jamais [MEDIUM].
 */
enum class Severity {
    SAFE,
    UNCERTAIN,
    MEDIUM,
    HIGH,
    CRITICAL,
    ;

    val isThreat: Boolean get() = this >= MEDIUM
}
