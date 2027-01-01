package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class SakinaCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        SakinaWidgetStore.refreshNextPrayerFromSavedTimings(context.applicationContext)
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SakinaCompactWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            ids.forEach { id ->
                updateSingleWidget(context, appWidgetManager, id)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, SakinaCompactWidgetProvider::class.java)
            return try {
                appWidgetManager.requestPinAppWidget(provider, null, null)
            } catch (_: Exception) {
                false
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val data = SakinaWidgetStore.load(context)
            val theme = data.theme
            val views = RemoteViews(context.packageName, R.layout.widget_sakina_compact)

            views.setInt(R.id.compact_widget_root, "setBackgroundResource", theme.rootBackgroundRes)
            views.setInt(R.id.compact_widget_prayer_time, "setBackgroundResource", theme.pillBackgroundRes)

            views.setTextColor(R.id.compact_widget_city, theme.secondaryTextHex)
            views.setTextColor(R.id.compact_widget_prayer_name, theme.primaryTextHex)
            views.setTextColor(R.id.compact_widget_prayer_time, theme.accentTextHex)

            views.setTextViewText(R.id.compact_widget_city, "سكينة • ${data.cityNameAr}")
            views.setTextViewText(R.id.compact_widget_prayer_name, "الصلاة القادمة: ${data.nextPrayerNameAr}")
            views.setTextViewText(R.id.compact_widget_prayer_time, data.nextPrayerTimeAr)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                511,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.compact_widget_root, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
