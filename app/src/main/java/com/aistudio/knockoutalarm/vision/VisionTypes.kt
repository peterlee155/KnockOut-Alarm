package com.aistudio.knockoutalarm.vision

/**
 * 3D coordinate representing a body landmark with tracking confidence and timestamp.
 */
data class Point3D(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
    val confidence: Float = 1f,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Upper body landmarks tracked for boxing punch detection.
 */
enum class PoseLandmarkType {
    NOSE,
    LEFT_SHOULDER,
    RIGHT_SHOULDER,
    LEFT_ELBOW,
    RIGHT_ELBOW,
    LEFT_WRIST,
    RIGHT_WRIST,
    LEFT_HIP,
    RIGHT_HIP
}

/**
 * Pose frame container with normalized coordinates [0.0 .. 1.0] in the upright source frame.
 */
data class PoseFrame(
    val landmarks: Map<PoseLandmarkType, Point3D>,
    val timestampMs: Long = System.currentTimeMillis(),
    val sourceWidth: Int = 0,
    val sourceHeight: Int = 0,
    val isFrontCamera: Boolean = true
) {
    fun get(type: PoseLandmarkType): Point3D? = landmarks[type]
}

/**
 * Anti-cheat and pose positioning quality assessment.
 */
enum class PoseQuality(val messageResKey: String) {
    GOOD("arena_pose_ok"),
    BODY_NOT_VISIBLE("arena_pose_upper_body"),
    TOO_CLOSE("arena_pose_step_back"),
    TOO_FAR("arena_pose_step_back"),
    LOW_CONFIDENCE("arena_pose_lost"),
    TORSO_UNSTABLE("arena_pose_shaking"),
    HANDS_NOT_GUARDED("arena_pose_raise_hands")
}

/**
 * Punching arm classification.
 */
enum class PunchArm {
    LEFT,
    RIGHT
}

/**
 * Punch detection Finite State Machine states.
 */
enum class PunchState {
    GUARD,
    EXTENDING,
    PEAK,
    RETRACTING,
    PUNCH_REGISTERED,
    COOLDOWN
}

/**
 * Event triggered when a full extension and retraction punch cycle is validated.
 */
data class PunchEvent(
    val arm: PunchArm,
    val timestampMs: Long,
    val peakAngle: Float,
    val peakVelocity: Float,
    val normalizedTravel: Float,
    val durationMs: Long
)

/**
 * User-selectable punch camera sensitivity tier.
 * Defaults to RESPONSIVE so shorter, faster morning punches register reliably.
 */
enum class SensitivityTier(val displayName: String, val description: String) {
    RESPONSIVE("Responsive", "Counts quick, shorter jabs and crosses toward the camera cleanly."),
    BALANCED("Balanced", "Classic boxing extension and retraction with moderate snap."),
    STRICT("Strict", "Requires full arm extension and tighter retraction form.")
}

/**
 * Per-user calibration profile captured by the 5-second camera calibration test.
 */
data class CalibrationProfile(
    val sensitivityTier: SensitivityTier = SensitivityTier.RESPONSIVE,
    val extensionScale: Float = 0.85f,
    val snapVelocityMin: Float = 0.58f,
    val measuredShoulderWidth: Float = 0.32f,
    val sampleCount: Int = 0,
    val calibratedAtMs: Long = 0L
) {
    val isCalibrated: Boolean get() = calibratedAtMs > 0L
}

/**
 * Configuration parameters for the punch detection FSM and anti-cheat checks.
 */
data class PunchDetectionConfig(
    val guardMaxAngle: Float = 122f,
    val peakMinAngle: Float = 132f,
    val retractionMaxAngle: Float = 134f,
    val minExtensionRatio: Float = 0.26f,
    val minForwardZTravel: Float = 0.24f,
    val minPunchVelocity: Float = 0.58f,
    val minPunchDurationMs: Long = 65L,
    val maxPunchDurationMs: Long = 2600L,
    val cooldownMs: Long = 120L,
    val smoothingAlpha: Float = 0.82f,
    val minLandmarkConfidence: Float = 0.35f,
    val torsoStabilityThreshold: Float = 0.48f,
    val minShoulderDistanceRatio: Float = 0.08f,
    val maxShoulderDistanceRatio: Float = 0.94f,
    val allowShortPunchSnap: Boolean = true
) {
    companion object {
        fun forDifficulty(difficulty: com.aistudio.knockoutalarm.model.Difficulty): PunchDetectionConfig {
            return when (difficulty) {
                com.aistudio.knockoutalarm.model.Difficulty.EASY -> PunchDetectionConfig(
                    guardMaxAngle = 126f,
                    peakMinAngle = 126f,
                    retractionMaxAngle = 138f,
                    minExtensionRatio = 0.22f,
                    minForwardZTravel = 0.20f,
                    minPunchVelocity = 0.48f,
                    minPunchDurationMs = 55L,
                    cooldownMs = 110L,
                    allowShortPunchSnap = true
                )
                com.aistudio.knockoutalarm.model.Difficulty.NORMAL -> PunchDetectionConfig(
                    guardMaxAngle = 122f,
                    peakMinAngle = 132f,
                    retractionMaxAngle = 134f,
                    minExtensionRatio = 0.26f,
                    minForwardZTravel = 0.24f,
                    minPunchVelocity = 0.58f,
                    minPunchDurationMs = 65L,
                    cooldownMs = 120L,
                    allowShortPunchSnap = true
                )
                com.aistudio.knockoutalarm.model.Difficulty.HARD -> PunchDetectionConfig(
                    guardMaxAngle = 112f,
                    peakMinAngle = 148f,
                    retractionMaxAngle = 120f,
                    minExtensionRatio = 0.42f,
                    minForwardZTravel = 0.38f,
                    minPunchVelocity = 0.95f,
                    minPunchDurationMs = 85L,
                    cooldownMs = 150L,
                    allowShortPunchSnap = false
                )
            }
        }

        fun forCalibration(
            difficulty: com.aistudio.knockoutalarm.model.Difficulty,
            profile: CalibrationProfile
        ): PunchDetectionConfig {
            val base = forDifficulty(difficulty)
            val tierScale = when (profile.sensitivityTier) {
                SensitivityTier.RESPONSIVE -> 0.85f
                SensitivityTier.BALANCED -> 1.05f
                SensitivityTier.STRICT -> 1.28f
            }
            val combinedScale = if (profile.isCalibrated) {
                (profile.extensionScale * tierScale).coerceIn(0.68f, 1.45f)
            } else {
                tierScale
            }
            val allowSnap = profile.sensitivityTier != SensitivityTier.STRICT &&
                difficulty != com.aistudio.knockoutalarm.model.Difficulty.HARD
            val velocityFloor = if (profile.isCalibrated) {
                (profile.snapVelocityMin * tierScale).coerceIn(0.40f, 1.35f)
            } else {
                (base.minPunchVelocity * tierScale).coerceIn(0.42f, 1.30f)
            }
            return base.copy(
                peakMinAngle = (base.peakMinAngle - if (profile.sensitivityTier == SensitivityTier.RESPONSIVE) 4f else 0f)
                    .coerceIn(120f, 158f),
                retractionMaxAngle = (base.retractionMaxAngle + if (profile.sensitivityTier == SensitivityTier.RESPONSIVE) 4f else 0f)
                    .coerceIn(115f, 142f),
                minExtensionRatio = (base.minExtensionRatio * combinedScale).coerceIn(0.18f, 0.56f),
                minForwardZTravel = (base.minForwardZTravel * combinedScale).coerceIn(0.16f, 0.50f),
                minPunchVelocity = velocityFloor,
                allowShortPunchSnap = allowSnap
            )
        }
    }
}

/**
 * Real-time telemetry emitted by the vision pipeline for HUD rendering.
 */
data class PunchTelemetry(
    val leftArmState: PunchState = PunchState.GUARD,
    val rightArmState: PunchState = PunchState.GUARD,
    val leftElbowAngle: Float = 90f,
    val rightElbowAngle: Float = 90f,
    val leftWristVelocity: Float = 0f,
    val rightWristVelocity: Float = 0f,
    val poseQuality: PoseQuality = PoseQuality.GOOD,
    val lastPunchArm: PunchArm? = null,
    val lastPunchTimestampMs: Long = 0L,
    val fps: Int = 30
)

/**
 * Push-up detection Finite State Machine states.
 */
enum class PushUpState {
    UP_PLANK,
    DESCENDING,
    BOTTOM,
    ASCENDING,
    REP_REGISTERED,
    COOLDOWN
}

/**
 * Event triggered when a full descent + lockout push-up rep is validated.
 */
data class PushUpEvent(
    val timestampMs: Long,
    val minElbowAngle: Float,
    val maxDropRatio: Float,
    val peakVelocity: Float,
    val durationMs: Long
)

/**
 * Configuration parameters for the push-up detection FSM and anti-cheat checks.
 */
data class PushUpDetectionConfig(
    val plankMinElbowAngle: Float = 148f,
    val bottomMaxElbowAngle: Float = 112f,
    val lockoutMinElbowAngle: Float = 145f,
    val minDropRatio: Float = 0.25f,
    val minRepDurationMs: Long = 300L,
    val maxRepDurationMs: Long = 6000L,
    val cooldownMs: Long = 180L,
    val smoothingAlpha: Float = 0.72f,
    val minLandmarkConfidence: Float = 0.40f,
    val torsoStabilityThreshold: Float = 0.45f,
    val minShoulderDistanceRatio: Float = 0.10f,
    val maxShoulderDistanceRatio: Float = 0.90f
) {
    fun toBaseQualityConfig(): PunchDetectionConfig = PunchDetectionConfig(
        smoothingAlpha = smoothingAlpha,
        minLandmarkConfidence = minLandmarkConfidence,
        torsoStabilityThreshold = torsoStabilityThreshold,
        minShoulderDistanceRatio = minShoulderDistanceRatio,
        maxShoulderDistanceRatio = maxShoulderDistanceRatio
    )

    companion object {
        fun forDifficulty(difficulty: com.aistudio.knockoutalarm.model.Difficulty): PushUpDetectionConfig {
            return when (difficulty) {
                com.aistudio.knockoutalarm.model.Difficulty.EASY -> PushUpDetectionConfig(
                    plankMinElbowAngle = 138f,
                    bottomMaxElbowAngle = 122f,
                    lockoutMinElbowAngle = 136f,
                    minDropRatio = 0.18f
                )
                com.aistudio.knockoutalarm.model.Difficulty.NORMAL -> PushUpDetectionConfig(
                    plankMinElbowAngle = 148f,
                    bottomMaxElbowAngle = 112f,
                    lockoutMinElbowAngle = 145f,
                    minDropRatio = 0.25f
                )
                com.aistudio.knockoutalarm.model.Difficulty.HARD -> PushUpDetectionConfig(
                    plankMinElbowAngle = 156f,
                    bottomMaxElbowAngle = 100f,
                    lockoutMinElbowAngle = 154f,
                    minDropRatio = 0.32f
                )
            }
        }
    }
}

/**
 * Real-time telemetry emitted by the push-up vision pipeline for HUD rendering.
 */
data class PushUpTelemetry(
    val state: PushUpState = PushUpState.UP_PLANK,
    val elbowAngle: Float = 170f,
    val dropRatio: Float = 0f,
    val verticalVelocity: Float = 0f,
    val poseQuality: PoseQuality = PoseQuality.GOOD,
    val lastRepTimestampMs: Long = 0L
)
