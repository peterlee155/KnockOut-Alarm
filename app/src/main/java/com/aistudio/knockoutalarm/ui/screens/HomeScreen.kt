package com.aistudio.knockoutalarm.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aistudio.knockoutalarm.domain.DayCompletionSlot
import com.aistudio.knockoutalarm.domain.MorningProgressLogic
import com.aistudio.knockoutalarm.model.ActiveGraceState
import com.aistudio.knockoutalarm.model.ActiveRecheckState
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.ShieldState
import com.aistudio.knockoutalarm.model.SubscriptionTier
import com.aistudio.knockoutalarm.model.UserStats
import com.aistudio.knockoutalarm.ui.components.AwakeRecheckBanner
import com.aistudio.knockoutalarm.ui.components.GraceCountdownBanner
import com.aistudio.knockoutalarm.ui.components.TestAlarmBottomSheet
import com.aistudio.knockoutalarm.vision.CalibrationProfile
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingCardBorder
import com.example.ui.theme.BoxingGreen
import com.example.ui.theme.BoxingGreenSoft
import com.example.ui.theme.BoxingHairline
import com.example.ui.theme.BoxingMuted
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.BoxingRedDark
import com.example.ui.theme.BoxingRedSoft
import com.example.ui.theme.BoxingSubtle
import com.example.ui.theme.BoxingWhite
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ChampionshipGoldSoft
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    alarms: List<Alarm>,
    stats: UserStats,
    sessions: List<AlarmSession>,
    subscriptionTier: SubscriptionTier,
    countdownSeconds: Int? = null,
    activeGraceState: ActiveGraceState? = null,
    activeRecheckState: ActiveRecheckState? = null,
    shieldState: ShieldState = ShieldState(),
    calibrationProfile: CalibrationProfile = CalibrationProfile(),
    onOpenCalibration: () -> Unit = {},
    onResumeGrace: (ActiveGraceState) -> Unit = {},
    onUseShieldForGrace: () -> Unit = {},
    onForfeitGrace: () -> Unit = {},
    onConfirmRecheck: () -> Unit = {},
    onDismissConfirmedRecheck: () -> Unit = {},
    onToggleAlarm: (Alarm) -> Unit,
    onEditAlarm: (Alarm) -> Unit,
    onDuplicateAlarm: (Alarm) -> Unit = {},
    onDeleteAlarm: (Alarm) -> Unit,
    onAddNewAlarm: () -> Unit,
    onLaunchFightArena: (Alarm) -> Unit,
    onViewStats: () -> Unit,
    onOpenMorningProgress: () -> Unit = onViewStats,
    onTriggerInstantAlarm: (punchTarget: Int, challengeMode: ChallengeMode, soundId: String) -> Unit = { _, _, _ -> },
    onTriggerDelayedAlarm: (delaySeconds: Int, punchTarget: Int, challengeMode: ChallengeMode, soundId: String) -> Unit = { _, _, _, _ -> },
    onCancelDelayedAlarm: () -> Unit = {},
    onToggleDevTier: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var currentTimeStr by remember { mutableStateOf("") }
    var currentSecondsStr by remember { mutableStateOf("00") }
    var currentDateStr by remember { mutableStateOf("") }
    var isTestSheetOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var readinessRefreshTick by remember { mutableIntStateOf(0) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { readinessRefreshTick++ }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { readinessRefreshTick++ }

    val hasCamera = remember(readinessRefreshTick, isTestSheetOpen) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val hasNotifications = remember(readinessRefreshTick, isTestSheetOpen) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val hasExactAlarm = remember(readinessRefreshTick, isTestSheetOpen) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        } else true
    }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val secFmt = SimpleDateFormat("ss", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE • MMM dd", Locale.getDefault())
        while (true) {
            val now = System.currentTimeMillis()
            nowMillis = now
            val date = Date(now)
            currentTimeStr = timeFmt.format(date)
            currentSecondsStr = secFmt.format(date)
            currentDateStr = dateFmt.format(date).uppercase(Locale.getDefault())
            delay(1000L)
        }
    }

    val nextAlarm = remember(alarms, nowMillis) {
        alarms.filter { it.enabled }.minByOrNull { findNextTriggerMillis(it, nowMillis) }
            ?: alarms.firstOrNull()
    }
    val nextBoutCountdown = remember(alarms, nowMillis) { computeNextBoutLabel(alarms, nowMillis) }
    val xpInfo = remember(sessions) { MorningProgressLogic.calculateXpAndRank(sessions) }
    val sevenDaySlots = remember(sessions) { MorningProgressLogic.getLastSevenDayCalendar(sessions) }
    val completedDays7 = remember(sevenDaySlots) { sevenDaySlots.count { it.completed } }

    val pulseTransition = rememberInfiniteTransition(label = "liveDot")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaBackground,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNewAlarm,
                containerColor = BoxingRed,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 10.dp),
                modifier = Modifier.testTag("add_alarm_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Alarm")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BoxingRed.copy(alpha = 0.19f),
                                ChampionshipGold.copy(alpha = 0.05f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.80f, size.height * 0.08f),
                            radius = size.width * 0.92f
                        ),
                        radius = size.width * 0.92f,
                        center = Offset(size.width * 0.80f, size.height * 0.08f)
                    )
                    val ringCenter = Offset(size.width * 0.90f, size.height * 0.11f)
                    drawCircle(
                        color = BoxingHairline,
                        radius = size.width * 0.28f,
                        center = ringCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = BoxingHairline.copy(alpha = 0.06f),
                        radius = size.width * 0.48f,
                        center = ringCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. TOP BRAND BAR & UTILITY ACTIONS
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            countdownSeconds != null -> ChampionshipGold
                                            nextAlarm?.enabled == true -> BoxingRed.copy(alpha = dotAlpha)
                                            else -> BoxingSubtle
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "KNOCKOUT",
                                fontFamily = DisplayFontFamily,
                                color = BoxingWhite,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.4.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(BoxingRedSoft)
                                    .border(1.dp, BoxingRed.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "ALARM",
                                    fontFamily = MonoFontFamily,
                                    color = BoxingRed,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (countdownSeconds != null) ChampionshipGoldSoft else ElectricCyanSoft
                                    )
                                    .border(
                                        1.dp,
                                        if (countdownSeconds != null) ChampionshipGold.copy(alpha = 0.7f)
                                        else ElectricCyan.copy(alpha = 0.45f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { isTestSheetOpen = true }
                                    .padding(horizontal = 11.dp, vertical = 8.dp)
                                    .testTag("open_test_alarm_sheet_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = "Test Alarm",
                                        tint = if (countdownSeconds != null) ChampionshipGold else ElectricCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (countdownSeconds != null) "${countdownSeconds}S" else "TEST",
                                        fontFamily = MonoFontFamily,
                                        color = if (countdownSeconds != null) ChampionshipGold else BoxingWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (subscriptionTier == SubscriptionTier.PRO) ChampionshipGoldSoft
                                        else ArenaSurfaceVariant
                                    )
                                    .border(
                                        1.dp,
                                        if (subscriptionTier == SubscriptionTier.PRO) ChampionshipGold.copy(alpha = 0.75f)
                                        else BoxingCardBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(onClick = onToggleDevTier)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("subscription_tier_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = "Subscription Tier",
                                        tint = if (subscriptionTier == SubscriptionTier.PRO) ChampionshipGold else BoxingMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (subscriptionTier == SubscriptionTier.PRO) "PRO" else "FREE",
                                        fontFamily = MonoFontFamily,
                                        color = if (subscriptionTier == SubscriptionTier.PRO) ChampionshipGold else BoxingWhite,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. HERO RINGSIDE CLOCK + LIVE READINESS STRIP
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = currentTimeStr.ifEmpty { "--:--" },
                                fontFamily = DisplayFontFamily,
                                color = BoxingWhite,
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 66.sp,
                                letterSpacing = (-1).sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ":$currentSecondsStr",
                                fontFamily = MonoFontFamily,
                                color = BoxingRed.copy(alpha = 0.9f),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 11.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = currentDateStr,
                                fontFamily = MonoFontFamily,
                                color = BoxingMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp
                            )
                            Text(text = "•", color = BoxingSubtle, fontSize = 11.sp)
                            Text(
                                text = when {
                                    countdownSeconds != null -> "TEST SIREN IN ${countdownSeconds}S"
                                    nextBoutCountdown != null -> nextBoutCountdown
                                    else -> "RINGSIDE STANDBY"
                                },
                                fontFamily = MonoFontFamily,
                                color = when {
                                    countdownSeconds != null -> ChampionshipGold
                                    nextBoutCountdown != null -> BoxingGreen
                                    else -> BoxingMuted
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Live Permission & Reliability Readiness Strip
                        ReadinessStatusStrip(
                            hasCamera = hasCamera,
                            hasExactAlarm = hasExactAlarm,
                            hasNotifications = hasNotifications,
                            onFixCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                            onFixNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onFixExactAlarm = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        )
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick 5-second camera calibration + Shield inventory pill row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ElectricCyanSoft)
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenCalibration)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("home_calibration_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Videocam, contentDescription = "Calibrate", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (calibrationProfile.isCalibrated) {
                                        "${calibrationProfile.sensitivityTier.displayName.uppercase()} • CALIBRATED ✓"
                                    } else {
                                        "CALIBRATE PUNCH SENSOR (5S)"
                                    },
                                    fontFamily = MonoFontFamily,
                                    color = ElectricCyan,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            if (shieldState.availableShields > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ChampionshipGoldSoft)
                                        .border(1.dp, ChampionshipGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenMorningProgress)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = "Shields", tint = ChampionshipGold, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${shieldState.availableShields}", fontFamily = MonoFontFamily, color = ChampionshipGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 2B. ACTIVE GRACE COUNTDOWN & 10-MIN AWAKE RE-CHECK BANNERS
                if (activeGraceState != null && activeGraceState.isActive) {
                    item {
                        GraceCountdownBanner(
                            graceState = activeGraceState,
                            nowMillis = nowMillis,
                            availableShields = shieldState.availableShields,
                            onResumeChallenge = { onResumeGrace(activeGraceState) },
                            onUseShield = onUseShieldForGrace,
                            onForfeitNow = onForfeitGrace
                        )
                    }
                }

                if (activeRecheckState != null && (activeRecheckState.isScheduled || activeRecheckState.confirmed)) {
                    item {
                        AwakeRecheckBanner(
                            recheckState = activeRecheckState,
                            nowMillis = nowMillis,
                            onConfirmAwake = onConfirmRecheck,
                            onDismissConfirmed = onDismissConfirmedRecheck
                        )
                    }
                }

                // 3. MAIN EVENT HERO ALARM CARD
                item {
                    if (nextAlarm != null) {
                        val isPushUps = nextAlarm.challengeMode == ChallengeMode.PUSH_UPS
                        val modeAccent = if (isPushUps) ElectricCyan else ChampionshipGold
                        val modeSoft = if (isPushUps) ElectricCyanSoft else ChampionshipGoldSoft

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(ArenaSurfaceElevated, ArenaSurface)
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            if (nextAlarm.enabled) {
                                                if (isPushUps) ElectricCyan.copy(alpha = 0.85f) else BoxingRed.copy(alpha = 0.85f)
                                            } else BoxingCardBorder,
                                            if (nextAlarm.enabled) modeAccent.copy(alpha = 0.35f) else BoxingHairline
                                        )
                                    ),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .drawBehind {
                                    val stripeColor = Color.White.copy(alpha = 0.025f)
                                    for (i in 0..4) {
                                        val sx = size.width * 0.58f + (i * 22.dp.toPx())
                                        drawLine(
                                            color = stripeColor,
                                            start = Offset(sx, 0f),
                                            end = Offset(sx - 48.dp.toPx(), size.height),
                                            strokeWidth = 8.dp.toPx()
                                        )
                                    }
                                }
                                .clickable { onEditAlarm(nextAlarm) }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (nextAlarm.enabled) BoxingRedSoft else ArenaSurfaceVariant
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Alarm,
                                                    contentDescription = null,
                                                    tint = if (nextAlarm.enabled) BoxingRed else BoxingMuted,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (nextAlarm.enabled) "NEXT EVENT • ARMED" else "PAUSED",
                                                    fontFamily = MonoFontFamily,
                                                    color = if (nextAlarm.enabled) BoxingRed else BoxingMuted,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ArenaSurfaceVariant)
                                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${nextAlarm.sound.emoji} ${nextAlarm.sound.shortTag}",
                                                fontFamily = MonoFontFamily,
                                                color = BoxingMuted,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = nextAlarm.enabled,
                                        onCheckedChange = { onToggleAlarm(nextAlarm) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = BoxingRed,
                                            uncheckedThumbColor = BoxingMuted,
                                            uncheckedTrackColor = ArenaSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("next_alarm_switch")
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = nextAlarm.displayTitle.uppercase(Locale.getDefault()),
                                    fontFamily = MonoFontFamily,
                                    color = modeAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            text = nextAlarm.formattedTime,
                                            fontFamily = DisplayFontFamily,
                                            color = if (nextAlarm.enabled) BoxingWhite else BoxingMuted,
                                            fontSize = 46.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 48.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${nextAlarm.repeatDaysSummary} • Tap card to edit",
                                            fontFamily = BodyFontFamily,
                                            color = BoxingMuted,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(modeSoft)
                                                .border(1.dp, modeAccent.copy(alpha = 0.4f), RoundedCornerShape(7.dp))
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${if (isPushUps) "💪" else "🥊"} ${nextAlarm.punchTarget} ${nextAlarm.challengeMode.shortLabel}",
                                                fontFamily = MonoFontFamily,
                                                color = modeAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(ArenaSurfaceVariant)
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = nextAlarm.difficulty.displayName.uppercase(),
                                                fontFamily = MonoFontFamily,
                                                color = BoxingWhite,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                if (isPushUps) {
                                                    listOf(ElectricCyan, BoxingRedDark)
                                                } else {
                                                    listOf(BoxingRed, BoxingRedDark, ChampionshipGold)
                                                }
                                            )
                                        )
                                        .clickable { onLaunchFightArena(nextAlarm) }
                                        .testTag("launch_test_arena_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isPushUps) "START PUSH-UP ARENA" else "ENTER SPARRING ARENA",
                                            fontFamily = DisplayFontFamily,
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.6.sp
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(ArenaSurface)
                                .border(1.dp, BoxingCardBorder, RoundedCornerShape(22.dp))
                                .clickable(onClick = onAddNewAlarm)
                                .padding(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = null,
                                    tint = BoxingRed,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "NO BOUTS SCHEDULED",
                                    fontFamily = DisplayFontFamily,
                                    color = BoxingWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tap here or + to schedule your first punch or push-up alarm.",
                                    fontFamily = BodyFontFamily,
                                    color = BoxingMuted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // 4. MORNING MOMENTUM + REAL 7-DAY CALENDAR STRIP
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenMorningProgress)
                            .testTag("morning_progress_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BentoMetricColumn(
                                value = "${stats.currentStreak}D",
                                label = "STREAK",
                                accent = BoxingRed,
                                subLabel = "Best ${stats.longestStreak}d",
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                thickness = 1.dp,
                                color = BoxingHairline,
                                modifier = Modifier.fillMaxHeight(0.75f)
                            )
                            BentoMetricColumn(
                                value = "${xpInfo.totalXp}",
                                label = xpInfo.rank.displayName.uppercase(),
                                accent = ChampionshipGold,
                                subLabel = "${xpInfo.rank.badgeEmoji} XP",
                                modifier = Modifier.weight(1f)
                            )
                            VerticalDivider(
                                thickness = 1.dp,
                                color = BoxingHairline,
                                modifier = Modifier.fillMaxHeight(0.75f)
                            )
                            BentoMetricColumn(
                                value = "$completedDays7/7",
                                label = "THIS WEEK",
                                accent = BoxingGreen,
                                subLabel = "${stats.totalPunches} reps",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Real 7-day calendar row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            sevenDaySlots.forEach { slot ->
                                MiniCalendarDayChip(
                                    slot = slot,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { xpInfo.progressToNextRank },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = ChampionshipGold,
                            trackColor = ArenaSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(thickness = 1.dp, color = BoxingHairline)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ArenaSurfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Win your first round before breakfast",
                                fontFamily = BodyFontFamily,
                                color = ChampionshipGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "3-Min Round",
                                    fontFamily = MonoFontFamily,
                                    color = BoxingWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = BoxingWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // 5. SCHEDULED BOUTS HEADER
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SCHEDULED BOUTS",
                            fontFamily = DisplayFontFamily,
                            color = BoxingWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        val armedCount = alarms.count { it.enabled }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (armedCount > 0) BoxingGreenSoft else ArenaSurfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$armedCount / ${alarms.size} ARMED",
                                fontFamily = MonoFontFamily,
                                color = if (armedCount > 0) BoxingGreen else BoxingMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 6. ALARM ROWS WITH LABEL, SOUND, DUPLICATE & DELETE
                items(alarms, key = { it.id }) { alarm ->
                    val isPushUps = alarm.challengeMode == ChallengeMode.PUSH_UPS
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ArenaSurface)
                            .border(
                                1.dp,
                                if (alarm.enabled) {
                                    if (isPushUps) ElectricCyan.copy(alpha = 0.35f) else BoxingCardBorder
                                } else BoxingHairline,
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onEditAlarm(alarm) }
                            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 10.dp)
                            .testTag("alarm_card_${alarm.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !alarm.enabled -> BoxingSubtle
                                                isPushUps -> ElectricCyan
                                                else -> BoxingRed
                                            }
                                        )
                                )
                                Text(
                                    text = alarm.displayTitle,
                                    fontFamily = BodyFontFamily,
                                    color = if (alarm.enabled) BoxingWhite else BoxingMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${alarm.sound.emoji} ${alarm.sound.shortTag}",
                                    fontFamily = MonoFontFamily,
                                    color = BoxingSubtle,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = alarm.formattedTime,
                                fontFamily = DisplayFontFamily,
                                color = if (alarm.enabled) BoxingWhite else BoxingMuted,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 34.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isPushUps) ElectricCyanSoft else ChampionshipGoldSoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${alarm.punchTarget} ${alarm.challengeMode.shortLabel}",
                                        fontFamily = MonoFontFamily,
                                        color = if (isPushUps) ElectricCyan else ChampionshipGold,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (alarm.stakeAmountCents > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(BoxingRedSoft)
                                            .border(1.dp, BoxingRed.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${alarm.formattedStake} STAKE",
                                            fontFamily = MonoFontFamily,
                                            color = BoxingRed,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                MiniWeekDots(
                                    repeatDays = alarm.repeatDays,
                                    enabled = alarm.enabled
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Switch(
                                checked = alarm.enabled,
                                onCheckedChange = { onToggleAlarm(alarm) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = if (isPushUps) ElectricCyan else BoxingRed,
                                    uncheckedThumbColor = BoxingMuted,
                                    uncheckedTrackColor = ArenaSurfaceVariant
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onDuplicateAlarm(alarm) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate Alarm",
                                        tint = BoxingMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAlarm(alarm) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Alarm",
                                        tint = BoxingMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isTestSheetOpen) {
                TestAlarmBottomSheet(
                    sheetState = sheetState,
                    countdownSeconds = countdownSeconds,
                    hasCamera = hasCamera,
                    hasExactAlarm = hasExactAlarm,
                    hasNotifications = hasNotifications,
                    onDismiss = { isTestSheetOpen = false },
                    onTriggerInstantAlarm = { target, mode, soundId ->
                        onTriggerInstantAlarm(target, mode, soundId)
                    },
                    onTriggerDelayedAlarm = { delaySec, target, mode, soundId ->
                        onTriggerDelayedAlarm(delaySec, target, mode, soundId)
                    },
                    onCancelDelayedAlarm = onCancelDelayedAlarm
                )
            }
        }
    }
}

@Composable
private fun ReadinessStatusStrip(
    hasCamera: Boolean,
    hasExactAlarm: Boolean,
    hasNotifications: Boolean,
    onFixCamera: () -> Unit,
    onFixNotifications: () -> Unit,
    onFixExactAlarm: () -> Unit
) {
    val allReady = hasCamera && hasExactAlarm && hasNotifications
    if (allReady) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(BoxingGreenSoft)
                .border(1.dp, BoxingGreen.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = BoxingGreen,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "ALL SYSTEMS ARMED • CAMERA, EXACT ALARM & ALERTS",
                fontFamily = MonoFontFamily,
                color = BoxingGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!hasCamera) {
                ReadinessActionChip(
                    icon = Icons.Default.Videocam,
                    label = "GRANT CAMERA",
                    onClick = onFixCamera,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!hasExactAlarm) {
                ReadinessActionChip(
                    icon = Icons.Default.Shield,
                    label = "EXACT ALARM",
                    onClick = onFixExactAlarm,
                    modifier = Modifier.weight(1f)
                )
            }
            if (!hasNotifications) {
                ReadinessActionChip(
                    icon = Icons.Default.NotificationsActive,
                    label = "ALERTS",
                    onClick = onFixNotifications,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ReadinessActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(ChampionshipGoldSoft)
            .border(1.dp, ChampionshipGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = ChampionshipGold,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            color = ChampionshipGold,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniCalendarDayChip(
    slot: DayCompletionSlot,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    slot.completed -> BoxingGreenSoft
                    slot.abortedOnly -> ChampionshipGoldSoft
                    else -> ArenaSurfaceVariant
                }
            )
            .border(
                width = if (slot.isToday) 1.5.dp else 1.dp,
                color = when {
                    slot.completed -> BoxingGreen.copy(alpha = 0.7f)
                    slot.isToday -> ChampionshipGold
                    slot.abortedOnly -> ChampionshipGold.copy(alpha = 0.45f)
                    else -> BoxingHairline
                },
                shape = RoundedCornerShape(9.dp)
            )
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = slot.dayInitial,
            fontFamily = MonoFontFamily,
            color = if (slot.isToday) ChampionshipGold else BoxingSubtle,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        if (slot.completed) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Completed",
                tint = BoxingGreen,
                modifier = Modifier.size(12.dp)
            )
        } else {
            Text(
                text = slot.dayNumber,
                fontFamily = MonoFontFamily,
                color = if (slot.abortedOnly) ChampionshipGold else BoxingMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun BentoMetricColumn(
    value: String,
    label: String,
    accent: Color,
    subLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            color = BoxingMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = DisplayFontFamily,
            color = accent,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 27.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subLabel,
            fontFamily = BodyFontFamily,
            color = BoxingMuted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun MiniWeekDots(
    repeatDays: Set<Int>,
    enabled: Boolean
) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
        for (dayIdx in 1..7) {
            val active = repeatDays.contains(dayIdx)
            Box(
                modifier = Modifier
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            active && enabled -> BoxingRedSoft
                            active -> ArenaSurfaceVariant
                            else -> Color.Transparent
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = when {
                            active && enabled -> BoxingRed.copy(alpha = 0.7f)
                            active -> BoxingSubtle
                            else -> BoxingHairline
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letters[dayIdx - 1],
                    fontFamily = MonoFontFamily,
                    color = when {
                        active && enabled -> BoxingWhite
                        active -> BoxingMuted
                        else -> BoxingSubtle
                    },
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun computeNextBoutLabel(alarms: List<Alarm>, nowMillis: Long): String? {
    val enabledAlarms = alarms.filter { it.enabled }
    if (enabledAlarms.isEmpty()) return null

    var earliestDeltaMs: Long? = null
    for (alarm in enabledAlarms) {
        val candidate = findNextTriggerMillis(alarm, nowMillis)
        val delta = candidate - nowMillis
        if (delta >= 0 && (earliestDeltaMs == null || delta < earliestDeltaMs)) {
            earliestDeltaMs = delta
        }
    }
    val deltaMs = earliestDeltaMs ?: return null
    val totalMinutes = (deltaMs / 60_000L).toInt()
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        totalMinutes <= 0 -> "NEXT BOUT IN <1M"
        hours == 0 -> "NEXT BOUT IN ${mins}M"
        else -> "NEXT BOUT IN ${hours}H ${mins}M"
    }
}

private fun findNextTriggerMillis(alarm: Alarm, nowMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, alarm.hour)
        set(Calendar.MINUTE, alarm.minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (alarm.repeatDays.isEmpty()) {
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
    for (offset in 0..7) {
        val testCal = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, offset)
        }
        val calDay = testCal.get(Calendar.DAY_OF_WEEK)
        val dayNum = if (calDay == Calendar.SUNDAY) 7 else calDay - 1
        if (alarm.repeatDays.contains(dayNum) && testCal.timeInMillis > nowMillis) {
            return testCal.timeInMillis
        }
    }
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return cal.timeInMillis
}
