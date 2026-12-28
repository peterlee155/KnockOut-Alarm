package com.aistudio.knockoutalarm.vision

import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.PoseDetector
import com.google.mlkit.vision.pose.PoseLandmark
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

/**
 * CameraX ImageAnalysis analyzer that feeds camera frames to ML Kit Pose Landmarker.
 * Converts ML Kit landmarks into normalized [PoseFrame] coordinates paired with source
 * image dimensions and camera facing metadata for accurate skeleton alignment.
 */
class CameraPoseAnalyzer(
    private val onPoseFrame: (PoseFrame) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
        .build()

    private val poseDetector: PoseDetector = PoseDetection.getClient(options)

    @Volatile
    private var isBusy = false

    @Volatile
    private var isClosed = false

    @Volatile
    var isFrontCamera: Boolean = true

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (isClosed || mediaImage == null || isBusy) {
            imageProxy.close()
            return
        }

        isBusy = true
        val captureTimeMs = System.currentTimeMillis()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees
        val width = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.height else imageProxy.width
        val height = if (rotationDegrees == 90 || rotationDegrees == 270) imageProxy.width else imageProxy.height
        val frontCamera = isFrontCamera

        val inputImage = InputImage.fromMediaImage(mediaImage, rotationDegrees)

        poseDetector.process(inputImage)
            .addOnSuccessListener { pose ->
                if (!isClosed) {
                    val frame = convertMlKitPoseToFrame(
                        pose = pose,
                        frameWidth = width,
                        frameHeight = height,
                        isFrontCamera = frontCamera,
                        timestampMs = captureTimeMs
                    )
                    onPoseFrame(frame)
                }
            }
            .addOnFailureListener { e ->
                Log.w("CameraPoseAnalyzer", "Pose inference dropped frame: ${e.message}")
            }
            .addOnCompleteListener {
                isBusy = false
                imageProxy.close()
            }
    }

    private fun convertMlKitPoseToFrame(
        pose: Pose,
        frameWidth: Int,
        frameHeight: Int,
        isFrontCamera: Boolean,
        timestampMs: Long
    ): PoseFrame {
        val landmarks = mutableMapOf<PoseLandmarkType, Point3D>()
        val w = frameWidth.toFloat()
        val h = frameHeight.toFloat()

        fun extract(mlKitType: Int, targetType: PoseLandmarkType) {
            val lm = pose.getPoseLandmark(mlKitType)
            if (lm != null && w > 0f && h > 0f) {
                // Allow slight overshoot outside [0..1] near frame edges so joint angles stay undistorted
                val normX = (lm.position.x / w).coerceIn(-0.4f, 1.4f)
                val normY = (lm.position.y / h).coerceIn(-0.4f, 1.4f)
                val normZ = lm.position3D.z / w
                landmarks[targetType] = Point3D(
                    x = normX,
                    y = normY,
                    z = normZ,
                    confidence = lm.inFrameLikelihood,
                    timestampMs = timestampMs
                )
            }
        }

        extract(PoseLandmark.NOSE, PoseLandmarkType.NOSE)
        extract(PoseLandmark.LEFT_SHOULDER, PoseLandmarkType.LEFT_SHOULDER)
        extract(PoseLandmark.RIGHT_SHOULDER, PoseLandmarkType.RIGHT_SHOULDER)
        extract(PoseLandmark.LEFT_ELBOW, PoseLandmarkType.LEFT_ELBOW)
        extract(PoseLandmark.RIGHT_ELBOW, PoseLandmarkType.RIGHT_ELBOW)
        extract(PoseLandmark.LEFT_WRIST, PoseLandmarkType.LEFT_WRIST)
        extract(PoseLandmark.RIGHT_WRIST, PoseLandmarkType.RIGHT_WRIST)
        extract(PoseLandmark.LEFT_HIP, PoseLandmarkType.LEFT_HIP)
        extract(PoseLandmark.RIGHT_HIP, PoseLandmarkType.RIGHT_HIP)

        return PoseFrame(
            landmarks = landmarks,
            timestampMs = timestampMs,
            sourceWidth = frameWidth,
            sourceHeight = frameHeight,
            isFrontCamera = isFrontCamera
        )
    }

    fun close() {
        isClosed = true
        try {
            poseDetector.close()
        } catch (e: Exception) {
            Log.w("CameraPoseAnalyzer", "Error closing poseDetector: ${e.message}")
        }
    }
}
