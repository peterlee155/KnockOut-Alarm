package com.aistudio.knockoutalarm.domain

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.aistudio.knockoutalarm.model.AlarmSession
import com.aistudio.knockoutalarm.model.ChallengeMode
import com.aistudio.knockoutalarm.model.UserStats
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a high-contrast dark ringside Proof Card PNG locally and opens Android's share sheet.
 * Uses only summary workout metrics — never shares raw camera images or private payment data.
 */
object BuddyShareRenderer {

    fun shareProofCard(
        context: Context,
        stats: UserStats,
        session: AlarmSession? = null,
        protectedStakeDollars: Int = 0,
        awakeVerified: Boolean = false
    ) {
        val bitmap = renderProofBitmap(stats, session, protectedStakeDollars, awakeVerified)
        val proofsDir = File(context.cacheDir, "proofs").apply { mkdirs() }
        val file = File(proofsDir, "knockout_proof_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareText = buildString {
            append("Round won before breakfast! ")
            append("${stats.currentStreak}-day streak on KnockOut Alarm.")
            if (session != null && !session.emergencyStopped) {
                val unit = if (session.challengeMode == ChallengeMode.PUSH_UPS) "push-ups" else "punches"
                append(" Knocked out ${session.completedPunches} $unit in ${session.formattedDuration}.")
            }
            if (protectedStakeDollars > 0) {
                append(" $$protectedStakeDollars stake protected.")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Morning Proof Card"))
    }

    private fun renderProofBitmap(
        stats: UserStats,
        session: AlarmSession?,
        protectedStakeDollars: Int,
        awakeVerified: Boolean
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Midnight carbon gradient backdrop
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0B0D14"), Color.parseColor("#050609"), Color.parseColor("#14080C")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Outer ringside border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.parseColor("#2A3248")
        }
        canvas.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 42f, 42f, borderPaint)

        // Top red stripe accent
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                96f, 0f, w - 96f, 0f,
                Color.parseColor("#FF2A3B"),
                Color.parseColor("#FFB800"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(96f, 100f, 340f, 114f), 8f, 8f, stripePaint)

        // Header tag
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color.parseColor("#FFB800")
            textSize = 28f
            letterSpacing = 0.14f
        }
        val dateStr = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US).format(Date())
        canvas.drawText("KNOCKOUT ALARM PROOF CARD", 96f, 168f, monoPaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            color = Color.parseColor("#8B93A7")
            textSize = 26f
        }
        canvas.drawText(dateStr.uppercase(Locale.US), 96f, 214f, datePaint)

        // Hero title
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#F6F7FB")
            textSize = 96f
        }
        canvas.drawText("UP & MOVING.", 96f, 360f, heroPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#FF2A3B")
            textSize = 52f
        }
        canvas.drawText("FIRST ROUND WON.", 96f, 428f, subPaint)

        // Big Streak Panel
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111622")
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#2A3248")
        }
        val streakRect = RectF(96f, 500f, w - 96f, 760f)
        canvas.drawRoundRect(streakRect, 28f, 28f, cardFill)
        canvas.drawRoundRect(streakRect, 28f, 28f, cardStroke)

        val bigGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#FFB800")
            textSize = 132f
        }
        canvas.drawText("${stats.currentStreak}", 146f, 655f, bigGold)

        val streakLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color.parseColor("#F6F7FB")
            textSize = 36f
            letterSpacing = 0.08f
        }
        canvas.drawText("DAY WAKE-UP STREAK", 146f, 718f, streakLabel)

        val bestText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color.parseColor("#00E676")
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("BEST: ${stats.longestStreak}D", w - 146f, 628f, bestText)

        // Session Metrics Grid
        val leftRect = RectF(96f, 800f, 520f, 1020f)
        val rightRect = RectF(560f, 800f, w - 96f, 1020f)
        canvas.drawRoundRect(leftRect, 24f, 24f, cardFill)
        canvas.drawRoundRect(leftRect, 24f, 24f, cardStroke)
        canvas.drawRoundRect(rightRect, 24f, 24f, cardFill)
        canvas.drawRoundRect(rightRect, 24f, 24f, cardStroke)

        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#F6F7FB")
            textSize = 72f
        }
        val statTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color.parseColor("#8B93A7")
            textSize = 24f
            letterSpacing = 0.1f
        }
        val repValue = if (session != null && !session.emergencyStopped) "${session.completedPunches}" else "${stats.totalPunches}"
        val repLabel = if (session != null && !session.emergencyStopped) {
            if (session.challengeMode == ChallengeMode.PUSH_UPS) "PUSH-UPS TODAY" else "PUNCHES TODAY"
        } else {
            "TOTAL REPS"
        }
        canvas.drawText(repValue, 140f, 922f, statValuePaint)
        canvas.drawText(repLabel, 140f, 976f, statTitlePaint)

        val rightValue = if (protectedStakeDollars > 0) "$$protectedStakeDollars" else if (session != null) session.formattedDuration else "${stats.successfulWakeups}"
        val rightLabel = if (protectedStakeDollars > 0) "STAKE PROTECTED" else if (session != null) "BOUT TIME" else "WINS LOGGED"
        statValuePaint.color = if (protectedStakeDollars > 0) Color.parseColor("#00E676") else Color.parseColor("#38BDF8")
        canvas.drawText(rightValue, 604f, 922f, statValuePaint)
        canvas.drawText(rightLabel, 604f, 976f, statTitlePaint)

        // Verification Badge
        val badgeColor = if (awakeVerified) Color.parseColor("#00E676") else Color.parseColor("#FFB800")
        val badgeRect = RectF(96f, 1070f, w - 96f, 1170f)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#161D2B")
        }
        val badgeBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = badgeColor
        }
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBg)
        canvas.drawRoundRect(badgeRect, 20f, 20f, badgeBorder)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = badgeColor
            textSize = 30f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        val badgeCopy = if (awakeVerified) "✓ 10-MIN AWAKE RE-CHECK VERIFIED" else "ACCOUNTABILITY CHECK-IN • NO SNOOZE"
        canvas.drawText(badgeCopy, w / 2f, 1131f, badgeText)

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            color = Color.parseColor("#5A6174")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("On-device camera tracking • KnockOut Alarm", w / 2f, 1255f, footerPaint)

        return bmp
    }
}
