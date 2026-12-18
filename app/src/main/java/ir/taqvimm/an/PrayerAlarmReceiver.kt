package ir.taqvimm.an

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import android.util.Log

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val prayerName = intent?.getStringExtra("prayer_name") ?: return

        val prefs = context.getSharedPreferences("adhan_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("adhan_auto_enabled", false)) return

        // زمان بعدی همین اذان برای روز آینده ثبت می‌شود.
        PrayerAlarmScheduler.scheduleNext(context, prayerName)

        val serviceIntent = Intent(context, AdhanService::class.java).apply {
            action = AdhanService.ACTION_START
            putExtra("prayer_name", prayerName)
        }

        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (e: Exception) {
            Log.e("PrayerAlarmReceiver", "Failed to start AdhanService", e)
        }
    }
}
