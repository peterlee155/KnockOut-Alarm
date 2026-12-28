package com.aistudio.knockoutalarm.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aistudio.knockoutalarm.data.AccountabilityPreferences
import com.aistudio.knockoutalarm.data.AccountabilityStateLock
import kotlinx.coroutines.sync.withLock
import com.aistudio.knockoutalarm.data.AlarmRepository
import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeReason
import com.aistudio.knockoutalarm.model.StakeStatus
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles background grace-window expiry and 10-minute awake re-check reminders/expiries.
 */
class AccountabilityReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        ensureChannels(context)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action ?: return pendingResult.finish()

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_LABEL) ?: "Morning Bout"
        val stakeCents = intent.getIntExtra(AlarmScheduler.EXTRA_STAKE_CENTS, 0)
        val dest = StakeDestination.fromName(intent.getStringExtra(AlarmScheduler.EXTRA_STAKE_DEST))

        CoroutineScope(Dispatchers.IO).launch {
            try {
                AccountabilityStateLock.mutex.withLock {
                    val prefs = AccountabilityPreferences(appContext)
                    val repository = AlarmRepository(appContext)

                    val now = System.currentTimeMillis()
                    when (action) {
                        AlarmScheduler.ACTION_GRACE_EXPIRED -> {
                            val activeGrace = prefs.readGraceState()
                            if (activeGrace != null && activeGrace.alarmId == alarmId && now >= activeGrace.expiresAtMs) {
                                if (stakeCents > 0) {
                                    repository.recordStakeEntry(
                                        StakeLedgerEntry(
                                            alarmId = alarmId,
                                            alarmLabel = label,
                                            amountCents = stakeCents,
                                            destination = dest,
                                            status = StakeStatus.OWED,
                                            reason = StakeReason.GRACE_EXPIRED,
                                            note = "Grace window expired before finishing reps."
                                        )
                                    )
                                    postNotification(
                                        context = appContext,
                                        id = NOTIF_ID_GRACE,
                                        title = "Grace Expired — \$${stakeCents / 100} Pledge Logged",
                                        body = "$label went unfinished. Recorded in local ledger (${dest.displayName}). No card charged."
                                    )
                                } else {
                                    postNotification(
                                        context = appContext,
                                        id = NOTIF_ID_GRACE,
                                        title = "Grace Window Expired",
                                        body = "$label was not finished in time."
                                    )
                                }
                                prefs.clearGraceState()
                            }
                        }

                        AlarmScheduler.ACTION_AWAKE_RECHECK_DUE -> {
                            val recheck = prefs.readRecheckState()
                            if (recheck != null && recheck.alarmId == alarmId && !recheck.confirmed && now >= recheck.dueAtMs && now < recheck.expiresAtMs) {
                                val stakeNote = if (stakeCents > 0) " or your \$${stakeCents / 100} pledge logs." else "."
                                postNotification(
                                    context = appContext,
                                    id = NOTIF_ID_RECHECK,
                                    title = "Still Awake? Confirm Now",
                                    body = "Tap within 2 minutes to verify $label$stakeNote",
                                    highPriority = true
                                )
                            }
                        }

                        AlarmScheduler.ACTION_AWAKE_RECHECK_EXPIRED -> {
                            val recheck = prefs.readRecheckState()
                            if (recheck != null && recheck.alarmId == alarmId && !recheck.confirmed && now >= recheck.expiresAtMs) {
                                if (stakeCents > 0) {
                                    repository.recordStakeEntry(
                                        StakeLedgerEntry(
                                            alarmId = alarmId,
                                            alarmLabel = label,
                                            amountCents = stakeCents,
                                            destination = dest,
                                            status = StakeStatus.OWED,
                                            reason = StakeReason.RECHECK_MISSED,
                                            note = "10-minute awake re-check was not confirmed."
                                        )
                                    )
                                    postNotification(
                                        context = appContext,
                                        id = NOTIF_ID_RECHECK,
                                        title = "Re-Check Missed — \$${stakeCents / 100} Pledge Logged",
                                        body = "$label awake check expired. Recorded locally (${dest.displayName}). No card charged."
                                    )
                                } else {
                                    postNotification(
                                        context = appContext,
                                        id = NOTIF_ID_RECHECK,
                                        title = "10-Min Awake Re-Check Missed",
                                        body = "Open KnockOut Alarm to stay on track for tomorrow."
                                    )
                                }
                                prefs.clearRecheckState()
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Accountability & Re-Check",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Grace window alerts and 10-minute awake verification prompts."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun postNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        highPriority: Boolean = false
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // A denied notification permission must not prevent local ledger/state cleanup.
        try { manager.notify(id, notification) } catch (_: SecurityException) { }
    }

    companion object {
        private const val CHANNEL_ID = "knockout_accountability"
        private const val NOTIF_ID_GRACE = 4001
        private const val NOTIF_ID_RECHECK = 4002
    }
}
