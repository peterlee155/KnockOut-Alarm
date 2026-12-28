package com.aistudio.knockoutalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.MainActivity

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "KnockOut Alarm"
        val challengeMode = intent.getStringExtra(AlarmScheduler.EXTRA_CHALLENGE_MODE) ?: "PUNCHES"
        val punchTarget = intent.getIntExtra(AlarmScheduler.EXTRA_PUNCH_TARGET, 30)
        val difficulty = intent.getStringExtra(AlarmScheduler.EXTRA_DIFFICULTY) ?: "NORMAL"
        val soundId = intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_ID) ?: "SIREN"
        val stakeCents = intent.getIntExtra(AlarmScheduler.EXTRA_STAKE_CENTS, 0)
        val stakeDest = intent.getStringExtra(AlarmScheduler.EXTRA_STAKE_DEST) ?: "CHARITY"
        val graceMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_GRACE_MINUTES, 3)
        val recheckEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, true)
        val comboEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_COMBO_ENABLED, true)

        // Acquire temporary wake lock to ensure CPU remains awake for the user to wake up
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
            "KnockOutAlarm:AlarmWakeLock"
        )
        wakeLock.acquire(10 * 60 * 1000L) // 10 minutes max safety limit

        // Start foreground ringing service
        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_CHALLENGE_MODE, challengeMode)
            putExtra(AlarmScheduler.EXTRA_PUNCH_TARGET, punchTarget)
            putExtra(AlarmScheduler.EXTRA_DIFFICULTY, difficulty)
            putExtra(AlarmScheduler.EXTRA_SOUND_ID, soundId)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Launch full-screen fight arena activity
        val activityIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("route", "arena")
            putExtra("alarm_id", alarmId)
            putExtra("alarm_label", label)
            putExtra("challenge_mode", challengeMode)
            putExtra("punch_target", punchTarget)
            putExtra("difficulty", difficulty)
            putExtra("sound_id", soundId)
            putExtra("stake_amount_cents", stakeCents)
            putExtra("stake_destination", stakeDest)
            putExtra("grace_minutes", graceMinutes)
            putExtra("awake_recheck_enabled", recheckEnabled)
            putExtra("combo_callouts_enabled", comboEnabled)
        }
        context.startActivity(activityIntent)
    }
}
