package com.safedm.monitoring

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.safedm.core.domain.InstalledApp
import com.safedm.core.domain.InstalledAppsRepository
import com.safedm.core.domain.ProtectionStatusRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Applications lançables, visibles grâce à la requête `<queries>` sur l'intent LAUNCHER :
 * pas besoin de la permission QUERY_ALL_PACKAGES, très encadrée par le Play Store.
 */
@Singleton
internal class AndroidInstalledAppsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val protection: ProtectionStatusRepository,
) : InstalledAppsRepository {
    override suspend fun otherApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val recommended = protection.status.value.installedSources.values.toSet()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val collator = Collator.getInstance(Locale.FRANCE)
        pm.queryIntentActivities(launcher, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != context.packageName && it !in recommended }
            .mapNotNull { pkg -> label(pkg)?.let { InstalledApp(pkg, it) } }
            .sortedWith(compareBy(collator) { it.label })
    }

    override fun label(packageName: String): String? = try {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}
