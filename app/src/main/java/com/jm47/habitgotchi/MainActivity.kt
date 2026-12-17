package com.jm47.habitgotchi

import android.Manifest
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.jm47.habitgotchi.data.PreferencesManager
import com.jm47.habitgotchi.model.PetState
import com.jm47.habitgotchi.sensors.StepSensorManager
import com.jm47.habitgotchi.ui.ShopActivity
import kotlinx.coroutines.launch

/**
 * Main Activity for HabitGotchi.
 * Displays level/XP/coins stats header, daily habit progress chips, room & pet mascot stage,
 * habit action cards (water, workout, steps), step sensor integration, and animations.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var preferencesManager: PreferencesManager
    private lateinit var stepSensorManager: StepSensorManager

    // Header Views
    private lateinit var tvLevel: TextView
    private lateinit var tvXp: TextView
    private lateinit var progressXp: ProgressBar
    private lateinit var tvCoins: TextView
    private lateinit var btnOpenShop: MaterialButton

    // Quick Chips Views
    private lateinit var chipWaterStatus: TextView
    private lateinit var chipWorkoutStatus: TextView
    private lateinit var chipStepsStatus: TextView

    // Room Stage Views
    private lateinit var imgRoomBackground: ImageView
    private lateinit var tvPetMoodStatus: TextView
    private lateinit var imgPetMascot: ImageView

    // Habit Action Cards Views
    private lateinit var tvWaterProgress: TextView
    private lateinit var progressWater: ProgressBar
    private lateinit var btnAddWater: MaterialButton

    private lateinit var tvWorkoutStatus: TextView
    private lateinit var imgWorkoutStatusIcon: ImageView
    private lateinit var btnToggleWorkout: MaterialButton

    private lateinit var tvStepsProgress: TextView
    private lateinit var progressSteps: ProgressBar
    private lateinit var btnAddSteps: MaterialButton

    // Animation & permission control
    private var bobbingAnimator: ObjectAnimator? = null
    private var hasRequestedPermission = false

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            Log.d(TAG, "ACTIVITY_RECOGNITION permission granted.")
            stepSensorManager.startListening { updateUi() }
        } else {
            Log.w(TAG, "ACTIVITY_RECOGNITION permission denied.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        hasRequestedPermission = savedInstanceState?.getBoolean(KEY_HAS_REQUESTED_PERMISSION, false) ?: false

        preferencesManager = PreferencesManager(this)
        stepSensorManager = StepSensorManager(this, preferencesManager)

        initViews()
        setupListeners()
        observeData()

        preferencesManager.checkAndResetDailyHabits()
        startBobbingAnimation()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_HAS_REQUESTED_PERMISSION, hasRequestedPermission)
    }

    override fun onResume() {
        super.onResume()
        preferencesManager.checkAndResetDailyHabits()
        checkPermissionsAndStartSensor()
        startBobbingAnimation()
        updateUi()
    }

    override fun onPause() {
        super.onPause()
        stepSensorManager.stopListening()
    }

    private fun initViews() {
        // Header
        tvLevel = findViewById(R.id.tvLevel)
        tvXp = findViewById(R.id.tvXp)
        progressXp = findViewById(R.id.progressXp)
        tvCoins = findViewById(R.id.tvCoins)
        btnOpenShop = findViewById(R.id.btnOpenShop)

        // Chips
        chipWaterStatus = findViewById(R.id.chipWaterStatus)
        chipWorkoutStatus = findViewById(R.id.chipWorkoutStatus)
        chipStepsStatus = findViewById(R.id.chipStepsStatus)

        // Stage
        imgRoomBackground = findViewById(R.id.imgRoomBackground)
        tvPetMoodStatus = findViewById(R.id.tvPetMoodStatus)
        imgPetMascot = findViewById(R.id.imgPetMascot)

        // Habit Cards
        tvWaterProgress = findViewById(R.id.tvWaterProgress)
        progressWater = findViewById(R.id.progressWater)
        btnAddWater = findViewById(R.id.btnAddWater)

        tvWorkoutStatus = findViewById(R.id.tvWorkoutStatus)
        imgWorkoutStatusIcon = findViewById(R.id.imgWorkoutStatusIcon)
        btnToggleWorkout = findViewById(R.id.btnToggleWorkout)

        tvStepsProgress = findViewById(R.id.tvStepsProgress)
        progressSteps = findViewById(R.id.progressSteps)
    }

    private fun setupListeners() {
        btnOpenShop.setOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }

        btnAddWater.setOnClickListener {
            val oldLevel = preferencesManager.level
            preferencesManager.updateWater(250)
            val newLevel = preferencesManager.level

            playCelebrationAnimation()
            val msg = if (newLevel > oldLevel) {
                getString(R.string.toast_water_level_up, newLevel)
            } else {
                getString(R.string.toast_water_added)
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        btnToggleWorkout.setOnClickListener {
            val oldLevel = preferencesManager.level
            preferencesManager.toggleWorkout()
            val newLevel = preferencesManager.level

            if (preferencesManager.workoutCompleted) {
                playCelebrationAnimation()
                val msg = if (newLevel > oldLevel) {
                    getString(R.string.toast_workout_level_up, newLevel)
                } else {
                    getString(R.string.toast_workout_done)
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, getString(R.string.toast_workout_unchecked), Toast.LENGTH_SHORT).show()
            }
        }


    }

    private fun checkPermissionsAndStartSensor() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (stepSensorManager.hasPermission()) {
                stepSensorManager.startListening { updateUi() }
            } else if (!hasRequestedPermission) {
                hasRequestedPermission = true
                requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        } else {
            stepSensorManager.startListening { updateUi() }
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    preferencesManager.updateFlow.collect {
                        updateUi()
                    }
                }
                launch {
                    stepSensorManager.stepCountFlow.collect {
                        updateUi()
                    }
                }
            }
        }
    }

    private fun updateUi() {
        // 1. Header Stats
        val currentLevel = preferencesManager.level
        val currentXp = preferencesManager.xp
        val currentCoins = preferencesManager.coins

        tvLevel.text = String.format(getString(R.string.label_level), currentLevel)
        tvXp.text = String.format(getString(R.string.label_xp_format), currentXp, PreferencesManager.XP_PER_LEVEL)
        progressXp.max = PreferencesManager.XP_PER_LEVEL
        progressXp.progress = currentXp
        tvCoins.text = String.format(getString(R.string.label_coins_format), currentCoins)

        // 2. Habit Snapshot & Pet State
        val habit = preferencesManager.getHabit()
        val petState = habit.petState

        // 3. Quick Habit Status Chips
        chipWaterStatus.text = String.format(getString(R.string.chip_water_format), habit.waterMl, habit.waterGoalMl)
        chipWorkoutStatus.text = if (habit.workoutCompleted) {
            getString(R.string.chip_workout_done)
        } else {
            getString(R.string.chip_workout_pending)
        }
        chipStepsStatus.text = String.format(getString(R.string.chip_steps_format), habit.stepsToday, habit.stepsGoal)

        // 4. Room & Pet Mascot Stage
        imgRoomBackground.setImageResource(getBackgroundDrawableRes(preferencesManager.activeBackgroundId))
        imgPetMascot.setImageResource(getPetDrawableRes(preferencesManager.activeSkinId, petState))

        when (petState) {
            PetState.HAPPY -> {
                tvPetMoodStatus.text = getString(R.string.pet_status_happy)
                tvPetMoodStatus.setTextColor(ContextCompat.getColor(this, R.color.step_green_light))
            }
            PetState.NEUTRAL -> {
                tvPetMoodStatus.text = getString(R.string.pet_status_neutral)
                tvPetMoodStatus.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            }
            PetState.NEEDY -> {
                tvPetMoodStatus.text = getString(R.string.pet_status_needy)
                tvPetMoodStatus.setTextColor(ContextCompat.getColor(this, R.color.workout_orange_light))
            }
        }

        // 5. Habit Cards
        // Water
        tvWaterProgress.text = String.format(getString(R.string.habit_water_format), habit.waterMl, habit.waterGoalMl)
        progressWater.max = habit.waterGoalMl
        progressWater.progress = habit.waterMl

        // Workout
        if (habit.workoutCompleted) {
            tvWorkoutStatus.text = getString(R.string.habit_workout_status_done)
            btnToggleWorkout.text = getString(R.string.btn_workout_done)
            imgWorkoutStatusIcon.visibility = View.VISIBLE
        } else {
            tvWorkoutStatus.text = getString(R.string.habit_workout_status_pending)
            btnToggleWorkout.text = getString(R.string.btn_register_workout)
            imgWorkoutStatusIcon.visibility = View.GONE
        }

        // Steps
        tvStepsProgress.text = String.format(getString(R.string.habit_steps_format), habit.stepsToday, habit.stepsGoal)
        progressSteps.max = habit.stepsGoal
        progressSteps.progress = habit.stepsToday
    }

    private fun startBobbingAnimation() {
        if (bobbingAnimator == null || bobbingAnimator?.isStarted != true) {
            bobbingAnimator?.cancel()
            bobbingAnimator = ObjectAnimator.ofFloat(imgPetMascot, "translationY", 0f, -14f).apply {
                duration = 1100
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                start()
            }
        }
    }

    private fun playCelebrationAnimation() {
        bobbingAnimator?.pause()
        imgPetMascot.animate().cancel()
        imgPetMascot.animate()
            .scaleX(1.25f)
            .scaleY(1.25f)
            .translationY(-35f)
            .setDuration(250)
            .withEndAction {
                imgPetMascot.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .translationY(0f)
                    .setDuration(250)
                    .withEndAction {
                        bobbingAnimator?.resume()
                    }
                    .start()
            }
            .start()
    }

    private fun getPetDrawableRes(skinId: String, petState: PetState): Int {
        return when (skinId) {
            "skin_ninja" -> when (petState) {
                PetState.HAPPY -> R.drawable.ic_pet_ninja_happy
                PetState.NEUTRAL -> R.drawable.ic_pet_ninja_neutral
                PetState.NEEDY -> R.drawable.ic_pet_ninja_needy
            }
            "skin_wizard" -> when (petState) {
                PetState.HAPPY -> R.drawable.ic_pet_wizard_happy
                PetState.NEUTRAL -> R.drawable.ic_pet_wizard_neutral
                PetState.NEEDY -> R.drawable.ic_pet_wizard_needy
            }
            "skin_robot" -> when (petState) {
                PetState.HAPPY -> R.drawable.ic_pet_robot_happy
                PetState.NEUTRAL -> R.drawable.ic_pet_robot_neutral
                PetState.NEEDY -> R.drawable.ic_pet_robot_needy
            }
            else -> when (petState) {
                PetState.HAPPY -> R.drawable.ic_pet_default_happy
                PetState.NEUTRAL -> R.drawable.ic_pet_default_neutral
                PetState.NEEDY -> R.drawable.ic_pet_default_needy
            }
        }
    }

    private fun getBackgroundDrawableRes(bgId: String): Int {
        return when (bgId) {
            "bg_cozy" -> R.drawable.bg_room_cozy
            "bg_starry" -> R.drawable.bg_room_starry
            "bg_nature" -> R.drawable.bg_room_nature
            else -> R.drawable.bg_room_default
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val KEY_HAS_REQUESTED_PERMISSION = "has_requested_permission"
    }
}
