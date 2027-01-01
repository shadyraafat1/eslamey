package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.widget.SakinaWidgetStore

/**
 * Automatically recalculates and reschedules Adhan, Pre-Prayer, Salawat, Morning/Evening Adhkar,
 * and Friday Sunnah alarms and refreshes Home Screen Widgets after device reboot, package update,
 * clock/DST/timezone change, date rollover, or Exact Alarm permission grant.
 */
class SakinaBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val shouldReschedule = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED

        if (shouldReschedule) {
            val appCtx = context.applicationContext
            SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            SakinaWidgetStore.refreshNextPrayerFromSavedTimings(appCtx)
        }
    }
}
