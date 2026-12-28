package com.aistudio.knockoutalarm.vision

import kotlin.math.max

/**
 * Pure Kotlin punch detector implementing independent dual-arm Finite State Machines (FSM).
 *
 * Enforces legitimate boxing punches:
 * GUARD -> EXTENDING -> PEAK -> RETRACTING -> PUNCH_REGISTERED -> COOLDOWN -> GUARD
 *
 * Supports both 2D planar extensions and 3D straight punches directly toward the front camera.
 * Requires a full extension AND retraction cycle with velocity, extension, and duration verification.
 */
class PunchDetector(
    var config: PunchDetectionConfig = PunchDetectionConfig()
) {
    private val poseSmoother = PoseSmoother(config.smoothingAlpha)
    private val qualityEvaluator = PoseQualityEvaluator(config)

    private val leftArmTracker = ArmTracker(PunchArm.LEFT)
    private val rightArmTracker = ArmTracker(PunchArm.RIGHT)

    private var lastGlobalPunchTimestampMs: Long = 0L
    private var lastGlobalPunchArm: PunchArm? = null

    private inner class ArmTracker(val arm: PunchArm) {
        var state: PunchState = PunchState.GUARD
        var stateEnterTimeMs: Long = 0L
        var extensionStartTimeMs: Long = 0L

        var hasGuardBaseline: Boolean = false
        var guardWristDist: Float = 0f
        var guardForwardZ: Float = 0f

        var peakAngleReached: Float = 0f
        var peakVelocityReached: Float = 0f
        var maxTravelReached: Float = 0f
        var maxForwardZTravelReached: Float = 0f
        var peakWasZDriven: Boolean = false

        var previousWrist: Point3D? = null
        var previousTimestampMs: Long = 0L
        var currentElbowAngle: Float = 90f
        var currentWristVelocity: Float = 0f
        var lastGoodArmTimestampMs: Long = 0L
        var consecutiveUnstableFrames: Int = 0

        fun reset() {
            state = PunchState.GUARD
            stateEnterTimeMs = 0L
            extensionStartTimeMs = 0L
            hasGuardBaseline = false
            guardWristDist = 0f
            guardForwardZ = 0f
            peakAngleReached = 0f
            peakVelocityReached = 0f
            maxTravelReached = 0f
            maxForwardZTravelReached = 0f
            peakWasZDriven = false
            previousWrist = null
            previousTimestampMs = 0L
            currentElbowAngle = 90f
            currentWristVelocity = 0f
            lastGoodArmTimestampMs = 0L
            consecutiveUnstableFrames = 0
        }

        fun update(
            shoulder: Point3D,
            elbow: Point3D?,
            wrist: Point3D?,
            shoulderWidth: Float,
            timestampMs: Long,
            quality: PoseQuality
        ): PunchEvent? {
            if (elbow == null || wrist == null) {
                if (state != PunchState.GUARD && (timestampMs - lastGoodArmTimestampMs > 260L)) {
                    state = PunchState.GUARD
                    stateEnterTimeMs = timestampMs
                }
                return null
            }

            // Use the stronger of 2D and 3D elbow angles to avoid foreshortening loss when punching at camera
            val angle2D = JointMath.calculateJointAngle(shoulder, elbow, wrist)
            val angle3D = JointMath.calculateJointAngle3D(shoulder, elbow, wrist)
            val angle = max(angle2D, angle3D)
            currentElbowAngle = angle

            // Compute 3D velocity (captures both planar and forward-Z camera punches)
            val prevW = previousWrist
            val prevTime = previousTimestampMs
            var velocity = 0f
            if (prevW != null && prevTime > 0L) {
                val dtMs = timestampMs - prevTime
                if (dtMs in 5..400) {
                    velocity = JointMath.calculateVelocity3D(wrist, prevW, dtMs, shoulderWidth)
                }
            }
            currentWristVelocity = velocity
            previousWrist = wrist
            previousTimestampMs = timestampMs

            // Per-arm confidence with generous motion-blur grace window (~260ms) so fast punches stay tracked
            val armConfidence = minOf(elbow.confidence, wrist.confidence)
            val armConfident = armConfidence >= config.minLandmarkConfidence * 0.65f
            if (armConfident) {
                lastGoodArmTimestampMs = timestampMs
            }

            if (quality == PoseQuality.TORSO_UNSTABLE) {
                consecutiveUnstableFrames++
                // Allow brief shoulder rotation during real crosses; only reset on sustained phone shake
                if (consecutiveUnstableFrames >= 3 && state != PunchState.GUARD) {
                    state = PunchState.GUARD
                    stateEnterTimeMs = timestampMs
                }
                return null
            } else {
                consecutiveUnstableFrames = 0
            }

            if (quality == PoseQuality.BODY_NOT_VISIBLE ||
                quality == PoseQuality.TOO_CLOSE ||
                quality == PoseQuality.TOO_FAR ||
                quality == PoseQuality.LOW_CONFIDENCE
            ) {
                if (state != PunchState.GUARD && (timestampMs - lastGoodArmTimestampMs > 260L)) {
                    state = PunchState.GUARD
                    stateEnterTimeMs = timestampMs
                }
                return null
            }

            if (!armConfident && (timestampMs - lastGoodArmTimestampMs > 260L)) {
                if (state != PunchState.GUARD) {
                    state = PunchState.GUARD
                    stateEnterTimeMs = timestampMs
                }
                return null
            }

            val currentWristDist = JointMath.normalizedWristDistance3D(wrist, shoulder, shoulderWidth)
            val currentForwardZ = JointMath.normalizedForwardZ(wrist, shoulder, shoulderWidth)
            var eventToEmit: PunchEvent? = null

            when (state) {
                PunchState.GUARD -> {
                    if (!hasGuardBaseline) {
                        // Clamp initial baseline so starting with hands forward doesn't starve punch travel
                        guardWristDist = currentWristDist.coerceAtMost(0.95f)
                        guardForwardZ = currentForwardZ.coerceAtMost(0.35f)
                        hasGuardBaseline = true
                    } else if (angle <= config.guardMaxAngle + 6f && velocity < config.minPunchVelocity * 0.65f) {
                        // Calm guard adaptation; gently tracks closer guard quickly to prevent drift lockout
                        val blend = if (currentWristDist < guardWristDist) 0.45f else 0.25f
                        guardWristDist = ((1f - blend) * guardWristDist + blend * currentWristDist).coerceAtMost(1.05f)
                        guardForwardZ = ((1f - blend) * guardForwardZ + blend * currentForwardZ).coerceAtMost(0.45f)
                    }

                    peakVelocityReached = 0f
                    peakAngleReached = 0f
                    maxTravelReached = 0f
                    maxForwardZTravelReached = 0f
                    peakWasZDriven = false

                    val isExtendingAngle = angle > config.guardMaxAngle + 3f
                    val isExtendingForwardZ = currentForwardZ > guardForwardZ + 0.09f
                    val hasPunchVelocity = velocity >= config.minPunchVelocity * 0.42f
                    val isMovingOutward = currentWristDist > guardWristDist + 0.07f

                    if ((isExtendingAngle || isExtendingForwardZ || (config.allowShortPunchSnap && hasPunchVelocity && isMovingOutward)) &&
                        (isMovingOutward || isExtendingForwardZ || hasPunchVelocity)
                    ) {
                        state = PunchState.EXTENDING
                        stateEnterTimeMs = timestampMs
                        extensionStartTimeMs = timestampMs
                        peakVelocityReached = velocity
                        peakAngleReached = angle
                        maxTravelReached = max(0f, currentWristDist - guardWristDist)
                        maxForwardZTravelReached = max(0f, currentForwardZ - guardForwardZ)
                    }
                }

                PunchState.EXTENDING -> {
                    peakVelocityReached = max(peakVelocityReached, velocity)
                    peakAngleReached = max(peakAngleReached, angle)
                    val travel = currentWristDist - guardWristDist
                    val forwardZTravel = currentForwardZ - guardForwardZ
                    maxTravelReached = max(maxTravelReached, travel)
                    maxForwardZTravelReached = max(maxForwardZTravelReached, forwardZTravel)

                    val timeInExtension = timestampMs - extensionStartTimeMs
                    if (timeInExtension > config.maxPunchDurationMs) {
                        state = PunchState.GUARD
                        stateEnterTimeMs = timestampMs
                        return null
                    }

                    val reachedAnglePeak = peakAngleReached >= config.peakMinAngle
                    val reachedZPeak = maxForwardZTravelReached >= config.minForwardZTravel
                    val reachedMinTravel = maxTravelReached >= config.minExtensionRatio
                    val reachedMinVelocity = peakVelocityReached >= config.minPunchVelocity

                    val standardPeak = (reachedAnglePeak || reachedZPeak) && reachedMinTravel && reachedMinVelocity
                    // Short/fast camera punch snap: avoids dropping quick home jabs when ML Kit foreshortens one axis
                    val shortSnapPeak = config.allowShortPunchSnap &&
                        peakVelocityReached >= config.minPunchVelocity * 1.15f &&
                        (maxTravelReached >= config.minExtensionRatio * 0.78f || maxForwardZTravelReached >= config.minForwardZTravel * 0.78f) &&
                        (peakAngleReached >= config.guardMaxAngle + 8f || maxForwardZTravelReached >= config.minForwardZTravel * 0.85f)

                    if (standardPeak || shortSnapPeak) {
                        peakWasZDriven = (reachedZPeak || maxForwardZTravelReached >= config.minForwardZTravel * 0.78f) && !reachedAnglePeak
                        state = PunchState.PEAK
                        stateEnterTimeMs = timestampMs
                    } else if (angle < config.guardMaxAngle - 4f &&
                        forwardZTravel < 0.08f &&
                        travel < config.minExtensionRatio * 0.45f &&
                        timeInExtension > 200L
                    ) {
                        state = PunchState.GUARD
                        stateEnterTimeMs = timestampMs
                    }
                }

                PunchState.PEAK -> {
                    peakVelocityReached = max(peakVelocityReached, velocity)
                    peakAngleReached = max(peakAngleReached, angle)
                    val currentTravel = currentWristDist - guardWristDist
                    val currentZTravel = currentForwardZ - guardForwardZ
                    maxTravelReached = max(maxTravelReached, currentTravel)
                    maxForwardZTravelReached = max(maxForwardZTravelReached, currentZTravel)

                    val timeAtPeak = timestampMs - stateEnterTimeMs
                    if (timeAtPeak > 1600L) {
                        state = PunchState.GUARD
                        stateEnterTimeMs = timestampMs
                        return null
                    }

                    val dropThreshold = if (config.allowShortPunchSnap) 0.09f else 0.14f
                    val angleDrop = if (config.allowShortPunchSnap) 8f else 12f
                    val angleRetracting = if (!peakWasZDriven && peakAngleReached >= config.peakMinAngle) {
                        angle < peakAngleReached - angleDrop || angle < config.peakMinAngle - angleDrop
                    } else {
                        angle < peakAngleReached - angleDrop
                    }
                    val isRetracting = angleRetracting ||
                        currentTravel < maxTravelReached - dropThreshold ||
                        (peakWasZDriven && currentZTravel < maxForwardZTravelReached - dropThreshold)

                    if (isRetracting) {
                        state = PunchState.RETRACTING
                        stateEnterTimeMs = timestampMs
                    }
                }

                PunchState.RETRACTING -> {
                    val totalDuration = timestampMs - extensionStartTimeMs
                    if (totalDuration > config.maxPunchDurationMs) {
                        state = PunchState.GUARD
                        stateEnterTimeMs = timestampMs
                        return null
                    }

                    val currentTravel = currentWristDist - guardWristDist
                    val currentZTravel = currentForwardZ - guardForwardZ
                    val zReturned = currentZTravel <= maxOf(config.minForwardZTravel * 0.55f, maxForwardZTravelReached * 0.35f) &&
                        currentTravel <= maxOf(config.minExtensionRatio * 0.80f, maxTravelReached * 0.45f)
                    val returnedByAngle = if (peakWasZDriven) {
                        angle <= config.retractionMaxAngle && zReturned
                    } else {
                        angle <= config.retractionMaxAngle
                    }
                    val returnedByZ = peakWasZDriven && zReturned
                    val returnedByPullback = config.allowShortPunchSnap &&
                        currentTravel <= maxTravelReached * 0.50f &&
                        currentTravel <= config.minExtensionRatio * 0.72f

                    if (returnedByAngle || returnedByZ || returnedByPullback) {
                        if (totalDuration >= config.minPunchDurationMs) {
                            state = PunchState.PUNCH_REGISTERED
                            stateEnterTimeMs = timestampMs

                            eventToEmit = PunchEvent(
                                arm = arm,
                                timestampMs = timestampMs,
                                peakAngle = peakAngleReached,
                                peakVelocity = peakVelocityReached,
                                normalizedTravel = max(maxTravelReached, maxForwardZTravelReached),
                                durationMs = totalDuration
                            )
                        } else {
                            state = PunchState.GUARD
                            stateEnterTimeMs = timestampMs
                        }
                    }
                }

                PunchState.PUNCH_REGISTERED -> {
                    state = PunchState.COOLDOWN
                    stateEnterTimeMs = timestampMs
                }

                PunchState.COOLDOWN -> {
                    if (timestampMs - stateEnterTimeMs >= config.cooldownMs) {
                        state = PunchState.GUARD
                        stateEnterTimeMs = timestampMs
                    }
                }
            }

            return eventToEmit
        }
    }

    fun processFrame(rawFrame: PoseFrame): Pair<PunchEvent?, PunchTelemetry> {
        val smoothedFrame = poseSmoother.smooth(rawFrame)
        val quality = qualityEvaluator.evaluate(smoothedFrame)

        val leftShoulder = smoothedFrame.get(PoseLandmarkType.LEFT_SHOULDER)
        val rightShoulder = smoothedFrame.get(PoseLandmarkType.RIGHT_SHOULDER)
        val leftElbow = smoothedFrame.get(PoseLandmarkType.LEFT_ELBOW)
        val rightElbow = smoothedFrame.get(PoseLandmarkType.RIGHT_ELBOW)
        val leftWrist = smoothedFrame.get(PoseLandmarkType.LEFT_WRIST)
        val rightWrist = smoothedFrame.get(PoseLandmarkType.RIGHT_WRIST)

        var detectedEvent: PunchEvent? = null

        if (leftShoulder != null && rightShoulder != null) {
            val shoulderWidth = JointMath.calculateShoulderWidth(leftShoulder, rightShoulder)

            val leftEvent = leftArmTracker.update(
                leftShoulder, leftElbow, leftWrist,
                shoulderWidth, smoothedFrame.timestampMs, quality
            )
            val rightEvent = rightArmTracker.update(
                rightShoulder, rightElbow, rightWrist,
                shoulderWidth, smoothedFrame.timestampMs, quality
            )

            // Evaluate candidate punch events without silently dropping alternating combos
            val candidates = listOfNotNull(leftEvent, rightEvent)
            for (candidate in candidates) {
                val timeSinceLastPunch = candidate.timestampMs - lastGlobalPunchTimestampMs
                if (timeSinceLastPunch >= 120L || lastGlobalPunchArm != candidate.arm) {
                    detectedEvent = candidate
                    lastGlobalPunchTimestampMs = candidate.timestampMs
                    lastGlobalPunchArm = candidate.arm
                    break
                }
            }
        }

        val telemetry = PunchTelemetry(
            leftArmState = leftArmTracker.state,
            rightArmState = rightArmTracker.state,
            leftElbowAngle = leftArmTracker.currentElbowAngle,
            rightElbowAngle = rightArmTracker.currentElbowAngle,
            leftWristVelocity = leftArmTracker.currentWristVelocity,
            rightWristVelocity = rightArmTracker.currentWristVelocity,
            poseQuality = quality,
            lastPunchArm = lastGlobalPunchArm,
            lastPunchTimestampMs = lastGlobalPunchTimestampMs
        )

        return Pair(detectedEvent, telemetry)
    }

    fun reset() {
        poseSmoother.reset()
        qualityEvaluator.reset()
        leftArmTracker.reset()
        rightArmTracker.reset()
        lastGlobalPunchTimestampMs = 0L
        lastGlobalPunchArm = null
    }
}
