package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SakinaNotificationHelper {
    const val CHANNEL_ADHAN = "sakina_adhan_channel"
    const val CHANNEL_SALAWAT = "sakina_salawat_channel"
    const val CHANNEL_SUNNAH = "sakina_sunnah_channel"

    const val NOTIF_ID_ADHAN = 2001
    const val NOTIF_ID_SALAWAT = 2002
    const val NOTIF_ID_SUNNAH = 2003

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دخول وقت الصلاة وتشغيل صوت الأذان المختار في الخلفية"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setSound(null, null) // Audio is played cleanly by AdhanPlaybackService with USAGE_ALARM
            }

            val salawatChannel = NotificationChannel(
                CHANNEL_SALAWAT,
                "تنبيه الصلاة على النبي ﷺ",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكير دوري بالصلاة على النبي ﷺ بصوت هادئ"
                enableVibration(true)
            }

            val sunnahChannel = NotificationChannel(
                CHANNEL_SUNNAH,
                "السنن والأذكار اليومية",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تذكير قبل الصلاة بـ 10 دقائق وأذكار الصباح والمساء وسنن يوم الجمعة"
                enableVibration(true)
            }

            manager.createNotificationChannel(adhanChannel)
            manager.createNotificationChannel(salawatChannel)
            manager.createNotificationChannel(sunnahChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showAdhanNotification(context: Context, prayerNameAr: String, muezzinNameAr: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, SakinaAlarmReceiver::class.java).apply {
            action = SakinaAlarmReceiver.ACTION_STOP_ADHAN
        }
        val stopPending = PendingIntent.getBroadcast(
            context,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ADHAN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerNameAr")
            .setContentText("الأذان بصوت $muezzinNameAr • حيّ على الصلاة")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "إيقاف الأذان", stopPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ADHAN, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showSalawatNotification(context: Context, title: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            103,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_SALAWAT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("اللهم صلِّ وسلّم وبارك على نبينا محمد ﷺ — من صلى عليّ واحدة صلى الله عليه بها عشراً")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("عطّر لسانك الآن: اللهم صلِّ وسلّم وبارك على نبينا محمد ﷺ (رواه مسلم)")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SALAWAT, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showSunnahNotification(
        context: Context,
        title: String,
        body: String,
        notifId: Int = NOTIF_ID_SUNNAH
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            104,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_SUNNAH)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
