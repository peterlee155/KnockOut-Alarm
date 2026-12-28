package com.aistudio.knockoutalarm.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.domain.MorningProgressLogic
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.UserStats
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingCardBorder
import com.example.ui.theme.BoxingGreen
import com.example.ui.theme.BoxingGreenSoft
import com.example.ui.theme.BoxingHairline
import com.example.ui.theme.BoxingMuted
import com.example.ui.theme.BoxingRed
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

private enum class SessionFilter(val label: String) {
    ALL("ALL"),
    PUNCHES("PUNCHES"),
    PUSH_UPS("PUSH-UPS"),
    BYPASS("BYPASS")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    stats: UserStats,
    sessions: List<AlarmSession>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(SessionFilter.ALL) }

    val filteredSessions = remember(sessions, selectedFilter) {
        when (selectedFilter) {
            SessionFilter.ALL -> sessions
            SessionFilter.PUNCHES -> sessions.filter { it.challengeMode == ChallengeMode.PUNCHES && !it.emergencyStopped }
            SessionFilter.PUSH_UPS -> sessions.filter { it.challengeMode == ChallengeMode.PUSH_UPS && !it.emergencyStopped }
            SessionFilter.BYPASS -> sessions.filter { it.emergencyStopped }
        }
    }

    val winRatePercent = remember(sessions) {
        if (sessions.isEmpty()) 0
        else ((sessions.count { !it.emergencyStopped } * 100f) / sessions.size).toInt()
    }
    val avgCadence = remember(sessions) {
        val valid = sessions.filter { !it.emergencyStopped }
        if (valid.isEmpty()) 0f else valid.map { it.averageCadence }.average().toFloat()
    }
    val recentSessions = remember(filteredSessions) {
        filteredSessions.take(7).reversed()
    }
    val bests = remember(sessions) {
        MorningProgressLogic.computePersonalBests(sessions)
    }
    val hasPushUpSessions = bests.totalPushUpReps > 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaBackground,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "FIGHT RECORD & STATS",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 2x2 BENTO KPI GRID
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoKpiTile(
                            icon = Icons.Default.LocalFireDepartment,
                            label = "STREAK",
                            value = "${stats.currentStreak} DAYS",
                            subText = "Best: ${stats.longestStreak} days",
                            iconBg = BoxingRedSoft,
                            iconTint = BoxingRed,
                            valueColor = BoxingWhite,
                            modifier = Modifier.weight(1f)
                        )
                        BentoKpiTile(
                            icon = Icons.Default.FitnessCenter,
                            label = if (hasPushUpSessions) "TOTAL REPS" else "PUNCHES",
                            value = "${stats.totalPunches}",
                            subText = "${stats.successfulWakeups} bouts won",
                            iconBg = ChampionshipGoldSoft,
                            iconTint = ChampionshipGold,
                            valueColor = BoxingWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BentoKpiTile(
                            icon = Icons.Default.EmojiEvents,
                            label = "WIN RATE",
                            value = "$winRatePercent%",
                            subText = "${sessions.count { !it.emergencyStopped }}/${sessions.size} KO",
                            iconBg = ChampionshipGoldSoft,
                            iconTint = ChampionshipGold,
                            valueColor = ChampionshipGold,
                            modifier = Modifier.weight(1f)
                        )
                        BentoKpiTile(
                            icon = Icons.Default.Speed,
                            label = "AVG PACE",
                            value = "%.2f/s".format(avgCadence),
                            subText = "Peak %.2f/s".format(bests.peakCadence),
                            iconBg = ElectricCyanSoft,
                            iconTint = ElectricCyan,
                            valueColor = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. PERSONAL BESTS & MODE SPLIT CARD
            if (bests.validWins > 0) {
                item {
                    val totalBoth = (bests.totalPunchReps + bests.totalPushUpReps).coerceAtLeast(1)
                    val punchShare = (bests.totalPunchReps.toFloat() / totalBoth).coerceIn(0.06f, 0.94f)
                    val fastestSec = bests.fastestValidMs?.let { it / 1000L }
                    val fastestLabel = fastestSec?.let { "%02d:%02d".format(it / 60, it % 60) } ?: "--:--"

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                            .padding(16.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("TRAINING SPLIT & BESTS", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("FASTEST $fastestLabel", fontFamily = MonoFontFamily, color = ChampionshipGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🥊 PUNCHES: ${bests.totalPunchReps}", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("💪 PUSH-UPS: ${bests.totalPushUpReps}", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)).background(ArenaSurfaceVariant),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (bests.totalPunchReps > 0) {
                                Box(modifier = Modifier.weight(punchShare).fillMaxHeight().background(BoxingRed))
                            }
                            if (bests.totalPushUpReps > 0) {
                                Box(modifier = Modifier.weight(1f - punchShare).fillMaxHeight().background(ElectricCyan))
                            }
                        }
                    }
                }
            }

            // 3. FILTER CHIPS
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SessionFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        val accent = when (filter) {
                            SessionFilter.PUSH_UPS -> ElectricCyan
                            SessionFilter.BYPASS -> ChampionshipGold
                            else -> BoxingRed
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.2f) else ArenaSurfaceVariant)
                                .border(1.dp, if (isSelected) accent else BoxingHairline, RoundedCornerShape(10.dp))
                                .clickable { selectedFilter = filter }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filter.label,
                                fontFamily = MonoFontFamily,
                                color = if (isSelected) BoxingWhite else BoxingMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }
            }

            // 4. COLOR-CODED VOLUME CHART
            if (recentSessions.isNotEmpty()) {
                item {
                    PunchVolumeBarChartCard(recentSessions = recentSessions)
                }
            }

            // 5. BOUT HISTORY HEADER
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("BOUT HISTORY", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ArenaSurfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("${filteredSessions.size} SHOWN", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (filteredSessions.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(20.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(ChampionshipGoldSoft)
                                .border(1.dp, ChampionshipGold.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (sessions.isEmpty()) "NO RECORDED BOUTS YET" else "NO MATCHING BOUTS",
                            fontFamily = DisplayFontFamily,
                            color = BoxingWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (sessions.isEmpty()) "Complete your first morning alarm fight or run a test alarm from the Alarms tab to log your record."
                            else "Try switching the filter chip above to view your other recorded sessions.",
                            fontFamily = BodyFontFamily,
                            color = BoxingMuted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                items(filteredSessions, key = { it.id }) { s ->
                    val dateStr = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(s.completedAt))
                    val isPushUps = s.challengeMode == ChallengeMode.PUSH_UPS
                    val totalStrikes = (s.leftPunches + s.rightPunches).coerceAtLeast(1)
                    val leftWeight = (s.leftPunches.toFloat() / totalStrikes).coerceIn(0.08f, 0.92f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (s.emergencyStopped) ChampionshipGoldSoft else if (isPushUps) ElectricCyanSoft else BoxingGreenSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (s.emergencyStopped) Icons.Default.Warning else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (s.emergencyStopped) ChampionshipGold else if (isPushUps) ElectricCyan else BoxingGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = when {
                                            s.emergencyStopped -> "Aborted (${s.completedPunches}/${s.targetPunches})"
                                            isPushUps -> "KO Victory • ${s.completedPunches} Push-Ups"
                                            else -> "KO Victory • ${s.completedPunches} Punches"
                                        },
                                        fontFamily = BodyFontFamily,
                                        color = BoxingWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(dateStr, fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 11.sp)
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(s.formattedDuration, fontFamily = DisplayFontFamily, color = ChampionshipGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text("%.2f /s".format(s.averageCadence), fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isPushUps) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ArenaSurfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("💪 PUSH-UPS • TARGET ${s.targetPunches}", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("FULL LOCKOUT", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("L JAB ${s.leftPunches}", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("R CROSS ${s.rightPunches}", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(ArenaSurfaceVariant),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(modifier = Modifier.weight(leftWeight).fillMaxHeight().background(ElectricCyan))
                                Box(modifier = Modifier.weight(1f - leftWeight).fillMaxHeight().background(BoxingRed))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoKpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    subText: String,
    iconBg: Color,
    iconTint: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ArenaSurface)
            .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(value, fontFamily = DisplayFontFamily, color = valueColor, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(subText, fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 11.sp)
    }
}

@Composable
private fun PunchVolumeBarChartCard(recentSessions: List<AlarmSession>) {
    val maxVal = recentSessions.maxOf { maxOf(it.completedPunches, it.targetPunches) }.coerceAtLeast(10)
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
            Text("RECENT VOLUME", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot("PUNCH", BoxingRed)
                LegendDot("PUSH-UP", ElectricCyan)
                LegendDot("BYPASS", ChampionshipGold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
            val count = recentSessions.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())

            drawLine(
                color = BoxingHairline,
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            )
            drawLine(color = BoxingHairline, start = Offset(0f, size.height), end = Offset(size.width, size.height), strokeWidth = 1.dp.toPx())

            recentSessions.forEachIndexed { idx, s ->
                val frac = (s.completedPunches.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val barHeight = size.height * frac
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                val barColor = when {
                    s.emergencyStopped -> ChampionshipGold
                    s.challengeMode == ChallengeMode.PUSH_UPS -> ElectricCyan
                    else -> BoxingRed
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(barColor, barColor.copy(alpha = 0.45f))),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            recentSessions.forEach { s ->
                val labelColor = when {
                    s.emergencyStopped -> ChampionshipGold
                    s.challengeMode == ChallengeMode.PUSH_UPS -> ElectricCyan
                    else -> BoxingWhite
                }
                Text(
                    text = "${s.completedPunches}",
                    fontFamily = MonoFontFamily,
                    color = labelColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(3.dp))
        Text(label, fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}
