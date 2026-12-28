package com.aistudio.knockoutalarm.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.knockoutalarm.audio.AlarmAudioEngine
import com.aistudio.knockoutalarm.domain.AchievementBadge
import com.aistudio.knockoutalarm.domain.BuddyShareRenderer
import com.aistudio.knockoutalarm.domain.FighterRank
import com.aistudio.knockoutalarm.domain.MorningProgressLogic
import com.aistudio.knockoutalarm.domain.OptionalRoundState
import com.aistudio.knockoutalarm.domain.PracticeFocus
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ShieldState
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeStatus
import com.aistudio.knockoutalarm.model.UserStats
import com.aistudio.knockoutalarm.ui.components.StakeLedgerCard
import com.aistudio.knockoutalarm.ui.components.StreakShieldsCard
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorningProgressScreen(
    stats: UserStats,
    sessions: List<AlarmSession>,
    shieldState: ShieldState = ShieldState(),
    stakeLedger: List<StakeLedgerEntry> = emptyList(),
    ledgerDisclosure: String = "Local pledge tracker — no real card is charged without connecting a payment backend.",
    awakeVerified: Boolean = false,
    onMarkStakeSettled: (Long) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val xpInfo = remember(sessions) { MorningProgressLogic.calculateXpAndRank(sessions) }
    val sevenDaySummary = remember(sessions) { MorningProgressLogic.calculateSevenDaySummary(sessions) }
    val calendarSlots = remember(sessions) { MorningProgressLogic.getLastSevenDayCalendar(sessions) }
    val achievements = remember(sessions, stats) {
        MorningProgressLogic.computeAchievements(sessions, stats.currentStreak, stats.longestStreak)
    }
    val todayFocus = remember { PracticeFocus.getFocusForDate() }

    // Optional 3-Minute Round state (preserved across orientation changes)
    var isTimerRunning by rememberSaveable { mutableStateOf(false) }
    var totalRemainingSeconds by rememberSaveable { mutableIntStateOf(180) }
    var roundAudioEnabled by rememberSaveable { mutableStateOf(true) }
    var isPushUpFinisher by rememberSaveable { mutableStateOf(false) }

    val chimeEngine = remember { AlarmAudioEngine(context) }
    val vibrator = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun buzzShort(ms: Long = 80L) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                isTimerRunning = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            isTimerRunning = false
            chimeEngine.release()
        }
    }

    var lastPhaseIsWork by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning && totalRemainingSeconds > 0) {
            delay(1000L)
            if (isTimerRunning && totalRemainingSeconds > 0) {
                totalRemainingSeconds--
                val nextState = OptionalRoundState(isRunning = true, totalRemainingSeconds = totalRemainingSeconds)
                val nowWork = nextState.isShadowboxingPhase
                if (totalRemainingSeconds == 0) {
                    if (roundAudioEnabled) chimeEngine.playKnockoutBell()
                    buzzShort(180L)
                    isTimerRunning = false
                } else if (lastPhaseIsWork != null && lastPhaseIsWork != nowWork) {
                    if (roundAudioEnabled) chimeEngine.playRoundTransitionChime(nowWork)
                    buzzShort(90L)
                }
                lastPhaseIsWork = nowWork
            }
        }
    }

    val roundState = remember(totalRemainingSeconds, isTimerRunning) {
        OptionalRoundState(
            isRunning = isTimerRunning,
            totalRemainingSeconds = totalRemainingSeconds,
            isCompleted = totalRemainingSeconds == 0
        )
    }

    val animatedXpProgress by animateFloatAsState(
        targetValue = xpInfo.progressToNextRank,
        animationSpec = tween(500),
        label = "xpProgress"
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaBackground,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "MORNING PROGRESS",
                        fontFamily = DisplayFontFamily,
                        color = BoxingWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BoxingWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ArenaBackground)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. HERO BANNER
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(ArenaSurfaceElevated, ArenaSurface)))
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(BoxingRed.copy(alpha = 0.7f), ChampionshipGold.copy(alpha = 0.4f))),
                            RoundedCornerShape(22.dp)
                        )
                        .drawBehind {
                            val stripeColor = Color.White.copy(alpha = 0.03f)
                            for (i in 0..5) {
                                val startX = size.width * 0.55f + (i * 22.dp.toPx())
                                drawLine(
                                    color = stripeColor,
                                    start = Offset(startX, 0f),
                                    end = Offset(startX - 55.dp.toPx(), size.height),
                                    strokeWidth = 8.dp.toPx()
                                )
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(BoxingRed.copy(alpha = 0.22f), Color.Transparent),
                                    center = Offset(size.width * 0.9f, size.height * 0.15f),
                                    radius = size.width * 0.65f
                                ),
                                radius = size.width * 0.65f,
                                center = Offset(size.width * 0.9f, size.height * 0.15f)
                            )
                        }
                        .padding(20.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BoxingRed)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("DAILY ROUTINE", fontFamily = MonoFontFamily, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "WIN YOUR FIRST ROUND BEFORE BREAKFAST.",
                            fontFamily = DisplayFontFamily,
                            color = BoxingWhite,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 30.sp,
                            letterSpacing = 0.4.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("1. Wake Up", "2. Rep Set", "3. 3m Round", "4. Return").forEach { step ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(ArenaSurfaceVariant.copy(alpha = 0.85f))
                                        .border(1.dp, BoxingHairline, RoundedCornerShape(7.dp))
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(step, fontFamily = MonoFontFamily, color = BoxingWhite.copy(alpha = 0.88f), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // 2. 4-NODE RANK BELT LADDER
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ChampionshipGoldSoft)
                                    .border(1.dp, ChampionshipGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = xpInfo.rank.badgeEmoji, fontSize = 24.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(xpInfo.rank.displayName.uppercase(), fontFamily = DisplayFontFamily, color = ChampionshipGold, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text(xpInfo.rank.description, fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 12.sp)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${xpInfo.totalXp} XP", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text("${xpInfo.distinctCompletedDays} DAYS WON", fontFamily = MonoFontFamily, color = BoxingGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    RankBeltLadder(totalXp = xpInfo.totalXp, currentRank = xpInfo.rank)
                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { animatedXpProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = ChampionshipGold,
                        trackColor = ArenaSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ArenaSurfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "100 XP per distinct completed local day. Repeat same-day alarms & emergency stops grant 0 XP.",
                            fontFamily = BodyFontFamily,
                            color = BoxingMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // 3. REAL LAST 7 CALENDAR DAYS SUMMARY
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SEVEN-DAY SUMMARY", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("LAST 7 DAYS", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            calendarSlots.forEach { slot ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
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
                                                slot.abortedOnly -> ChampionshipGold.copy(alpha = 0.5f)
                                                else -> BoxingHairline
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = slot.dayInitial,
                                        fontFamily = MonoFontFamily,
                                        color = if (slot.isToday) ChampionshipGold else BoxingSubtle,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    if (slot.completed) {
                                        Icon(Icons.Default.Check, contentDescription = "Completed", tint = BoxingGreen, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text(
                                            text = slot.dayNumber,
                                            fontFamily = MonoFontFamily,
                                            color = if (slot.abortedOnly) ChampionshipGold else BoxingMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = BoxingHairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SummaryMetric("${sevenDaySummary.completedMorningsOutOfSeven} / 7", "Mornings Won", ChampionshipGold, Modifier.weight(1f))
                        VerticalDivider(thickness = 1.dp, color = BoxingHairline, modifier = Modifier.fillMaxHeight(0.75f))
                        SummaryMetric("${sevenDaySummary.confirmedPunches}", "Verified Reps", BoxingWhite, Modifier.weight(1f))
                        VerticalDivider(thickness = 1.dp, color = BoxingHairline, modifier = Modifier.fillMaxHeight(0.75f))
                        val min = sevenDaySummary.validatedDurationSeconds / 60
                        val sec = sevenDaySummary.validatedDurationSeconds % 60
                        SummaryMetric("${min}m ${sec}s", "Active Time", ElectricCyan, Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ArenaSurfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(sevenDaySummary.encouragingMessage, fontFamily = BodyFontFamily, color = BoxingWhite.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // 4. ACHIEVEMENTS & MILESTONES SHELF (6 local verified badges)
            item {
                val unlockedCount = achievements.count { it.unlocked }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MILESTONE BADGES", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (unlockedCount > 0) ChampionshipGoldSoft else ArenaSurfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("$unlockedCount / ${achievements.size} UNLOCKED", fontFamily = MonoFontFamily, color = if (unlockedCount > 0) ChampionshipGold else BoxingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val rows = achievements.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowBadges ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowBadges.forEach { badge ->
                                    AchievementTile(badge = badge, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 5. DAILY PRACTICE FOCUS
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                ) {
                    Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(BoxingRed))
                    Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = BoxingRed, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("TODAY'S PRACTICE FOCUS", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ArenaSurfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("DAY ${todayFocus.dayNumber} / 7", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(todayFocus.title, fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(todayFocus.prompt, fontFamily = BodyFontFamily, color = BoxingWhite.copy(alpha = 0.9f), fontSize = 14.sp, lineHeight = 20.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ChampionshipGoldSoft)
                                .border(1.dp, ChampionshipGold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text("COACH TIP: ${todayFocus.tip}", fontFamily = BodyFontFamily, color = ChampionshipGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 17.sp)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Supported straight-punch routine only (Jabs & Crosses). Hooks, slips, and rolls are not detected.", fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 10.sp)
                    }
                }
            }

            // 6. OPTIONAL 3-MINUTE ROUND (with interval bell chime + Shadowbox / Push-Up Finisher toggle)
            item {
                val workColor = if (isPushUpFinisher) ElectricCyan else BoxingRed
                val phaseColor by animateColorAsState(
                    targetValue = if (roundState.isCompleted) ChampionshipGold
                    else if (roundState.isShadowboxingPhase) workColor
                    else BoxingGreen,
                    animationSpec = tween(300),
                    label = "phaseColor"
                )
                val phaseFraction = if (roundState.isCompleted) 0f else roundState.phaseRemainingSeconds / 30f
                val animatedSweep by animateFloatAsState(
                    targetValue = phaseFraction * 360f,
                    animationSpec = tween(350),
                    label = "timerSweep"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(ArenaSurfaceElevated, ArenaSurface)))
                        .border(1.dp, phaseColor.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("OPTIONAL 3-MIN ROUND", fontFamily = DisplayFontFamily, color = ChampionshipGold, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("3 × (30s work / 30s rest)", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp)
                        }
                        IconButton(
                            onClick = { roundAudioEnabled = !roundAudioEnabled },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(if (roundAudioEnabled) ChampionshipGoldSoft else ArenaSurfaceVariant)
                        ) {
                            Icon(
                                imageVector = if (roundAudioEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = if (roundAudioEnabled) "Mute Round Chime" else "Enable Round Chime",
                                tint = if (roundAudioEnabled) ChampionshipGold else BoxingMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Work Drill Style Pill Switcher
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to "🥊 SHADOWBOX", true to "💪 PUSH-UP FINISHER").forEach { (isPush, label) ->
                            val selected = isPushUpFinisher == isPush
                            val chipAccent = if (isPush) ElectricCyan else BoxingRed
                            val chipSoft = if (isPush) ElectricCyanSoft else BoxingRedSoft
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) chipSoft else ArenaSurfaceVariant)
                                    .border(1.dp, if (selected) chipAccent else BoxingHairline, RoundedCornerShape(10.dp))
                                    .clickable { isPushUpFinisher = isPush },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontFamily = MonoFontFamily, color = if (selected) BoxingWhite else BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (cycle in 1..3) {
                            val isActiveCycle = !roundState.isCompleted && roundState.currentCycle == cycle
                            val isDoneCycle = roundState.isCompleted || roundState.currentCycle > cycle
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isActiveCycle -> phaseColor.copy(alpha = 0.25f)
                                            isDoneCycle -> BoxingGreenSoft
                                            else -> ArenaSurfaceVariant
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isActiveCycle -> phaseColor
                                            isDoneCycle -> BoxingGreen.copy(alpha = 0.5f)
                                            else -> BoxingHairline
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "ROUND $cycle",
                                    fontFamily = MonoFontFamily,
                                    color = when {
                                        isActiveCycle -> BoxingWhite
                                        isDoneCycle -> BoxingGreen
                                        else -> BoxingMuted
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(modifier = Modifier.size(198.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val outerStroke = 4.dp.toPx()
                            val outerInset = outerStroke / 2f
                            val outerSize = Size(size.width - outerStroke, size.height - outerStroke)
                            for (seg in 0..2) {
                                val cycleNum = seg + 1
                                val start = -90f + seg * 120f + 5f
                                val segColor = when {
                                    roundState.isCompleted || roundState.currentCycle > cycleNum -> BoxingGreen
                                    roundState.currentCycle == cycleNum -> phaseColor
                                    else -> ArenaSurfaceVariant
                                }
                                drawArc(
                                    color = segColor,
                                    startAngle = start,
                                    sweepAngle = 110f,
                                    useCenter = false,
                                    topLeft = Offset(outerInset, outerInset),
                                    size = outerSize,
                                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                                )
                            }

                            val innerPadding = 16.dp.toPx()
                            val strokeWidth = 11.dp.toPx()
                            val arcSize = Size(size.width - (innerPadding * 2) - strokeWidth, size.height - (innerPadding * 2) - strokeWidth)
                            val topLeft = Offset(innerPadding + strokeWidth / 2f, innerPadding + strokeWidth / 2f)

                            drawArc(color = ArenaSurfaceVariant, startAngle = -90f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
                            drawArc(color = phaseColor, startAngle = -90f, sweepAngle = animatedSweep, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (roundState.isCompleted) "DONE" else "${roundState.phaseRemainingSeconds}s",
                                fontFamily = DisplayFontFamily,
                                color = BoxingWhite,
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 52.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(phaseColor.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = when {
                                        roundState.isCompleted -> "ROUND COMPLETE"
                                        roundState.isShadowboxingPhase && isPushUpFinisher -> "PUSH-UPS"
                                        roundState.isShadowboxingPhase -> "SHADOWBOX"
                                        else -> "REST"
                                    },
                                    fontFamily = MonoFontFamily,
                                    color = phaseColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TOTAL REMAINING ${roundState.totalRemainingSeconds / 60}:${(roundState.totalRemainingSeconds % 60).toString().padStart(2, '0')}",
                        fontFamily = MonoFontFamily,
                        color = BoxingMuted,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                if (totalRemainingSeconds == 0) {
                                    totalRemainingSeconds = 180
                                    lastPhaseIsWork = true
                                    if (roundAudioEnabled) chimeEngine.playRoundTransitionChime(true)
                                    isTimerRunning = true
                                } else {
                                    val next = !isTimerRunning
                                    if (next && totalRemainingSeconds == 180) {
                                        lastPhaseIsWork = true
                                        if (roundAudioEnabled) chimeEngine.playRoundTransitionChime(true)
                                    }
                                    isTimerRunning = next
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = if (isTimerRunning) ArenaSurfaceVariant else workColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("optional_round_toggle_button")
                        ) {
                            Icon(imageVector = if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isTimerRunning -> "PAUSE"
                                    totalRemainingSeconds == 0 -> "RESTART"
                                    totalRemainingSeconds < 180 -> "RESUME"
                                    else -> "START ROUND"
                                },
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                isTimerRunning = false
                                totalRemainingSeconds = 180
                                lastPhaseIsWork = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingWhite),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RESET", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Optional movement round to wake your body. Alarm is already stopped. Does not change rep counts, XP or streaks.",
                        fontFamily = BodyFontFamily,
                        color = BoxingMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }

            // 7. EARNABLE STREAK FREEZE SHIELDS
            item {
                StreakShieldsCard(shieldState = shieldState)
            }

            // 8. ACCOUNTABILITY STAKE LEDGER & BUDDY SHARE
            item {
                val protectedDollars = stakeLedger.filter { it.status == StakeStatus.PROTECTED }.sumOf { it.amountCents } / 100
                StakeLedgerCard(
                    entries = stakeLedger,
                    disclosureText = ledgerDisclosure,
                    onMarkSettled = onMarkStakeSettled,
                    onShareProof = {
                        BuddyShareRenderer.shareProofCard(
                            context = context,
                            stats = stats,
                            session = sessions.firstOrNull { !it.emergencyStopped },
                            protectedStakeDollars = protectedDollars,
                            awakeVerified = awakeVerified
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun AchievementTile(
    badge: AchievementBadge,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (badge.unlocked) ChampionshipGoldSoft else ArenaSurfaceVariant.copy(alpha = 0.65f))
            .border(
                1.dp,
                if (badge.unlocked) ChampionshipGold.copy(alpha = 0.55f) else BoxingHairline,
                RoundedCornerShape(12.dp)
            )
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (badge.unlocked) badge.emoji else "🔒",
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = badge.title,
                fontFamily = BodyFontFamily,
                color = if (badge.unlocked) BoxingWhite else BoxingMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = badge.subtitle,
                fontFamily = BodyFontFamily,
                color = if (badge.unlocked) ChampionshipGold.copy(alpha = 0.85f) else BoxingSubtle,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun RankBeltLadder(totalXp: Int, currentRank: FighterRank) {
    val ranks = FighterRank.entries
    Box(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier.fillMaxWidth().height(24.dp).padding(horizontal = 24.dp)
        ) {
            val y = size.height / 2f
            drawLine(color = ArenaSurfaceVariant, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            val unlockedIndex = ranks.indexOfLast { totalXp >= it.minXp }.coerceAtLeast(0)
            if (unlockedIndex > 0) {
                val fraction = unlockedIndex.toFloat() / (ranks.size - 1).coerceAtLeast(1)
                drawLine(color = ChampionshipGold, start = Offset(0f, y), end = Offset(size.width * fraction, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ranks.forEach { tier ->
                val reached = totalXp >= tier.minXp
                val isCurrent = tier == currentRank
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> ChampionshipGold
                                    reached -> ChampionshipGoldSoft
                                    else -> ArenaSurfaceVariant
                                }
                            )
                            .border(width = if (isCurrent) 2.dp else 1.dp, color = if (reached) ChampionshipGold else BoxingHairline, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reached) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = if (isCurrent) Color.Black else ChampionshipGold, modifier = Modifier.size(13.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(tier.displayName.uppercase(), fontFamily = MonoFontFamily, color = if (reached) BoxingWhite else BoxingMuted, fontSize = 9.sp, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    Text("${tier.minXp}", fontFamily = MonoFontFamily, color = if (reached) ChampionshipGold else BoxingSubtle, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(value: String, label: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = DisplayFontFamily, color = valueColor, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 11.sp)
    }
}
