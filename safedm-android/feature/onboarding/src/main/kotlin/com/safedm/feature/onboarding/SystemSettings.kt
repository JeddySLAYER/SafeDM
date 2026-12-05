package com.safedm.feature.onboarding

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Ouvre un écran des réglages Android ; repli sur les infos de l'appli si la ROM ne l'a pas. */
internal fun Context.openSystemSettings(action: String, withPackage: Boolean = false) {
    val intent = Intent(action).apply { if (withPackage) data = Uri.fromParts("package", packageName, null) }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        } catch (_: ActivityNotFoundException) {
            // Aucun écran de réglages : l'État de la protection continuera de le signaler.
        }
    }
}
