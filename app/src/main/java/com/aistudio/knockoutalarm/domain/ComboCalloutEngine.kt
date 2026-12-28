package com.aistudio.knockoutalarm.domain

import com.aistudio.knockoutalarm.vision.PunchArm

data class ComboSequence(
    val id: String,
    val title: String,
    val steps: List<PunchArm>,
    val stepLabels: List<String>
)

data class ComboProgress(
    val combo: ComboSequence,
    val stepIndex: Int,
    val completedCombos: Int,
    val justFinishedCombo: Boolean = false
) {
    val currentPrompt: String get() = combo.stepLabels.getOrElse(stepIndex) { "PUNCH" }
    val nextArm: PunchArm get() = combo.steps.getOrElse(stepIndex) { PunchArm.LEFT }
}

/**
 * Pure Kotlin combo callout engine driving live boxing prompts during an alarm.
 * Matches user's arm against the callout rhythm, and advances smoothly on any punch
 * if a user switches arms so the alarm never feels stuck.
 */
class ComboCalloutEngine {

    private val combos = listOf(
        ComboSequence(
            id = "one_two",
            title = "1-2 COMBO",
            steps = listOf(PunchArm.LEFT, PunchArm.RIGHT),
            stepLabels = listOf("LEFT JAB", "RIGHT CROSS")
        ),
        ComboSequence(
            id = "double_jab",
            title = "1-1 SNAP",
            steps = listOf(PunchArm.LEFT, PunchArm.LEFT),
            stepLabels = listOf("LEFT JAB", "SNAP JAB")
        ),
        ComboSequence(
            id = "one_two_one",
            title = "1-2-1 RHYTHM",
            steps = listOf(PunchArm.LEFT, PunchArm.RIGHT, PunchArm.LEFT),
            stepLabels = listOf("LEFT JAB", "RIGHT CROSS", "FINISH JAB")
        ),
        ComboSequence(
            id = "two_one",
            title = "2-1 COUNTER",
            steps = listOf(PunchArm.RIGHT, PunchArm.LEFT),
            stepLabels = listOf("RIGHT CROSS", "LEFT JAB")
        )
    )

    private var comboIndex = 0
    private var stepIndex = 0
    private var completedCombos = 0

    fun currentState(justFinished: Boolean = false): ComboProgress {
        val combo = combos[comboIndex % combos.size]
        return ComboProgress(
            combo = combo,
            stepIndex = stepIndex,
            completedCombos = completedCombos,
            justFinishedCombo = justFinished
        )
    }

    fun onPunch(arm: PunchArm): ComboProgress {
        val combo = combos[comboIndex % combos.size]
        val expected = combo.steps.getOrElse(stepIndex) { arm }
        // Match strictly when possible, or advance on off-order hit if it matches the following step
        if (arm == expected || (stepIndex == 0 && combo.steps.size == 2)) {
            stepIndex++
        } else if (stepIndex + 1 < combo.steps.size && combo.steps[stepIndex + 1] == arm) {
            stepIndex += 2
        } else {
            // Keep rhythm flowing without stalling the user
            stepIndex++
        }

        return if (stepIndex >= combo.steps.size) {
            completedCombos++
            comboIndex = (comboIndex + 1) % combos.size
            stepIndex = 0
            currentState(justFinished = true)
        } else {
            currentState(justFinished = false)
        }
    }

    fun reset() {
        comboIndex = 0
        stepIndex = 0
        completedCombos = 0
    }
}
