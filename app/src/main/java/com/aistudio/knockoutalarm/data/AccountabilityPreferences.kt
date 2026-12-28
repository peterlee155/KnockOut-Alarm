package com.aistudio.knockoutalarm.data

import android.content.Context
import com.aistudio.knockoutalarm.model.ActiveGraceState
import com.aistudio.knockoutalarm.model.ActiveRecheckState
import com.aistudio.knockoutalarm.model.AlarmSound
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.ShieldState
import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.vision.CalibrationProfile
import com.aistudio.knockoutalarm.vision.SensitivityTier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight persistent store for camera calibration, streak freeze shields,
 * and timestamp-backed active grace / 10-minute awake re-check timers.
 */
class AccountabilityPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _calibrationFlow = MutableStateFlow(readCalibration())
    val calibrationFlow: StateFlow<CalibrationProfile> = _calibrationFlow.asStateFlow()

    private val _graceFlow = MutableStateFlow(readGraceState())
    val graceFlow: StateFlow<ActiveGraceState?> = _graceFlow.asStateFlow()

    private val _recheckFlow = MutableStateFlow(readRecheckState())
    val recheckFlow: StateFlow<ActiveRecheckState?> = _recheckFlow.asStateFlow()

    private val _shieldFlow = MutableStateFlow(readShieldState())
    val shieldFlow: StateFlow<ShieldState> = _shieldFlow.asStateFlow()

    fun refreshFromDisk() {
        _calibrationFlow.value = readCalibration()
        _graceFlow.value = readGraceState()
        _recheckFlow.value = readRecheckState()
        _shieldFlow.value = readShieldState()
    }

    // --- Calibration ---

    fun saveCalibration(profile: CalibrationProfile) {
        prefs.edit()
            .putString(KEY_CALIB_TIER, profile.sensitivityTier.name)
            .putFloat(KEY_CALIB_EXT_SCALE, profile.extensionScale)
            .putFloat(KEY_CALIB_VEL_MIN, profile.snapVelocityMin)
            .putFloat(KEY_CALIB_SHOULDER, profile.measuredShoulderWidth)
            .putInt(KEY_CALIB_SAMPLES, profile.sampleCount)
            .putLong(KEY_CALIB_TIME, profile.calibratedAtMs)
            .apply()
        _calibrationFlow.value = profile
    }

    fun updateSensitivityTier(tier: SensitivityTier) {
        val current = _calibrationFlow.value
        saveCalibration(current.copy(sensitivityTier = tier))
    }

    private fun readCalibration(): CalibrationProfile {
        val tierName = prefs.getString(KEY_CALIB_TIER, SensitivityTier.RESPONSIVE.name)
        val tier = SensitivityTier.entries.firstOrNull { it.name == tierName } ?: SensitivityTier.RESPONSIVE
        return CalibrationProfile(
            sensitivityTier = tier,
            extensionScale = prefs.getFloat(KEY_CALIB_EXT_SCALE, 0.85f),
            snapVelocityMin = prefs.getFloat(KEY_CALIB_VEL_MIN, 0.58f),
            measuredShoulderWidth = prefs.getFloat(KEY_CALIB_SHOULDER, 0.32f),
            sampleCount = prefs.getInt(KEY_CALIB_SAMPLES, 0),
            calibratedAtMs = prefs.getLong(KEY_CALIB_TIME, 0L)
        )
    }

    // --- Active Grace Countdown ---

    fun saveGraceState(state: ActiveGraceState) {
        prefs.edit()
            .putLong(KEY_GRACE_ALARM_ID, state.alarmId)
            .putString(KEY_GRACE_LABEL, state.alarmLabel)
            .putString(KEY_GRACE_MODE, state.challengeMode.name)
            .putInt(KEY_GRACE_TARGET, state.punchTarget)
            .putString(KEY_GRACE_DIFF, state.difficulty.name)
            .putString(KEY_GRACE_SOUND, state.soundId)
            .putInt(KEY_GRACE_STAKE, state.stakeAmountCents)
            .putString(KEY_GRACE_DEST, state.stakeDestination.name)
            .putLong(KEY_GRACE_EXPIRES, state.expiresAtMs)
            .apply()
        _graceFlow.value = state
    }

    fun clearGraceState() {
        prefs.edit()
            .remove(KEY_GRACE_ALARM_ID)
            .remove(KEY_GRACE_LABEL)
            .remove(KEY_GRACE_MODE)
            .remove(KEY_GRACE_TARGET)
            .remove(KEY_GRACE_DIFF)
            .remove(KEY_GRACE_SOUND)
            .remove(KEY_GRACE_STAKE)
            .remove(KEY_GRACE_DEST)
            .remove(KEY_GRACE_EXPIRES)
            .apply()
        _graceFlow.value = null
    }

    fun readGraceState(): ActiveGraceState? {
        val expires = prefs.getLong(KEY_GRACE_EXPIRES, 0L)
        if (expires <= 0L) return null
        val modeName = prefs.getString(KEY_GRACE_MODE, ChallengeMode.PUNCHES.name)
        val diffName = prefs.getString(KEY_GRACE_DIFF, Difficulty.NORMAL.name)
        return ActiveGraceState(
            alarmId = prefs.getLong(KEY_GRACE_ALARM_ID, 0L),
            alarmLabel = prefs.getString(KEY_GRACE_LABEL, "") ?: "",
            challengeMode = try { ChallengeMode.valueOf(modeName ?: "PUNCHES") } catch (_: Exception) { ChallengeMode.PUNCHES },
            punchTarget = prefs.getInt(KEY_GRACE_TARGET, 30),
            difficulty = try { Difficulty.valueOf(diffName ?: "NORMAL") } catch (_: Exception) { Difficulty.NORMAL },
            soundId = prefs.getString(KEY_GRACE_SOUND, AlarmSound.SIREN.id) ?: AlarmSound.SIREN.id,
            stakeAmountCents = prefs.getInt(KEY_GRACE_STAKE, 0),
            stakeDestination = StakeDestination.fromName(prefs.getString(KEY_GRACE_DEST, null)),
            expiresAtMs = expires
        )
    }

    // --- 10-Minute Awake Re-Check ---

    fun saveRecheckState(state: ActiveRecheckState) {
        prefs.edit()
            .putLong(KEY_RECHECK_ALARM_ID, state.alarmId)
            .putString(KEY_RECHECK_LABEL, state.alarmLabel)
            .putInt(KEY_RECHECK_STAKE, state.stakeAmountCents)
            .putString(KEY_RECHECK_DEST, state.stakeDestination.name)
            .putLong(KEY_RECHECK_DUE, state.dueAtMs)
            .putLong(KEY_RECHECK_EXPIRES, state.expiresAtMs)
            .putBoolean(KEY_RECHECK_CONFIRMED, state.confirmed)
            .apply()
        _recheckFlow.value = state
    }

    fun clearRecheckState() {
        prefs.edit()
            .remove(KEY_RECHECK_ALARM_ID)
            .remove(KEY_RECHECK_LABEL)
            .remove(KEY_RECHECK_STAKE)
            .remove(KEY_RECHECK_DEST)
            .remove(KEY_RECHECK_DUE)
            .remove(KEY_RECHECK_EXPIRES)
            .remove(KEY_RECHECK_CONFIRMED)
            .apply()
        _recheckFlow.value = null
    }

    fun readRecheckState(): ActiveRecheckState? {
        val due = prefs.getLong(KEY_RECHECK_DUE, 0L)
        if (due <= 0L) return null
        return ActiveRecheckState(
            alarmId = prefs.getLong(KEY_RECHECK_ALARM_ID, 0L),
            alarmLabel = prefs.getString(KEY_RECHECK_LABEL, "") ?: "",
            stakeAmountCents = prefs.getInt(KEY_RECHECK_STAKE, 0),
            stakeDestination = StakeDestination.fromName(prefs.getString(KEY_RECHECK_DEST, null)),
            dueAtMs = due,
            expiresAtMs = prefs.getLong(KEY_RECHECK_EXPIRES, 0L),
            confirmed = prefs.getBoolean(KEY_RECHECK_CONFIRMED, false)
        )
    }

    // --- Earnable Streak Freeze Shields ---

    fun recordSuccessfulDayForShield(timestampMs: Long = System.currentTimeMillis()): Boolean {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmt.format(Date(timestampMs))
        val current = readShieldState()
        if (current.lastCompletedDateForShield == todayStr) return false

        var shields = current.availableShields
        var progress = current.daysTowardNextShield + 1
        var earnedNew = false
        if (progress >= ShieldState.DAYS_PER_SHIELD) {
            if (shields < ShieldState.MAX_SHIELDS) {
                shields++
                progress = 0
                earnedNew = true
            } else {
                progress = ShieldState.DAYS_PER_SHIELD - 1
            }
        }
        saveShieldState(
            current.copy(
                availableShields = shields,
                daysTowardNextShield = progress,
                lastCompletedDateForShield = todayStr
            )
        )
        return earnedNew
    }

    fun consumeShield(): Boolean {
        val current = readShieldState()
        if (current.availableShields <= 0) return false
        saveShieldState(
            current.copy(
                availableShields = current.availableShields - 1,
                totalShieldsUsed = current.totalShieldsUsed + 1
            )
        )
        return true
    }

    private fun saveShieldState(state: ShieldState) {
        prefs.edit()
            .putInt(KEY_SHIELD_AVAIL, state.availableShields)
            .putInt(KEY_SHIELD_PROGRESS, state.daysTowardNextShield)
            .putString(KEY_SHIELD_LAST_DATE, state.lastCompletedDateForShield)
            .putInt(KEY_SHIELD_USED, state.totalShieldsUsed)
            .apply()
        _shieldFlow.value = state
    }

    private fun readShieldState(): ShieldState {
        return ShieldState(
            availableShields = prefs.getInt(KEY_SHIELD_AVAIL, 0),
            daysTowardNextShield = prefs.getInt(KEY_SHIELD_PROGRESS, 0),
            lastCompletedDateForShield = prefs.getString(KEY_SHIELD_LAST_DATE, "") ?: "",
            totalShieldsUsed = prefs.getInt(KEY_SHIELD_USED, 0)
        )
    }

    companion object {
        private const val PREFS_NAME = "knockout_accountability_prefs"

        private const val KEY_CALIB_TIER = "calib_tier"
        private const val KEY_CALIB_EXT_SCALE = "calib_ext_scale"
        private const val KEY_CALIB_VEL_MIN = "calib_vel_min"
        private const val KEY_CALIB_SHOULDER = "calib_shoulder"
        private const val KEY_CALIB_SAMPLES = "calib_samples"
        private const val KEY_CALIB_TIME = "calib_time"

        private const val KEY_GRACE_ALARM_ID = "grace_alarm_id"
        private const val KEY_GRACE_LABEL = "grace_label"
        private const val KEY_GRACE_MODE = "grace_mode"
        private const val KEY_GRACE_TARGET = "grace_target"
        private const val KEY_GRACE_DIFF = "grace_diff"
        private const val KEY_GRACE_SOUND = "grace_sound"
        private const val KEY_GRACE_STAKE = "grace_stake"
        private const val KEY_GRACE_DEST = "grace_dest"
        private const val KEY_GRACE_EXPIRES = "grace_expires"

        private const val KEY_RECHECK_ALARM_ID = "recheck_alarm_id"
        private const val KEY_RECHECK_LABEL = "recheck_label"
        private const val KEY_RECHECK_STAKE = "recheck_stake"
        private const val KEY_RECHECK_DEST = "recheck_dest"
        private const val KEY_RECHECK_DUE = "recheck_due"
        private const val KEY_RECHECK_EXPIRES = "recheck_expires"
        private const val KEY_RECHECK_CONFIRMED = "recheck_confirmed"

        private const val KEY_SHIELD_AVAIL = "shield_avail"
        private const val KEY_SHIELD_PROGRESS = "shield_progress"
        private const val KEY_SHIELD_LAST_DATE = "shield_last_date"
        private const val KEY_SHIELD_USED = "shield_used"
    }
}
