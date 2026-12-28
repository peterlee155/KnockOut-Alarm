package com.aistudio.knockoutalarm.alarm

import android.content.Context
import android.content.Intent
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSound
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeDestination
import com.example.MainActivity

/** Single contract for scheduled, instant, and notification-opened alarms. */
object AlarmIntentContract {
    const val ROUTE = "route"
    const val ARENA = "arena"
    private const val HOUR = "alarm_hour"
    private const val MINUTE = "alarm_minute"
    private const val REPEAT_DAYS = "alarm_repeat_days"
    private const val VIBRATE = "alarm_vibrate"
    private const val ANNOUNCER = "alarm_announcer"

    fun write(intent: Intent, alarm: Alarm): Intent = intent.apply {
        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        putExtra(AlarmScheduler.EXTRA_LABEL, alarm.displayTitle)
        putExtra(AlarmScheduler.EXTRA_CHALLENGE_MODE, alarm.challengeMode.name)
        putExtra(AlarmScheduler.EXTRA_PUNCH_TARGET, alarm.punchTarget)
        putExtra(AlarmScheduler.EXTRA_DIFFICULTY, alarm.difficulty.name)
        putExtra(AlarmScheduler.EXTRA_SOUND_ID, alarm.soundId)
        putExtra(AlarmScheduler.EXTRA_STAKE_CENTS, alarm.stakeAmountCents)
        putExtra(AlarmScheduler.EXTRA_STAKE_DEST, alarm.stakeDestination.name)
        putExtra(AlarmScheduler.EXTRA_GRACE_MINUTES, alarm.graceMinutes)
        putExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, alarm.awakeRecheckEnabled)
        putExtra(AlarmScheduler.EXTRA_COMBO_ENABLED, alarm.comboCalloutsEnabled)
        putExtra(HOUR, alarm.hour)
        putExtra(MINUTE, alarm.minute)
        putExtra(REPEAT_DAYS, alarm.repeatDays.toIntArray())
        putExtra(VIBRATE, alarm.vibrate)
        putExtra(ANNOUNCER, alarm.announcerEnabled)
    }

    /** Legacy extras remain readable for notifications created before this update. */
    fun read(intent: Intent): Alarm {
        val defaults = Alarm()
        val id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, intent.getLongExtra("alarm_id", 0L))
        val mode = runCatching {
            ChallengeMode.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_CHALLENGE_MODE)
                ?: intent.getStringExtra("challenge_mode") ?: defaults.challengeMode.name)
        }.getOrDefault(defaults.challengeMode)
        val difficulty = runCatching {
            Difficulty.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_DIFFICULTY)
                ?: intent.getStringExtra("difficulty") ?: defaults.difficulty.name)
        }.getOrDefault(defaults.difficulty)
        val isTest = id == AlarmScheduler.TEST_ALARM_ID
        return Alarm(
            id = id,
            label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: intent.getStringExtra("alarm_label") ?: "",
            hour = intent.getIntExtra(HOUR, defaults.hour).coerceIn(0, 23),
            minute = intent.getIntExtra(MINUTE, defaults.minute).coerceIn(0, 59),
            repeatDays = intent.getIntArrayExtra(REPEAT_DAYS)?.filter { it in 1..7 }?.toSet() ?: defaults.repeatDays,
            challengeMode = mode,
            punchTarget = intent.getIntExtra(AlarmScheduler.EXTRA_PUNCH_TARGET, intent.getIntExtra("punch_target", defaults.punchTarget)).coerceIn(1, 100),
            difficulty = difficulty,
            soundId = AlarmSound.fromId(intent.getStringExtra(AlarmScheduler.EXTRA_SOUND_ID) ?: intent.getStringExtra("sound_id")).id,
            vibrate = intent.getBooleanExtra(VIBRATE, defaults.vibrate),
            announcerEnabled = intent.getBooleanExtra(ANNOUNCER, defaults.announcerEnabled),
            stakeAmountCents = if (isTest) 0 else intent.getIntExtra(AlarmScheduler.EXTRA_STAKE_CENTS, intent.getIntExtra("stake_amount_cents", 0)).coerceAtLeast(0),
            stakeDestination = StakeDestination.fromName(intent.getStringExtra(AlarmScheduler.EXTRA_STAKE_DEST) ?: intent.getStringExtra("stake_destination")),
            graceMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_GRACE_MINUTES, intent.getIntExtra("grace_minutes", defaults.graceMinutes)).coerceIn(1, 10),
            awakeRecheckEnabled = !isTest && intent.getBooleanExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, intent.getBooleanExtra("awake_recheck_enabled", true)),
            comboCalloutsEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_COMBO_ENABLED, intent.getBooleanExtra("combo_callouts_enabled", true))
        )
    }

    fun arenaIntent(context: Context, alarm: Alarm): Intent =
        write(Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ROUTE, ARENA)
        }, alarm)
}
