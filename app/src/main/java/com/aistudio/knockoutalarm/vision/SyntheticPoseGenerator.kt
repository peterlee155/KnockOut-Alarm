package com.aistudio.knockoutalarm.vision

/**
 * Generates synthetic landmark sequences for unit testing and simulator test sparring.
 */
object SyntheticPoseGenerator {

    /**
     * Base neutral guard stance.
     * User is centered with hands up near chin.
     */
    fun createGuardFrame(timestampMs: Long, confidence: Float = 0.95f): PoseFrame {
        val landmarks = mapOf(
            PoseLandmarkType.NOSE to Point3D(0.50f, 0.25f, 0f, confidence, timestampMs),
            PoseLandmarkType.LEFT_SHOULDER to Point3D(0.38f, 0.38f, 0f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_SHOULDER to Point3D(0.62f, 0.38f, 0f, confidence, timestampMs),
            // Guard: elbows down, wrists up near chin
            PoseLandmarkType.LEFT_ELBOW to Point3D(0.38f, 0.52f, 0.05f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_ELBOW to Point3D(0.62f, 0.52f, 0.05f, confidence, timestampMs),
            PoseLandmarkType.LEFT_WRIST to Point3D(0.38f, 0.38f, 0.10f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_WRIST to Point3D(0.62f, 0.38f, 0.10f, confidence, timestampMs),
            PoseLandmarkType.LEFT_HIP to Point3D(0.42f, 0.75f, 0f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_HIP to Point3D(0.58f, 0.75f, 0f, confidence, timestampMs)
        )
        return PoseFrame(landmarks, timestampMs)
    }

    /**
     * Generates a realistic sequence of frames for a boxing punch (Jab or Cross).
     * Follows: Guard -> Extension -> Peak strike (160-180° elbow) -> Retraction (<100° elbow) -> Guard
     */
    fun generatePunchSequence(
        arm: PunchArm,
        startMs: Long = 1000L,
        durationMs: Long = 320L,
        peakAngle: Float = 170f,
        frameCount: Int = 14
    ): List<PoseFrame> {
        val frames = mutableListOf<PoseFrame>()
        val dt = durationMs / frameCount
        val sx = if (arm == PunchArm.LEFT) 0.38f else 0.62f

        for (i in 0 until frameCount) {
            val t = i.toFloat() / (frameCount - 1) // 0.0 -> 1.0
            val time = startMs + (i * dt)

            // Bell curve stroke progress: 0.0 -> 1.0 (at midpoint) -> 0.0
            val strokeProgress = if (t <= 0.5f) {
                t * 2f
            } else {
                (1f - t) * 2f
            }

            // At strokeProgress = 0 (guard):
            // Elbow = (sx, 0.52), Wrist = (sx, 0.38)
            // At strokeProgress = 1 (peak extension):
            // Elbow = (sx, 0.50), Wrist = (sx, 0.66)
            // Vector Shoulder-Elbow = (0, -0.12), Vector Wrist-Elbow = (0, +0.16) -> 180° straight arm!
            val curElbowY = 0.52f - (0.02f * strokeProgress)
            val curWristY = 0.38f + (0.28f * strokeProgress)
            val curWristZ = -0.30f * strokeProgress

            val landmarks = mutableMapOf<PoseLandmarkType, Point3D>()
            landmarks[PoseLandmarkType.NOSE] = Point3D(0.50f, 0.25f, 0f, 0.95f, time)
            landmarks[PoseLandmarkType.LEFT_SHOULDER] = Point3D(0.38f, 0.38f, 0f, 0.95f, time)
            landmarks[PoseLandmarkType.RIGHT_SHOULDER] = Point3D(0.62f, 0.38f, 0f, 0.95f, time)
            landmarks[PoseLandmarkType.LEFT_HIP] = Point3D(0.42f, 0.75f, 0f, 0.95f, time)
            landmarks[PoseLandmarkType.RIGHT_HIP] = Point3D(0.58f, 0.75f, 0f, 0.95f, time)

            if (arm == PunchArm.LEFT) {
                landmarks[PoseLandmarkType.LEFT_ELBOW] = Point3D(sx, curElbowY, 0.02f, 0.95f, time)
                landmarks[PoseLandmarkType.LEFT_WRIST] = Point3D(sx, curWristY, curWristZ, 0.95f, time)
                // Right arm in guard
                landmarks[PoseLandmarkType.RIGHT_ELBOW] = Point3D(0.62f, 0.52f, 0.05f, 0.95f, time)
                landmarks[PoseLandmarkType.RIGHT_WRIST] = Point3D(0.62f, 0.38f, 0.10f, 0.95f, time)
            } else {
                landmarks[PoseLandmarkType.RIGHT_ELBOW] = Point3D(sx, curElbowY, 0.02f, 0.95f, time)
                landmarks[PoseLandmarkType.RIGHT_WRIST] = Point3D(sx, curWristY, curWristZ, 0.95f, time)
                // Left arm in guard
                landmarks[PoseLandmarkType.LEFT_ELBOW] = Point3D(0.38f, 0.52f, 0.05f, 0.95f, time)
                landmarks[PoseLandmarkType.LEFT_WRIST] = Point3D(0.38f, 0.38f, 0.10f, 0.95f, time)
            }

            frames.add(PoseFrame(landmarks, time))
        }

        return frames
    }

    /**
     * Generates a sequence where the user extends arm and holds it extended without retracting.
     */
    fun generateHeldExtendedSequence(arm: PunchArm, startMs: Long = 1000L): List<PoseFrame> {
        val extension = generatePunchSequence(arm, startMs, 200L, 170f, 7).take(5)
        val heldFrames = mutableListOf<PoseFrame>()
        val peakFrame = extension.last()
        for (i in 1..10) {
            val t = startMs + 200L + (i * 100L)
            heldFrames.add(PoseFrame(peakFrame.landmarks, t))
        }
        return extension + heldFrames
    }

    /**
     * Generates a twitch / jitter where wrist barely moves (under distance threshold).
     */
    fun generateWristTwitchSequence(arm: PunchArm, startMs: Long = 1000L): List<PoseFrame> {
        val frames = mutableListOf<PoseFrame>()
        for (i in 0..5) {
            val time = startMs + (i * 30L)
            val base = createGuardFrame(time)
            val modified = base.landmarks.toMutableMap()
            val wristType = if (arm == PunchArm.LEFT) PoseLandmarkType.LEFT_WRIST else PoseLandmarkType.RIGHT_WRIST
            val oldW = modified[wristType]!!
            modified[wristType] = oldW.copy(x = oldW.x + 0.01f * (i % 2))
            frames.add(PoseFrame(modified, time))
        }
        return frames
    }

    /**
     * Generates phone shake simulation where entire body violently shifts back and forth.
     */
    fun generatePhoneShakeSequence(startMs: Long = 1000L): List<PoseFrame> {
        val frames = mutableListOf<PoseFrame>()
        for (i in 0..8) {
            val time = startMs + (i * 30L)
            val base = createGuardFrame(time)
            val shift = if (i % 2 == 0) 0.25f else -0.25f
            val shifted = base.landmarks.mapValues { (_, pt) ->
                pt.copy(x = pt.x + shift)
            }
            frames.add(PoseFrame(shifted, time))
        }
        return frames
    }

    /**
     * Top plank position for push-ups: straight locked-out arms, shoulders above wrists.
     */
    fun createPlankFrame(timestampMs: Long, confidence: Float = 0.95f): PoseFrame {
        val landmarks = mapOf(
            PoseLandmarkType.NOSE to Point3D(0.50f, 0.25f, 0f, confidence, timestampMs),
            PoseLandmarkType.LEFT_SHOULDER to Point3D(0.36f, 0.35f, 0f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_SHOULDER to Point3D(0.64f, 0.35f, 0f, confidence, timestampMs),
            PoseLandmarkType.LEFT_ELBOW to Point3D(0.34f, 0.53f, 0.04f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_ELBOW to Point3D(0.66f, 0.53f, 0.04f, confidence, timestampMs),
            PoseLandmarkType.LEFT_WRIST to Point3D(0.34f, 0.72f, 0.06f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_WRIST to Point3D(0.66f, 0.72f, 0.06f, confidence, timestampMs),
            PoseLandmarkType.LEFT_HIP to Point3D(0.42f, 0.72f, 0.15f, confidence, timestampMs),
            PoseLandmarkType.RIGHT_HIP to Point3D(0.58f, 0.72f, 0.15f, confidence, timestampMs)
        )
        return PoseFrame(landmarks, timestampMs)
    }

    /**
     * Generates a realistic full push-up repetition:
     * Top plank (~172 deg elbow) -> Bottom chest-near-floor (~75 deg elbow) -> Top plank lockout.
     */
    fun generatePushUpSequence(
        startMs: Long = 1000L,
        durationMs: Long = 900L,
        frameCount: Int = 20
    ): List<PoseFrame> {
        val frames = mutableListOf<PoseFrame>()
        val dt = durationMs / frameCount
        for (i in 0 until frameCount) {
            val t = i.toFloat() / (frameCount - 1)
            val depth = if (t <= 0.5f) t * 2f else (1f - t) * 2f
            val time = startMs + (i * dt)

            val shoulderY = 0.35f + (0.18f * depth)
            val shoulderZ = -0.06f * depth
            val noseY = 0.25f + (0.18f * depth)
            val noseZ = -0.08f * depth
            val leftElbowX = 0.34f - (0.10f * depth)
            val rightElbowX = 0.66f + (0.10f * depth)
            val elbowY = 0.53f + (0.02f * depth)
            val elbowZ = 0.04f + (0.04f * depth)

            val landmarks = mapOf(
                PoseLandmarkType.NOSE to Point3D(0.50f, noseY, noseZ, 0.95f, time),
                PoseLandmarkType.LEFT_SHOULDER to Point3D(0.36f, shoulderY, shoulderZ, 0.95f, time),
                PoseLandmarkType.RIGHT_SHOULDER to Point3D(0.64f, shoulderY, shoulderZ, 0.95f, time),
                PoseLandmarkType.LEFT_ELBOW to Point3D(leftElbowX, elbowY, elbowZ, 0.95f, time),
                PoseLandmarkType.RIGHT_ELBOW to Point3D(rightElbowX, elbowY, elbowZ, 0.95f, time),
                PoseLandmarkType.LEFT_WRIST to Point3D(0.34f, 0.72f, 0.06f, 0.95f, time),
                PoseLandmarkType.RIGHT_WRIST to Point3D(0.66f, 0.72f, 0.06f, 0.95f, time),
                PoseLandmarkType.LEFT_HIP to Point3D(0.42f, 0.72f + 0.04f * depth, 0.15f, 0.95f, time),
                PoseLandmarkType.RIGHT_HIP to Point3D(0.58f, 0.72f + 0.04f * depth, 0.15f, 0.95f, time)
            )
            frames.add(PoseFrame(landmarks, time))
        }
        return frames
    }

    /**
     * Generates a push-up descent where the user holds at the bottom without pushing back up.
     */
    fun generateHeldBottomPushUpSequence(startMs: Long = 1000L): List<PoseFrame> {
        val descent = generatePushUpSequence(startMs, 700L, 16).take(9)
        val bottomFrame = descent.last()
        val held = (1..10).map { i ->
            PoseFrame(bottomFrame.landmarks, startMs + 500L + (i * 120L))
        }
        return descent + held
    }

    /**
     * Generates a shallow head/shoulder bob without sufficient depth or elbow bend.
     */
    fun generateShallowBobSequence(startMs: Long = 1000L): List<PoseFrame> {
        val frames = mutableListOf<PoseFrame>()
        for (i in 0..10) {
            val time = startMs + (i * 60L)
            val wobble = if (i in 3..7) 0.03f else 0f
            val base = createPlankFrame(time).landmarks.toMutableMap()
            base[PoseLandmarkType.NOSE] = base[PoseLandmarkType.NOSE]!!.copy(y = 0.25f + wobble)
            base[PoseLandmarkType.LEFT_SHOULDER] = base[PoseLandmarkType.LEFT_SHOULDER]!!.copy(y = 0.35f + wobble * 0.5f)
            base[PoseLandmarkType.RIGHT_SHOULDER] = base[PoseLandmarkType.RIGHT_SHOULDER]!!.copy(y = 0.35f + wobble * 0.5f)
            frames.add(PoseFrame(base, time))
        }
        return frames
    }
}
