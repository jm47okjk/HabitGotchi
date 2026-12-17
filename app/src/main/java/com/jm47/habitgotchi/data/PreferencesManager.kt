package com.jm47.habitgotchi.data

import android.content.Context
import android.content.SharedPreferences
import com.jm47.habitgotchi.model.Habit
import com.jm47.habitgotchi.model.PetState
import com.jm47.habitgotchi.model.ShopItem
import com.jm47.habitgotchi.model.ShopItemType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Helper class to persist and manage user stats, daily habits, pet state,
 * unlocked shop items, and sensor baselines using SharedPreferences.
 */
class PreferencesManager internal constructor(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val _updateFlow = MutableStateFlow(System.currentTimeMillis())
    val updateFlow: StateFlow<Long> = _updateFlow.asStateFlow()

    init {
        checkAndResetDailyHabits()
    }

    private fun notifyStateChanged() {
        _updateFlow.value = System.currentTimeMillis()
    }

    // --- Persisted User Stats & Preferences ---

    var level: Int
        get() = prefs.getInt(KEY_LEVEL, 1)
        set(value) {
            prefs.edit().putInt(KEY_LEVEL, value).apply()
            notifyStateChanged()
        }

    var xp: Int
        get() = prefs.getInt(KEY_XP, 0)
        set(value) {
            prefs.edit().putInt(KEY_XP, value).apply()
            notifyStateChanged()
        }

    var coins: Int
        get() = prefs.getInt(KEY_COINS, 50)
        set(value) {
            prefs.edit().putInt(KEY_COINS, value).apply()
            notifyStateChanged()
        }

    var waterMl: Int
        get() = prefs.getInt(KEY_WATER_ML, 0)
        set(value) {
            prefs.edit().putInt(KEY_WATER_ML, value).apply()
            notifyStateChanged()
        }

    var waterGoalMl: Int
        get() = prefs.getInt(KEY_WATER_GOAL_ML, 2000)
        set(value) {
            prefs.edit().putInt(KEY_WATER_GOAL_ML, value).apply()
            notifyStateChanged()
        }

    var workoutCompleted: Boolean
        get() = prefs.getBoolean(KEY_WORKOUT_COMPLETED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WORKOUT_COMPLETED, value).apply()
            notifyStateChanged()
        }

    var workoutRewardClaimedToday: Boolean
        get() = prefs.getBoolean(KEY_WORKOUT_REWARD_CLAIMED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WORKOUT_REWARD_CLAIMED, value).apply()
        }

    var stepsToday: Int
        get() = prefs.getInt(KEY_STEPS_TODAY, 0)
        set(value) {
            prefs.edit().putInt(KEY_STEPS_TODAY, value).apply()
            notifyStateChanged()
        }

    var stepsGoal: Int
        get() = prefs.getInt(KEY_STEPS_GOAL, 10000)
        set(value) {
            prefs.edit().putInt(KEY_STEPS_GOAL, value).apply()
            notifyStateChanged()
        }

    var stepSensorBaseline: Float
        get() = prefs.getFloat(KEY_STEP_SENSOR_BASELINE, 0f)
        set(value) {
            prefs.edit().putFloat(KEY_STEP_SENSOR_BASELINE, value).apply()
            notifyStateChanged()
        }

    var activeSkinId: String
        get() = prefs.getString(KEY_ACTIVE_SKIN_ID, DEFAULT_SKIN_ID) ?: DEFAULT_SKIN_ID
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_SKIN_ID, value).apply()
            notifyStateChanged()
        }

    var unlockedSkinIds: Set<String>
        get() = prefs.getStringSet(KEY_UNLOCKED_SKIN_IDS, setOf(DEFAULT_SKIN_ID)) ?: setOf(DEFAULT_SKIN_ID)
        set(value) {
            prefs.edit().putStringSet(KEY_UNLOCKED_SKIN_IDS, value).apply()
            notifyStateChanged()
        }

    var activeBackgroundId: String
        get() = prefs.getString(KEY_ACTIVE_BACKGROUND_ID, DEFAULT_BG_ID) ?: DEFAULT_BG_ID
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_BACKGROUND_ID, value).apply()
            notifyStateChanged()
        }

    var unlockedBackgroundIds: Set<String>
        get() = prefs.getStringSet(KEY_UNLOCKED_BG_IDS, setOf(DEFAULT_BG_ID)) ?: setOf(DEFAULT_BG_ID)
        set(value) {
            prefs.edit().putStringSet(KEY_UNLOCKED_BG_IDS, value).apply()
            notifyStateChanged()
        }

    var lastResetDate: String
        get() = prefs.getString(KEY_LAST_RESET_DATE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_RESET_DATE, value).apply()
            notifyStateChanged()
        }

    // --- Auto-Reset Logic ---

    /**
     * Checks if the current date is different from [lastResetDate].
     * If so, resets daily habit metrics (water, workout, workout reward flag, steps, stepSensorBaseline)
     * while preserving level, XP, coins, goals, unlocked items, and active selections.
     *
     * @return true if a daily reset was performed, false otherwise.
     */
    fun checkAndResetDailyHabits(): Boolean {
        val todayStr = getCurrentDateString()
        val savedDate = lastResetDate

        if (savedDate != todayStr) {
            prefs.edit()
                .putInt(KEY_WATER_ML, 0)
                .putBoolean(KEY_WORKOUT_COMPLETED, false)
                .putBoolean(KEY_WORKOUT_REWARD_CLAIMED, false)
                .putInt(KEY_STEPS_TODAY, 0)
                .putFloat(KEY_STEP_SENSOR_BASELINE, 0f)
                .putString(KEY_LAST_RESET_DATE, todayStr)
                .apply()
            notifyStateChanged()
            return true
        }
        return false
    }

    private fun getCurrentDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    // --- Helper Methods ---

    /**
     * Adds XP and handles level-up calculations (100 XP per level).
     * Awards bonus coins on level up.
     */
    fun addXp(amount: Int) {
        if (amount <= 0) return
        val totalXp = xp + amount
        val levelsGained = totalXp / XP_PER_LEVEL
        val remainingXp = totalXp % XP_PER_LEVEL

        if (levelsGained > 0) {
            val newLevel = level + levelsGained
            level = newLevel
            addCoins(levelsGained * COINS_PER_LEVEL_UP)
        }
        xp = remainingXp
    }

    /**
     * Adds (or subtracts) coins, preventing a negative balance.
     */
    fun addCoins(amount: Int) {
        coins = (coins + amount).coerceAtLeast(0)
    }

    /**
     * Attempts to purchase a shop item.
     * Returns true if purchase was successful, false if insufficient coins or already unlocked.
     */
    fun purchaseShopItem(item: ShopItem): Boolean {
        val unlockedSkins = unlockedSkinIds
        val unlockedBgs = unlockedBackgroundIds

        when (item.type) {
            ShopItemType.SKIN -> if (unlockedSkins.contains(item.id)) return false
            ShopItemType.BACKGROUND -> if (unlockedBgs.contains(item.id)) return false
        }

        if (coins < item.price) return false

        addCoins(-item.price)

        when (item.type) {
            ShopItemType.SKIN -> {
                val updated = unlockedSkins.toMutableSet().apply { add(item.id) }
                unlockedSkinIds = updated
            }
            ShopItemType.BACKGROUND -> {
                val updated = unlockedBgs.toMutableSet().apply { add(item.id) }
                unlockedBackgroundIds = updated
            }
        }
        return true
    }

    /**
     * Equips a skin if it has been unlocked.
     */
    fun equipSkin(skinId: String): Boolean {
        if (unlockedSkinIds.contains(skinId)) {
            activeSkinId = skinId
            return true
        }
        return false
    }

    /**
     * Equips a background if it has been unlocked.
     */
    fun equipBackground(bgId: String): Boolean {
        if (unlockedBackgroundIds.contains(bgId)) {
            activeBackgroundId = bgId
            return true
        }
        return false
    }

    /**
     * Adds water intake (default +250 ml) and awards XP & coins.
     */
    fun updateWater(additionalMl: Int = 250) {
        checkAndResetDailyHabits()
        val oldWater = waterMl
        val newWater = (oldWater + additionalMl).coerceAtLeast(0)
        waterMl = newWater
        if (additionalMl > 0) {
            addXp(10)
            addCoins(5)
        }
    }

    /**
     * Toggles or sets workout completion state and awards XP & coins once per day when completed.
     */
    fun toggleWorkout(completed: Boolean? = null) {
        checkAndResetDailyHabits()
        val newState = completed ?: !workoutCompleted
        if (newState != workoutCompleted) {
            workoutCompleted = newState
            if (newState && !workoutRewardClaimedToday) {
                workoutRewardClaimedToday = true
                addXp(30)
                addCoins(15)
            }
        }
    }

    /**
     * Updates today's step count from hardware sensor or simulation and awards XP & coins
     * for each 1,000-step milestone crossed.
     */
    fun updateStepsAndReward(newSteps: Int) {
        checkAndResetDailyHabits()
        val oldSteps = stepsToday
        val clampedSteps = newSteps.coerceAtLeast(0)
        if (clampedSteps == oldSteps) return

        stepsToday = clampedSteps
        val milestonesCrossed = (clampedSteps / STEP_MILESTONE) - (oldSteps / STEP_MILESTONE)
        if (milestonesCrossed > 0) {
            addXp(milestonesCrossed * 15)
            addCoins(milestonesCrossed * 10)
        }
    }

    /**
     * Adds simulated steps for emulator testing and awards XP & coins on milestones.
     */
    fun addSimulatedSteps(amount: Int = 500) {
        val current = stepsToday
        updateStepsAndReward(current + amount)
    }

    /**
     * Returns a [Habit] snapshot of current daily progress.
     */
    fun getHabit(): Habit {
        checkAndResetDailyHabits()
        return Habit(
            waterMl = waterMl,
            waterGoalMl = waterGoalMl,
            workoutCompleted = workoutCompleted,
            stepsToday = stepsToday,
            stepsGoal = stepsGoal
        )
    }

    /**
     * Returns the current calculated [PetState].
     */
    fun getPetState(): PetState {
        return getHabit().petState
    }

    companion object {
        private const val PREFS_NAME = "habitgotchi_prefs"

        private const val KEY_LEVEL = "level"
        private const val KEY_XP = "xp"
        private const val KEY_COINS = "coins"

        private const val KEY_WATER_ML = "waterMl"
        private const val KEY_WATER_GOAL_ML = "waterGoalMl"

        private const val KEY_WORKOUT_COMPLETED = "workoutCompleted"
        private const val KEY_WORKOUT_REWARD_CLAIMED = "workoutRewardClaimedToday"

        private const val KEY_STEPS_TODAY = "stepsToday"
        private const val KEY_STEPS_GOAL = "stepsGoal"
        private const val KEY_STEP_SENSOR_BASELINE = "stepSensorBaseline"

        private const val KEY_ACTIVE_SKIN_ID = "activeSkinId"
        private const val KEY_UNLOCKED_SKIN_IDS = "unlockedSkinIds"

        private const val KEY_ACTIVE_BACKGROUND_ID = "activeBackgroundId"
        private const val KEY_UNLOCKED_BG_IDS = "unlockedBackgroundIds"

        private const val KEY_LAST_RESET_DATE = "lastResetDate"

        private const val DEFAULT_SKIN_ID = "skin_default"
        private const val DEFAULT_BG_ID = "bg_default"

        const val XP_PER_LEVEL = 100
        const val COINS_PER_LEVEL_UP = 25
        const val STEP_MILESTONE = 1000
    }
}
