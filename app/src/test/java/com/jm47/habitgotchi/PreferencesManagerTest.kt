package com.jm47.habitgotchi

import android.content.SharedPreferences
import com.jm47.habitgotchi.data.PreferencesManager
import com.jm47.habitgotchi.model.ShopItem
import com.jm47.habitgotchi.model.ShopItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PreferencesManagerTest {

    private class FakeSharedPreferences : SharedPreferences {
        private val map = HashMap<String, Any?>()

        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?): String? = (map[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (map[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (map[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (map[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (map[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (map[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = Editor()
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        inner class Editor : SharedPreferences.Editor {
            private val changes = HashMap<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor { changes[key!!] = value; return this }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor { changes[key!!] = values?.toSet(); return this }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor { changes[key!!] = value; return this }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor { changes[key!!] = value; return this }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor { changes[key!!] = value; return this }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor { changes[key!!] = value; return this }
            override fun remove(key: String?): SharedPreferences.Editor { changes[key!!] = null; return this }
            override fun clear(): SharedPreferences.Editor { clearAll = true; return this }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearAll) map.clear()
                changes.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
            }
        }
    }

    private lateinit var fakePrefs: FakeSharedPreferences
    private lateinit var preferencesManager: PreferencesManager

    @Before
    fun setUp() {
        fakePrefs = FakeSharedPreferences()
        preferencesManager = PreferencesManager(fakePrefs)
    }

    @Test
    fun testDefaultValues() {
        assertEquals(1, preferencesManager.level)
        assertEquals(0, preferencesManager.xp)
        assertEquals(50, preferencesManager.coins)
        assertEquals(0, preferencesManager.waterMl)
        assertEquals(2000, preferencesManager.waterGoalMl)
        assertFalse(preferencesManager.workoutCompleted)
        assertEquals(0, preferencesManager.stepsToday)
        assertEquals(10000, preferencesManager.stepsGoal)
        assertEquals("skin_default", preferencesManager.activeSkinId)
        assertTrue(preferencesManager.unlockedSkinIds.contains("skin_default"))
        assertEquals("bg_default", preferencesManager.activeBackgroundId)
        assertTrue(preferencesManager.unlockedBackgroundIds.contains("bg_default"))
    }

    @Test
    fun testAddXpAndLevelUp() {
        preferencesManager.addXp(50)
        assertEquals(1, preferencesManager.level)
        assertEquals(50, preferencesManager.xp)

        // Adding 60 more XP should total 110 XP -> Level 2, 10 XP remaining
        preferencesManager.addXp(60)
        assertEquals(2, preferencesManager.level)
        assertEquals(10, preferencesManager.xp)
        // Check level up coin reward (+25 coins)
        assertEquals(75, preferencesManager.coins)
    }

    @Test
    fun testWaterWorkoutAndSteps() {
        preferencesManager.updateWater(500)
        assertEquals(500, preferencesManager.waterMl)
        assertEquals(10, preferencesManager.xp)
        assertEquals(55, preferencesManager.coins)

        preferencesManager.toggleWorkout(true)
        assertTrue(preferencesManager.workoutCompleted)

        preferencesManager.addSimulatedSteps(1500)
        assertEquals(1500, preferencesManager.stepsToday)

        val habit = preferencesManager.getHabit()
        assertEquals(500, habit.waterMl)
        assertTrue(habit.workoutCompleted)
        assertEquals(1500, habit.stepsToday)
    }

    @Test
    fun testShopItemPurchaseAndEquip() {
        val testSkin = ShopItem(
            id = "skin_golden",
            name = "Golden Pet",
            price = 30,
            type = ShopItemType.SKIN,
            drawableRes = 0
        )

        val success = preferencesManager.purchaseShopItem(testSkin)
        assertTrue(success)
        assertEquals(20, preferencesManager.coins) // 50 - 30 = 20
        assertTrue(preferencesManager.unlockedSkinIds.contains("skin_golden"))

        val equipSuccess = preferencesManager.equipSkin("skin_golden")
        assertTrue(equipSuccess)
        assertEquals("skin_golden", preferencesManager.activeSkinId)
    }

    @Test
    fun testDailyAutoReset() {
        preferencesManager.waterMl = 1500
        preferencesManager.workoutCompleted = true
        preferencesManager.workoutRewardClaimedToday = true
        preferencesManager.stepsToday = 8000
        preferencesManager.lastResetDate = "2020-01-01" // Old date

        preferencesManager.checkAndResetDailyHabits()

        assertEquals(0, preferencesManager.waterMl)
        assertFalse(preferencesManager.workoutCompleted)
        assertFalse(preferencesManager.workoutRewardClaimedToday)
        assertEquals(0, preferencesManager.stepsToday)
        // Level, XP, coins should be preserved!
        assertEquals(1, preferencesManager.level)
    }

    @Test
    fun testWorkoutRewardClaimedOncePerDay() {
        preferencesManager.toggleWorkout(true)
        assertTrue(preferencesManager.workoutCompleted)
        assertEquals(30, preferencesManager.xp)
        assertEquals(65, preferencesManager.coins) // 50 + 15

        // Unchecking and re-checking on the same day should NOT grant extra XP/coins
        preferencesManager.toggleWorkout(false)
        assertFalse(preferencesManager.workoutCompleted)
        preferencesManager.toggleWorkout(true)
        assertTrue(preferencesManager.workoutCompleted)
        assertEquals(30, preferencesManager.xp)
        assertEquals(65, preferencesManager.coins)

        // After daily reset, completing workout grants reward again
        preferencesManager.lastResetDate = "2020-01-01"
        preferencesManager.checkAndResetDailyHabits()
        preferencesManager.toggleWorkout(true)
        assertEquals(60, preferencesManager.xp)
        assertEquals(80, preferencesManager.coins)
    }

    @Test
    fun testStepMilestoneRewardsFromSensorAndSimulation() {
        preferencesManager.updateStepsAndReward(2500) // Crosses 1000 and 2000 milestones
        assertEquals(2500, preferencesManager.stepsToday)
        assertEquals(30, preferencesManager.xp) // 2 * 15
        assertEquals(70, preferencesManager.coins) // 50 + 2 * 10

        // Adding 400 steps stays below 3000 -> no milestone reward
        preferencesManager.addSimulatedSteps(400)
        assertEquals(2900, preferencesManager.stepsToday)
        assertEquals(30, preferencesManager.xp)
        assertEquals(70, preferencesManager.coins)

        // Adding 100 steps crosses 3000 -> +15 XP, +10 coins
        preferencesManager.addSimulatedSteps(100)
        assertEquals(3000, preferencesManager.stepsToday)
        assertEquals(45, preferencesManager.xp)
        assertEquals(80, preferencesManager.coins)
    }

    @Test
    fun testAutoResetBeforeHabitUpdatesAndSensorBaseline() {
        preferencesManager.waterMl = 1000
        preferencesManager.workoutCompleted = true
        preferencesManager.workoutRewardClaimedToday = true
        preferencesManager.stepsToday = 5000
        preferencesManager.stepSensorBaseline = 4200f
        preferencesManager.lastResetDate = "2020-01-01"

        // Updating water on a new day resets yesterday's metrics first, then adds 250 ml
        preferencesManager.updateWater(250)

        assertEquals(250, preferencesManager.waterMl)
        assertFalse(preferencesManager.workoutCompleted)
        assertFalse(preferencesManager.workoutRewardClaimedToday)
        assertEquals(0, preferencesManager.stepsToday)
        assertEquals(0f, preferencesManager.stepSensorBaseline, 0.01f)
    }
}
