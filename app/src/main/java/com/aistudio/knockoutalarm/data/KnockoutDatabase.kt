package com.aistudio.knockoutalarm.data

import android.content.Context
import androidx.room.Room
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeReason
import com.aistudio.knockoutalarm.model.StakeStatus
import com.aistudio.knockoutalarm.model.UserStats
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String = "",
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val repeatDays: String, // comma separated days e.g. "1,2,3,4,5"
    val challengeMode: String = ChallengeMode.PUNCHES.name,
    val punchTarget: Int,
    val difficulty: String,
    val soundId: String,
    val vibrate: Boolean,
    val announcerEnabled: Boolean,
    val stakeAmountCents: Int = 0,
    val stakeDestination: String = StakeDestination.CHARITY.name,
    val graceMinutes: Int = 3,
    val awakeRecheckEnabled: Boolean = true,
    val comboCalloutsEnabled: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): Alarm {
        val days = if (repeatDays.isBlank()) emptySet() else repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        val diff = try { Difficulty.valueOf(difficulty) } catch (e: Exception) { Difficulty.NORMAL }
        val mode = try { ChallengeMode.valueOf(challengeMode) } catch (e: Exception) { ChallengeMode.PUNCHES }
        return Alarm(
            id = id,
            label = label,
            hour = hour,
            minute = minute,
            enabled = enabled,
            repeatDays = days,
            challengeMode = mode,
            punchTarget = punchTarget,
            difficulty = diff,
            soundId = soundId,
            vibrate = vibrate,
            announcerEnabled = announcerEnabled,
            stakeAmountCents = stakeAmountCents,
            stakeDestination = StakeDestination.fromName(stakeDestination),
            graceMinutes = graceMinutes,
            awakeRecheckEnabled = awakeRecheckEnabled,
            comboCalloutsEnabled = comboCalloutsEnabled,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(alarm: Alarm): AlarmEntity {
            return AlarmEntity(
                id = alarm.id,
                label = alarm.label,
                hour = alarm.hour,
                minute = alarm.minute,
                enabled = alarm.enabled,
                repeatDays = alarm.repeatDays.joinToString(","),
                challengeMode = alarm.challengeMode.name,
                punchTarget = alarm.punchTarget,
                difficulty = alarm.difficulty.name,
                soundId = alarm.soundId,
                vibrate = alarm.vibrate,
                announcerEnabled = alarm.announcerEnabled,
                stakeAmountCents = alarm.stakeAmountCents,
                stakeDestination = alarm.stakeDestination.name,
                graceMinutes = alarm.graceMinutes,
                awakeRecheckEnabled = alarm.awakeRecheckEnabled,
                comboCalloutsEnabled = alarm.comboCalloutsEnabled,
                createdAt = alarm.createdAt,
                updatedAt = alarm.updatedAt
            )
        }
    }
}

@Entity(tableName = "stake_ledger")
data class StakeLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alarmId: Long,
    val alarmLabel: String,
    val amountCents: Int,
    val destination: String,
    val status: String,
    val reason: String,
    val createdAtMs: Long,
    val settledAtMs: Long,
    val note: String
) {
    fun toDomain(): StakeLedgerEntry = StakeLedgerEntry(
        id = id,
        alarmId = alarmId,
        alarmLabel = alarmLabel,
        amountCents = amountCents,
        destination = StakeDestination.fromName(destination),
        status = StakeStatus.fromName(status),
        reason = StakeReason.fromName(reason),
        createdAtMs = createdAtMs,
        settledAtMs = settledAtMs,
        note = note
    )

    companion object {
        fun fromDomain(entry: StakeLedgerEntry): StakeLedgerEntity = StakeLedgerEntity(
            id = entry.id,
            alarmId = entry.alarmId,
            alarmLabel = entry.alarmLabel,
            amountCents = entry.amountCents,
            destination = entry.destination.name,
            status = entry.status.name,
            reason = entry.reason.name,
            createdAtMs = entry.createdAtMs,
            settledAtMs = entry.settledAtMs,
            note = entry.note
        )
    }
}

@Entity(tableName = "alarm_sessions")
data class AlarmSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val alarmId: Long,
    val startedAt: Long,
    val completedAt: Long,
    val challengeMode: String = ChallengeMode.PUNCHES.name,
    val targetPunches: Int,
    val completedPunches: Int,
    val leftPunches: Int,
    val rightPunches: Int,
    val durationMs: Long,
    val emergencyStopped: Boolean,
    val averagePunchVelocity: Float,
    val averageCadence: Float
) {
    fun toDomain(): AlarmSession {
        val mode = try { ChallengeMode.valueOf(challengeMode) } catch (e: Exception) { ChallengeMode.PUNCHES }
        return AlarmSession(
            id = id,
            alarmId = alarmId,
            startedAt = startedAt,
            completedAt = completedAt,
            challengeMode = mode,
            targetPunches = targetPunches,
            completedPunches = completedPunches,
            leftPunches = leftPunches,
            rightPunches = rightPunches,
            durationMs = durationMs,
            emergencyStopped = emergencyStopped,
            averagePunchVelocity = averagePunchVelocity,
            averageCadence = averageCadence
        )
    }

    companion object {
        fun fromDomain(session: AlarmSession): AlarmSessionEntity = AlarmSessionEntity(
            id = session.id,
            alarmId = session.alarmId,
            startedAt = session.startedAt,
            completedAt = session.completedAt,
            challengeMode = session.challengeMode.name,
            targetPunches = session.targetPunches,
            completedPunches = session.completedPunches,
            leftPunches = session.leftPunches,
            rightPunches = session.rightPunches,
            durationMs = session.durationMs,
            emergencyStopped = session.emergencyStopped,
            averagePunchVelocity = session.averagePunchVelocity,
            averageCadence = session.averageCadence
        )
    }
}

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Long = 1L,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalPunches: Int,
    val successfulWakeups: Int,
    val failedWakeups: Int,
    val averageCompletionTimeMs: Long,
    val lastCompletedDate: String
) {
    fun toDomain(): UserStats = UserStats(
        id = id,
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        totalPunches = totalPunches,
        successfulWakeups = successfulWakeups,
        failedWakeups = failedWakeups,
        averageCompletionTimeMs = averageCompletionTimeMs,
        lastCompletedDate = lastCompletedDate
    )

    companion object {
        fun fromDomain(stats: UserStats): UserStatsEntity = UserStatsEntity(
            id = stats.id,
            currentStreak = stats.currentStreak,
            longestStreak = stats.longestStreak,
            totalPunches = stats.totalPunches,
            successfulWakeups = stats.successfulWakeups,
            failedWakeups = stats.failedWakeups,
            averageCompletionTimeMs = stats.averageCompletionTimeMs,
            lastCompletedDate = stats.lastCompletedDate
        )
    }
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun getAllAlarmsFlow(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE enabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: AlarmEntity)
}

@Dao
interface AlarmSessionDao {
    @Query("SELECT * FROM alarm_sessions ORDER BY completedAt DESC")
    fun getAllSessionsFlow(): Flow<List<AlarmSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: AlarmSessionEntity): Long
}

@Dao
interface UserStatsDao {
    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    fun getUserStatsFlow(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    suspend fun getUserStats(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(stats: UserStatsEntity)
}

@Dao
interface StakeLedgerDao {
    @Query("SELECT * FROM stake_ledger ORDER BY createdAtMs DESC")
    fun getAllEntriesFlow(): Flow<List<StakeLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: StakeLedgerEntity): Long

    @Query("UPDATE stake_ledger SET status = :status, settledAtMs = :settledAtMs WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, settledAtMs: Long)

    @Query("DELETE FROM stake_ledger WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        AlarmEntity::class,
        AlarmSessionEntity::class,
        UserStatsEntity::class,
        StakeLedgerEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KnockoutDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun alarmSessionDao(): AlarmSessionDao
    abstract fun userStatsDao(): UserStatsDao
    abstract fun stakeLedgerDao(): StakeLedgerDao

    companion object {
        @Volatile private var instance: KnockoutDatabase? = null

        fun getInstance(context: Context): KnockoutDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, KnockoutDatabase::class.java, "knockout_alarm.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build().also { instance = it }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN challengeMode TEXT NOT NULL DEFAULT 'PUNCHES'")
                db.execSQL("ALTER TABLE alarm_sessions ADD COLUMN challengeMode TEXT NOT NULL DEFAULT 'PUNCHES'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN label TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN stakeAmountCents INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE alarms ADD COLUMN stakeDestination TEXT NOT NULL DEFAULT 'CHARITY'")
                db.execSQL("ALTER TABLE alarms ADD COLUMN graceMinutes INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE alarms ADD COLUMN awakeRecheckEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE alarms ADD COLUMN comboCalloutsEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS stake_ledger (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        alarmId INTEGER NOT NULL,
                        alarmLabel TEXT NOT NULL,
                        amountCents INTEGER NOT NULL,
                        destination TEXT NOT NULL,
                        status TEXT NOT NULL,
                        reason TEXT NOT NULL,
                        createdAtMs INTEGER NOT NULL,
                        settledAtMs INTEGER NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
