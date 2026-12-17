package com.jm47.habitgotchi.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.jm47.habitgotchi.data.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Encapsulates SensorManager and Sensor.TYPE_STEP_COUNTER to track step count.
 * Manages baseline offset for the day, supports simulated steps (+500 steps),
 * notifies listeners when step count updates, and handles missing permissions gracefully.
 */
class StepSensorManager(
    private val context: Context,
    private val preferencesManager: PreferencesManager
) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    private val _stepCountFlow = MutableStateFlow(preferencesManager.stepsToday)
    val stepCountFlow: StateFlow<Int> = _stepCountFlow.asStateFlow()

    private var onStepCountChangedListener: ((Int) -> Unit)? = null

    private var isListening = false
    private var lastHardwareStepCount: Float = -1f

    /**
     * Checks if physical step sensor is available on device.
     */
    fun isStepSensorAvailable(): Boolean {
        return stepSensor != null
    }

    /**
     * Checks if ACTIVITY_RECOGNITION permission is granted (for Android 10+ / API 29+).
     */
    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Starts listening for step sensor events if available and permission granted.
     */
    fun startListening(onStepCountChanged: ((Int) -> Unit)? = null) {
        onStepCountChangedListener = onStepCountChanged
        preferencesManager.checkAndResetDailyHabits()
        _stepCountFlow.value = preferencesManager.stepsToday

        if (!hasPermission()) {
            Log.w(TAG, "ACTIVITY_RECOGNITION permission not granted. Step sensor cannot be registered.")
            return
        }

        if (stepSensor == null) {
            Log.i(TAG, "Hardware TYPE_STEP_COUNTER sensor not available on this device.")
            return
        }

        if (!isListening) {
            val registered = sensorManager?.registerListener(
                this,
                stepSensor,
                SensorManager.SENSOR_DELAY_UI
            ) ?: false

            isListening = registered
            Log.d(TAG, "StepSensorManager listener registered: $isListening")
        }
    }

    /**
     * Stops listening for step sensor events.
     */
    fun stopListening() {
        if (isListening) {
            sensorManager?.unregisterListener(this)
            isListening = false
            Log.d(TAG, "StepSensorManager listener unregistered.")
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_STEP_COUNTER) return

        val totalHardwareSteps = event.values[0]
        if (totalHardwareSteps <= 0f) return

        lastHardwareStepCount = totalHardwareSteps

        // Ensure daily reset is checked before reading/updating step baseline
        val didReset = preferencesManager.checkAndResetDailyHabits()

        // Ensure baseline offset calculation for the day (and recover if device rebooted)
        var currentBaseline = preferencesManager.stepSensorBaseline
        if (didReset || currentBaseline == 0f || totalHardwareSteps < currentBaseline) {
            currentBaseline = totalHardwareSteps - preferencesManager.stepsToday
            preferencesManager.stepSensorBaseline = currentBaseline
        }

        val calculatedStepsToday = (totalHardwareSteps - currentBaseline).toInt().coerceAtLeast(0)

        if (calculatedStepsToday > preferencesManager.stepsToday) {
            preferencesManager.updateStepsAndReward(calculatedStepsToday)
            notifyStepCountUpdated(calculatedStepsToday)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }

    /**
     * Adds simulated/manual steps (+500 steps for emulator testing or debug triggers).
     * Adjusts baseline offset if hardware sensor is active to prevent hardware updates
     * from overwriting manual additions.
     */


    private fun notifyStepCountUpdated(steps: Int) {
        _stepCountFlow.value = steps
        onStepCountChangedListener?.invoke(steps)
    }

    companion object {
        private const val TAG = "StepSensorManager"
    }
}
