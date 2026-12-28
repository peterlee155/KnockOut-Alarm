package com.aistudio.knockoutalarm.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.core.content.ContextCompat
import com.aistudio.knockoutalarm.model.Difficulty
import com.aistudio.knockoutalarm.ui.components.CameraXPreview
import com.aistudio.knockoutalarm.ui.components.SkeletonOverlay
import com.aistudio.knockoutalarm.vision.CalibrationProfile
import com.aistudio.knockoutalarm.vision.JointMath
import com.aistudio.knockoutalarm.vision.PoseFrame
import com.aistudio.knockoutalarm.vision.PoseLandmarkType
import com.aistudio.knockoutalarm.vision.PoseQuality
import com.aistudio.knockoutalarm.vision.PunchDetectionConfig
import com.aistudio.knockoutalarm.vision.PunchDetector
import com.aistudio.knockoutalarm.vision.PunchState
import com.aistudio.knockoutalarm.vision.SensitivityTier
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingCardBorder
import com.example.ui.theme.BoxingGreen
import com.example.ui.theme.BoxingMuted
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.BoxingWhite
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

/**
 * 5-second interactive camera calibration test.
 * Measures real shoulder width and casual punch snap speed so morning alarms count short punches smoothly.
 */
@Composable
fun CameraCalibrationScreen(
    initialProfile: CalibrationProfile,
    onSaveProfile: (CalibrationProfile) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var selectedTier by remember { mutableStateOf(initialProfile.sensitivityTier) }
    var isCalibrating by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(5) }
    var calibrationComplete by remember { mutableStateOf(false) }
    var currentPoseFrame by remember { mutableStateOf<PoseFrame?>(null) }
    var currentQuality by remember { mutableStateOf(PoseQuality.BODY_NOT_VISIBLE) }
    var liveVelocity by remember { mutableFloatStateOf(0f) }
    var detectedPunches by remember { mutableIntStateOf(0) }
    var leftState by remember { mutableStateOf(PunchState.GUARD) }
    var rightState by remember { mutableStateOf(PunchState.GUARD) }

    val peakVelocities = remember { mutableStateListOf<Float>() }
    val normalizedTravels = remember { mutableStateListOf<Float>() }
    val shoulderWidths = remember { mutableStateListOf<Float>() }

    val detector = remember(selectedTier) {
        PunchDetector(
            PunchDetectionConfig.forCalibration(
                Difficulty.NORMAL,
                initialProfile.copy(sensitivityTier = selectedTier, calibratedAtMs = 0L)
            )
        )
    }

    LaunchedEffect(isCalibrating) {
        if (isCalibrating) {
            peakVelocities.clear()
            normalizedTravels.clear()
            shoulderWidths.clear()
            detectedPunches = 0
            calibrationComplete = false
            detector.reset()
            for (sec in 5 downTo 1) {
                remainingSeconds = sec
                delay(1000L)
            }
            remainingSeconds = 0
            isCalibrating = false
            calibrationComplete = true

            val avgShoulder = if (shoulderWidths.isNotEmpty()) shoulderWidths.average().toFloat() else 0.32f
            val avgVel = if (peakVelocities.isNotEmpty()) peakVelocities.average().toFloat() else 0.85f
            val avgTravel = if (normalizedTravels.isNotEmpty()) normalizedTravels.average().toFloat() else 0.30f

            // Fit forgiving personal thresholds (~60% of user's casual morning speed & travel)
            val tunedVelMin = (avgVel * 0.56f).coerceIn(0.42f, 0.95f)
            val tunedScale = (avgTravel / 0.36f).coerceIn(0.70f, 1.15f)

            onSaveProfile(
                CalibrationProfile(
                    sensitivityTier = selectedTier,
                    extensionScale = tunedScale,
                    snapVelocityMin = tunedVelMin,
                    measuredShoulderWidth = avgShoulder.coerceIn(0.14f, 0.72f),
                    sampleCount = detectedPunches,
                    calibratedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    val ringProgress by animateFloatAsState(
        targetValue = if (isCalibrating) (5 - remainingSeconds) / 5f else if (calibrationComplete) 1f else 0f,
        animationSpec = tween(250),
        label = "calibRing"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaBackground)
    ) {
        if (hasCameraPermission) {
            CameraXPreview(
                useFrontCamera = true,
                onPoseFrame = { frame ->
                    currentPoseFrame = frame
                    val (event, telemetry) = detector.processFrame(frame)
                    currentQuality = telemetry.poseQuality
                    leftState = telemetry.leftArmState
                    rightState = telemetry.rightArmState
                    val maxVel = maxOf(telemetry.leftWristVelocity, telemetry.rightWristVelocity)
                    liveVelocity = maxVel

                    val ls = frame.get(PoseLandmarkType.LEFT_SHOULDER)
                    val rs = frame.get(PoseLandmarkType.RIGHT_SHOULDER)
                    if (isCalibrating && ls != null && rs != null) {
                        shoulderWidths.add(JointMath.calculateShoulderWidth(ls, rs))
                    }
                    if (isCalibrating && event != null) {
                        detectedPunches++
                        peakVelocities.add(event.peakVelocity)
                        normalizedTravels.add(event.normalizedTravel)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        SkeletonOverlay(
            poseFrame = currentPoseFrame,
            leftArmState = leftState,
            rightArmState = rightState,
            modifier = Modifier.fillMaxSize()
        )

        // Top Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.4f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .testTag("calib_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = BoxingWhite
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "5-SEC PUNCH CALIBRATION",
                        fontFamily = DisplayFontFamily,
                        color = BoxingWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = if (isCalibrating) "THROW 3–5 CASUAL PUNCHES NOW" else "Tune camera sensor to your natural reach",
                        fontFamily = MonoFontFamily,
                        color = ElectricCyan,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val (statusText, statusColor) = when (currentQuality) {
                PoseQuality.GOOD -> "LOCKED ON • READY" to BoxingGreen
                PoseQuality.TOO_CLOSE -> "STEP BACK SLIGHTLY" to ChampionshipGold
                PoseQuality.TOO_FAR -> "STEP CLOSER" to ChampionshipGold
                PoseQuality.TORSO_UNSTABLE -> "PROP PHONE STEADY" to BoxingRed
                else -> "SHOW SHOULDERS & HANDS" to BoxingMuted
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusColor))
                Spacer(modifier = Modifier.width(6.dp))
                Text(statusText, fontFamily = MonoFontFamily, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Center Ring Timer / Live Counter
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 70.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(190.dp)) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (calibrationComplete) BoxingGreen else ElectricCyan,
                    startAngle = -90f,
                    sweepAngle = ringProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (calibrationComplete) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = BoxingGreen, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LOCKED IN",
                        fontFamily = DisplayFontFamily,
                        color = BoxingGreen,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$detectedPunches PUNCHES SAMPLED",
                        fontFamily = MonoFontFamily,
                        color = BoxingWhite,
                        fontSize = 10.sp
                    )
                } else if (isCalibrating) {
                    Text(
                        text = "${remainingSeconds}s",
                        fontFamily = DisplayFontFamily,
                        color = ElectricCyan,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "COUNTED: $detectedPunches",
                        fontFamily = MonoFontFamily,
                        color = ChampionshipGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(Icons.Default.Speed, contentDescription = "Speed", tint = ChampionshipGold, modifier = Modifier.size(34.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "READY",
                        fontFamily = DisplayFontFamily,
                        color = BoxingWhite,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedTier.displayName.uppercase()} MODE",
                        fontFamily = MonoFontFamily,
                        color = ElectricCyan,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Bottom Controls Sheet
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, ArenaBackground.copy(alpha = 0.92f), ArenaBackground)
                    )
                )
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            // Live velocity gauge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("WRIST SNAP VELOCITY", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp)
                Text("%.2f U/S".format(liveVelocity), fontFamily = MonoFontFamily, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { (liveVelocity / 2.2f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (liveVelocity >= 0.58f) BoxingGreen else ElectricCyan,
                trackColor = ArenaSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Sensitivity tier selector
            Text("SENSOR SENSITIVITY", fontFamily = MonoFontFamily, color = BoxingMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SensitivityTier.entries.forEach { tier ->
                    val selected = selectedTier == tier
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) ElectricCyan.copy(alpha = 0.16f) else ArenaSurface)
                            .border(
                                1.5.dp,
                                if (selected) ElectricCyan else BoxingCardBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !isCalibrating) { selectedTier = tier }
                            .testTag("calib_tier_${tier.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tier.displayName.uppercase(),
                            fontFamily = MonoFontFamily,
                            color = if (selected) ElectricCyan else BoxingWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasCameraPermission) {
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("calib_grant_cam"),
                    colors = ButtonDefaults.buttonColors(containerColor = BoxingRed),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("ALLOW CAMERA FOR CALIBRATION", fontFamily = BodyFontFamily, fontWeight = FontWeight.ExtraBold)
                }
            } else if (calibrationComplete) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { isCalibrating = true },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaSurfaceVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("RE-TEST", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold, color = BoxingWhite)
                    }
                    Button(
                        onClick = onBack,
                        modifier = Modifier.weight(1f).height(52.dp).testTag("calib_done_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BoxingGreen),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("DONE", fontFamily = BodyFontFamily, fontWeight = FontWeight.ExtraBold, color = Color.Black)
                    }
                }
            } else {
                Button(
                    onClick = { isCalibrating = true },
                    enabled = !isCalibrating,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("calib_start_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, disabledContainerColor = ArenaSurfaceVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (isCalibrating) "CALIBRATING… (${remainingSeconds}s)" else "START 5-SECOND CALIBRATION",
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCalibrating) BoxingWhite else Color.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
