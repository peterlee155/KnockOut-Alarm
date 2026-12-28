package com.aistudio.knockoutalarm.vision

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin push-up detector implementing a full-rep Finite State Machine (FSM):
 * UP_PLANK -> DESCENDING -> BOTTOM -> ASCENDING -> REP_REGISTERED -> COOLDOWN -> UP_PLANK
 *
 * Validates both elbow flexion (angle bending from plank to bottom and locking back out)
 * and chest/shoulder vertical travel (shoulder drop or shoulder-to-wrist compression),
 * preventing head-bobbing or holding at the bottom from double-counting.
 */
class PushUpDetector(
    var config: PushUpDetectionConfig = PushUpDetectionConfig()
) {
    private val poseSmoother = PoseSmoother(config.smoothingAlpha)
    private val qualityEvaluator = PoseQualityEvaluator(config.toBaseQualityConfig())

    private var state: PushUpState = PushUpState.UP_PLANK
    private var stateEnterTimeMs: Long = 0L
    private var repStartTimeMs: Long = 0L

    private var hasPlankBaseline: Boolean = false
    private var plankShoulderY: Float = 0f
    private var plankWristShoulderGap: Float = 0f

    private var minElbowAngleReached: Float = 180f
    private var maxDropRatioReached: Float = 0f
    private var peakVelocityReached: Float = 0f

    private var previousShoulderMid: Point3D? = null
    private var previousTimestampMs: Long = 0L
    private var currentElbowAngle: Float = 170f
    private var currentDropRatio: Float = 0f
    private var currentVelocity: Float = 0f
    private var lastRepTimestampMs: Long = 0L

    fun processFrame(rawFrame: PoseFrame): Pair<PushUpEvent?, PushUpTelemetry> {
        val smoothed = poseSmoother.smooth(rawFrame)
        val quality = qualityEvaluator.evaluate(smoothed)
        val timestampMs = smoothed.timestampMs

        val ls = smoothed.get(PoseLandmarkType.LEFT_SHOULDER)
        val rs = smoothed.get(PoseLandmarkType.RIGHT_SHOULDER)
        val le = smoothed.get(PoseLandmarkType.LEFT_ELBOW)
        val re = smoothed.get(PoseLandmarkType.RIGHT_ELBOW)
        val lw = smoothed.get(PoseLandmarkType.LEFT_WRIST)
        val rw = smoothed.get(PoseLandmarkType.RIGHT_WRIST)

        var emittedEvent: PushUpEvent? = null

        if (ls != null && rs != null) {
            val shoulderWidth = JointMath.calculateShoulderWidth(ls, rs)
            val shoulderMid = Point3D(
                x = (ls.x + rs.x) / 2f,
                y = (ls.y + rs.y) / 2f,
                z = (ls.z + rs.z) / 2f,
                confidence = min(ls.confidence, rs.confidence),
                timestampMs = timestampMs
            )

            // Compute visible arm elbow angles
            val leftAngle = if (le != null && lw != null && min(le.confidence, lw.confidence) >= config.minLandmarkConfidence * 0.7f) {
                max(JointMath.calculateJointAngle(ls, le, lw), JointMath.calculateJointAngle3D(ls, le, lw))
            } else null

            val rightAngle = if (re != null && rw != null && min(re.confidence, rw.confidence) >= config.minLandmarkConfidence * 0.7f) {
                max(JointMath.calculateJointAngle(rs, re, rw), JointMath.calculateJointAngle3D(rs, re, rw))
            } else null

            val angles = listOfNotNull(leftAngle, rightAngle)
            val elbowAngle = if (angles.isNotEmpty()) angles.average().toFloat() else currentElbowAngle
            currentElbowAngle = elbowAngle

            // Compute average wrist Y when visible
            val wristsY = listOfNotNull(lw?.y, rw?.y)
            val avgWristY = if (wristsY.isNotEmpty()) wristsY.average().toFloat() else (shoulderMid.y + shoulderWidth)
            val currentWristShoulderGap = (avgWristY - shoulderMid.y) / shoulderWidth

            // Vertical speed of shoulder midpoint
            var velocity = 0f
            val prevMid = previousShoulderMid
            if (prevMid != null && previousTimestampMs > 0L) {
                val dt = timestampMs - previousTimestampMs
                if (dt in 5..350) {
                    velocity = abs(shoulderMid.y - prevMid.y) / shoulderWidth / (dt / 1000f)
                }
            }
            currentVelocity = velocity
            previousShoulderMid = shoulderMid
            previousTimestampMs = timestampMs

            if (quality == PoseQuality.TORSO_UNSTABLE ||
                quality == PoseQuality.BODY_NOT_VISIBLE ||
                quality == PoseQuality.TOO_CLOSE ||
                quality == PoseQuality.TOO_FAR ||
                quality == PoseQuality.LOW_CONFIDENCE ||
                angles.isEmpty()
            ) {
                if (state != PushUpState.UP_PLANK) {
                    state = PushUpState.UP_PLANK
                    stateEnterTimeMs = timestampMs
                }
            } else {
                val dropFromBaseline = if (hasPlankBaseline) {
                    (shoulderMid.y - plankShoulderY) / shoulderWidth
                } else 0f
                val compressionDrop = if (hasPlankBaseline) {
                    plankWristShoulderGap - currentWristShoulderGap
                } else 0f
                val dropRatio = max(0f, max(dropFromBaseline, compressionDrop))
                currentDropRatio = dropRatio

                when (state) {
                    PushUpState.UP_PLANK -> {
                        if (!hasPlankBaseline) {
                            plankShoulderY = shoulderMid.y
                            plankWristShoulderGap = currentWristShoulderGap
                            hasPlankBaseline = true
                        } else if (elbowAngle >= config.plankMinElbowAngle && velocity < 0.8f) {
                            plankShoulderY = 0.7f * plankShoulderY + 0.3f * shoulderMid.y
                            plankWristShoulderGap = 0.7f * plankWristShoulderGap + 0.3f * currentWristShoulderGap
                        }

                        minElbowAngleReached = elbowAngle
                        maxDropRatioReached = 0f
                        peakVelocityReached = 0f

                        val startedFlexing = elbowAngle < config.plankMinElbowAngle - 6f
                        val startedDropping = dropRatio > config.minDropRatio * 0.45f
                        if (startedFlexing || startedDropping) {
                            state = PushUpState.DESCENDING
                            stateEnterTimeMs = timestampMs
                            repStartTimeMs = timestampMs
                        }
                    }

                    PushUpState.DESCENDING -> {
                        minElbowAngleReached = min(minElbowAngleReached, elbowAngle)
                        maxDropRatioReached = max(maxDropRatioReached, dropRatio)
                        peakVelocityReached = max(peakVelocityReached, velocity)

                        val elapsed = timestampMs - repStartTimeMs
                        if (elapsed > config.maxRepDurationMs) {
                            state = PushUpState.UP_PLANK
                            stateEnterTimeMs = timestampMs
                        } else if (elbowAngle <= config.bottomMaxElbowAngle &&
                            maxDropRatioReached >= config.minDropRatio
                        ) {
                            state = PushUpState.BOTTOM
                            stateEnterTimeMs = timestampMs
                        } else if (elbowAngle >= config.plankMinElbowAngle &&
                            dropRatio < config.minDropRatio * 0.25f &&
                            elapsed > 250L
                        ) {
                            // Returned to plank without reaching full depth
                            state = PushUpState.UP_PLANK
                            stateEnterTimeMs = timestampMs
                        }
                    }

                    PushUpState.BOTTOM -> {
                        minElbowAngleReached = min(minElbowAngleReached, elbowAngle)
                        maxDropRatioReached = max(maxDropRatioReached, dropRatio)
                        peakVelocityReached = max(peakVelocityReached, velocity)

                        if (timestampMs - stateEnterTimeMs > 3000L) {
                            // Held at bottom too long; reset
                            state = PushUpState.UP_PLANK
                            stateEnterTimeMs = timestampMs
                        } else {
                            val pushingUp = elbowAngle > minElbowAngleReached + 10f ||
                                dropRatio < maxDropRatioReached - 0.08f
                            if (pushingUp) {
                                state = PushUpState.ASCENDING
                                stateEnterTimeMs = timestampMs
                            }
                        }
                    }

                    PushUpState.ASCENDING -> {
                        peakVelocityReached = max(peakVelocityReached, velocity)
                        val totalDuration = timestampMs - repStartTimeMs
                        if (totalDuration > config.maxRepDurationMs) {
                            state = PushUpState.UP_PLANK
                            stateEnterTimeMs = timestampMs
                        } else if (elbowAngle >= config.lockoutMinElbowAngle &&
                            dropRatio <= config.minDropRatio * 0.45f
                        ) {
                            if (totalDuration >= config.minRepDurationMs) {
                                state = PushUpState.REP_REGISTERED
                                stateEnterTimeMs = timestampMs
                                lastRepTimestampMs = timestampMs
                                emittedEvent = PushUpEvent(
                                    timestampMs = timestampMs,
                                    minElbowAngle = minElbowAngleReached,
                                    maxDropRatio = maxDropRatioReached,
                                    peakVelocity = peakVelocityReached,
                                    durationMs = totalDuration
                                )
                            } else {
                                state = PushUpState.UP_PLANK
                                stateEnterTimeMs = timestampMs
                            }
                        }
                    }

                    PushUpState.REP_REGISTERED -> {
                        state = PushUpState.COOLDOWN
                        stateEnterTimeMs = timestampMs
                    }

                    PushUpState.COOLDOWN -> {
                        if (timestampMs - stateEnterTimeMs >= config.cooldownMs) {
                            state = PushUpState.UP_PLANK
                            stateEnterTimeMs = timestampMs
                        }
                    }
                }
            }
        } else {
            if (state != PushUpState.UP_PLANK) {
                state = PushUpState.UP_PLANK
                stateEnterTimeMs = timestampMs
            }
        }

        val telemetry = PushUpTelemetry(
            state = state,
            elbowAngle = currentElbowAngle,
            dropRatio = currentDropRatio,
            verticalVelocity = currentVelocity,
            poseQuality = quality,
            lastRepTimestampMs = lastRepTimestampMs
        )
        return Pair(emittedEvent, telemetry)
    }

    fun reset() {
        poseSmoother.reset()
        qualityEvaluator.reset()
        state = PushUpState.UP_PLANK
        stateEnterTimeMs = 0L
        repStartTimeMs = 0L
        hasPlankBaseline = false
        plankShoulderY = 0f
        plankWristShoulderGap = 0f
        minElbowAngleReached = 180f
        maxDropRatioReached = 0f
        peakVelocityReached = 0f
        previousShoulderMid = null
        previousTimestampMs = 0L
        currentElbowAngle = 170f
        currentDropRatio = 0f
        currentVelocity = 0f
        lastRepTimestampMs = 0L
    }
}
