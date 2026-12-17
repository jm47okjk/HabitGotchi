package com.jm47.habitgotchi.model

/**
 * Data class representing daily habit progress for water, workout, and steps.
 */
data class Habit(
    val waterMl: Int = 0,
    val waterGoalMl: Int = 2000,
    val workoutCompleted: Boolean = false,
    val stepsToday: Int = 0,
    val stepsGoal: Int = 10000
) {
    /**
     * Water progress as a ratio from 0.0 to 1.0.
     */
    val waterProgress: Float
        get() = if (waterGoalMl > 0) (waterMl.toFloat() / waterGoalMl).coerceIn(0f, 1f) else 0f

    /**
     * Steps progress as a ratio from 0.0 to 1.0.
     */
    val stepsProgress: Float
        get() = if (stepsGoal > 0) (stepsToday.toFloat() / stepsGoal).coerceIn(0f, 1f) else 0f

    /**
     * Workout progress as a ratio (0.0 if incomplete, 1.0 if complete).
     */
    val workoutProgress: Float
        get() = if (workoutCompleted) 1f else 0f

    /**
     * Overall habit completion progress average (0.0 to 1.0).
     */
    val overallProgress: Float
        get() = (waterProgress + stepsProgress + workoutProgress) / 3f

    /**
     * Calculated pet state based on current habit metrics.
     */
    val petState: PetState
        get() = PetState.calculateFromProgress(overallProgress)
}
