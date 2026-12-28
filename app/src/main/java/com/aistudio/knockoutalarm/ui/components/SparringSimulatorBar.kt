package com.aistudio.knockoutalarm.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BoxingHairline
import com.example.ui.theme.BoxingRed
import com.example.ui.theme.BoxingRedSoft
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.MonoFontFamily

@Composable
fun SparringSimulatorBar(
    challengeMode: com.aistudio.knockoutalarm.model.ChallengeMode = com.aistudio.knockoutalarm.model.ChallengeMode.PUNCHES,
    onTriggerLeftJab: () -> Unit,
    onTriggerRightCross: () -> Unit,
    onTriggerRapidCombo: () -> Unit,
    onTriggerHoldExtended: () -> Unit,
    onTriggerPhoneShake: () -> Unit,
    onTriggerSinglePushUp: () -> Unit = {},
    onTriggerTriplePushUp: () -> Unit = {},
    onTriggerHoldBottom: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.75f))
                .border(1.dp, ChampionshipGold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .clickable { isExpanded = !isExpanded }
                .padding(horizontal = 12.dp, vertical = 7.dp)
                .testTag("toggle_sparring_tools")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Test Simulator Tools",
                    tint = ChampionshipGold,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isExpanded) "Hide Sim Tools" else "Sim Tools",
                    fontFamily = BodyFontFamily,
                    color = ChampionshipGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = ChampionshipGold,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaSurface.copy(alpha = 0.94f))
                    .border(1.dp, BoxingHairline, RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = if (challengeMode == com.aistudio.knockoutalarm.model.ChallengeMode.PUSH_UPS) {
                        "EMULATOR & TEST PUSH-UP TOOLS"
                    } else {
                        "EMULATOR & TEST SPARRING TOOLS"
                    },
                    fontFamily = MonoFontFamily,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (challengeMode == com.aistudio.knockoutalarm.model.ChallengeMode.PUSH_UPS) {
                        SimulatorChip("💪 1 Push-Up", onTriggerSinglePushUp)
                        SimulatorChip("⚡ 3x Push-Ups", onTriggerTriplePushUp)
                        SimulatorChip("🛑 Hold Down", onTriggerHoldBottom)
                        SimulatorChip("📳 Shake", onTriggerPhoneShake)
                    } else {
                        SimulatorChip("🥊 Left Jab", onTriggerLeftJab)
                        SimulatorChip("🥊 Right Cross", onTriggerRightCross)
                        SimulatorChip("⚡ 3x Combo", onTriggerRapidCombo)
                        SimulatorChip("🛑 Hold Out", onTriggerHoldExtended)
                        SimulatorChip("📳 Shake", onTriggerPhoneShake)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatorChip(
    text: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(BoxingRedSoft)
            .border(1.dp, BoxingRed.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = BodyFontFamily,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
