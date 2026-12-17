package com.jm47.habitgotchi

import com.jm47.habitgotchi.model.Habit
import com.jm47.habitgotchi.model.PetState
import com.jm47.habitgotchi.model.ShopItem
import com.jm47.habitgotchi.model.ShopItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitModelTest {

    @Test
    fun testPetStateCalculation() {
        val happyState = PetState.calculate(
            waterMl = 2000,
            waterGoalMl = 2000,
            workoutCompleted = true,
            stepsToday = 10000,
            stepsGoal = 10000
        )
        assertEquals(PetState.HAPPY, happyState)

        val neutralState = PetState.calculate(
            waterMl = 1000,
            waterGoalMl = 2000,
            workoutCompleted = false,
            stepsToday = 5000,
            stepsGoal = 10000
        )
        assertEquals(PetState.NEUTRAL, neutralState)

        val needyState = PetState.calculate(
            waterMl = 0,
            waterGoalMl = 2000,
            workoutCompleted = false,
            stepsToday = 0,
            stepsGoal = 10000
        )
        assertEquals(PetState.NEEDY, needyState)
    }

    @Test
    fun testHabitProgress() {
        val habit = Habit(
            waterMl = 1000,
            waterGoalMl = 2000,
            workoutCompleted = true,
            stepsToday = 5000,
            stepsGoal = 10000
        )

        assertEquals(0.5f, habit.waterProgress, 0.01f)
        assertEquals(1.0f, habit.workoutProgress, 0.01f)
        assertEquals(0.5f, habit.stepsProgress, 0.01f)
        assertEquals(0.666f, habit.overallProgress, 0.01f)
        assertEquals(PetState.HAPPY, habit.petState)
    }

    @Test
    fun testShopItemDefaults() {
        val defaultSkins = ShopItem.getDefaultSkins()
        assertTrue(defaultSkins.isNotEmpty())
        val firstSkin = defaultSkins.first()
        assertEquals("skin_default", firstSkin.id)
        assertEquals(ShopItemType.SKIN, firstSkin.type)
        assertTrue(firstSkin.isUnlocked)
        assertTrue(firstSkin.isEquipped)

        val defaultBgs = ShopItem.getDefaultBackgrounds()
        assertTrue(defaultBgs.isNotEmpty())
        val firstBg = defaultBgs.first()
        assertEquals("bg_default", firstBg.id)
        assertEquals(ShopItemType.BACKGROUND, firstBg.type)
        assertTrue(firstBg.isUnlocked)
        assertTrue(firstBg.isEquipped)
    }
}
