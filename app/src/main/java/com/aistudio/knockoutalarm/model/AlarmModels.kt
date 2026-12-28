package com.aistudio.knockoutalarm.model

enum class AlarmSound(
    val id: String,
    val displayName: String,
    val shortTag: String,
    val description: String,
    val emoji: String
) {
    SIREN(
        id = "SIREN",
        displayName = "Ringside Siren",
        shortTag = "SIREN",
        description = "Sweeping two-tone arena siren built to pierce deep sleep.",
        emoji = "🚨"
    ),
    BELL_BLITZ(
        id = "BELL_BLITZ",
        displayName = "Round Bell Blitz",
        shortTag = "BELL",
        description = "Urgent rapid boxing ring bell strikes every second.",
        emoji = "🔔"
    ),
    AIR_HORN(
        id = "AIR_HORN",
        displayName = "Gym Air Horn",
        shortTag = "HORN",
        description = "Bold multi-harmonic brass horn blast bursts.",
        emoji = "📯"
    ),
    DIGITAL_PULSE(
        id = "DIGITAL_PULSE",
        displayName = "Digital Pulse",
        shortTag = "PULSE",
        description = "Crisp staccato four-beep tactical wake-up cadence.",
        emoji = "⚡"
    );

    companion object {
        fun fromId(id: String?): AlarmSound {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SIREN
        }
    }
}

enum class ChallengeMode(
    val displayName: String,
    val shortLabel: String,
    val unitPlural: String,
    val description: String,
    val targetOptions: List<Int>,
    val testTargetOptions: List<Int>
) {
    PUNCHES(
        displayName = "Boxing Punches",
        shortLabel = "PUNCHES",
        unitPlural = "Punches",
        description = "Throw alternating straight jabs & crosses toward the camera.",
        targetOptions = listOf(10, 30, 50, 100),
        testTargetOptions = listOf(5, 10, 30)
    ),
    PUSH_UPS(
        displayName = "Push-Ups",
        shortLabel = "PUSH-UPS",
        unitPlural = "Push-Ups",
        description = "Place phone on the floor ahead of you and perform full push-ups.",
        targetOptions = listOf(10, 15, 20, 30),
        testTargetOptions = listOf(5, 10, 15)
    )
}

enum class Difficulty(val displayName: String, val description: String) {
    EASY("Easy", "Forgiving joint angles & lower threshold. Ideal for beginners."),
    NORMAL("Normal", "Balanced extension/depth required and steady rep cadence."),
    HARD("Hard", "Strict full range of motion and crisp lockout required.")
}

enum class AlarmState {
    SCHEDULED,
    RINGING,
    CHALLENGE_ACTIVE,
    COMPLETED,
    EMERGENCY_STOPPED,
    MISSED
}

enum class StakeDestination(val displayName: String, val shortLabel: String) {
    CHARITY("Charity Pledge", "CHARITY"),
    SELF_JAR("Self-Jar Savings", "SELF-JAR"),
    BUDDY("Accountability Buddy", "BUDDY");

    companion object {
        fun fromName(name: String?): StakeDestination =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CHARITY
    }
}

enum class StakeStatus(val displayName: String) {
    PROTECTED("Protected"),
    OWED("Owed"),
    SETTLED("Settled"),
    WAIVED("Shield Saved");

    companion object {
        fun fromName(name: String?): StakeStatus =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OWED
    }
}

enum class StakeReason(val displayName: String) {
    COMPLETED("Challenge Completed"),
    GRACE_EXPIRED("Grace Window Expired"),
    EMERGENCY_BYPASS("Emergency Bypass"),
    RECHECK_MISSED("Awake Re-Check Missed"),
    SHIELD_SAVED("Streak Freeze Shield Used");

    companion object {
        fun fromName(name: String?): StakeReason =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: COMPLETED
    }
}

data class StakeLedgerEntry(
    val id: Long = 0L,
    val alarmId: Long = 0L,
    val alarmLabel: String = "",
    val amountCents: Int = 500,
    val destination: StakeDestination = StakeDestination.CHARITY,
    val status: StakeStatus = StakeStatus.PROTECTED,
    val reason: StakeReason = StakeReason.COMPLETED,
    val createdAtMs: Long = System.currentTimeMillis(),
    val settledAtMs: Long = 0L,
    val note: String = ""
) {
    val formattedAmount: String
        get() {
            val dollars = amountCents / 100
            val cents = amountCents % 100
            return if (cents == 0) "$$dollars" else "$$dollars.${cents.toString().padStart(2, '0')}"
        }
}

data class ActiveGraceState(
    val alarmId: Long = 0L,
    val alarmLabel: String = "",
    val challengeMode: ChallengeMode = ChallengeMode.PUNCHES,
    val punchTarget: Int = 30,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val soundId: String = AlarmSound.SIREN.id,
    val stakeAmountCents: Int = 0,
    val stakeDestination: StakeDestination = StakeDestination.CHARITY,
    val expiresAtMs: Long = 0L
) {
    val isActive: Boolean get() = expiresAtMs > 0L
}

data class ActiveRecheckState(
    val alarmId: Long = 0L,
    val alarmLabel: String = "",
    val stakeAmountCents: Int = 0,
    val stakeDestination: StakeDestination = StakeDestination.CHARITY,
    val dueAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val confirmed: Boolean = false
) {
    val isScheduled: Boolean get() = dueAtMs > 0L && !confirmed
}

data class ShieldState(
    val availableShields: Int = 0,
    val daysTowardNextShield: Int = 0,
    val lastCompletedDateForShield: String = "",
    val totalShieldsUsed: Int = 0
) {
    companion object {
        const val DAYS_PER_SHIELD = 5
        const val MAX_SHIELDS = 2
    }
}

data class Alarm(
    val id: Long = 0L,
    val label: String = "",
    val hour: Int = 7,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val repeatDays: Set<Int> = setOf(1, 2, 3, 4, 5), // 1=Mon .. 7=Sun
    val challengeMode: ChallengeMode = ChallengeMode.PUNCHES,
    val punchTarget: Int = 30,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val soundId: String = AlarmSound.SIREN.id,
    val vibrate: Boolean = true,
    val announcerEnabled: Boolean = true,
    val stakeAmountCents: Int = 0,
    val stakeDestination: StakeDestination = StakeDestination.CHARITY,
    val graceMinutes: Int = 3,
    val awakeRecheckEnabled: Boolean = true,
    val comboCalloutsEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val sound: AlarmSound
        get() = AlarmSound.fromId(soundId)

    val hasStake: Boolean
        get() = stakeAmountCents > 0

    val formattedStake: String
        get() {
            if (stakeAmountCents <= 0) return "No Stake"
            val dollars = stakeAmountCents / 100
            val cents = stakeAmountCents % 100
            return if (cents == 0) "$$dollars" else "$$dollars.${cents.toString().padStart(2, '0')}"
        }

    val displayTitle: String
        get() = label.trim().ifEmpty {
            if (challengeMode == ChallengeMode.PUSH_UPS) "Push-Up Wake-Up" else "Morning Bout"
        }

    val formattedTime: String
        get() {
            val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
            val m = minute.toString().padStart(2, '0')
            val amPm = if (hour < 12) "AM" else "PM"
            return "$h:$m $amPm"
        }

    val formattedTime24: String
        get() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    val repeatDaysSummary: String
        get() {
            if (repeatDays.isEmpty()) return "Once"
            if (repeatDays.size == 7) return "Every day"
            if (repeatDays == setOf(1, 2, 3, 4, 5)) return "Weekdays"
            if (repeatDays == setOf(6, 7)) return "Weekends"
            val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            return repeatDays.sorted().mapNotNull { if (it in 1..7) names[it - 1] else null }.joinToString(", ")
        }
}

data class AlarmSession(
    val id: Long = 0L,
    val alarmId: Long = 0L,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long = System.currentTimeMillis(),
    val challengeMode: ChallengeMode = ChallengeMode.PUNCHES,
    val targetPunches: Int = 30,
    val completedPunches: Int = 30,
    val leftPunches: Int = 15,
    val rightPunches: Int = 15,
    val durationMs: Long = 35000L,
    val emergencyStopped: Boolean = false,
    val averagePunchVelocity: Float = 1.45f,
    val averageCadence: Float = 0.85f // reps per second
) {
    val activeMillis: Long get() = durationMs

    val formattedDuration: String
        get() {
            val totalSeconds = (durationMs / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
        }
}

data class UserStats(
    val id: Long = 1L,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalPunches: Int = 0,
    val successfulWakeups: Int = 0,
    val failedWakeups: Int = 0,
    val averageCompletionTimeMs: Long = 0L,
    val lastCompletedDate: String = ""
)

enum class SubscriptionTier {
    FREE,
    PRO
}

typealias ChallengeRecord = AlarmSession
