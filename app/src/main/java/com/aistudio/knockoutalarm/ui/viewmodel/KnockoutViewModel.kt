package com.aistudio.knockoutalarm.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.knockoutalarm.alarm.AlarmRingingService
import com.aistudio.knockoutalarm.alarm.AlarmScheduler
import com.aistudio.knockoutalarm.data.AccountabilityPreferences
import com.aistudio.knockoutalarm.data.AccountabilityStateLock
import kotlinx.coroutines.sync.withLock
import com.aistudio.knockoutalarm.data.AlarmRepository
import com.aistudio.knockoutalarm.model.ActiveGraceState
import com.aistudio.knockoutalarm.model.ActiveRecheckState
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.ShieldState
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeReason
import com.aistudio.knockoutalarm.model.StakeStatus
import com.aistudio.knockoutalarm.model.SubscriptionTier
import com.aistudio.knockoutalarm.model.UserStats
import com.aistudio.knockoutalarm.subscription.LocalPledgeLedgerAdapter
import com.aistudio.knockoutalarm.subscription.StakePaymentAdapter
import com.aistudio.knockoutalarm.subscription.SubscriptionService
import com.aistudio.knockoutalarm.vision.CalibrationProfile
import com.aistudio.knockoutalarm.vision.SensitivityTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KnockoutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AlarmRepository(application)
    private val scheduler = AlarmScheduler(application)
    private val accountabilityPrefs = AccountabilityPreferences(application)
    val subscriptionService = SubscriptionService(application)
    val paymentAdapter: StakePaymentAdapter = LocalPledgeLedgerAdapter()

    val alarms: StateFlow<List<Alarm>> = repository.alarmsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        emptyList()
    )

    val sessions: StateFlow<List<AlarmSession>> = repository.sessionsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        emptyList()
    )

    val stats: StateFlow<UserStats> = repository.statsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        UserStats()
    )

    val stakeLedger: StateFlow<List<StakeLedgerEntry>> = repository.stakeLedgerFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        emptyList()
    )

    val calibrationProfile: StateFlow<CalibrationProfile> = accountabilityPrefs.calibrationFlow
    val activeGraceState: StateFlow<ActiveGraceState?> = accountabilityPrefs.graceFlow
    val activeRecheckState: StateFlow<ActiveRecheckState?> = accountabilityPrefs.recheckFlow
    val shieldState: StateFlow<ShieldState> = accountabilityPrefs.shieldFlow

    val subscriptionTier: StateFlow<SubscriptionTier> = subscriptionService.tierState

    private val _lastCompletedSession = MutableStateFlow<AlarmSession?>(null)
    val lastCompletedSession: StateFlow<AlarmSession?> = _lastCompletedSession.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            evaluatePendingExpirations()
        }
    }

    fun clearStatusToast() {
        _statusToast.value = null
    }

    fun refreshAccountabilityState() {
        accountabilityPrefs.refreshFromDisk()
        viewModelScope.launch { evaluatePendingExpirations() }
    }

    fun evaluatePendingExpirations() {
        viewModelScope.launch {
            AccountabilityStateLock.mutex.withLock {
                val now = System.currentTimeMillis()
                val grace = accountabilityPrefs.readGraceState()
                if (grace != null && now >= grace.expiresAtMs) {
                    if (grace.stakeAmountCents > 0) {
                        paymentAdapter.recordMissedStake(
                            alarmId = grace.alarmId,
                            amountCents = grace.stakeAmountCents,
                            destination = grace.stakeDestination,
                            reason = StakeReason.GRACE_EXPIRED
                        )
                        repository.recordStakeEntry(
                            StakeLedgerEntry(
                                alarmId = grace.alarmId,
                                alarmLabel = grace.alarmLabel,
                                amountCents = grace.stakeAmountCents,
                                destination = grace.stakeDestination,
                                status = StakeStatus.OWED,
                                reason = StakeReason.GRACE_EXPIRED,
                                note = "Grace countdown expired before finishing challenge."
                            )
                        )
                        _statusToast.value = "$${grace.stakeAmountCents / 100} pledge logged (grace expired)."
                    }
                    scheduler.cancelGraceExpiry()
                    accountabilityPrefs.clearGraceState()
                }

                val recheck = accountabilityPrefs.readRecheckState()
                if (recheck != null && !recheck.confirmed && now >= recheck.expiresAtMs) {
                    if (recheck.stakeAmountCents > 0) {
                        paymentAdapter.recordMissedStake(
                            alarmId = recheck.alarmId,
                            amountCents = recheck.stakeAmountCents,
                            destination = recheck.stakeDestination,
                            reason = StakeReason.RECHECK_MISSED
                        )
                        repository.recordStakeEntry(
                            StakeLedgerEntry(
                                alarmId = recheck.alarmId,
                                alarmLabel = recheck.alarmLabel,
                                amountCents = recheck.stakeAmountCents,
                                destination = recheck.stakeDestination,
                                status = StakeStatus.OWED,
                                reason = StakeReason.RECHECK_MISSED,
                                note = "10-minute awake re-check was not confirmed."
                            )
                        )
                        _statusToast.value = "$${recheck.stakeAmountCents / 100} pledge logged (re-check missed)."
                    }
                    scheduler.cancelAwakeRecheck()
                    accountabilityPrefs.clearRecheckState()
                }
            }
        }
    }

    fun saveCalibration(profile: CalibrationProfile) {
        accountabilityPrefs.saveCalibration(profile)
        _statusToast.value = "Camera punch profile saved (${profile.sensitivityTier.displayName})."
    }

    fun updateSensitivityTier(tier: SensitivityTier) {
        accountabilityPrefs.updateSensitivityTier(tier)
    }

    fun saveAlarm(alarm: Alarm, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val savedId = repository.saveAlarm(alarm)
            val updatedAlarm = alarm.copy(id = savedId)
            if (updatedAlarm.enabled) {
                scheduler.scheduleAlarm(updatedAlarm)
            } else {
                scheduler.cancelAlarm(updatedAlarm)
            }
            onComplete()
        }
    }

    fun toggleAlarm(alarm: Alarm) {
        viewModelScope.launch {
            val newEnabled = !alarm.enabled
            repository.toggleAlarm(alarm.id, newEnabled)
            val updated = alarm.copy(enabled = newEnabled)
            if (newEnabled) {
                scheduler.scheduleAlarm(updated)
            } else {
                scheduler.cancelAlarm(updated)
            }
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            scheduler.cancelAlarm(alarm)
            repository.deleteAlarm(alarm)
        }
    }

    fun duplicateAlarm(alarm: Alarm) {
        viewModelScope.launch {
            repository.duplicateAlarm(alarm)
        }
    }

    fun recordCompletedFight(
        alarm: Alarm,
        targetPunches: Int,
        completedPunches: Int,
        leftPunches: Int,
        rightPunches: Int,
        durationMs: Long,
        averageVelocity: Float,
        averageCadence: Float,
        emergencyStopped: Boolean
    ) {
        viewModelScope.launch {
            AccountabilityStateLock.mutex.withLock {
                val now = System.currentTimeMillis()
                val wasAborted = emergencyStopped || completedPunches < targetPunches
                // Practice and debug alarms must not earn wake-up streaks or log stakes.
                if (alarm.id == AlarmScheduler.TEST_ALARM_ID) {
                    _lastCompletedSession.value = AlarmSession(
                        alarmId = alarm.id, startedAt = now - durationMs, completedAt = now,
                        challengeMode = alarm.challengeMode, targetPunches = targetPunches,
                        completedPunches = completedPunches, leftPunches = leftPunches,
                        rightPunches = rightPunches, durationMs = durationMs,
                        emergencyStopped = wasAborted, averagePunchVelocity = averageVelocity,
                        averageCadence = averageCadence
                    )
                    AlarmRingingService.instance?.stopAlarmAndService()
                    return@launch
                }
                val session = repository.recordCompletedSession(
                    alarmId = alarm.id,
                    challengeMode = alarm.challengeMode,
                    targetPunches = targetPunches,
                    completedPunches = completedPunches,
                    leftPunches = leftPunches,
                    rightPunches = rightPunches,
                    durationMs = durationMs,
                    averageVelocity = averageVelocity,
                    averageCadence = averageCadence,
                    emergencyStopped = wasAborted
                )
                _lastCompletedSession.value = session
                AlarmRingingService.instance?.stopAlarmAndService()

                if (!wasAborted) {
                    // Cancel any active grace timer this bout satisfied
                    if (accountabilityPrefs.readGraceState()?.alarmId == alarm.id) {
                        scheduler.cancelGraceExpiry()
                        accountabilityPrefs.clearGraceState()
                    }

                    // Earnable Streak Freeze Shield (strictly 1 shield per 5 distinct completed days, max 2)
                    val earnedShield = accountabilityPrefs.recordSuccessfulDayForShield(now)
                    if (earnedShield) {
                        _statusToast.value = "New Streak Freeze Shield earned!"
                    }

                    // Log protected stake if armed
                    if (alarm.stakeAmountCents > 0) {
                        repository.recordStakeEntry(
                            StakeLedgerEntry(
                                alarmId = alarm.id,
                                alarmLabel = alarm.displayTitle,
                                amountCents = alarm.stakeAmountCents,
                                destination = alarm.stakeDestination,
                                status = StakeStatus.PROTECTED,
                                reason = StakeReason.COMPLETED,
                                note = "Completed on time — stake protected."
                            )
                        )
                    }

                    // Schedule 10-minute awake re-check if enabled (skip on ultra-short simulator test ID unless armed)
                    if (alarm.awakeRecheckEnabled && alarm.id != AlarmScheduler.TEST_ALARM_ID) {
                        val dueAt = now + RECHECK_DELAY_MS
                        val expiresAt = dueAt + RECHECK_WINDOW_MS
                        accountabilityPrefs.saveRecheckState(
                            ActiveRecheckState(
                                alarmId = alarm.id,
                                alarmLabel = alarm.displayTitle,
                                stakeAmountCents = alarm.stakeAmountCents,
                                stakeDestination = alarm.stakeDestination,
                                dueAtMs = dueAt,
                                expiresAtMs = expiresAt,
                                confirmed = false
                            )
                        )
                        scheduler.scheduleAwakeRecheck(
                            dueAtMillis = dueAt,
                            expiresAtMillis = expiresAt,
                            alarmId = alarm.id,
                            label = alarm.displayTitle,
                            stakeAmountCents = alarm.stakeAmountCents,
                            stakeDestinationName = alarm.stakeDestination.name
                        )
                    }
                } else {
                    // Bypassed early: start timestamp-backed grace window when stake armed or real alarm
                    val graceMinutes = alarm.graceMinutes.coerceIn(1, 10)
                    if (alarm.stakeAmountCents > 0) {
                        val expiresAt = now + (graceMinutes * 60_000L)
                        accountabilityPrefs.saveGraceState(
                            ActiveGraceState(
                                alarmId = alarm.id,
                                alarmLabel = alarm.displayTitle,
                                challengeMode = alarm.challengeMode,
                                punchTarget = alarm.punchTarget,
                                difficulty = alarm.difficulty,
                                soundId = alarm.soundId,
                                stakeAmountCents = alarm.stakeAmountCents,
                                stakeDestination = alarm.stakeDestination,
                                expiresAtMs = expiresAt
                            )
                        )
                        scheduler.scheduleGraceExpiry(
                            triggerAtMillis = expiresAt,
                            alarmId = alarm.id,
                            label = alarm.displayTitle,
                            stakeAmountCents = alarm.stakeAmountCents,
                            stakeDestinationName = alarm.stakeDestination.name
                        )
                    }
                }
            }
        }
    }

    fun useShieldForActiveGrace() {
        viewModelScope.launch {
            AccountabilityStateLock.mutex.withLock {
                val grace = accountabilityPrefs.readGraceState() ?: return@launch
                if (!accountabilityPrefs.consumeShield()) {
                    _statusToast.value = "No Streak Freeze Shields available."
                    return@launch
                }
                if (grace.stakeAmountCents > 0) {
                    repository.recordStakeEntry(
                        StakeLedgerEntry(
                            alarmId = grace.alarmId,
                            alarmLabel = grace.alarmLabel,
                            amountCents = grace.stakeAmountCents,
                            destination = grace.stakeDestination,
                            status = StakeStatus.WAIVED,
                            reason = StakeReason.SHIELD_SAVED,
                            note = "Used earned Streak Freeze Shield (no XP awarded)."
                        )
                    )
                }
                scheduler.cancelGraceExpiry()
                accountabilityPrefs.clearGraceState()
                _statusToast.value = "Shield used — stake waived cleanly."
            }
        }
    }

    fun forfeitActiveGraceNow() {
        viewModelScope.launch {
            AccountabilityStateLock.mutex.withLock {
                val grace = accountabilityPrefs.readGraceState() ?: return@launch
                if (grace.stakeAmountCents > 0) {
                    repository.recordStakeEntry(
                        StakeLedgerEntry(
                            alarmId = grace.alarmId,
                            alarmLabel = grace.alarmLabel,
                            amountCents = grace.stakeAmountCents,
                            destination = grace.stakeDestination,
                            status = StakeStatus.OWED,
                            reason = StakeReason.EMERGENCY_BYPASS,
                            note = "Forfeited before grace window ended."
                        )
                    )
                }
                scheduler.cancelGraceExpiry()
                accountabilityPrefs.clearGraceState()
                _statusToast.value = "Pledge logged in local ledger."
            }
        }
    }

    fun confirmAwakeRecheck() {
        viewModelScope.launch {
            AccountabilityStateLock.mutex.withLock {
                val recheck = accountabilityPrefs.readRecheckState() ?: return@launch
                val now = System.currentTimeMillis()
                if (recheck.confirmed || now < recheck.dueAtMs || now >= recheck.expiresAtMs) {
                    _statusToast.value = "The awake confirmation window is not open."
                    return@launch
                }
                scheduler.cancelAwakeRecheck()
                accountabilityPrefs.saveRecheckState(recheck.copy(confirmed = true))
                _statusToast.value = "Verified awake! Nice morning discipline."
            }
        }
    }

    fun clearConfirmedRecheck() {
        accountabilityPrefs.clearRecheckState()
    }

    fun markStakeSettled(entryId: Long) {
        viewModelScope.launch {
            repository.markStakeSettled(entryId)
            _statusToast.value = "Marked settled in your pledge ledger."
        }
    }

    fun deleteStakeEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteStakeEntry(entryId)
        }
    }

    fun toggleSubscriptionTier() {
        val current = subscriptionService.tierState.value
        val next = if (current == SubscriptionTier.PRO) SubscriptionTier.FREE else SubscriptionTier.PRO
        subscriptionService.setTier(next)
    }

    // --- Alarm Test & Simulation ---

    private val _testAlarmCountdownSeconds = MutableStateFlow<Int?>(null)
    val testAlarmCountdownSeconds: StateFlow<Int?> = _testAlarmCountdownSeconds.asStateFlow()

    private var testCountdownJob: kotlinx.coroutines.Job? = null

    fun triggerDelayedAlarmTest(
        delaySeconds: Int,
        punchTarget: Int,
        challengeMode: ChallengeMode = ChallengeMode.PUNCHES,
        soundId: String = "SIREN"
    ) {
        scheduler.scheduleTestAlarm(delaySeconds, punchTarget, challengeMode, soundId)
        testCountdownJob?.cancel()
        testCountdownJob = viewModelScope.launch {
            for (sec in delaySeconds downTo 1) {
                _testAlarmCountdownSeconds.value = sec
                kotlinx.coroutines.delay(1000L)
            }
            _testAlarmCountdownSeconds.value = null
        }
    }

    fun cancelDelayedAlarmTest() {
        testCountdownJob?.cancel()
        testCountdownJob = null
        _testAlarmCountdownSeconds.value = null
        scheduler.cancelTestAlarm()
    }

    companion object {
        const val RECHECK_DELAY_MS = 10 * 60 * 1000L
        const val RECHECK_WINDOW_MS = 2 * 60 * 1000L
    }
}
