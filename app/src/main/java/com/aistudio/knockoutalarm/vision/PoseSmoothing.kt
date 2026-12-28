package com.aistudio.knockoutalarm.vision

/**
 * Peak-preserving Exponential Moving Average (EMA) smoother for real-time body landmarks.
 * Smooths idle camera jitter while boosting responsiveness during rapid punch bursts.
 */
class PoseSmoother(private val alpha: Float = 0.82f) {

    private val previousPoints = mutableMapOf<PoseLandmarkType, Point3D>()

    fun smooth(frame: PoseFrame): PoseFrame {
        val smoothedLandmarks = mutableMapOf<PoseLandmarkType, Point3D>()

        for ((type, current) in frame.landmarks) {
            val prev = previousPoints[type]
            if (prev == null) {
                smoothedLandmarks[type] = current
                previousPoints[type] = current
            } else {
                val dx = current.x - prev.x
                val dy = current.y - prev.y
                val dz = (current.z - prev.z) * 0.8f
                val jump = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)

                // Preserve fast wrist/elbow snap peaks even if motion blur slightly lowers confidence
                val dynamicAlpha = when {
                    jump >= 0.045f && current.confidence >= 0.30f -> maxOf(alpha, 0.90f)
                    current.confidence >= 0.65f -> alpha
                    else -> maxOf(alpha * 0.78f, 0.58f)
                }.coerceIn(0.45f, 0.94f)

                val smoothed = Point3D(
                    x = dynamicAlpha * current.x + (1f - dynamicAlpha) * prev.x,
                    y = dynamicAlpha * current.y + (1f - dynamicAlpha) * prev.y,
                    z = dynamicAlpha * current.z + (1f - dynamicAlpha) * prev.z,
                    confidence = current.confidence,
                    timestampMs = current.timestampMs
                )
                smoothedLandmarks[type] = smoothed
                previousPoints[type] = smoothed
            }
        }

        return frame.copy(landmarks = smoothedLandmarks)
    }

    fun reset() {
        previousPoints.clear()
    }
}
