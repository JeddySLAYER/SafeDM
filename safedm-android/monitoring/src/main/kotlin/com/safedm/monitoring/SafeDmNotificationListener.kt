package com.safedm.monitoring

import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.safedm.core.domain.IncomingMessage
import com.safedm.core.domain.IncomingMessageAnalyzer
import com.safedm.core.domain.MonitoringActivityRepository
import com.safedm.core.domain.ProtectionStatusRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.notifications.AlertNotifier
import com.safedm.core.notifications.ProtectionNotifier
import com.safedm.monitoring.filter.NotificationGate
import com.safedm.monitoring.filter.RawNotification
import com.safedm.monitoring.filter.RecentMessages
import com.safedm.monitoring.filter.SourceResolver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lit les notifications des applications surveillées, analyse chaque nouveau message sur le
 * téléphone et prévient si c'est une arnaque probable. Ne bloque, ne modifie et n'envoie rien.
 *
 * notification → lecture → source surveillée ? → filtres → doublon ? → analyse locale → alerte
 */
@AndroidEntryPoint
class SafeDmNotificationListener : NotificationListenerService() {
    @Inject lateinit var protectionStatus: ProtectionStatusRepository
    @Inject lateinit var prefs: UserPreferencesRepository
    @Inject lateinit var analyzer: IncomingMessageAnalyzer
    @Inject lateinit var notifier: AlertNotifier
    @Inject lateinit var activity: MonitoringActivityRepository
    @Inject lateinit var protectionNotifier: ProtectionNotifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** File bornée : une rafale de notifications ne bloque jamais le système (les plus anciennes cèdent). */
    private val queue = Channel<RawNotification>(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val recent = RecentMessages()

    /** Les messages d'avant ont été vérifiés avant la dernière coupure de l'écoute (ou précèdent l'installation). */
    @Volatile private var since = Long.MAX_VALUE

    override fun onCreate() {
        super.onCreate()
        scope.launch { for (n in queue) for (m in n.messages(since)) runCatching { process(m) }.onFailure { Log.w(TAG, "analyse impossible : ${it.javaClass.simpleName}") } }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onListenerConnected() {
        protectionStatus.refresh()
        // L'écoute est revenue : l'avertissement « SafeDM ne vous protège plus » n'a plus lieu d'être.
        protectionNotifier.update(accessGranted = true)
        // Rattrape les messages arrivés pendant une coupure (redémarrage, mise à jour, mémoire).
        val waiting = runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()
        val connectedAt = System.currentTimeMillis()
        scope.launch {
            val from = activity.activity.first().lastCheckedAtEpochMillis ?: connectedAt
            since = from
            waiting.filter { it.packageName != packageName && it.postTime > from }.sortedBy { it.postTime }
                .forEach { sbn -> runCatching { NotificationReader.read(sbn) }.getOrNull()?.let(queue::trySend) }
        }
    }

    override fun onListenerDisconnected() {
        protectionStatus.refresh()
        // Android coupe parfois l'écoute (mise à jour, mémoire) : on demande à être relié de nouveau.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            requestRebind(android.content.ComponentName(this, SafeDmNotificationListener::class.java))
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        // Lecture rapide sur le fil du système ; tout le reste se fait hors de ce fil.
        val raw = runCatching { NotificationReader.read(sbn) }.getOrNull() ?: return
        queue.trySend(raw)
    }

    private suspend fun process(n: RawNotification) {
        val p = prefs.preferences.first()
        val source = SourceResolver.resolve(n.packageName, p.monitoredSources, p.otherApps, smsPackages()) ?: return
        if (!NotificationGate.accept(n, packageName)) return
        val text = n.text?.trim() ?: return
        if (!recent.firstTime(n.packageName, n.sender, text, n.postTime, n.messageTime)) return
        val appLabel = appLabel(n.packageName)
        val alert = analyzer.analyze(IncomingMessage(source, n.packageName, text, n.postTime, n.sender, appLabel, n.previous)) ?: return
        notifier.notify(alert, appLabel, hideDetails = p.hideAlertText)
    }

    private fun smsPackages(): Set<String> =
        SourceResolver.KnownSmsApps + listOfNotNull(runCatching { Telephony.Sms.getDefaultSmsPackage(this) }.getOrNull())

    private fun appLabel(pkg: String): String? = runCatching {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)).toString()
    }.getOrNull()

    private companion object {
        const val TAG = "SafeDmListener"
    }
}
