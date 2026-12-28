package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.knockoutalarm.alarm.AlarmRingingService
import com.aistudio.knockoutalarm.alarm.AlarmScheduler
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.ui.MorningProgressScreen
import com.aistudio.knockoutalarm.ui.screens.AlarmEditorScreen
import com.aistudio.knockoutalarm.ui.screens.CameraCalibrationScreen
import com.aistudio.knockoutalarm.ui.screens.FightArenaScreen
import com.aistudio.knockoutalarm.ui.screens.HomeScreen
import com.aistudio.knockoutalarm.ui.screens.StatsScreen
import com.aistudio.knockoutalarm.ui.screens.VictoryScreen
import com.aistudio.knockoutalarm.ui.viewmodel.KnockoutViewModel
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.BoxingCardBorder
import com.example.ui.theme.BoxingHairline
import com.example.ui.theme.BoxingMuted
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.BoxingRedSoft
import com.example.ui.theme.BoxingWhite
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.KnockoutAlarmTheme
import com.example.ui.theme.MonoFontFamily

sealed class Screen {
    object Home : Screen()
    data class Editor(val alarm: Alarm?) : Screen()
    data class Arena(val alarm: Alarm) : Screen()
    data class Calibration(val returnTo: Screen = Home) : Screen()
    object Victory : Screen()
    object Stats : Screen()
    object MorningProgress : Screen()
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        configureLockScreenVisibility()

        val initialRoute = intent?.getStringExtra("route")
        val initialAlarmId = intent?.getLongExtra("alarm_id", 0L) ?: 0L
        val initialLabel = intent?.getStringExtra("alarm_label") ?: ""
        val initialPunchTarget = intent?.getIntExtra("punch_target", 30) ?: 30
        val initialDifficultyStr = intent?.getStringExtra("difficulty") ?: "NORMAL"
        val initialModeStr = intent?.getStringExtra("challenge_mode") ?: "PUNCHES"
        val initialSoundId = intent?.getStringExtra("sound_id") ?: "SIREN"
        val initialStakeCents = intent?.getIntExtra("stake_amount_cents", 0) ?: 0
        val initialStakeDest = StakeDestination.fromName(intent?.getStringExtra("stake_destination"))
        val initialGraceMins = intent?.getIntExtra("grace_minutes", 3) ?: 3
        val initialRecheck = intent?.getBooleanExtra("awake_recheck_enabled", true) ?: true
        val initialCombo = intent?.getBooleanExtra("combo_callouts_enabled", true) ?: true
        val initialDiff = try { Difficulty.valueOf(initialDifficultyStr) } catch (e: Exception) { Difficulty.NORMAL }
        val initialMode = try { ChallengeMode.valueOf(initialModeStr) } catch (e: Exception) { ChallengeMode.PUNCHES }

        setContent {
            KnockoutAlarmTheme {
                val viewModel: KnockoutViewModel = viewModel()
                val alarms by viewModel.alarms.collectAsState()
                val stats by viewModel.stats.collectAsState()
                val sessions by viewModel.sessions.collectAsState()
                val stakeLedger by viewModel.stakeLedger.collectAsState()
                val calibrationProfile by viewModel.calibrationProfile.collectAsState()
                val activeGraceState by viewModel.activeGraceState.collectAsState()
                val activeRecheckState by viewModel.activeRecheckState.collectAsState()
                val shieldState by viewModel.shieldState.collectAsState()
                val statusToast by viewModel.statusToast.collectAsState()
                val subscriptionTier by viewModel.subscriptionTier.collectAsState()
                val lastCompletedSession by viewModel.lastCompletedSession.collectAsState()
                val testAlarmCountdownSeconds by viewModel.testAlarmCountdownSeconds.collectAsState()

                LaunchedEffect(statusToast) {
                    if (statusToast != null) {
                        android.widget.Toast.makeText(this@MainActivity, statusToast, android.widget.Toast.LENGTH_SHORT).show()
                        viewModel.clearStatusToast()
                    }
                }

                var currentScreen by remember {
                    mutableStateOf<Screen>(
                        if (initialRoute == "arena") {
                            val alarm = alarms.firstOrNull { it.id == initialAlarmId }
                                ?: Alarm(
                                    id = initialAlarmId,
                                    label = initialLabel,
                                    challengeMode = initialMode,
                                    punchTarget = initialPunchTarget,
                                    difficulty = initialDiff,
                                    soundId = initialSoundId,
                                    stakeAmountCents = initialStakeCents,
                                    stakeDestination = initialStakeDest,
                                    graceMinutes = initialGraceMins,
                                    awakeRecheckEnabled = initialRecheck,
                                    comboCalloutsEnabled = initialCombo
                                )
                            Screen.Arena(alarm)
                        } else {
                            Screen.Home
                        }
                    )
                }

                LaunchedEffect(intent) {
                    viewModel.refreshAccountabilityState()
                    if (intent?.getStringExtra("route") == "arena") {
                        val routeAlarmId = intent?.getLongExtra("alarm_id", 0L) ?: 0L
                        val routeLabel = intent?.getStringExtra("alarm_label") ?: ""
                        val routeTarget = intent?.getIntExtra("punch_target", 30) ?: 30
                        val routeDiffStr = intent?.getStringExtra("difficulty") ?: "NORMAL"
                        val routeModeStr = intent?.getStringExtra("challenge_mode") ?: "PUNCHES"
                        val routeSoundId = intent?.getStringExtra("sound_id") ?: "SIREN"
                        val routeStakeCents = intent?.getIntExtra("stake_amount_cents", 0) ?: 0
                        val routeStakeDest = StakeDestination.fromName(intent?.getStringExtra("stake_destination"))
                        val routeGraceMins = intent?.getIntExtra("grace_minutes", 3) ?: 3
                        val routeRecheck = intent?.getBooleanExtra("awake_recheck_enabled", true) ?: true
                        val routeCombo = intent?.getBooleanExtra("combo_callouts_enabled", true) ?: true
                        val routeDiff = try { Difficulty.valueOf(routeDiffStr) } catch (e: Exception) { Difficulty.NORMAL }
                        val routeMode = try { ChallengeMode.valueOf(routeModeStr) } catch (e: Exception) { ChallengeMode.PUNCHES }
                        val alarm = alarms.firstOrNull { it.id == routeAlarmId }
                            ?: Alarm(
                                id = routeAlarmId,
                                label = routeLabel,
                                challengeMode = routeMode,
                                punchTarget = routeTarget,
                                difficulty = routeDiff,
                                soundId = routeSoundId,
                                stakeAmountCents = routeStakeCents,
                                stakeDestination = routeStakeDest,
                                graceMinutes = routeGraceMins,
                                awakeRecheckEnabled = routeRecheck,
                                comboCalloutsEnabled = routeCombo
                            )
                        currentScreen = Screen.Arena(alarm)
                    }
                }

                val showBottomNav = currentScreen is Screen.Home ||
                        currentScreen is Screen.MorningProgress ||
                        currentScreen is Screen.Stats

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = ArenaBackground,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (showBottomNav) {
                            RingsideBottomDock(
                                currentScreen = currentScreen,
                                onSelectScreen = { currentScreen = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) +
                                        scaleIn(initialScale = 0.98f, animationSpec = tween(220)))
                                    .togetherWith(fadeOut(animationSpec = tween(160)))
                            },
                            label = "screenTransition"
                        ) { screen ->
                            when (screen) {
                                is Screen.Home -> {
                                    HomeScreen(
                                        alarms = alarms,
                                        stats = stats,
                                        sessions = sessions,
                                        subscriptionTier = subscriptionTier,
                                        countdownSeconds = testAlarmCountdownSeconds,
                                        activeGraceState = activeGraceState,
                                        activeRecheckState = activeRecheckState,
                                        shieldState = shieldState,
                                        calibrationProfile = calibrationProfile,
                                        onOpenCalibration = { currentScreen = Screen.Calibration(Screen.Home) },
                                        onResumeGrace = { grace ->
                                            val resumed = alarms.firstOrNull { it.id == grace.alarmId }
                                                ?: Alarm(
                                                    id = grace.alarmId,
                                                    label = grace.alarmLabel,
                                                    challengeMode = grace.challengeMode,
                                                    punchTarget = grace.punchTarget,
                                                    difficulty = grace.difficulty,
                                                    soundId = grace.soundId,
                                                    stakeAmountCents = grace.stakeAmountCents,
                                                    stakeDestination = grace.stakeDestination
                                                )
                                            currentScreen = Screen.Arena(resumed)
                                        },
                                        onUseShieldForGrace = { viewModel.useShieldForActiveGrace() },
                                        onForfeitGrace = { viewModel.forfeitActiveGraceNow() },
                                        onConfirmRecheck = { viewModel.confirmAwakeRecheck() },
                                        onDismissConfirmedRecheck = { viewModel.clearConfirmedRecheck() },
                                        onToggleAlarm = { viewModel.toggleAlarm(it) },
                                        onEditAlarm = { currentScreen = Screen.Editor(it) },
                                        onDuplicateAlarm = { viewModel.duplicateAlarm(it) },
                                        onDeleteAlarm = { viewModel.deleteAlarm(it) },
                                        onAddNewAlarm = { currentScreen = Screen.Editor(null) },
                                        onLaunchFightArena = { currentScreen = Screen.Arena(it) },
                                        onViewStats = { currentScreen = Screen.Stats },
                                        onOpenMorningProgress = { currentScreen = Screen.MorningProgress },
                                        onTriggerInstantAlarm = { testTarget, testMode, testSoundId ->
                                            val testAlarm = Alarm(
                                                id = AlarmScheduler.TEST_ALARM_ID,
                                                label = "Test Alarm",
                                                challengeMode = testMode,
                                                punchTarget = testTarget,
                                                difficulty = Difficulty.NORMAL,
                                                soundId = testSoundId,
                                                awakeRecheckEnabled = false
                                            )
                                            val serviceIntent = Intent(this@MainActivity, AlarmRingingService::class.java).apply {
                                                putExtra(AlarmScheduler.EXTRA_ALARM_ID, testAlarm.id)
                                                putExtra(AlarmScheduler.EXTRA_LABEL, testAlarm.label)
                                                putExtra(AlarmScheduler.EXTRA_CHALLENGE_MODE, testAlarm.challengeMode.name)
                                                putExtra(AlarmScheduler.EXTRA_PUNCH_TARGET, testAlarm.punchTarget)
                                                putExtra(AlarmScheduler.EXTRA_DIFFICULTY, testAlarm.difficulty.name)
                                                putExtra(AlarmScheduler.EXTRA_SOUND_ID, testAlarm.soundId)
                                            }
                                            ContextCompat.startForegroundService(this@MainActivity, serviceIntent)
                                            currentScreen = Screen.Arena(testAlarm)
                                        },
                                        onTriggerDelayedAlarm = { delaySec, testTarget, testMode, testSoundId ->
                                            viewModel.triggerDelayedAlarmTest(delaySec, testTarget, testMode, testSoundId)
                                        },
                                        onCancelDelayedAlarm = {
                                            viewModel.cancelDelayedAlarmTest()
                                        },
                                        onToggleDevTier = { viewModel.toggleSubscriptionTier() }
                                    )
                                }

                                is Screen.Editor -> {
                                    BackHandler { currentScreen = Screen.Home }
                                    AlarmEditorScreen(
                                        initialAlarm = screen.alarm,
                                        subscriptionTier = subscriptionTier,
                                        onSave = { alarm ->
                                            viewModel.saveAlarm(alarm) {
                                                currentScreen = Screen.Home
                                            }
                                        },
                                        onDelete = { alarm ->
                                            viewModel.deleteAlarm(alarm)
                                            currentScreen = Screen.Home
                                        },
                                        onOpenCalibration = {
                                            currentScreen = Screen.Calibration(returnTo = screen)
                                        },
                                        onBack = { currentScreen = Screen.Home }
                                    )
                                }

                                is Screen.Calibration -> {
                                    BackHandler { currentScreen = screen.returnTo }
                                    CameraCalibrationScreen(
                                        initialProfile = calibrationProfile,
                                        onSaveProfile = { viewModel.saveCalibration(it) },
                                        onBack = { currentScreen = screen.returnTo }
                                    )
                                }

                                is Screen.Arena -> {
                                    BackHandler {
                                        currentScreen = Screen.Home
                                    }
                                    FightArenaScreen(
                                        alarm = screen.alarm,
                                        calibrationProfile = calibrationProfile,
                                        onFightCompleted = { targetPunches, completedPunches, leftPunches, rightPunches, durationMs, avgVel, cadence, wasAborted ->
                                            viewModel.recordCompletedFight(
                                                alarm = screen.alarm,
                                                targetPunches = targetPunches,
                                                completedPunches = completedPunches,
                                                leftPunches = leftPunches,
                                                rightPunches = rightPunches,
                                                durationMs = durationMs,
                                                averageVelocity = avgVel,
                                                averageCadence = cadence,
                                                emergencyStopped = wasAborted
                                            )
                                            currentScreen = Screen.Victory
                                        },
                                        onEmergencyStop = {
                                            currentScreen = Screen.Victory
                                        }
                                    )
                                }

                                is Screen.Victory -> {
                                    BackHandler { currentScreen = Screen.Home }
                                    val protectedDollars = remember(stakeLedger, lastCompletedSession) {
                                        val sess = lastCompletedSession
                                        if (sess == null || sess.emergencyStopped) 0
                                        else (stakeLedger.firstOrNull { it.alarmId == sess.alarmId && it.status == com.aistudio.knockoutalarm.model.StakeStatus.PROTECTED }?.amountCents ?: 0) / 100
                                    }
                                    VictoryScreen(
                                        session = lastCompletedSession,
                                        stats = stats,
                                        sessions = sessions,
                                        protectedStakeDollars = protectedDollars,
                                        onDone = { currentScreen = Screen.Home },
                                        onViewStats = { currentScreen = Screen.Stats },
                                        onOpenMorningProgress = { currentScreen = Screen.MorningProgress }
                                    )
                                }

                                is Screen.Stats -> {
                                    BackHandler { currentScreen = Screen.Home }
                                    StatsScreen(
                                        stats = stats,
                                        sessions = sessions,
                                        onBack = { currentScreen = Screen.Home }
                                    )
                                }

                                is Screen.MorningProgress -> {
                                    BackHandler { currentScreen = Screen.Home }
                                    MorningProgressScreen(
                                        stats = stats,
                                        sessions = sessions,
                                        shieldState = shieldState,
                                        stakeLedger = stakeLedger,
                                        ledgerDisclosure = viewModel.paymentAdapter.providerDisclosure,
                                        awakeVerified = activeRecheckState?.confirmed == true,
                                        onMarkStakeSettled = { viewModel.markStakeSettled(it) },
                                        onBack = { currentScreen = Screen.Home }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun configureLockScreenVisibility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}

@Composable
private fun RingsideBottomDock(
    currentScreen: Screen,
    onSelectScreen: (Screen) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, ArenaBackground.copy(alpha = 0.94f), ArenaBackground)
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(ArenaSurfaceElevated.copy(alpha = 0.97f), ArenaSurface.copy(alpha = 0.98f))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(BoxingCardBorder, ChampionshipGold.copy(alpha = 0.22f), BoxingCardBorder)
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RingsideNavTab(
                selected = currentScreen is Screen.Home,
                label = "ALARMS",
                selectedIcon = Icons.Filled.Alarm,
                unselectedIcon = Icons.Outlined.Alarm,
                testTag = "nav_home",
                onClick = { onSelectScreen(Screen.Home) },
                modifier = Modifier.weight(1f)
            )
            RingsideNavTab(
                selected = currentScreen is Screen.MorningProgress,
                label = "PROGRESS",
                selectedIcon = Icons.Filled.LocalFireDepartment,
                unselectedIcon = Icons.Outlined.LocalFireDepartment,
                testTag = "nav_progress",
                onClick = { onSelectScreen(Screen.MorningProgress) },
                modifier = Modifier.weight(1f)
            )
            RingsideNavTab(
                selected = currentScreen is Screen.Stats,
                label = "RECORD",
                selectedIcon = Icons.Filled.EmojiEvents,
                unselectedIcon = Icons.Outlined.EmojiEvents,
                testTag = "nav_stats",
                onClick = { onSelectScreen(Screen.Stats) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RingsideNavTab(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val barWidth by animateDpAsState(
        targetValue = if (selected) 24.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navBarWidth"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) BoxingRed else BoxingMuted,
        label = "navIconTint"
    )
    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = BoxingRed),
                onClick = onClick
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) BoxingRed else Color.Transparent)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(if (selected) BoxingRedSoft else Color.Transparent)
                .padding(horizontal = 14.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            color = if (selected) BoxingWhite else BoxingMuted,
            fontSize = 9.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.9.sp
        )
    }
}
