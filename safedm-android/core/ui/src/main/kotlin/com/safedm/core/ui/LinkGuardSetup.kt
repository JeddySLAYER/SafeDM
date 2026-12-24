package com.safedm.core.ui

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Active ou retire la vérification des liens. SafeDM devient l'application qui ouvre les liens :
 * Android affiche sa propre demande (Android 10+), sinon ses réglages d'applications par défaut.
 * Pour retirer, on ouvre ces mêmes réglages : seul l'utilisateur choisit un autre navigateur.
 * [onDone] est appelé au retour, pour relire l'état réel.
 */
@Composable
fun rememberLinkGuardToggle(active: Boolean, onDone: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { onDone() }
    return {
        val roleRequest = if (!active && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) browserRoleRequest(context) else null
        try {
            launcher.launch(roleRequest ?: Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            launcher.launch(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

private fun browserRoleRequest(context: Context): Intent? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    val roles = context.getSystemService(RoleManager::class.java) ?: return null
    return if (roles.isRoleAvailable(RoleManager.ROLE_BROWSER)) roles.createRequestRoleIntent(RoleManager.ROLE_BROWSER) else null
}
