package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object SakinaNotificationHelper {
    const val CHANNEL_ADHAN = "sakina_adhan_channel"
    const val CHANNEL_ADHAN_FALLBACK = "sakina_adhan_fallback_v2"
    const val CHANNEL_SALAWAT = "sakina_salawat_channel"
    const val CHANNEL_SALAWAT_VOICE = "sakina_salawat_voice_v2"
    const val CHANNEL_SUNNAH = "sakina_sunnah_channel"

    const val NOTIF_ID_ADHAN = 2001
    const val NOTIF_ID_SALAWAT = 2002
    const val NOTIF_ID_SUNNAH = 2003

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Foreground Service channel (audio handled cleanly by AdhanPlaybackService)
            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دخول وقت الصلاة وتشغيل صوت الأذان المختار في الخلفية"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
            }

            // Fallback channel with bundled real human Adhan sound so Adhan is NEVER silent even if FGS is blocked
            val adhanSoundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_fallback}")
            val adhanFallbackChannel = NotificationChannel(
                CHANNEL_ADHAN_FALLBACK,
                "صوت الأذان الاحتياطي (بدون إنترنت)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "يضمن سماع الأذان الحقيقي تلقائياً حتى عند تقييد خدمات الخلفية أو انقطاع الإنترنت"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(
                    adhanSoundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }

            // Silent/default-tone Salawat channel (when voice playback is handled separately or disabled)
            val salawatChannel = NotificationChannel(
                CHANNEL_SALAWAT,
                "تنبيه الصلاة على النبي ﷺ (نصي)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تذكير دوري بالصلاة على النبي ﷺ"
                enableVibration(true)
            }

            // Dedicated real human Salawat voice channel (works reliably in Doze & background on Android 12–15+)
            val salawatVoiceUri = Uri.parse("android.resource://${context.packageName}/${R.raw.salawat_short}")
            val salawatVoiceChannel = NotificationChannel(
                CHANNEL_SALAWAT_VOICE,
                "تنبيه «صلِّ على محمد ﷺ» بالصوت الحقيقي",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تشغيل صوت «اللهم صلِّ وسلّم على نبينا محمد» الحقيقي تلقائياً حتى والتطبيق مغلق"
                enableVibration(true)
                setSound(
                    salawatVoiceUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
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
            manager.createNotificationChannel(adhanFallbackChannel)
            manager.createNotificationChannel(salawatChannel)
            manager.createNotificationChannel(salawatVoiceChannel)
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

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.canUseFullScreenIntent() ?: true
        } else {
            true
        }
    }

    /**
     * Fallback Adhan notification that plays the bundled real human Adhan sound via CHANNEL_ADHAN_FALLBACK
     * if Android restricts starting AdhanPlaybackService in background.
     */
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

        val fullScreenIntent = Intent(context, AdhanAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerNameAr)
            putExtra(AdhanPlaybackService.EXTRA_MUEZZIN_ID, muezzinNameAr)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            105,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val adhanSoundUri = Uri.parse("android.resource://${context.packageName}/${R.raw.adhan_fallback}")

        val notification = NotificationCompat.Builder(context, CHANNEL_ADHAN_FALLBACK)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("حان الآن موعد صلاة $prayerNameAr")
            .setContentText("الأذان بصوت $muezzinNameAr • حيّ على الصلاة")
            .setSound(adhanSoundUri)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(0, "إيقاف الأذان", stopPending)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ADHAN, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showSalawatNotification(
        context: Context,
        title: String,
        useChannelVoiceSound: Boolean = false
    ) {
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

        val channelId = if (useChannelVoiceSound) CHANNEL_SALAWAT_VOICE else CHANNEL_SALAWAT
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText("اللهم صلِّ وسلّم على نبينا محمد ﷺ • «من صلى عليّ واحدة صلى الله عليه بها عشراً»")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("عطّر لسانك بالصلاة على النبي ﷺ — قال رسول الله ﷺ: «من صلى عليّ صلاةً صلى الله عليه بها عشراً» (رواه مسلم — صحيح).")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (useChannelVoiceSound && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(Uri.parse("android.resource://${context.packageName}/${R.raw.salawat_short}"))
        }

        try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SALAWAT, builder.build())
        } catch (_: SecurityException) {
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
        }
    }
}
