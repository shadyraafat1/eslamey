package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class SakinaHomeWidgetProvider : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            SakinaWidgetStore.cycleDhikr(context)
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.example.sakina.ACTION_WIDGET_REFRESH"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SakinaHomeWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            ids.forEach { id ->
                updateSingleWidget(context, appWidgetManager, id)
            }
            SakinaCompactWidgetProvider.updateAllWidgets(context)
            SakinaAyahWidgetProvider.updateAllWidgets(context)
            SakinaRamadanWidgetProvider.updateAllWidgets(context)
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, SakinaHomeWidgetProvider::class.java)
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
            val views = RemoteViews(context.packageName, R.layout.widget_sakina_prayer)

            // Apply selected glass theme drawables
            views.setInt(R.id.widget_root, "setBackgroundResource", theme.rootBackgroundRes)
            views.setInt(R.id.widget_hero_container, "setBackgroundResource", theme.pillBackgroundRes)
            views.setInt(R.id.widget_refresh_btn, "setBackgroundResource", theme.pillBackgroundRes)

            val pillIds = listOf(
                R.id.widget_pill_fajr,
                R.id.widget_pill_dhuhr,
                R.id.widget_pill_asr,
                R.id.widget_pill_maghrib,
                R.id.widget_pill_isha
            )
            pillIds.forEach { pillId ->
                views.setInt(pillId, "setBackgroundResource", theme.pillBackgroundRes)
            }

            // Apply theme text colors
            views.setTextColor(R.id.widget_title, theme.primaryTextHex)
            views.setTextColor(R.id.widget_hijri_date, theme.secondaryTextHex)
            views.setTextColor(R.id.widget_refresh_btn, theme.primaryTextHex)
            views.setTextColor(R.id.widget_next_label, theme.secondaryTextHex)
            views.setTextColor(R.id.widget_next_prayer_name, theme.primaryTextHex)
            views.setTextColor(R.id.widget_next_prayer_time, theme.accentTextHex)
            views.setTextColor(R.id.widget_dhikr_line, theme.primaryTextHex)

            val labelIds = listOf(
                R.id.widget_label_fajr,
                R.id.widget_label_dhuhr,
                R.id.widget_label_asr,
                R.id.widget_label_maghrib,
                R.id.widget_label_isha
            )
            val timeIds = listOf(
                R.id.widget_time_fajr,
                R.id.widget_time_dhuhr,
                R.id.widget_time_asr,
                R.id.widget_time_maghrib,
                R.id.widget_time_isha
            )
            val prayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
            labelIds.forEachIndexed { idx, id ->
                val isNext = prayerNames[idx] == data.nextPrayerNameAr
                views.setTextColor(id, if (isNext) theme.accentTextHex else theme.secondaryTextHex)
            }
            timeIds.forEachIndexed { idx, id ->
                val isNext = prayerNames[idx] == data.nextPrayerNameAr
                views.setTextColor(id, if (isNext) theme.accentTextHex else theme.primaryTextHex)
            }

            // Populate live prayer times & city data
            views.setTextViewText(R.id.widget_title, "سكينة • ${data.cityNameAr}")
            views.setTextViewText(R.id.widget_hijri_date, data.hijriDateAr)
            views.setTextViewText(R.id.widget_next_prayer_name, data.nextPrayerNameAr)
            views.setTextViewText(R.id.widget_next_prayer_time, data.nextPrayerTimeAr)

            views.setTextViewText(R.id.widget_time_fajr, data.fajr.substringBefore(" "))
            views.setTextViewText(R.id.widget_time_dhuhr, data.dhuhr.substringBefore(" "))
            views.setTextViewText(R.id.widget_time_asr, data.asr.substringBefore(" "))
            views.setTextViewText(R.id.widget_time_maghrib, data.maghrib.substringBefore(" "))
            views.setTextViewText(R.id.widget_time_isha, data.isha.substringBefore(" "))

            // Optional dhikr / Salawat line
            if (data.showDhikrLine) {
                val dhikr = SakinaWidgetStore.widgetDhikrLines[
                    data.dhikrIndex.coerceIn(0, SakinaWidgetStore.widgetDhikrLines.lastIndex)
                ]
                views.setViewVisibility(R.id.widget_dhikr_line, View.VISIBLE)
                views.setTextViewText(R.id.widget_dhikr_line, dhikr)
            } else {
                views.setViewVisibility(R.id.widget_dhikr_line, View.GONE)
            }

            // Tap root -> open Sakina app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                501,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            // Tap refresh button -> cycle dhikr & refresh widget
            val refreshIntent = Intent(context, SakinaHomeWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                502,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
