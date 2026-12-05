package com.safedm.core.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.safedm.core.domain.AlertRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * « Ce n'est pas une arnaque » depuis la notification, sans ouvrir l'app : comme dans l'écran
 * Résultat, l'alerte est retirée de l'historique, puis la notification disparaît.
 */
@AndroidEntryPoint
class NotScamReceiver : BroadcastReceiver() {
    @Inject lateinit var alerts: AlertRepository
    @Inject lateinit var notifier: AlertNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_ALERT_ID) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                alerts.delete(id)
                NotificationManagerCompat.from(context).cancel(AlertNotifier.TAG, id.hashCode())
                notifier.updateSummary()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.safedm.action.NOT_SCAM"
        const val EXTRA_ALERT_ID = "alert_id"
    }
}
