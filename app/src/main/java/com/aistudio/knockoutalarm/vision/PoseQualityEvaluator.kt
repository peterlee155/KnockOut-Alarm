package com.aistudio.knockoutalarm.vision

/**
 * Anti-cheat evaluator ensuring physical presence and rejecting phone shaking or false postures.
 */
class PoseQualityEvaluator(private val config: PunchDetectionConfig) {

    private var previousTorsoMidpoint: Point3D? = null
    private var previousTimestampMs: Long = 0L

    fun evaluate(frame: PoseFrame): PoseQuality {
        val leftShoulder = frame.get(PoseLandmarkType.LEFT_SHOULDER)
        val rightShoulder = frame.get(PoseLandmarkType.RIGHT_SHOULDER)
        val leftElbow = frame.get(PoseLandmarkType.LEFT_ELBOW)
        val rightElbow = frame.get(PoseLandmarkType.RIGHT_ELBOW)
        val leftWrist = frame.get(PoseLandmarkType.LEFT_WRIST)
        val rightWrist = frame.get(PoseLandmarkType.RIGHT_WRIST)

        // 1. Mandatory shoulders check; at least one arm must be visible for punch tracking
        val leftArmVisible = leftElbow != null && leftWrist != null
        val rightArmVisible = rightElbow != null && rightWrist != null
        if (leftShoulder == null || rightShoulder == null || (!leftArmVisible && !rightArmVisible)) {
            return PoseQuality.BODY_NOT_VISIBLE
        }

        // 2. Confidence check:
        // Shoulders must be confidently tracked, and at least one arm (elbow + wrist) must meet threshold.
        // This prevents a single occluded rear wrist during a punch from failing the entire frame.
        val shouldersLowConf = leftShoulder.confidence < config.minLandmarkConfidence ||
            rightShoulder.confidence < config.minLandmarkConfidence

        val leftArmConf = if (leftElbow != null && leftWrist != null) {
            minOf(leftElbow.confidence, leftWrist.confidence)
        } else 0f

        val rightArmConf = if (rightElbow != null && rightWrist != null) {
            minOf(rightElbow.confidence, rightWrist.confidence)
        } else 0f

        if (shouldersLowConf || (leftArmConf < config.minLandmarkConfidence && rightArmConf < config.minLandmarkConfidence)) {
            return PoseQuality.LOW_CONFIDENCE
        }

        // 3. Distance / Screen occupancy check
        val shoulderWidth = JointMath.calculateShoulderWidth(leftShoulder, rightShoulder)
        if (shoulderWidth < config.minShoulderDistanceRatio) {
            return PoseQuality.TOO_FAR
        }
        if (shoulderWidth > config.maxShoulderDistanceRatio) {
            return PoseQuality.TOO_CLOSE
        }

        // 4. Torso stability / Phone shake rejection
        val currentTorsoMidpoint = Point3D(
            x = (leftShoulder.x + rightShoulder.x) / 2f,
            y = (leftShoulder.y + rightShoulder.y) / 2f,
            z = (leftShoulder.z + rightShoulder.z) / 2f,
            timestampMs = frame.timestampMs
        )

        val prevTorso = previousTorsoMidpoint
        val prevTime = previousTimestampMs
        var isTorsoUnstable = false

        if (prevTorso != null && prevTime > 0L) {
            val dtMs = frame.timestampMs - prevTime
            if (dtMs in 10..400) {
                val torsoShiftVelocity = JointMath.calculateVelocity(
                    currentTorsoMidpoint,
                    prevTorso,
                    dtMs,
                    shoulderWidth
                )
                if (torsoShiftVelocity > config.torsoStabilityThreshold * 10f) {
                    isTorsoUnstable = true
                }
            }
        }

        previousTorsoMidpoint = currentTorsoMidpoint
        previousTimestampMs = frame.timestampMs

        if (isTorsoUnstable) {
            return PoseQuality.TORSO_UNSTABLE
        }

        return PoseQuality.GOOD
    }

    fun reset() {
        previousTorsoMidpoint = null
        previousTimestampMs = 0L
    }
}
