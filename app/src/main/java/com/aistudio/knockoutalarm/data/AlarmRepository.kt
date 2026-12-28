package com.aistudio.knockoutalarm.data

import android.content.Context
import androidx.room.Room
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeStatus
import com.aistudio.knockoutalarm.model.UserStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

class AlarmRepository(context: Context) {

    private val db = Room.databaseBuilder(
        context.applicationContext,
        KnockoutDatabase::class.java,
        "knockout_alarm.db"
    )
        .addMigrations(
            KnockoutDatabase.MIGRATION_1_2,
            KnockoutDatabase.MIGRATION_2_3,
            KnockoutDatabase.MIGRATION_3_4
        )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()

    private val alarmDao = db.alarmDao()
    private val sessionDao = db.alarmSessionDao()
    private val statsDao = db.userStatsDao()
    private val stakeLedgerDao = db.stakeLedgerDao()

    val alarmsFlow: Flow<List<Alarm>> = alarmDao.getAllAlarmsFlow().map { entities ->
        entities.map { it.toDomain() }
    }

    val sessionsFlow: Flow<List<AlarmSession>> = sessionDao.getAllSessionsFlow().map { entities ->
        entities.map { it.toDomain() }
    }

    val statsFlow: Flow<UserStats> = statsDao.getUserStatsFlow().map { entity ->
        entity?.toDomain() ?: UserStats()
    }

    val stakeLedgerFlow: Flow<List<StakeLedgerEntry>> = stakeLedgerDao.getAllEntriesFlow().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun getAlarmById(id: Long): Alarm? {
        return alarmDao.getAlarmById(id)?.toDomain()
    }

    suspend fun getEnabledAlarms(): List<Alarm> {
        return alarmDao.getEnabledAlarms().map { it.toDomain() }
    }

    suspend fun saveAlarm(alarm: Alarm): Long {
        return if (alarm.id == 0L) {
            alarmDao.insertAlarm(AlarmEntity.fromDomain(alarm))
        } else {
            alarmDao.updateAlarm(AlarmEntity.fromDomain(alarm.copy(updatedAt = System.currentTimeMillis())))
            alarm.id
        }
    }

    suspend fun toggleAlarm(alarmId: Long, enabled: Boolean) {
        val current = alarmDao.getAlarmById(alarmId) ?: return
        alarmDao.updateAlarm(current.copy(enabled = enabled, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteAlarm(alarm: Alarm) {
        alarmDao.deleteAlarm(AlarmEntity.fromDomain(alarm))
    }

    suspend fun recordCompletedSession(
        alarmId: Long,
        challengeMode: com.aistudio.knockoutalarm.model.ChallengeMode = com.aistudio.knockoutalarm.model.ChallengeMode.PUNCHES,
        targetPunches: Int,
        completedPunches: Int,
        leftPunches: Int,
        rightPunches: Int,
        durationMs: Long,
        averageVelocity: Float,
        averageCadence: Float,
        emergencyStopped: Boolean
    ): AlarmSession {
        val now = System.currentTimeMillis()
        val session = AlarmSession(
            alarmId = alarmId,
            startedAt = now - durationMs,
            completedAt = now,
            challengeMode = challengeMode,
            targetPunches = targetPunches,
            completedPunches = completedPunches,
            leftPunches = leftPunches,
            rightPunches = rightPunches,
            durationMs = durationMs,
            emergencyStopped = emergencyStopped,
            averagePunchVelocity = averageVelocity,
            averageCadence = averageCadence
        )
        val id = sessionDao.insertSession(AlarmSessionEntity.fromDomain(session))
        val savedSession = session.copy(id = id)

        // Update user stats with accurate consecutive-day streak & running average duration
        val currentStats = statsDao.getUserStats()?.toDomain() ?: UserStats()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = fmt.format(Date(now))
        val yesterdayCal = java.util.Calendar.getInstance().apply {
            timeInMillis = now
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayStr = fmt.format(yesterdayCal.time)

        if (emergencyStopped) {
            val updated = currentStats.copy(
                failedWakeups = currentStats.failedWakeups + 1,
                currentStreak = 0
            )
            statsDao.insertOrUpdate(UserStatsEntity.fromDomain(updated))
        } else {
            val newStreak = when (currentStats.lastCompletedDate) {
                todayStr -> currentStats.currentStreak.coerceAtLeast(1)
                yesterdayStr -> currentStats.currentStreak + 1
                else -> 1
            }
            val newLongest = max(currentStats.longestStreak, newStreak)
            val totalPunches = currentStats.totalPunches + completedPunches
            val successfulWakeups = currentStats.successfulWakeups + 1
            val prevAvg = currentStats.averageCompletionTimeMs
            val newAvg = if (currentStats.successfulWakeups <= 0 || prevAvg <= 0L) {
                durationMs
            } else {
                ((prevAvg * currentStats.successfulWakeups) + durationMs) / successfulWakeups
            }
            val updated = currentStats.copy(
                currentStreak = newStreak,
                longestStreak = newLongest,
                totalPunches = totalPunches,
                successfulWakeups = successfulWakeups,
                averageCompletionTimeMs = newAvg,
                lastCompletedDate = todayStr
            )
            statsDao.insertOrUpdate(UserStatsEntity.fromDomain(updated))
        }

        return savedSession
    }

    suspend fun recordStakeEntry(entry: StakeLedgerEntry): Long {
        return stakeLedgerDao.insertEntry(StakeLedgerEntity.fromDomain(entry))
    }

    suspend fun markStakeSettled(entryId: Long) {
        stakeLedgerDao.updateStatus(entryId, StakeStatus.SETTLED.name, System.currentTimeMillis())
    }

    suspend fun deleteStakeEntry(entryId: Long) {
        stakeLedgerDao.deleteById(entryId)
    }

    suspend fun duplicateAlarm(alarm: Alarm): Long {
        val copy = alarm.copy(
            id = 0L,
            label = if (alarm.label.isBlank()) "Copy • ${alarm.displayTitle}" else "${alarm.label} (Copy)",
            enabled = false,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        return alarmDao.insertAlarm(AlarmEntity.fromDomain(copy))
    }

    suspend fun seedInitialDataIfEmpty() {
        val existing = alarmDao.getAlarmById(1L)
        if (existing == null) {
            val defaultAlarm = Alarm(
                label = "Morning Bout",
                hour = 7,
                minute = 0,
                enabled = true,
                repeatDays = setOf(1, 2, 3, 4, 5),
                punchTarget = 30,
                difficulty = Difficulty.NORMAL,
                soundId = "SIREN"
            )
            alarmDao.insertAlarm(AlarmEntity.fromDomain(defaultAlarm))

            val initialStats = statsDao.getUserStats()
            if (initialStats == null) {
                statsDao.insertOrUpdate(UserStatsEntity.fromDomain(UserStats(id = 1L)))
            }
        }
    }
}
