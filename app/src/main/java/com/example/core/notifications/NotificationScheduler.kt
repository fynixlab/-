package com.example.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.core.astro.HijriCalendarHelper
import com.example.core.astro.PrayerTimeCalculator
import com.example.core.i18n.AppLanguage
import com.example.data.model.CityLocation
import com.example.data.preferences.UserSettings
import com.example.data.verified.LocationCatalog
import java.util.Calendar

object NotificationScheduler {

    const val EXTRA_REMINDER_KEY = "extra_reminder_key"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private const val REQ_SEHRI = 2101
    private const val REQ_FAJR = 2102
    private const val REQ_DHUHR = 2103
    private const val REQ_ASR = 2104
    private const val REQ_MAGHRIB = 2105
    private const val REQ_ISHA = 2106
    private const val REQ_QURAN = 2201
    private const val REQ_DHIKR = 2202
    private const val REQ_JUMMAH = 2203
    private const val REQ_ISLAMIC_DATE = 2204
    private const val REQ_CUSTOM = 2205

    fun rescheduleAll(context: Context, settings: UserSettings) {
        PrayerNotificationHelper.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val baseCity = LocationCatalog.findById(settings.cityId)
        val city = if (settings.gpsLat != null && settings.gpsLon != null) {
            CityLocation(
                id = baseCity.id,
                nameEn = settings.gpsPlaceName ?: baseCity.nameEn,
                nameBn = settings.gpsPlaceName ?: baseCity.nameBn,
                nameAr = settings.gpsPlaceName ?: baseCity.nameAr,
                countryEn = settings.gpsCountryName ?: baseCity.countryEn,
                countryBn = settings.gpsCountryName ?: baseCity.countryBn,
                countryAr = settings.gpsCountryName ?: baseCity.countryAr,
                latitude = settings.gpsLat,
                longitude = settings.gpsLon,
                timeZoneOffsetHours = baseCity.timeZoneOffsetHours,
                isBangladesh = baseCity.isBangladesh
            )
        } else {
            baseCity
        }

        val todayTimes = PrayerTimeCalculator.calculateToday(
            location = city,
            method = settings.calculationMethod,
            asrMethod = settings.asrMethod,
            adjustments = settings.prayerAdjustments()
        )
        val lang = settings.language
        val cityLabel = city.shortName(lang)

        // Prayer alerts
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifySehri, REQ_SEHRI,
            minuteOfDay = todayTimes.sehriEndMinutes,
            key = "sehri",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "সেহরির শেষ সময় — $cityLabel" else "Sehri Ends Soon — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "আজকের সেহরির সময় শেষ হচ্ছে (${PrayerTimeCalculator.formatMinutes(todayTimes.sehriEndMinutes, settings.use24HourFormat)})।"
            else "Sehri time ends at ${PrayerTimeCalculator.formatMinutes(todayTimes.sehriEndMinutes, settings.use24HourFormat)}."
        )
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifyFajr, REQ_FAJR,
            minuteOfDay = todayTimes.fajrMinutes,
            key = "fajr",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "ফজর নামাজের ওয়াক্ত — $cityLabel" else "Fajr Prayer Time — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "ফজরের ওয়াক্ত শুরু হয়েছে।" else "It is time for Fajr prayer."
        )
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifyDhuhr, REQ_DHUHR,
            minuteOfDay = todayTimes.dhuhrMinutes,
            key = "dhuhr",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "যোহর নামাজের ওয়াক্ত — $cityLabel" else "Dhuhr Prayer Time — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "যোহরের ওয়াক্ত শুরু হয়েছে।" else "It is time for Dhuhr prayer."
        )
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifyAsr, REQ_ASR,
            minuteOfDay = todayTimes.asrMinutes,
            key = "asr",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "আসর নামাজের ওয়াক্ত — $cityLabel" else "Asr Prayer Time — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "আসরের ওয়াক্ত শুরু হয়েছে।" else "It is time for Asr prayer."
        )
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifyMaghrib, REQ_MAGHRIB,
            minuteOfDay = todayTimes.maghribMinutes,
            key = "maghrib",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "মাগরিব ও ইফতার — $cityLabel" else "Maghrib & Iftar — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "মাগরিব ও ইফতারের সময় হয়েছে।" else "It is time for Maghrib prayer and Iftar."
        )
        scheduleOrCancelDailyMinute(
            context, alarmManager, settings.notifyIsha, REQ_ISHA,
            minuteOfDay = todayTimes.ishaMinutes,
            key = "isha",
            channelId = PrayerNotificationHelper.CHANNEL_ID,
            title = if (lang == AppLanguage.BENGALI) "ইশা নামাজের ওয়াক্ত — $cityLabel" else "Isha Prayer Time — $cityLabel",
            message = if (lang == AppLanguage.BENGALI) "ইশার ওয়াক্ত শুরু হয়েছে।" else "It is time for Isha prayer."
        )

        // Quran Reading Reminder
        scheduleOrCancelDailyHourMin(
            context, alarmManager, settings.notifyQuranReminder, REQ_QURAN,
            hour = settings.quranReminderHour, minute = settings.quranReminderMinute,
            key = "quran",
            channelId = PrayerNotificationHelper.CHANNEL_QURAN,
            title = if (lang == AppLanguage.BENGALI) "দৈনিক কুরআন তিলাওয়াত রিমাইন্ডার" else "Daily Quran Reading Reminder",
            message = if (lang == AppLanguage.BENGALI) "আজকের লক্ষ্য: ${settings.quranDailyPageGoal} পৃষ্ঠা তিলাওয়াত।" else "Daily goal: ${settings.quranDailyPageGoal} pages of Al-Quran."
        )

        // Dhikr Reminder
        scheduleOrCancelDailyHourMin(
            context, alarmManager, settings.notifyDhikrReminder, REQ_DHIKR,
            hour = settings.dhikrReminderHour, minute = settings.dhikrReminderMinute,
            key = "dhikr",
            channelId = PrayerNotificationHelper.CHANNEL_DHIKR,
            title = if (lang == AppLanguage.BENGALI) "সকাল-সন্ধ্যা যিকির ও তাসবিহ" else "Daily Dhikr & Tasbih Reminder",
            message = if (lang == AppLanguage.BENGALI) "আল্লাহর স্মরণে কিছু সময় যিকির ও ইস্তিগফার করুন।" else "Take a peaceful moment for Dhikr and Istighfar."
        )

        // Jummah (Friday) Weekly Reminder
        if (settings.notifyJummahReminder) {
            val cal = nextWeeklyOccurrence(Calendar.FRIDAY, settings.jummahReminderHour, settings.jummahReminderMinute)
            scheduleAlarmAt(
                context, alarmManager, REQ_JUMMAH, cal.timeInMillis,
                key = "jummah",
                channelId = PrayerNotificationHelper.CHANNEL_JUMMAH,
                title = if (lang == AppLanguage.BENGALI) "পবিত্র জুমার দিন — প্রস্তুতি ও সূরা কাহফ" else "Jummah Mubarak — Surah Al-Kahf & Durood",
                message = if (lang == AppLanguage.BENGALI) "জুমার প্রস্তুতি, গোসল, সূরা আল-কাহফ পাঠ ও বেশি বেশি দরুদ পড়ুন।"
                else "Prepare early for Jummah, recite Surah Al-Kahf, and send abundant Durood."
            )
        } else {
            cancelAlarm(context, alarmManager, REQ_JUMMAH)
        }

        // Islamic Hijri Date informational reminder (astronomical estimate)
        if (settings.notifyIslamicDates) {
            val cal = nextDailyOccurrence(6, 30)
            val hijri = HijriCalendarHelper.todayHijri(cal)
            scheduleAlarmAt(
                context, alarmManager, REQ_ISLAMIC_DATE, cal.timeInMillis,
                key = "islamic_dates",
                channelId = PrayerNotificationHelper.CHANNEL_ISLAMIC_DATE,
                title = if (lang == AppLanguage.BENGALI) "আজকের হিজরি তারিখ (আনুমানিক)" else "Islamic Hijri Date (Estimated)",
                message = if (lang == AppLanguage.BENGALI) "${hijri.formatted(lang)} • চাঁদ দেখার ওপর নির্ভরশীল"
                else "${hijri.formatted(lang)} • Astronomical estimate pending local sighting"
            )
        } else {
            cancelAlarm(context, alarmManager, REQ_ISLAMIC_DATE)
        }

        // Custom User Reminder
        val customTitle = settings.customReminderTitle.ifBlank {
            if (lang == AppLanguage.BENGALI) "ব্যক্তিগত ইবাদত রিমাইন্ডার" else "Personal Worship Reminder"
        }
        scheduleOrCancelDailyHourMin(
            context, alarmManager, settings.customReminderEnabled, REQ_CUSTOM,
            hour = settings.customReminderHour, minute = settings.customReminderMinute,
            key = "custom",
            channelId = PrayerNotificationHelper.CHANNEL_CUSTOM,
            title = customTitle,
            message = if (lang == AppLanguage.BENGALI) "আপনার নির্ধারিত ইবাদত বা অধ্যয়নের সময় হয়েছে।"
            else "Time for your scheduled worship or study reminder."
        )
    }

    private fun scheduleOrCancelDailyMinute(
        context: Context,
        alarmManager: AlarmManager,
        enabled: Boolean,
        requestCode: Int,
        minuteOfDay: Int,
        key: String,
        channelId: String,
        title: String,
        message: String
    ) {
        val h = (minuteOfDay / 60).coerceIn(0, 23)
        val m = (minuteOfDay % 60).coerceIn(0, 59)
        scheduleOrCancelDailyHourMin(context, alarmManager, enabled, requestCode, h, m, key, channelId, title, message)
    }

    private fun scheduleOrCancelDailyHourMin(
        context: Context,
        alarmManager: AlarmManager,
        enabled: Boolean,
        requestCode: Int,
        hour: Int,
        minute: Int,
        key: String,
        channelId: String,
        title: String,
        message: String
    ) {
        if (!enabled) {
            cancelAlarm(context, alarmManager, requestCode)
            return
        }
        val cal = nextDailyOccurrence(hour, minute)
        scheduleAlarmAt(context, alarmManager, requestCode, cal.timeInMillis, key, channelId, title, message)
    }

    private fun nextDailyOccurrence(hour: Int, minute: Int): Calendar {
        val now = Calendar.getInstance()
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 5000L) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target
    }

    private fun nextWeeklyOccurrence(dayOfWeek: Int, hour: Int, minute: Int): Calendar {
        val now = Calendar.getInstance()
        val target = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis + 5000L) {
            target.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return target
    }

    private fun scheduleAlarmAt(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        key: String,
        channelId: String,
        title: String,
        message: String
    ) {
        val intent = Intent(context, SmartReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_KEY, key)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_CHANNEL_ID, channelId)
            putExtra(EXTRA_NOTIF_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, SmartReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
