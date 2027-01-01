package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.audio.SakinaSoundController

class SakinaAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            ACTION_ADHAN_ALARM -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
                val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID) ?: "alafasy"
                AdhanPlaybackService.startAdhan(appCtx, prayerName, muezzinId)
                // Auto-advance all Home Screen widgets immediately on every Adhan
                com.example.widget.SakinaWidgetStore.refreshNextPrayerFromSavedTimings(appCtx)
                // Recompute fresh daily prayer timings offline & keep next-day alarms armed automatically
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_STOP_ADHAN -> {
                AdhanPlaybackService.stopAdhan(appCtx)
                SakinaSoundController.stopAllAudio()
            }

            ACTION_PRE_PRAYER_ALARM -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة القادمة"
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "اقترب موعد صلاة $prayerName (بعد 10 دقائق)",
                    body = "استعد للوضوء والسكينة؛ «من توضأ فأحسن الوضوء خرجت خطاياه من جسده حتى تخرج من تحت أظفاره» (رواه مسلم — صحيح).",
                    notifId = 2010
                )
                // Ensure pre-prayer keeps firing tomorrow even when Adhan alerts are disabled
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_MORNING_ADHKAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "أذكار الصباح • حصنك اليومي",
                    body = "ابدأ يومك بذكر الله: «أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له...» (رواه مسلم).",
                    notifId = 2011
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_EVENING_ADHKAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "أذكار المساء • سكينة المساء",
                    body = "اختم نهارك بذكر الله: «أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له...» (رواه مسلم).",
                    notifId = 2012
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_FRIDAY_KAHF -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "جمعة مباركة • سنن يوم الجمعة",
                    body = "لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ — «من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين» (الحاكم والبيهقي — صححه الألباني).",
                    notifId = 2013
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_FRIDAY_DUA -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "ساعة الاستجابة يوم الجمعة (آخر ساعة قبل المغرب)",
                    body = "اغتنم آخر ساعة قبل المغرب بالدعاء؛ «إن في الجمعة لساعة لا يوافقها عبد مسلم وهو قائم يصلي يسأل الله شيئاً إلا أعطاه إياه» (متفق عليه).",
                    notifId = 2014
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_RAMADAN_SUHOOR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "وقت السحور المبارك (قبل الفجر بـ 30 دقيقة)",
                    body = "«تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً» (متفق عليه) — اغتنم وقت السحر بالاستغفار والدعاء قبل أذان الفجر.",
                    notifId = 2020
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_RAMADAN_IFTAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = appCtx,
                    title = "اقترب أذان المغرب • وقت الدعاء والإفطار",
                    body = "اغتنم الدقائق قبل المغرب بالدعاء، وعند الإفطار قل: «ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ» (سنن أبي داود — حسن).",
                    notifId = 2021
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(appCtx)
            }

            ACTION_SALAWAT_ALARM -> {
                val intervalMinutes = intent.getIntExtra(EXTRA_INTERVAL_MINUTES, 30)
                val voiceEnabled = intent.getBooleanExtra(EXTRA_VOICE_ENABLED, true)
                val phraseIndex = intent.getIntExtra(EXTRA_PHRASE_INDEX, 0)
                val title = "صلِّ على محمد ﷺ"

                // Schedule the next recurring Salawat alert immediately
                SakinaAlarmScheduler.scheduleSalawatAlarm(
                    context = appCtx,
                    intervalMinutes = intervalMinutes,
                    voiceEnabled = voiceEnabled,
                    phraseIndex = phraseIndex
                )

                if (!voiceEnabled) {
                    SakinaNotificationHelper.showSalawatNotification(
                        context = appCtx,
                        title = title,
                        useChannelVoiceSound = false
                    )
                } else if (phraseIndex == 0) {
                    // Phrase 0 («اللهم صل وسلم على نبينا محمد» real human voice) plays directly via
                    // NotificationChannel sound (R.raw.salawat_short) — 100% Doze-safe & never killed!
                    SakinaNotificationHelper.showSalawatNotification(
                        context = appCtx,
                        title = title,
                        useChannelVoiceSound = true
                    )
                } else {
                    // For other selected real human reciters/Salawat, show silent-channel notification
                    // and keep the receiver alive via goAsync() until playback finishes.
                    SakinaNotificationHelper.showSalawatNotification(
                        context = appCtx,
                        title = title,
                        useChannelVoiceSound = false
                    )
                    val pendingResult = goAsync()
                    val finished = java.util.concurrent.atomic.AtomicBoolean(false)
                    val safeFinish = {
                        if (finished.compareAndSet(false, true)) {
                            try {
                                pendingResult.finish()
                            } catch (_: Exception) {
                            }
                        }
                    }
                    // Safety timeout so BroadcastReceiver never exceeds Android's 10s ANR window
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(safeFinish, 8500L)
                    SakinaSoundController.playSalawatAudio(
                        context = appCtx,
                        reciterIndex = phraseIndex,
                        toggleIfPlaying = false,
                        onFinished = safeFinish
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_ADHAN_ALARM = "com.example.sakina.ACTION_ADHAN_ALARM"
        const val ACTION_STOP_ADHAN = "com.example.sakina.ACTION_STOP_ADHAN"
        const val ACTION_SALAWAT_ALARM = "com.example.sakina.ACTION_SALAWAT_ALARM"
        const val ACTION_PRE_PRAYER_ALARM = "com.example.sakina.ACTION_PRE_PRAYER_ALARM"
        const val ACTION_MORNING_ADHKAR = "com.example.sakina.ACTION_MORNING_ADHKAR"
        const val ACTION_EVENING_ADHKAR = "com.example.sakina.ACTION_EVENING_ADHKAR"
        const val ACTION_FRIDAY_KAHF = "com.example.sakina.ACTION_FRIDAY_KAHF"
        const val ACTION_FRIDAY_DUA = "com.example.sakina.ACTION_FRIDAY_DUA"
        const val ACTION_RAMADAN_SUHOOR = "com.example.sakina.ACTION_RAMADAN_SUHOOR"
        const val ACTION_RAMADAN_IFTAR = "com.example.sakina.ACTION_RAMADAN_IFTAR"

        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_MUEZZIN_ID = "extra_muezzin_id"
        const val EXTRA_INTERVAL_MINUTES = "extra_interval_minutes"
        const val EXTRA_VOICE_ENABLED = "extra_voice_enabled"
        const val EXTRA_PHRASE_INDEX = "extra_phrase_index"
    }
}
