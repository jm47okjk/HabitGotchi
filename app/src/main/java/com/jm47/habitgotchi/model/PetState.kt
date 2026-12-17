package com.jm47.habitgotchi.model

/**
 * Represents the mood/health state of the pet in HabitGotchi.
 * The state is calculated based on daily habit completion progress (water, workout, steps).
 */
enum class PetState(
    val displayName: String,
    val description: String,
    val emoji: String
) {
    HAPPY(
        displayName = "Happy",
        description = "Your pet is thriving and full of energy!",
        emoji = "😺"
    ),
    NEUTRAL(
        displayName = "Neutral",
        description = "Your pet is doing okay, but could use a boost.",
        emoji = "😐"
    ),
    NEEDY(
        displayName = "Needy",
        description = "Your pet is feeling neglected! Complete habits to cheer it up.",
        emoji = "😿"
    );

    companion object {
        /**
         * Calculates [PetState] based on habit metrics.
         */
        fun calculate(
            waterMl: Int,
            waterGoalMl: Int,
            workoutCompleted: Boolean,
            stepsToday: Int,
            stepsGoal: Int
        ): PetState {
            val waterRatio = if (waterGoalMl > 0) (waterMl.toFloat() / waterGoalMl).coerceAtMost(1f) else 0f
            val workoutRatio = if (workoutCompleted) 1f else 0f
            val stepsRatio = if (stepsGoal > 0) (stepsToday.toFloat() / stepsGoal).coerceAtMost(1f) else 0f

            val overallProgress = (waterRatio + workoutRatio + stepsRatio) / 3f
            return calculateFromProgress(overallProgress)
        }

        /**
         * Calculates [PetState] from overall progress ratio (0.0 to 1.0).
         */
        fun calculateFromProgress(progress: Float): PetState {
            return when {
                progress >= 0.66f -> HAPPY
                progress >= 0.33f -> NEUTRAL
                else -> NEEDY
            }
        }
    }
}
