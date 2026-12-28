package com.aistudio.knockoutalarm.ui.components

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Size
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.knockoutalarm.vision.CameraPoseAnalyzer
import com.aistudio.knockoutalarm.vision.PoseFrame
import java.util.concurrent.Executors

@Composable
fun CameraXPreview(
    onPoseFrame: (PoseFrame) -> Unit,
    useFrontCamera: Boolean = true,
    onCameraUnavailable: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnPoseFrame by rememberUpdatedState(onPoseFrame)
    val latestOnCameraUnavailable by rememberUpdatedState(onCameraUnavailable)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        CameraPoseAnalyzer { frame ->
            // Dispatch pose updates onto the main thread for safe Compose state transitions
            mainHandler.post { latestOnPoseFrame(frame) }
        }
    }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    fun bindCamera(provider: ProcessCameraProvider, previewView: PreviewView, preferFront: Boolean) {
        try {
            val previewResolution = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()

            val analysisResolution = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(480, 640),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            val preview = Preview.Builder()
                .setResolutionSelector(previewResolution)
                .build()
                .also { it.setSurfaceProvider(previewView.surfaceProvider) }

            val imageAnalysis = ImageAnalysis.Builder()
                .setResolutionSelector(analysisResolution)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(cameraExecutor, analyzer) }

            val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
            val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
            if (!hasFront && !hasBack) {
                latestOnCameraUnavailable("No camera hardware detected")
                return
            }

            val actuallyFront = when {
                preferFront && hasFront -> true
                !preferFront && hasBack -> false
                hasFront -> true
                else -> false
            }
            analyzer.isFrontCamera = actuallyFront
            val cameraSelector = if (actuallyFront) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            provider.unbindAll()
            provider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis
            )
        } catch (e: Exception) {
            Log.w("CameraXPreview", "Camera binding failed: ${e.message}", e)
            latestOnCameraUnavailable(e.message ?: "Camera unavailable")
        }
    }

    LaunchedEffect(useFrontCamera, boundCameraProvider, previewViewRef) {
        val provider = boundCameraProvider ?: return@LaunchedEffect
        val pv = previewViewRef ?: return@LaunchedEffect
        bindCamera(provider, pv, useFrontCamera)
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                boundCameraProvider?.unbindAll()
            } catch (_: Exception) {
            }
            analyzer.close()
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
                previewViewRef = previewView

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        boundCameraProvider = cameraProviderFuture.get()
                    } catch (e: Exception) {
                        Log.w("CameraXPreview", "CameraProvider init failed: ${e.message}", e)
                        latestOnCameraUnavailable(e.message ?: "Camera unavailable")
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )
    }
}
