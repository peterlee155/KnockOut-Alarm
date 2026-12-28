package com.aistudio.knockoutalarm.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.audio.AlarmAudioEngine
import com.aistudio.knockoutalarm.model.Alarm
import com.aistudio.knockoutalarm.model.AlarmSound
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.model.StakeDestination
import com.aistudio.knockoutalarm.model.SubscriptionTier
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingCardBorder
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    initialAlarm: Alarm?,
    subscriptionTier: SubscriptionTier,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit,
    onOpenCalibration: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val alarmToEdit = initialAlarm ?: Alarm()

    var label by remember { mutableStateOf(alarmToEdit.label) }
    var hour by remember { mutableIntStateOf(alarmToEdit.hour) }
    var minute by remember { mutableIntStateOf(alarmToEdit.minute) }
    var repeatDays by remember { mutableStateOf(alarmToEdit.repeatDays) }
    var challengeMode by remember { mutableStateOf(alarmToEdit.challengeMode) }
    var punchTarget by remember { mutableIntStateOf(alarmToEdit.punchTarget) }
    var difficulty by remember { mutableStateOf(alarmToEdit.difficulty) }
    var soundId by remember { mutableStateOf(alarmToEdit.soundId) }
    var vibrate by remember { mutableStateOf(alarmToEdit.vibrate) }
    var announcerEnabled by remember { mutableStateOf(alarmToEdit.announcerEnabled) }
    var stakeAmountCents by remember { mutableIntStateOf(alarmToEdit.stakeAmountCents) }
    var stakeDestination by remember { mutableStateOf(alarmToEdit.stakeDestination) }
    var graceMinutes by remember { mutableIntStateOf(alarmToEdit.graceMinutes) }
    var awakeRecheckEnabled by remember { mutableStateOf(alarmToEdit.awakeRecheckEnabled) }
    var comboCalloutsEnabled by remember { mutableStateOf(alarmToEdit.comboCalloutsEnabled) }
    var previewingSoundId by remember { mutableStateOf<String?>(null) }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

    val previewEngine = remember { AlarmAudioEngine(context) }
    DisposableEffect(Unit) {
        onDispose { previewEngine.release() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenaBackground,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialAlarm == null) "New alarm" else "Edit alarm",
                        fontFamily = DisplayFontFamily,
                        color = BoxingWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            previewEngine.stopPreview()
                            onBack()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BoxingWhite
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ArenaBackground)
            )
        },
        bottomBar = {
            // Sticky Save Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, ArenaBackground.copy(alpha = 0.96f), ArenaBackground)
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (challengeMode == ChallengeMode.PUSH_UPS) {
                                    listOf(ElectricCyan, BoxingRedDark)
                                } else {
                                    listOf(BoxingRed, BoxingRedDark)
                                }
                            )
                        )
                        .clickable {
                            previewEngine.stopPreview()
                            val newAlarm = alarmToEdit.copy(
                                label = label.trim(),
                                hour = hour,
                                minute = minute,
                                repeatDays = repeatDays,
                                challengeMode = challengeMode,
                                punchTarget = punchTarget,
                                difficulty = difficulty,
                                soundId = soundId,
                                vibrate = vibrate,
                                announcerEnabled = announcerEnabled,
                                stakeAmountCents = stakeAmountCents,
                                stakeDestination = stakeDestination,
                                graceMinutes = graceMinutes,
                                awakeRecheckEnabled = awakeRecheckEnabled,
                                comboCalloutsEnabled = comboCalloutsEnabled,
                                enabled = true
                            )
                            onSave(newAlarm)
                        }
                        .testTag("save_alarm_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (initialAlarm == null) "Save alarm" else "Save changes",
                        fontFamily = DisplayFontFamily,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. TIME DIAL SELECTOR
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.verticalGradient(listOf(ArenaSurfaceElevated, ArenaSurface))
                        )
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(22.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "WAKE UP TIME",
                            fontFamily = MonoFontFamily,
                            color = BoxingMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        val amPm = if (hour < 12) "AM" else "PM"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BoxingRedSoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = amPm,
                                fontFamily = MonoFontFamily,
                                color = BoxingRed,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { hour = (hour + 1) % 24 },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(ArenaSurfaceVariant)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add Hour", tint = ChampionshipGold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = hour.toString().padStart(2, '0'),
                                fontFamily = DisplayFontFamily,
                                color = BoxingWhite,
                                fontSize = 62.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 64.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            IconButton(
                                onClick = { hour = if (hour == 0) 23 else hour - 1 },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(ArenaSurfaceVariant)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Subtract Hour", tint = ChampionshipGold)
                            }
                        }

                        Text(
                            text = ":",
                            fontFamily = DisplayFontFamily,
                            color = BoxingRed,
                            fontSize = 54.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { minute = (minute + 5) % 60 },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(ArenaSurfaceVariant)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add 5 Minutes", tint = ChampionshipGold)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = minute.toString().padStart(2, '0'),
                                fontFamily = DisplayFontFamily,
                                color = BoxingWhite,
                                fontSize = 62.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 64.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            IconButton(
                                onClick = { minute = (minute + 55) % 60 },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(ArenaSurfaceVariant)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Subtract 5 Minutes", tint = ChampionshipGold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArenaSurfaceVariant)
                                .border(1.dp, BoxingHairline, RoundedCornerShape(8.dp))
                                .clickable { minute = if (minute == 0) 59 else minute - 1 }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("-1 MIN", fontFamily = MonoFontFamily, color = BoxingWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArenaSurfaceVariant)
                                .border(1.dp, BoxingHairline, RoundedCornerShape(8.dp))
                                .clickable { minute = (minute + 1) % 60 }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+1 MIN", fontFamily = MonoFontFamily, color = BoxingWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5 to 30, 6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0).forEach { (h, m) ->
                            val isPresetSelected = hour == h && minute == m
                            val txt = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (isPresetSelected) BoxingRedSoft else ArenaSurfaceVariant)
                                    .border(1.dp, if (isPresetSelected) BoxingRed else BoxingHairline, RoundedCornerShape(9.dp))
                                    .clickable {
                                        hour = h
                                        minute = m
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = txt,
                                    fontFamily = MonoFontFamily,
                                    color = if (isPresetSelected) BoxingRed else BoxingMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2. BOUT LABEL & QUICK PRESETS
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Alarm name",
                        fontFamily = MonoFontFamily,
                        color = BoxingMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = label,
                        onValueChange = { if (it.length <= 28) label = it },
                        placeholder = {
                            Text(
                                text = "e.g., Morning Grind, Gym, Early Flight",
                                fontFamily = BodyFontFamily,
                                color = BoxingSubtle,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampionshipGold,
                            unfocusedBorderColor = BoxingCardBorder,
                            focusedTextColor = BoxingWhite,
                            unfocusedTextColor = BoxingWhite,
                            cursorColor = ChampionshipGold,
                            focusedContainerColor = ArenaSurfaceVariant,
                            unfocusedContainerColor = ArenaSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_label_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Morning Bout", "Gym Session", "Work Grind", "Early Flight", "Weekend Set").forEach { preset ->
                            val selected = label == preset
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) ChampionshipGoldSoft else ArenaSurfaceVariant)
                                    .border(1.dp, if (selected) ChampionshipGold else BoxingHairline, RoundedCornerShape(8.dp))
                                    .clickable { label = preset }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset,
                                    fontFamily = BodyFontFamily,
                                    color = if (selected) ChampionshipGold else BoxingMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 3. REPEAT SCHEDULE + QUICK PRESETS
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "REPEAT SCHEDULE",
                        fontFamily = MonoFontFamily,
                        color = BoxingMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            "Weekdays" to setOf(1, 2, 3, 4, 5),
                            "Weekends" to setOf(6, 7),
                            "Every day" to setOf(1, 2, 3, 4, 5, 6, 7),
                            "Once" to emptySet()
                        )
                        presets.forEach { (title, days) ->
                            val isSelected = repeatDays == days
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) BoxingRedSoft else ArenaSurfaceVariant)
                                    .border(1.dp, if (isSelected) BoxingRed else BoxingHairline, RoundedCornerShape(8.dp))
                                    .clickable { repeatDays = days }
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = MonoFontFamily,
                                    color = if (isSelected) BoxingRed else BoxingMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (dayIdx in 1..7) {
                            val isSelected = repeatDays.contains(dayIdx)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) BoxingRed else ArenaSurfaceVariant)
                                    .border(1.dp, if (isSelected) BoxingRed else BoxingHairline, CircleShape)
                                    .clickable {
                                        repeatDays = if (isSelected) repeatDays - dayIdx else repeatDays + dayIdx
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLabels[dayIdx - 1],
                                    fontFamily = BodyFontFamily,
                                    color = if (isSelected) Color.White else BoxingMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. WAKE-UP EXERCISE MODE CHOOSER (Punches vs Push-Ups)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Exercise",
                        fontFamily = MonoFontFamily,
                        color = BoxingMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChallengeMode.entries.forEach { mode ->
                            val isSelected = challengeMode == mode
                            val accent = if (mode == ChallengeMode.PUSH_UPS) ElectricCyan else BoxingRed
                            val softBg = if (mode == ChallengeMode.PUSH_UPS) ElectricCyanSoft else BoxingRedSoft
                            val tag = if (mode == ChallengeMode.PUSH_UPS) "mode_pushups_button" else "mode_punches_button"

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) softBg else ArenaSurfaceVariant)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) accent else BoxingHairline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        challengeMode = mode
                                        if (!mode.targetOptions.contains(punchTarget)) {
                                            punchTarget = if (mode == ChallengeMode.PUSH_UPS) 15 else 30
                                        }
                                    }
                                    .padding(14.dp)
                                    .testTag(tag)
                            ) {
                                Text(
                                    text = if (mode == ChallengeMode.PUSH_UPS) "💪" else "🥊",
                                    fontSize = 22.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = mode.displayName.uppercase(),
                                    fontFamily = DisplayFontFamily,
                                    color = if (isSelected) BoxingWhite else BoxingMuted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (mode == ChallengeMode.PUSH_UPS) "Floor rep tracker" else "Jabs & crosses",
                                    fontFamily = BodyFontFamily,
                                    color = if (isSelected) accent else BoxingSubtle,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = challengeMode.description,
                        fontFamily = BodyFontFamily,
                        color = BoxingMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            // 5. TARGET REP SELECTOR
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (challengeMode == ChallengeMode.PUSH_UPS) "PUSH-UP TARGET" else "PUNCH TARGET",
                            fontFamily = MonoFontFamily,
                            color = BoxingMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        if (subscriptionTier == SubscriptionTier.FREE && challengeMode == ChallengeMode.PUNCHES) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(ChampionshipGoldSoft)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "PRO FOR 50 / 100",
                                    fontFamily = MonoFontFamily,
                                    color = ChampionshipGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val targets = challengeMode.targetOptions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        targets.forEach { target ->
                            val isSelected = punchTarget == target
                            val isLocked = subscriptionTier == SubscriptionTier.FREE &&
                                challengeMode == ChallengeMode.PUNCHES &&
                                target > 30
                            val selectedFill = if (challengeMode == ChallengeMode.PUSH_UPS) ElectricCyan else ChampionshipGold

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        when {
                                            isSelected -> selectedFill
                                            isLocked -> ArenaSurfaceVariant.copy(alpha = 0.45f)
                                            else -> ArenaSurfaceVariant
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) selectedFill else BoxingHairline,
                                        RoundedCornerShape(11.dp)
                                    )
                                    .clickable(enabled = !isLocked) { punchTarget = target },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isLocked) {
                                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = BoxingMuted, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.size(3.dp))
                                    }
                                    Text(
                                        text = "$target",
                                        fontFamily = DisplayFontFamily,
                                        color = if (isSelected) Color.Black else if (isLocked) BoxingMuted else BoxingWhite,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. ALARM SOUND PICKER WITH LIVE PREVIEW
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ArenaSurface)
                        .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "ALARM SOUND (SYNTHESIZED)",
                        fontFamily = MonoFontFamily,
                        color = BoxingMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlarmSound.entries.forEach { option ->
                            val isSelected = soundId == option.id
                            val isPreviewing = previewingSoundId == option.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (isSelected) ChampionshipGoldSoft else ArenaSurfaceVariant)
                                    .border(
                                        1.dp,
                                        if (isSelected) ChampionshipGold.copy(alpha = 0.7f) else BoxingHairline,
                                        RoundedCornerShape(13.dp)
                                    )
                                    .clickable { soundId = option.id }
                                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 6.dp)
                                    .testTag("sound_option_${option.id.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = option.emoji, fontSize = 20.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = option.displayName,
                                                fontFamily = BodyFontFamily,
                                                color = if (isSelected) BoxingWhite else BoxingWhite.copy(alpha = 0.85f),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = ChampionshipGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = option.description,
                                            fontFamily = BodyFontFamily,
                                            color = BoxingMuted,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (isPreviewing) {
                                            previewEngine.stopPreview()
                                            previewingSoundId = null
                                        } else {
                                            soundId = option.id
                                            previewingSoundId = option.id
                                            previewEngine.previewSound(option.id) {
                                                if (previewingSoundId == option.id) {
                                                    previewingSoundId = null
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewing) Icons.Default.Stop else Icons.Default.VolumeUp,
                                        contentDescription = if (isPreviewing) "Stop preview" else "Preview ${option.displayName}",
                                        tint = if (isPreviewing) BoxingRed else ChampionshipGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { advancedExpanded = !advancedExpanded },
                    modifier = Modifier.fillMaxWidth().testTag("advanced_settings_toggle"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingWhite)
                ) {
                    Text(if (advancedExpanded) "Hide advanced settings" else "Advanced settings", modifier = Modifier.weight(1f), fontFamily = BodyFontFamily)
                    Icon(if (advancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }

            if (advancedExpanded) {
                // 7. DIFFICULTY SELECTOR
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "DETECTION STRICTNESS",
                            fontFamily = MonoFontFamily,
                            color = BoxingMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Difficulty.entries.forEachIndexed { idx, diff ->
                                val isSelected = difficulty == diff
                                val dots = idx + 1
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (isSelected) BoxingRedSoft else ArenaSurfaceVariant)
                                        .border(1.dp, if (isSelected) BoxingRed else BoxingHairline, RoundedCornerShape(11.dp))
                                        .clickable { difficulty = diff },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        for (d in 1..3) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            d <= dots && isSelected -> BoxingRed
                                                            d <= dots -> ChampionshipGold
                                                            else -> BoxingSubtle
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = diff.displayName.uppercase(),
                                        fontFamily = DisplayFontFamily,
                                        color = if (isSelected) BoxingWhite else BoxingMuted,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = difficulty.description,
                            fontFamily = BodyFontFamily,
                            color = BoxingMuted,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // 8. AUDIO & VIBRATION TOGGLES
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ArenaSurface)
                            .border(1.dp, BoxingCardBorder, RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("FIGHT ANNOUNCER", fontFamily = BodyFontFamily, color = BoxingWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Vocal countdown & cues during challenge", fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = announcerEnabled,
                                onCheckedChange = { announcerEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BoxingRed,
                                    uncheckedThumbColor = BoxingMuted,
                                    uncheckedTrackColor = ArenaSurfaceElevated
                                )
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 1.dp, color = BoxingHairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("HAPTIC IMPACT", fontFamily = BodyFontFamily, color = BoxingWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Vibration feedback on each counted rep", fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = vibrate,
                                onCheckedChange = { vibrate = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BoxingRed,
                                    uncheckedThumbColor = BoxingMuted,
                                    uncheckedTrackColor = ArenaSurfaceElevated
                                )
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 1.dp, color = BoxingHairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("LIVE COMBO CALLOUTS", fontFamily = BodyFontFamily, color = BoxingWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Show 1-2 & jab rhythm prompts during boxing", fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = comboCalloutsEnabled,
                                onCheckedChange = { comboCalloutsEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ChampionshipGold,
                                    uncheckedThumbColor = BoxingMuted,
                                    uncheckedTrackColor = ArenaSurfaceElevated
                                )
                            )
                        }
                    }
                }

                // 9. ACCOUNTABILITY STAKE & 10-MIN RE-CHECK
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ArenaSurface)
                            .border(1.dp, if (stakeAmountCents > 0) ChampionshipGold.copy(alpha = 0.55f) else BoxingCardBorder, RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Accountability stake",
                                fontFamily = MonoFontFamily,
                                color = ChampionshipGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (stakeAmountCents > 0) "$${stakeAmountCents / 100} PLEDGE ARMED" else "OFF",
                                fontFamily = MonoFontFamily,
                                color = if (stakeAmountCents > 0) BoxingRed else BoxingMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Put money on the line in your local pledge ledger if bypassed or missed. No real card is charged without connecting a payment backend.",
                            fontFamily = BodyFontFamily,
                            color = BoxingMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val stakeOptions = listOf(0 to "OFF", 500 to "$5", 1000 to "$10", 2000 to "$20")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            stakeOptions.forEach { (cents, labelTxt) ->
                                val selected = stakeAmountCents == cents
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selected) ChampionshipGoldSoft else ArenaSurfaceVariant)
                                        .border(1.dp, if (selected) ChampionshipGold else BoxingHairline, RoundedCornerShape(11.dp))
                                        .clickable { stakeAmountCents = cents }
                                        .testTag("stake_option_$cents"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labelTxt,
                                        fontFamily = DisplayFontFamily,
                                        color = if (selected) ChampionshipGold else BoxingWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (stakeAmountCents > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("DESTINATION", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StakeDestination.entries.forEach { dest ->
                                    val selected = stakeDestination == dest
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) BoxingRedSoft else ArenaSurfaceVariant)
                                            .border(1.dp, if (selected) BoxingRed else BoxingHairline, RoundedCornerShape(10.dp))
                                            .clickable { stakeDestination = dest },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(dest.shortLabel, fontFamily = MonoFontFamily, color = if (selected) BoxingRed else BoxingWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text("GRACE WINDOW BEFORE PENALTY", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(2, 3, 5).forEach { mins ->
                                    val selected = graceMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) ElectricCyanSoft else ArenaSurfaceVariant)
                                            .border(1.dp, if (selected) ElectricCyan else BoxingHairline, RoundedCornerShape(10.dp))
                                            .clickable { graceMinutes = mins },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${mins} MIN", fontFamily = MonoFontFamily, color = if (selected) ElectricCyan else BoxingWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), thickness = 1.dp, color = BoxingHairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("10-MIN AWAKE RE-CHECK", fontFamily = BodyFontFamily, color = BoxingWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Confirm you stayed out of bed 10 min after winning", fontFamily = BodyFontFamily, color = BoxingMuted, fontSize = 12.sp)
                            }
                            Switch(
                                checked = awakeRecheckEnabled,
                                onCheckedChange = { awakeRecheckEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ElectricCyan,
                                    uncheckedThumbColor = BoxingMuted,
                                    uncheckedTrackColor = ArenaSurfaceElevated
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                previewEngine.stopPreview()
                                onOpenCalibration()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("editor_open_calibration_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("TEST 5-SEC PUNCH CALIBRATION", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

            } // Advanced settings

            if (initialAlarm != null) {
                item {
                    OutlinedButton(
                        onClick = {
                            previewEngine.stopPreview()
                            onDelete(alarmToEdit)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BoxingRed),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("DELETE ALARM", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                }
            }
        }
    }
}
