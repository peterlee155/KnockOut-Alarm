package com.aistudio.knockoutalarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aistudio.knockoutalarm.vision.PoseFrame
import com.aistudio.knockoutalarm.vision.PoseLandmarkType
import com.aistudio.knockoutalarm.vision.PunchState
import com.example.ui.theme.BoxingGreen
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import kotlin.math.max

@Composable
fun SkeletonOverlay(
    poseFrame: PoseFrame?,
    leftArmState: PunchState,
    rightArmState: PunchState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        if (poseFrame == null || poseFrame.landmarks.isEmpty()) return@Canvas

        val w = size.width
        val h = size.height
        val srcW = poseFrame.sourceWidth.toFloat()
        val srcH = poseFrame.sourceHeight.toFloat()

        val (scaledW, scaledH, offsetX, offsetY) = if (srcW > 0f && srcH > 0f) {
            val scale = max(w / srcW, h / srcH)
            val sw = srcW * scale
            val sh = srcH * scale
            Quadruple(sw, sh, (w - sw) / 2f, (h - sh) / 2f)
        } else {
            Quadruple(w, h, 0f, 0f)
        }

        fun pt(type: PoseLandmarkType): Offset? {
            val point = poseFrame.get(type) ?: return null
            if (point.confidence < 0.30f) return null
            val normX = if (poseFrame.isFrontCamera) (1f - point.x) else point.x
            return Offset(offsetX + normX * scaledW, offsetY + point.y * scaledH)
        }

        val nose = pt(PoseLandmarkType.NOSE)
        val ls = pt(PoseLandmarkType.LEFT_SHOULDER)
        val rs = pt(PoseLandmarkType.RIGHT_SHOULDER)
        val le = pt(PoseLandmarkType.LEFT_ELBOW)
        val re = pt(PoseLandmarkType.RIGHT_ELBOW)
        val lw = pt(PoseLandmarkType.LEFT_WRIST)
        val rw = pt(PoseLandmarkType.RIGHT_WRIST)
        val lh = pt(PoseLandmarkType.LEFT_HIP)
        val rh = pt(PoseLandmarkType.RIGHT_HIP)

        val baseBoneColor = Color.White.copy(alpha = 0.50f)

        fun drawBoneGlow(p1: Offset?, p2: Offset?, color: Color, width: Float = 8f) {
            if (p1 != null && p2 != null) {
                drawLine(color = color.copy(alpha = 0.25f), start = p1, end = p2, strokeWidth = width + 10f, cap = StrokeCap.Round)
                drawLine(color = color, start = p1, end = p2, strokeWidth = width, cap = StrokeCap.Round)
            }
        }

        val leftArmColor = when (leftArmState) {
            PunchState.PEAK, PunchState.PUNCH_REGISTERED -> ChampionshipGold
            PunchState.EXTENDING, PunchState.RETRACTING -> ElectricCyan
            else -> BoxingGreen.copy(alpha = 0.88f)
        }

        val rightArmColor = when (rightArmState) {
            PunchState.PEAK, PunchState.PUNCH_REGISTERED -> ChampionshipGold
            PunchState.EXTENDING, PunchState.RETRACTING -> BoxingRed
            else -> BoxingGreen.copy(alpha = 0.88f)
        }

        // Torso & Head bones
        drawBoneGlow(ls, rs, baseBoneColor, 6f)
        drawBoneGlow(ls, lh, baseBoneColor.copy(alpha = 0.35f), 5f)
        drawBoneGlow(rs, rh, baseBoneColor.copy(alpha = 0.35f), 5f)
        drawBoneGlow(lh, rh, baseBoneColor.copy(alpha = 0.35f), 5f)
        if (ls != null && rs != null) {
            val neck = Offset((ls.x + rs.x) / 2f, (ls.y + rs.y) / 2f)
            nose?.let { drawBoneGlow(it, neck, baseBoneColor.copy(alpha = 0.45f), 5f) }
            if (lh != null && rh != null) {
                val midHip = Offset((lh.x + rh.x) / 2f, (lh.y + rh.y) / 2f)
                drawLine(color = Color.White.copy(alpha = 0.16f), start = neck, end = midHip, strokeWidth = 4f, cap = StrokeCap.Round)
            }
        }

        // Left & Right Arm bones with glow
        drawBoneGlow(ls, le, leftArmColor, 9f)
        drawBoneGlow(le, lw, leftArmColor, 9f)
        drawBoneGlow(rs, re, rightArmColor, 9f)
        drawBoneGlow(re, rw, rightArmColor, 9f)

        // Core joints
        listOfNotNull(nose, ls, rs, lh, rh).forEach {
            drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 6.5f, center = it)
        }
        // Active joints with halos
        le?.let {
            drawCircle(color = leftArmColor.copy(alpha = 0.28f), radius = 16f, center = it)
            drawCircle(color = leftArmColor, radius = 8.5f, center = it)
        }
        lw?.let {
            val peak = leftArmState == PunchState.PEAK || leftArmState == PunchState.PUNCH_REGISTERED
            drawCircle(color = leftArmColor.copy(alpha = if (peak) 0.45f else 0.26f), radius = if (peak) 26f else 18f, center = it)
            if (peak) {
                drawCircle(color = ChampionshipGold, radius = 30f, center = it, style = Stroke(width = 3f))
            }
            drawCircle(color = leftArmColor, radius = 11f, center = it)
        }
        re?.let {
            drawCircle(color = rightArmColor.copy(alpha = 0.28f), radius = 16f, center = it)
            drawCircle(color = rightArmColor, radius = 8.5f, center = it)
        }
        rw?.let {
            val peak = rightArmState == PunchState.PEAK || rightArmState == PunchState.PUNCH_REGISTERED
            drawCircle(color = rightArmColor.copy(alpha = if (peak) 0.45f else 0.26f), radius = if (peak) 26f else 18f, center = it)
            if (peak) {
                drawCircle(color = ChampionshipGold, radius = 30f, center = it, style = Stroke(width = 3f))
            }
            drawCircle(color = rightArmColor, radius = 11f, center = it)
        }
    }
}

private data class Quadruple(val a: Float, val b: Float, val c: Float, val d: Float)
