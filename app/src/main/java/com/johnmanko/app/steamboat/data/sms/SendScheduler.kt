package com.johnmanko.app.steamboat.data.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.johnmanko.app.steamboat.notify.Notify
import com.johnmanko.app.steamboat.sms.ScheduledSendReceiver

/** Wakes the app at the time a message should be sent. */
class SendScheduler(private val context: Context) {
    fun schedule(messageId: Long, at: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending(messageId)
        val whenAt = at.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        if (canExact(alarm)) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pending)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pending)
        }
    }

    fun cancel(messageId: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending(messageId)
        alarm.cancel(pending)
        pending.cancel()
    }

    fun canExact(): Boolean = canExact(context.getSystemService(AlarmManager::class.java))

    private fun canExact(alarm: AlarmManager?): Boolean {
        if (alarm == null) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return alarm.canScheduleExactAlarms()
    }

    private fun pending(messageId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            messageId.toInt(),
            Intent(context, ScheduledSendReceiver::class.java).apply {
                action = ScheduledSendReceiver.ACTION
                putExtra(Notify.EXTRA_MESSAGE_ID, messageId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
