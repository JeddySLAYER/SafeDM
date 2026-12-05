package com.safedm.core.domain

/** Une application du téléphone qui peut être protégée (elle a une icône dans le lanceur). */
data class InstalledApp(val packageName: String, val label: String)

interface InstalledAppsRepository {
    /**
     * Toutes les applications lançables, sauf SafeDM et celles déjà proposées comme recommandées,
     * triées par nom. Lecture faite hors du thread principal.
     */
    suspend fun otherApps(): List<InstalledApp>

    /** Nom affiché d'une application installée, ou null si elle a été désinstallée. */
    fun label(packageName: String): String?
}
