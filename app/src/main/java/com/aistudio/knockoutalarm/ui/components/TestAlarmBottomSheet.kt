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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.audio.AlarmAudioEngine
import com.aistudio.knockoutalarm.model.AlarmSound
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestAlarmBottomSheet(
    sheetState: SheetState,
    countdownSeconds: Int?,
    hasCamera: Boolean = true,
    hasExactAlarm: Boolean = true,
    hasNotifications: Boolean = true,
    onDismiss: () -> Unit,
    onTriggerInstantAlarm: (punchTarget: Int, challengeMode: ChallengeMode, soundId: String) -> Unit,
    onTriggerDelayedAlarm: (delaySeconds: Int, punchTarget: Int, challengeMode: ChallengeMode, soundId: String) -> Unit,
    onCancelDelayedAlarm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedChallengeMode by remember { mutableStateOf(ChallengeMode.PUNCHES) }
    var selectedPunchTarget by remember { mutableIntStateOf(5) }
    var selectedSoundId by remember { mutableStateOf(AlarmSound.SIREN.id) }
    val previewEngine = remember { AlarmAudioEngine(context) }

    DisposableEffect(Unit) {
        onDispose { previewEngine.release() }
    }

    ModalBottomSheet(
        onDismissRequest = {
            previewEngine.stopPreview()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = ArenaSurface,
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricCyanSoft)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ALARM SIMULATION & TEST",
                            fontFamily = DisplayFontFamily,
                            color = BoxingWhite,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Test sound, mode & lock-screen wake-up",
                            fontFamily = BodyFontFamily,
                            color = BoxingMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        previewEngine.stopPreview()
                        onDismiss()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dismiss_test_sheet_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = BoxingMuted)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Readiness checklist badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReadinessMiniBadge("CAMERA", hasCamera, Modifier.weight(1f))
                ReadinessMiniBadge("EXACT ALARM", hasExactAlarm, Modifier.weight(1f))
                ReadinessMiniBadge("ALERTS", hasNotifications, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Active Countdown Banner if scheduled
            if (countdownSeconds != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BoxingRedSoft)
                        .border(1.dp, BoxingRed, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HourglassTop, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ALARM FIRING IN ${countdownSeconds}S",
                            fontFamily = DisplayFontFamily,
                            color = ChampionshipGold,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Lock your screen or background the app now to verify real wake-up!",
                        fontFamily = BodyFontFamily,
                        color = BoxingWhite,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCancelDelayedAlarm,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingRed),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cancel_delayed_test_button")
                    ) {
                        Text("CANCEL TEST ALARM", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Exercise Mode Picker
            Text("EXERCISE MODE", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChallengeMode.entries.forEach { mode ->
                    val isSelected = selectedChallengeMode == mode
                    val accent = if (mode == ChallengeMode.PUSH_UPS) ElectricCyan else BoxingRed
                    val soft = if (mode == ChallengeMode.PUSH_UPS) ElectricCyanSoft else BoxingRedSoft
                    val tag = if (mode == ChallengeMode.PUSH_UPS) "test_mode_pushups" else "test_mode_punches"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSelected) soft else ArenaSurfaceVariant)
                            .border(1.dp, if (isSelected) accent else BoxingHairline, RoundedCornerShape(11.dp))
                            .clickable {
                                selectedChallengeMode = mode
                                if (!mode.testTargetOptions.contains(selectedPunchTarget)) {
                                    selectedPunchTarget = mode.testTargetOptions.first()
                                }
                            }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (mode == ChallengeMode.PUSH_UPS) "💪 PUSH-UPS" else "🥊 PUNCHES",
                            fontFamily = BodyFontFamily,
                            color = if (isSelected) BoxingWhite else BoxingMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rep Target for Testing
            Text(
                text = if (selectedChallengeMode == ChallengeMode.PUSH_UPS) "TEST PUSH-UP TARGET" else "TEST PUNCH TARGET",
                fontFamily = MonoFontFamily,
                color = BoxingMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                selectedChallengeMode.testTargetOptions.forEach { target ->
                    val isSelected = selectedPunchTarget == target
                    val fillColor = if (selectedChallengeMode == ChallengeMode.PUSH_UPS) ElectricCyan else ChampionshipGold
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isSelected) fillColor else ArenaSurfaceVariant)
                            .border(1.dp, if (isSelected) fillColor else BoxingHairline, RoundedCornerShape(11.dp))
                            .clickable { selectedPunchTarget = target }
                            .testTag("test_punch_target_$target"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$target ${selectedChallengeMode.unitPlural}",
                            fontFamily = BodyFontFamily,
                            color = if (isSelected) Color.Black else BoxingWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Alarm Sound Tone Picker (Tap previews tone!)
            Text("TEST ALARM TONE (TAP TO PREVIEW)", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AlarmSound.entries.forEach { sound ->
                    val isSelected = selectedSoundId == sound.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) ChampionshipGoldSoft else ArenaSurfaceVariant)
                            .border(1.dp, if (isSelected) ChampionshipGold else BoxingHairline, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedSoundId = sound.id
                                previewEngine.previewSound(sound.id)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = sound.emoji, fontSize = 13.sp)
                            Text(
                                text = sound.shortTag,
                                fontFamily = MonoFontFamily,
                                color = if (isSelected) ChampionshipGold else BoxingMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Instant Trigger
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(BoxingRed, BoxingRedDark)))
                    .clickable {
                        previewEngine.stopPreview()
                        onDismiss()
                        onTriggerInstantAlarm(selectedPunchTarget, selectedChallengeMode, selectedSoundId)
                    }
                    .testTag("instant_test_alarm_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TRIGGER NOW (INSTANT SIREN)",
                        fontFamily = DisplayFontFamily,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5s / 10s Delay
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        previewEngine.stopPreview()
                        onTriggerDelayedAlarm(5, selectedPunchTarget, selectedChallengeMode, selectedSoundId)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delayed_5s_test_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RING IN 5S", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        previewEngine.stopPreview()
                        onTriggerDelayedAlarm(10, selectedPunchTarget, selectedChallengeMode, selectedSoundId)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("delayed_10s_test_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampionshipGold),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RING IN 10S", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ArenaSurfaceVariant)
                    .border(1.dp, BoxingHairline, RoundedCornerShape(10.dp))
                    .padding(11.dp)
            ) {
                Text(
                    text = "'Ring in 5s/10s' schedules a real exact alarm with the chosen sound. Lock your phone or background the app to verify full-screen wake-up launch.",
                    fontFamily = BodyFontFamily,
                    color = BoxingMuted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun ReadinessMiniBadge(
    label: String,
    ok: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (ok) BoxingGreenSoft else ChampionshipGoldSoft)
            .border(
                1.dp,
                if (ok) BoxingGreen.copy(alpha = 0.45f) else ChampionshipGold.copy(alpha = 0.5f),
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = label,
            tint = if (ok) BoxingGreen else ChampionshipGold,
            modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            color = if (ok) BoxingGreen else ChampionshipGold,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
