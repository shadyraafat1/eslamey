package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.content.RamadanHub
import com.example.data.content.RamadanPrefsStore

class SakinaRamadanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SakinaRamadanWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            ids.forEach { id ->
                updateSingleWidget(context, appWidgetManager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val data = SakinaWidgetStore.load(context)
            val theme = data.theme
            val offset = RamadanPrefsStore.loadHijriOffset(context)
            val snapshot = RamadanHub.computeSnapshot(offsetDays = offset)

            val views = RemoteViews(context.packageName, R.layout.widget_sakina_ramadan)

            // Apply selected glass theme
            views.setInt(R.id.ramadan_widget_root, "setBackgroundResource", theme.rootBackgroundRes)
            views.setInt(R.id.ramadan_widget_tile_ramadan, "setBackgroundResource", theme.pillBackgroundRes)
            views.setInt(R.id.ramadan_widget_tile_eid, "setBackgroundResource", theme.pillBackgroundRes)

            views.setTextColor(R.id.ramadan_widget_header, theme.secondaryTextHex)
            views.setTextColor(R.id.ramadan_widget_ramadan_label, theme.secondaryTextHex)
            views.setTextColor(R.id.ramadan_widget_ramadan_days, theme.primaryTextHex)
            views.setTextColor(R.id.ramadan_widget_eid_label, theme.secondaryTextHex)
            views.setTextColor(R.id.ramadan_widget_eid_days, theme.accentTextHex)

            views.setTextViewText(
                R.id.ramadan_widget_ramadan_label,
                if (snapshot.isCurrentlyRamadan) "رمضان كريم" else "باقي على رمضان"
            )
            views.setTextViewText(
                R.id.ramadan_widget_ramadan_days,
                if (snapshot.isCurrentlyRamadan) "اليوم ${snapshot.ramadanDayNumber}"
                else "${snapshot.ramadanCountdown.days} يوم"
            )
            views.setTextViewText(
                R.id.ramadan_widget_eid_label,
                if (snapshot.upcomingEidNameAr.contains("الفطر")) "عيد الفطر" else "عيد الأضحى"
            )
            views.setTextViewText(
                R.id.ramadan_widget_eid_days,
                "${snapshot.eidCountdown.days} يوم"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "ramadan")
            }
            val openPending = PendingIntent.getActivity(
                context,
                5301,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.ramadan_widget_root, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
