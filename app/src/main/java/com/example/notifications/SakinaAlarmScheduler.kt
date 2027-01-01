package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.example.MainActivity
import com.example.data.audio.SakinaSoundController
import com.example.data.remote.AlAdhanTimings
import com.example.data.remote.PrayerTimesClient
import java.util.Calendar

object SakinaAlarmScheduler {

    private const val REQ_CODE_FAJR = 4001
    private const val REQ_CODE_DHUHR = 4002
    private const val REQ_CODE_ASR = 4003
    private const val REQ_CODE_MAGHRIB = 4004
    private const val REQ_CODE_ISHA = 4005

    private const val REQ_CODE_PRE_FAJR = 4011
    private const val REQ_CODE_PRE_DHUHR = 4012
    private const val REQ_CODE_PRE_ASR = 4013
    private const val REQ_CODE_PRE_MAGHRIB = 4014
    private const val REQ_CODE_PRE_ISHA = 4015

    private const val REQ_CODE_SALAWAT = 4100
    private const val REQ_CODE_MORNING_ADHKAR = 4201
    private const val REQ_CODE_EVENING_ADHKAR = 4202
    private const val REQ_CODE_FRIDAY_KAHF = 4203
    private const val REQ_CODE_FRIDAY_DUA = 4204
    private const val REQ_CODE_RAMADAN_SUHOOR = 4205
    private const val REQ_CODE_RAMADAN_IFTAR = 4206

    fun schedulePrayerAlarms(
        context: Context,
        timings: AlAdhanTimings,
        muezzinId: String
    ) {
        SakinaNotificationHelper.ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val prayers = listOf(
            Triple(REQ_CODE_FAJR, "الفجر", timings.fajr),
            Triple(REQ_CODE_DHUHR, "الظهر", timings.dhuhr),
            Triple(REQ_CODE_ASR, "العصر", timings.asr),
            Triple(REQ_CODE_MAGHRIB, "المغرب", timings.maghrib),
            Triple(REQ_CODE_ISHA, "العشاء", timings.isha)
        )

        val now = System.currentTimeMillis()
        prayers.forEach { (reqCode, nameAr, rawTime) ->
            val triggerAt = parseNextTriggerMillis(rawTime, now) ?: return@forEach
            val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
                action = SakinaAlarmReceiver.ACTION_ADHAN_ALARM
                putExtra(SakinaAlarmReceiver.EXTRA_PRAYER_NAME, nameAr)
                putExtra(SakinaAlarmReceiver.EXTRA_MUEZZIN_ID, muezzinId)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleAlarmClock(context, alarmManager, triggerAt, pending)
        }
    }

    fun cancelPrayerAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(REQ_CODE_FAJR, REQ_CODE_DHUHR, REQ_CODE_ASR, REQ_CODE_MAGHRIB, REQ_CODE_ISHA).forEach { code ->
            cancelPending(context, alarmManager, code, SakinaAlarmReceiver.ACTION_ADHAN_ALARM)
        }
    }

    fun schedulePrePrayerAlarms(context: Context, timings: AlAdhanTimings) {
        SakinaNotificationHelper.ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prayers = listOf(
            Triple(REQ_CODE_PRE_FAJR, "الفجر", timings.fajr),
            Triple(REQ_CODE_PRE_DHUHR, "الظهر", timings.dhuhr),
            Triple(REQ_CODE_PRE_ASR, "العصر", timings.asr),
            Triple(REQ_CODE_PRE_MAGHRIB, "المغرب", timings.maghrib),
            Triple(REQ_CODE_PRE_ISHA, "العشاء", timings.isha)
        )
        val now = System.currentTimeMillis()
        prayers.forEach { (reqCode, nameAr, rawTime) ->
            val prayerMillis = parseNextTriggerMillis(rawTime, now) ?: return@forEach
            val preMillis = prayerMillis - 10 * 60_000L
            val triggerAt = if (preMillis > now) preMillis else preMillis + 24 * 60 * 60_000L
            val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
                action = SakinaAlarmReceiver.ACTION_PRE_PRAYER_ALARM
                putExtra(SakinaAlarmReceiver.EXTRA_PRAYER_NAME, nameAr)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleSafe(alarmManager, triggerAt, pending)
        }
    }

    fun cancelPrePrayerAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(
            REQ_CODE_PRE_FAJR,
            REQ_CODE_PRE_DHUHR,
            REQ_CODE_PRE_ASR,
            REQ_CODE_PRE_MAGHRIB,
            REQ_CODE_PRE_ISHA
        ).forEach { code ->
            cancelPending(context, alarmManager, code, SakinaAlarmReceiver.ACTION_PRE_PRAYER_ALARM)
        }
    }

    fun scheduleSmartSunnahAlarms(
        context: Context,
        config: SmartRemindersConfig,
        timings: AlAdhanTimings?
    ) {
        SakinaNotificationHelper.ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (config.prePrayerEnabled && timings != null) {
            schedulePrePrayerAlarms(context, timings)
        } else {
            cancelPrePrayerAlarms(context)
        }

        if (config.morningAdhkarEnabled) {
            scheduleDailyTime(context, alarmManager, REQ_CODE_MORNING_ADHKAR, SakinaAlarmReceiver.ACTION_MORNING_ADHKAR, 6, 30)
        } else {
            cancelPending(context, alarmManager, REQ_CODE_MORNING_ADHKAR, SakinaAlarmReceiver.ACTION_MORNING_ADHKAR)
        }

        if (config.eveningAdhkarEnabled) {
            scheduleDailyTime(context, alarmManager, REQ_CODE_EVENING_ADHKAR, SakinaAlarmReceiver.ACTION_EVENING_ADHKAR, 17, 0)
        } else {
            cancelPending(context, alarmManager, REQ_CODE_EVENING_ADHKAR, SakinaAlarmReceiver.ACTION_EVENING_ADHKAR)
        }

        if (config.fridaySunnahEnabled) {
            scheduleWeeklyTime(context, alarmManager, REQ_CODE_FRIDAY_KAHF, SakinaAlarmReceiver.ACTION_FRIDAY_KAHF, Calendar.FRIDAY, 10, 0)
            scheduleWeeklyTime(context, alarmManager, REQ_CODE_FRIDAY_DUA, SakinaAlarmReceiver.ACTION_FRIDAY_DUA, Calendar.FRIDAY, 16, 30)
        } else {
            cancelPending(context, alarmManager, REQ_CODE_FRIDAY_KAHF, SakinaAlarmReceiver.ACTION_FRIDAY_KAHF)
            cancelPending(context, alarmManager, REQ_CODE_FRIDAY_DUA, SakinaAlarmReceiver.ACTION_FRIDAY_DUA)
        }

        val now = System.currentTimeMillis()
        if (config.ramadanSuhoorEnabled && timings != null) {
            val fajrMillis = parseNextTriggerMillis(timings.fajr, now)
            if (fajrMillis != null) {
                val suhoorAt = fajrMillis - 30 * 60_000L
                val triggerAt = if (suhoorAt > now) suhoorAt else suhoorAt + 24 * 60 * 60_000L
                val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
                    action = SakinaAlarmReceiver.ACTION_RAMADAN_SUHOOR
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    REQ_CODE_RAMADAN_SUHOOR,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleSafe(alarmManager, triggerAt, pending)
            }
        } else {
            cancelPending(context, alarmManager, REQ_CODE_RAMADAN_SUHOOR, SakinaAlarmReceiver.ACTION_RAMADAN_SUHOOR)
        }

        if (config.ramadanIftarEnabled && timings != null) {
            val maghribMillis = parseNextTriggerMillis(timings.maghrib, now)
            if (maghribMillis != null) {
                val iftarAt = maghribMillis - 10 * 60_000L
                val triggerAt = if (iftarAt > now) iftarAt else iftarAt + 24 * 60 * 60_000L
                val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
                    action = SakinaAlarmReceiver.ACTION_RAMADAN_IFTAR
                }
                val pending = PendingIntent.getBroadcast(
                    context,
                    REQ_CODE_RAMADAN_IFTAR,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleSafe(alarmManager, triggerAt, pending)
            }
        } else {
            cancelPending(context, alarmManager, REQ_CODE_RAMADAN_IFTAR, SakinaAlarmReceiver.ACTION_RAMADAN_IFTAR)
        }
    }

    fun rescheduleAllFromSavedState(context: Context) {
        val state = SmartRemindersStore.loadBootSnapshot(context)
        if (state.adhanEnabled) {
            schedulePrayerAlarms(context, state.timings, state.muezzinId)
        } else {
            cancelPrayerAlarms(context)
        }
        if (state.salawatEnabled) {
            scheduleSalawatAlarm(
                context = context,
                intervalMinutes = state.salawatIntervalMinutes,
                voiceEnabled = state.salawatVoiceEnabled,
                phraseIndex = state.salawatPhraseIndex
            )
        } else {
            cancelSalawatAlarm(context)
        }
        scheduleSmartSunnahAlarms(context, state.smartConfig, state.timings)
    }

    fun scheduleSalawatAlarm(
        context: Context,
        intervalMinutes: Int,
        voiceEnabled: Boolean,
        phraseIndex: Int
    ) {
        SakinaNotificationHelper.ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val safeMinutes = intervalMinutes.coerceIn(5, 240)
        val triggerAt = System.currentTimeMillis() + safeMinutes * 60_000L

        val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
            action = SakinaAlarmReceiver.ACTION_SALAWAT_ALARM
            putExtra(SakinaAlarmReceiver.EXTRA_INTERVAL_MINUTES, safeMinutes)
            putExtra(SakinaAlarmReceiver.EXTRA_VOICE_ENABLED, voiceEnabled)
            putExtra(SakinaAlarmReceiver.EXTRA_PHRASE_INDEX, phraseIndex)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_CODE_SALAWAT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafe(alarmManager, triggerAt, pending)
    }

    fun cancelSalawatAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelPending(context, alarmManager, REQ_CODE_SALAWAT, SakinaAlarmReceiver.ACTION_SALAWAT_ALARM)
    }

    fun triggerTestAdhanNow(context: Context, muezzinId: String) {
        AdhanPlaybackService.startAdhan(context.applicationContext, "تجربة الأذان", muezzinId)
    }

    fun scheduleTestBackgroundAdhanIn10Seconds(context: Context, muezzinId: String) {
        SakinaNotificationHelper.ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + 10_000L
        val intent = Intent(context, SakinaAlarmReceiver::class.java).apply {
            action = SakinaAlarmReceiver.ACTION_ADHAN_ALARM
            putExtra(SakinaAlarmReceiver.EXTRA_PRAYER_NAME, "تجربة الخلفية")
            putExtra(SakinaAlarmReceiver.EXTRA_MUEZZIN_ID, muezzinId)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            4999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmClock(context, alarmManager, triggerAt, pending)
    }

    fun triggerTestSalawatNow(context: Context, voiceEnabled: Boolean, phraseIndex: Int) {
        SakinaNotificationHelper.showSalawatNotification(context, "صلِّ على محمد ﷺ")
        if (voiceEnabled) {
            SakinaSoundController.playSalawatAudio(context.applicationContext, phraseIndex)
        }
    }

    fun triggerTestSunnahNow(context: Context) {
        SakinaNotificationHelper.showSunnahNotification(
            context = context,
            title = "تذكير لطيف بالسنن والأذكار",
            body = "تنبيهات قبل الصلاة بـ 10 دقائق، أذكار الصباح والمساء، وسنن يوم الجمعة مفعّلة وستُعاد جدولتها تلقائياً بعد إعادة تشغيل الجهاز.",
            notifId = 2015
        )
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                openAppDetailsSettings(context)
            }
        }
    }

    fun requestIgnoreBatteryOptimizations(context: Context) {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallback)
            } catch (_: Exception) {
                openAppDetailsSettings(context)
            }
        }
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
            } catch (_: Exception) {
                openAppDetailsSettings(context)
            }
        } else {
            openAppDetailsSettings(context)
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun scheduleAlarmClock(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPending = PendingIntent.getActivity(
            context,
            4990,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
            alarmManager.setAlarmClock(clockInfo, pendingIntent)
        } catch (_: SecurityException) {
            scheduleSafe(alarmManager, triggerAtMillis, pendingIntent)
        }
    }

    private fun scheduleDailyTime(
        context: Context,
        alarmManager: AlarmManager,
        reqCode: Int,
        action: String,
        hour: Int,
        minute: Int
    ) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
        }
        val intent = Intent(context, SakinaAlarmReceiver::class.java).apply { this.action = action }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafe(alarmManager, cal.timeInMillis, pending)
    }

    private fun scheduleWeeklyTime(
        context: Context,
        alarmManager: AlarmManager,
        reqCode: Int,
        action: String,
        dayOfWeek: Int,
        hour: Int,
        minute: Int
    ) {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.WEEK_OF_YEAR, 1)
        }
        val intent = Intent(context, SakinaAlarmReceiver::class.java).apply { this.action = action }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafe(alarmManager, cal.timeInMillis, pending)
    }

    private fun cancelPending(
        context: Context,
        alarmManager: AlarmManager,
        reqCode: Int,
        action: String
    ) {
        val intent = Intent(context, SakinaAlarmReceiver::class.java).apply { this.action = action }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            alarmManager.cancel(pending)
        }
    }

    private fun scheduleSafe(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun parseNextTriggerMillis(rawTime: String, nowMillis: Long): Long? {
        val clean = rawTime.substringBefore(" ").trim()
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
