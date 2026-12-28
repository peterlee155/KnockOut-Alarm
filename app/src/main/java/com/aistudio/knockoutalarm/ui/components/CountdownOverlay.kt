package com.aistudio.knockoutalarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

@Composable
fun CountdownOverlay(
    isReady: Boolean,
    countdownValue: Int,
    poseQualityPrompt: String,
    challengeMode: com.aistudio.knockoutalarm.model.ChallengeMode = com.aistudio.knockoutalarm.model.ChallengeMode.PUNCHES,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isReady) 0.55f else 0.32f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            if (!isReady) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(BoxingRed.copy(alpha = 0.9f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = if (challengeMode == com.aistudio.knockoutalarm.model.ChallengeMode.PUSH_UPS) {
                            "GET INTO PLANK"
                        } else {
                            "GET IN POSITION"
                        },
                        fontFamily = DisplayFontFamily,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = poseQualityPrompt,
                    fontFamily = MonoFontFamily,
                    color = ChampionshipGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (challengeMode == com.aistudio.knockoutalarm.model.ChallengeMode.PUSH_UPS) {
                        "Place phone on floor in front of you with shoulders & arms in frame"
                    } else {
                        "Step back so your upper body and guard hands are visible"
                    },
                    fontFamily = BodyFontFamily,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = if (countdownValue > 0) "$countdownValue" else "GO!",
                    fontFamily = DisplayFontFamily,
                    color = if (countdownValue > 0) ChampionshipGold else BoxingRed,
                    fontSize = if (countdownValue > 0) 118.sp else 84.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                )

                Text(
                    text = if (challengeMode == com.aistudio.knockoutalarm.model.ChallengeMode.PUSH_UPS) {
                        "PUSH-UP SET"
                    } else {
                        "ROUND 1"
                    },
                    fontFamily = MonoFontFamily,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
            }
        }
    }
}
