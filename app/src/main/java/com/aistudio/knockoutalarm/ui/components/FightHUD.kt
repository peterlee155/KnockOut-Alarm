package com.aistudio.knockoutalarm.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.knockoutalarm.domain.PracticeFocus
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.vision.PoseQuality
import com.aistudio.knockoutalarm.vision.PunchArm
import com.aistudio.knockoutalarm.vision.PushUpState
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingGreen
import com.example.ui.theme.BoxingHairline
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoFontFamily

@Composable
fun FightHUD(
    completedPunches: Int,
    targetPunches: Int,
    recentPunchArm: PunchArm?,
    punchPulseTrigger: Long,
    lastVelocity: Float,
    poseQuality: PoseQuality,
    onEmergencyStop: () -> Unit,
    practiceFocus: PracticeFocus? = null,
    challengeMode: ChallengeMode = ChallengeMode.PUNCHES,
    pushUpState: PushUpState? = null,
    elbowAngle: Float = 170f,
    leftPunches: Int = 0,
    rightPunches: Int = 0,
    alarmLabel: String = "",
    comboTitle: String? = null,
    comboPrompt: String? = null,
    comboCompletedCount: Int = 0,
    comboStepIndex: Int = 0,
    comboTotalSteps: Int = 0,
    calibrationTag: String? = null,
    stakeWarningLabel: String? = null,
    onToggleCamera: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val countScale = remember { Animatable(1f) }
    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(punchPulseTrigger) {
        if (punchPulseTrigger > 0) {
            flashAlpha.snapTo(0.28f)
            countScale.animateTo(1.30f, tween(80, easing = FastOutSlowInEasing))
            countScale.animateTo(1.0f, tween(180, easing = FastOutSlowInEasing))
            flashAlpha.animateTo(0f, tween(240))
        }
    }

    val isPushUps = challengeMode == ChallengeMode.PUSH_UPS
    val progress = (completedPunches.toFloat() / targetPunches.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = progress * 360f,
        animationSpec = tween(220),
        label = "arenaProgressSweep"
    )
    val accentColor = if (isPushUps) ElectricCyan else ChampionshipGold

    Box(modifier = modifier.fillMaxSize()) {

        // REP-IMPACT EDGE FLASH
        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, accentColor.copy(alpha = flashAlpha.value)),
                            radius = 900f
                        )
                    )
            )
        }

        // CAMERA FRAMING CORNER RETICLES
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 140.dp)
        ) {
            val arm = 22.dp.toPx()
            val stroke = 2.dp.toPx()
            val reticleColor = if (poseQuality == PoseQuality.GOOD) {
                BoxingGreen.copy(alpha = 0.45f)
            } else {
                Color.White.copy(alpha = 0.28f)
            }
            drawLine(reticleColor, Offset(0f, 0f), Offset(arm, 0f), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, 0f), Offset(0f, arm), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width - arm, 0f), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, 0f), Offset(size.width, arm), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, size.height), Offset(arm, size.height), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(0f, size.height), Offset(0f, size.height - arm), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width - arm, size.height), stroke, StrokeCap.Round)
            drawLine(reticleColor, Offset(size.width, size.height), Offset(size.width, size.height - arm), stroke, StrokeCap.Round)
        }

        // TOP BROADCAST BANNER
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.86f),
                            Color.Black.copy(alpha = 0.42f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isPushUps) ElectricCyan else BoxingRed)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPushUps) "PUSH-UP ARENA" else "KNOCKOUT ARENA",
                            fontFamily = DisplayFontFamily,
                            color = if (isPushUps) Color.Black else Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    }
                    if (alarmLabel.isNotBlank()) {
                        Text(
                            text = alarmLabel.uppercase(),
                            fontFamily = MonoFontFamily,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onToggleCamera != null) {
                        IconButton(
                            onClick = onToggleCamera,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .border(1.dp, BoxingHairline, CircleShape)
                                .testTag("flip_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "Switch Camera",
                                tint = ChampionshipGold,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPushUps) "PUSH-UP SET" else "LIVE BOUT",
                            fontFamily = MonoFontFamily,
                            color = accentColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accentColor,
                trackColor = Color.White.copy(alpha = 0.2f)
            )

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.64f))
                    .border(1.dp, BoxingHairline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (statusText, statusColor) = when (poseQuality) {
                    PoseQuality.GOOD -> "READY • TRACKING" to BoxingGreen
                    PoseQuality.BODY_NOT_VISIBLE -> (if (isPushUps) "SHOW ARMS & TORSO" else "SHOW UPPER BODY") to BoxingRed
                    PoseQuality.TOO_CLOSE -> "STEP BACK" to ChampionshipGold
                    PoseQuality.TOO_FAR -> "STEP CLOSER" to ChampionshipGold
                    PoseQuality.TORSO_UNSTABLE -> "KEEP PHONE STEADY" to BoxingRed
                    PoseQuality.LOW_CONFIDENCE -> "CAMERA LOST YOU" to BoxingRed
                    PoseQuality.HANDS_NOT_GUARDED -> (if (isPushUps) "GET IN PLANK" else "RAISE HANDS") to ChampionshipGold
                }

                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    fontFamily = MonoFontFamily,
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }

            if (comboTitle != null && comboPrompt != null && !isPushUps) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.5.dp, ChampionshipGold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = comboTitle,
                        fontFamily = MonoFontFamily,
                        color = ElectricCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "•  $comboPrompt",
                        fontFamily = DisplayFontFamily,
                        color = ChampionshipGold,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    if (comboTotalSteps > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (i in 0 until comboTotalSteps) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (i < comboStepIndex) BoxingGreen else if (i == comboStepIndex) ChampionshipGold else Color.White.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                    if (comboCompletedCount > 0) {
                        Text(
                            text = "×$comboCompletedCount",
                            fontFamily = MonoFontFamily,
                            color = BoxingGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (practiceFocus != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, ChampionshipGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FOCUS: ${practiceFocus.title.uppercase()} • ${practiceFocus.prompt}",
                        fontFamily = BodyFontFamily,
                        color = ChampionshipGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // CENTER HUD: GLOWING RADIAL TARGET RING + REP COUNTER
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 54.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(214.dp)) {
                val strokeW = 9.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.height(30.dp)) {
                    if (isPushUps && punchPulseTrigger > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.horizontalGradient(listOf(ElectricCyan, ChampionshipGold)))
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "REP COUNTED 💪",
                                fontFamily = DisplayFontFamily,
                                color = Color.Black,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    } else if (recentPunchArm != null && punchPulseTrigger > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        if (recentPunchArm == PunchArm.LEFT) listOf(ElectricCyan, ChampionshipGold)
                                        else listOf(BoxingRed, ChampionshipGold)
                                    )
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (recentPunchArm == PunchArm.LEFT) "LEFT JAB 🥊" else "RIGHT CROSS 🥊",
                                fontFamily = DisplayFontFamily,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.scale(countScale.value)
                ) {
                    Text(
                        text = "$completedPunches",
                        fontFamily = DisplayFontFamily,
                        color = accentColor,
                        fontSize = 82.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 80.sp
                    )
                    Text(
                        text = " / $targetPunches",
                        fontFamily = DisplayFontFamily,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Text(
                    text = if (isPushUps) "PUSH-UPS LEFT: ${(targetPunches - completedPunches).coerceAtLeast(0)}"
                    else "PUNCHES LEFT: ${(targetPunches - completedPunches).coerceAtLeast(0)}",
                    fontFamily = MonoFontFamily,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
            }
        }

        // BOTTOM HUD: LIVE DEPTH/BALANCE BAR, TELEMETRY, SAFETY WARNING, EMERGENCY STOP
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.94f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            if (isPushUps) {
                // Live Elbow Compression Depth Bar (175° top -> 95° bottom)
                val depthFraction = ((175f - elbowAngle) / 80f).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(1.dp, BoxingHairline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    val phaseLabel = when (pushUpState) {
                        PushUpState.DESCENDING -> "LOWERING"
                        PushUpState.BOTTOM -> "BOTTOM HIT ✓"
                        PushUpState.ASCENDING -> "PRESS UP"
                        PushUpState.REP_REGISTERED -> "LOCKOUT ✓"
                        else -> "HIGH PLANK"
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("ELBOW %.0f°".format(elbowAngle), fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(phaseLabel, fontFamily = MonoFontFamily, color = ChampionshipGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { depthFraction },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (depthFraction >= 0.72f) BoxingGreen else ElectricCyan,
                        trackColor = ArenaSurfaceVariant
                    )
                }
            } else {
                // Live Velocity + L/R Strike Split Chip
                val totalLR = (leftPunches + rightPunches).coerceAtLeast(1)
                val leftRatio = (leftPunches.toFloat() / totalLR).coerceIn(0.08f, 0.92f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(1.dp, BoxingHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = "Velocity", tint = ChampionshipGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("%.2f U/S".format(lastVelocity), fontFamily = MonoFontFamily, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(1.dp, BoxingHairline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("L $leftPunches", fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("R $rightPunches", fontFamily = MonoFontFamily, color = BoxingRed, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.weight(leftRatio).fillMaxHeight().background(ElectricCyan))
                            Box(modifier = Modifier.weight(1f - leftRatio).fillMaxHeight().background(BoxingRed))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(9.dp))

            if (!calibrationTag.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "SENSOR: $calibrationTag",
                        fontFamily = MonoFontFamily,
                        color = ElectricCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            if (!stakeWarningLabel.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BoxingRed.copy(alpha = 0.22f))
                        .border(1.dp, BoxingRed.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stakeWarningLabel,
                        fontFamily = MonoFontFamily,
                        color = ChampionshipGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .border(1.dp, BoxingRed.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (isPushUps) "⚠️ PLACE PHONE ON FLOOR AHEAD. KEEP BODY IN FRAME."
                    else "⚠️ PUNCH TOWARD CAMERA. DO NOT HIT THE DEVICE.",
                    fontFamily = MonoFontFamily,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            EmergencyStopButton(onEmergencyStopConfirmed = onEmergencyStop)
        }
    }
}
