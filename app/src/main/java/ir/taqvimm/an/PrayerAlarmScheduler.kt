package ir.taqvimm.an

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

object PrayerAlarmScheduler {
    private val prayerKeys = listOf(
        "fajr" to "adhan_fajr",
        "dhuhr" to "adhan_dhuhr",
        "isha" to "adhan_isha"
    )

    fun scheduleAll(context: Context) {
        val prefs = context.getSharedPreferences(
            "adhan_settings", Context.MODE_PRIVATE
        )
        if (!prefs.getBoolean("adhan_auto_enabled", false)) {
            cancelAll(context)
            return
        }

        prayerKeys.forEach { (name, key) ->
            prefs.getString(key, null)?.takeIf { it.isNotBlank() }?.let {
                scheduleNext(context, name, it)
            }
        }
    }

    fun scheduleNext(context: Context, prayerName: String) {
        val prefs = context.getSharedPreferences(
            "adhan_settings", Context.MODE_PRIVATE
        )
        if (!prefs.getBoolean("adhan_auto_enabled", false)) return

        val key = prayerKeys.firstOrNull { it.first == prayerName }?.second
            ?: return
        val time = prefs.getString(key, null) ?: return
        scheduleNext(context, prayerName, time)
    }

    private fun scheduleNext(
        context: Context,
        prayerName: String,
        time: String
    ) {
        val parts = time.trim().substringBefore(" ").split(":")
        if (parts.size < 2) return
        val hour = parts[0].toIntOrNull() ?: return
        val minute = parts[1].toIntOrNull() ?: return
        if (hour !in 0..23 || minute !in 0..59) return

        val prefs = context.getSharedPreferences(
            "adhan_settings", Context.MODE_PRIVATE
        )
        val zoneId = prefs.getString(
            "adhan_timezone", TimeZone.getDefault().id
        ) ?: TimeZone.getDefault().id

        val calendar = Calendar.getInstance(
            TimeZone.getTimeZone(zoneId)
        ).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val requestCode = when (prayerName) {
            "fajr" -> 1101
            "dhuhr" -> 1102
            "isha" -> 1103
            else -> return
        }

        val intent = Intent(
            context, PrayerAlarmReceiver::class.java
        ).apply { putExtra("prayer_name", prayerName) }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                !alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        listOf(1101, 1102, 1103).forEach { code ->
            val intent = Intent(
                context, PrayerAlarmReceiver::class.java
            )
            val pending = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }
}
