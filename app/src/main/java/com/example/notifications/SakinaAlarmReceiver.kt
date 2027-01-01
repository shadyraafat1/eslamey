package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.audio.SakinaSoundController
import com.example.data.remote.PrayerTimesClient

class SakinaAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ADHAN_ALARM -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
                val muezzinId = intent.getStringExtra(EXTRA_MUEZZIN_ID) ?: "alafasy"
                AdhanPlaybackService.startAdhan(context.applicationContext, prayerName, muezzinId)
                // Auto-advance all Home Screen widgets immediately on every Adhan
                com.example.widget.SakinaWidgetStore.refreshNextPrayerFromSavedTimings(context.applicationContext)
                // Keep rolling next-day prayer alarms armed automatically
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_STOP_ADHAN -> {
                AdhanPlaybackService.stopAdhan(context.applicationContext)
                SakinaSoundController.stopAllAudio()
            }

            ACTION_PRE_PRAYER_ALARM -> {
                val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة القادمة"
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "اقترب موعد صلاة $prayerName (بعد 10 دقائق)",
                    body = "استعد للوضوء والسكينة؛ «من توضأ فأحسن الوضوء خرجت خطاياه من جسده» (رواه مسلم).",
                    notifId = 2010
                )
            }

            ACTION_MORNING_ADHKAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "أذكار الصباح • حصنك اليومي",
                    body = "ابدأ يومك ببركة الله وطمأنينة القلب: «أصبحنا وأصبح الملك لله، والحمد لله...»",
                    notifId = 2011
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_EVENING_ADHKAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "أذكار المساء • سكينة المساء",
                    body = "اختم نهارك بذكر الله: «أمسينا وأمسى الملك لله، اللهم بك أمسينا وبك نحيا...»",
                    notifId = 2012
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_FRIDAY_KAHF -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "جمعة مباركة • سنن يوم الجمعة",
                    body = "لا تنسَ قراءة سورة الكهف اليوم والإكثار من الصلاة على النبي ﷺ — «من قرأ سورة الكهف في يوم الجمعة أضاء له من النور ما بين الجمعتين».",
                    notifId = 2013
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_FRIDAY_DUA -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "ساعة الاستجابة يوم الجمعة",
                    body = "اغتنم آخر ساعة قبل المغرب بالدعاء واليقين؛ «إن في الجمعة لساعة لا يوافقها عبد مسلم وهو قائم يصلي يسأل الله شيئاً إلا أعطاه إياه» (متفق عليه).",
                    notifId = 2014
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_RAMADAN_SUHOOR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "وقت السحور المبارك (قبل الفجر بـ 30 دقيقة)",
                    body = "«تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً» — اغتنم وقت السحر بالاستغفار والدعاء قبل أذان الفجر.",
                    notifId = 2020
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_RAMADAN_IFTAR -> {
                SakinaNotificationHelper.showSunnahNotification(
                    context = context,
                    title = "دعاء قبل الإفطار (قبل المغرب بـ 10 دقائق)",
                    body = "للصائم دعوة لا تُرد عند فطره! ارفع يديك وردد: «اللهم إني أسألك برحمتك التي وسعت كل شيء أن تغفر لي».",
                    notifId = 2021
                )
                SakinaAlarmScheduler.rescheduleAllFromSavedState(context.applicationContext)
            }

            ACTION_SALAWAT_ALARM -> {
                val intervalMinutes = intent.getIntExtra(EXTRA_INTERVAL_MINUTES, 30)
                val voiceEnabled = intent.getBooleanExtra(EXTRA_VOICE_ENABLED, true)
                val phraseIndex = intent.getIntExtra(EXTRA_PHRASE_INDEX, 0)
                val title = "صلِّ على محمد ﷺ"

                SakinaNotificationHelper.showSalawatNotification(context, title)
                if (voiceEnabled) {
                    SakinaSoundController.playSalawatAudio(context.applicationContext, phraseIndex)
                }

                // Schedule the next recurring Salawat alert automatically
                SakinaAlarmScheduler.scheduleSalawatAlarm(
                    context = context.applicationContext,
                    intervalMinutes = intervalMinutes,
                    voiceEnabled = voiceEnabled,
                    phraseIndex = phraseIndex
                )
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
