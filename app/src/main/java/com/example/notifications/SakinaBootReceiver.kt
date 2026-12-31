package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.widget.SakinaHomeWidgetProvider

/**
 * Automatically reschedules Adhan, Pre-Prayer, Salawat, Morning/Evening Adhkar,
 * and Friday Sunnah alarms and refreshes Home Screen Widgets after device reboot.
 */
class SakinaBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            SakinaHomeWidgetProvider.updateAllWidgets(context.applicationContext)
        }
    }
}
