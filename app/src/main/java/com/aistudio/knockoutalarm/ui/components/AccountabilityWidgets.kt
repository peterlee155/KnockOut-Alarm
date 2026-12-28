package com.aistudio.knockoutalarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.model.ActiveGraceState
import com.aistudio.knockoutalarm.model.ActiveRecheckState
import com.aistudio.knockoutalarm.model.ShieldState
import com.aistudio.knockoutalarm.model.StakeLedgerEntry
import com.aistudio.knockoutalarm.model.StakeStatus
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GraceCountdownBanner(
    graceState: ActiveGraceState,
    nowMillis: Long,
    availableShields: Int,
    onResumeChallenge: () -> Unit,
    onUseShield: () -> Unit,
    onForfeitNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val remainingSec = ((graceState.expiresAtMs - nowMillis) / 1000L).coerceAtLeast(0L)
    val mins = remainingSec / 60L
    val secs = remainingSec % 60L
    val clockText = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(BoxingRed.copy(alpha = 0.24f), ArenaSurface)))
            .border(1.5.dp, BoxingRed, RoundedCornerShape(20.dp))
            .padding(16.dp)
            .testTag("grace_countdown_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = "Warning", tint = BoxingRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("GRACE WINDOW ACTIVE", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Text(clockText, fontFamily = DisplayFontFamily, color = ChampionshipGold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${graceState.alarmLabel} paused early. Finish ${graceState.punchTarget} reps before $clockText or your $${graceState.stakeAmountCents / 100} pledge (${graceState.stakeDestination.displayName}) logs locally.",
            fontFamily = BodyFontFamily,
            color = BoxingWhite.copy(alpha = 0.9f),
            fontSize = 12.sp,
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onResumeChallenge,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("grace_resume_button"),
            colors = ButtonDefaults.buttonColors(containerColor = BoxingRed),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("FINISH CHALLENGE NOW", fontFamily = BodyFontFamily, fontWeight = FontWeight.ExtraBold)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (availableShields > 0) {
                OutlinedButton(
                    onClick = onUseShield,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("grace_use_shield_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("USE SHIELD ($availableShields)", fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onForfeitNow,
                modifier = Modifier.weight(1f).height(48.dp).testTag("grace_forfeit_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingMuted),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("LOG PLEDGE", fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AwakeRecheckBanner(
    recheckState: ActiveRecheckState,
    nowMillis: Long,
    onConfirmAwake: () -> Unit,
    onDismissConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (recheckState.confirmed) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BoxingGreenSoft)
                .border(1.dp, BoxingGreen.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .clickable(onClick = onDismissConfirmed)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Confirmed", tint = BoxingGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("10-MIN AWAKE RE-CHECK VERIFIED", fontFamily = MonoFontFamily, color = BoxingGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text("DISMISS", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 9.sp)
        }
        return
    }

    val isDue = nowMillis >= recheckState.dueAtMs
    val targetTime = if (isDue) recheckState.expiresAtMs else recheckState.dueAtMs
    val remainingSec = ((targetTime - nowMillis) / 1000L).coerceAtLeast(0L)
    val clock = "${(remainingSec / 60L).toString().padStart(2, '0')}:${(remainingSec % 60L).toString().padStart(2, '0')}"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (isDue) ChampionshipGoldSoft else ArenaSurface)
            .border(1.dp, if (isDue) ChampionshipGold else ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("awake_recheck_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AlarmOn, contentDescription = null, tint = if (isDue) ChampionshipGold else ElectricCyan, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDue) "STILL AWAKE? CONFIRM NOW" else "10-MIN AWAKE RE-CHECK ARMED",
                    fontFamily = MonoFontFamily,
                    color = if (isDue) ChampionshipGold else ElectricCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(clock, fontFamily = MonoFontFamily, color = BoxingWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isDue) "Tap below before the timer ends to verify you stayed out of bed."
            else "Check-in opens automatically in $clock for ${recheckState.alarmLabel}.",
            fontFamily = BodyFontFamily,
            color = BoxingMuted,
            fontSize = 12.sp
        )
        if (isDue) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onConfirmAwake,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("recheck_confirm_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BoxingGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("I'M UP & MOVING", fontFamily = BodyFontFamily, color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun StreakShieldsCard(
    shieldState: ShieldState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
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
                Icon(Icons.Default.Shield, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("STREAK FREEZE SHIELDS", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
            Text(
                text = "${shieldState.availableShields} / ${ShieldState.MAX_SHIELDS}",
                fontFamily = DisplayFontFamily,
                color = ElectricCyan,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            for (slot in 1..ShieldState.MAX_SHIELDS) {
                val filled = slot <= shieldState.availableShields
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (filled) ElectricCyanSoft else ArenaSurfaceVariant)
                        .border(1.dp, if (filled) ElectricCyan.copy(alpha = 0.7f) else BoxingHairline, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (filled) ElectricCyan else BoxingSubtle,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (filled) "ARMED" else "EMPTY",
                        fontFamily = MonoFontFamily,
                        color = if (filled) ElectricCyan else BoxingSubtle,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        val progress = (shieldState.daysTowardNextShield.toFloat() / ShieldState.DAYS_PER_SHIELD.toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
            color = ElectricCyan,
            trackColor = ArenaSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${shieldState.daysTowardNextShield}/${ShieldState.DAYS_PER_SHIELD} distinct mornings toward your next shield. Rescues a grace window once; never awards XP.",
            fontFamily = BodyFontFamily,
            color = BoxingMuted,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

private enum class LedgerFilter(val label: String) {
    ALL("ALL"),
    OWED("OWED"),
    PROTECTED("SAVED"),
    SETTLED("PAID")
}

@Composable
fun StakeLedgerCard(
    entries: List<StakeLedgerEntry>,
    disclosureText: String,
    onMarkSettled: (Long) -> Unit,
    onShareProof: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(LedgerFilter.ALL) }
    val protectedTotal = entries.filter { it.status == StakeStatus.PROTECTED }.sumOf { it.amountCents } / 100
    val owedTotal = entries.filter { it.status == StakeStatus.OWED }.sumOf { it.amountCents } / 100
    val settledTotal = entries.filter { it.status == StakeStatus.SETTLED }.sumOf { it.amountCents } / 100

    val filteredEntries = remember(entries, filter) {
        when (filter) {
            LedgerFilter.ALL -> entries
            LedgerFilter.OWED -> entries.filter { it.status == StakeStatus.OWED }
            LedgerFilter.PROTECTED -> entries.filter { it.status == StakeStatus.PROTECTED || it.status == StakeStatus.WAIVED }
            LedgerFilter.SETTLED -> entries.filter { it.status == StakeStatus.SETTLED }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ArenaSurface)
            .border(1.dp, BoxingCardBorder, RoundedCornerShape(20.dp))
            .padding(18.dp)
            .testTag("stake_ledger_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ACCOUNTABILITY LEDGER", fontFamily = DisplayFontFamily, color = BoxingWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ElectricCyanSoft)
                    .clickable(onClick = onShareProof)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("progress_share_proof_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Share, contentDescription = "Share Proof", tint = ElectricCyan, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SHARE", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(disclosureText, fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 11.sp, lineHeight = 15.sp)

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LedgerSummaryTile("PROTECTED", "$$protectedTotal", BoxingGreen, Modifier.weight(1f))
            LedgerSummaryTile("OWED", "$$owedTotal", if (owedTotal > 0) BoxingRed else BoxingMuted, Modifier.weight(1f))
            LedgerSummaryTile("SETTLED", "$$settledTotal", ChampionshipGold, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LedgerFilter.entries.forEach { tab ->
                val selected = filter == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) ArenaSurfaceElevated else ArenaSurfaceVariant.copy(alpha = 0.6f))
                        .border(1.dp, if (selected) ChampionshipGold.copy(alpha = 0.6f) else BoxingHairline, RoundedCornerShape(9.dp))
                        .clickable { filter = tab },
                    contentAlignment = Alignment.Center
                ) {
                    Text(tab.label, fontFamily = MonoFontFamily, color = if (selected) ChampionshipGold else BoxingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        if (filteredEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceVariant.copy(alpha = 0.55f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (entries.isEmpty()) "Arm a $5 stake inside any alarm to start tracking pledges here."
                    else "No ledger entries in this filter.",
                    fontFamily = BodyFontFamily,
                    color = BoxingMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM d • h:mm a", Locale.US) }
            filteredEntries.take(8).forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 1.dp, color = BoxingHairline)
                }
                val statusColor = when (entry.status) {
                    StakeStatus.PROTECTED -> BoxingGreen
                    StakeStatus.OWED -> BoxingRed
                    StakeStatus.SETTLED -> ChampionshipGold
                    StakeStatus.WAIVED -> ElectricCyan
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(statusColor))
                            Text(entry.alarmLabel.ifBlank { "Morning Bout" }, fontFamily = BodyFontFamily, color = BoxingWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(entry.status.displayName.uppercase(), fontFamily = MonoFontFamily, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${entry.reason.displayName} • ${entry.destination.shortLabel} • ${fmt.format(Date(entry.createdAtMs))}",
                            fontFamily = MonoFontFamily,
                            color = BoxingSubtle,
                            fontSize = 9.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry.formattedAmount, fontFamily = DisplayFontFamily, color = statusColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        if (entry.status == StakeStatus.OWED) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ChampionshipGoldSoft)
                                    .border(1.dp, ChampionshipGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable { onMarkSettled(entry.id) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("ledger_settle_${entry.id}")
                            ) {
                                Text("MARK PAID", fontFamily = MonoFontFamily, color = ChampionshipGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerSummaryTile(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaSurfaceVariant)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontFamily = DisplayFontFamily, color = tint, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
    }
}
