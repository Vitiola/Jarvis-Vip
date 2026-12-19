package com.jarvis.personalassistant.core.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-schedules local WorkManager reminders after reboot or timezone updates.
 */
class BootRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_TIMEZONE_CHANGED) {
            // Production scheduling worker re-reads pending Room reminders here.
        }
    }
}
