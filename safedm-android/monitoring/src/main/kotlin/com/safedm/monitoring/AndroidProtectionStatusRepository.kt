package com.safedm.monitoring

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.content.pm.PackageManager
import android.provider.Telephony
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.safedm.core.domain.ProtectionStatus
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.model.MessageSource
import com.safedm.core.model.MonitorableSources
import com.safedm.core.model.packageNames
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Lit l'état réel auprès d'Android, puis à chaque retour de l'app au premier plan. */
@Singleton
internal class AndroidProtectionStatusRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : ProtectionStatusRepository {
    private val state = MutableStateFlow(read())
    override val status: StateFlow<ProtectionStatus> = state.asStateFlow()

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) = refresh()
            },
        )
    }

    override fun refresh() {
        state.value = read()
    }

    private fun read(): ProtectionStatus {
        val power = context.getSystemService(PowerManager::class.java)
        return ProtectionStatus(
            notificationAccess = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context),
            batteryUnrestricted = power?.isIgnoringBatteryOptimizations(context.packageName) == true,
            installedSources = MonitorableSources.mapNotNull { source -> resolvePackage(source)?.let { source to it } }.toMap(),
            // Couvre la permission POST_NOTIFICATIONS (Android 13+) et les notifications coupées à la main.
            alertsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            linkGuard = opensLinks(),
        )
    }

    /** SafeDM est l'application qui ouvre les liens web. */
    private fun opensLinks(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_BROWSER)) return roles.isRoleHeld(RoleManager.ROLE_BROWSER)
        }
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).addCategory(Intent.CATEGORY_BROWSABLE)
        return context.packageManager.resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName
    }

    /** Premier paquet installé de la source ; pour les SMS, l'application SMS par défaut. */
    private fun resolvePackage(source: MessageSource): String? {
        if (source == MessageSource.SMS) return Telephony.Sms.getDefaultSmsPackage(context)
        return source.packageNames.firstOrNull { isInstalled(it) }
    }

    private fun isInstalled(packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0).enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
