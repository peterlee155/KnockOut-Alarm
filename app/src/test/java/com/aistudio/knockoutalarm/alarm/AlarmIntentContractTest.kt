package com.aistudio.knockoutalarm.alarm

import android.content.Intent
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeDestination
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlarmIntentContractTest {
    @Test fun completeConfigSurvivesIntentRoundTrip() {
        val alarm = Alarm(
            id = 123L, label = "Morning", hour = 5, minute = 45,
            repeatDays = setOf(1, 5), challengeMode = ChallengeMode.PUSH_UPS,
            punchTarget = 20, difficulty = Difficulty.HARD, soundId = "AIR_HORN",
            vibrate = false, announcerEnabled = false, stakeAmountCents = 1000,
            stakeDestination = StakeDestination.BUDDY, graceMinutes = 5,
            awakeRecheckEnabled = false, comboCalloutsEnabled = false
        )
        val restored = AlarmIntentContract.read(AlarmIntentContract.write(Intent(), alarm))
        assertEquals(alarm.copy(createdAt = restored.createdAt, updatedAt = restored.updatedAt), restored)
    }

    @Test fun testAlarmsCannotCreateStakesOrRecheck() {
        val testAlarm = Alarm(id = AlarmScheduler.TEST_ALARM_ID, stakeAmountCents = 1000, awakeRecheckEnabled = true)
        val restored = AlarmIntentContract.read(AlarmIntentContract.write(Intent(), testAlarm))
        assertEquals(0, restored.stakeAmountCents)
        assertFalse(restored.awakeRecheckEnabled)
    }

    @Test fun legacyNotificationStillParses() {
        val intent = Intent().putExtra("alarm_id", 12L)
            .putExtra("challenge_mode", "PUSH_UPS")
            .putExtra("difficulty", "HARD")
            .putExtra("punch_target", 15)
        val restored = AlarmIntentContract.read(intent)
        assertEquals(12L, restored.id)
        assertEquals(ChallengeMode.PUSH_UPS, restored.challengeMode)
        assertEquals(Difficulty.HARD, restored.difficulty)
        assertEquals(15, restored.punchTarget)
    }
}
