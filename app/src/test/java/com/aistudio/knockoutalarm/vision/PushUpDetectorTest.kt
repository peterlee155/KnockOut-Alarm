package com.aistudio.knockoutalarm.vision

import com.aistudio.knockoutalarm.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PushUpDetectorTest {

    private lateinit var detector: PushUpDetector

    @Before
    fun setUp() {
        detector = PushUpDetector(PushUpDetectionConfig.forDifficulty(Difficulty.NORMAL))
    }

    @Test
    fun testValidPushUpRepRegisters() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(200L))

        val repFrames = SyntheticPoseGenerator.generatePushUpSequence(
            startMs = 300L,
            durationMs = 900L,
            frameCount = 20
        )

        var registeredEvent: PushUpEvent? = null
        for (frame in repFrames) {
            val (ev, _) = detector.processFrame(frame)
            if (ev != null) registeredEvent = ev
        }

        assertNotNull("Valid full push-up repetition must register", registeredEvent)
        assertTrue("Min elbow angle must show flexion", registeredEvent!!.minElbowAngle <= 112f)
        assertTrue("Shoulder drop ratio must exceed threshold", registeredEvent.maxDropRatio >= 0.25f)
    }

    @Test
    fun testConsecutivePushUpSet() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(200L))

        var repCount = 0
        var t = 300L
        for (rep in 1..3) {
            val frames = SyntheticPoseGenerator.generatePushUpSequence(startMs = t, durationMs = 800L, frameCount = 18)
            for (f in frames) {
                val (ev, _) = detector.processFrame(f)
                if (ev != null) repCount++
            }
            t += 900L
            detector.processFrame(SyntheticPoseGenerator.createPlankFrame(t))
            detector.processFrame(SyntheticPoseGenerator.createPlankFrame(t + 150L))
            t += 250L
        }

        assertEquals("Three consecutive push-ups should count 3 reps", 3, repCount)
    }

    @Test
    fun testHeldBottomDoesNotRegisterWithoutLockout() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(200L))

        val held = SyntheticPoseGenerator.generateHeldBottomPushUpSequence(startMs = 300L)
        var repCount = 0
        for (frame in held) {
            val (ev, _) = detector.processFrame(frame)
            if (ev != null) repCount++
        }

        assertEquals("Holding at the bottom without pushing back up must NOT register", 0, repCount)
    }

    @Test
    fun testShallowBobRejected() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(200L))

        val bobFrames = SyntheticPoseGenerator.generateShallowBobSequence(startMs = 300L)
        var repCount = 0
        for (frame in bobFrames) {
            val (ev, _) = detector.processFrame(frame)
            if (ev != null) repCount++
        }

        assertEquals("Shallow head/shoulder bob must NOT register as push-up", 0, repCount)
    }

    @Test
    fun testLowConfidenceAndLostPoseRejected() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        val (_, lowQuality) = detector.processFrame(SyntheticPoseGenerator.createPlankFrame(200L, confidence = 0.2f))
        assertEquals(PoseQuality.LOW_CONFIDENCE, lowQuality.poseQuality)

        val (ev, missingQuality) = detector.processFrame(PoseFrame(emptyMap(), 300L))
        assertNull(ev)
        assertEquals(PoseQuality.BODY_NOT_VISIBLE, missingQuality.poseQuality)
    }

    @Test
    fun testPhoneShakeRejected() {
        detector.processFrame(SyntheticPoseGenerator.createPlankFrame(100L))
        val shakeFrames = SyntheticPoseGenerator.generatePhoneShakeSequence(startMs = 200L)
        var sawUnstable = false
        for (f in shakeFrames) {
            val (_, telemetry) = detector.processFrame(f)
            if (telemetry.poseQuality == PoseQuality.TORSO_UNSTABLE) {
                sawUnstable = true
            }
        }
        assertTrue("Violent camera shaking must trigger TORSO_UNSTABLE", sawUnstable)
    }
}
