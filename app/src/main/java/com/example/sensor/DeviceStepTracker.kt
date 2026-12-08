package com.example.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class StepSensorType(val displayLabel: String) {
    STEP_COUNTER("Hardware Step Counter"),
    STEP_DETECTOR("Hardware Step Detector"),
    NONE("No Hardware Step Sensor")
}

data class StepSensorStatus(
    val sensorType: StepSensorType = StepSensorType.NONE,
    val isHardwareAvailable: Boolean = false,
    val hasPermission: Boolean = false,
    val isTracking: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val sensorName: String = "",
    val lastSyncedSteps: Int = 0
)

class DeviceStepTracker(
    context: Context,
    userId: String
) {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepCounterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val activeSensor: Sensor? = stepCounterSensor ?: stepDetectorSensor
    private val sensorType: StepSensorType = when {
        stepCounterSensor != null -> StepSensorType.STEP_COUNTER
        stepDetectorSensor != null -> StepSensorType.STEP_DETECTOR
        else -> StepSensorType.NONE
    }

    private val prefs = appContext.getSharedPreferences(
        "veerya_step_sensor_${userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}",
        Context.MODE_PRIVATE
    )

    private var onStepsUpdated: ((Int) -> Unit)? = null
    private var lastRawCounter: Long = -1L
    private var activeTodaySteps: Int = 0
    private var listenerRegistered = false

    private val _status = MutableStateFlow(
        StepSensorStatus(
            sensorType = sensorType,
            isHardwareAvailable = activeSensor != null,
            hasPermission = checkPermissionGranted(),
            isTracking = false,
            autoSyncEnabled = prefs.getBoolean(KEY_AUTO_SYNC, true),
            sensorName = activeSensor?.name ?: "Unavailable on this device",
            lastSyncedSteps = 0
        )
    )
    val status: StateFlow<StepSensorStatus> = _status.asStateFlow()

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val values = event?.values ?: return
            if (values.isEmpty()) return
            val today = DateUtils.localDateKey()

            when (event.sensor.type) {
                Sensor.TYPE_STEP_COUNTER -> {
                    val rawTotal = values[0].toLong().coerceAtLeast(0L)
                    lastRawCounter = rawTotal

                    val savedDate = prefs.getString(KEY_BASELINE_DATE, null)
                    var baselineRaw = prefs.getLong(KEY_BASELINE_RAW, -1L)
                    var offsetSteps = prefs.getInt(KEY_BASELINE_OFFSET, activeTodaySteps)

                    if (savedDate != today) {
                        // New calendar day: start fresh from 0 at current hardware reading
                        baselineRaw = rawTotal
                        offsetSteps = 0
                        saveBaseline(today, baselineRaw, offsetSteps)
                    } else if (baselineRaw < 0L || rawTotal < baselineRaw) {
                        // First sensor reading today or device rebooted (hardware counter reset)
                        baselineRaw = rawTotal
                        offsetSteps = activeTodaySteps.coerceAtLeast(0)
                        saveBaseline(today, baselineRaw, offsetSteps)
                    }

                    val delta = (rawTotal - baselineRaw).coerceAtLeast(0L)
                    val computed = (offsetSteps.toLong() + delta).coerceIn(0L, 300000L).toInt()
                    activeTodaySteps = computed
                    _status.update { it.copy(lastSyncedSteps = computed) }
                    onStepsUpdated?.invoke(computed)
                }

                Sensor.TYPE_STEP_DETECTOR -> {
                    val savedDate = prefs.getString(KEY_BASELINE_DATE, null)
                    if (savedDate != today) {
                        activeTodaySteps = 0
                        saveBaseline(today, 0L, 0)
                    }
                    val stepDelta = values[0].toInt().coerceAtLeast(1)
                    val computed = (activeTodaySteps + stepDelta).coerceIn(0, 300000)
                    activeTodaySteps = computed
                    _status.update { it.copy(lastSyncedSteps = computed) }
                    onStepsUpdated?.invoke(computed)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // No-op
        }
    }

    fun requiresRuntimePermission(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }

    fun checkPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun refreshPermission(initialTodaySteps: Int, onStepsChanged: (Int) -> Unit) {
        val granted = checkPermissionGranted()
        _status.update { it.copy(hasPermission = granted) }
        if (granted && _status.value.autoSyncEnabled) {
            startTracking(initialTodaySteps, onStepsChanged)
        } else if (!granted) {
            stopTracking()
        }
    }

    fun setAutoSyncEnabled(
        enabled: Boolean,
        initialTodaySteps: Int,
        onStepsChanged: (Int) -> Unit
    ) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
        _status.update { it.copy(autoSyncEnabled = enabled) }
        if (enabled) {
            startTracking(initialTodaySteps, onStepsChanged)
        } else {
            stopTracking()
        }
    }

    fun startTracking(initialTodaySteps: Int, onStepsChanged: (Int) -> Unit): Boolean {
        onStepsUpdated = onStepsChanged
        activeTodaySteps = initialTodaySteps.coerceAtLeast(0)
        val granted = checkPermissionGranted()
        _status.update { it.copy(hasPermission = granted) }

        if (!granted || activeSensor == null || sensorManager == null) {
            stopTracking()
            return false
        }
        if (listenerRegistered) {
            _status.update { it.copy(isTracking = true) }
            return true
        }
        val registered = sensorManager.registerListener(
            sensorListener,
            activeSensor,
            SensorManager.SENSOR_DELAY_UI
        )
        listenerRegistered = registered
        _status.update {
            it.copy(
                isTracking = registered,
                lastSyncedSteps = activeTodaySteps
            )
        }
        return registered
    }

    fun stopTracking() {
        if (listenerRegistered) {
            sensorManager?.unregisterListener(sensorListener)
            listenerRegistered = false
        }
        _status.update { it.copy(isTracking = false) }
    }

    fun anchorManualSteps(manualSteps: Int) {
        val today = DateUtils.localDateKey()
        val safeSteps = manualSteps.coerceIn(0, 300000)
        activeTodaySteps = safeSteps
        if (lastRawCounter >= 0L) {
            saveBaseline(today, lastRawCounter, safeSteps)
        } else {
            // Will anchor on next hardware counter tick
            prefs.edit()
                .putString(KEY_BASELINE_DATE, today)
                .putLong(KEY_BASELINE_RAW, -1L)
                .putInt(KEY_BASELINE_OFFSET, safeSteps)
                .apply()
        }
        _status.update { it.copy(lastSyncedSteps = safeSteps) }
    }

    private fun saveBaseline(date: String, rawBaseline: Long, offsetSteps: Int) {
        prefs.edit()
            .putString(KEY_BASELINE_DATE, date)
            .putLong(KEY_BASELINE_RAW, rawBaseline)
            .putInt(KEY_BASELINE_OFFSET, offsetSteps)
            .apply()
    }

    private companion object {
        const val KEY_BASELINE_DATE = "baseline_date"
        const val KEY_BASELINE_RAW = "baseline_raw"
        const val KEY_BASELINE_OFFSET = "baseline_offset"
        const val KEY_AUTO_SYNC = "auto_sync_enabled"
    }
}
