package com.johnmanko.app.steamboat.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.johnmanko.app.steamboat.SteamboatApp
import com.johnmanko.app.steamboat.notify.Notify
import kotlinx.coroutines.launch

/**
 * Fires a scheduled message, and after reboot or an update puts the remaining
 * alarms back. A message that cannot go out yet stays scheduled.
 */
class ScheduledSendReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as SteamboatApp
        val messageId = intent?.getLongExtra(Notify.EXTRA_MESSAGE_ID, -1L) ?: -1L
        val pending = goAsync()
        app.appScope.launch {
            try {
                if (messageId > 0L) app.graph.repository.sendIfDue(messageId)
                else app.graph.repository.restoreScheduledSends()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.johnmanko.app.steamboat.action.SEND_SCHEDULED"
    }
}
