package com.aistudio.knockoutalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.aistudio.knockoutalarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_TRIGGER_ALARM) return
        val appContext = context.applicationContext
        val snapshot = AlarmIntentContract.read(intent)
        if (snapshot.id <= 0L) return

        // A PARTIAL wake lock keeps the CPU alive; screen wake-up belongs to the activity.
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "KnockOutAlarm:AlarmWakeLock")
            .acquire(60_000L)

        AlarmRingingService.stageAlarm(snapshot)
        val serviceIntent = AlarmIntentContract.write(
            Intent(appContext, AlarmRingingService::class.java), snapshot
        )
        try {
            ContextCompat.startForegroundService(appContext, serviceIntent)
        } catch (e: Exception) {
            Log.e("AlarmReceiver", "Unable to start alarm service", e)
            // Do not silently discard a valid alarm if notification/service startup fails.
            // Keep rescheduling the alarm even if foreground playback cannot start.
        }
        // The service also posts a full-screen notification; Android may restrict this
        // direct activity start while the app is in the background.
        runCatching { appContext.startActivity(AlarmIntentContract.arenaIntent(appContext, snapshot)) }

        if (snapshot.id == AlarmScheduler.TEST_ALARM_ID) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = AlarmRepository(appContext)
                val scheduler = AlarmScheduler(appContext)
                val saved = repository.getAlarmById(snapshot.id)
                if (saved?.enabled == true) {
                    if (saved.repeatDays.isEmpty()) {
                        repository.toggleAlarm(saved.id, false)
                    } else {
                        scheduler.scheduleAlarm(saved)
                    }
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Unable to reschedule alarm", e)
            } finally {
                result.finish()
            }
        }
    }
}
