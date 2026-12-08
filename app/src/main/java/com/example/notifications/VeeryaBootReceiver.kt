package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Restores WorkManager periodic rhythm check-ins and scheduled reminders after device reboot
 * or app package update.
 */
class VeeryaBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            VeeryaNotificationManager.rescheduleFromPersistedPrefs(context.applicationContext)
        }
    }
}
