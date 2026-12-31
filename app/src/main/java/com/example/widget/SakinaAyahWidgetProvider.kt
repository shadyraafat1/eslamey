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

class SakinaAyahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_AYAH) {
            SakinaWidgetStore.cycleAyah(context)
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_NEXT_AYAH = "com.example.sakina.ACTION_NEXT_AYAH"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SakinaAyahWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            ids.forEach { id ->
                updateSingleWidget(context, appWidgetManager, id)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, SakinaAyahWidgetProvider::class.java)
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
            val views = RemoteViews(context.packageName, R.layout.widget_sakina_ayah)

            views.setInt(R.id.ayah_widget_root, "setBackgroundResource", theme.rootBackgroundRes)
            views.setInt(R.id.ayah_widget_card, "setBackgroundResource", theme.pillBackgroundRes)
            views.setInt(R.id.ayah_widget_next_btn, "setBackgroundResource", theme.pillBackgroundRes)

            views.setTextColor(R.id.ayah_widget_title, theme.secondaryTextHex)
            views.setTextColor(R.id.ayah_widget_next_btn, theme.primaryTextHex)
            views.setTextColor(R.id.ayah_widget_text, theme.primaryTextHex)
            views.setTextColor(R.id.ayah_widget_ref, theme.accentTextHex)

            val (ayahText, ayahRef) = SakinaWidgetStore.dailyAyahItems[
                data.ayahIndex.coerceIn(0, SakinaWidgetStore.dailyAyahItems.lastIndex)
            ]
            views.setTextViewText(R.id.ayah_widget_text, ayahText)
            views.setTextViewText(R.id.ayah_widget_ref, ayahRef)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                521,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.ayah_widget_root, openPending)

            val nextAyahIntent = Intent(context, SakinaAyahWidgetProvider::class.java).apply {
                action = ACTION_NEXT_AYAH
            }
            val nextAyahPending = PendingIntent.getBroadcast(
                context,
                522,
                nextAyahIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.ayah_widget_next_btn, nextAyahPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
