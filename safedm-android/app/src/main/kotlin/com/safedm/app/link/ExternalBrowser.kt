package com.safedm.app.link

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

/**
 * Ouvre un lien dans un vrai navigateur, jamais dans SafeDM : quand SafeDM ouvre les liens du
 * téléphone, un simple ACTION_VIEW reviendrait vers lui. S'il y a plusieurs navigateurs, Android
 * demande lequel une fois ; le choix est retenu pour les liens suivants.
 */
object ExternalBrowser {
    private const val PREFS = "safedm_link_browser"
    private const val KEY = "browser_package"

    fun open(context: Context, url: String): Boolean {
        val uri = Uri.parse(if (url.contains("://")) url else "https://$url")
        val view = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val browsers = browsers(context, view)
        val remembered = prefs(context).getString(KEY, null)?.takeIf { it in browsers }
        val default = context.packageManager.resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val target = remembered ?: default?.takeIf { it in browsers } ?: browsers.singleOrNull()
        return try {
            if (target != null) {
                context.startActivity(Intent(view).setPackage(target))
            } else if (browsers.isNotEmpty()) {
                context.startActivity(chooser(context, view))
            } else {
                return false
            }
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /** Applications capables d'ouvrir le lien, sauf SafeDM. */
    private fun browsers(context: Context, view: Intent): List<String> {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PackageManager.MATCH_ALL else 0
        return context.packageManager.queryIntentActivities(view, flags)
            .map { it.activityInfo.packageName }
            .filter { it != context.packageName }
            .distinct()
    }

    private fun chooser(context: Context, view: Intent): Intent {
        val callback = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, BrowserChosenReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0),
        )
        val self = context.packageManager.queryIntentActivities(view, 0)
            .filter { it.activityInfo.packageName == context.packageName }
            .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
        return Intent.createChooser(view, null, callback.intentSender)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, self.toTypedArray())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    internal fun remember(context: Context, packageName: String) {
        prefs(context).edit().putString(KEY, packageName).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Reçoit le navigateur choisi dans la liste d'Android, pour ne plus la montrer. */
class BrowserChosenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val chosen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_CHOSEN_COMPONENT, ComponentName::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_CHOSEN_COMPONENT)
        }
        chosen?.packageName?.takeIf { it != context.packageName }?.let { ExternalBrowser.remember(context, it) }
    }
}
