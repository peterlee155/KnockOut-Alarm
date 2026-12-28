package com.aistudio.knockoutalarm.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.domain.BuddyShareRenderer
import com.aistudio.knockoutalarm.domain.MorningProgressLogic
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.UserStats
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
import com.example.ui.theme.BoxingWhite
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ChampionshipGoldSoft
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VictoryScreen(
    session: AlarmSession?,
    stats: UserStats,
    sessions: List<AlarmSession> = emptyList(),
    protectedStakeDollars: Int = 0,
    onDone: () -> Unit,
    onViewStats: () -> Unit,
    onOpenMorningProgress: () -> Unit = onDone,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val totalPunches = session?.completedPunches ?: 30
    val durationText = session?.formattedDuration ?: "00:38"
    val cadenceText = "%.2f /s".format(session?.averageCadence ?: 0.79f)
    val leftPunches = session?.leftPunches ?: 15
    val rightPunches = session?.rightPunches ?: 15
    val wasAborted = session?.emergencyStopped == true
    val isPushUps = session?.challengeMode == ChallengeMode.PUSH_UPS

    val totalStrikes = (leftPunches + rightPunches).coerceAtLeast(1)
    val leftWeight = (leftPunches.toFloat() / totalStrikes).coerceIn(0.08f, 0.92f)

    // Determine honest XP earned from this session
    val priorCompletedToday = remember(sessions, session) {
        if (session == null) false
        else {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val sessionDay = fmt.format(Date(session.completedAt))
            sessions.any {
                it.id != session.id &&
                    !it.emergencyStopped &&
                    it.completedPunches >= it.targetPunches &&
                    fmt.format(Date(it.completedAt)) == sessionDay
            }
        }
    }
    val xpInfo = remember(sessions) { MorningProgressLogic.calculateXpAndRank(sessions) }

    var appeared by remember { mutableStateOf(false) }
    val sparkProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appeared = true
        if (!wasAborted) {
            sparkProgress.animateTo(1f, tween(950, easing = LinearEasing))
        }
    }
    val badgeScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.70f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "badgeScale"
    )

    val heroAccent = when {
        wasAborted -> ChampionshipGold
        isPushUps -> ElectricCyan
        else -> BoxingRed
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaBackground)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(heroAccent.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.20f),
                        radius = size.width * 0.75f
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width / 2f, size.height * 0.20f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        // Celebration Spark Burst Canvas
        if (!wasAborted && sparkProgress.value > 0f && sparkProgress.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.21f
                val p = sparkProgress.value
                val colors = listOf(ChampionshipGold, BoxingRed, ElectricCyan, BoxingGreen)
                for (i in 0 until 20) {
                    val angle = Math.toRadians(i * 18.0 + 7.0)
                    val dist = (45.dp.toPx() + (i % 4) * 18.dp.toPx()) + p * 150.dp.toPx()
                    val sx = cx + (cos(angle) * dist).toFloat()
                    val sy = cy + (sin(angle) * dist).toFloat() + (p * p * 42.dp.toPx())
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                        radius = (4.5f - p * 2.5f).dp.toPx().coerceAtLeast(1.dp.toPx()),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Starburst Badge
            Box(
                modifier = Modifier.size(134.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val innerR = 50.dp.toPx()
                    val outerR = 64.dp.toPx()
                    for (i in 0 until 16) {
                        val angleRad = Math.toRadians(i * 22.5)
                        val r2 = if (i % 2 == 0) outerR else innerR + 7.dp.toPx()
                        drawLine(
                            color = heroAccent.copy(alpha = if (i % 2 == 0) 0.7f else 0.3f),
                            start = Offset(cx + (innerR * cos(angleRad)).toFloat(), cy + (innerR * sin(angleRad)).toFloat()),
                            end = Offset(cx + (r2 * cos(angleRad)).toFloat(), cy + (r2 * sin(angleRad)).toFloat()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(94.dp)
                        .scale(badgeScale)
                        .clip(CircleShape)
                        .background(
                            when {
                                wasAborted -> ChampionshipGoldSoft
                                isPushUps -> ElectricCyanSoft
                                else -> BoxingRedSoft
                            }
                        )
                        .border(2.dp, heroAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (wasAborted) "🛑" else if (isPushUps) "💪" else "🥊", fontSize = 42.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (wasAborted) "EMERGENCY ABORT" else "KNOCKOUT!",
                fontFamily = DisplayFontFamily,
                color = heroAccent,
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.6.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (wasAborted) "Alarm silenced via emergency bypass"
                else "Win your first round before breakfast.",
                fontFamily = BodyFontFamily,
                color = BoxingWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Honest Daily XP Pill
            val (xpText, xpColor, xpBg) = when {
                wasAborted -> Triple("0 XP • EMERGENCY BYPASS", ChampionshipGold, ChampionshipGoldSoft)
                priorCompletedToday -> Triple("0 EXTRA XP • DAILY CAP REACHED (${xpInfo.rank.displayName.uppercase()})", ElectricCyan, ElectricCyanSoft)
                else -> Triple("+100 XP EARNED • ${xpInfo.rank.badgeEmoji} ${xpInfo.rank.displayName.uppercase()}", BoxingGreen, BoxingGreenSoft)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(xpBg)
                    .border(1.dp, xpColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = xpText,
                    fontFamily = MonoFontFamily,
                    color = xpColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // OFFICIAL JUDGE'S BOUT SCORECARD
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(ArenaSurfaceElevated, ArenaSurface)))
                    .border(1.dp, BoxingCardBorder, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BOUT SCORECARD", fontFamily = MonoFontFamily, color = ChampionshipGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(if (wasAborted) "BYPASS" else "OFFICIAL KO", fontFamily = MonoFontFamily, color = heroAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(thickness = 1.dp, color = BoxingHairline)

                Column(modifier = Modifier.padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ScorecardTile(
                            icon = Icons.Default.FitnessCenter,
                            title = if (isPushUps) "PUSH-UPS" else "PUNCHES",
                            value = "$totalPunches",
                            tint = if (isPushUps) ElectricCyan else ChampionshipGold,
                            modifier = Modifier.weight(1f)
                        )
                        ScorecardTile(
                            icon = Icons.Default.Timer,
                            title = "DURATION",
                            value = durationText,
                            tint = BoxingWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ScorecardTile(
                            icon = Icons.Default.Speed,
                            title = "CADENCE",
                            value = cadenceText,
                            tint = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        ScorecardTile(
                            icon = Icons.Default.LocalFireDepartment,
                            title = "STREAK",
                            value = "${stats.currentStreak} DAYS",
                            tint = BoxingRed,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isPushUps) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ArenaSurfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "💪 PUSH-UP CHALLENGE • FULL LOCKOUT REPS",
                                fontFamily = MonoFontFamily,
                                color = ElectricCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("LEFT JABS: $leftPunches", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("RIGHT CROSSES: $rightPunches", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(ArenaSurfaceVariant),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(modifier = Modifier.weight(leftWeight).fillMaxHeight().background(ElectricCyan))
                            Box(modifier = Modifier.weight(1f - leftWeight).fillMaxHeight().background(BoxingRed))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(BoxingRed, BoxingRedDark)))
                    .clickable(onClick = onOpenMorningProgress)
                    .testTag("victory_open_progress_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OPTIONAL 3-MIN ROUND & PROGRESS 🥊",
                    fontFamily = DisplayFontFamily,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    BuddyShareRenderer.shareProofCard(
                        context = context,
                        stats = stats,
                        session = session,
                        protectedStakeDollars = if (wasAborted) 0 else protectedStakeDollars,
                        awakeVerified = false
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("victory_share_proof_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("SHARE PROOF TO BUDDY", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("victory_done_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingWhite),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("FINISH TO HOME", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onViewStats,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("VIEW FIGHT HISTORY", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ScorecardTile(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(ArenaSurfaceVariant)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}
